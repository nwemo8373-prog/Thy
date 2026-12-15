package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.automirrored.filled.ScreenShare
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.model.ActiveCallSession
import com.example.domain.model.CallixLocalizedStrings
import com.example.domain.model.VoicePreset
import com.example.ui.components.CallerIdBadge
import com.example.ui.components.ContactAvatar
import com.example.ui.theme.CallixAmber
import com.example.ui.theme.CallixCard
import com.example.ui.theme.CallixCardElevated
import com.example.ui.theme.CallixGreen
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

@Composable
fun ActiveCallHost(
    session: ActiveCallSession,
    strings: CallixLocalizedStrings,
    isLiveMicActive: Boolean,
    micLevel: Float,
    onAccept: () -> Unit,
    onDecline: (quickReply: String?) -> Unit,
    onEndCall: (generateAiSummary: Boolean) -> Unit,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onToggleCameraFacing: () -> Unit,
    onToggleVideoMode: () -> Unit,
    onToggleScreenShare: () -> Unit,
    onTogglePip: () -> Unit,
    onToggleRecording: () -> Unit,
    onSelectVoicePreset: (VoicePreset) -> Unit,
    onUpdatePitch: (Float) -> Unit,
    onToggleLiveMicPreview: (hasAudioPerm: Boolean) -> Unit,
) {
    if (session.pipMode && !session.isIncomingRinging) {
        FloatingPipCallBubble(
            session = session,
            onExpand = onTogglePip,
            onEnd = { onEndCall(false) },
        )
        return
    }

    BackHandler {
        if (!session.isIncomingRinging) {
            onTogglePip()
        }
    }

    if (session.isIncomingRinging) {
        IncomingCallFullScreen(
            session = session,
            strings = strings,
            onAccept = onAccept,
            onDecline = { onDecline(null) },
            onQuickReply = { msg -> onDecline(msg) },
        )
    } else {
        InCallWebRtcScreen(
            session = session,
            strings = strings,
            isLiveMicActive = isLiveMicActive,
            micLevel = micLevel,
            onEndCall = onEndCall,
            onToggleMute = onToggleMute,
            onToggleSpeaker = onToggleSpeaker,
            onToggleCameraFacing = onToggleCameraFacing,
            onToggleVideoMode = onToggleVideoMode,
            onToggleScreenShare = onToggleScreenShare,
            onTogglePip = onTogglePip,
            onToggleRecording = onToggleRecording,
            onSelectVoicePreset = onSelectVoicePreset,
            onUpdatePitch = onUpdatePitch,
            onToggleLiveMicPreview = onToggleLiveMicPreview,
        )
    }
}

