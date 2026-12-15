package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.automirrored.filled.PhoneCallback
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoDelete
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DeviceTelecomHelper
import com.example.data.cache.CallixAppSettings
import com.example.data.device.DeviceCallLogProvider
import com.example.domain.model.AiCallSummary
import com.example.domain.model.CallDirection
import com.example.domain.model.CallLogEntry
import com.example.domain.model.CallReminder
import com.example.domain.model.CallixLocalizedStrings
import com.example.ui.components.CallerIdBadge
import com.example.ui.components.CallixTopHeader
import com.example.ui.components.ContactAvatar
import com.example.ui.components.ReportSpamDialog
import com.example.ui.components.WhatsAppPillButton
import com.example.ui.theme.CallixBlack
import com.example.ui.theme.CallixCard
import com.example.ui.theme.CallixCardElevated
import com.example.ui.theme.CallixGreen
import com.example.ui.theme.CallixGreenSoft
import com.example.ui.theme.CallixPurple
import com.example.ui.theme.CallixPurpleSoft
import com.example.ui.theme.CallixRed
import com.example.ui.theme.CallixRedSoft
import com.example.ui.theme.CallixSeparator
import com.example.ui.theme.CallixTextPrimary
import com.example.ui.theme.CallixTextSecondary
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft
import com.example.ui.theme.MonoFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecentsScreen(
    strings: CallixLocalizedStrings,
    callLogs: List<CallLogEntry>,
    reminders: List<CallReminder>,
    aiSummaries: List<AiCallSummary>,
    appSettings: CallixAppSettings,
    isPro: Boolean,
    onOpenSettings: () -> Unit,
    onOpenPermissions: () -> Unit = {},
    onCallAudio: (CallLogEntry) -> Unit,
    onCallVideo: (CallLogEntry) -> Unit,
    onMessageEntry: (CallLogEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onBulkDelete: (List<String>) -> Unit,
    onUpdateNote: (logId: String, note: String) -> Unit,
    onApplyAutoDeleteDays: (Int) -> Unit,
    onBuildCsv: () -> String,
    onBlockNumber: (phone: String, label: String, reason: String) -> Unit,
    onReportSpam: (phone: String, name: String, category: String, score: Int, comment: String) -> Unit,
    onSummarizeCall: (CallLogEntry) -> Unit,
    onToggleReminder: (CallReminder) -> Unit,
    onScheduleReminder: (name: String, phone: String, mins: Int, note: String) -> Unit,
) {
    val context = LocalContext.current
    val filterLabels = remember {
        listOf("All", "Missed", "Incoming", "Outgoing", "Blocked", "Spam", "Video", "Recorded")
    }
    var selectedFilter by remember { mutableIntStateOf(0) }
    var detailEntry by remember { mutableStateOf<CallLogEntry?>(null) }
    var reportTarget by remember { mutableStateOf<CallLogEntry?>(null) }
    var bulkMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var showAutoDeleteDialog by remember { mutableStateOf(false) }
    var showIntelligence by remember { mutableStateOf(false) }

    if (showIntelligence) {
        CallIntelligenceSheet(
            callLogs = callLogs,
            reminders = reminders,
            aiSummaries = aiSummaries,
            onBack = { showIntelligence = false },
            onCallBack = { entry ->
                showIntelligence = false
                onCallAudio(entry)
            },
            onToggleReminder = onToggleReminder,
            onScheduleReminder = onScheduleReminder,
        )
        return
    }

    val filtered = remember(callLogs, selectedFilter) {
        when (selectedFilter) {
            1 -> callLogs.filter { it.direction == CallDirection.MISSED }
            2 -> callLogs.filter { it.direction == CallDirection.INCOMING }
            3 -> callLogs.filter { it.direction == CallDirection.OUTGOING }
            4 -> callLogs.filter { it.direction == CallDirection.SPAM_BLOCKED }
            5 -> callLogs.filter { it.spamScore >= 50 || it.direction == CallDirection.SPAM_BLOCKED }
            6 -> callLogs.filter { it.callerTag.contains("Video", ignoreCase = true) || it.callVia.contains("Callix", ignoreCase = true) }
            7 -> callLogs.filter { it.recorded }
            else -> callLogs
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CallixBlack),
    ) {
        CallixTopHeader(
            title = strings.tabRecents,
            subtitle = strings.callerIdShieldActive,
            isPro = isPro,
            onProfileClick = onOpenSettings,
            trailingAction = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        onClick = { showIntelligence = true },
                        shape = CircleShape,
                        color = CallixPurpleSoft,
                        modifier = Modifier.testTag("open_intelligence_button"),
                    ) {
                        Icon(Icons.Filled.Analytics, contentDescription = "Call Intelligence", tint = CallixPurple, modifier = Modifier.padding(10.dp).size(19.dp))
                    }
                    Surface(
                        onClick = {
                            bulkMode = !bulkMode
                            selectedIds = emptySet()
                        },
                        shape = CircleShape,
                        color = if (bulkMode) ElectricBlueSoft else CallixCardElevated,
                    ) {
                        Icon(Icons.Filled.SelectAll, contentDescription = "Bulk Select", tint = if (bulkMode) ElectricBlue else CallixTextPrimary, modifier = Modifier.padding(10.dp).size(19.dp))
                    }
                }
            },
        )

        // 8 Filter Chips (All, Missed, Incoming, Outgoing, Blocked, Spam, Video, Recorded)
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(filterLabels.indices.toList()) { idx ->
                val active = selectedFilter == idx
                Surface(
                    onClick = { selectedFilter = idx },
                    shape = RoundedCornerShape(50),
                    color = if (active) ElectricBlueSoft else CallixCard,
                    border = androidx.compose.foundation.BorderStroke(
                        0.8.dp,
                        if (active) ElectricBlue else CallixSeparator,
                    ),
                ) {
                    Text(
                        text = filterLabels[idx],
                        style = MaterialTheme.typography.labelMedium,
                        color = if (active) ElectricBlue else CallixTextSecondary,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
            }
        }

        // Utility Row: CSV Export, Auto-Delete Setting, or Bulk Delete Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (bulkMode) {
                Button(
                    onClick = {
                        if (selectedIds.isNotEmpty()) {
                            onBulkDelete(selectedIds.toList())
                            selectedIds = emptySet()
                            bulkMode = false
                        }
                    },
                    enabled = selectedIds.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = CallixRed),
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Delete (${selectedIds.size})", style = MaterialTheme.typography.labelMedium)
                }
                TextButton(onClick = { selectedIds = filtered.map { it.id }.toSet() }) {
                    Text("Select All", color = ElectricBlue)
                }
            } else {
                Surface(
                    onClick = { DeviceTelecomHelper.shareTextExport(context, "Callix Call Log CSV", onBuildCsv()) },
                    shape = RoundedCornerShape(50),
                    color = CallixCard,
                    border = androidx.compose.foundation.BorderStroke(0.6.dp, CallixSeparator),
                ) {
                    Row(modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Download, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Export CSV", style = MaterialTheme.typography.labelSmall, color = CallixTextPrimary)
                    }
                }
                Surface(
                    onClick = { showAutoDeleteDialog = true },
                    shape = RoundedCornerShape(50),
                    color = CallixCard,
                    border = androidx.compose.foundation.BorderStroke(0.6.dp, CallixSeparator),
                ) {
                    Row(modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AutoDelete, contentDescription = null, tint = CallixTextSecondary, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        val daysLabel = if (appSettings.autoDeleteCallLogsDays == 0) "Keep Forever" else "Auto-clean ${appSettings.autoDeleteCallLogsDays}d"
                        Text(daysLabel, style = MaterialTheme.typography.labelSmall, color = CallixTextSecondary)
                    }
                }
            }
        }

        val hasCallLogPerm = remember(callLogs) { DeviceCallLogProvider.hasReadPermission(context) }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No calls in this filter", style = MaterialTheme.typography.bodyLarge, color = CallixTextSecondary)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!hasCallLogPerm) {
                    item(key = "call_log_perm_banner") {
                        Surface(
                            onClick = onOpenPermissions,
                            shape = RoundedCornerShape(16.dp),
                            color = CallixCard,
                            border = androidx.compose.foundation.BorderStroke(0.8.dp, ElectricBlue.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth().testTag("recents_permission_banner"),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Filled.Shield, contentDescription = null, tint = ElectricBlue)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Sync Device Call History", style = MaterialTheme.typography.labelLarge, color = CallixTextPrimary)
                                    Text("Grant Call Log & Phone permissions for live carrier history.", style = MaterialTheme.typography.labelSmall, color = CallixTextSecondary)
                                }
                                Text("Allow", style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                            }
                        }
                    }
                }
                items(filtered, key = { it.id }) { entry ->
                    val dismissState = rememberSwipeToDismissBoxState()
                    LaunchedEffect(dismissState.currentValue) {
                        when (dismissState.currentValue) {
                            SwipeToDismissBoxValue.StartToEnd -> {
                                onCallAudio(entry)
                                dismissState.reset()
                            }
                            SwipeToDismissBoxValue.EndToStart -> onDeleteEntry(entry.id)
                            SwipeToDismissBoxValue.Settled -> Unit
                        }
                    }

                    SwipeToDismissBox(
                        state = dismissState,
                        backgroundContent = {
                            val isCall = dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(if (isCall) CallixGreenSoft else CallixRedSoft)
                                    .padding(horizontal = 20.dp),
                                contentAlignment = if (isCall) Alignment.CenterStart else Alignment.CenterEnd,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (isCall) Icons.Filled.Call else Icons.Filled.Delete,
                                        contentDescription = null,
                                        tint = if (isCall) CallixGreen else CallixRed,
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (isCall) "Call Back" else "Delete",
                                        color = if (isCall) CallixGreen else CallixRed,
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                            }
                        },
                    ) {
                        RecentCallCard(
                            entry = entry,
                            bulkMode = bulkMode,
                            selected = entry.id in selectedIds,
                            hidePreview = appSettings.hideRecentPreviews,
                            onClick = {
                                if (bulkMode) {
                                    selectedIds = if (entry.id in selectedIds) selectedIds - entry.id else selectedIds + entry.id
                                } else {
                                    detailEntry = entry
                                }
                            },
                            onAudioCall = { onCallAudio(entry) },
                        )
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }

    detailEntry?.let { current ->
        val fresh = callLogs.firstOrNull { it.id == current.id } ?: current
        val historyWithContact = remember(callLogs, fresh.phoneNumber) {
            callLogs.filter { it.phoneNumber.filter { ch -> ch.isDigit() } == fresh.phoneNumber.filter { ch -> ch.isDigit() } }
        }
        CallDetailsBottomSheet(
            entry = fresh,
            historyWithContact = historyWithContact,
            strings = strings,
            appSettings = appSettings,
            onDismiss = { detailEntry = null },
            onSaveNote = { newNote -> onUpdateNote(fresh.id, newNote) },
            onCallAudio = {
                detailEntry = null
                onCallAudio(fresh)
            },
            onCallVideo = {
                detailEntry = null
                onCallVideo(fresh)
            },
            onMessage = {
                detailEntry = null
                onMessageEntry(fresh)
            },
            onWhatsApp = {
                DeviceTelecomHelper.openWhatsApp(
                    context = context,
                    phoneNumber = fresh.phoneNumber,
                    businessPreferred = appSettings.whatsAppType == "Business",
                    autoAddCountryCode = appSettings.autoAddCountryCode,
                )
            },
            onBlock = {
                onBlockNumber(fresh.phoneNumber, fresh.displayName, "Blocked from Call Details")
                detailEntry = null
            },
            onReport = {
                reportTarget = fresh
                detailEntry = null
            },
            onSummarize = {
                detailEntry = null
                onSummarizeCall(fresh)
            },
        )
    }

    reportTarget?.let { target ->
        ReportSpamDialog(
            phoneNumber = target.phoneNumber,
            initialName = target.displayName,
            onDismiss = { reportTarget = null },
            onSubmit = { name, category, score, comment ->
                onReportSpam(target.phoneNumber, name, category, score, comment)
                reportTarget = null
            },
        )
    }

    if (showAutoDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showAutoDeleteDialog = false },
            containerColor = CallixCard,
            title = { Text("Auto-Delete Call Logs", color = CallixTextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Never (Keep All)", 30 to "After 30 Days", 90 to "After 90 Days", 365 to "After 365 Days").forEach { (days, label) ->
                        val active = appSettings.autoDeleteCallLogsDays == days
                        Surface(
                            onClick = {
                                onApplyAutoDeleteDays(days)
                                showAutoDeleteDialog = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) ElectricBlueSoft else CallixCardElevated,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(label, color = if (active) ElectricBlue else CallixTextPrimary, modifier = Modifier.padding(14.dp))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAutoDeleteDialog = false }) { Text("Close", color = ElectricBlue) }
            },
        )
    }
}

