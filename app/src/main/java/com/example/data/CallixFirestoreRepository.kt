package com.example.data

import android.content.Context
import com.example.core.firebase.FirebaseAvailability
import com.example.core.firebase.OperationType
import com.example.core.firebase.handleFirestoreError
import com.example.domain.model.AiCallSummary
import com.example.domain.model.BlockedNumber
import com.example.domain.model.CallReminder
import com.example.domain.model.ContactRecord
import com.example.domain.model.SpamReport
import com.example.domain.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CallixFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) : CallixRepository {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            FirebaseAvailability.getFirestoreDatabaseId(context.applicationContext)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    override fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    unwrapAndThrow(error, OperationType.GET, path, userId)
                }
        )
    }

    override fun observeContacts(userId: String): Flow<List<ContactRecord>> = flow {
        val path = "users/$userId/contacts"
        emitAll(
            db.collection("users").document(userId).collection("contacts")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ContactRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.displayName.lowercase() }
                }
                .catch { error ->
                    unwrapAndThrow(error, OperationType.LIST, path, userId)
                }
        )
    }

    override fun observeBlockedNumbers(userId: String): Flow<List<BlockedNumber>> = flow {
        val path = "users/$userId/blocked_numbers"
        emitAll(
            db.collection("users").document(userId).collection("blocked_numbers")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(BlockedNumber::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    unwrapAndThrow(error, OperationType.LIST, path, userId)
                }
        )
    }

    override fun observeReminders(userId: String): Flow<List<CallReminder>> = flow {
        val path = "users/$userId/call_reminders"
        emitAll(
            db.collection("users").document(userId).collection("call_reminders")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CallReminder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.scheduledAtMillis }
                }
                .catch { error ->
                    unwrapAndThrow(error, OperationType.LIST, path, userId)
                }
        )
    }

    override fun observeAiSummaries(userId: String): Flow<List<AiCallSummary>> = flow {
        val path = "users/$userId/ai_call_summaries"
        emitAll(
            db.collection("users").document(userId).collection("ai_call_summaries")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AiCallSummary::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    unwrapAndThrow(error, OperationType.LIST, path, userId)
                }
        )
    }

    override fun observeSpamReports(userId: String): Flow<List<SpamReport>> = flow {
        val path = "spam_reports"
        emitAll(
            db.collection("spam_reports")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SpamReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    unwrapAndThrow(error, OperationType.LIST, path, userId)
                }
        )
    }

    private fun unwrapAndThrow(
        error: Throwable,
        op: OperationType,
        path: String,
        uid: String,
    ): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    override suspend fun ensureInitialSeed(
        displayName: String,
        email: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val userDocRef = db.collection("users").document(uid)
        return try {
            val existingProfile = userDocRef.get().await()
            if (!existingProfile.exists()) {
                val cleanName = displayName.ifBlank { "Callix Member" }.take(60)
                val profilePayload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "phoneNumber" to "+1 415 890 4421",
                    "email" to email.take(120),
                    "subscriptionTier" to "free",
                    "languageCode" to "en",
                    "blockUnknownCallers" to false,
                    "silenceSpam" to true,
                    "callerIdEnabled" to true,
                    "callRecordingConsent" to false,
                    "profileViewsCount" to 12L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                userDocRef.set(profilePayload).await()
            }

            val contactsSnap = userDocRef.collection("contacts").limit(1).get().await()
            if (contactsSnap.isEmpty) {
                val batch = db.batch()
                MockSeedData.seedContacts(uid).forEach { (docId, contact) ->
                    val ref = userDocRef.collection("contacts").document(docId)
                    batch.set(ref, contactCreateMap(uid, contact))
                }
                val blockRef = userDocRef.collection("blocked_numbers").document("block_warranty")
                batch.set(
                    blockRef,
                    mapOf(
                        "userId" to uid,
                        "phoneNumber" to "+1 888 555 0194",
                        "label" to "Auto Warranty Robocaller",
                        "reason" to "Repeated spam calls",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                val remRef = userDocRef.collection("call_reminders").document("rem_amira")
                batch.set(
                    remRef,
                    mapOf(
                        "userId" to uid,
                        "contactName" to "Amira Mansour",
                        "phoneNumber" to "+971 50 391 8820",
                        "scheduledAtMillis" to (System.currentTimeMillis() + 7_200_000L),
                        "note" to "Review Arabic RTL & WebRTC demo",
                        "completed" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userDocRef.path)
            Result.failure(e)
        }
    }

    override suspend fun upsertContact(contact: ContactRecord): Result<Unit> {
        var docPath = "users/unauthenticated/contacts"
        return try {
            val uid = requireUserId()
            val name = contact.displayName.trim().take(80)
            val phone = contact.phoneNumber.trim().take(30)
            require(name.isNotBlank() && phone.isNotBlank()) { "Name and phone number are required" }

            val colRef = db.collection("users").document(uid).collection("contacts")
            val isNew = contact.id.isBlank()
            val docRef = if (isNew) colRef.document() else colRef.document(contact.id)
            docPath = docRef.path

            if (isNew) {
                docRef.set(contactCreateMap(uid, contact.copy(displayName = name, phoneNumber = phone))).await()
            } else {
                val updateMap = mapOf(
                    "displayName" to name,
                    "phoneNumber" to phone,
                    "notes" to contact.notes.take(500),
                    "favorite" to contact.favorite,
                    "blocked" to contact.blocked,
                    "customRingtone" to contact.customRingtone.take(60),
                    "vibrationPattern" to contact.vibrationPattern.take(40),
                    "callBackground" to contact.callBackground.take(40),
                    "photoUri" to contact.photoUri.take(500),
                    "savedByOthers" to contact.savedByOthers.take(10).map { it.take(50) },
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(updateMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteContact(contactId: String): Result<Unit> {
        var docPath = "users/unauthenticated/contacts/$contactId"
        return try {
            val uid = requireUserId()
            require(contactId.isNotBlank()) { "Contact ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("contacts").document(contactId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun blockNumber(phoneNumber: String, label: String, reason: String): Result<Unit> {
        var docPath = "users/unauthenticated/blocked_numbers"
        return try {
            val uid = requireUserId()
            val cleanPhone = phoneNumber.trim().take(30)
            require(cleanPhone.isNotBlank()) { "Phone number required" }
            val sanitizedId = "blk_" + cleanPhone.replace(Regex("[^a-zA-Z0-9]"), "_").take(64)
            val docRef = db.collection("users").document(uid).collection("blocked_numbers").document(sanitizedId)
            docPath = docRef.path
            val exists = docRef.get().await().exists()
            if (exists) {
                val updatePayload = mapOf(
                    "phoneNumber" to cleanPhone,
                    "label" to label.take(80),
                    "reason" to reason.take(120),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(updatePayload).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "phoneNumber" to cleanPhone,
                    "label" to label.take(80),
                    "reason" to reason.take(120),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun unblockNumber(blockId: String): Result<Unit> {
        var docPath = "users/unauthenticated/blocked_numbers/$blockId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("blocked_numbers").document(blockId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun submitSpamReport(
        phoneNumber: String,
        reportedName: String,
        category: String,
        spamScore: Int,
        comment: String,
    ): Result<Unit> {
        var docPath = "spam_reports"
        return try {
            val uid = requireUserId()
            val cleanPhone = phoneNumber.trim().take(30)
            require(cleanPhone.isNotBlank()) { "Phone number required" }
            val validCategory = if (category in listOf("telemarketer", "scam", "robocall", "fraud", "verified_business", "other")) {
                category
            } else {
                "other"
            }
            val docRef = db.collection("spam_reports").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "phoneNumber" to cleanPhone,
                "reportedName" to reportedName.take(80),
                "category" to validCategory,
                "spamScore" to spamScore.coerceIn(0, 100).toLong(),
                "comment" to comment.take(300),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun addCallReminder(
        contactName: String,
        phoneNumber: String,
        scheduledAtMillis: Long,
        note: String,
    ): Result<Unit> {
        var docPath = "users/unauthenticated/call_reminders"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("call_reminders").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "contactName" to contactName.trim().ifBlank { "Callback" }.take(80),
                "phoneNumber" to phoneNumber.trim().take(30),
                "scheduledAtMillis" to scheduledAtMillis.coerceAtLeast(0L),
                "note" to note.take(200),
                "completed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun toggleReminderCompleted(reminderId: String, completed: Boolean): Result<Unit> {
        var docPath = "users/unauthenticated/call_reminders/$reminderId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("call_reminders").document(reminderId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun saveAiCallSummary(
        contactName: String,
        phoneNumber: String,
        transcriptSnippet: String,
        summaryText: String,
        actionItems: List<String>,
        sentiment: String,
    ): Result<Unit> {
        var docPath = "users/unauthenticated/ai_call_summaries"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("ai_call_summaries").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "contactName" to contactName.ifBlank { "Call Participant" }.take(80),
                "phoneNumber" to phoneNumber.ifBlank { "Unknown" }.take(30),
                "transcriptSnippet" to transcriptSnippet.ifBlank { "Call session" }.take(2000),
                "summaryText" to summaryText.ifBlank { "Summary generated." }.take(2000),
                "actionItems" to actionItems.take(10).map { it.take(160) },
                "sentiment" to sentiment.ifBlank { "Neutral" }.take(30),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateProfileSettings(updates: Map<String, Any>): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val sanitized = updates.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.update(sanitized).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    private fun contactCreateMap(uid: String, c: ContactRecord): Map<String, Any> {
        return mapOf(
            "userId" to uid,
            "displayName" to c.displayName.take(80),
            "phoneNumber" to c.phoneNumber.take(30),
            "notes" to c.notes.take(500),
            "favorite" to c.favorite,
            "blocked" to c.blocked,
            "customRingtone" to c.customRingtone.take(60),
            "vibrationPattern" to c.vibrationPattern.take(40),
            "callBackground" to c.callBackground.take(40),
            "photoUri" to c.photoUri.take(500),
            "savedByOthers" to c.savedByOthers.take(10).map { it.take(50) },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
    }
}
