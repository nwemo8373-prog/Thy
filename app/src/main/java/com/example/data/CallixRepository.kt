package com.example.data

import com.example.domain.model.AiCallSummary
import com.example.domain.model.BlockedNumber
import com.example.domain.model.CallReminder
import com.example.domain.model.ContactRecord
import com.example.domain.model.SpamReport
import com.example.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

interface CallixRepository {
    fun observeProfile(userId: String): Flow<UserProfile?>
    fun observeContacts(userId: String): Flow<List<ContactRecord>>
    fun observeBlockedNumbers(userId: String): Flow<List<BlockedNumber>>
    fun observeReminders(userId: String): Flow<List<CallReminder>>
    fun observeAiSummaries(userId: String): Flow<List<AiCallSummary>>
    fun observeSpamReports(userId: String): Flow<List<SpamReport>>

    suspend fun ensureInitialSeed(displayName: String, email: String): Result<Unit>
    suspend fun upsertContact(contact: ContactRecord): Result<Unit>
    suspend fun deleteContact(contactId: String): Result<Unit>
    suspend fun blockNumber(phoneNumber: String, label: String, reason: String): Result<Unit>
    suspend fun unblockNumber(blockId: String): Result<Unit>
    suspend fun submitSpamReport(
        phoneNumber: String,
        reportedName: String,
        category: String,
        spamScore: Int,
        comment: String,
    ): Result<Unit>
    suspend fun addCallReminder(
        contactName: String,
        phoneNumber: String,
        scheduledAtMillis: Long,
        note: String,
    ): Result<Unit>
    suspend fun toggleReminderCompleted(reminderId: String, completed: Boolean): Result<Unit>
    suspend fun saveAiCallSummary(
        contactName: String,
        phoneNumber: String,
        transcriptSnippet: String,
        summaryText: String,
        actionItems: List<String>,
        sentiment: String,
    ): Result<Unit>
    suspend fun updateProfileSettings(updates: Map<String, Any>): Result<Unit>
}
