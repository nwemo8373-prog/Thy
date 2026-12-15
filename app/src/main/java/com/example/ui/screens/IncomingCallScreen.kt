package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.cache.CallixAppSettings
import com.example.domain.model.ActiveCallSession
import com.example.domain.model.CallixLocalizedStrings
import com.example.ui.components.CallerIdBadge
import com.example.ui.components.ContactAvatar
import com.example.ui.theme.CallixAmber
import com.example.ui.theme.CallixCard
import com.example.ui.theme.CallixCardElevated
import com.example.ui.theme.CallixGreen
import com.example.ui.theme.CallixRed
import com.example.ui.theme.CallixRedSoft
import com.example.ui.theme.CallixTextPrimary
import com.example.ui.theme.CallixTextSecondary
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft
import com.example.ui.theme.MonoFontFamily
import kotlin.math.roundToInt

@Composable
fun IncomingCallFullScreen(
    session: ActiveCallSession,
    strings: CallixLocalizedStrings,
    appSettings: CallixAppSettings,
    onAccept: () -> Unit,
    onDecline: (quickReply: String?, remindMinutes: Int?) -> Unit,
    onBlockAndReport: () -> Unit,
) {
    var showQuickReplies by remember { mutableStateOf(false) }
    var showRemindOptions by remember { mutableStateOf(false) }
    val pulse = rememberInfiniteTransition(label = "ring_pulse")
    val ringScale by pulse.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "ring_scale",
    )
    val isSpam = session.spamScore >= 70
    val bgColors = when (appSettings.callScreenTheme) {
        "Classic" -> listOf(Color(0xFF0A1224), Color.Black)
        "Minimal" -> listOf(Color(0xFF0B0B0E), Color.Black)
        else -> listOf(
            Color(session.callBackground.gradientHexStart),
            Color(session.callBackground.gradientHexEnd),
            Color.Black,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(bgColors))
            .safeDrawingPadding()
            .padding(22.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (isSpam) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(CallixRedSoft)
                            .border(1.dp, CallixRed.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = CallixRed, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Spam Alert (${session.spamScore}%)",
                            style = MaterialTheme.typography.labelLarge,
                            color = CallixRed,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = onBlockAndReport,
                            colors = ButtonDefaults.buttonColors(containerColor = CallixRed),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.testTag("incoming_block_report_button"),
                        ) {
                            Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Block & Report", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                } else {
                    Spacer(Modifier.height(14.dp))
                }

                Text(
                    text = if (session.isVideoCall) "Incoming Callix HD Video · SIM ${session.simSlot}" else "Incoming Callix Call · SIM ${session.simSlot}",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSpam) CallixRed else ElectricBlue,
                )
                Spacer(Modifier.height(18.dp))
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(134.dp)
                            .scale(if (appSettings.animationsEnabled) ringScale else 1f)
                            .clip(CircleShape)
                            .background(if (isSpam) CallixRedSoft else ElectricBlueSoft),
                    )
                    ContactAvatar(
                        name = session.contactName,
                        photoUri = session.photoUri,
                        size = 110.dp,
                        isSpam = isSpam,
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = session.contactName,
                    style = MaterialTheme.typography.headlineLarge,
                    color = CallixTextPrimary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = session.phoneNumber,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                    color = CallixTextSecondary,
                )
                Spacer(Modifier.height(10.dp))
                CallerIdBadge(
                    spamScore = session.spamScore,
                    tag = session.callerTag,
                )
                Spacer(Modifier.height(10.dp))

                // Smart Ringing & Per-Contact Sound Badges
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(shape = RoundedCornerShape(50), color = CallixCard.copy(alpha = 0.85f)) {
                        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${session.customRingtone} · ${if (appSettings.risingVolumeCurve) "Rising" else "Fixed"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CallixTextSecondary,
                            )
                        }
                    }
                    if (session.flashOnRing || appSettings.flashOnRing) {
                        Surface(shape = RoundedCornerShape(50), color = CallixCard.copy(alpha = 0.85f)) {
                            Row(modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.FlashOn, contentDescription = null, tint = CallixAmber, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(3.dp))
                                Text(session.vibrationPattern, style = MaterialTheme.typography.labelSmall, color = CallixAmber)
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AnimatedVisibility(visible = showQuickReplies) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        appSettings.quickReplies.forEach { msg ->
                            Surface(
                                onClick = { onDecline(msg, null) },
                                shape = RoundedCornerShape(14.dp),
                                color = CallixCard,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CallixTextPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = showRemindOptions) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(5 to "5 min", 15 to "15 min", 60 to "60 min").forEach { (mins, label) ->
                            Surface(
                                onClick = { onDecline(null, mins) },
                                shape = RoundedCornerShape(14.dp),
                                color = CallixCardElevated,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ElectricBlue,
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                )
                            }
                        }
                    }
                }

                // Remind me & Message action chips
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        onClick = {
                            showRemindOptions = !showRemindOptions
                            if (showRemindOptions) showQuickReplies = false
                        },
                        shape = RoundedCornerShape(50),
                        color = CallixCardElevated,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.Alarm, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Remind me", style = MaterialTheme.typography.labelLarge, color = CallixTextPrimary)
                        }
                    }

                    Surface(
                        onClick = {
                            showQuickReplies = !showQuickReplies
                            if (showQuickReplies) showRemindOptions = false
                        },
                        shape = RoundedCornerShape(50),
                        color = CallixCardElevated,
                        modifier = Modifier.testTag("incoming_quick_reply_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Message, contentDescription = null, tint = CallixTextPrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.quickReply, style = MaterialTheme.typography.labelLarge, color = CallixTextPrimary)
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                // Interactive Slide-to-Answer bar + Decline button
                SlideToAnswerBar(
                    label = if (strings.isRtl) "اسحب للرد" else "Slide to answer",
                    onAnswered = onAccept,
                )

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(66.dp)
                                .clip(CircleShape)
                                .background(CallixRed)
                                .clickable { onDecline(null, null) }
                                .testTag("incoming_decline_button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.CallEnd, contentDescription = strings.declineCall, tint = Color.White, modifier = Modifier.size(30.dp))
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(strings.declineCall, style = MaterialTheme.typography.labelMedium, color = CallixTextPrimary)
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(66.dp)
                                .clip(CircleShape)
                                .background(CallixGreen)
                                .clickable(onClick = onAccept)
                                .testTag("incoming_accept_button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Call, contentDescription = strings.acceptCall, tint = Color.White, modifier = Modifier.size(30.dp))
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(strings.acceptCall, style = MaterialTheme.typography.labelMedium, color = CallixTextPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun SlideToAnswerBar(
    label: String,
    onAnswered: () -> Unit,
) {
    var dragX by remember { mutableFloatStateOf(0f) }
    val maxSlidePx = 420f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(62.dp)
            .clip(RoundedCornerShape(50))
            .background(CallixCardElevated.copy(alpha = 0.9f))
            .border(1.dp, CallixGreen.copy(alpha = 0.4f), RoundedCornerShape(50))
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = CallixTextPrimary,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .align(Alignment.Center)
                .alpha((1f - (dragX / maxSlidePx)).coerceIn(0.2f, 1f)),
        )
        Box(
            modifier = Modifier
                .offset { IntOffset(dragX.roundToInt(), 0) }
                .size(50.dp)
                .clip(CircleShape)
                .background(CallixGreen)
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        dragX = (dragX + delta).coerceIn(0f, maxSlidePx)
                        if (dragX >= maxSlidePx * 0.85f) {
                            onAnswered()
                        }
                    },
                    onDragStopped = {
                        if (dragX < maxSlidePx * 0.85f) dragX = 0f
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.ChevronRight, contentDescription = label, tint = Color.White, modifier = Modifier.size(26.dp))
        }
    }
}
