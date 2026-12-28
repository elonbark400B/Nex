package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BusinessProfile
import com.example.data.ChatMessage
import com.example.data.Conversation
import com.example.data.DataUiState
import com.example.data.FaqItem
import com.example.data.FaqLanguage
import com.example.data.GeminiChatService
import com.example.data.MessageSender
import com.example.data.NexAiRepository
import com.example.data.Product
import com.example.data.SupportLanguage
import com.example.data.SupportTicket
import com.example.data.TicketStatus
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "NexAiViewModel"
private const val STOP_TIMEOUT_MS = 5000L

@OptIn(ExperimentalCoroutinesApi::class)
class NexAiViewModel(
    private val repository: NexAiRepository,
    private val geminiService: GeminiChatService,
    val currentUserId: String,
    val currentUserDisplayName: String,
    val currentUserEmail: String,
) : ViewModel() {

    private fun <T> Flow<T>.toDataUiState(label: String): StateFlow<DataUiState<T>> =
        map<T, DataUiState<T>> { DataUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(DataUiState.Error(rootError.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = DataUiState.Loading,
            )

    val businessProfile: StateFlow<DataUiState<BusinessProfile?>> =
        repository.observeBusinessProfile(currentUserId).toDataUiState("business settings")

    val products: StateFlow<DataUiState<List<Product>>> =
        repository.observeProducts(currentUserId).toDataUiState("products")

    val faqs: StateFlow<DataUiState<List<FaqItem>>> =
        repository.observeFaqs(currentUserId).toDataUiState("FAQs")

    val conversations: StateFlow<DataUiState<List<Conversation>>> =
        repository.observeConversations(currentUserId).toDataUiState("chat history")

    val tickets: StateFlow<DataUiState<List<SupportTicket>>> =
        repository.observeSupportTickets(currentUserId).toDataUiState("support requests")

    // Active Chat State
    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    val activeMessages: StateFlow<List<ChatMessage>> = _activeConversationId
        .flatMapLatest { convId ->
            if (convId.isNullOrBlank()) {
                flowOf(emptyList())
            } else {
                repository.observeMessages(currentUserId, convId)
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing messages for $convId", firestoreError ?: error)
                        _feedbackMessage.value = firestoreError?.message ?: "Failed to load messages."
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList(),
        )

    private val _selectedLanguage = MutableStateFlow(SupportLanguage.ENGLISH)
    val selectedLanguage: StateFlow<SupportLanguage> = _selectedLanguage.asStateFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    private val _streamingReply = MutableStateFlow("")
    val streamingReply: StateFlow<String> = _streamingReply.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private var lastFailedPrompt: String? = null

    fun setLanguage(language: SupportLanguage) {
        _selectedLanguage.value = language
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun clearChatError() {
        _chatError.value = null
    }

    fun startNewChat() {
        _activeConversationId.value = null
        _streamingReply.value = ""
        _chatError.value = null
        lastFailedPrompt = null
    }

    fun openConversation(conversation: Conversation) {
        _activeConversationId.value = conversation.id
        _selectedLanguage.value = conversation.languageEnum
        _streamingReply.value = ""
        _chatError.value = null
        lastFailedPrompt = null
    }

    fun retryLastMessage() {
        val prompt = lastFailedPrompt ?: return
        sendMessage(prompt, skipUserPersist = true)
    }

    fun sendMessage(rawText: String, skipUserPersist: Boolean = false) {
        val text = rawText.trim()
        if (text.isEmpty() || _isSending.value) return

        val language = _selectedLanguage.value
        val currentProfile = (businessProfile.value as? DataUiState.Success)?.data
        val currentProducts = (products.value as? DataUiState.Success)?.data.orEmpty()
        val currentFaqs = (faqs.value as? DataUiState.Success)?.data.orEmpty()
        val existingMessages = activeMessages.value

        viewModelScope.launch {
            _isSending.value = true
            _chatError.value = null
            _streamingReply.value = ""

            try {
                // Ensure conversation exists
                var convId = _activeConversationId.value
                if (convId.isNullOrBlank()) {
                    val title = text.take(44).let { if (text.length > 44) "$it…" else it }
                    val createResult = repository.createConversation(
                        userId = currentUserId,
                        title = title,
                        language = language,
                        firstMessagePreview = text,
                    )
                    convId = createResult.getOrElse { err ->
                        _chatError.value = err.localizedMessage ?: "Could not start conversation."
                        lastFailedPrompt = text
                        return@launch
                    }
                    _activeConversationId.value = convId
                }

                var count = existingMessages.size.toLong()
                if (!skipUserPersist) {
                    count += 1L
                    val userSave = repository.appendMessage(
                        userId = currentUserId,
                        conversationId = convId,
                        sender = MessageSender.USER,
                        text = text,
                        language = language,
                        newMessageCount = count,
                    )
                    userSave.onFailure { err ->
                        _chatError.value = err.localizedMessage ?: "Failed to save message."
                        lastFailedPrompt = text
                        return@launch
                    }
                }

                val historyForAi = if (skipUserPersist) {
                    existingMessages.dropLast(if (existingMessages.lastOrNull()?.senderEnum == MessageSender.USER) 1 else 0)
                } else {
                    existingMessages
                }

                val reply = geminiService.streamReply(
                    history = historyForAi,
                    userMessage = text,
                    profile = currentProfile,
                    products = currentProducts,
                    faqs = currentFaqs,
                    language = language,
                    onPartialText = { partial ->
                        _streamingReply.value = partial
                    },
                )

                if (reply.isBlank()) {
                    _chatError.value = "Nex AI returned an empty response. Please try again."
                    lastFailedPrompt = text
                    return@launch
                }

                count += 1L
                val aiSave = repository.appendMessage(
                    userId = currentUserId,
                    conversationId = convId,
                    sender = MessageSender.AI,
                    text = reply,
                    language = language,
                    newMessageCount = count,
                )
                aiSave.onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Reply could not be saved to history."
                }
                lastFailedPrompt = null
                _streamingReply.value = ""
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI chat timed out", e)
                _chatError.value = "Request timed out. Please check your connection and tap Retry."
                lastFailedPrompt = text
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI chat failed", e)
                _chatError.value = e.localizedMessage ?: "Unable to reach Nex AI right now."
                lastFailedPrompt = text
            } finally {
                _isSending.value = false
                _streamingReply.value = ""
            }
        }
    }

    fun deleteConversation(conversationId: String) {
        viewModelScope.launch {
            repository.deleteConversation(currentUserId, conversationId)
                .onSuccess {
                    if (_activeConversationId.value == conversationId) {
                        startNewChat()
                    }
                    _feedbackMessage.value = "Conversation deleted"
                }
                .onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Could not delete conversation."
                }
        }
    }

    // --- Business Profile ---
    fun saveBusinessProfile(
        businessName: String,
        tagline: String,
        supportPhone: String,
        supportEmail: String,
        defaultLanguage: SupportLanguage,
        onComplete: () -> Unit = {},
    ) {
        val current = (businessProfile.value as? DataUiState.Success)?.data
        viewModelScope.launch {
            repository.saveBusinessProfile(
                userId = currentUserId,
                businessName = businessName,
                tagline = tagline,
                supportPhone = supportPhone,
                supportEmail = supportEmail,
                defaultLanguage = defaultLanguage,
                existingProfile = current,
            ).onSuccess {
                _selectedLanguage.value = defaultLanguage
                _feedbackMessage.value = "Business settings saved"
                onComplete()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Failed to save business settings."
            }
        }
    }

    // --- Products ---
    fun saveProduct(
        productId: String?,
        name: String,
        priceText: String,
        currency: String,
        category: String,
        description: String,
        available: Boolean,
        onComplete: () -> Unit = {},
    ) {
        val parsedPrice = priceText.trim().toDoubleOrNull()
        if (parsedPrice == null || parsedPrice < 0.0) {
            _feedbackMessage.value = "Please enter a valid price."
            return
        }
        viewModelScope.launch {
            repository.saveProduct(
                userId = currentUserId,
                productId = productId,
                name = name,
                price = parsedPrice,
                currency = currency,
                category = category,
                description = description,
                available = available,
            ).onSuccess {
                _feedbackMessage.value = if (productId == null) "Product added" else "Product updated"
                onComplete()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Failed to save product."
            }
        }
    }

    fun deleteProduct(productId: String) {
        viewModelScope.launch {
            repository.deleteProduct(currentUserId, productId)
                .onSuccess { _feedbackMessage.value = "Product deleted" }
                .onFailure { err -> _feedbackMessage.value = err.localizedMessage ?: "Failed to delete product." }
        }
    }

    // --- FAQs ---
    fun saveFaq(
        faqId: String?,
        question: String,
        answer: String,
        language: FaqLanguage,
        onComplete: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.saveFaq(
                userId = currentUserId,
                faqId = faqId,
                question = question,
                answer = answer,
                language = language,
            ).onSuccess {
                _feedbackMessage.value = if (faqId == null) "FAQ added" else "FAQ updated"
                onComplete()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Failed to save FAQ."
            }
        }
    }

    fun deleteFaq(faqId: String) {
        viewModelScope.launch {
            repository.deleteFaq(currentUserId, faqId)
                .onSuccess { _feedbackMessage.value = "FAQ deleted" }
                .onFailure { err -> _feedbackMessage.value = err.localizedMessage ?: "Failed to delete FAQ." }
        }
    }

    // --- Human Support Tickets ---
    fun submitSupportTicket(
        subject: String,
        message: String,
        customerName: String,
        contactInfo: String,
        preferredLanguage: SupportLanguage,
        conversationId: String?,
        onComplete: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.createSupportTicket(
                userId = currentUserId,
                subject = subject,
                message = message,
                customerName = customerName,
                contactInfo = contactInfo,
                preferredLanguage = preferredLanguage,
                conversationId = conversationId,
            ).onSuccess {
                _feedbackMessage.value = "Human support request submitted"
                onComplete()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Failed to submit support request."
            }
        }
    }

    fun updateTicketStatus(ticketId: String, status: TicketStatus, agentNote: String) {
        viewModelScope.launch {
            repository.updateTicketStatus(currentUserId, ticketId, status, agentNote)
                .onSuccess { _feedbackMessage.value = "Ticket marked ${status.label}" }
                .onFailure { err -> _feedbackMessage.value = err.localizedMessage ?: "Could not update ticket." }
        }
    }

    fun deleteSupportTicket(ticketId: String) {
        viewModelScope.launch {
            repository.deleteSupportTicket(currentUserId, ticketId)
                .onSuccess { _feedbackMessage.value = "Ticket removed" }
                .onFailure { err -> _feedbackMessage.value = err.localizedMessage ?: "Could not delete ticket." }
        }
    }
}
