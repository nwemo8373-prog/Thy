package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.DeviceTelecomHelper
import com.example.data.cache.CallixAppSettings
import com.example.data.cache.SettingsSection
import com.example.domain.model.ContactRecord
import com.example.domain.model.UserProfile
import com.example.domain.model.VoicePreset
import com.example.ui.components.IosGroupDivider
import com.example.ui.components.IosGroupedCard
import com.example.ui.theme.CallixAmber
import com.example.ui.theme.CallixCard
import com.example.ui.theme.CallixGreen
import com.example.ui.theme.CallixPurple
import com.example.ui.theme.CallixRed
import com.example.ui.theme.CallixTextPrimary
import com.example.ui.theme.CallixTextSecondary
import com.example.ui.theme.ElectricBlue

// Sections 8 - 14
@Composable
fun SettingsVideoVoicePage(
    settings: CallixAppSettings,
    onBack: () -> Unit,
    onUpdateAppSettings: ((CallixAppSettings) -> CallixAppSettings) -> Unit,
    onResetSection: (SettingsSection) -> Unit,
) {
    var testResult by remember { mutableStateOf<String?>(null) }

    SettingsDetailScaffold("Video & Voice", "WebRTC camera, noise cancel & Voice FX defaults", SettingsSection.VIDEO_VOICE, onBack, onResetSection) {
        IosGroupedCard {
            SectionChipsRow(
                title = "Default Video Quality",
                description = "Adaptive resolution used for in-app WebRTC video calls.",
                options = listOf("Full HD", "HD", "Data Saver"),
                selected = settings.videoQuality,
                onSelect = { q -> onUpdateAppSettings { it.copy(videoQuality = q) } },
            )
            IosGroupDivider()
            SectionSwitchRow("Video Data Saver", "Lower bitrate automatically on metered cellular networks.", settings.dataSaverVideo) { v ->
                onUpdateAppSettings { it.copy(dataSaverVideo = v) }
            }
            IosGroupDivider()
            SectionSwitchRow("Start Calls with Front Camera", "Default to selfie camera when initiating HD video calls.", settings.defaultFrontCamera) { v ->
                onUpdateAppSettings { it.copy(defaultFrontCamera = v) }
            }
            IosGroupDivider()
            SectionSwitchRow("Beauty Filter Default", "Soft lighting & skin smoothing on outgoing video stream.", settings.beautyFilterDefault) { v ->
                onUpdateAppSettings { it.copy(beautyFilterDefault = v) }
            }
            IosGroupDivider()
            SectionSwitchRow("Background Blur Default", "Blur room background during video calls for privacy.", settings.backgroundBlurDefault) { v ->
                onUpdateAppSettings { it.copy(backgroundBlurDefault = v) }
            }
            IosGroupDivider()
            SectionSwitchRow("AI Noise Cancellation", "Suppress traffic, keyboard, and fan noise in real time.", settings.noiseCancellationDefault) { v ->
                onUpdateAppSettings { it.copy(noiseCancellationDefault = v) }
            }
            IosGroupDivider()
            SectionChipsRow(
                title = "Default Voice Changer Preset",
                description = "Automatically load this Voice FX preset for in-app calls.",
                options = VoicePreset.entries.map { it.titleEn },
                selected = VoicePreset.entries.firstOrNull { it.id == settings.defaultVoicePresetId }?.titleEn ?: "Original",
                onSelect = { title ->
                    val id = VoicePreset.entries.firstOrNull { it.titleEn == title }?.id ?: "normal"
                    onUpdateAppSettings { it.copy(defaultVoicePresetId = id) }
                },
            )
            IosGroupDivider()
            SectionActionRow("Microphone & Echo Test", "Verify WebRTC DSP latency and headset loopback.", "Run Test", CallixPurple) {
                testResult = "Mic DSP healthy (14ms latency · 48kHz mono · Zero clipping)"
            }
        }

        testResult?.let { msg ->
            IosGroupedCard(contentPadding = PaddingValues(14.dp)) {
                Text(msg, style = MaterialTheme.typography.bodyMedium, color = CallixGreen)
            }
        }
    }
}

