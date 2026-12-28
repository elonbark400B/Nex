package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class NexAiRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireOwnerMatch(userId: String) {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google first.")
        check(uid == userId) { "Signed-in account changed. Please retry." }
    }

    private fun userDoc(userId: String) = db.collection("users").document(userId)

    private fun <T> Flow<T>.logFirestoreErrors(userId: String, op: OperationType, path: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == userId) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- Business Settings ---
    fun observeBusinessProfile(userId: String): Flow<BusinessProfile?> = flow {
        val path = "users/$userId/settings/business"
        emitAll(
            userDoc(userId).collection("settings").document("business")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            BusinessProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .logFirestoreErrors(userId, OperationType.GET, path)
        )
    }

    suspend fun saveBusinessProfile(
        userId: String,
        businessName: String,
        tagline: String,
        supportPhone: String,
        supportEmail: String,
        defaultLanguage: SupportLanguage,
        existingProfile: BusinessProfile?,
    ): Result<Unit> {
        val docRef = userDoc(userId).collection("settings").document("business")
        return try {
            requireOwnerMatch(userId)
            val cleanName = businessName.trim().take(100)
            require(cleanName.isNotEmpty()) { "Business name is required." }

            if (existingProfile == null) {
                val payload = mapOf(
                    "businessName" to cleanName,
                    "tagline" to tagline.trim().take(240),
                    "supportPhone" to supportPhone.trim().take(40),
                    "supportEmail" to supportEmail.trim().take(120),
                    "defaultLanguage" to defaultLanguage.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            } else {
                val updates = mapOf(
                    "businessName" to cleanName,
                    "tagline" to tagline.trim().take(240),
                    "supportPhone" to supportPhone.trim().take(40),
                    "supportEmail" to supportEmail.trim().take(120),
                    "defaultLanguage" to defaultLanguage.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Products ---
    fun observeProducts(userId: String): Flow<List<Product>> = flow {
        val path = "users/$userId/products"
        emitAll(
            userDoc(userId).collection("products")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Product::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun saveProduct(
        userId: String,
        productId: String?,
        name: String,
        price: Double,
        currency: String,
        category: String,
        description: String,
        available: Boolean,
    ): Result<Unit> {
        var path = "users/$userId/products"
        return try {
            requireOwnerMatch(userId)
            val cleanName = name.trim().take(120)
            require(cleanName.isNotEmpty()) { "Product name is required." }
            require(price >= 0.0 && price <= 100_000_000.0) { "Enter a valid price." }
            val cleanCurrency = currency.trim().uppercase().take(10).ifEmpty { "INR" }
            val cleanCategory = category.trim().take(60)
            val cleanDescription = description.trim().take(600)

            if (productId.isNullOrBlank()) {
                val docRef = userDoc(userId).collection("products").document()
                path = docRef.path
                docRef.set(
                    mapOf(
                        "name" to cleanName,
                        "price" to price,
                        "currency" to cleanCurrency,
                        "category" to cleanCategory,
                        "description" to cleanDescription,
                        "available" to available,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                val docRef = userDoc(userId).collection("products").document(productId)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "name" to cleanName,
                        "price" to price,
                        "currency" to cleanCurrency,
                        "category" to cleanCategory,
                        "description" to cleanDescription,
                        "available" to available,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(userId: String, productId: String): Result<Unit> {
        val docRef = userDoc(userId).collection("products").document(productId)
        return try {
            requireOwnerMatch(userId)
            require(productId.isNotBlank()) { "Product ID required." }
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    // --- FAQs ---
    fun observeFaqs(userId: String): Flow<List<FaqItem>> = flow {
        val path = "users/$userId/faqs"
        emitAll(
            userDoc(userId).collection("faqs")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FaqItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun saveFaq(
        userId: String,
        faqId: String?,
        question: String,
        answer: String,
        language: FaqLanguage,
    ): Result<Unit> {
        var path = "users/$userId/faqs"
        return try {
            requireOwnerMatch(userId)
            val cleanQuestion = question.trim().take(300)
            val cleanAnswer = answer.trim().take(1200)
            require(cleanQuestion.isNotEmpty()) { "Question is required." }
            require(cleanAnswer.isNotEmpty()) { "Answer is required." }

            if (faqId.isNullOrBlank()) {
                val docRef = userDoc(userId).collection("faqs").document()
                path = docRef.path
                docRef.set(
                    mapOf(
                        "question" to cleanQuestion,
                        "answer" to cleanAnswer,
                        "language" to language.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                val docRef = userDoc(userId).collection("faqs").document(faqId)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "question" to cleanQuestion,
                        "answer" to cleanAnswer,
                        "language" to language.name,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFaq(userId: String, faqId: String): Result<Unit> {
        val docRef = userDoc(userId).collection("faqs").document(faqId)
        return try {
            requireOwnerMatch(userId)
            require(faqId.isNotBlank()) { "FAQ ID required." }
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Conversations & Messages ---
    fun observeConversations(userId: String): Flow<List<Conversation>> = flow {
        val path = "users/$userId/conversations"
        emitAll(
            userDoc(userId).collection("conversations")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Conversation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    fun observeMessages(userId: String, conversationId: String): Flow<List<ChatMessage>> = flow {
        val path = "users/$userId/conversations/$conversationId/messages"
        emitAll(
            userDoc(userId).collection("conversations").document(conversationId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun createConversation(
        userId: String,
        title: String,
        language: SupportLanguage,
        firstMessagePreview: String,
    ): Result<String> {
        val docRef = userDoc(userId).collection("conversations").document()
        return try {
            requireOwnerMatch(userId)
            docRef.set(
                mapOf(
                    "title" to title.trim().take(120).ifEmpty { "Support Chat" },
                    "lastMessage" to firstMessagePreview.trim().take(300),
                    "language" to language.name,
                    "messageCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun appendMessage(
        userId: String,
        conversationId: String,
        sender: MessageSender,
        text: String,
        language: SupportLanguage,
        newMessageCount: Long,
    ): Result<Unit> {
        val convRef = userDoc(userId).collection("conversations").document(conversationId)
        val msgRef = convRef.collection("messages").document()
        return try {
            requireOwnerMatch(userId)
            val cleanText = text.trim().take(4000)
            require(cleanText.isNotEmpty()) { "Message text cannot be empty." }

            val batch = db.batch()
            batch.set(
                msgRef,
                mapOf(
                    "sender" to sender.name,
                    "text" to cleanText,
                    "language" to language.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                convRef,
                mapOf(
                    "lastMessage" to cleanText.take(300),
                    "language" to language.name,
                    "messageCount" to newMessageCount.coerceIn(0L, 10_000L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, msgRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteConversation(userId: String, conversationId: String): Result<Unit> {
        val convRef = userDoc(userId).collection("conversations").document(conversationId)
        return try {
            requireOwnerMatch(userId)
            val messagesSnap = convRef.collection("messages").get().await()
            val batch = db.batch()
            messagesSnap.documents.forEach { batch.delete(it.reference) }
            batch.delete(convRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, convRef.path)
            Result.failure(e)
        }
    }

    // --- Human Support Tickets ---
    fun observeSupportTickets(userId: String): Flow<List<SupportTicket>> = flow {
        val path = "users/$userId/supportTickets"
        emitAll(
            userDoc(userId).collection("supportTickets")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SupportTicket::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun createSupportTicket(
        userId: String,
        subject: String,
        message: String,
        customerName: String,
        contactInfo: String,
        preferredLanguage: SupportLanguage,
        conversationId: String?,
    ): Result<Unit> {
        val docRef = userDoc(userId).collection("supportTickets").document()
        return try {
            requireOwnerMatch(userId)
            val cleanSubject = subject.trim().take(120)
            val cleanMessage = message.trim().take(1500)
            val cleanName = customerName.trim().take(100)
            val cleanContact = contactInfo.trim().take(120)
            require(cleanSubject.isNotEmpty()) { "Subject is required." }
            require(cleanMessage.isNotEmpty()) { "Please describe your issue." }
            require(cleanName.isNotEmpty()) { "Your name is required." }
            require(cleanContact.isNotEmpty()) { "Phone or email is required." }

            val payload = mutableMapOf<String, Any>(
                "subject" to cleanSubject,
                "message" to cleanMessage,
                "customerName" to cleanName,
                "contactInfo" to cleanContact,
                "preferredLanguage" to preferredLanguage.name,
                "status" to TicketStatus.OPEN.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (!conversationId.isNullOrBlank()) {
                payload["conversationId"] = conversationId.take(128)
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateTicketStatus(
        userId: String,
        ticketId: String,
        status: TicketStatus,
        agentNote: String,
    ): Result<Unit> {
        val docRef = userDoc(userId).collection("supportTickets").document(ticketId)
        return try {
            requireOwnerMatch(userId)
            val updates = mapOf(
                "status" to status.name,
                "agentNote" to agentNote.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteSupportTicket(userId: String, ticketId: String): Result<Unit> {
        val docRef = userDoc(userId).collection("supportTickets").document(ticketId)
        return try {
            requireOwnerMatch(userId)
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }
}
