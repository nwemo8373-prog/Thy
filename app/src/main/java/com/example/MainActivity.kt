package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.automirrored.outlined.Message
import androidx.compose.material.icons.filled.AccessTimeFilled
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.billing.PlayBillingManager
import com.example.core.auth.CallixSession
import com.example.core.auth.LocalAuthStore
import com.example.core.firebase.FirebaseAvailability
import com.example.core.firebase.attemptAutoSignIn
import com.example.core.firebase.configureAppCheck
import com.example.core.firebase.findActivity
import com.example.core.firebase.safeAuthStateFlow
import com.example.core.firebase.safeCurrentFirebaseUser
import com.example.core.firebase.signOutUser
import com.example.di.CallixContainer
import com.example.domain.model.CallixTab
import com.example.domain.model.UserProfile
import com.example.domain.model.stringsForLanguage
import com.example.ui.components.AiSummaryModalDialog
import com.example.ui.screens.ActiveCallHost
import com.example.ui.screens.CallixAuthScreen
import com.example.ui.screens.CinematicSplashOverlay
import com.example.ui.screens.ContactsScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.KeypadScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.PaywallScreen
import com.example.ui.screens.PermissionsFlowScreen
import com.example.ui.screens.RecentsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CallixBlack
import com.example.ui.theme.CallixCard
import com.example.ui.theme.CallixSeparator
import com.example.ui.theme.CallixTextPrimary
import com.example.ui.theme.CallixTextSecondary
import com.example.ui.theme.CallixTheme
import com.example.ui.viewmodel.CallixViewModel
import com.example.ui.viewmodel.FirestoreState

class MainActivity : ComponentActivity() {
    private var incomingNumberState by mutableStateOf("")
    private var incomingTabState by mutableStateOf(CallixTab.KEYPAD)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        configureAppCheck(this, intent)
        handleIncomingIntent(intent)

        enableEdgeToEdge()

