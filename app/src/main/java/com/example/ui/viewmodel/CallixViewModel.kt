package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiCallSummaryRepository
import com.example.data.CallixRepository
import com.example.data.MockSeedData
import com.example.data.VoiceChangerEngine
import com.example.domain.model.ActiveCallSession
import com.example.domain.model.AiCallSummary
import com.example.domain.model.BlockedNumber
import com.example.domain.model.CallBackgroundStyle
import com.example.domain.model.CallDirection
import com.example.domain.model.CallLogEntry
import com.example.domain.model.CallReminder
import com.example.domain.model.CallerIdLookupResult
import com.example.domain.model.ContactRecord
import com.example.domain.model.SmsMessage
import com.example.domain.model.SmsThread
import com.example.domain.model.SpamReport
import com.example.domain.model.SubscriptionPlan
import com.example.domain.model.UserProfile
import com.example.domain.model.VoicePreset
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed interface FirestoreState<out T> {
    data object Loading : FirestoreState<Nothing>
    data class Success<T>(val data: T) : FirestoreState<T>
    data class Error(val message: String) : FirestoreState<Nothing>
}

sealed interface AiSummaryUiState {
    data object Idle : AiSummaryUiState
    data object Loading : AiSummaryUiState
    data class Success(
        val contactName: String,
        val phoneNumber: String,
        val summaryText: String,
        val actionItems: List<String>,
        val sentiment: String,
    ) : AiSummaryUiState

    data class Error(val message: String) : AiSummaryUiState
}

