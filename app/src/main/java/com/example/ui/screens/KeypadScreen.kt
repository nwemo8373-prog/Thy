package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DeviceTelecomHelper
import com.example.data.MockSeedData
import com.example.domain.model.CallerIdLookupResult
import com.example.domain.model.CallixLocalizedStrings
import com.example.domain.model.ContactRecord
import com.example.ui.components.CallerIdBadge
import com.example.ui.components.ReportSpamDialog
import com.example.ui.components.WhatsAppPillButton
import com.example.ui.theme.CallixBlack
import com.example.ui.theme.CallixCard
import com.example.ui.theme.CallixCardElevated
import com.example.ui.theme.CallixGreen
import com.example.ui.theme.CallixRed
import com.example.ui.theme.CallixRedSoft
import com.example.ui.theme.CallixSeparator
import com.example.ui.theme.CallixTextPrimary
import com.example.ui.theme.CallixTextSecondary
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft
import com.example.ui.theme.MonoFontFamily

@Composable
fun KeypadScreen(
    strings: CallixLocalizedStrings,
    digits: String,
    selectedSimSlot: Int,
    t9Matches: List<ContactRecord>,
    callerIdResult: CallerIdLookupResult?,
    onDigitPress: (Char) -> Unit,
    onDeleteDigit: () -> Unit,
    onClearDigits: () -> Unit,
    onSelectNumber: (String) -> Unit,
    onToggleSim: () -> Unit,
    onOpenSettings: () -> Unit,
    onCallAudio: (name: String, number: String) -> Unit,
    onCallVideo: (name: String, number: String) -> Unit,
    onBlockNumber: (phone: String, label: String, reason: String) -> Unit,
    onReportSpam: (phone: String, name: String, category: String, score: Int, comment: String) -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val activeSim = MockSeedData.simSlots.firstOrNull { it.slotIndex == selectedSimSlot } ?: MockSeedData.simSlots.first()
    var showReportDialog by remember { mutableStateOf(false) }

    val keys = remember {
        listOf(
            listOf('1' to "", '2' to "ABC", '3' to "DEF"),
            listOf('4' to "GHI", '5' to "JKL", '6' to "MNO"),
            listOf('7' to "PQRS", '8' to "TUV", '9' to "WXYZ"),
            listOf('*' to "", '0' to "+", '#' to ""),
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CallixBlack)
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Top bar with Dual-SIM toggle & Settings icon
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Surface(
                onClick = onToggleSim,
                shape = RoundedCornerShape(50),
                color = CallixCard,
                border = androidx.compose.foundation.BorderStroke(0.8.dp, CallixSeparator),
                modifier = Modifier.testTag("keypad_sim_selector"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.SimCard, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("${activeSim.label} · ${activeSim.carrier}", style = MaterialTheme.typography.labelMedium, color = CallixTextPrimary)
                }
            }

            Box(
                modifier = Modifier
                    .size(42.dp)
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(CallixCardElevated)
                    .clickable(onClick = onOpenSettings),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Person, contentDescription = "Open Settings", tint = ElectricBlue, modifier = Modifier.size(20.dp))
            }
        }

        Spacer(Modifier.height(10.dp))

        // Caller ID & Spam Lookup Banner when digits match
        AnimatedVisibility(visible = callerIdResult != null) {
            callerIdResult?.let { lookup ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(CallixCard)
                        .border(
                            0.8.dp,
                            if (lookup.spamScore >= 70) CallixRed.copy(alpha = 0.5f) else ElectricBlue.copy(alpha = 0.45f),
                            RoundedCornerShape(18.dp),
                        )
                        .padding(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = lookup.bestKnownName,
                                style = MaterialTheme.typography.titleMedium,
                                color = CallixTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(3.dp))
                            CallerIdBadge(
                                spamScore = lookup.spamScore,
                                tag = lookup.category,
                                reportsCount = lookup.communityReports,
                            )
                        }
                        IconButton(onClick = { onBlockNumber(lookup.phoneNumber, lookup.bestKnownName, "Blocked from Dialer") }) {
                            Icon(Icons.Filled.Block, contentDescription = "Block", tint = CallixRed)
                        }
                        IconButton(onClick = { showReportDialog = true }) {
                            Icon(Icons.Filled.Flag, contentDescription = "Report", tint = CallixRed)
                        }
                    }
                }
            }
        }

        // T9 live contact suggestions
        AnimatedVisibility(visible = t9Matches.isNotEmpty() && callerIdResult == null) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(t9Matches, key = { it.id }) { match ->
                    Surface(
                        onClick = { onSelectNumber(match.phoneNumber) },
                        shape = RoundedCornerShape(14.dp),
                        color = CallixCard,
                        border = androidx.compose.foundation.BorderStroke(0.6.dp, CallixSeparator),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)) {
                            Text(match.displayName, style = MaterialTheme.typography.labelLarge, color = CallixTextPrimary)
                            Text(
                                text = match.phoneNumber,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = ElectricBlue,
                            )
                        }
                    }
                }
            }
        }

        // Number Display
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.9f),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (digits.isEmpty()) "Enter number" else digits,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = MonoFontFamily,
                    fontSize = if (digits.length > 13) 24.sp else 32.sp,
                ),
                color = if (digits.isEmpty()) CallixTextSecondary.copy(alpha = 0.4f) else CallixTextPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Quick WhatsApp link when number has >= 5 digits
        AnimatedVisibility(visible = digits.filter { it.isDigit() }.length >= 5) {
            PaddingValuesRow(
                onWhatsApp = { DeviceTelecomHelper.openWhatsApp(context, digits) },
                label = strings.openInWhatsApp,
            )
        }

        Spacer(Modifier.height(6.dp))

        // Keypad Grid
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            keys.forEach { rowKeys ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    rowKeys.forEach { (digit, letters) ->
                        DialPadKey(
                            digit = digit,
                            letters = letters,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                DeviceTelecomHelper.playDtmfTone(digit)
                                onDigitPress(digit)
                            },
                            onLongClick = {
                                if (digit == '0') {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onDigitPress('+')
                                }
                            },
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Call, HD Video Call & Backspace Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // In-App HD Video Call button
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(ElectricBlueSoft)
                    .border(1.dp, ElectricBlue.copy(alpha = 0.4f), CircleShape)
                    .clickable(enabled = digits.isNotBlank()) {
                        onCallVideo(callerIdResult?.bestKnownName ?: digits, digits)
                    }
                    .testTag("keypad_video_call_button"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Videocam, contentDescription = strings.videoCall, tint = ElectricBlue, modifier = Modifier.size(26.dp))
            }

            // Primary Green Audio Call button
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(CallixGreen)
                    .clickable(enabled = digits.isNotBlank()) {
                        onCallAudio(callerIdResult?.bestKnownName ?: digits, digits)
                    }
                    .testTag("keypad_audio_call_button"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Call, contentDescription = strings.audioCall, tint = Color.White, modifier = Modifier.size(32.dp))
            }

            // Backspace (long press clears all)
            BackspaceButton(
                enabled = digits.isNotEmpty(),
                onTap = onDeleteDigit,
                onLongClear = onClearDigits,
            )
        }
    }

    if (showReportDialog && digits.isNotBlank()) {
        ReportSpamDialog(
            phoneNumber = digits,
            initialName = callerIdResult?.bestKnownName ?: "",
            onDismiss = { showReportDialog = false },
            onSubmit = { name, cat, score, comment ->
                onReportSpam(digits, name, cat, score, comment)
                showReportDialog = false
            },
        )
    }
}

