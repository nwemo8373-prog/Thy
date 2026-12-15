package com.example.ui.viewmodel

import android.content.Context
import android.telecom.Call
import android.telecom.CallAudioState
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiCallSummaryRepository
import com.example.data.CallixRepository
import com.example.data.DeviceTelecomHelper
import com.example.data.MockSeedData
import com.example.data.VoiceChangerEngine
import com.example.data.cache.BlockedNumberEntity
import com.example.data.cache.CallixAppSettings
import com.example.data.cache.CallixCacheDao
import com.example.data.cache.CallixSettingsDataStore
import com.example.data.cache.ConnectivityMonitor
import com.example.data.cache.ContactCustomizationEntity
import com.example.data.cache.CustomVoicePreset
import com.example.data.cache.SettingsSection
import com.example.data.cache.toCachedEntity
import com.example.data.cache.toDomainModel
import com.example.data.device.CallRecordingHelper
import com.example.data.device.DeviceCallLogProvider
import com.example.data.device.DeviceContactsProvider
import com.example.data.device.DeviceSmsProvider
import com.example.data.network.CallerIdLookupRepository
import com.example.data.network.WebRtcSignalingRepository
import com.example.domain.model.ActiveCallSession
import com.example.domain.model.AiCallSummary
import com.example.domain.model.AudioOutputRoute
import com.example.domain.model.BlockedNumber
import com.example.domain.model.CallBackgroundStyle
import com.example.domain.model.CallDirection
import com.example.domain.model.CallLogEntry
import com.example.domain.model.CallReminder
import com.example.domain.model.CallViaOption
import com.example.domain.model.CallerIdLookupResult
import com.example.domain.model.ContactRecord
import com.example.domain.model.DuplicateMergeSuggestion
import com.example.domain.model.SimSlot
import com.example.domain.model.SmsMessage
import com.example.domain.model.SmsThread
import com.example.domain.model.SpamReport
import com.example.domain.model.SubscriptionPlan
import com.example.domain.model.UserProfile
import com.example.domain.model.VoicePreset
import com.example.telecom.ActiveTelecomBridge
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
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
    private val cacheDao: CallixCacheDao? = null,
    private val settingsStore: CallixSettingsDataStore? = null,
    private val connectivityMonitor: ConnectivityMonitor? = null,
    private val appContext: Context? = null,
    private val callerIdApiRepository: CallerIdLookupRepository? = null,
    private val webRtcSignalingRepository: WebRtcSignalingRepository? = null,
    private val callRecordingHelper: CallRecordingHelper? = null,
    private val currentUserId: String,
    private val userDisplayName: String,
    private val userEmail: String,
) : ViewModel() {

    val voiceChangerEngine = VoiceChangerEngine()
    val isLiveMicActive: StateFlow<Boolean> = voiceChangerEngine.isLiveAudioActive
    val micLevel: StateFlow<Float> = voiceChangerEngine.micLevel

    val appSettings: StateFlow<CallixAppSettings> = (settingsStore?.settingsFlow
        ?: MutableStateFlow(CallixAppSettings()))
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CallixAppSettings())

    val isOnline: StateFlow<Boolean> = connectivityMonitor?.isOnline ?: MutableStateFlow(true)

    private val _syncStatusLabel = MutableStateFlow("Synced")
    val syncStatusLabel: StateFlow<String> = _syncStatusLabel.asStateFlow()

    val profileState: StateFlow<FirestoreState<UserProfile?>> = repository.observeProfile(currentUserId)
        .asUiState("Failed to load profile")

    private val remoteContactsFlow = repository.observeContacts(currentUserId)
    private val cachedContactsFlow = cacheDao?.observeContacts(currentUserId)
        ?.map { list -> list.map { it.toDomainModel() } }
        ?: MutableStateFlow(emptyList())

    private val _deviceContacts = MutableStateFlow<List<ContactRecord>?>(null)

    val contactsState: StateFlow<FirestoreState<List<ContactRecord>>> = combine(
        remoteContactsFlow.catch { emit(emptyList()) },
        cachedContactsFlow,
        _deviceContacts,
        isOnline,
    ) { remote, cached, device, online ->
        val list = when {
            device != null -> device
            online && remote.isNotEmpty() -> remote
            else -> cached.ifEmpty { remote }
        }
        FirestoreState.Success(list.sortedBy { it.displayName.lowercase() }) as FirestoreState<List<ContactRecord>>
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), FirestoreState.Loading)

    val mergeSuggestions: StateFlow<List<DuplicateMergeSuggestion>> = contactsState
        .map { state ->
            val items = (state as? FirestoreState.Success)?.data.orEmpty()
            DeviceContactsProvider.findSmartMergeSuggestions(items)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val blockedState: StateFlow<FirestoreState<List<BlockedNumber>>> = repository.observeBlockedNumbers(currentUserId)
        .asUiState("Failed to load blocked list")

    val remindersState: StateFlow<FirestoreState<List<CallReminder>>> = repository.observeReminders(currentUserId)
        .asUiState("Failed to load reminders")

    val aiSummariesState: StateFlow<FirestoreState<List<AiCallSummary>>> = repository.observeAiSummaries(currentUserId)
        .asUiState("Failed to load AI summaries")

    val spamReportsState: StateFlow<FirestoreState<List<SpamReport>>> = repository.observeSpamReports(currentUserId)
        .asUiState("Failed to load spam reports")

    private val _deviceCallLogs = MutableStateFlow<List<CallLogEntry>?>(null)
    private val _callLogs = MutableStateFlow(MockSeedData.initialCallLogs)
    private val cachedCallLogsFlow: Flow<List<CallLogEntry>> = cacheDao?.observeCallLogs(currentUserId)
        ?.map { entities -> if (entities.isEmpty()) _callLogs.value else entities.map { it.toDomainModel() } }
        ?: _callLogs
    val callLogs: StateFlow<List<CallLogEntry>> = combine(
        _deviceCallLogs,
        cachedCallLogsFlow,
    ) { device, cached ->
        device ?: cached
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), MockSeedData.initialCallLogs)

    private val _deviceSmsThreads = MutableStateFlow<List<SmsThread>?>(null)
    private val _smsThreads = MutableStateFlow(MockSeedData.initialSmsThreads)
    private val cachedSmsThreadsFlow: Flow<List<SmsThread>> = cacheDao?.observeSmsThreads(currentUserId)
        ?.map { entities -> if (entities.isEmpty()) _smsThreads.value else entities.map { it.toDomainModel() } }
        ?: _smsThreads
    val smsThreads: StateFlow<List<SmsThread>> = combine(
        _deviceSmsThreads,
        cachedSmsThreadsFlow,
    ) { device, cached ->
        device ?: cached
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), MockSeedData.initialSmsThreads)

    private val _deviceSimSlots = MutableStateFlow(MockSeedData.simSlots)
    val deviceSimSlots: StateFlow<List<SimSlot>> = _deviceSimSlots.asStateFlow()

    private val _remoteCallerIdCache = MutableStateFlow<Map<String, CallerIdLookupResult>>(emptyMap())

    private val _dialpadDigits = MutableStateFlow("")
    val dialpadDigits: StateFlow<String> = _dialpadDigits.asStateFlow()

    private val _selectedSimSlot = MutableStateFlow(1)
    val selectedSimSlot: StateFlow<Int> = _selectedSimSlot.asStateFlow()

    private val _selectedCallVia = MutableStateFlow(CallViaOption.SIM_1)
    val selectedCallVia: StateFlow<CallViaOption> = _selectedCallVia.asStateFlow()

    private val _activeCall = MutableStateFlow<ActiveCallSession?>(null)
    val activeCall: StateFlow<ActiveCallSession?> = _activeCall.asStateFlow()

    private val _aiSummaryState = MutableStateFlow<AiSummaryUiState>(AiSummaryUiState.Idle)
    val aiSummaryState: StateFlow<AiSummaryUiState> = _aiSummaryState.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _lastBackupLabel = MutableStateFlow("Synced moments ago")
    val lastBackupLabel: StateFlow<String> = _lastBackupLabel.asStateFlow()

    private var callTimerJob: Job? = null
    private var activeWebRtcRoomId: String? = null
    private var trackingSystemCall = false

    init {
        viewModelScope.launch {
            seedRoomCachesIfEmpty()
            val seedRes = repository.ensureInitialSeed(userDisplayName, userEmail)
            if (seedRes.isFailure) {
                _statusBanner.value = "Working in offline Room cache mode"
            }
            refreshAllDeviceData()
        }

        // Cache remote contacts into Room whenever received
        viewModelScope.launch {
            remoteContactsFlow
                .catch { /* keep cached */ }
                .collect { remoteList ->
                    if (remoteList.isNotEmpty() && cacheDao != null) {
                        val dirtyIds = cacheDao.getDirtyContacts(currentUserId).map { it.id }.toSet()
                        val toCache = remoteList.filterNot { it.id in dirtyIds }
                            .map { it.toCachedEntity(currentUserId, dirty = false) }
                        if (toCache.isNotEmpty()) {
                            cacheDao.upsertContacts(toCache)
                        }
                    }
                }
        }

        // Mirror repository blocklist into Room blocked_numbers for offline CallScreeningService
        viewModelScope.launch {
            blockedState.collect { st ->
                val list = (st as? FirestoreState.Success)?.data ?: return@collect
                val dao = cacheDao ?: return@collect
                list.forEach { b ->
                    val norm = normalizeDigits(b.phoneNumber)
                    if (norm.isNotBlank()) {
                        dao.upsertBlockedNumber(
                            BlockedNumberEntity(
                                normalizedNumber = norm,
                                phoneNumber = b.phoneNumber,
                                label = b.label,
                                reason = b.reason,
                            )
                        )
                    }
                }
            }
        }

        // Auto background sync when connectivity returns
        viewModelScope.launch {
            isOnline.collect { online ->
                if (!online) {
                    _syncStatusLabel.value = "Offline · Room Cached"
                } else {
                    syncPendingOfflineChanges()
                }
            }
        }

        // Observe real Telecom InCallService live calls
        viewModelScope.launch {
            ActiveTelecomBridge.callSnapshot.collect { snapshot ->
                if (snapshot == null) {
                    if (trackingSystemCall) {
                        trackingSystemCall = false
                        callTimerJob?.cancel()
                        callRecordingHelper?.stopRecording()
                        _activeCall.value = null
                        refreshDeviceCallLogs()
                    }
                    return@collect
                }
                trackingSystemCall = true
                val lookup = lookupCallerId(snapshot.phoneNumber)
                val existing = _activeCall.value
                val audioOutput = when (snapshot.audioRoute) {
                    CallAudioState.ROUTE_SPEAKER -> AudioOutputRoute.SPEAKER
                    CallAudioState.ROUTE_BLUETOOTH -> AudioOutputRoute.BLUETOOTH
                    CallAudioState.ROUTE_WIRED_HEADSET -> AudioOutputRoute.HEADSET
                    else -> AudioOutputRoute.EARPIECE
                }
                val session = ActiveCallSession(
                    contactName = lookup?.bestKnownName ?: snapshot.phoneNumber.ifBlank { "Incoming Call" },
                    phoneNumber = snapshot.phoneNumber,
                    callerTag = lookup?.category ?: "Carrier Telecom",
                    spamScore = lookup?.spamScore ?: 0,
                    isVideoCall = false,
                    isIncomingRinging = snapshot.isIncomingRinging,
                    elapsedSeconds = existing?.elapsedSeconds ?: 0,
                    muted = snapshot.isMuted,
                    speakerOn = audioOutput == AudioOutputRoute.SPEAKER,
                    onHold = snapshot.isOnHold,
                    audioOutput = audioOutput,
                    simSlot = _selectedSimSlot.value,
                    callVia = _selectedCallVia.value,
                    notes = existing?.notes.orEmpty(),
                    recording = callRecordingHelper?.isRecording == true,
                )
                _activeCall.value = session
                if (snapshot.state == Call.STATE_ACTIVE && callTimerJob?.isActive != true) {
                    startCallTimer()
                }
            }
        }

        // Observe live incoming SMS broadcasts
        viewModelScope.launch {
            ActiveTelecomBridge.incomingSmsSnippet.collect { pair ->
                val (sender, body) = pair ?: return@collect
                val matched = currentContacts().firstOrNull {
                    normalizeDigits(it.phoneNumber).takeLast(9) == normalizeDigits(sender).takeLast(9)
                }
                val newMsg = SmsMessage("rx_${System.currentTimeMillis()}", body, "Now", false)
                val list = _smsThreads.value.toMutableList()
                val idx = list.indexOfFirst { normalizeDigits(it.phoneNumber).takeLast(9) == normalizeDigits(sender).takeLast(9) }
                if (idx >= 0) {
                    val cur = list[idx]
                    list[idx] = cur.copy(lastMessage = body, timeLabel = "Now", unreadCount = cur.unreadCount + 1, messages = cur.messages + newMsg)
                } else {
                    list.add(
                        0,
                        SmsThread(
                            id = "sms_rx_${System.currentTimeMillis()}",
                            senderName = matched?.displayName ?: sender,
                            phoneNumber = sender,
                            lastMessage = body,
                            timeLabel = "Now",
                            unreadCount = 1,
                            spamFlagged = false,
                            spamScore = 0,
                            messages = listOf(newMsg),
                        )
                    )
                }
                _smsThreads.value = list
                refreshDeviceSms()
            }
        }
    }

    fun refreshAllDeviceData() {
        val ctx = appContext ?: return
        _deviceSimSlots.value = DeviceTelecomHelper.getDeviceSimSlots(ctx)
        viewModelScope.launch {
            syncDeviceContactsInternal(ctx)
            refreshDeviceCallLogsInternal(ctx)
            refreshDeviceSmsInternal(ctx)
        }
    }

    fun refreshDeviceCallLogs() {
        val ctx = appContext ?: return
        viewModelScope.launch { refreshDeviceCallLogsInternal(ctx) }
    }

    fun refreshDeviceSms() {
        val ctx = appContext ?: return
        viewModelScope.launch { refreshDeviceSmsInternal(ctx) }
    }

    private suspend fun syncDeviceContactsInternal(ctx: Context) {
        if (!DeviceContactsProvider.hasReadPermission(ctx)) return
        val customizations = cacheDao?.observeContactCustomizations()
            ?.first()
            ?.associateBy { it.normalizedNumber }
            ?: emptyMap()
        val realContacts = DeviceContactsProvider.loadDeviceContacts(ctx, currentUserId, customizations)
        if (realContacts.isNotEmpty()) {
            _deviceContacts.value = realContacts
            cacheDao?.upsertContacts(realContacts.map { it.toCachedEntity(currentUserId, dirty = false) })
        }
    }

    private suspend fun refreshDeviceCallLogsInternal(ctx: Context) {
        if (!DeviceCallLogProvider.hasReadPermission(ctx)) return
        val realLogs = DeviceCallLogProvider.loadCallLogs(ctx)
        if (realLogs.isNotEmpty()) {
            _deviceCallLogs.value = realLogs
            cacheDao?.upsertCallLogs(realLogs.map { it.toCachedEntity(currentUserId) })
        }
    }

    private suspend fun refreshDeviceSmsInternal(ctx: Context) {
        if (!DeviceSmsProvider.hasReadSmsPermission(ctx)) return
        val realThreads = DeviceSmsProvider.loadDeviceSmsThreads(ctx, currentContacts())
        if (realThreads.isNotEmpty()) {
            _deviceSmsThreads.value = realThreads
            cacheDao?.upsertSmsThreads(realThreads.map { it.toCachedEntity(currentUserId) })
        }
    }

    private suspend fun seedRoomCachesIfEmpty() {
        val dao = cacheDao ?: return
        if (dao.countCallLogs(currentUserId) == 0) {
            dao.upsertCallLogs(MockSeedData.initialCallLogs.map { it.toCachedEntity(currentUserId) })
        }
        if (dao.countSmsThreads(currentUserId) == 0) {
            dao.upsertSmsThreads(MockSeedData.initialSmsThreads.map { it.toCachedEntity(currentUserId) })
        }
    }

    suspend fun syncPendingOfflineChanges() {
        val dao = cacheDao ?: return
        _syncStatusLabel.value = "Syncing..."
        val dirtyContacts = dao.getDirtyContacts(currentUserId)
        val syncedIds = mutableListOf<String>()
        dirtyContacts.forEach { entity ->
            val res = repository.upsertContact(entity.toDomainModel())
            if (res.isSuccess) syncedIds.add(entity.id)
        }
        if (syncedIds.isNotEmpty()) {
            dao.markContactsSynced(currentUserId, syncedIds)
            _statusBanner.value = "Auto-synced ${syncedIds.size} offline changes"
        }
        _syncStatusLabel.value = "Online · Synced"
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
        if (_dialpadDigits.value.length < 22) _dialpadDigits.value += digit
    }

    fun deleteDialDigit() {
        if (_dialpadDigits.value.isNotEmpty()) _dialpadDigits.value = _dialpadDigits.value.dropLast(1)
    }

    fun clearDialDigits() {
        _dialpadDigits.value = ""
    }

    fun setDialDigits(number: String) {
        _dialpadDigits.value = number
    }

    fun toggleSimSlot() {
        val slots = _deviceSimSlots.value
        val maxIdx = slots.size.coerceAtLeast(2)
        val next = (_selectedSimSlot.value % maxIdx) + 1
        _selectedSimSlot.value = next
        _selectedCallVia.value = if (next == 1) CallViaOption.SIM_1 else CallViaOption.SIM_2
    }

    fun selectCallVia(option: CallViaOption) {
        _selectedCallVia.value = option
        if (option == CallViaOption.SIM_1) _selectedSimSlot.value = 1
        if (option == CallViaOption.SIM_2) _selectedSimSlot.value = 2
    }

    fun lookupCallerId(phoneNumber: String): CallerIdLookupResult? {
        val clean = normalizeDigits(phoneNumber)
        if (clean.length < 4) return null
        val geo = DeviceTelecomHelper.resolveCountryAndCarrier(phoneNumber)

        val contact = currentContacts().firstOrNull {
            val cDigits = normalizeDigits(it.phoneNumber)
            cDigits.isNotEmpty() && (cDigits.endsWith(clean) || clean.endsWith(cDigits))
        }
        if (contact != null) {
            return CallerIdLookupResult(
                phoneNumber = contact.phoneNumber,
                bestKnownName = contact.displayName,
                spamScore = if (contact.blocked) 90 else 0,
                communityReports = 0,
                category = if (contact.blocked) "Blocked Contact" else "Saved Contact",
                verifiedBusiness = true,
                savedByOthersTags = contact.savedByOthers,
                country = geo.country,
                carrier = geo.carrier,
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
                country = geo.country,
                carrier = geo.carrier,
            )
        }

        _remoteCallerIdCache.value[clean]?.let { return it }

        if (clean.length >= 7 && callerIdApiRepository != null) {
            viewModelScope.launch {
                val remote = callerIdApiRepository.lookupRemote(phoneNumber)
                if (remote != null) {
                    _remoteCallerIdCache.value = _remoteCallerIdCache.value + (clean to remote)
                }
            }
        }

        val dir = MockSeedData.communityCallerIdDirectory.firstOrNull { entry ->
            val target = normalizeDigits(entry.phoneNumber)
            target.contains(clean) || clean.contains(target)
        }
        return dir?.copy(country = geo.country, carrier = geo.carrier)
    }

    fun matchT9Contacts(queryDigits: String): List<ContactRecord> {
        if (queryDigits.isBlank()) return emptyList()
        val cleanDigits = queryDigits.filter { it.isDigit() }
        val lower = queryDigits.lowercase()
        return currentContacts().filter { contact ->
            val phoneMatch = cleanDigits.isNotEmpty() && normalizeDigits(contact.phoneNumber).contains(cleanDigits)
            val nameMatch = contact.displayName.lowercase().contains(lower)
            val t9Name = contact.displayName.lowercase().map { charToT9(it) }.joinToString("")
            val t9Match = cleanDigits.isNotEmpty() && t9Name.contains(cleanDigits)
            phoneMatch || nameMatch || t9Match
        }
    }

    fun startOutgoingCall(
        contactName: String,
        phoneNumber: String,
        isVideo: Boolean,
        photoUri: String = "",
    ) {
        val ctx = appContext
        if (_selectedCallVia.value == CallViaOption.WHATSAPP && !isVideo && ctx != null) {
            DeviceTelecomHelper.openWhatsApp(ctx, phoneNumber)
            return
        }

        val s = appSettings.value
        val matchedContact = currentContacts().firstOrNull { normalizeDigits(it.phoneNumber) == normalizeDigits(phoneNumber) }
        val lookup = lookupCallerId(phoneNumber)
        val geo = DeviceTelecomHelper.resolveCountryAndCarrier(phoneNumber)
        val bg = CallBackgroundStyle.entries.firstOrNull { it.title == matchedContact?.callBackground }
            ?: CallBackgroundStyle.MIDNIGHT_BLUE
        val resolvedName = matchedContact?.displayName ?: contactName.ifBlank { lookup?.bestKnownName ?: phoneNumber }
        val defaultPreset = VoicePreset.entries.firstOrNull { it.id == s.defaultVoicePresetId } ?: VoicePreset.NORMAL

        // Place real carrier call via TelecomManager when SIM 1 / SIM 2 is selected on device
        val isCarrierSimCall = !isVideo &&
            (_selectedCallVia.value == CallViaOption.SIM_1 || _selectedCallVia.value == CallViaOption.SIM_2)
        if (isCarrierSimCall && ctx != null) {
            val placed = DeviceTelecomHelper.placeRealTelecomCall(ctx, phoneNumber, _selectedSimSlot.value)
            if (placed && !DeviceTelecomHelper.isDefaultDialer(ctx)) {
                _statusBanner.value = "Dialing via SIM ${_selectedSimSlot.value}..."
                return
            }
        }

        // For Callix HD / Video / WebRTC or Default Dialer in-app UI
        if (isVideo || _selectedCallVia.value == CallViaOption.CALLIX_INTERNET) {
            val roomId = "room_${normalizeDigits(phoneNumber).takeLast(8)}_${System.currentTimeMillis()}"
            activeWebRtcRoomId = roomId
            viewModelScope.launch {
                webRtcSignalingRepository?.createOrJoinRoom(
                    roomId = roomId,
                    callerUid = currentUserId,
                    calleeNumber = phoneNumber,
                    sdpOfferStub = "v=0\no=callix ${System.currentTimeMillis()} IN IP4 0.0.0.0\ns=CallixHD",
                )
            }
        }

        _activeCall.value = ActiveCallSession(
            contactName = resolvedName,
            phoneNumber = phoneNumber,
            photoUri = matchedContact?.photoUri?.ifBlank { photoUri } ?: photoUri,
            callerTag = lookup?.category ?: "Callix HD",
            spamScore = lookup?.spamScore ?: 0,
            isVideoCall = isVideo,
            isIncomingRinging = false,
            callBackground = bg,
            customRingtone = matchedContact?.customRingtone ?: s.globalRingtone,
            vibrationPattern = matchedContact?.vibrationPattern ?: s.globalVibrationPattern,
            simSlot = _selectedSimSlot.value,
            callVia = _selectedCallVia.value,
            frontCamera = s.defaultFrontCamera,
            videoQuality = s.videoQuality,
            beautyFilter = s.beautyFilterDefault,
            backgroundBlur = s.backgroundBlurDefault,
            noiseCancellation = s.noiseCancellationDefault,
            voicePreset = defaultPreset,
            pitchSlider = defaultPreset.pitchFactor,
            speedSlider = defaultPreset.speedFactor,
            reverbSlider = defaultPreset.reverbAmount,
            formantSlider = defaultPreset.formantFactor,
            notes = matchedContact?.notes.orEmpty(),
            groupParticipants = if (isVideo) listOf(resolvedName) else emptyList(),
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
            callQuality = if (isVideo) "WebRTC ${s.videoQuality} · 16ms" else "HD Audio · 18ms",
            countryLabel = geo.country,
            carrierLabel = geo.carrier,
            callVia = _selectedCallVia.value.labelEn,
            transcriptSample = "$resolvedName: Call placed via ${_selectedCallVia.value.labelEn}.",
        )
        persistCallLogEntry(entry)
    }

    fun simulateIncomingCall(spamSample: Boolean) {
        val s = appSettings.value
        val session = if (spamSample) {
            ActiveCallSession(
                contactName = "Auto Warranty Robocaller",
                phoneNumber = "+1 888 555 0194",
                callerTag = "Suspected spam 96% · 1,420 reports",
                spamScore = 96,
                isVideoCall = false,
                isIncomingRinging = true,
                callBackground = CallBackgroundStyle.CRIMSON_GLASS,
                simSlot = 1,
                flashOnRing = s.flashOnRing,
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
                customRingtone = contact?.customRingtone ?: s.globalRingtone,
                vibrationPattern = contact?.vibrationPattern ?: s.globalVibrationPattern,
                simSlot = 2,
                flashOnRing = s.flashOnRing,
            )
        }
        _activeCall.value = session
    }

    fun acceptIncomingCall() {
        if (ActiveTelecomBridge.systemCall.value != null) {
            ActiveTelecomBridge.answerActiveCall()
        }
        val current = _activeCall.value ?: return
        val geo = DeviceTelecomHelper.resolveCountryAndCarrier(current.phoneNumber)
        _activeCall.value = current.copy(
            isIncomingRinging = false,
            groupParticipants = if (current.isVideoCall) listOf(current.contactName) else emptyList(),
        )
        startCallTimer()
        persistCallLogEntry(
            CallLogEntry(
                id = "log_${System.currentTimeMillis()}",
                displayName = current.contactName,
                phoneNumber = current.phoneNumber,
                direction = CallDirection.INCOMING,
                timestampLabel = "Just now",
                durationSeconds = 0,
                simSlot = current.simSlot,
                spamScore = current.spamScore,
                callerTag = current.callerTag,
                countryLabel = geo.country,
                carrierLabel = geo.carrier,
                callVia = if (current.isVideoCall) "Callix HD" else "SIM ${current.simSlot}",
                transcriptSample = "${current.contactName}: Answered incoming call.",
            )
        )
    }

    fun declineIncomingCall(quickReplyText: String? = null, remindMinutes: Int? = null) {
        if (ActiveTelecomBridge.systemCall.value != null) {
            ActiveTelecomBridge.declineOrDisconnectActiveCall()
        }
        val current = _activeCall.value ?: return
        callTimerJob?.cancel()
        voiceChangerEngine.stop()
        _activeCall.value = null
        val geo = DeviceTelecomHelper.resolveCountryAndCarrier(current.phoneNumber)
        persistCallLogEntry(
            CallLogEntry(
                id = "log_${System.currentTimeMillis()}",
                displayName = current.contactName,
                phoneNumber = current.phoneNumber,
                direction = if (current.spamScore >= 70) CallDirection.SPAM_BLOCKED else CallDirection.MISSED,
                timestampLabel = "Just now",
                durationSeconds = 0,
                simSlot = current.simSlot,
                spamScore = current.spamScore,
                callerTag = current.callerTag,
                countryLabel = geo.country,
                carrierLabel = geo.carrier,
            )
        )
        if (!quickReplyText.isNullOrBlank()) {
            sendOrCreateSms(current.contactName, current.phoneNumber, quickReplyText)
            _statusBanner.value = "Quick reply sent to ${current.contactName}"
        }
        if (remindMinutes != null) {
            scheduleReminder(current.contactName, current.phoneNumber, remindMinutes, "Callback reminder from declined call")
        }
    }

    fun blockAndReportActiveIncoming() {
        val current = _activeCall.value ?: return
        blockNumber(current.phoneNumber, current.contactName, "Blocked & reported from incoming screen")
        submitSpamReport(current.phoneNumber, current.contactName, "robocall", 95, "Spam call rejected")
        declineIncomingCall()
    }

    fun endActiveCall(generateSummaryAfter: Boolean = false) {
        if (ActiveTelecomBridge.systemCall.value != null) {
            ActiveTelecomBridge.declineOrDisconnectActiveCall()
        }
        activeWebRtcRoomId?.let { rid ->
            activeWebRtcRoomId = null
            viewModelScope.launch { webRtcSignalingRepository?.endRoom(rid) }
        }
        val recordedFile = callRecordingHelper?.stopRecording()
        if (recordedFile != null) {
            _statusBanner.value = "Call recording saved: ${recordedFile.name}"
        }

        val current = _activeCall.value ?: return
        callTimerJob?.cancel()
        voiceChangerEngine.stop()
        _activeCall.value = null

        val logs = callLogs.value.toMutableList()
        if (logs.isNotEmpty() && logs.first().phoneNumber == current.phoneNumber) {
            val updated = logs.first().copy(
                durationSeconds = current.elapsedSeconds.coerceAtLeast(1),
                recorded = current.recording || recordedFile != null,
                notes = current.notes,
            )
            persistCallLogEntry(updated)
        }

        if (generateSummaryAfter) {
            generateAiCallSummary(
                contactName = current.contactName,
                phoneNumber = current.phoneNumber,
                transcript = "Call with ${current.contactName} (${current.phoneNumber}) lasted ${current.elapsedSeconds}s. " +
                    (if (current.notes.isNotBlank()) "Notes: ${current.notes}. " else "") +
                    "Participants reviewed discussion items and next actions.",
            )
        }
    }

    // In-Call & Video Controls wired to ActiveTelecomBridge
    fun toggleMute() {
        val next = !(_activeCall.value?.muted ?: false)
        ActiveTelecomBridge.setMuted(next)
        _activeCall.value = _activeCall.value?.copy(muted = next)
    }

    fun toggleSpeaker() {
        val cur = _activeCall.value ?: return
        val next = !cur.speakerOn
        val route = if (next) AudioOutputRoute.SPEAKER else AudioOutputRoute.EARPIECE
        ActiveTelecomBridge.setAudioRoute(
            if (next) CallAudioState.ROUTE_SPEAKER else CallAudioState.ROUTE_EARPIECE
        )
        _activeCall.value = cur.copy(speakerOn = next, audioOutput = route)
    }

    fun selectAudioOutput(route: AudioOutputRoute) {
        val sysRoute = when (route) {
            AudioOutputRoute.SPEAKER -> CallAudioState.ROUTE_SPEAKER
            AudioOutputRoute.BLUETOOTH -> CallAudioState.ROUTE_BLUETOOTH
            AudioOutputRoute.HEADSET -> CallAudioState.ROUTE_WIRED_HEADSET
            AudioOutputRoute.EARPIECE -> CallAudioState.ROUTE_EARPIECE
        }
        ActiveTelecomBridge.setAudioRoute(sysRoute)
        _activeCall.value = _activeCall.value?.copy(audioOutput = route, speakerOn = route == AudioOutputRoute.SPEAKER)
    }

    fun toggleHold() {
        val cur = _activeCall.value ?: return
        val next = !cur.onHold
        ActiveTelecomBridge.setHold(next)
        _activeCall.value = cur.copy(onHold = next)
    }

    fun sendInCallDtmf(digit: Char) {
        ActiveTelecomBridge.sendDtmf(digit)
        DeviceTelecomHelper.playDtmfTone(digit)
    }

    fun addAndMergeCall() {
        _activeCall.value = _activeCall.value?.let {
            val nextCount = (it.mergedCallsCount + 1).coerceAtMost(8)
            val newName = "Guest #$nextCount"
            it.copy(mergedCallsCount = nextCount, groupParticipants = (it.groupParticipants + newName).distinct().take(8))
        }
        _statusBanner.value = "Call merged into conference"
    }

    fun updateActiveCallNotes(notes: String) {
        val current = _activeCall.value ?: return
        _activeCall.value = current.copy(notes = notes)
    }

    fun saveActiveCallNotesToContact() {
        val current = _activeCall.value ?: return
        val matched = currentContacts().firstOrNull { normalizeDigits(it.phoneNumber) == normalizeDigits(current.phoneNumber) }
        if (matched != null) {
            saveContact(matched.copy(notes = current.notes))
        } else {
            saveContact(ContactRecord(displayName = current.contactName, phoneNumber = current.phoneNumber, notes = current.notes))
        }
    }

    fun toggleCameraFacing() { _activeCall.value = _activeCall.value?.let { it.copy(frontCamera = !it.frontCamera) } }
    fun toggleCameraMute() { _activeCall.value = _activeCall.value?.let { it.copy(cameraMuted = !it.cameraMuted) } }
    fun toggleVideoMode() { _activeCall.value = _activeCall.value?.let { it.copy(isVideoCall = !it.isVideoCall) } }
    fun cycleVideoQuality() {
        val levels = listOf("Full HD", "HD 720p", "Data Saver")
        _activeCall.value = _activeCall.value?.let {
            val next = levels[(levels.indexOf(it.videoQuality) + 1) % levels.size]
            it.copy(videoQuality = next)
        }
    }
    fun toggleBeautyFilter() { _activeCall.value = _activeCall.value?.let { it.copy(beautyFilter = !it.beautyFilter) } }
    fun toggleBackgroundBlur() { _activeCall.value = _activeCall.value?.let { it.copy(backgroundBlur = !it.backgroundBlur) } }
    fun toggleLowLightBoost() { _activeCall.value = _activeCall.value?.let { it.copy(lowLightBoost = !it.lowLightBoost) } }
    fun toggleNoiseCancellation() { _activeCall.value = _activeCall.value?.let { it.copy(noiseCancellation = !it.noiseCancellation) } }
    fun toggleScreenShare() { _activeCall.value = _activeCall.value?.let { it.copy(screenSharing = !it.screenSharing) } }
    fun toggleRaiseHand() { _activeCall.value = _activeCall.value?.let { it.copy(handRaised = !it.handRaised) } }
    fun togglePoorNetworkMode() {
        _activeCall.value = _activeCall.value?.let {
            val poor = !it.poorNetworkMode
            it.copy(
                poorNetworkMode = poor,
                isVideoCall = if (poor) false else true,
                signalBars = if (poor) 1 else 4,
            )
        }
    }
    fun addGroupParticipant(name: String) {
        _activeCall.value = _activeCall.value?.let {
            if (it.groupParticipants.size >= 8) it
            else it.copy(groupParticipants = it.groupParticipants + name, isVideoCall = true)
        }
    }
    fun togglePipMode() { _activeCall.value = _activeCall.value?.let { it.copy(pipMode = !it.pipMode) } }

    fun toggleCallRecording() {
        val cur = _activeCall.value ?: return
        val helper = callRecordingHelper
        if (helper == null) {
            _activeCall.value = cur.copy(recording = !cur.recording)
            return
        }
        if (cur.recording) {
            val file = helper.stopRecording()
            _activeCall.value = cur.copy(recording = false)
            _statusBanner.value = if (file != null) "Recording saved (${file.name})" else "Recording stopped"
        } else {
            val res = helper.startRecording(cur.phoneNumber)
            if (res.isSuccess) {
                _activeCall.value = cur.copy(recording = true)
                _statusBanner.value = "Recording started — announce consent where legally required"
            } else {
                _statusBanner.value = res.exceptionOrNull()?.message ?: "Call recording blocked on this OS build"
            }
        }
    }

    // Voice Changer Controls
    fun selectVoicePreset(preset: VoicePreset) {
        _activeCall.value = _activeCall.value?.copy(
            voicePreset = preset,
            pitchSlider = preset.pitchFactor,
            speedSlider = preset.speedFactor,
            reverbSlider = preset.reverbAmount,
            formantSlider = preset.formantFactor,
        )
        voiceChangerEngine.updateParameters(preset, preset.pitchFactor, preset.speedFactor, preset.reverbAmount, preset.formantFactor)
    }

    fun updateVoiceSliders(
        pitch: Float? = null,
        speed: Float? = null,
        reverb: Float? = null,
        formant: Float? = null,
    ) {
        val cur = _activeCall.value ?: return
        val next = cur.copy(
            pitchSlider = pitch ?: cur.pitchSlider,
            speedSlider = speed ?: cur.speedSlider,
            reverbSlider = reverb ?: cur.reverbSlider,
            formantSlider = formant ?: cur.formantSlider,
        )
        _activeCall.value = next
        voiceChangerEngine.updateParameters(next.voicePreset, next.pitchSlider, next.speedSlider, next.reverbSlider, next.formantSlider)
    }

    fun toggleEarphonePreview() {
        _activeCall.value = _activeCall.value?.let { it.copy(earphonePreview = !it.earphonePreview) }
    }

    fun saveCustomVoicePreset(name: String) {
        val cur = _activeCall.value ?: return
        val cleanName = name.trim().ifBlank { "Custom Voice" }
        val custom = CustomVoicePreset(
            id = "custom_${System.currentTimeMillis()}",
            name = cleanName,
            pitch = cur.pitchSlider,
            speed = cur.speedSlider,
            reverb = cur.reverbSlider,
            formant = cur.formantSlider,
        )
        viewModelScope.launch {
            settingsStore?.update { it.copy(customVoicePresets = (it.customVoicePresets + custom).takeLast(6)) }
            _statusBanner.value = "Saved voice preset '$cleanName'"
        }
    }

    fun applyCustomVoicePreset(preset: CustomVoicePreset) {
        val cur = _activeCall.value ?: return
        val next = cur.copy(
            pitchSlider = preset.pitch,
            speedSlider = preset.speed,
            reverbSlider = preset.reverb,
            formantSlider = preset.formant,
        )
        _activeCall.value = next
        voiceChangerEngine.updateParameters(next.voicePreset, next.pitchSlider, next.speedSlider, next.reverbSlider, next.formantSlider)
    }

    fun toggleLiveMicVoicePreview(hasAudioPermission: Boolean) {
        if (!hasAudioPermission) {
            _statusBanner.value = "Microphone permission is required for live voice modulation."
            return
        }
        if (voiceChangerEngine.isLiveAudioActive.value) {
            voiceChangerEngine.stop()
        } else {
            _activeCall.value?.let { cur ->
                voiceChangerEngine.updateParameters(cur.voicePreset, cur.pitchSlider, cur.speedSlider, cur.reverbSlider, cur.formantSlider)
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
                    if (!it.isIncomingRinging && !it.onHold) it.copy(elapsedSeconds = it.elapsedSeconds + 1) else it
                }
            }
        }
    }

    fun generateAiCallSummary(contactName: String, phoneNumber: String, transcript: String) {
        viewModelScope.launch {
            _aiSummaryState.value = AiSummaryUiState.Loading
            try {
                val result = aiRepository.summarizeCall(
                    contactName = contactName,
                    phoneNumber = phoneNumber,
                    transcript = transcript,
                    languageCode = appSettings.value.languageCode.ifBlank { currentProfile().languageCode },
                )
                _aiSummaryState.value = AiSummaryUiState.Success(
                    contactName = contactName,
                    phoneNumber = phoneNumber,
                    summaryText = result.summaryText,
                    actionItems = result.actionItems,
                    sentiment = result.sentiment,
                )
                repository.saveAiCallSummary(contactName, phoneNumber, transcript, result.summaryText, result.actionItems, result.sentiment)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Call Summary failed", e)
                _aiSummaryState.value = AiSummaryUiState.Error(e.localizedMessage ?: "Unable to generate AI call summary.")
            }
        }
    }

    fun dismissAiSummary() { _aiSummaryState.value = AiSummaryUiState.Idle }

    private fun persistCallLogEntry(entry: CallLogEntry) {
        val current = _callLogs.value.filterNot { it.id == entry.id }
        _callLogs.value = listOf(entry) + current
        viewModelScope.launch {
            cacheDao?.upsertCallLog(entry.toCachedEntity(currentUserId))
        }
    }

    fun updateCallLogNote(logId: String, note: String) {
        val target = callLogs.value.firstOrNull { it.id == logId } ?: return
        persistCallLogEntry(target.copy(notes = note))
        _statusBanner.value = "Call note updated"
    }

    fun deleteCallLog(logId: String) {
        _callLogs.value = _callLogs.value.filterNot { it.id == logId }
        _deviceCallLogs.value = _deviceCallLogs.value?.filterNot { it.id == logId }
        viewModelScope.launch {
            cacheDao?.deleteCallLog(currentUserId, logId)
            appContext?.let { ctx -> DeviceCallLogProvider.deleteCallLogEntry(ctx, logId) }
        }
    }

    fun bulkDeleteCallLogs(ids: List<String>) {
        val idSet = ids.toSet()
        _callLogs.value = _callLogs.value.filterNot { it.id in idSet }
        _deviceCallLogs.value = _deviceCallLogs.value?.filterNot { it.id in idSet }
        viewModelScope.launch {
            cacheDao?.deleteCallLogsByIds(currentUserId, ids)
            appContext?.let { ctx ->
                ids.forEach { id -> DeviceCallLogProvider.deleteCallLogEntry(ctx, id) }
            }
        }
        _statusBanner.value = "Deleted ${ids.size} call log entries"
    }

    fun applyAutoDeleteCallLogs(days: Int) {
        updateAppSettings { it.copy(autoDeleteCallLogsDays = days) }
        if (days > 0) {
            val cutoff = System.currentTimeMillis() - days * 86_400_000L
            _callLogs.value = _callLogs.value.filter { it.createdAtMillis >= cutoff }
            viewModelScope.launch { cacheDao?.deleteCallLogsOlderThan(currentUserId, cutoff) }
        }
    }

    fun buildCallLogsCsv(): String {
        val header = "Name,Phone,Direction,Time,DurationSec,SIM,Quality,Country,Carrier,SpamScore,Notes\n"
        val rows = callLogs.value.joinToString("\n") { c ->
            "\"${c.displayName}\",\"${c.phoneNumber}\",${c.direction.name},\"${c.timestampLabel}\",${c.durationSeconds},${c.simSlot},\"${c.callQuality}\",\"${c.countryLabel}\",\"${c.carrierLabel}\",${c.spamScore},\"${c.notes.replace("\"", "'")}\""
        }
        return header + rows
    }

    fun saveContact(contact: ContactRecord) {
        viewModelScope.launch {
            val norm = normalizeDigits(contact.phoneNumber)
            if (norm.isNotBlank()) {
                cacheDao?.upsertCustomization(
                    ContactCustomizationEntity(
                        normalizedNumber = norm,
                        customDisplayName = contact.displayName,
                        customRingtone = contact.customRingtone,
                        vibrationPattern = contact.vibrationPattern,
                        callBackground = contact.callBackground,
                        groupName = contact.groupName.ifBlank { "General" },
                        notes = contact.notes,
                    )
                )
            }
            val ctx = appContext
            if (ctx != null && contact.sourceContactId == null && DeviceContactsProvider.hasWritePermission(ctx)) {
                DeviceContactsProvider.insertDeviceContact(ctx, contact.displayName, contact.phoneNumber, contact.notes)
                syncDeviceContactsInternal(ctx)
            } else if (_deviceContacts.value != null) {
                _deviceContacts.value = _deviceContacts.value?.map { existing ->
                    if (existing.id == contact.id) contact else existing
                }
            }

            val entity = contact.toCachedEntity(currentUserId, dirty = !isOnline.value)
            cacheDao?.upsertContact(entity)
            if (isOnline.value) {
                val res = repository.upsertContact(contact)
                if (res.isSuccess) {
                    cacheDao?.markContactsSynced(currentUserId, listOf(entity.id))
                    _statusBanner.value = "Contact & customization saved"
                } else {
                    cacheDao?.upsertContact(entity.copy(dirtySync = true))
                    _statusBanner.value = "Saved offline — will sync automatically"
                }
            } else {
                _statusBanner.value = "Saved offline — will sync when online"
            }
        }
    }

    fun toggleContactFavorite(contact: ContactRecord) {
        val nextFav = !contact.favorite
        viewModelScope.launch {
            val ctx = appContext
            val srcId = contact.sourceContactId
            if (ctx != null && !srcId.isNullOrBlank()) {
                DeviceContactsProvider.setDeviceContactFavorite(ctx, srcId, nextFav)
            }
        }
        saveContact(contact.copy(favorite = nextFav))
    }

    fun deleteContact(contactId: String) {
        viewModelScope.launch {
            val target = currentContacts().firstOrNull { it.id == contactId }
            val ctx = appContext
            if (ctx != null && target?.sourceContactId != null) {
                DeviceContactsProvider.deleteDeviceContact(ctx, target.sourceContactId)
            }
            _deviceContacts.value = _deviceContacts.value?.filterNot { it.id == contactId }
            cacheDao?.deleteContact(currentUserId, contactId)
            val res = repository.deleteContact(contactId)
            _statusBanner.value = if (res.isSuccess) "Contact deleted" else "Deleted locally"
        }
    }

    fun mergeContacts(suggestion: DuplicateMergeSuggestion) {
        viewModelScope.launch {
            val mergedNotes = listOf(suggestion.primary.notes, suggestion.duplicate.notes)
                .filter { it.isNotBlank() }
                .distinct()
                .joinToString("\n")
            val mergedTags = (suggestion.primary.savedByOthers + suggestion.duplicate.savedByOthers).distinct()
            val merged = suggestion.primary.copy(
                favorite = suggestion.primary.favorite || suggestion.duplicate.favorite,
                notes = mergedNotes,
                savedByOthers = mergedTags,
                photoUri = suggestion.primary.photoUri.ifBlank { suggestion.duplicate.photoUri },
            )
            saveContact(merged)
            deleteContact(suggestion.duplicate.id)
            _statusBanner.value = "Merged ${suggestion.duplicate.displayName} into ${suggestion.primary.displayName}"
        }
    }

    fun blockNumber(phoneNumber: String, label: String, reason: String) {
        viewModelScope.launch {
            val norm = normalizeDigits(phoneNumber)
            if (norm.isNotBlank()) {
                cacheDao?.upsertBlockedNumber(
                    BlockedNumberEntity(
                        normalizedNumber = norm,
                        phoneNumber = phoneNumber,
                        label = label.ifBlank { "Blocked Caller" },
                        reason = reason.ifBlank { "Blocked by user" },
                    )
                )
            }
            val res = repository.blockNumber(phoneNumber, label, reason)
            _statusBanner.value = if (res.isSuccess) "Blocked $phoneNumber (CallScreening active)" else "Blocked in offline shield"
        }
    }

    fun unblockNumber(blockId: String) {
        viewModelScope.launch {
            val target = currentBlockedNumbers().firstOrNull { it.id == blockId }
            if (target != null) {
                cacheDao?.deleteBlockedByNormalized(normalizeDigits(target.phoneNumber))
            }
            val res = repository.unblockNumber(blockId)
            _statusBanner.value = if (res.isSuccess) "Number unblocked" else "Failed to unblock"
        }
    }

    fun submitSpamReport(phoneNumber: String, reportedName: String, category: String, score: Int, comment: String) {
        viewModelScope.launch {
            val res = repository.submitSpamReport(phoneNumber, reportedName, category, score, comment)
            callerIdApiRepository?.submitRemoteSpamReport(phoneNumber, reportedName, category, score, comment)
            _statusBanner.value = if (res.isSuccess) "Community spam report submitted" else "Could not submit report"
        }
    }

    fun scheduleReminder(contactName: String, phoneNumber: String, delayMinutes: Int, note: String) {
        viewModelScope.launch {
            val whenMillis = System.currentTimeMillis() + delayMinutes * 60_000L
            val res = repository.addCallReminder(contactName, phoneNumber, whenMillis, note)
            _statusBanner.value = if (res.isSuccess) "Callback reminder scheduled ($delayMinutes min)" else "Could not schedule reminder"
        }
    }

    fun toggleReminder(reminder: CallReminder) {
        viewModelScope.launch { repository.toggleReminderCompleted(reminder.id, !reminder.completed) }
    }

    fun sendOrCreateSms(senderName: String, phoneNumber: String, body: String) {
        if (body.isBlank()) return
        val ctx = appContext
        val sentOverCellular = if (ctx != null && DeviceSmsProvider.hasSendSmsPermission(ctx)) {
            DeviceSmsProvider.sendSmsMessage(ctx, phoneNumber, body.trim())
        } else {
            false
        }

        val newMsg = SmsMessage("msg_${System.currentTimeMillis()}", body.trim(), "Now", true)
        val currentThreads = smsThreads.value.toMutableList()
        val idx = currentThreads.indexOfFirst { normalizeDigits(it.phoneNumber) == normalizeDigits(phoneNumber) }
        val updatedThread = if (idx >= 0) {
            val existing = currentThreads[idx]
            existing.copy(lastMessage = newMsg.text, timeLabel = "Now", unreadCount = 0, messages = existing.messages + newMsg)
        } else {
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
            )
        }
        if (idx >= 0) currentThreads[idx] = updatedThread else currentThreads.add(0, updatedThread)
        _smsThreads.value = currentThreads
        if (_deviceSmsThreads.value != null) {
            _deviceSmsThreads.value = currentThreads
        }
        viewModelScope.launch { cacheDao?.upsertSmsThread(updatedThread.toCachedEntity(currentUserId)) }
        if (sentOverCellular) {
            _statusBanner.value = "SMS sent to $phoneNumber"
        }
    }

    fun markSmsThreadRead(threadId: String) {
        val target = smsThreads.value.firstOrNull { it.id == threadId } ?: return
        val updated = target.copy(unreadCount = 0)
        _smsThreads.value = smsThreads.value.map { if (it.id == threadId) updated else it }
        viewModelScope.launch { cacheDao?.upsertSmsThread(updated.toCachedEntity(currentUserId)) }
    }

    fun toggleSmsSpam(threadId: String) {
        val target = smsThreads.value.firstOrNull { it.id == threadId } ?: return
        val updated = target.copy(spamFlagged = !target.spamFlagged)
        _smsThreads.value = smsThreads.value.map { if (it.id == threadId) updated else it }
        viewModelScope.launch { cacheDao?.upsertSmsThread(updated.toCachedEntity(currentUserId)) }
    }

    fun deleteSmsThread(threadId: String) {
        _smsThreads.value = smsThreads.value.filterNot { it.id == threadId }
        viewModelScope.launch { cacheDao?.deleteSmsThread(currentUserId, threadId) }
    }

    fun updateSettings(updates: Map<String, Any>) {
        viewModelScope.launch {
            (updates["languageCode"] as? String)?.let { lang ->
                settingsStore?.update { it.copy(languageCode = lang) }
            }
            (updates["callerIdEnabled"] as? Boolean)?.let { en ->
                settingsStore?.update { it.copy(callerIdEnabled = en) }
            }
            (updates["blockUnknownCallers"] as? Boolean)?.let { blk ->
                settingsStore?.update { it.copy(blockUnknownCallers = blk) }
            }
            repository.updateProfileSettings(updates)
        }
    }

    fun updateAppSettings(transform: (CallixAppSettings) -> CallixAppSettings) {
        viewModelScope.launch {
            settingsStore?.update(transform)
        }
    }

    fun resetSettingsSection(section: SettingsSection) {
        viewModelScope.launch {
            settingsStore?.resetSectionToDefault(section)
            _statusBanner.value = "${section.titleEn} reset to default"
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
            val now = System.currentTimeMillis()
            settingsStore?.update { it.copy(lastBackupEpochMillis = now) }
            syncPendingOfflineChanges()
            repository.updateProfileSettings(mapOf("callerIdEnabled" to currentProfile().callerIdEnabled))
            _lastBackupLabel.value = "Backed up to Callix Cloud just now"
            _statusBanner.value = "Cloud backup completed"
        }
    }

    fun mergeDuplicateContacts() {
        viewModelScope.launch {
            val suggestions = mergeSuggestions.value
            if (suggestions.isEmpty()) {
                _statusBanner.value = "No duplicate contacts found"
            } else {
                suggestions.forEach { mergeContacts(it) }
            }
        }
    }

    fun showBanner(message: String) {
        _statusBanner.value = message
    }

    fun clearBanner() { _statusBanner.value = null }

    override fun onCleared() {
        super.onCleared()
        callTimerJob?.cancel()
        voiceChangerEngine.stop()
        callRecordingHelper?.stopRecording()
        connectivityMonitor?.release()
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
