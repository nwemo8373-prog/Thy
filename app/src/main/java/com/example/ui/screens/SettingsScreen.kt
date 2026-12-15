package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.DeviceTelecomHelper
import com.example.data.MockSeedData
import com.example.domain.model.AiCallSummary
import com.example.domain.model.BlockedNumber
import com.example.domain.model.CallixLocalizedStrings
import com.example.domain.model.UserProfile
import com.example.ui.components.ContactAvatar
import com.example.ui.components.IosGroupDivider
import com.example.ui.components.IosGroupedCard
import com.example.ui.components.IosSettingsRow
import com.example.ui.theme.CallixAmber
import com.example.ui.theme.CallixBlack
import com.example.ui.theme.CallixCard
import com.example.ui.theme.CallixCardElevated
import com.example.ui.theme.CallixGreen
import com.example.ui.theme.CallixPurple
import com.example.ui.theme.CallixRed
import com.example.ui.theme.CallixSeparator
import com.example.ui.theme.CallixTextPrimary
import com.example.ui.theme.CallixTextSecondary
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft

@Composable
fun SettingsScreen(
    strings: CallixLocalizedStrings,
    profile: UserProfile,
    blockedNumbers: List<BlockedNumber>,
    aiSummaries: List<AiCallSummary>,
    lastBackupLabel: String,
    isCloudBacked: Boolean = true,
    onBack: () -> Unit,
    onOpenPaywall: () -> Unit,
    onUpdateSettings: (Map<String, Any>) -> Unit,
    onBlockNumber: (phone: String, label: String, reason: String) -> Unit,
    onUnblockNumber: (String) -> Unit,
    onTriggerBackup: () -> Unit,
    onSignOut: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    var showBlockManager by remember { mutableStateOf(false) }
    var showProfileViewers by remember { mutableStateOf(false) }
    var showPermissionsSheet by remember { mutableStateOf(false) }
    var showAiHistory by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    var isDefaultDialer by remember { mutableStateOf(DeviceTelecomHelper.isDefaultDialer(context)) }
    var isDefaultSms by remember { mutableStateOf(DeviceTelecomHelper.isDefaultSmsApp(context)) }

    val roleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
        onResult = {
            isDefaultDialer = DeviceTelecomHelper.isDefaultDialer(context)
            isDefaultSms = DeviceTelecomHelper.isDefaultSmsApp(context)
        },
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CallixBlack)
            .safeDrawingPadding(),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = ElectricBlue)
            }
            Text(
                text = strings.settingsTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = CallixTextPrimary,
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Account & Profile + Who Viewed My Profile
            item {
                SectionLabel("Account & Profile")
                IosGroupedCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ContactAvatar(name = profile.displayName, size = 54.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile.displayName, style = MaterialTheme.typography.titleLarge, color = CallixTextPrimary)
                            Text(profile.email.ifBlank { profile.phoneNumber }, style = MaterialTheme.typography.bodyMedium, color = CallixTextSecondary)
                            Text(
                                text = if (isCloudBacked) "${profile.phoneNumber} · Cloud Sync" else "${profile.phoneNumber} · Offline Local",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isCloudBacked) ElectricBlue else CallixAmber,
                            )
                        }
                    }
                    IosGroupDivider()
                    IosSettingsRow(
                        icon = Icons.Filled.Visibility,
                        iconTint = CallixPurple,
                        title = strings.whoViewedProfile,
                        subtitle = "${profile.profileViewsCount} profile lookups this week",
                        badge = if (profile.subscriptionTier == "free") "PRO" else null,
                        onClick = { showProfileViewers = true },
                    )
                }
            }

            // 2. Subscription
            item {
                SectionLabel("Subscription")
                IosGroupedCard {
                    val planName = when (profile.subscriptionTier) {
                        "yearly" -> "Callix Pro Yearly"
                        "monthly" -> "Callix Pro Monthly"
                        else -> "Free Plan"
                    }
                    IosSettingsRow(
                        icon = Icons.Filled.Star,
                        iconTint = CallixAmber,
                        title = strings.upgradeToPro,
                        subtitle = "Active: $planName",
                        badge = if (profile.subscriptionTier == "free") "42% OFF" else "ACTIVE",
                        onClick = onOpenPaywall,
                    )
                }
            }

            // 3. Ringtones & Sounds
            item {
                SectionLabel("Ringtones & Sounds")
                IosGroupedCard {
                    IosSettingsRow(
                        icon = Icons.Filled.MusicNote,
                        iconTint = ElectricBlue,
                        title = "Default Ringtone",
                        subtitle = "Callix Pulse · Tap to preview",
                        onClick = { DeviceTelecomHelper.previewRingtone(context) },
                    )
                    IosGroupDivider()
                    IosSettingsRow(
                        icon = Icons.Filled.PhoneAndroid,
                        iconTint = CallixPurple,
                        title = "Haptic Vibration Pattern",
                        subtitle = "Heartbeat · Tap to test vibration",
                        onClick = { DeviceTelecomHelper.previewVibrationPattern(context, "Heartbeat") },
                    )
                }
            }

            // 4. Blocking & Spam + 5. Caller ID
            item {
                SectionLabel("Blocking, Spam & Caller ID")
                IosGroupedCard {
                    IosSettingsRow(
                        icon = Icons.Filled.Block,
                        iconTint = CallixRed,
                        title = "Blocked Numbers",
                        subtitle = "${blockedNumbers.size} blocked numbers",
                        onClick = { showBlockManager = true },
                    )
                    IosGroupDivider()
                    SettingsSwitchRow(
                        title = "Block Unknown Callers",
                        subtitle = "Auto-reject hidden or private numbers",
                        checked = profile.blockUnknownCallers,
                        onCheckedChange = { onUpdateSettings(mapOf("blockUnknownCallers" to it)) },
                    )
                    IosGroupDivider()
                    SettingsSwitchRow(
                        title = "Silence Suspected Spam",
                        subtitle = "Suppress high-risk robocalls silently",
                        checked = profile.silenceSpam,
                        onCheckedChange = { onUpdateSettings(mapOf("silenceSpam" to it)) },
                    )
                    IosGroupDivider()
                    SettingsSwitchRow(
                        title = "Live Caller ID Shield",
                        subtitle = "Identify callers before you answer",
                        checked = profile.callerIdEnabled,
                        onCheckedChange = { onUpdateSettings(mapOf("callerIdEnabled" to it)) },
                    )
                    IosGroupDivider()
                    IosSettingsRow(
                        icon = Icons.Filled.Shield,
                        iconTint = if (isDefaultDialer) CallixGreen else ElectricBlue,
                        title = "Default Phone Dialer App",
                        subtitle = if (isDefaultDialer) "Callix is your default dialer" else "Tap to register via RoleManager",
                        badge = if (isDefaultDialer) "DEFAULT" else "SET",
                        onClick = {
                            DeviceTelecomHelper.createDefaultDialerIntent(context)?.let { roleLauncher.launch(it) }
                        },
                    )
                }
            }

            // 6. Messages
            item {
                SectionLabel("Messages")
                IosGroupedCard {
                    IosSettingsRow(
                        icon = Icons.AutoMirrored.Filled.Message,
                        iconTint = if (isDefaultSms) CallixGreen else ElectricBlue,
                        title = "Default SMS Messaging App",
                        subtitle = if (isDefaultSms) "Callix handles SMS & spam filtering" else "Tap to register as Default SMS",
                        badge = if (isDefaultSms) "DEFAULT" else "SET",
                        onClick = {
                            DeviceTelecomHelper.createDefaultSmsIntent(context)?.let { roleLauncher.launch(it) }
                        },
                    )
                }
            }

            // 7. Video & Voice
            item {
                SectionLabel("Video & Voice")
                IosGroupedCard {
                    SettingsSwitchRow(
                        title = "Call Recording Legal Consent",
                        subtitle = "Show recording indicator when legally allowed",
                        checked = profile.callRecordingConsent,
                        onCheckedChange = { onUpdateSettings(mapOf("callRecordingConsent" to it)) },
                    )
                    IosGroupDivider()
                    IosSettingsRow(
                        icon = Icons.Filled.GraphicEq,
                        iconTint = CallixPurple,
                        title = "Live Voice Changer Engine",
                        subtitle = "7 DSP presets + real-time pitch slider",
                        onClick = { showPermissionsSheet = true },
                    )
                }
            }

            // 8. Privacy & Permissions
            item {
                SectionLabel("Privacy & Permissions")
                IosGroupedCard {
                    IosSettingsRow(
                        icon = Icons.Filled.Lock,
                        iconTint = CallixGreen,
                        title = "Permissions & Data Privacy",
                        subtitle = "Grant Phone, Contacts, Camera & Mic only when needed",
                        onClick = { showPermissionsSheet = true },
                    )
                }
            }

            // 9. Backup & AI Call Summaries
            item {
                SectionLabel("Backup & AI History")
                IosGroupedCard {
                    IosSettingsRow(
                        icon = Icons.Filled.CloudDone,
                        iconTint = ElectricBlue,
                        title = "Cloud Backup & Restore",
                        subtitle = lastBackupLabel,
                        onClick = onTriggerBackup,
                    )
                    IosGroupDivider()
                    IosSettingsRow(
                        icon = Icons.Filled.AutoAwesome,
                        iconTint = CallixPurple,
                        title = strings.aiSummaryTitle,
                        subtitle = "${aiSummaries.size} saved call summaries",
                        onClick = { showAiHistory = true },
                    )
                }
            }

            // 10. Appearance & 11. Language (Arabic / English RTL)
            item {
                SectionLabel("Appearance & Language")
                IosGroupedCard {
                    IosSettingsRow(
                        icon = Icons.Filled.Palette,
                        iconTint = CyanGlow,
                        title = "Appearance",
                        subtitle = "OLED Pure Black (#000) · Electric Blue (#0A84FF)",
                        onClick = {},
                    )
                    IosGroupDivider()
                    IosSettingsRow(
                        icon = Icons.Filled.Language,
                        iconTint = ElectricBlue,
                        title = "Language / اللغة",
                        subtitle = if (profile.languageCode == "ar") "العربية (RTL مفعل)" else "English (LTR)",
                        badge = if (profile.languageCode == "ar") "AR" else "EN",
                        onClick = {
                            val nextLang = if (profile.languageCode == "ar") "en" else "ar"
                            onUpdateSettings(mapOf("languageCode" to nextLang))
                        },
                    )
                }
            }

            // 12. About & Sign Out
            item {
                SectionLabel("About")
                IosGroupedCard {
                    IosSettingsRow(
                        icon = Icons.Filled.Info,
                        iconTint = CallixTextSecondary,
                        title = "About Callix",
                        subtitle = "Version 1.0 · Call. Video. Protect.",
                        onClick = { showAboutDialog = true },
                    )
                    IosGroupDivider()
                    IosSettingsRow(
                        icon = Icons.AutoMirrored.Filled.Logout,
                        iconTint = CallixRed,
                        title = strings.signOut,
                        subtitle = "Disconnect Google account from this device",
                        onClick = onSignOut,
                    )
                }
            }

            item { Spacer(Modifier.height(28.dp)) }
        }
    }

    if (showBlockManager) {
        BlockedNumbersDialog(
            blockedNumbers = blockedNumbers,
            onDismiss = { showBlockManager = false },
            onAddBlock = { phone, label ->
                onBlockNumber(phone, label, "Manually blocked")
            },
            onUnblock = onUnblockNumber,
        )
    }

    if (showProfileViewers) {
        ProfileViewersDialog(
            isPro = profile.subscriptionTier != "free",
            onDismiss = { showProfileViewers = false },
            onUpgrade = {
                showProfileViewers = false
                onOpenPaywall()
            },
        )
    }

    if (showPermissionsSheet) {
        PermissionsExplainerDialog(onDismiss = { showPermissionsSheet = false })
    }

    if (showAiHistory) {
        AiSummariesHistoryDialog(
            summaries = aiSummaries,
            onDismiss = { showAiHistory = false },
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = CallixCard,
            title = { Text("About Callix", color = CallixTextPrimary) },
            text = {
                Text(
                    "Callix v1.0\n\nFull dialer & SMS replacement with Caller ID Shield, in-app HD video calling, real-time voice changer, cloud backup, and AI call summaries.",
                    color = CallixTextSecondary,
                )
            },
            confirmButton = {
                Button(onClick = { showAboutDialog = false }, colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)) {
                    Text("Close")
                }
            },
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = CallixTextSecondary,
        modifier = Modifier.padding(start = 6.dp, bottom = 6.dp),
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = CallixTextPrimary, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = CallixTextSecondary)
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = ElectricBlue,
            ),
        )
    }
}