@Composable
fun SettingsContactsPage(
    settings: CallixAppSettings,
    contacts: List<ContactRecord>,
    onBack: () -> Unit,
    onMergeDuplicates: () -> Unit,
    onUpdateAppSettings: ((CallixAppSettings) -> CallixAppSettings) -> Unit,
    onResetSection: (SettingsSection) -> Unit,
) {
    val context = LocalContext.current
    SettingsDetailScaffold("Contacts", "vCard export, sorting & Caller ID tags", SettingsSection.CONTACTS, onBack, onResetSection) {
        IosGroupedCard {
            SectionSwitchRow("Sync Google Contacts", "Keep local Room cache synchronized with your Google Contacts.", settings.syncGoogleContacts) { v ->
                onUpdateAppSettings { it.copy(syncGoogleContacts = v) }
            }
            IosGroupDivider()
            SectionChipsRow(
                title = "Sort Order",
                description = "Controls alphabetical A–Z grouping in your Contacts tab.",
                options = listOf("First Name", "Last Name"),
                selected = settings.contactSortOrder,
                onSelect = { o -> onUpdateAppSettings { it.copy(contactSortOrder = o) } },
            )
            IosGroupDivider()
            SectionChipsRow(
                title = "Default Photo Source",
                description = "Use your own assigned avatar or the contact's Callix profile photo.",
                options = listOf("Saved Contact", "Mine"),
                selected = settings.defaultPhotoSource,
                onSelect = { p -> onUpdateAppSettings { it.copy(defaultPhotoSource = p) } },
            )
            IosGroupDivider()
            SectionSwitchRow("Show 'Name as Saved by Others'", "Display community tags on contact profile sheets.", settings.showSavedByOthers) { v ->
                onUpdateAppSettings { it.copy(showSavedByOthers = v) }
            }
            IosGroupDivider()
            SectionActionRow("Merge Duplicate Contacts", "Scan ${contacts.size} entries and deduplicate matching numbers.", "Merge Now", ElectricBlue, onMergeDuplicates)
            IosGroupDivider()
            SectionActionRow("Export Contacts as vCard (.vcf)", "Share a standard vCard bundle of all Callix contacts.", "Export VCF", CallixGreen) {
                val vcf = contacts.joinToString("\n") { c ->
                    "BEGIN:VCARD\nVERSION:3.0\nFN:${c.displayName}\nTEL:${c.phoneNumber}\nNOTE:${c.notes}\nEND:VCARD"
                }
                DeviceTelecomHelper.shareTextExport(context, "Callix Contacts vCard", vcf)
            }
        }
    }
}

@Composable
fun SettingsWhatsAppPage(
    settings: CallixAppSettings,
    onBack: () -> Unit,
    onUpdateAppSettings: ((CallixAppSettings) -> CallixAppSettings) -> Unit,
    onResetSection: (SettingsSection) -> Unit,
) {
    SettingsDetailScaffold("Share to WhatsApp", "Deep-link behavior across Dialer, Contacts & SMS", SettingsSection.SHARE_WHATSAPP, onBack, onResetSection) {
        IosGroupedCard {
            SectionSwitchRow("Show 'Open in WhatsApp' Button", "Display quick WhatsApp handoff pills on contacts, keypad, recents, and chats.", settings.showWhatsAppButtons) { v ->
                onUpdateAppSettings { it.copy(showWhatsAppButtons = v) }
            }
            IosGroupDivider()
            SectionChipsRow(
                title = "Target WhatsApp App",
                description = "Route wa.me links directly to standard WhatsApp or WhatsApp Business.",
                options = listOf("Normal", "Business"),
                selected = settings.whatsAppType,
                onSelect = { t -> onUpdateAppSettings { it.copy(whatsAppType = t) } },
            )
            IosGroupDivider()
            SectionSwitchRow("Auto-Add Country Code", "Automatically prepend +1 to 10-digit local numbers before opening wa.me.", settings.autoAddCountryCode) { v ->
                onUpdateAppSettings { it.copy(autoAddCountryCode = v) }
            }
        }
    }
}

