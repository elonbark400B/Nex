package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class SupportLanguage(val label: String, val nativeLabel: String, val shortCode: String) {
    ENGLISH("English", "English", "EN"),
    MALAYALAM("Malayalam", "മലയാളം", "ML"),
    MANGLISH("Manglish", "Manglish", "MG");

    companion object {
        fun fromRaw(raw: String?): SupportLanguage =
            entries.firstOrNull { it.name == raw } ?: ENGLISH
    }
}

enum class FaqLanguage(val label: String) {
    ALL("All Languages"),
    ENGLISH("English"),
    MALAYALAM("മലയാളം"),
    MANGLISH("Manglish");

    companion object {
        fun fromRaw(raw: String?): FaqLanguage =
            entries.firstOrNull { it.name == raw } ?: ALL
    }
}

enum class MessageSender {
    USER,
    AI,
    HUMAN_AGENT;

    companion object {
        fun fromRaw(raw: String?): MessageSender =
            entries.firstOrNull { it.name == raw } ?: AI
    }
}

enum class TicketStatus(val label: String) {
    OPEN("Open"),
    IN_PROGRESS("In Progress"),
    RESOLVED("Resolved");

    companion object {
        fun fromRaw(raw: String?): TicketStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class BusinessProfile(
    @DocumentId val id: String = "",
    val businessName: String = "Nex AI Store",
    val tagline: String = "24/7 AI support in English, Manglish & മലയാളം",
    val supportPhone: String = "",
    val supportEmail: String = "",
    val defaultLanguage: String = SupportLanguage.ENGLISH.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val languageEnum: SupportLanguage get() = SupportLanguage.fromRaw(defaultLanguage)
}

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val name: String = "",
    val price: Double = 0.0,
    val currency: String = "INR",
    val category: String = "",
    val description: String = "",
    val available: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun formattedPrice(): String {
        val symbol = when (currency.uppercase()) {
            "INR" -> "₹"
            "USD" -> "$"
            "EUR" -> "€"
            "AED" -> "AED "
            else -> "$currency "
        }
        return if (price % 1.0 == 0.0) {
            "$symbol${price.toLong()}"
        } else {
            "$symbol${"%.2f".format(price)}"
        }
    }
}

@Keep
@IgnoreExtraProperties
data class FaqItem(
    @DocumentId val id: String = "",
    val question: String = "",
    val answer: String = "",
    val language: String = FaqLanguage.ALL.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val languageEnum: FaqLanguage get() = FaqLanguage.fromRaw(language)
}

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val title: String = "",
    val lastMessage: String = "",
    val language: String = SupportLanguage.ENGLISH.name,
    val messageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val languageEnum: SupportLanguage get() = SupportLanguage.fromRaw(language)
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val sender: String = MessageSender.AI.name,
    val text: String = "",
    val language: String = SupportLanguage.ENGLISH.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    val senderEnum: MessageSender get() = MessageSender.fromRaw(sender)
    val languageEnum: SupportLanguage get() = SupportLanguage.fromRaw(language)
}

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val subject: String = "",
    val message: String = "",
    val customerName: String = "",
    val contactInfo: String = "",
    val preferredLanguage: String = SupportLanguage.ENGLISH.name,
    val status: String = TicketStatus.OPEN.name,
    val conversationId: String = "",
    val agentNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val statusEnum: TicketStatus get() = TicketStatus.fromRaw(status)
    val languageEnum: SupportLanguage get() = SupportLanguage.fromRaw(preferredLanguage)
}