@Composable
private fun BlockedNumbersDialog(
    blockedNumbers: List<BlockedNumber>,
    onDismiss: () -> Unit,
    onAddBlock: (phone: String, label: String) -> Unit,
    onUnblock: (String) -> Unit,
) {
    var phone by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CallixCard,
        title = { Text("Block List (${blockedNumbers.size})", color = CallixTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone number to block") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Label (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        if (phone.isNotBlank()) {
                            onAddBlock(phone.trim(), label.ifBlank { "Blocked" })
                            phone = ""
                            label = ""
                        }
                    },
                    enabled = phone.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = CallixRed),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Add to Block List")
                }

                LazyColumn(modifier = Modifier.height(180.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(blockedNumbers, key = { it.id }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(CallixCardElevated)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.phoneNumber, style = MaterialTheme.typography.labelLarge, color = CallixTextPrimary)
                                if (item.label.isNotBlank()) {
                                    Text(item.label, style = MaterialTheme.typography.labelSmall, color = CallixTextSecondary)
                                }
                            }
                            IconButton(onClick = { onUnblock(item.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Unblock", tint = CallixRed, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = ElectricBlue)
            }
        },
    )
}

@Composable
private fun ProfileViewersDialog(
    isPro: Boolean,
    onDismiss: () -> Unit,
    onUpgrade: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CallixCard,
        title = { Text("Who Viewed My Profile", color = CallixTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MockSeedData.profileVisitors.forEach { visitor ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(CallixCardElevated)
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ContactAvatar(name = if (isPro) visitor.viewerName else "?", size = 36.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isPro) visitor.viewerName else "Callix Member (Unlock Pro)",
                                style = MaterialTheme.typography.labelLarge,
                                color = CallixTextPrimary,
                            )
                            Text(
                                text = "${visitor.location} · ${visitor.tagHint}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CallixTextSecondary,
                            )
                        }
                        Text(visitor.timeAgo, style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                    }
                }
            }
        },
        confirmButton = {
            if (!isPro) {
                Button(onClick = onUpgrade, colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)) {
                    Text("Unlock with Pro")
                }
            } else {
                Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)) {
                    Text("Done")
                }
            }
        },
        dismissButton = {
            if (!isPro) {
                TextButton(onClick = onDismiss) { Text("Close", color = CallixTextSecondary) }
            }
        },
    )
}