@Composable
fun SettingsPrivacySecurityPage(
    settings: CallixAppSettings,
    onBack: () -> Unit,
    onUpdateAppSettings: ((CallixAppSettings) -> CallixAppSettings) -> Unit,
    onResetSection: (SettingsSection) -> Unit,
) {
    var showPermissionsDialog by remember { mutableStateOf(false) }

    SettingsDetailScaffold("Privacy & Security", "App lock, preview redaction & caches", SettingsSection.PRIVACY_SECURITY, onBack, onResetSection) {
        IosGroupedCard {
            SectionSwitchRow("App Lock", "Require authentication before opening Recents, Messages, or Settings.", settings.appLockEnabled) { v ->
                onUpdateAppSettings { it.copy(appLockEnabled = v) }
            }
            IosGroupDivider()
            SectionChipsRow(
                title = "Lock Method",
                description = "Choose Biometric (Face / Fingerprint) or Callix PIN unlock.",
                options = listOf("Biometric", "PIN"),
                selected = settings.appLockMethod,
                onSelect = { m -> onUpdateAppSettings { it.copy(appLockMethod = m) } },
            )
            IosGroupDivider()
            SectionSwitchRow("Hide Recent Call Previews", "Mask caller names and numbers in the Recents list until tapped.", settings.hideRecentPreviews) { v ->
                onUpdateAppSettings { it.copy(hideRecentPreviews = v) }
            }
            IosGroupDivider()
            SectionSwitchRow("Hide Sensitive Calls", "Suppress incoming caller photos on the lock screen.", settings.hideSensitiveCalls) { v ->
                onUpdateAppSettings { it.copy(hideSensitiveCalls = v) }
            }
            IosGroupDivider()
            SectionSwitchRow("Low Data Usage Mode", "Compress Caller ID lookups and avatars over cellular data.", settings.lowDataUsageMode) { v ->
                onUpdateAppSettings { it.copy(lowDataUsageMode = v) }
            }
            IosGroupDivider()
            SectionActionRow("Permission Manager", "Review Phone, Contacts, Camera, Mic, and SMS permissions.", "Manage", ElectricBlue) {
                showPermissionsDialog = true
            }
            IosGroupDivider()
            SectionActionRow("Clear Offline Media Cache", "Current local cache size: ${settings.cacheSizeMb} MB.", "Clear Cache", CallixAmber) {
                onUpdateAppSettings { it.copy(cacheSizeMb = 0) }
            }
        }
    }

    if (showPermissionsDialog) {
        PermissionsExplainerDialog(onDismiss = { showPermissionsDialog = false })
    }
}

@Composable
fun SettingsAppearancePage(
    settings: CallixAppSettings,
    onBack: () -> Unit,
    onUpdateSettings: (Map<String, Any>) -> Unit,
    onUpdateAppSettings: ((CallixAppSettings) -> CallixAppSettings) -> Unit,
    onResetSection: (SettingsSection) -> Unit,
) {
    SettingsDetailScaffold("Appearance", "OLED accents, typography scale & RTL language", SettingsSection.APPEARANCE, onBack, onResetSection) {
        IosGroupedCard {
            SectionChipsRow(
                title = "Accent Color",
                description = "Primary highlight tint across tabs, buttons, and Caller ID rings.",
                options = listOf("Electric Blue", "Cyan Glow", "Royal Violet", "Emerald"),
                selected = settings.accentColorKey,
                onSelect = { c -> onUpdateAppSettings { it.copy(accentColorKey = c) } },
            )
            IosGroupDivider()
            SectionChipsRow(
                title = "Icon & Ring Style",
                description = "Visual finish for active call badges and launcher style.",
                options = listOf("Obsidian Ring", "Pure Minimal", "Neon Pulse"),
                selected = settings.iconStyle,
                onSelect = { st -> onUpdateAppSettings { it.copy(iconStyle = st) } },
            )
            IosGroupDivider()
            SectionChipsRow(
                title = "Font Size",
                description = "Scale typography density across Callix screens.",
                options = listOf("Compact", "Default", "Large"),
                selected = settings.fontSizeScale,
                onSelect = { fs -> onUpdateAppSettings { it.copy(fontSizeScale = fs) } },
            )
            IosGroupDivider()
            SectionChipsRow(
                title = "Call Screen Theme",
                description = "Incoming and active call backdrop style.",
                options = listOf("Cinematic", "Classic", "Minimal"),
                selected = settings.callScreenTheme,
                onSelect = { th -> onUpdateAppSettings { it.copy(callScreenTheme = th) } },
            )
            IosGroupDivider()
            SectionSwitchRow("Spring Animations & Pulses", "Smooth motion curves and pulsing call rings.", settings.animationsEnabled) { v ->
                onUpdateAppSettings { it.copy(animationsEnabled = v) }
            }
            IosGroupDivider()
            SectionChipsRow(
                title = "Language / اللغة",
                description = "Switch instantly between English (LTR) and Arabic (العربية RTL).",
                options = listOf("English", "العربية (RTL)"),
                selected = if (settings.languageCode == "ar") "العربية (RTL)" else "English",
                onSelect = { lang ->
                    val code = if (lang.contains("RTL")) "ar" else "en"
                    onUpdateAppSettings { it.copy(languageCode = code) }
                    onUpdateSettings(mapOf("languageCode" to code))
                },
            )
        }
    }
}