@Composable
private fun RecentCallCard(
    entry: CallLogEntry,
    bulkMode: Boolean,
    selected: Boolean,
    hidePreview: Boolean,
    onClick: () -> Unit,
    onAudioCall: () -> Unit,
) {
    val isSpam = entry.spamScore >= 70 || entry.direction == CallDirection.SPAM_BLOCKED
    val dirIcon = when (entry.direction) {
        CallDirection.INCOMING -> Icons.AutoMirrored.Filled.CallReceived
        CallDirection.OUTGOING -> Icons.AutoMirrored.Filled.CallMade
        CallDirection.MISSED -> Icons.AutoMirrored.Filled.CallMissed
        CallDirection.SPAM_BLOCKED -> Icons.Filled.Shield
    }
    val dirTint = when (entry.direction) {
        CallDirection.INCOMING -> CallixGreen
        CallDirection.OUTGOING -> ElectricBlue
        CallDirection.MISSED -> CallixRed
        CallDirection.SPAM_BLOCKED -> CallixRed
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CallixCard)
            .border(0.6.dp, if (selected) ElectricBlue else CallixSeparator.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (bulkMode) {
            Icon(
                imageVector = if (selected) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                contentDescription = "Select call",
                tint = if (selected) ElectricBlue else CallixTextSecondary,
                modifier = Modifier.padding(end = 10.dp),
            )
        }
        ContactAvatar(name = entry.displayName, photoUri = entry.photoUri, size = 44.dp, isSpam = isSpam)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (hidePreview) "Private Call Entry" else entry.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (entry.direction == CallDirection.MISSED || isSpam) CallixRed else CallixTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (entry.recorded) {
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.Filled.FiberManualRecord, contentDescription = "Recorded", tint = CallixRed, modifier = Modifier.size(10.dp))
                }
            }
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(dirIcon, contentDescription = null, tint = dirTint, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (hidePreview) "Tap to unlock preview" else entry.phoneNumber,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                    color = CallixTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CallerIdBadge(spamScore = entry.spamScore, tag = entry.callerTag, reportsCount = entry.communityReports)
                Text("SIM ${entry.simSlot}", style = MaterialTheme.typography.labelSmall, color = CallixTextSecondary)
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(entry.timestampLabel, style = MaterialTheme.typography.labelMedium, color = CallixTextSecondary)
            if (entry.durationSeconds > 0) {
                val m = entry.durationSeconds / 60
                val s = entry.durationSeconds % 60
                Text(
                    text = "${m}m ${s.toString().padStart(2, '0')}s",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = ElectricBlue,
                )
            }
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(CallixGreenSoft)
                    .clickable(onClick = onAudioCall),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.AutoMirrored.Filled.PhoneCallback, contentDescription = "Call back", tint = CallixGreen, modifier = Modifier.size(17.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CallDetailsBottomSheet(
    entry: CallLogEntry,
    historyWithContact: List<CallLogEntry>,
    strings: CallixLocalizedStrings,
    appSettings: CallixAppSettings,
    onDismiss: () -> Unit,
    onSaveNote: (String) -> Unit,
    onCallAudio: () -> Unit,
    onCallVideo: () -> Unit,
    onMessage: () -> Unit,
    onWhatsApp: () -> Unit,
    onBlock: () -> Unit,
    onReport: () -> Unit,
    onSummarize: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var noteDraft by remember(entry.id) { mutableStateOf(entry.notes) }
    var isPlayingRecording by remember { mutableStateOf(false) }
    var playbackProgress by remember { mutableFloatStateOf(0.25f) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0E0E11),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ContactAvatar(name = entry.displayName, photoUri = entry.photoUri, size = 58.dp, isSpam = entry.spamScore >= 70)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(entry.displayName, style = MaterialTheme.typography.headlineMedium, color = CallixTextPrimary)
                    Text(entry.phoneNumber, style = MaterialTheme.typography.bodyLarge.copy(fontFamily = MonoFontFamily), color = ElectricBlue)
                    Text("${entry.countryLabel} · ${entry.carrierLabel}", style = MaterialTheme.typography.labelSmall, color = CallixTextSecondary)
                }
            }

            // Technical Metadata Row (SIM, Quality, Duration, Via)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetadataPill("SIM ${entry.simSlot}", Modifier.weight(1f))
                MetadataPill(entry.callQuality, Modifier.weight(1.3f))
                MetadataPill("${entry.durationSeconds}s", Modifier.weight(0.8f))
            }

            // Quick Actions Row
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickActionChip(Icons.Filled.Call, "Call", CallixGreen, onCallAudio, Modifier.weight(1f))
                QuickActionChip(Icons.Filled.Videocam, "Video", ElectricBlue, onCallVideo, Modifier.weight(1f))
                QuickActionChip(Icons.AutoMirrored.Filled.Message, "SMS", CallixTextPrimary, onMessage, Modifier.weight(1f))
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (appSettings.showWhatsAppButtons) {
                    WhatsAppPillButton(strings.openInWhatsApp, onWhatsApp, Modifier.weight(1.3f))
                }
                QuickActionChip(Icons.Filled.Block, "Block", CallixRed, onBlock, Modifier.weight(0.9f))
                QuickActionChip(Icons.Filled.Flag, "Report", CallixRed, onReport, Modifier.weight(0.9f))
            }

            // Recording Playback Card
            if (entry.recorded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(CallixCardElevated)
                        .padding(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { isPlayingRecording = !isPlayingRecording }) {
                            Icon(
                                imageVector = if (isPlayingRecording) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = "Play Recording",
                                tint = ElectricBlue,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Call Recording · Legal Consent Logged", style = MaterialTheme.typography.labelLarge, color = CallixTextPrimary)
                            Slider(
                                value = playbackProgress,
                                onValueChange = { playbackProgress = it },
                                colors = SliderDefaults.colors(thumbColor = ElectricBlue, activeTrackColor = ElectricBlue),
                            )
                        }
                    }
                }
            }

            // AI Summary CTA
            Surface(
                onClick = onSummarize,
                shape = RoundedCornerShape(14.dp),
                color = CallixPurpleSoft,
                border = androidx.compose.foundation.BorderStroke(1.dp, CallixPurple.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth().testTag("summarize_call_button"),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = CallixPurple, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.generateAiSummary, style = MaterialTheme.typography.labelLarge, color = CallixPurple)
                }
            }

            // Notes Editor
            OutlinedTextField(
                value = noteDraft,
                onValueChange = { noteDraft = it },
                label = { Text("Call Notes") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { onSaveNote(noteDraft) },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Save Note")
            }

            // Mini History with this contact
            Text("History with ${entry.displayName} (${historyWithContact.size})", style = MaterialTheme.typography.labelLarge, color = CallixTextSecondary)
            historyWithContact.take(4).forEach { h ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(CallixCard)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("${h.direction.name} · ${h.timestampLabel}", style = MaterialTheme.typography.labelMedium, color = CallixTextPrimary)
                    Text("${h.durationSeconds}s · SIM ${h.simSlot}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = ElectricBlue)
                }
            }

            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun MetadataPill(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CallixCard)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = CallixTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun QuickActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(14.dp),
        color = CallixCardElevated,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(5.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = tint, maxLines = 1)
        }
    }
}