        setContent {
            CallixTheme {
                CallixRoot(
                    initialPhoneNumber = incomingNumberState,
                    initialTab = incomingTabState,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val number = extractDialOrSmsNumber(intent).orEmpty()
        if (number.isNotBlank()) {
            incomingNumberState = number
        }
        val tabExtra = intent?.getStringExtra("callix_open_tab")
        val scheme = intent?.data?.scheme
        incomingTabState = when {
            tabExtra == "keypad" || scheme == "tel" -> CallixTab.KEYPAD
            scheme in listOf("sms", "smsto", "mms", "mmsto") -> CallixTab.MESSAGES
            else -> CallixTab.KEYPAD
        }
    }

    private fun extractDialOrSmsNumber(intent: Intent?): String? {
        val data = intent?.data ?: return null
        return when (data.scheme) {
            "tel", "sms", "smsto", "mms", "mmsto" -> data.schemeSpecificPart
            else -> null
        }
    }
}

@Composable
private fun CallixRoot(
    initialPhoneNumber: String,
    initialTab: CallixTab,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val localAuthStore = remember(context) { LocalAuthStore(context) }

    var showSplash by remember { mutableStateOf(true) }
    val firebaseUser by remember(context) { safeAuthStateFlow(context) }
        .collectAsStateWithLifecycle(initialValue = safeCurrentFirebaseUser(context))
    val localSession by localAuthStore.session.collectAsStateWithLifecycle()

    val activeSession: CallixSession? = firebaseUser?.let { fb ->
        CallixSession.FirebaseCloud(
            uid = fb.uid,
            displayName = fb.displayName ?: "Callix Member",
            email = fb.email ?: "",
        )
    } ?: localSession

    LaunchedEffect(Unit) {
        if (localSession == null && FirebaseAvailability.isFirebaseAvailable(context)) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope,
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CallixBlack),
    ) {
        if (activeSession == null) {
            CallixAuthScreen(
                localAuthStore = localAuthStore,
                onAuthSuccess = {},
            )
        } else {
            key(activeSession.uid, activeSession.isCloudBacked) {
                CallixAuthenticatedShell(
                    session = activeSession,
                    initialPhoneNumber = initialPhoneNumber,
                    initialTab = initialTab,
                    onSignOut = {
                        localAuthStore.signOut()
                        signOutUser(
                            context = context,
                            credentialManager = credentialManager,
                            scope = scope,
                        )
                    },
                )
            }
        }

        CinematicSplashOverlay(
            visible = showSplash,
            onFinished = { showSplash = false },
        )
    }
}

@Composable
private fun CallixAuthenticatedShell(
    session: CallixSession,
    initialPhoneNumber: String,
    initialTab: CallixTab,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val container = remember(context) { CallixContainer(context) }
    val uid = session.uid
    val viewModel: CallixViewModel = viewModel(
        key = "${uid}_${session.isCloudBacked}",
        factory = container.viewModelFactory(session),
    )

    val billingManager = remember(context, viewModel) {
        PlayBillingManager(context) { tierId, msg ->
            viewModel.updateSettings(mapOf("subscriptionTier" to tierId))
            viewModel.showBanner(msg)
        }
    }

    DisposableEffect(billingManager) {
        billingManager.connectAndQuery()
        onDispose { billingManager.release() }
    }

    LaunchedEffect(initialPhoneNumber) {
        if (initialPhoneNumber.isNotBlank()) {
            viewModel.setDialDigits(initialPhoneNumber)
        }
    }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val contactsState by viewModel.contactsState.collectAsStateWithLifecycle()
    val mergeSuggestions by viewModel.mergeSuggestions.collectAsStateWithLifecycle()
    val blockedState by viewModel.blockedState.collectAsStateWithLifecycle()
    val remindersState by viewModel.remindersState.collectAsStateWithLifecycle()
    val aiSummariesState by viewModel.aiSummariesState.collectAsStateWithLifecycle()
    val callLogs by viewModel.callLogs.collectAsStateWithLifecycle()
    val smsThreads by viewModel.smsThreads.collectAsStateWithLifecycle()
    val deviceSimSlots by viewModel.deviceSimSlots.collectAsStateWithLifecycle()
    val dialDigits by viewModel.dialpadDigits.collectAsStateWithLifecycle()
    val selectedSim by viewModel.selectedSimSlot.collectAsStateWithLifecycle()
    val selectedCallVia by viewModel.selectedCallVia.collectAsStateWithLifecycle()
    val activeCall by viewModel.activeCall.collectAsStateWithLifecycle()
    val aiSummaryUiState by viewModel.aiSummaryState.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val lastBackupLabel by viewModel.lastBackupLabel.collectAsStateWithLifecycle()
    val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val syncStatusLabel by viewModel.syncStatusLabel.collectAsStateWithLifecycle()
    val isLiveMicActive by viewModel.isLiveMicActive.collectAsStateWithLifecycle()
    val micLevel by viewModel.micLevel.collectAsStateWithLifecycle()

    val profile = (profileState as? FirestoreState.Success)?.data ?: UserProfile(
        userId = uid,
        displayName = session.displayName,
        email = session.email,
        phoneNumber = session.phoneNumber,
    )
    val contacts = (contactsState as? FirestoreState.Success)?.data.orEmpty()
    val blockedNumbers = (blockedState as? FirestoreState.Success)?.data.orEmpty()
    val reminders = (remindersState as? FirestoreState.Success)?.data.orEmpty()
    val aiSummaries = (aiSummariesState as? FirestoreState.Success)?.data.orEmpty()

    val effectiveLang = appSettings.languageCode.ifBlank { profile.languageCode }
    val strings = remember(effectiveLang) { stringsForLanguage(effectiveLang) }
    val layoutDir = if (strings.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    var activeTab by remember { mutableStateOf(initialTab) }
    var activeSmsThreadId by remember { mutableStateOf<String?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var showPaywall by remember { mutableStateOf(false) }
    var showPermissions by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        val msg = statusBanner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearBanner()
    }

    val isExpandedWidth = LocalConfiguration.current.screenWidthDp >= 720
    val isPro = profile.subscriptionTier != "free"

    CallixTheme(
        accentColorKey = appSettings.accentColorKey,
        fontSizeScale = appSettings.fontSizeScale,
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CallixBlack),
            ) {
                Scaffold(
                    containerColor = CallixBlack,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = {
                        SnackbarHost(snackbarHostState) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = CallixCard,
                                contentColor = CallixTextPrimary,
                                actionColor = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                    bottomBar = {
                        if (!isExpandedWidth && !showSettings && !showPaywall && !showPermissions) {
                            CallixBottomBar(
                                activeTab = activeTab,
                                strings = strings,
                                unreadSmsCount = smsThreads.sumOf { it.unreadCount },
                                onSelectTab = { tab ->
                                    activeTab = tab
                                    if (tab != CallixTab.MESSAGES) activeSmsThreadId = null
                                },
                            )
                        }
                    },
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        if (isExpandedWidth && !showSettings && !showPaywall && !showPermissions) {
                            CallixNavigationRail(
                                activeTab = activeTab,
                                strings = strings,
                                onSelectTab = { activeTab = it },
                            )
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            when (activeTab) {
                                CallixTab.FAVORITES -> FavoritesScreen(
                                    strings = strings,
                                    favorites = contacts.filter { it.favorite },
                                    reminders = reminders,
                                    selectedSimSlot = selectedSim,
                                    isPro = isPro,
                                    onToggleSim = viewModel::toggleSimSlot,
                                    onOpenSettings = { showSettings = true },
                                    onCallAudio = { c ->
                                        viewModel.startOutgoingCall(c.displayName, c.phoneNumber, false, c.photoUri)
                                    },
                                    onCallVideo = { c ->
                                        viewModel.startOutgoingCall(c.displayName, c.phoneNumber, true, c.photoUri)
                                    },
                                    onOpenContact = { activeTab = CallixTab.CONTACTS },
                                    onToggleReminder = viewModel::toggleReminder,
                                    onSimulateIncomingVerified = { viewModel.simulateIncomingCall(spamSample = false) },
                                    onSimulateIncomingSpam = { viewModel.simulateIncomingCall(spamSample = true) },
                                )

                                CallixTab.RECENTS -> RecentsScreen(
                                    strings = strings,
                                    callLogs = callLogs,
                                    reminders = reminders,
                                    aiSummaries = aiSummaries,
                                    appSettings = appSettings,
                                    isPro = isPro,
                                    onOpenSettings = { showSettings = true },
                                    onOpenPermissions = { showPermissions = true },
                                    onCallAudio = { entry ->
                                        viewModel.startOutgoingCall(entry.displayName, entry.phoneNumber, false, entry.photoUri)
                                    },
                                    onCallVideo = { entry ->
                                        viewModel.startOutgoingCall(entry.displayName, entry.phoneNumber, true, entry.photoUri)
                                    },
                                    onMessageEntry = { entry ->
                                        viewModel.sendOrCreateSms(entry.displayName, entry.phoneNumber, "")
                                        activeTab = CallixTab.MESSAGES
                                    },
                                    onDeleteEntry = viewModel::deleteCallLog,
                                    onBulkDelete = viewModel::bulkDeleteCallLogs,
                                    onUpdateNote = viewModel::updateCallLogNote,
                                    onApplyAutoDeleteDays = viewModel::applyAutoDeleteCallLogs,
                                    onBuildCsv = viewModel::buildCallLogsCsv,
                                    onBlockNumber = viewModel::blockNumber,
                                    onReportSpam = viewModel::submitSpamReport,
                                    onSummarizeCall = { entry ->
                                        viewModel.generateAiCallSummary(
                                            contactName = entry.displayName,
                                            phoneNumber = entry.phoneNumber,
                                            transcript = entry.transcriptSample.ifBlank {
                                                "Call with ${entry.displayName} (${entry.phoneNumber}) lasting ${entry.durationSeconds} seconds."
                                            },
                                        )
                                    },
                                    onToggleReminder = viewModel::toggleReminder,
                                    onScheduleReminder = viewModel::scheduleReminder,
                                )

                                CallixTab.CONTACTS -> ContactsScreen(
                                    strings = strings,
                                    contacts = contacts,
                                    mergeSuggestions = mergeSuggestions,
                                    isPro = isPro,
                                    profileViewsCount = profile.profileViewsCount,
                                    onOpenSettings = { showSettings = true },
                                    onOpenPermissions = { showPermissions = true },
                                    onOpenProfileViewers = {
                                        if (!isPro) showPaywall = true else showSettings = true
                                    },
                                    onSaveContact = viewModel::saveContact,
                                    onToggleFavorite = viewModel::toggleContactFavorite,
                                    onDeleteContact = viewModel::deleteContact,
                                    onMergeSuggestion = viewModel::mergeContacts,
                                    onCallAudio = { c ->
                                        viewModel.startOutgoingCall(c.displayName, c.phoneNumber, false, c.photoUri)
                                    },
                                    onCallVideo = { c ->
                                        viewModel.startOutgoingCall(c.displayName, c.phoneNumber, true, c.photoUri)
                                    },
                                    onMessageContact = { c ->
                                        val match = smsThreads.firstOrNull {
                                            it.phoneNumber.filter { ch -> ch.isDigit() } == c.phoneNumber.filter { ch -> ch.isDigit() }
                                        }
                                        activeSmsThreadId = match?.id
                                        activeTab = CallixTab.MESSAGES
                                    },
                                    onScheduleReminder = viewModel::scheduleReminder,
                                )

                                CallixTab.KEYPAD -> KeypadScreen(
                                    strings = strings,
                                    digits = dialDigits,
                                    selectedSimSlot = selectedSim,
                                    simSlots = deviceSimSlots,
                                    selectedCallVia = selectedCallVia,
                                    appSettings = appSettings,
                                    t9Matches = viewModel.matchT9Contacts(dialDigits),
                                    callerIdResult = viewModel.lookupCallerId(dialDigits),
                                    onDigitPress = viewModel::appendDialDigit,
                                    onDeleteDigit = viewModel::deleteDialDigit,
                                    onClearDigits = viewModel::clearDialDigits,
                                    onSelectNumber = viewModel::setDialDigits,
                                    onToggleSim = viewModel::toggleSimSlot,
                                    onSelectCallVia = viewModel::selectCallVia,
                                    onOpenSettings = { showSettings = true },
                                    onCallAudio = { name, num ->
                                        viewModel.startOutgoingCall(name, num, false)
                                    },
                                    onCallVideo = { name, num ->
                                        viewModel.startOutgoingCall(name, num, true)
                                    },
                                    onBlockNumber = viewModel::blockNumber,
                                    onReportSpam = viewModel::submitSpamReport,
                                )

                                CallixTab.MESSAGES -> MessagesScreen(
                                    strings = strings,
                                    threads = smsThreads,
                                    activeThreadId = activeSmsThreadId,
                                    isPro = isPro,
                                    onSelectThread = { id ->
                                        activeSmsThreadId = id
                                        if (id != null) viewModel.markSmsThreadRead(id)
                                    },
                                    onSendMessage = viewModel::sendOrCreateSms,
                                    onToggleSpam = viewModel::toggleSmsSpam,
                                    onDeleteThread = viewModel::deleteSmsThread,
                                    onBlockNumber = viewModel::blockNumber,
                                    onCallAudio = { name, num ->
                                        viewModel.startOutgoingCall(name, num, false)
                                    },
                                    onCallVideo = { name, num ->
                                        viewModel.startOutgoingCall(name, num, true)
                                    },
                                    onOpenSettings = { showSettings = true },
                                    onOpenPermissions = { showPermissions = true },
                                )
                            }
                        }
                    }
                }

                if (showSettings) {
                    SettingsScreen(
                        strings = strings,
                        profile = profile,
                        appSettings = appSettings,
                        contacts = contacts,
                        blockedNumbers = blockedNumbers,
                        aiSummaries = aiSummaries,
                        lastBackupLabel = lastBackupLabel,
                        syncStatusLabel = syncStatusLabel,
                        isOnline = isOnline,
                        isCloudBacked = session.isCloudBacked,
                        onBack = { showSettings = false },
                        onOpenPermissions = { showPermissions = true },
                        onOpenPaywall = { showPaywall = true },
                        onRestorePurchases = {
                            billingManager.restoreSubscriptions()
                            viewModel.restorePurchases()
                        },
                        onUpdateSettings = viewModel::updateSettings,
                        onUpdateAppSettings = viewModel::updateAppSettings,
                        onResetSection = viewModel::resetSettingsSection,
                        onBlockNumber = viewModel::blockNumber,
                        onUnblockNumber = viewModel::unblockNumber,
                        onTriggerBackup = viewModel::triggerCloudBackup,
                        onMergeDuplicates = viewModel::mergeDuplicateContacts,
                        onSignOut = {
                            showSettings = false
                            onSignOut()
                        },
                    )
                }

                if (showPermissions) {
                    PermissionsFlowScreen(
                        onClose = { showPermissions = false },
                        onPermissionsUpdated = { viewModel.refreshAllDeviceData() },
                    )
                }

                if (showPaywall) {
                    PaywallScreen(
                        strings = strings,
                        currentTier = profile.subscriptionTier,
                        onClose = { showPaywall = false },
                        onSubscribe = { plan ->
                            if (!billingManager.launchSubscriptionFlow(activity, plan)) {
                                viewModel.subscribeToPlan(plan)
                            }
                        },
                        onRestorePurchases = {
                            billingManager.restoreSubscriptions()
                            viewModel.restorePurchases()
                        },
                    )
                }

                activeCall?.let { session ->
                    ActiveCallHost(
                        session = session,
                        strings = strings,
                        appSettings = appSettings,
                        isLiveMicActive = isLiveMicActive,
                        micLevel = micLevel,
                        onAccept = viewModel::acceptIncomingCall,
                        onDecline = viewModel::declineIncomingCall,
                        onBlockAndReport = viewModel::blockAndReportActiveIncoming,
                        onEndCall = viewModel::endActiveCall,
                        onToggleMute = viewModel::toggleMute,
                        onToggleSpeaker = viewModel::toggleSpeaker,
                        onSelectAudioOutput = viewModel::selectAudioOutput,
                        onToggleHold = viewModel::toggleHold,
                        onAddAndMergeCall = viewModel::addAndMergeCall,
                        onUpdateNotes = viewModel::updateActiveCallNotes,
                        onSaveNotesToContact = viewModel::saveActiveCallNotesToContact,
                        onToggleCameraFacing = viewModel::toggleCameraFacing,
                        onToggleCameraMute = viewModel::toggleCameraMute,
                        onToggleVideoMode = viewModel::toggleVideoMode,
                        onCycleVideoQuality = viewModel::cycleVideoQuality,
                        onToggleBeautyFilter = viewModel::toggleBeautyFilter,
                        onToggleBackgroundBlur = viewModel::toggleBackgroundBlur,
                        onToggleLowLightBoost = viewModel::toggleLowLightBoost,
                        onToggleNoiseCancellation = viewModel::toggleNoiseCancellation,
                        onToggleScreenShare = viewModel::toggleScreenShare,
                        onToggleRaiseHand = viewModel::toggleRaiseHand,
                        onTogglePoorNetworkMode = viewModel::togglePoorNetworkMode,
                        onAddGroupParticipant = viewModel::addGroupParticipant,
                        onTogglePip = viewModel::togglePipMode,
                        onToggleRecording = viewModel::toggleCallRecording,
                        onSelectVoicePreset = viewModel::selectVoicePreset,
                        onUpdateVoiceSliders = viewModel::updateVoiceSliders,
                        onToggleEarphonePreview = viewModel::toggleEarphonePreview,
                        onSaveCustomVoicePreset = viewModel::saveCustomVoicePreset,
                        onApplyCustomVoicePreset = viewModel::applyCustomVoicePreset,
                        onToggleLiveMicPreview = viewModel::toggleLiveMicVoicePreview,
                    )
                }

                AiSummaryModalDialog(
                    state = aiSummaryUiState,
                    onDismiss = viewModel::dismissAiSummary,
                )
            }
        }
    }
}