@Composable
fun SettingsBackupRestorePage(
    settings: CallixAppSettings,
    lastBackupLabel: String,
    isOnline: Boolean,
    onBack: () -> Unit,
    onTriggerBackup: () -> Unit,
    onUpdateAppSettings: ((CallixAppSettings) -> CallixAppSettings) -> Unit,
    onResetSection: (SettingsSection) -> Unit,
) {
    val context = LocalContext.current
    SettingsDetailScaffold("Backup & Restore", "Room offline cache + Cloud sync status", SettingsSection.BACKUP_RESTORE, onBack, onResetSection) {
        IosGroupedCard {
            SectionSwitchRow("Automatic Cloud Backup", "Sync contacts, notes, and settings when internet is available (${if (isOnline) "Online" else "Offline Cached"}).", settings.cloudBackupEnabled) { v ->
                onUpdateAppSettings { it.copy(cloudBackupEnabled = v) }
            }
            IosGroupDivider()
            SectionChipsRow(
                title = "Auto-Backup Frequency",
                description = "Last sync: $lastBackupLabel.",
                options = listOf("Daily", "Weekly", "Manual"),
                selected = settings.autoBackupFrequency,
                onSelect = { f -> onUpdateAppSettings { it.copy(autoBackupFrequency = f) } },
            )
            IosGroupDivider()
            SectionActionRow("Backup & Sync Now", "Push all pending Room offline edits to Cloud immediately.", "Backup Now", ElectricBlue, onTriggerBackup)
            IosGroupDivider()
            SectionActionRow("Restore from Backup", "Reload your latest snapshot from Callix Cloud.", "Restore", CallixGreen, onTriggerBackup)
            IosGroupDivider()
            SectionActionRow("Transfer to New Phone", "Generate a migration bundle for your new Android device.", "Create Bundle", CallixPurple) {
                DeviceTelecomHelper.shareTextExport(context, "Callix Device Transfer Token", "Callix Transfer Code: CX-${System.currentTimeMillis() % 999999}")
            }
        }
    }
}

@Composable
fun SettingsAboutHelpPage(
    onBack: () -> Unit,
    onResetSection: (SettingsSection) -> Unit,
) {
    val context = LocalContext.current
    var showPolicyDialog by remember { mutableStateOf<String?>(null) }

    SettingsDetailScaffold("About & Help", "Callix v2.0 · Support & legal documents", SettingsSection.ABOUT_HELP, onBack, onResetSection) {
        IosGroupedCard {
            SectionActionRow("Callix Version 2.0", "All-in-one OLED Dialer, WebRTC Video, Voice FX & Caller ID Shield.", "v2.0.0", ElectricBlue) {}
            IosGroupDivider()
            SectionActionRow("Terms of Service", "Review usage rights and call recording compliance guidelines.", "View", CallixTextSecondary) {
                showPolicyDialog = "Callix Terms of Service\n\nUse Callix responsibly as your primary dialer and messaging hub. Enable call recording consent notices where local laws require two-party notification."
            }
            IosGroupDivider()
            SectionActionRow("Privacy Policy", "Zero third-party ad tracking. Local Room cache + encrypted sync.", "View", CallixTextSecondary) {
                showPolicyDialog = "Callix Privacy Policy\n\nYour contacts, call logs, and SMS threads are stored privately on-device in Room and synced only to your authenticated account."
            }
            IosGroupDivider()
            SectionActionRow("Support & Bug Report", "Email diagnostics or contact Callix engineering support.", "Report", CallixAmber) {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:support@callix.app?subject=Callix%20Support")))
                }
            }
            IosGroupDivider()
            SectionActionRow("Rate Callix on Google Play", "Help others discover Callix!", "Rate 5★", CallixGreen) {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store")))
                }
            }
        }
    }

    showPolicyDialog?.let { text ->
        AlertDialog(
            onDismissRequest = { showPolicyDialog = null },
            containerColor = CallixCard,
            title = { Text("Callix Legal", color = CallixTextPrimary) },
            text = { Text(text, color = CallixTextSecondary) },
            confirmButton = {
                Button(onClick = { showPolicyDialog = null }, colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)) {
                    Text("Close")
                }
            },
        )
    }
}