class CallixViewModel(
    private val repository: CallixRepository,
    private val aiRepository: AiCallSummaryRepository,
    private val currentUserId: String,
    private val userDisplayName: String,
    private val userEmail: String,
) : ViewModel() {

    val voiceChangerEngine = VoiceChangerEngine()
    val isLiveMicActive: StateFlow<Boolean> = voiceChangerEngine.isLiveAudioActive
    val micLevel: StateFlow<Float> = voiceChangerEngine.micLevel

    val profileState: StateFlow<FirestoreState<UserProfile?>> = repository.observeProfile(currentUserId)
        .asUiState("Failed to load profile")

    val contactsState: StateFlow<FirestoreState<List<ContactRecord>>> = repository.observeContacts(currentUserId)
        .asUiState("Failed to load contacts")

    val blockedState: StateFlow<FirestoreState<List<BlockedNumber>>> = repository.observeBlockedNumbers(currentUserId)
        .asUiState("Failed to load blocked list")

    val remindersState: StateFlow<FirestoreState<List<CallReminder>>> = repository.observeReminders(currentUserId)
        .asUiState("Failed to load reminders")

    val aiSummariesState: StateFlow<FirestoreState<List<AiCallSummary>>> = repository.observeAiSummaries(currentUserId)
        .asUiState("Failed to load AI summaries")

    val spamReportsState: StateFlow<FirestoreState<List<SpamReport>>> = repository.observeSpamReports(currentUserId)
        .asUiState("Failed to load spam reports")

    private val _callLogs = MutableStateFlow(MockSeedData.initialCallLogs)
    val callLogs: StateFlow<List<CallLogEntry>> = _callLogs.asStateFlow()

    private val _smsThreads = MutableStateFlow(MockSeedData.initialSmsThreads)
    val smsThreads: StateFlow<List<SmsThread>> = _smsThreads.asStateFlow()

    private val _dialpadDigits = MutableStateFlow("")
    val dialpadDigits: StateFlow<String> = _dialpadDigits.asStateFlow()

    private val _selectedSimSlot = MutableStateFlow(1)
    val selectedSimSlot: StateFlow<Int> = _selectedSimSlot.asStateFlow()

    private val _activeCall = MutableStateFlow<ActiveCallSession?>(null)
    val activeCall: StateFlow<ActiveCallSession?> = _activeCall.asStateFlow()

    private val _aiSummaryState = MutableStateFlow<AiSummaryUiState>(AiSummaryUiState.Idle)
    val aiSummaryState: StateFlow<AiSummaryUiState> = _aiSummaryState.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _lastBackupLabel = MutableStateFlow("Synced moments ago")
    val lastBackupLabel: StateFlow<String> = _lastBackupLabel.asStateFlow()

    private var callTimerJob: Job? = null

    init {
        viewModelScope.launch {
            val seedRes = repository.ensureInitialSeed(userDisplayName, userEmail)
            if (seedRes.isFailure) {
                _statusBanner.value = seedRes.exceptionOrNull()?.localizedMessage ?: "Failed to sync Callix profile"
            }
        }
    }

    private fun <T> Flow<T>.asUiState(fallbackMsg: String): StateFlow<FirestoreState<T>> =
        this.map<T, FirestoreState<T>> { FirestoreState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, fallbackMsg, rootError)
                emit(FirestoreState.Error(rootError.message ?: fallbackMsg))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = FirestoreState.Loading,
            )

    fun currentContacts(): List<ContactRecord> =
        (contactsState.value as? FirestoreState.Success)?.data ?: emptyList()

    fun currentBlockedNumbers(): List<BlockedNumber> =
        (blockedState.value as? FirestoreState.Success)?.data ?: emptyList()

    fun currentProfile(): UserProfile =
        (profileState.value as? FirestoreState.Success)?.data ?: UserProfile(
            userId = currentUserId,
            displayName = userDisplayName.ifBlank { "Callix Member" },
            email = userEmail,
        )

    fun isProSubscriber(): Boolean = currentProfile().subscriptionTier != "free"

    fun appendDialDigit(digit: Char) {
        if (_dialpadDigits.value.length < 22) {
            _dialpadDigits.value += digit
        }
    }

    fun deleteDialDigit() {
        if (_dialpadDigits.value.isNotEmpty()) {
            _dialpadDigits.value = _dialpadDigits.value.dropLast(1)
        }
    }

    fun clearDialDigits() {
        _dialpadDigits.value = ""
    }

    fun setDialDigits(number: String) {
        _dialpadDigits.value = number
    }

    fun toggleSimSlot() {
        _selectedSimSlot.value = if (_selectedSimSlot.value == 1) 2 else 1
    }

    fun lookupCallerId(phoneNumber: String): CallerIdLookupResult? {
        val clean = normalizeDigits(phoneNumber)
        if (clean.length < 4) return null

        val contact = currentContacts().firstOrNull { normalizeDigits(it.phoneNumber).endsWith(clean) || clean.endsWith(normalizeDigits(it.phoneNumber)) }
        if (contact != null) {
            return CallerIdLookupResult(
                phoneNumber = contact.phoneNumber,
                bestKnownName = contact.displayName,
                spamScore = if (contact.blocked) 90 else 0,
                communityReports = 0,
                category = if (contact.blocked) "Blocked Contact" else "Saved Contact",
                verifiedBusiness = true,
                savedByOthersTags = contact.savedByOthers,
            )
        }

        val userReports = (spamReportsState.value as? FirestoreState.Success)?.data.orEmpty()
        val matchingReport = userReports.firstOrNull { normalizeDigits(it.phoneNumber) == clean }
        if (matchingReport != null) {
            return CallerIdLookupResult(
                phoneNumber = matchingReport.phoneNumber,
                bestKnownName = matchingReport.reportedName.ifBlank { "Reported Caller" },
                spamScore = matchingReport.spamScore.toInt(),
                communityReports = 1,
                category = matchingReport.category.replace("_", " ").replaceFirstChar { it.uppercase() },
                verifiedBusiness = matchingReport.category == "verified_business",
                savedByOthersTags = listOf(matchingReport.category),
            )
        }

        return MockSeedData.communityCallerIdDirectory.firstOrNull { entry ->
            val target = normalizeDigits(entry.phoneNumber)
            target.contains(clean) || clean.contains(target)
        }
    }

    fun matchT9Contacts(queryDigits: String): List<ContactRecord> {
        if (queryDigits.isBlank()) return emptyList()
        val cleanDigits = queryDigits.filter { it.isDigit() }
        return currentContacts().filter { contact ->
            val phoneMatch = normalizeDigits(contact.phoneNumber).contains(cleanDigits)
            val t9Name = contact.displayName.lowercase().map { charToT9(it) }.joinToString("")
            val t9Match = cleanDigits.isNotEmpty() && t9Name.contains(cleanDigits)
            phoneMatch || t9Match
        }
    }

    fun startOutgoingCall(
        contactName: String,
        phoneNumber: String,
        isVideo: Boolean,
        photoUri: String = "",
    ) {
        val matchedContact = currentContacts().firstOrNull { normalizeDigits(it.phoneNumber) == normalizeDigits(phoneNumber) }
        val lookup = lookupCallerId(phoneNumber)
        val bg = CallBackgroundStyle.entries.firstOrNull { it.title == matchedContact?.callBackground }
            ?: CallBackgroundStyle.MIDNIGHT_BLUE

        val resolvedName = matchedContact?.displayName
            ?: contactName.ifBlank { lookup?.bestKnownName ?: phoneNumber }

        _activeCall.value = ActiveCallSession(
            contactName = resolvedName,
            phoneNumber = phoneNumber,
            photoUri = matchedContact?.photoUri?.ifBlank { photoUri } ?: photoUri,
            callerTag = lookup?.category ?: "Callix HD",
            spamScore = lookup?.spamScore ?: 0,
            isVideoCall = isVideo,
            isIncomingRinging = false,
            callBackground = bg,
            customRingtone = matchedContact?.customRingtone ?: "Callix Pulse",
            vibrationPattern = matchedContact?.vibrationPattern ?: "Heartbeat",
            simSlot = _selectedSimSlot.value,
        )
        startCallTimer()

        val entry = CallLogEntry(
            id = "log_${System.currentTimeMillis()}",
            displayName = resolvedName,
            phoneNumber = phoneNumber,
            direction = CallDirection.OUTGOING,
            timestampLabel = "Just now",
            durationSeconds = 0,
            simSlot = _selectedSimSlot.value,
            spamScore = lookup?.spamScore ?: 0,
            callerTag = if (isVideo) "HD Video Call" else (lookup?.category ?: "Outgoing"),
            transcriptSample = "$resolvedName: Discussed project milestones, agreed to send follow-up deliverables by tomorrow afternoon, and confirmed next check-in.",
        )
        _callLogs.value = listOf(entry) + _callLogs.value
    }

    fun simulateIncomingCall(spamSample: Boolean) {
        val session = if (spamSample) {
            ActiveCallSession(
                contactName = "Auto Warranty Robocaller",
                phoneNumber = "+1 888 555 0194",
                callerTag = "High Spam Risk · 1,420 reports",
                spamScore = 96,
                isVideoCall = false,
                isIncomingRinging = true,
                callBackground = CallBackgroundStyle.CRIMSON_GLASS,
                simSlot = 1,
            )
        } else {
            val contact = currentContacts().firstOrNull()
            val bg = CallBackgroundStyle.entries.firstOrNull { it.title == contact?.callBackground }
                ?: CallBackgroundStyle.AURORA
            ActiveCallSession(
                contactName = contact?.displayName ?: "Amira Mansour",
                phoneNumber = contact?.phoneNumber ?: "+971 50 391 8820",
                photoUri = contact?.photoUri ?: "",
                callerTag = "Verified Callix Contact",
                spamScore = 0,
                isVideoCall = true,
                isIncomingRinging = true,
                callBackground = bg,
                customRingtone = contact?.customRingtone ?: "Electric Horizon",
                vibrationPattern = contact?.vibrationPattern ?: "Heartbeat",
                simSlot = 2,
            )
        }
        _activeCall.value = session
    }

    fun acceptIncomingCall() {
        val current = _activeCall.value ?: return
        _activeCall.value = current.copy(isIncomingRinging = false)
        startCallTimer()
        val entry = CallLogEntry(
            id = "log_${System.currentTimeMillis()}",
            displayName = current.contactName,
            phoneNumber = current.phoneNumber,
            direction = CallDirection.INCOMING,
            timestampLabel = "Just now",
            durationSeconds = 0,
            simSlot = current.simSlot,
            spamScore = current.spamScore,
            callerTag = current.callerTag,
            transcriptSample = "${current.contactName}: Confirmed schedule, shared action items for the team, and requested a summary email.",
        )
        _callLogs.value = listOf(entry) + _callLogs.value
    }

    fun declineIncomingCall(quickReplyText: String? = null) {
        val current = _activeCall.value ?: return
        callTimerJob?.cancel()
        voiceChangerEngine.stop()
        _activeCall.value = null
        val entry = CallLogEntry(
            id = "log_${System.currentTimeMillis()}",
            displayName = current.contactName,
            phoneNumber = current.phoneNumber,
            direction = if (current.spamScore >= 70) CallDirection.SPAM_BLOCKED else CallDirection.MISSED,
            timestampLabel = "Just now",
            durationSeconds = 0,
            simSlot = current.simSlot,
            spamScore = current.spamScore,
            callerTag = current.callerTag,
        )
        _callLogs.value = listOf(entry) + _callLogs.value
        if (!quickReplyText.isNullOrBlank()) {
            sendOrCreateSms(current.contactName, current.phoneNumber, quickReplyText)
            _statusBanner.value = "Quick reply sent to ${current.contactName}"
        }
    }

    fun endActiveCall(generateSummaryAfter: Boolean = false) {
        val current = _activeCall.value ?: return
        callTimerJob?.cancel()
        voiceChangerEngine.stop()
        _activeCall.value = null

        val logs = _callLogs.value.toMutableList()
        if (logs.isNotEmpty() && logs.first().phoneNumber == current.phoneNumber) {
            logs[0] = logs[0].copy(durationSeconds = current.elapsedSeconds.coerceAtLeast(12))
            _callLogs.value = logs
        }

        if (generateSummaryAfter) {
            generateAiCallSummary(
                contactName = current.contactName,
                phoneNumber = current.phoneNumber,
                transcript = "Call with ${current.contactName} (${current.phoneNumber}) lasted ${current.elapsedSeconds}s. " +
                    "Participants reviewed project status, confirmed delivery schedule for Friday, and agreed to share follow-up notes on Callix.",
            )
        }
    }

    fun toggleMute() {
        _activeCall.value = _activeCall.value?.let { it.copy(muted = !it.muted) }
    }

    fun toggleSpeaker() {
        _activeCall.value = _activeCall.value?.let { it.copy(speakerOn = !it.speakerOn) }
    }

    fun toggleCameraFacing() {
        _activeCall.value = _activeCall.value?.let { it.copy(frontCamera = !it.frontCamera) }
    }

    fun toggleVideoMode() {
        _activeCall.value = _activeCall.value?.let { it.copy(isVideoCall = !it.isVideoCall) }
    }

    fun toggleScreenShare() {
        _activeCall.value = _activeCall.value?.let { it.copy(screenSharing = !it.screenSharing) }
    }

    fun togglePipMode() {
        _activeCall.value = _activeCall.value?.let { it.copy(pipMode = !it.pipMode) }
    }

    fun toggleCallRecording() {
        _activeCall.value = _activeCall.value?.let { it.copy(recording = !it.recording) }
    }

    fun selectVoicePreset(preset: VoicePreset) {
        _activeCall.value = _activeCall.value?.copy(
            voicePreset = preset,
            pitchSlider = preset.pitchFactor,
        )
        voiceChangerEngine.updateParameters(preset, preset.pitchFactor)
    }

    fun updatePitchSlider(pitch: Float) {
        val current = _activeCall.value ?: return
        _activeCall.value = current.copy(pitchSlider = pitch)
        voiceChangerEngine.updateParameters(current.voicePreset, pitch)
    }

    fun toggleLiveMicVoicePreview(hasAudioPermission: Boolean) {
        if (!hasAudioPermission) {
            _statusBanner.value = "Microphone permission is required for live voice modulation."
            return
        }
        if (voiceChangerEngine.isLiveAudioActive.value) {
            voiceChangerEngine.stop()
        } else {
            val current = _activeCall.value
            if (current != null) {
                voiceChangerEngine.updateParameters(current.voicePreset, current.pitchSlider)
            }
            voiceChangerEngine.startLivePreview(viewModelScope)
        }
    }

    private fun startCallTimer() {
        callTimerJob?.cancel()
        callTimerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                _activeCall.value = _activeCall.value?.let {
                    if (!it.isIncomingRinging) it.copy(elapsedSeconds = it.elapsedSeconds + 1) else it
                }
            }
        }
    }

    fun generateAiCallSummary(
        contactName: String,
        phoneNumber: String,
        transcript: String,
    ) {
        viewModelScope.launch {
            _aiSummaryState.value = AiSummaryUiState.Loading
            try {
                val result = aiRepository.summarizeCall(
                    contactName = contactName,
                    phoneNumber = phoneNumber,
                    transcript = transcript,
                    languageCode = currentProfile().languageCode,
                )
                _aiSummaryState.value = AiSummaryUiState.Success(
                    contactName = contactName,
                    phoneNumber = phoneNumber,
                    summaryText = result.summaryText,
                    actionItems = result.actionItems,
                    sentiment = result.sentiment,
                )
                val saveRes = repository.saveAiCallSummary(
                    contactName = contactName,
                    phoneNumber = phoneNumber,
                    transcriptSnippet = transcript,
                    summaryText = result.summaryText,
                    actionItems = result.actionItems,
                    sentiment = result.sentiment,
                )
                if (saveRes.isFailure) {
                    _statusBanner.value = "Summary generated, but cloud save failed."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Call Summary failed", e)
                _aiSummaryState.value = AiSummaryUiState.Error(
                    e.localizedMessage ?: "Unable to generate AI call summary."
                )
            }
        }
    }

    fun dismissAiSummary() {
        _aiSummaryState.value = AiSummaryUiState.Idle
    }

    fun deleteCallLog(logId: String) {
        _callLogs.value = _callLogs.value.filterNot { it.id == logId }
    }

    fun saveContact(contact: ContactRecord) {
        viewModelScope.launch {
            val res = repository.upsertContact(contact)
            _statusBanner.value = if (res.isSuccess) "Contact saved" else (res.exceptionOrNull()?.localizedMessage ?: "Could not save contact")
        }
    }

    fun toggleContactFavorite(contact: ContactRecord) {
        saveContact(contact.copy(favorite = !contact.favorite))
    }

    fun deleteContact(contactId: String) {
        viewModelScope.launch {
            val res = repository.deleteContact(contactId)
            _statusBanner.value = if (res.isSuccess) "Contact deleted" else "Failed to delete contact"
        }
    }

    fun blockNumber(phoneNumber: String, label: String, reason: String) {
        viewModelScope.launch {
            val res = repository.blockNumber(phoneNumber, label, reason)
            _statusBanner.value = if (res.isSuccess) "Blocked $phoneNumber" else "Failed to block number"
        }
    }

    fun unblockNumber(blockId: String) {
        viewModelScope.launch {
            val res = repository.unblockNumber(blockId)
            _statusBanner.value = if (res.isSuccess) "Number unblocked" else "Failed to unblock"
        }
    }

    fun submitSpamReport(phoneNumber: String, reportedName: String, category: String, score: Int, comment: String) {
        viewModelScope.launch {
            val res = repository.submitSpamReport(phoneNumber, reportedName, category, score, comment)
            _statusBanner.value = if (res.isSuccess) "Community spam report submitted" else "Could not submit report"
        }
    }

    fun scheduleReminder(contactName: String, phoneNumber: String, delayMinutes: Int, note: String) {
        viewModelScope.launch {
            val whenMillis = System.currentTimeMillis() + delayMinutes * 60_000L
            val res = repository.addCallReminder(contactName, phoneNumber, whenMillis, note)
            _statusBanner.value = if (res.isSuccess) "Callback reminder scheduled" else "Could not schedule reminder"
        }
    }

    fun toggleReminder(reminder: CallReminder) {
        viewModelScope.launch {
            repository.toggleReminderCompleted(reminder.id, !reminder.completed)
        }
    }

    fun sendOrCreateSms(senderName: String, phoneNumber: String, body: String) {
        if (body.isBlank()) return
        val newMsg = SmsMessage(
            id = "msg_${System.currentTimeMillis()}",
            text = body.trim(),
            timeLabel = "Now",
            fromMe = true,
        )
        val threads = _smsThreads.value.toMutableList()
        val idx = threads.indexOfFirst { normalizeDigits(it.phoneNumber) == normalizeDigits(phoneNumber) }
        if (idx >= 0) {
            val existing = threads[idx]
            threads[idx] = existing.copy(
                lastMessage = newMsg.text,
                timeLabel = "Now",
                unreadCount = 0,
                messages = existing.messages + newMsg,
            )
        } else {
            threads.add(
                0,
                SmsThread(
                    id = "sms_${System.currentTimeMillis()}",
                    senderName = senderName.ifBlank { phoneNumber },
                    phoneNumber = phoneNumber,
                    lastMessage = newMsg.text,
                    timeLabel = "Now",
                    unreadCount = 0,
                    spamFlagged = false,
                    spamScore = 0,
                    messages = listOf(newMsg),
                ),
            )
        }
        _smsThreads.value = threads
    }

    fun markSmsThreadRead(threadId: String) {
        _smsThreads.value = _smsThreads.value.map {
            if (it.id == threadId) it.copy(unreadCount = 0) else it
        }
    }

    fun toggleSmsSpam(threadId: String) {
        _smsThreads.value = _smsThreads.value.map {
            if (it.id == threadId) it.copy(spamFlagged = !it.spamFlagged) else it
        }
    }

    fun deleteSmsThread(threadId: String) {
        _smsThreads.value = _smsThreads.value.filterNot { it.id == threadId }
    }

    fun updateSettings(updates: Map<String, Any>) {
        viewModelScope.launch {
            val res = repository.updateProfileSettings(updates)
            if (res.isFailure) {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to update settings"
            }
        }
    }

    fun subscribeToPlan(plan: SubscriptionPlan) {
        updateSettings(mapOf("subscriptionTier" to plan.tierId))
        _statusBanner.value = "Activated ${plan.title}"
    }

    fun restorePurchases() {
        updateSettings(mapOf("subscriptionTier" to "yearly"))
        _statusBanner.value = "Restored Callix Pro Yearly subscription"
    }

    fun triggerCloudBackup() {
        viewModelScope.launch {
            repository.updateProfileSettings(mapOf("callerIdEnabled" to currentProfile().callerIdEnabled))
            _lastBackupLabel.value = "Backed up to Callix Cloud just now"
            _statusBanner.value = "Cloud backup completed"
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    override fun onCleared() {
        super.onCleared()
        callTimerJob?.cancel()
        voiceChangerEngine.stop()
    }

    private fun normalizeDigits(raw: String): String = raw.filter { it.isDigit() }

    private fun charToT9(c: Char): Char = when (c) {
        'a', 'b', 'c' -> '2'
        'd', 'e', 'f' -> '3'
        'g', 'h', 'i' -> '4'
        'j', 'k', 'l' -> '5'
        'm', 'n', 'o' -> '6'
        'p', 'q', 'r', 's' -> '7'
        't', 'u', 'v' -> '8'
        'w', 'x', 'y', 'z' -> '9'
        else -> c
    }

    private companion object {
        const val TAG = "CallixVM"
    }
}