@Composable
private fun CallixBottomBar(
    activeTab: CallixTab,
    strings: com.example.domain.model.CallixLocalizedStrings,
    unreadSmsCount: Int,
    onSelectTab: (CallixTab) -> Unit,
) {
    Surface(
        color = Color(0xFF0A0A0C),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
            HorizontalDivider(thickness = 0.5.dp, color = CallixSeparator.copy(alpha = 0.7f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceAround,
            ) {
                TabItem(
                    tab = CallixTab.FAVORITES,
                    label = strings.tabFavorites,
                    selected = activeTab == CallixTab.FAVORITES,
                    activeIcon = Icons.Filled.Star,
                    inactiveIcon = Icons.Outlined.StarOutline,
                    onClick = { onSelectTab(CallixTab.FAVORITES) },
                    modifier = Modifier.weight(1f),
                )
                TabItem(
                    tab = CallixTab.RECENTS,
                    label = strings.tabRecents,
                    selected = activeTab == CallixTab.RECENTS,
                    activeIcon = Icons.Filled.AccessTimeFilled,
                    inactiveIcon = Icons.Outlined.AccessTime,
                    onClick = { onSelectTab(CallixTab.RECENTS) },
                    modifier = Modifier.weight(1f),
                )
                TabItem(
                    tab = CallixTab.CONTACTS,
                    label = strings.tabContacts,
                    selected = activeTab == CallixTab.CONTACTS,
                    activeIcon = Icons.Filled.Contacts,
                    inactiveIcon = Icons.Outlined.Contacts,
                    onClick = { onSelectTab(CallixTab.CONTACTS) },
                    modifier = Modifier.weight(1f),
                )
                TabItem(
                    tab = CallixTab.KEYPAD,
                    label = strings.tabKeypad,
                    selected = activeTab == CallixTab.KEYPAD,
                    activeIcon = Icons.Filled.Dialpad,
                    inactiveIcon = Icons.Outlined.Dialpad,
                    onClick = { onSelectTab(CallixTab.KEYPAD) },
                    modifier = Modifier.weight(1f),
                )
                TabItem(
                    tab = CallixTab.MESSAGES,
                    label = strings.tabMessages,
                    selected = activeTab == CallixTab.MESSAGES,
                    activeIcon = Icons.AutoMirrored.Filled.Message,
                    inactiveIcon = Icons.AutoMirrored.Outlined.Message,
                    badgeCount = unreadSmsCount,
                    onClick = { onSelectTab(CallixTab.MESSAGES) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun TabItem(
    tab: CallixTab,
    label: String,
    selected: Boolean,
    activeIcon: ImageVector,
    inactiveIcon: ImageVector,
    badgeCount: Int = 0,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = if (selected) MaterialTheme.colorScheme.primary else CallixTextSecondary
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp)
            .testTag("tab_${tab.route}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box {
            Icon(
                imageVector = if (selected) activeIcon else inactiveIcon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(23.dp),
            )
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.primary),
                )
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CallixNavigationRail(
    activeTab: CallixTab,
    strings: com.example.domain.model.CallixLocalizedStrings,
    onSelectTab: (CallixTab) -> Unit,
) {
    NavigationRail(
        containerColor = Color(0xFF0A0A0C),
        contentColor = CallixTextPrimary,
    ) {
        val entries = listOf(
            Triple(CallixTab.FAVORITES, strings.tabFavorites, Icons.Filled.Star),
            Triple(CallixTab.RECENTS, strings.tabRecents, Icons.Filled.AccessTimeFilled),
            Triple(CallixTab.CONTACTS, strings.tabContacts, Icons.Filled.Contacts),
            Triple(CallixTab.KEYPAD, strings.tabKeypad, Icons.Filled.Dialpad),
            Triple(CallixTab.MESSAGES, strings.tabMessages, Icons.AutoMirrored.Filled.Message),
        )
        entries.forEach { (tab, label, icon) ->
            NavigationRailItem(
                selected = activeTab == tab,
                onClick = { onSelectTab(tab) },
                icon = { Icon(icon, contentDescription = label) },
                label = { Text(label, maxLines = 1) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                    unselectedIconColor = CallixTextSecondary,
                    unselectedTextColor = CallixTextSecondary,
                ),
            )
        }
    }
}
