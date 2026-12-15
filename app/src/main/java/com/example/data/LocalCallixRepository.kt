package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.domain.model.AiCallSummary
import com.example.domain.model.BlockedNumber
import com.example.domain.model.CallReminder
import com.example.domain.model.ContactRecord
import com.example.domain.model.SpamReport
import com.example.domain.model.UserProfile
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Persistent on-device repository used in Offline Mode or when google-services.json
 * is absent (e.g. GitHub APK builds without Firebase configuration).
 */
class LocalCallixRepository(
    context: Context,
    private val userId: String,
    private val defaultPhoneNumber: String = "+1 415 890 4421",
) : CallixRepository {

    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        "callix_local_store_$userId",
        Context.MODE_PRIVATE,
    )

    private val _profile = MutableStateFlow<UserProfile?>(null)
    private val _contacts = MutableStateFlow<List<ContactRecord>>(emptyList())
    private val _blocked = MutableStateFlow<List<BlockedNumber>>(emptyList())
    private val _reminders = MutableStateFlow<List<CallReminder>>(emptyList())
    private val _aiSummaries = MutableStateFlow<List<AiCallSummary>>(emptyList())
    private val _spamReports = MutableStateFlow<List<SpamReport>>(emptyList())

    override fun observeProfile(userId: String): Flow<UserProfile?> = _profile.asStateFlow()
    override fun observeContacts(userId: String): Flow<List<ContactRecord>> = _contacts.asStateFlow()
    override fun observeBlockedNumbers(userId: String): Flow<List<BlockedNumber>> = _blocked.asStateFlow()
    override fun observeReminders(userId: String): Flow<List<CallReminder>> = _reminders.asStateFlow()
    override fun observeAiSummaries(userId: String): Flow<List<AiCallSummary>> = _aiSummaries.asStateFlow()
    override fun observeSpamReports(userId: String): Flow<List<SpamReport>> = _spamReports.asStateFlow()

    override suspend fun ensureInitialSeed(displayName: String, email: String): Result<Unit> {
        val savedProfile = loadProfile()
        if (savedProfile == null) {
            val initial = UserProfile(
                id = userId,
                userId = userId,
                displayName = displayName.ifBlank { "Callix Offline User" }.take(60),
                phoneNumber = defaultPhoneNumber,
                email = email.take(120),
                subscriptionTier = "free",
                languageCode = "en",
                blockUnknownCallers = false,
                silenceSpam = true,
                callerIdEnabled = true,
                callRecordingConsent = false,
                profileViewsCount = 12L,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now(),
            )
            saveProfile(initial)
            _profile.value = initial
        } else {
            _profile.value = savedProfile
        }

        val seededFlag = prefs.getBoolean(KEY_SEEDED, false)
        if (!seededFlag) {
            val seedContacts = MockSeedData.seedContacts(userId).map { (docId, contact) ->
                contact.copy(id = docId, createdAt = Timestamp.now(), updatedAt = Timestamp.now())
            }.sortedBy { it.displayName.lowercase() }
            saveContacts(seedContacts)
            _contacts.value = seedContacts

            val initialBlock = listOf(
                BlockedNumber(
                    id = "block_warranty",
                    userId = userId,
                    phoneNumber = "+1 888 555 0194",
                    label = "Auto Warranty Robocaller",
                    reason = "Repeated spam calls",
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now(),
                )
            )
            saveBlocked(initialBlock)
            _blocked.value = initialBlock

            val initialReminders = listOf(
                CallReminder(
                    id = "rem_amira",
                    userId = userId,
                    contactName = "Amira Mansour",
                    phoneNumber = "+971 50 391 8820",
                    scheduledAtMillis = System.currentTimeMillis() + 7_200_000L,
                    note = "Review Arabic RTL & WebRTC demo",
                    completed = false,
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now(),
                )
            )
            saveReminders(initialReminders)
            _reminders.value = initialReminders
            saveAiSummaries(emptyList())
            saveSpamReports(emptyList())
            prefs.edit().putBoolean(KEY_SEEDED, true).apply()
        } else {
            _contacts.value = loadContacts().sortedBy { it.displayName.lowercase() }
            _blocked.value = loadBlocked()
            _reminders.value = loadReminders().sortedBy { it.scheduledAtMillis }
            _aiSummaries.value = loadAiSummaries()
            _spamReports.value = loadSpamReports()
        }

        return Result.success(Unit)
    }

    override suspend fun upsertContact(contact: ContactRecord): Result<Unit> {
        val name = contact.displayName.trim().take(80)
        val phone = contact.phoneNumber.trim().take(30)
        if (name.isBlank() || phone.isBlank()) {
            return Result.failure(IllegalArgumentException("Name and phone number are required"))
        }
        val list = _contacts.value.toMutableList()
        val id = contact.id.ifBlank { "c_${UUID.randomUUID().toString().take(12)}" }
        val updated = contact.copy(
            id = id,
            userId = userId,
            displayName = name,
            phoneNumber = phone,
            notes = contact.notes.take(500),
            updatedAt = Timestamp.now(),
        )
        val idx = list.indexOfFirst { it.id == id }
        if (idx >= 0) list[idx] = updated else list.add(updated)
        val sorted = list.sortedBy { it.displayName.lowercase() }
        saveContacts(sorted)
        _contacts.value = sorted
        return Result.success(Unit)
    }

    override suspend fun deleteContact(contactId: String): Result<Unit> {
        val updated = _contacts.value.filterNot { it.id == contactId }
        saveContacts(updated)
        _contacts.value = updated
        return Result.success(Unit)
    }

    override suspend fun blockNumber(phoneNumber: String, label: String, reason: String): Result<Unit> {
        val cleanPhone = phoneNumber.trim().take(30)
        if (cleanPhone.isBlank()) {
            return Result.failure(IllegalArgumentException("Phone number required"))
        }
        val sanitizedId = "blk_" + cleanPhone.replace(Regex("[^a-zA-Z0-9]"), "_").take(64)
        val item = BlockedNumber(
            id = sanitizedId,
            userId = userId,
            phoneNumber = cleanPhone,
            label = label.take(80),
            reason = reason.take(120),
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now(),
        )
        val updated = _blocked.value.filterNot { it.id == sanitizedId } + item
        saveBlocked(updated)
        _blocked.value = updated
        return Result.success(Unit)
    }

    override suspend fun unblockNumber(blockId: String): Result<Unit> {
        val updated = _blocked.value.filterNot { it.id == blockId }
        saveBlocked(updated)
        _blocked.value = updated
        return Result.success(Unit)
    }

    override suspend fun submitSpamReport(
        phoneNumber: String,
        reportedName: String,
        category: String,
        spamScore: Int,
        comment: String,
    ): Result<Unit> {
        val cleanPhone = phoneNumber.trim().take(30)
        if (cleanPhone.isBlank()) {
            return Result.failure(IllegalArgumentException("Phone number required"))
        }
        val report = SpamReport(
            id = "rep_${UUID.randomUUID().toString().take(12)}",
            userId = userId,
            phoneNumber = cleanPhone,
            reportedName = reportedName.take(80),
            category = category,
            spamScore = spamScore.coerceIn(0, 100).toLong(),
            comment = comment.take(300),
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now(),
        )
        val updated = listOf(report) + _spamReports.value
        saveSpamReports(updated)
        _spamReports.value = updated
        return Result.success(Unit)
    }

    override suspend fun addCallReminder(
        contactName: String,
        phoneNumber: String,
        scheduledAtMillis: Long,
        note: String,
    ): Result<Unit> {
        val reminder = CallReminder(
            id = "rem_${UUID.randomUUID().toString().take(12)}",
            userId = userId,
            contactName = contactName.trim().ifBlank { "Callback" }.take(80),
            phoneNumber = phoneNumber.trim().take(30),
            scheduledAtMillis = scheduledAtMillis.coerceAtLeast(0L),
            note = note.take(200),
            completed = false,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now(),
        )
        val updated = (_reminders.value + reminder).sortedBy { it.scheduledAtMillis }
        saveReminders(updated)
        _reminders.value = updated
        return Result.success(Unit)
    }

    override suspend fun toggleReminderCompleted(reminderId: String, completed: Boolean): Result<Unit> {
        val updated = _reminders.value.map {
            if (it.id == reminderId) it.copy(completed = completed, updatedAt = Timestamp.now()) else it
        }
        saveReminders(updated)
        _reminders.value = updated
        return Result.success(Unit)
    }

    override suspend fun saveAiCallSummary(
        contactName: String,
        phoneNumber: String,
        transcriptSnippet: String,
        summaryText: String,
        actionItems: List<String>,
        sentiment: String,
    ): Result<Unit> {
        val summary = AiCallSummary(
            id = "sum_${UUID.randomUUID().toString().take(12)}",
            userId = userId,
            contactName = contactName.ifBlank { "Call Participant" }.take(80),
            phoneNumber = phoneNumber.ifBlank { "Unknown" }.take(30),
            transcriptSnippet = transcriptSnippet.ifBlank { "Call session" }.take(2000),
            summaryText = summaryText.ifBlank { "Summary generated." }.take(2000),
            actionItems = actionItems.take(10).map { it.take(160) },
            sentiment = sentiment.ifBlank { "Neutral" }.take(30),
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now(),
        )
        val updated = listOf(summary) + _aiSummaries.value
        saveAiSummaries(updated)
        _aiSummaries.value = updated
        return Result.success(Unit)
    }

    override suspend fun updateProfileSettings(updates: Map<String, Any>): Result<Unit> {
        val current = _profile.value ?: UserProfile(id = userId, userId = userId)
        val next = current.copy(
            displayName = (updates["displayName"] as? String)?.take(60) ?: current.displayName,
            phoneNumber = (updates["phoneNumber"] as? String)?.take(30) ?: current.phoneNumber,
            email = (updates["email"] as? String)?.take(120) ?: current.email,
            subscriptionTier = (updates["subscriptionTier"] as? String) ?: current.subscriptionTier,
            languageCode = (updates["languageCode"] as? String) ?: current.languageCode,
            blockUnknownCallers = (updates["blockUnknownCallers"] as? Boolean) ?: current.blockUnknownCallers,
            silenceSpam = (updates["silenceSpam"] as? Boolean) ?: current.silenceSpam,
            callerIdEnabled = (updates["callerIdEnabled"] as? Boolean) ?: current.callerIdEnabled,
            callRecordingConsent = (updates["callRecordingConsent"] as? Boolean) ?: current.callRecordingConsent,
            profileViewsCount = (updates["profileViewsCount"] as? Long) ?: current.profileViewsCount,
            updatedAt = Timestamp.now(),
        )
        saveProfile(next)
        _profile.value = next
        return Result.success(Unit)
    }

    private fun saveProfile(profile: UserProfile) {
        val obj = JSONObject().apply {
            put("userId", profile.userId)
            put("displayName", profile.displayName)
            put("phoneNumber", profile.phoneNumber)
            put("email", profile.email)
            put("subscriptionTier", profile.subscriptionTier)
            put("languageCode", profile.languageCode)
            put("blockUnknownCallers", profile.blockUnknownCallers)
            put("silenceSpam", profile.silenceSpam)
            put("callerIdEnabled", profile.callerIdEnabled)
            put("callRecordingConsent", profile.callRecordingConsent)
            put("profileViewsCount", profile.profileViewsCount)
        }
        prefs.edit().putString(KEY_PROFILE, obj.toString()).apply()
    }

    private fun loadProfile(): UserProfile? {
        val raw = prefs.getString(KEY_PROFILE, null) ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            UserProfile(
                id = userId,
                userId = obj.optString("userId", userId),
                displayName = obj.optString("displayName", "Callix Offline User"),
                phoneNumber = obj.optString("phoneNumber", defaultPhoneNumber),
                email = obj.optString("email", ""),
                subscriptionTier = obj.optString("subscriptionTier", "free"),
                languageCode = obj.optString("languageCode", "en"),
                blockUnknownCallers = obj.optBoolean("blockUnknownCallers", false),
                silenceSpam = obj.optBoolean("silenceSpam", true),
                callerIdEnabled = obj.optBoolean("callerIdEnabled", true),
                callRecordingConsent = obj.optBoolean("callRecordingConsent", false),
                profileViewsCount = obj.optLong("profileViewsCount", 12L),
            )
        }.getOrNull()
    }

    private fun saveContacts(list: List<ContactRecord>) {
        val arr = JSONArray()
        list.forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("displayName", c.displayName)
                    put("phoneNumber", c.phoneNumber)
                    put("notes", c.notes)
                    put("favorite", c.favorite)
                    put("blocked", c.blocked)
                    put("customRingtone", c.customRingtone)
                    put("vibrationPattern", c.vibrationPattern)
                    put("callBackground", c.callBackground)
                    put("photoUri", c.photoUri)
                    put("savedByOthers", JSONArray(c.savedByOthers))
                }
            )
        }
        prefs.edit().putString(KEY_CONTACTS, arr.toString()).apply()
    }

    private fun loadContacts(): List<ContactRecord> {
        val raw = prefs.getString(KEY_CONTACTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val tagsArr = o.optJSONArray("savedByOthers")
                    val tags = buildList {
                        if (tagsArr != null) {
                            for (j in 0 until tagsArr.length()) add(tagsArr.getString(j))
                        }
                    }
                    add(
                        ContactRecord(
                            id = o.getString("id"),
                            userId = userId,
                            displayName = o.getString("displayName"),
                            phoneNumber = o.getString("phoneNumber"),
                            notes = o.optString("notes", ""),
                            favorite = o.optBoolean("favorite", false),
                            blocked = o.optBoolean("blocked", false),
                            customRingtone = o.optString("customRingtone", "Callix Pulse"),
                            vibrationPattern = o.optString("vibrationPattern", "Heartbeat"),
                            callBackground = o.optString("callBackground", "Midnight Blue"),
                            photoUri = o.optString("photoUri", ""),
                            savedByOthers = tags,
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveBlocked(list: List<BlockedNumber>) {
        val arr = JSONArray()
        list.forEach { b ->
            arr.put(
                JSONObject().apply {
                    put("id", b.id)
                    put("phoneNumber", b.phoneNumber)
                    put("label", b.label)
                    put("reason", b.reason)
                }
            )
        }
        prefs.edit().putString(KEY_BLOCKED, arr.toString()).apply()
    }

    private fun loadBlocked(): List<BlockedNumber> {
        val raw = prefs.getString(KEY_BLOCKED, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        BlockedNumber(
                            id = o.getString("id"),
                            userId = userId,
                            phoneNumber = o.getString("phoneNumber"),
                            label = o.optString("label", ""),
                            reason = o.optString("reason", ""),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveReminders(list: List<CallReminder>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("contactName", r.contactName)
                    put("phoneNumber", r.phoneNumber)
                    put("scheduledAtMillis", r.scheduledAtMillis)
                    put("note", r.note)
                    put("completed", r.completed)
                }
            )
        }
        prefs.edit().putString(KEY_REMINDERS, arr.toString()).apply()
    }

    private fun loadReminders(): List<CallReminder> {
        val raw = prefs.getString(KEY_REMINDERS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        CallReminder(
                            id = o.getString("id"),
                            userId = userId,
                            contactName = o.getString("contactName"),
                            phoneNumber = o.getString("phoneNumber"),
                            scheduledAtMillis = o.optLong("scheduledAtMillis", 0L),
                            note = o.optString("note", ""),
                            completed = o.optBoolean("completed", false),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveAiSummaries(list: List<AiCallSummary>) {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("contactName", s.contactName)
                    put("phoneNumber", s.phoneNumber)
                    put("transcriptSnippet", s.transcriptSnippet)
                    put("summaryText", s.summaryText)
                    put("actionItems", JSONArray(s.actionItems))
                    put("sentiment", s.sentiment)
                }
            )
        }
        prefs.edit().putString(KEY_SUMMARIES, arr.toString()).apply()
    }

    private fun loadAiSummaries(): List<AiCallSummary> {
        val raw = prefs.getString(KEY_SUMMARIES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val itemsArr = o.optJSONArray("actionItems")
                    val items = buildList {
                        if (itemsArr != null) {
                            for (j in 0 until itemsArr.length()) add(itemsArr.getString(j))
                        }
                    }
                    add(
                        AiCallSummary(
                            id = o.getString("id"),
                            userId = userId,
                            contactName = o.getString("contactName"),
                            phoneNumber = o.getString("phoneNumber"),
                            transcriptSnippet = o.optString("transcriptSnippet", ""),
                            summaryText = o.optString("summaryText", ""),
                            actionItems = items,
                            sentiment = o.optString("sentiment", "Neutral"),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveSpamReports(list: List<SpamReport>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("phoneNumber", r.phoneNumber)
                    put("reportedName", r.reportedName)
                    put("category", r.category)
                    put("spamScore", r.spamScore)
                    put("comment", r.comment)
                }
            )
        }
        prefs.edit().putString(KEY_SPAM, arr.toString()).apply()
    }

    private fun loadSpamReports(): List<SpamReport> {
        val raw = prefs.getString(KEY_SPAM, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        SpamReport(
                            id = o.getString("id"),
                            userId = userId,
                            phoneNumber = o.getString("phoneNumber"),
                            reportedName = o.optString("reportedName", ""),
                            category = o.optString("category", "other"),
                            spamScore = o.optLong("spamScore", 80L),
                            comment = o.optString("comment", ""),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private companion object {
        const val KEY_SEEDED = "seeded"
        const val KEY_PROFILE = "profile_json"
        const val KEY_CONTACTS = "contacts_json"
        const val KEY_BLOCKED = "blocked_json"
        const val KEY_REMINDERS = "reminders_json"
        const val KEY_SUMMARIES = "summaries_json"
        const val KEY_SPAM = "spam_json"
    }
}
