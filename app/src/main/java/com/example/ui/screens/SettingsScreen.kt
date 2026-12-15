package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.cache.CallixAppSettings
import com.example.data.cache.SettingsSection
import com.example.domain.model.AiCallSummary
import com.example.domain.model.BlockedNumber
import com.example.domain.model.CallixLocalizedStrings
import com.example.domain.model.ContactRecord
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
import com.example.ui.theme.CallixTextPrimary
import com.example.ui.theme.CallixTextSecondary
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft

@Composable
fun SettingsScreen(
    strings: CallixLocalizedStrings,
    profile: UserProfile,
    appSettings: CallixAppSettings,
    contacts: List<ContactRecord>,
    blockedNumbers: List<BlockedNumber>,
    aiSummaries: List<AiCallSummary>,
    lastBackupLabel: String,
    syncStatusLabel: String,
    isOnline: Boolean,
    isCloudBacked: Boolean = true,
    onBack: () -> Unit,
    onOpenPermissions: () -> Unit = {},
    onOpenPaywall: () -> Unit,
    onRestorePurchases: () -> Unit,
    onUpdateSettings: (Map<String, Any>) -> Unit,
    onUpdateAppSettings: ((CallixAppSettings) -> CallixAppSettings) -> Unit,
    onResetSection: (SettingsSection) -> Unit,
    onBlockNumber: (phone: String, label: String, reason: String) -> Unit,
    onUnblockNumber: (String) -> Unit,
    onTriggerBackup: () -> Unit,
    onMergeDuplicates: () -> Unit,
    onSignOut: () -> Unit,
) {
    var activeSection by remember { mutableStateOf<SettingsSection?>(null) }

    activeSection?.let { section ->
        when (section) {
            SettingsSection.PROFILE_ACCOUNT -> SettingsProfileAccountPage(
                profile = profile,
                settings = appSettings,
                onBack = { activeSection = null },
                onUpdateSettings = onUpdateSettings,
                onUpdateAppSettings = onUpdateAppSettings,
                onResetSection = onResetSection,
                onSignOut = onSignOut,
            )
            SettingsSection.SUBSCRIPTION -> SettingsSubscriptionPage(
                profile = profile,
                settings = appSettings,
                onBack = { activeSection = null },
                onOpenPaywall = onOpenPaywall,
                onRestorePurchases = onRestorePurchases,
                onUpdateAppSettings = onUpdateAppSettings,
                onResetSection = onResetSection,
            )
            SettingsSection.CALLS -> SettingsCallsPage(
                settings = appSettings,
                onBack = { activeSection = null },
                onUpdateAppSettings = onUpdateAppSettings,
                onResetSection = onResetSection,
            )
            SettingsSection.RINGTONES_SOUNDS -> SettingsRingtonesSoundsPage(
                settings = appSettings,
                onBack = { activeSection = null },
                onUpdateAppSettings = onUpdateAppSettings,
                onResetSection = onResetSection,
            )
            SettingsSection.CALLER_ID_SPAM -> SettingsCallerIdSpamPage(
                settings = appSettings,
                onBack = { activeSection = null },
                onUpdateSettings = onUpdateSettings,
                onUpdateAppSettings = onUpdateAppSettings,
                onResetSection = onResetSection,
            )
            SettingsSection.BLOCKED -> SettingsBlockedPage(
                settings = appSettings,
                blockedNumbers = blockedNumbers,
                onBack = { activeSection = null },
                onBlockNumber = onBlockNumber,
                onUnblockNumber = onUnblockNumber,
                onUpdateAppSettings = onUpdateAppSettings,
                onResetSection = onResetSection,
            )
            SettingsSection.MESSAGES -> SettingsMessagesPage(
                settings = appSettings,
                onBack = { activeSection = null },
                onUpdateAppSettings = onUpdateAppSettings,
                onResetSection = onResetSection,
            )
            SettingsSection.VIDEO_VOICE -> SettingsVideoVoicePage(
                settings = appSettings,
                onBack = { activeSection = null },
                onUpdateAppSettings = onUpdateAppSettings,
                onResetSection = onResetSection,
            )
            SettingsSection.CONTACTS -> SettingsContactsPage(
                settings = appSettings,
                contacts = contacts,
                onBack = { activeSection = null },
                onMergeDuplicates = onMergeDuplicates,
                onUpdateAppSettings = onUpdateAppSettings,
                onResetSection = onResetSection,
            )
            SettingsSection.SHARE_WHATSAPP -> SettingsWhatsAppPage(
                settings = appSettings,
                onBack = { activeSection = null },
                onUpdateAppSettings = onUpdateAppSettings,
                onResetSection = onResetSection,
            )
            SettingsSection.PRIVACY_SECURITY -> SettingsPrivacySecurityPage(
                settings = appSettings,
                onBack = { activeSection = null },
                onUpdateAppSettings = onUpdateAppSettings,
                onResetSection = onResetSection,
            )
            SettingsSection.APPEARANCE -> SettingsAppearancePage(
                settings = appSettings,
                onBack = { activeSection = null },
                onUpdateSettings = onUpdateSettings,
                onUpdateAppSettings = onUpdateAppSettings,
                onResetSection = onResetSection,
            )
            SettingsSection.BACKUP_RESTORE -> SettingsBackupRestorePage(
                settings = appSettings,
                lastBackupLabel = lastBackupLabel,
                isOnline = isOnline,
                onBack = { activeSection = null },
                onTriggerBackup = onTriggerBackup,
                onUpdateAppSettings = onUpdateAppSettings,
                onResetSection = onResetSection,
            )
            SettingsSection.ABOUT_HELP -> SettingsAboutHelpPage(
                onBack = { activeSection = null },
                onResetSection = onResetSection,
            )
        }
        return
    }

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CallixBlack)
            .safeDrawingPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = ElectricBlue)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(strings.settingsTitle, style = MaterialTheme.typography.headlineMedium, color = CallixTextPrimary)
                Text(
                    text = if (isOnline && isCloudBacked) syncStatusLabel else "Offline · Room Cached",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isOnline) CallixGreen else CallixAmber,
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Profile Card Header
            item {
                IosGroupedCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ContactAvatar(name = profile.displayName, photoUri = appSettings.profilePhotoUri, size = 56.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile.displayName, style = MaterialTheme.typography.titleLarge, color = CallixTextPrimary)
                            Text(profile.email.ifBlank { profile.phoneNumber }, style = MaterialTheme.typography.bodyMedium, color = CallixTextSecondary)
                            Text("${aiSummaries.size} AI summaries · ${contacts.size} cached contacts", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                        }
                    }
                    IosGroupDivider()
                    IosSettingsRow(
                        icon = Icons.Filled.Person,
                        iconTint = ElectricBlue,
                        title = "1. Profile & Account",
                        subtitle = "Photo, display name, how others see me, data export",
                        onClick = { activeSection = SettingsSection.PROFILE_ACCOUNT },
                    )
                    IosGroupDivider()
                    IosSettingsRow(
                        icon = Icons.Filled.Shield,
                        iconTint = CallixGreen,
                        title = "Permissions & Default Roles",
                        subtitle = "Default Dialer, Default SMS, Call Screening & 13 OS permissions",
                        onClick = onOpenPermissions,
                    )
                    IosGroupDivider()
                    IosSettingsRow(
                        icon = Icons.Filled.Star,
                        iconTint = CallixAmber,
                        title = "2. Subscription",
                        subtitle = "Plan: ${profile.subscriptionTier.uppercase()} · Restore & referrals",
                        badge = if (profile.subscriptionTier == "free") "PRO" else "ACTIVE",
                        onClick = { activeSection = SettingsSection.SUBSCRIPTION },
                    )
                }
            }

            // Calling & Protection
            item {
                SectionLabel("Calling & Protection")
                IosGroupedCard {
                    IosSettingsRow(
                        icon = Icons.Filled.Call,
                        iconTint = CallixGreen,
                        title = "3. Calls",
                        subtitle = "SIM ${appSettings.defaultSimSlot}, forwarding, recording & quick replies",
                        onClick = { activeSection = SettingsSection.CALLS },
                    )
                    IosGroupDivider()
                    IosSettingsRow(
                        icon = Icons.Filled.MusicNote,
                        iconTint = ElectricBlue,
                        title = "4. Ringtones & Sounds",
                        subtitle = "${appSettings.globalRingtone} · ${appSettings.globalVibrationPattern}",
                        onClick = { activeSection = SettingsSection.RINGTONES_SOUNDS },
                    )
                    IosGroupDivider()
                    IosSettingsRow(
                        icon = Icons.Filled.Shield,
                        iconTint = CallixGreen,
                        title = "5. Caller ID & Spam",
                        subtitle = "Sensitivity: ${appSettings.spamSensitivity} · Auto-block spam",
                        onClick = { activeSection = SettingsSection.CALLER_ID_SPAM },
                    )
                    IosGroupDivider()
                    IosSettingsRow(
                        icon = Icons.Filled.Block,
                        iconTint = CallixRed,
                        title = "6. Blocked & Do Not Disturb",
                        subtitle = "${blockedNumbers.size} blocked · ${appSettings.whitelistNumbers.size} VIPs",
                        onClick = { activeSection = SettingsSection.BLOCKED },
                    )
                }
            }

            // Messaging, Media & Contacts
            item {
                SectionLabel("Messaging, Video & Contacts")
                IosGroupedCard {
                    IosSettingsRow(
                        icon = Icons.AutoMirrored.Filled.Message,
                        iconTint = ElectricBlue,
                        title = "7. Messages",
                        subtitle = "Default SMS role, spam filter & auto-delete OTP",
                        onClick = { activeSection = SettingsSection.MESSAGES },
                    )
                    IosGroupDivider()
                    IosSettingsRow(
                        icon = Icons.Filled.GraphicEq,
                        iconTint = CallixPurple,
                        title = "8. Video & Voice",
                        subtitle = "${appSettings.videoQuality} · 9 DSP Voice FX presets",
                        onClick = { activeSection = SettingsSection.VIDEO_VOICE },
                    )
                    IosGroupDivider()
                    IosSettingsRow(
                        icon = Icons.Filled.Contacts,
                        iconTint = CyanGlow,
                        title = "9. Contacts",
                        subtitle = "vCard export, merge duplicates & sort (${appSettings.contactSortOrder})",
                        onClick = { activeSection = SettingsSection.CONTACTS },
                    )
                    IosGroupDivider()
                    IosSettingsRow(
                        icon = Icons.AutoMirrored.Filled.Chat,
                        iconTint = CallixGreen,
                        title = "10. Share to WhatsApp",
                        subtitle = "${appSettings.whatsAppType} · Auto country code",
                        onClick = { activeSection = SettingsSection.SHARE_WHATSAPP },
                    )
                }
            }

            // Privacy, Appearance & System
            item {
                SectionLabel("Privacy, Appearance & Data")
                IosGroupedCard {
                    IosSettingsRow(
                        icon = Icons.Filled.Lock,
                        iconTint = CallixAmber,
                        title = "11. Privacy & Security",
                        subtitle = "App lock (${appSettings.appLockMethod}), hide previews & cache",
                        onClick = { activeSection = SettingsSection.PRIVACY_SECURITY },
                    )
                    IosGroupDivider()
                    IosSettingsRow(
                        icon = Icons.Filled.Palette,
                        iconTint = CyanGlow,
                        title = "12. Appearance & Language",
                        subtitle = "${appSettings.accentColorKey} · ${appSettings.callScreenTheme} · ${if (appSettings.languageCode == "ar") "العربية RTL" else "English"}",
                        onClick = { activeSection = SettingsSection.APPEARANCE },
                    )
                    IosGroupDivider()
                    IosSettingsRow(
                        icon = Icons.Filled.CloudDone,
                        iconTint = ElectricBlue,
                        title = "13. Backup & Restore",
                        subtitle = "${appSettings.autoBackupFrequency} · $lastBackupLabel",
                        onClick = { activeSection = SettingsSection.BACKUP_RESTORE },
                    )
                    IosGroupDivider()
                    IosSettingsRow(
                        icon = Icons.Filled.Info,
                        iconTint = CallixTextSecondary,
                        title = "14. About & Help",
                        subtitle = "Version 2.0 · Terms, privacy policy & support",
                        onClick = { activeSection = SettingsSection.ABOUT_HELP },
                    )
                }
            }

            item { Spacer(Modifier.height(28.dp)) }
        }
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
fun PermissionsExplainerDialog(onDismiss: () -> Unit) {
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
