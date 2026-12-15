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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ScreenShare
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddIcCall
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.CallMerge
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.NoiseAware
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.DeviceTelecomHelper
import com.example.data.cache.CallixAppSettings
import com.example.data.cache.CustomVoicePreset
import com.example.domain.model.ActiveCallSession
import com.example.domain.model.AudioOutputRoute
import com.example.domain.model.CallixLocalizedStrings
import com.example.domain.model.VoicePreset
import com.example.ui.components.ContactAvatar
import com.example.ui.theme.CallixAmber
import com.example.ui.theme.CallixAmberSoft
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
    appSettings: CallixAppSettings,
    isLiveMicActive: Boolean,
    micLevel: Float,
    onAccept: () -> Unit,
    onDecline: (quickReply: String?, remindMinutes: Int?) -> Unit,
    onBlockAndReport: () -> Unit,
    onEndCall: (generateAiSummary: Boolean) -> Unit,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onSelectAudioOutput: (AudioOutputRoute) -> Unit,
    onToggleHold: () -> Unit,
    onAddAndMergeCall: () -> Unit,
    onUpdateNotes: (String) -> Unit,
    onSaveNotesToContact: () -> Unit,
    onToggleCameraFacing: () -> Unit,
    onToggleCameraMute: () -> Unit,
    onToggleVideoMode: () -> Unit,
    onCycleVideoQuality: () -> Unit,
    onToggleBeautyFilter: () -> Unit,
    onToggleBackgroundBlur: () -> Unit,
    onToggleLowLightBoost: () -> Unit,
    onToggleNoiseCancellation: () -> Unit,
    onToggleScreenShare: () -> Unit,
    onToggleRaiseHand: () -> Unit,
    onTogglePoorNetworkMode: () -> Unit,
    onAddGroupParticipant: (String) -> Unit,
    onTogglePip: () -> Unit,
    onToggleRecording: () -> Unit,
    onSelectVoicePreset: (VoicePreset) -> Unit,
    onUpdateVoiceSliders: (pitch: Float?, speed: Float?, reverb: Float?, formant: Float?) -> Unit,
    onToggleEarphonePreview: () -> Unit,
    onSaveCustomVoicePreset: (String) -> Unit,
    onApplyCustomVoicePreset: (CustomVoicePreset) -> Unit,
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
        if (!session.isIncomingRinging) onTogglePip()
    }

    if (session.isIncomingRinging) {
        IncomingCallFullScreen(
            session = session,
            strings = strings,
            appSettings = appSettings,
            onAccept = onAccept,
            onDecline = onDecline,
            onBlockAndReport = onBlockAndReport,
        )
    } else {
        InCallWebRtcScreen(
            session = session,
            strings = strings,
            appSettings = appSettings,
            isLiveMicActive = isLiveMicActive,
            micLevel = micLevel,
            onEndCall = onEndCall,
            onToggleMute = onToggleMute,
            onToggleSpeaker = onToggleSpeaker,
            onSelectAudioOutput = onSelectAudioOutput,
            onToggleHold = onToggleHold,
            onAddAndMergeCall = onAddAndMergeCall,
            onUpdateNotes = onUpdateNotes,
            onSaveNotesToContact = onSaveNotesToContact,
            onToggleCameraFacing = onToggleCameraFacing,
            onToggleCameraMute = onToggleCameraMute,
            onToggleVideoMode = onToggleVideoMode,
            onCycleVideoQuality = onCycleVideoQuality,
            onToggleBeautyFilter = onToggleBeautyFilter,
            onToggleBackgroundBlur = onToggleBackgroundBlur,
            onToggleLowLightBoost = onToggleLowLightBoost,
            onToggleNoiseCancellation = onToggleNoiseCancellation,
            onToggleScreenShare = onToggleScreenShare,
            onToggleRaiseHand = onToggleRaiseHand,
            onTogglePoorNetworkMode = onTogglePoorNetworkMode,
            onAddGroupParticipant = onAddGroupParticipant,
            onTogglePip = onTogglePip,
            onToggleRecording = onToggleRecording,
            onSelectVoicePreset = onSelectVoicePreset,
            onUpdateVoiceSliders = onUpdateVoiceSliders,
            onToggleEarphonePreview = onToggleEarphonePreview,
            onSaveCustomVoicePreset = onSaveCustomVoicePreset,
            onApplyCustomVoicePreset = onApplyCustomVoicePreset,
            onToggleLiveMicPreview = onToggleLiveMicPreview,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InCallWebRtcScreen(
    session: ActiveCallSession,
    strings: CallixLocalizedStrings,
    appSettings: CallixAppSettings,
    isLiveMicActive: Boolean,
    micLevel: Float,
    onEndCall: (generateAiSummary: Boolean) -> Unit,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onSelectAudioOutput: (AudioOutputRoute) -> Unit,
    onToggleHold: () -> Unit,
    onAddAndMergeCall: () -> Unit,
    onUpdateNotes: (String) -> Unit,
    onSaveNotesToContact: () -> Unit,
    onToggleCameraFacing: () -> Unit,
    onToggleCameraMute: () -> Unit,
    onToggleVideoMode: () -> Unit,
    onCycleVideoQuality: () -> Unit,
    onToggleBeautyFilter: () -> Unit,
    onToggleBackgroundBlur: () -> Unit,
    onToggleLowLightBoost: () -> Unit,
    onToggleNoiseCancellation: () -> Unit,
    onToggleScreenShare: () -> Unit,
    onToggleRaiseHand: () -> Unit,
    onTogglePoorNetworkMode: () -> Unit,
    onAddGroupParticipant: (String) -> Unit,
    onTogglePip: () -> Unit,
    onToggleRecording: () -> Unit,
    onSelectVoicePreset: (VoicePreset) -> Unit,
    onUpdateVoiceSliders: (pitch: Float?, speed: Float?, reverb: Float?, formant: Float?) -> Unit,
    onToggleEarphonePreview: () -> Unit,
    onSaveCustomVoicePreset: (String) -> Unit,
    onApplyCustomVoicePreset: (CustomVoicePreset) -> Unit,
    onToggleLiveMicPreview: (hasAudioPerm: Boolean) -> Unit,
) {
    val context = LocalContext.current
    var showVoiceChanger by remember { mutableStateOf(false) }
    var showInCallKeypad by remember { mutableStateOf(false) }
    var showAudioPicker by remember { mutableStateOf(false) }
    var showNotesDialog by remember { mutableStateOf(false) }
    var showSavePresetDialog by remember { mutableStateOf(false) }
    var lastReaction by remember { mutableStateOf<String?>(null) }
    var dtmfSequence by remember { mutableStateOf("") }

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
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasCameraPerm = it }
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
        if (session.isVideoCall && hasCameraPerm && !session.screenSharing && !session.cameraMuted) {
            CameraXLivePreview(
                useFrontCamera = session.frontCamera,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Color.Black.copy(
                            alpha = when {
                                session.backgroundBlur -> 0.42f
                                session.lowLightBoost -> 0.12f
                                else -> 0.25f
                            }
                        )
                    ),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top Status Bar: Quality, Signal, Recording Legal Notice, PiP
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            onClick = onCycleVideoQuality,
                            shape = RoundedCornerShape(50),
                            color = ElectricBlueSoft,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Filled.SignalCellularAlt, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (session.screenSharing) "SCREEN SHARE" else if (session.isVideoCall) session.videoQuality else "${session.callVia.labelEn} · ${session.signalBars}/4",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricBlue,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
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
                                Text("REC · Consent Notice", style = MaterialTheme.typography.labelSmall, color = CallixRed, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            onClick = onTogglePoorNetworkMode,
                            shape = CircleShape,
                            color = if (session.poorNetworkMode) CallixAmberSoft else CallixCard.copy(alpha = 0.85f),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WifiOff,
                                contentDescription = "Simulate poor network",
                                tint = if (session.poorNetworkMode) CallixAmber else CallixTextSecondary,
                                modifier = Modifier.padding(9.dp).size(18.dp),
                            )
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
                                modifier = Modifier.padding(9.dp).size(18.dp),
                            )
                        }
                    }
                }

                if (session.poorNetworkMode) {
                    Surface(shape = RoundedCornerShape(12.dp), color = CallixAmberSoft, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Poor network detected — automatically switched to audio-only to preserve call clarity.",
                            style = MaterialTheme.typography.labelSmall,
                            color = CallixAmber,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }

                if (session.recording) {
                    Text(
                        text = "Legal notice: All participants should be informed that this call is being recorded.",
                        style = MaterialTheme.typography.labelSmall,
                        color = CallixTextSecondary,
                    )
                }
            }

            // Center Area: Group Video Grid OR Audio Avatar + Active Features
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                if (session.isVideoCall && session.groupParticipants.size > 1) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp),
                    ) {
                        items(session.groupParticipants) { participant ->
                            Box(
                                modifier = Modifier
                                    .height(86.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(CallixCard.copy(alpha = 0.85f))
                                    .border(0.8.dp, ElectricBlue.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    ContactAvatar(name = participant, size = 38.dp)
                                    Spacer(Modifier.height(4.dp))
                                    Text(participant, style = MaterialTheme.typography.labelSmall, color = CallixTextPrimary, maxLines = 1)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                } else if (!session.isVideoCall || !hasCameraPerm || session.cameraMuted || session.screenSharing) {
                    ContactAvatar(name = session.contactName, photoUri = session.photoUri, size = 96.dp)
                    Spacer(Modifier.height(10.dp))
                }

                Text(session.contactName, style = MaterialTheme.typography.headlineLarge, color = Color.White)
                Text(
                    text = buildString {
                        append(if (session.onHold) "ON HOLD · " else "")
                        append("$timerText · ${session.audioOutput.label}")
                        if (session.mergedCallsCount > 1) append(" · ${session.mergedCallsCount} merged")
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                    color = if (session.onHold) CallixAmber else ElectricBlue,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                    if (session.voicePreset != VoicePreset.NORMAL) {
                        Surface(shape = RoundedCornerShape(50), color = CallixPurpleSoft) {
                            Text(
                                text = "Voice: ${session.voicePreset.titleEn} (${String.format("%.2fx", session.pitchSlider)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = CallixPurple,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                    if (session.handRaised) {
                        Surface(shape = RoundedCornerShape(50), color = CallixAmberSoft) {
                            Text("✋ Hand Raised", style = MaterialTheme.typography.labelSmall, color = CallixAmber, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                    }
                    lastReaction?.let { react ->
                        Surface(shape = RoundedCornerShape(50), color = ElectricBlueSoft) {
                            Text(react, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                    }
                }

                if (session.isVideoCall && !hasCameraPerm) {
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { cameraLauncher.launch(Manifest.permission.CAMERA) },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    ) {
                        Text("Enable Camera for HD Video")
                    }
                }
            }

            // Expandable Drawers (Voice Changer E / Video Filters D / In-Call Keypad C)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Video Effects & Reactions bar (Part D)
                AnimatedVisibility(visible = session.isVideoCall) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(CallixCard.copy(alpha = 0.88f))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            VideoFeatureChip(Icons.Filled.Face, "Beauty", session.beautyFilter, onToggleBeautyFilter)
                            VideoFeatureChip(Icons.Filled.BlurOn, "Bg Blur", session.backgroundBlur, onToggleBackgroundBlur)
                            VideoFeatureChip(Icons.Filled.LightMode, "Low-Light", session.lowLightBoost, onToggleLowLightBoost)
                            VideoFeatureChip(Icons.Filled.NoiseAware, "Noise Cancel", session.noiseCancellation, onToggleNoiseCancellation)
                            VideoFeatureChip(Icons.Filled.VideocamOff, "Cam Off", session.cameraMuted, onToggleCameraMute)
                            VideoFeatureChip(Icons.Filled.PanTool, "Raise Hand", session.handRaised, onToggleRaiseHand)
                            VideoFeatureChip(Icons.Filled.GroupAdd, "+Guest (${session.groupParticipants.size}/8)", false) {
                                onAddGroupParticipant("Guest ${session.groupParticipants.size + 1}")
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Reactions:", style = MaterialTheme.typography.labelSmall, color = CallixTextSecondary)
                            listOf("❤️", "🔥", "👏", "😂", "👍").forEach { emoji ->
                                Surface(
                                    onClick = { lastReaction = "$emoji Sent" },
                                    shape = CircleShape,
                                    color = CallixCardElevated,
                                ) {
                                    Text(emoji, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp), fontSize = 15.sp)
                                }
                            }
                        }
                    }
                }

                // Live Voice Changer Panel (Part E)
                AnimatedVisibility(visible = showVoiceChanger) {
                    VoiceChangerPanel(
                        session = session,
                        strings = strings,
                        customPresets = appSettings.customVoicePresets,
                        isLiveMicActive = isLiveMicActive,
                        micLevel = micLevel,
                        hasAudioPerm = hasAudioPerm,
                        onRequestAudioPerm = { audioLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                        onToggleLiveMic = { onToggleLiveMicPreview(true) },
                        onSelectPreset = onSelectVoicePreset,
                        onApplyCustomPreset = onApplyCustomVoicePreset,
                        onUpdateSliders = onUpdateVoiceSliders,
                        onToggleEarphonePreview = onToggleEarphonePreview,
                        onSavePresetClick = { showSavePresetDialog = true },
                    )
                }

                // In-call DTMF Keypad (Part C)
                AnimatedVisibility(visible = showInCallKeypad) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(CallixCard.copy(alpha = 0.95f))
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = if (dtmfSequence.isEmpty()) "Tap digits to send DTMF" else dtmfSequence,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                            color = ElectricBlue,
                        )
                        Spacer(Modifier.height(8.dp))
                        listOf(listOf('1', '2', '3'), listOf('4', '5', '6'), listOf('7', '8', '9'), listOf('*', '0', '#')).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(vertical = 3.dp)) {
                                row.forEach { d ->
                                    Surface(
                                        onClick = {
                                            DeviceTelecomHelper.playDtmfTone(d)
                                            dtmfSequence += d
                                        },
                                        shape = CircleShape,
                                        color = CallixCardElevated,
                                        modifier = Modifier.size(46.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(d.toString(), style = MaterialTheme.typography.titleMedium, color = CallixTextPrimary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Call Controls Grid (Mute, Audio Output, Keypad, Hold, Add/Merge, Video, Record, Voice FX, Notes, Share, End + AI)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(CallixCard.copy(alpha = 0.92f))
                        .padding(vertical = 12.dp, horizontal = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        CallControlPill(
                            icon = if (session.muted) Icons.Filled.MicOff else Icons.Filled.Mic,
                            label = if (session.muted) "Unmute" else "Mute",
                            active = session.muted,
                            onClick = onToggleMute,
                        )
                        CallControlPill(
                            icon = Icons.AutoMirrored.Filled.VolumeUp,
                            label = "Audio",
                            active = session.speakerOn || session.audioOutput != AudioOutputRoute.EARPIECE,
                            onClick = { showAudioPicker = true },
                        )
                        CallControlPill(
                            icon = Icons.Filled.Dialpad,
                            label = "Keypad",
                            active = showInCallKeypad,
                            onClick = { showInCallKeypad = !showInCallKeypad },
                        )
                        CallControlPill(
                            icon = Icons.Filled.Pause,
                            label = if (session.onHold) "Resume" else "Hold",
                            active = session.onHold,
                            activeColor = CallixAmber,
                            onClick = onToggleHold,
                        )
                        CallControlPill(
                            icon = if (session.mergedCallsCount > 1) Icons.Filled.CallMerge else Icons.Filled.AddIcCall,
                            label = if (session.mergedCallsCount > 1) "Merged" else "Add/Merge",
                            active = session.mergedCallsCount > 1,
                            onClick = onAddAndMergeCall,
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        CallControlPill(
                            icon = if (session.isVideoCall) Icons.Filled.Videocam else Icons.Filled.VideocamOff,
                            label = "Video",
                            active = session.isVideoCall,
                            onClick = onToggleVideoMode,
                        )
                        CallControlPill(
                            icon = Icons.Filled.GraphicEq,
                            label = "Voice FX",
                            active = showVoiceChanger || session.voicePreset != VoicePreset.NORMAL,
                            activeColor = CallixPurple,
                            onClick = { showVoiceChanger = !showVoiceChanger },
                        )
                        CallControlPill(
                            icon = Icons.Filled.FiberManualRecord,
                            label = "Record",
                            active = session.recording,
                            activeColor = CallixRed,
                            onClick = onToggleRecording,
                        )
                        CallControlPill(
                            icon = Icons.Filled.EditNote,
                            label = "Notes",
                            active = session.notes.isNotBlank(),
                            onClick = { showNotesDialog = true },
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
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CallControlPill(
                            icon = Icons.Filled.Cameraswitch,
                            label = "Flip Cam",
                            active = false,
                            onClick = onToggleCameraFacing,
                        )
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(CallixRed)
                                .clickable { onEndCall(false) }
                                .testTag("active_call_end_button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.CallEnd, contentDescription = "End Call", tint = Color.White, modifier = Modifier.size(28.dp))
                        }
                        CallControlPill(
                            icon = Icons.AutoMirrored.Filled.ScreenShare,
                            label = "Share",
                            active = session.screenSharing,
                            onClick = onToggleScreenShare,
                        )
                    }
                }
            }
        }
    }

    if (showAudioPicker) {
        AlertDialog(
            onDismissRequest = { showAudioPicker = false },
            containerColor = CallixCard,
            title = { Text("Audio Output Device", color = CallixTextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AudioOutputRoute.entries.forEach { route ->
                        val active = session.audioOutput == route
                        Surface(
                            onClick = {
                                onSelectAudioOutput(route)
                                showAudioPicker = false
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) ElectricBlueSoft else CallixCardElevated,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = route.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (active) ElectricBlue else CallixTextPrimary,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAudioPicker = false }) { Text("Close", color = ElectricBlue) }
            },
        )
    }

    if (showNotesDialog) {
        AlertDialog(
            onDismissRequest = { showNotesDialog = false },
            containerColor = CallixCard,
            title = { Text("In-Call Notes (${session.contactName})", color = CallixTextPrimary) },
            text = {
                OutlinedTextField(
                    value = session.notes,
                    onValueChange = onUpdateNotes,
                    label = { Text("Notes saved to contact profile") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveNotesToContact()
                        showNotesDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                ) {
                    Text("Save to Profile")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNotesDialog = false }) { Text("Close", color = CallixTextSecondary) }
            },
        )
    }

    if (showSavePresetDialog) {
        var presetName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSavePresetDialog = false },
            containerColor = CallixCard,
            title = { Text("Save Custom Voice Preset", color = CallixTextPrimary) },
            text = {
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it },
                    label = { Text("Preset Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveCustomVoicePreset(presetName)
                        showSavePresetDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CallixPurple),
                ) {
                    Text("Save Preset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSavePresetDialog = false }) { Text("Cancel", color = CallixTextSecondary) }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VoiceChangerPanel(
    session: ActiveCallSession,
    strings: CallixLocalizedStrings,
    customPresets: List<CustomVoicePreset>,
    isLiveMicActive: Boolean,
    micLevel: Float,
    hasAudioPerm: Boolean,
    onRequestAudioPerm: () -> Unit,
    onToggleLiveMic: () -> Unit,
    onSelectPreset: (VoicePreset) -> Unit,
    onApplyCustomPreset: (CustomVoicePreset) -> Unit,
    onUpdateSliders: (pitch: Float?, speed: Float?, reverb: Float?, formant: Float?) -> Unit,
    onToggleEarphonePreview: () -> Unit,
    onSavePresetClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(300.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(CallixCard.copy(alpha = 0.96f))
            .border(0.8.dp, CallixPurple.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(strings.voiceChangerTitle, style = MaterialTheme.typography.titleMedium, color = CallixPurple)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    onClick = onSavePresetClick,
                    shape = RoundedCornerShape(50),
                    color = CallixCardElevated,
                ) {
                    Text("Save Custom", style = MaterialTheme.typography.labelSmall, color = ElectricBlue, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                }
                Surface(
                    onClick = { if (!hasAudioPerm) onRequestAudioPerm() else onToggleLiveMic() },
                    shape = RoundedCornerShape(50),
                    color = if (isLiveMicActive) CallixGreen.copy(alpha = 0.22f) else CallixCardElevated,
                ) {
                    Text(
                        text = if (isLiveMicActive) "DSP Live ON" else "Test Live Mic",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isLiveMicActive) CallixGreen else CallixTextPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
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

        // Large Preset Cards (9 presets)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            VoicePreset.entries.forEach { preset ->
                val active = session.voicePreset == preset
                Surface(
                    onClick = { onSelectPreset(preset) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) CallixPurpleSoft else CallixCardElevated,
                    border = androidx.compose.foundation.BorderStroke(1.dp, if (active) CallixPurple else CallixSeparator),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(
                            text = if (strings.isRtl) preset.titleAr else preset.titleEn,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) CallixPurple else CallixTextPrimary,
                        )
                        Text(
                            text = "${String.format("%.2fx", preset.pitchFactor)} pitch",
                            style = MaterialTheme.typography.labelSmall,
                            color = CallixTextSecondary,
                        )
                    }
                }
            }
            customPresets.forEach { custom ->
                Surface(
                    onClick = { onApplyCustomPreset(custom) },
                    shape = RoundedCornerShape(14.dp),
                    color = ElectricBlueSoft,
                    border = androidx.compose.foundation.BorderStroke(1.dp, ElectricBlue),
                ) {
                    Text(
                        text = "★ ${custom.name}",
                        style = MaterialTheme.typography.labelLarge,
                        color = ElectricBlue,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }
        }

        // Earphone preview toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Headphones, contentDescription = null, tint = CallixPurple, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Preview in earphones before applying", style = MaterialTheme.typography.labelMedium, color = CallixTextPrimary)
            }
            Switch(checked = session.earphonePreview, onCheckedChange = { onToggleEarphonePreview() })
        }

        VoiceSliderRow("Pitch", "${String.format("%.2fx", session.pitchSlider)}", session.pitchSlider, 0.55f..1.75f) {
            onUpdateSliders(it, null, null, null)
        }
        VoiceSliderRow("Speed", "${String.format("%.2fx", session.speedSlider)}", session.speedSlider, 0.75f..1.35f) {
            onUpdateSliders(null, it, null, null)
        }
        VoiceSliderRow("Reverb", "${(session.reverbSlider * 100).toInt()}%", session.reverbSlider, 0f..0.9f) {
            onUpdateSliders(null, null, it, null)
        }
        VoiceSliderRow("Formant", "${String.format("%.2f", session.formantSlider)}", session.formantSlider, 0.7f..1.4f) {
            onUpdateSliders(null, null, null, it)
        }
    }
}

@Composable
private fun VoiceSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = CallixTextSecondary)
            Text(valueText, style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily), color = CallixPurple)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = CallixPurple, activeTrackColor = CallixPurple),
        )
    }
}

@Composable
private fun VideoFeatureChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (active) ElectricBlueSoft else CallixCardElevated,
        border = androidx.compose.foundation.BorderStroke(0.8.dp, if (active) ElectricBlue else CallixSeparator),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = if (active) ElectricBlue else CallixTextSecondary, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = if (active) ElectricBlue else CallixTextPrimary)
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
            .padding(horizontal = 4.dp, vertical = 3.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(if (active) activeColor.copy(alpha = 0.25f) else CallixCardElevated)
                .border(0.8.dp, if (active) activeColor else Color.Transparent, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) activeColor else CallixTextPrimary,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) activeColor else CallixTextSecondary,
            maxLines = 1,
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
                val selector = if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview)
            }
        }
        cameraProviderFuture.addListener(listener, executor)
        onDispose { runCatching { cameraProviderFuture.get().unbindAll() } }
    }

    AndroidView(factory = { previewView }, modifier = modifier)
}