@Composable
private fun IncomingCallFullScreen(
    session: ActiveCallSession,
    strings: CallixLocalizedStrings,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onQuickReply: (String) -> Unit,
) {
    var showQuickReplies by remember { mutableStateOf(false) }
    val pulse = rememberInfiniteTransition(label = "ring_pulse")
    val ringScale by pulse.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "ring_scale",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(session.callBackground.gradientHexStart),
                        Color(session.callBackground.gradientHexEnd),
                        Color.Black,
                    )
                )
            )
            .safeDrawingPadding()
            .padding(24.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(24.dp))
                Text(
                    text = if (session.isVideoCall) "Incoming Callix HD Video · SIM ${session.simSlot}" else "Incoming Callix Call · SIM ${session.simSlot}",
                    style = MaterialTheme.typography.labelLarge,
                    color = ElectricBlue,
                )
                Spacer(Modifier.height(22.dp))
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(136.dp)
                            .scale(ringScale)
                            .clip(CircleShape)
                            .background(
                                if (session.spamScore >= 70) CallixRedSoft else ElectricBlueSoft
                            ),
                    )
                    ContactAvatar(
                        name = session.contactName,
                        photoUri = session.photoUri,
                        size = 112.dp,
                        isSpam = session.spamScore >= 70,
                    )
                }
                Spacer(Modifier.height(20.dp))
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
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Ringtone: ${session.customRingtone} · ${session.vibrationPattern}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CallixTextSecondary,
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AnimatedVisibility(visible = showQuickReplies) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(
                            "I'll call you back in 10 minutes.",
                            "In a meeting right now — text me!",
                            "On my way, talk soon.",
                        ).forEach { msg ->
                            Surface(
                                onClick = { onQuickReply(msg) },
                                shape = RoundedCornerShape(14.dp),
                                color = CallixCard,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CallixTextPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                )
                            }
                        }
                    }
                }

                Surface(
                    onClick = { showQuickReplies = !showQuickReplies },
                    shape = RoundedCornerShape(50),
                    color = CallixCardElevated,
                    modifier = Modifier.testTag("incoming_quick_reply_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Message, contentDescription = null, tint = CallixTextPrimary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.quickReply, style = MaterialTheme.typography.labelLarge, color = CallixTextPrimary)
                    }
                }

                Spacer(Modifier.height(28.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(74.dp)
                                .clip(CircleShape)
                                .background(CallixRed)
                                .clickable(onClick = onDecline)
                                .testTag("incoming_decline_button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.CallEnd, contentDescription = strings.declineCall, tint = Color.White, modifier = Modifier.size(34.dp))
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(strings.declineCall, style = MaterialTheme.typography.labelLarge, color = CallixTextPrimary)
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(74.dp)
                                .clip(CircleShape)
                                .background(CallixGreen)
                                .clickable(onClick = onAccept)
                                .testTag("incoming_accept_button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Call, contentDescription = strings.acceptCall, tint = Color.White, modifier = Modifier.size(34.dp))
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(strings.acceptCall, style = MaterialTheme.typography.labelLarge, color = CallixTextPrimary)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InCallWebRtcScreen(
    session: ActiveCallSession,
    strings: CallixLocalizedStrings,
    isLiveMicActive: Boolean,
    micLevel: Float,
    onEndCall: (generateAiSummary: Boolean) -> Unit,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onToggleCameraFacing: () -> Unit,
    onToggleVideoMode: () -> Unit,
    onToggleScreenShare: () -> Unit,
    onTogglePip: () -> Unit,
    onToggleRecording: () -> Unit,
    onSelectVoicePreset: (VoicePreset) -> Unit,
    onUpdatePitch: (Float) -> Unit,
    onToggleLiveMicPreview: (hasAudioPerm: Boolean) -> Unit,
) {
    val context = LocalContext.current
    var showVoiceChanger by remember { mutableStateOf(false) }

    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasAudioPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPerm = granted
    }
    val audioLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasAudioPerm = granted
        if (granted) onToggleLiveMicPreview(true)
    }

    val mins = session.elapsedSeconds / 60
    val secs = session.elapsedSeconds % 60
    val timerText = "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(session.callBackground.gradientHexStart),
                        Color(session.callBackground.gradientHexEnd),
                        Color.Black,
                    )
                )
            )
            .safeDrawingPadding(),
    ) {
        // Live CameraX preview when Video Call is active and Camera permission granted
        if (session.isVideoCall && hasCameraPerm && !session.screenSharing) {
            CameraXLivePreview(
                useFrontCamera = session.frontCamera,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.28f)),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar: HD badge, recording indicator, PiP toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(ElectricBlueSoft)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = if (session.screenSharing) "SCREEN SHARE" else if (session.isVideoCall) "WEBRTC HD" else "HD AUDIO",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricBlue,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (session.recording) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(CallixRedSoft)
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.FiberManualRecord, contentDescription = null, tint = CallixRed, modifier = Modifier.size(10.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("REC", style = MaterialTheme.typography.labelSmall, color = CallixRed, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Surface(
                    onClick = onTogglePip,
                    shape = CircleShape,
                    color = CallixCard.copy(alpha = 0.85f),
                ) {
                    Icon(
                        imageVector = Icons.Filled.PictureInPictureAlt,
                        contentDescription = "Picture in Picture",
                        tint = Color.White,
                        modifier = Modifier.padding(10.dp).size(20.dp),
                    )
                }
            }

            // Center participant identity
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (!session.isVideoCall || !hasCameraPerm || session.screenSharing) {
                    ContactAvatar(name = session.contactName, photoUri = session.photoUri, size = 104.dp)
                    Spacer(Modifier.height(14.dp))
                }
                Text(session.contactName, style = MaterialTheme.typography.headlineLarge, color = Color.White)
                Text(
                    text = "$timerText · SIM ${session.simSlot}",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                    color = ElectricBlue,
                )
                if (session.voicePreset != VoicePreset.NORMAL) {
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(CallixPurpleSoft)
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = "Voice: ${session.voicePreset.titleEn} (${String.format("%.2fx", session.pitchSlider)})",
                            style = MaterialTheme.typography.labelMedium,
                            color = CallixPurple,
                        )
                    }
                }
                if (session.isVideoCall && !hasCameraPerm) {
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { cameraLauncher.launch(Manifest.permission.CAMERA) },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    ) {
                        Text("Enable Camera for HD Video")
                    }
                }
            }

            // Bottom Controls + Live Voice Changer Panel
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AnimatedVisibility(visible = showVoiceChanger) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(CallixCard.copy(alpha = 0.94f))
                            .border(0.8.dp, CallixPurple.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(strings.voiceChangerTitle, style = MaterialTheme.typography.titleMedium, color = CallixPurple)
                            Surface(
                                onClick = {
                                    if (!hasAudioPerm) {
                                        audioLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    } else {
                                        onToggleLiveMicPreview(true)
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                color = if (isLiveMicActive) CallixGreen.copy(alpha = 0.2f) else CallixCardElevated,
                            ) {
                                Text(
                                    text = if (isLiveMicActive) "DSP Live ON" else "Test Live Mic",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isLiveMicActive) CallixGreen else CallixTextPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }

                        if (isLiveMicActive) {
                            LinearProgressIndicator(
                                progress = { micLevel.coerceIn(0.05f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)),
                                color = CallixPurple,
                                trackColor = CallixCardElevated,
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            VoicePreset.entries.forEach { preset ->
                                val active = session.voicePreset == preset
                                Surface(
                                    onClick = { onSelectVoicePreset(preset) },
                                    shape = RoundedCornerShape(50),
                                    color = if (active) CallixPurpleSoft else CallixCardElevated,
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        if (active) CallixPurple else CallixSeparator,
                                    ),
                                ) {
                                    Text(
                                        text = if (strings.isRtl) preset.titleAr else preset.titleEn,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) CallixPurple else CallixTextPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }

                        Column {
                            Text(
                                text = "Real-time Pitch: ${String.format("%.2fx", session.pitchSlider)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = CallixTextSecondary,
                            )
                            Slider(
                                value = session.pitchSlider,
                                onValueChange = onUpdatePitch,
                                valueRange = 0.55f..1.75f,
                                colors = SliderDefaults.colors(
                                    thumbColor = CallixPurple,
                                    activeTrackColor = CallixPurple,
                                ),
                            )
                        }
                    }
                }

                // 2 rows of WebRTC call controls
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(CallixCard.copy(alpha = 0.9f))
                        .padding(vertical = 14.dp, horizontal = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        CallControlPill(
                            icon = if (session.muted) Icons.Filled.MicOff else Icons.Filled.Mic,
                            label = if (session.muted) "Unmute" else "Mute",
                            active = session.muted,
                            onClick = onToggleMute,
                        )
                        CallControlPill(
                            icon = Icons.AutoMirrored.Filled.VolumeUp,
                            label = "Speaker",
                            active = session.speakerOn,
                            onClick = onToggleSpeaker,
                        )
                        CallControlPill(
                            icon = if (session.isVideoCall) Icons.Filled.Videocam else Icons.Filled.VideocamOff,
                            label = "Video",
                            active = session.isVideoCall,
                            onClick = onToggleVideoMode,
                        )
                        CallControlPill(
                            icon = Icons.Filled.Cameraswitch,
                            label = "Flip",
                            active = false,
                            onClick = onToggleCameraFacing,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        CallControlPill(
                            icon = Icons.Filled.GraphicEq,
                            label = "Voice FX",
                            active = showVoiceChanger || session.voicePreset != VoicePreset.NORMAL,
                            activeColor = CallixPurple,
                            onClick = { showVoiceChanger = !showVoiceChanger },
                        )
                        CallControlPill(
                            icon = Icons.AutoMirrored.Filled.ScreenShare,
                            label = "Share",
                            active = session.screenSharing,
                            onClick = onToggleScreenShare,
                        )
                        CallControlPill(
                            icon = Icons.Filled.FiberManualRecord,
                            label = "Record",
                            active = session.recording,
                            activeColor = CallixRed,
                            onClick = onToggleRecording,
                        )
                        CallControlPill(
                            icon = Icons.Filled.AutoAwesome,
                            label = "End + AI",
                            active = true,
                            activeColor = ElectricBlue,
                            onClick = { onEndCall(true) },
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(CallixRed)
                                .clickable { onEndCall(false) }
                                .testTag("active_call_end_button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.CallEnd, contentDescription = "End Call", tint = Color.White, modifier = Modifier.size(30.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingPipCallBubble(
    session: ActiveCallSession,
    onExpand: () -> Unit,
    onEnd: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(16.dp),
        contentAlignment = Alignment.TopEnd,
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(22.dp))
                .background(CallixCardElevated)
                .border(1.dp, ElectricBlue, RoundedCornerShape(22.dp))
                .clickable(onClick = onExpand)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ContactAvatar(name = session.contactName, photoUri = session.photoUri, size = 38.dp)
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = session.contactName,
                    style = MaterialTheme.typography.labelLarge,
                    color = CallixTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val m = session.elapsedSeconds / 60
                val s = session.elapsedSeconds % 60
                Text(
                    text = "PiP · ${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = ElectricBlue,
                )
            }
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(CallixRed)
                    .clickable(onClick = onEnd),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.CallEnd, contentDescription = "End Call", tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun CallControlPill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color = ElectricBlue,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(if (active) activeColor.copy(alpha = 0.25f) else CallixCardElevated)
                .border(
                    0.8.dp,
                    if (active) activeColor else Color.Transparent,
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) activeColor else CallixTextPrimary,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) activeColor else CallixTextSecondary,
        )
    }
}

@Composable
private fun CameraXLivePreview(
    useFrontCamera: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }

    DisposableEffect(useFrontCamera, lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        val listener = Runnable {
            runCatching {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val selector = if (useFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview)
            }
        }
        cameraProviderFuture.addListener(listener, executor)
        onDispose {
            runCatching { cameraProviderFuture.get().unbindAll() }
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier,
    )
}