@Composable
private fun PaddingValuesRow(onWhatsApp: () -> Unit, label: String) {
    Box(modifier = Modifier.padding(bottom = 6.dp)) {
        WhatsAppPillButton(label = label, onClick = onWhatsApp)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DialPadKey(
    digit: Char,
    letters: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(74.dp)
            .clip(CircleShape)
            .background(CallixCard)
            .border(0.6.dp, CallixSeparator.copy(alpha = 0.55f), CircleShape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .testTag("keypad_key_$digit"),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = digit.toString(),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = MonoFontFamily,
                    fontSize = 28.sp,
                ),
                color = CallixTextPrimary,
                fontWeight = FontWeight.Medium,
            )
            if (letters.isNotEmpty()) {
                Text(
                    text = letters,
                    style = MaterialTheme.typography.labelSmall,
                    color = CallixTextSecondary,
                    letterSpacing = 1.2.sp,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BackspaceButton(
    enabled: Boolean,
    onTap: () -> Unit,
    onLongClear: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(56.dp)
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .background(if (enabled) CallixCardElevated else Color.Transparent)
            .combinedClickable(
                enabled = enabled,
                onClick = onTap,
                onLongClick = onLongClear,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.Backspace,
            contentDescription = "Delete digit",
            tint = if (enabled) CallixTextPrimary else CallixTextSecondary.copy(alpha = 0.35f),
            modifier = Modifier.size(22.dp),
        )
    }
}
