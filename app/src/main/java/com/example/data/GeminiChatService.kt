package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiChatService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class GeminiChatService {

    private fun buildSystemPrompt(
        profile: BusinessProfile?,
        products: List<Product>,
        faqs: List<FaqItem>,
        language: SupportLanguage,
    ): String {
        val bizName = profile?.businessName?.ifBlank { "our business" } ?: "our business"
        val bizTagline = profile?.tagline.orEmpty()
        val contactLines = buildList {
            if (!profile?.supportPhone.isNullOrBlank()) add("Phone: ${profile?.supportPhone}")
            if (!profile?.supportEmail.isNullOrBlank()) add("Email: ${profile?.supportEmail}")
        }.joinToString(", ")

        val languageInstruction = when (language) {
            SupportLanguage.MALAYALAM ->
                "Reply in clear, polite, natural Malayalam script (മലയാളം). Use friendly everyday phrasing."
            SupportLanguage.MANGLISH ->
                "Reply in natural, friendly Manglish (Malayalam written in English letters, e.g., 'Namaskaram! Ningalkku enthu sahayam aanu vendath?'). Keep it simple and helpful."
            SupportLanguage.ENGLISH ->
                "Reply in clear, warm, concise English. If the user writes in Malayalam or Manglish, match their language naturally."
        }

        val productSection = if (products.isEmpty()) {
            "No products have been added yet."
        } else {
            products.joinToString("\n") { product ->
                val availability = if (product.available) "In Stock" else "Out of Stock"
                val categoryPart = if (product.category.isNotBlank()) " [${product.category}]" else ""
                val descPart = if (product.description.isNotBlank()) " — ${product.description}" else ""
                "- ${product.name}$categoryPart: ${product.formattedPrice()} ($availability)$descPart"
            }
        }

        val faqSection = if (faqs.isEmpty()) {
            "No FAQs have been added yet."
        } else {
            faqs.joinToString("\n") { faq ->
                "- [${faq.language}] Q: ${faq.question}\n  A: ${faq.answer}"
            }
        }

        return """
You are Nex AI, the friendly, professional customer support assistant for $bizName.
${if (bizTagline.isNotBlank()) "About $bizName: $bizTagline" else ""}
${if (contactLines.isNotBlank()) "Direct human support contacts: $contactLines" else ""}

LANGUAGE RULES:
$languageInstruction

RESPONSE RULES:
1. Keep replies clear, polite, concise, and beginner-friendly (typically 2-5 short sentences or clean bullet points).
2. Answer product, price, availability, and policy questions strictly from the business catalog and FAQs below whenever available.
3. Never invent prices, discounts, stock status, or order tracking numbers. If a detail is not listed below, kindly let the user know and suggest tapping the "Human Support" option so a real team member can assist.
4. For complaints, refunds, custom bulk orders, or urgent account issues, warmly acknowledge the issue and recommend connecting with Human Support.

BUSINESS PRODUCT CATALOG:
$productSection

BUSINESS FAQS:
$faqSection
        """.trimIndent()
    }

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String,
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = content { text(systemPrompt) },
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    suspend fun streamReply(
        history: List<ChatMessage>,
        userMessage: String,
        profile: BusinessProfile?,
        products: List<Product>,
        faqs: List<FaqItem>,
        language: SupportLanguage,
        onPartialText: (String) -> Unit,
    ): String {
        val systemPrompt = buildSystemPrompt(profile, products, faqs, language)
        val primaryModel by lazy {
            // gemini-4-hydrogen rejects MINIMAL with HTTP 400; LOW keeps latency low safely.
            createModel("gemini-4-hydrogen", ThinkingLevel.LOW, systemPrompt)
        }
        val fallbackModel by lazy {
            createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemPrompt)
        }

        val chatHistory: List<Content> = history
            .takeLast(14)
            .map { msg ->
                val role = if (msg.senderEnum == MessageSender.USER) "user" else "model"
                content(role) { text(msg.text) }
            }

        suspend fun runStream(model: GenerativeModel): String {
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartialText(buffer.toString())
                }
            }
            return buffer.toString()
        }

        return try {
            withTimeout(PRIMARY_TIMEOUT_MS) { runStream(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
            withTimeout(FALLBACK_TIMEOUT_MS) { runStream(fallbackModel) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model hit transient error; falling back", e)
            withTimeout(FALLBACK_TIMEOUT_MS) { runStream(fallbackModel) }
        }
    }
}
