package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.automirrored.filled.PhoneCallback
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.example.domain.model.CallDirection
import com.example.domain.model.CallLogEntry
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
    isPro: Boolean,
    onOpenSettings: () -> Unit,
    onCallAudio: (CallLogEntry) -> Unit,
    onCallVideo: (CallLogEntry) -> Unit,
    onMessageEntry: (CallLogEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onBlockNumber: (phone: String, label: String, reason: String) -> Unit,
    onReportSpam: (phone: String, name: String, category: String, score: Int, comment: String) -> Unit,
    onSummarizeCall: (CallLogEntry) -> Unit,
) {
    val context = LocalContext.current
    var selectedFilter by remember { mutableIntStateOf(0) }
    var expandedId by remember { mutableStateOf<String?>(null) }
    var reportTarget by remember { mutableStateOf<CallLogEntry?>(null) }

    val filtered = remember(callLogs, selectedFilter) {
        when (selectedFilter) {
            1 -> callLogs.filter { it.direction == CallDirection.MISSED }
            2 -> callLogs.filter { it.direction == CallDirection.SPAM_BLOCKED || it.spamScore >= 50 }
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
        )

        // iOS Segmented Filter Pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(CallixCard)
                .padding(4.dp),
        ) {
            listOf(strings.filterAll, strings.filterMissed, strings.filterSpam).forEachIndexed { idx, label ->
                val active = selectedFilter == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) CallixCardElevated else Color.Transparent)
                        .clickable { selectedFilter = idx }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) CallixTextPrimary else CallixTextSecondary,
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No calls in this filter",
                    style = MaterialTheme.typography.bodyLarge,
                    color = CallixTextSecondary,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filtered, key = { it.id }) { entry ->
                    val dismissState = rememberSwipeToDismissBoxState()
                    LaunchedEffect(dismissState.currentValue) {
                        when (dismissState.currentValue) {
                            SwipeToDismissBoxValue.StartToEnd -> {
                                onCallAudio(entry)
                                dismissState.reset()
                            }
                            SwipeToDismissBoxValue.EndToStart -> {
                                onDeleteEntry(entry.id)
                            }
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
                                        text = if (isCall) "Swipe to Call" else "Delete",
                                        color = if (isCall) CallixGreen else CallixRed,
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                            }
                        },
                    ) {
                        RecentCallCard(
                            entry = entry,
                            strings = strings,
                            expanded = expandedId == entry.id,
                            onClick = { expandedId = if (expandedId == entry.id) null else entry.id },
                            onAudioCall = { onCallAudio(entry) },
                            onVideoCall = { onCallVideo(entry) },
                            onMessage = { onMessageEntry(entry) },
                            onWhatsApp = { DeviceTelecomHelper.openWhatsApp(context, entry.phoneNumber) },
                            onBlock = { onBlockNumber(entry.phoneNumber, entry.displayName, "Blocked from Recents") },
                            onReport = { reportTarget = entry },
                            onSummarize = { onSummarizeCall(entry) },
                        )
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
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
}

@Composable
private fun RecentCallCard(
    entry: CallLogEntry,
    strings: CallixLocalizedStrings,
    expanded: Boolean,
    onClick: () -> Unit,
    onAudioCall: () -> Unit,
    onVideoCall: () -> Unit,
    onMessage: () -> Unit,
    onWhatsApp: () -> Unit,
    onBlock: () -> Unit,
    onReport: () -> Unit,
    onSummarize: () -> Unit,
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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CallixCard)
            .border(0.6.dp, CallixSeparator.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ContactAvatar(name = entry.displayName, photoUri = entry.photoUri, size = 46.dp, isSpam = isSpam)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (entry.direction == CallDirection.MISSED || isSpam) CallixRed else CallixTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(dirIcon, contentDescription = null, tint = dirTint, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = entry.phoneNumber,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                        color = CallixTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CallerIdBadge(
                        spamScore = entry.spamScore,
                        tag = entry.callerTag,
                        reportsCount = entry.communityReports,
                    )
                    Text(
                        text = "SIM ${entry.simSlot}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CallixTextSecondary,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = entry.timestampLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = CallixTextSecondary,
                )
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
                        .size(38.dp)
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(CallixGreenSoft)
                        .clickable(onClick = onAudioCall),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.AutoMirrored.Filled.PhoneCallback, contentDescription = "Call back", tint = CallixGreen, modifier = Modifier.size(18.dp))
                }
            }
        }

        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.padding(top = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QuickActionChip(
                        icon = Icons.Filled.Call,
                        label = "Call",
                        tint = CallixGreen,
                        onClick = onAudioCall,
                        modifier = Modifier.weight(1f),
                    )
                    QuickActionChip(
                        icon = Icons.Filled.Videocam,
                        label = "Video",
                        tint = ElectricBlue,
                        onClick = onVideoCall,
                        modifier = Modifier.weight(1f),
                    )
                    QuickActionChip(
                        icon = Icons.AutoMirrored.Filled.Message,
                        label = "SMS",
                        tint = CallixTextPrimary,
                        onClick = onMessage,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WhatsAppPillButton(
                        label = strings.openInWhatsApp,
                        onClick = onWhatsApp,
                        modifier = Modifier.weight(1.3f),
                    )
                    QuickActionChip(
                        icon = Icons.Filled.Block,
                        label = strings.blockNumber,
                        tint = CallixRed,
                        onClick = onBlock,
                        modifier = Modifier.weight(0.9f),
                    )
                    QuickActionChip(
                        icon = Icons.Filled.Flag,
                        label = "Report",
                        tint = CallixRed,
                        onClick = onReport,
                        modifier = Modifier.weight(0.9f),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Surface(
                    onClick = onSummarize,
                    shape = RoundedCornerShape(14.dp),
                    color = CallixPurpleSoft,
                    border = androidx.compose.foundation.BorderStroke(1.dp, CallixPurple.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("summarize_call_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = CallixPurple, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.generateAiSummary,
                            style = MaterialTheme.typography.labelLarge,
                            color = CallixPurple,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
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