@Composable
private fun PermissionsExplainerDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val perms = listOf(
        Triple(Manifest.permission.CALL_PHONE, "Phone Calls", "Place calls directly from Callix dialer."),
        Triple(Manifest.permission.READ_CONTACTS, "Contacts", "Display your saved contacts and custom ringtones."),
        Triple(Manifest.permission.CAMERA, "Camera", "Enable in-app HD video calls and camera switching."),
        Triple(Manifest.permission.RECORD_AUDIO, "Microphone", "Power HD calls and real-time voice changer DSP."),
        Triple(Manifest.permission.SEND_SMS, "SMS Messaging", "Send and filter SMS messages inside Callix."),
    )
    var refreshKey by remember { mutableStateOf(0) }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        refreshKey++
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CallixCard,
        title = { Text("Permissions & Rationale", color = CallixTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Callix requests each permission only when you use its feature.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CallixTextSecondary,
                )
                perms.forEach { (perm, title, reason) ->
                    val granted = remember(refreshKey) {
                        ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CallixCardElevated)
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.labelLarge, color = CallixTextPrimary)
                            Text(reason, style = MaterialTheme.typography.labelSmall, color = CallixTextSecondary)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (granted) CallixGreen.copy(alpha = 0.2f) else ElectricBlueSoft)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = if (granted) "Granted" else "On Demand",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (granted) CallixGreen else ElectricBlue,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { permLauncher.launch(perms.map { it.first }.toTypedArray()) },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
            ) {
                Text("Grant Needed")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = CallixTextSecondary) }
        },
    )
}

@Composable
private fun AiSummariesHistoryDialog(
    summaries: List<AiCallSummary>,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CallixCard,
        title = { Text("Saved AI Call Summaries", color = CallixTextPrimary) },
        text = {
            if (summaries.isEmpty()) {
                Text(
                    "No AI call summaries saved yet. Tap any recent call or end an active call with 'End + AI' to generate one.",
                    color = CallixTextSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(summaries, key = { it.id }) { s ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(CallixCardElevated)
                                .padding(12.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(s.contactName, style = MaterialTheme.typography.labelLarge, color = CallixTextPrimary, modifier = Modifier.weight(1f))
                                Text(s.sentiment, style = MaterialTheme.typography.labelSmall, color = CallixPurple)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(s.summaryText, style = MaterialTheme.typography.bodyMedium, color = CallixTextSecondary)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)) {
                Text("Done")
            }
        },
    )
}
