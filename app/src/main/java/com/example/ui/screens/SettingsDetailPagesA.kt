package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DeviceTelecomHelper
import com.example.data.MockSeedData
import com.example.data.cache.CallixAppSettings
import com.example.data.cache.SettingsSection
import com.example.domain.model.BlockedNumber
import com.example.domain.model.UserProfile
import com.example.ui.components.ContactAvatar
import com.example.ui.components.IosGroupDivider
import com.example.ui.components.IosGroupedCard
import com.example.ui.theme.CallixAmber
import com.example.ui.theme.CallixBlack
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

@Composable
fun SettingsDetailScaffold(
    title: String,
    subtitle: String,
    section: SettingsSection,
    onBack: () -> Unit,
    onResetSection: (SettingsSection) -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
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
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("settings_detail_back")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = ElectricBlue)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.headlineMedium, color = CallixTextPrimary)
                Text(subtitle, style = MaterialTheme.typography.labelMedium, color = CallixTextSecondary)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
            }
            item {
                OutlinedButton(
                    onClick = { onResetSection(section) },
                    modifier = Modifier.fillMaxWidth().testTag("reset_section_${section.name}"),
                    border = androidx.compose.foundation.BorderStroke(1.dp, CallixSeparator),
                ) {
                    Icon(Icons.Filled.RestartAlt, contentDescription = null, tint = CallixTextSecondary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Reset to default", color = CallixTextSecondary)
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun SectionSwitchRow(
    title: String,
    description: String,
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
            Spacer(Modifier.height(2.dp))
            Text(description, style = MaterialTheme.typography.bodyMedium, color = CallixTextSecondary)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = ElectricBlue),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SectionChipsRow(
    title: String,
    description: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge, color = CallixTextPrimary, fontWeight = FontWeight.Medium)
        Text(description, style = MaterialTheme.typography.bodyMedium, color = CallixTextSecondary)
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { opt ->
                val active = opt == selected
                Surface(
                    onClick = { onSelect(opt) },
                    shape = RoundedCornerShape(50),
                    color = if (active) ElectricBlueSoft else CallixCardElevated,
                    border = androidx.compose.foundation.BorderStroke(0.8.dp, if (active) ElectricBlue else CallixSeparator),
                ) {
                    Text(
                        text = opt,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (active) ElectricBlue else CallixTextPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun SectionActionRow(
    title: String,
    description: String,
    actionLabel: String,
    tint: Color = ElectricBlue,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = CallixTextPrimary, fontWeight = FontWeight.Medium)
            Text(description, style = MaterialTheme.typography.bodyMedium, color = CallixTextSecondary)
        }
        Spacer(Modifier.width(10.dp))
        Surface(shape = RoundedCornerShape(50), color = tint.copy(alpha = 0.16f)) {
            Text(actionLabel, style = MaterialTheme.typography.labelMedium, color = tint, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
        }
    }
}

// Sections 1 - 7
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsProfileAccountPage(
    profile: UserProfile,
    settings: CallixAppSettings,
    onBack: () -> Unit,
    onUpdateSettings: (Map<String, Any>) -> Unit,
    onUpdateAppSettings: ((CallixAppSettings) -> CallixAppSettings) -> Unit,
    onResetSection: (SettingsSection) -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    var nameDraft by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var waDraft by remember(settings.linkedWhatsApp) { mutableStateOf(settings.linkedWhatsApp) }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { onUpdateAppSettings { s -> s.copy(profilePhotoUri = it.toString()) } }
    }

    SettingsDetailScaffold("Profile & Account", "Identity, caller tags & data rights", SettingsSection.PROFILE_ACCOUNT, onBack, onResetSection) {
        IosGroupedCard(contentPadding = PaddingValues(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ContactAvatar(name = profile.displayName, photoUri = settings.profilePhotoUri, size = 64.dp)
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(profile.displayName, style = MaterialTheme.typography.titleLarge, color = CallixTextPrimary)
                    Text("Change your photo or short video avatar shown on outgoing Callix calls.", style = MaterialTheme.typography.bodyMedium, color = CallixTextSecondary)
                }
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Choose Photo / Avatar")
            }
        }

        IosGroupedCard(contentPadding = PaddingValues(16.dp)) {
            OutlinedTextField(value = nameDraft, onValueChange = { nameDraft = it }, label = { Text("Display Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Text("Shown on Callix Caller ID when you call other users.", style = MaterialTheme.typography.labelSmall, color = CallixTextSecondary, modifier = Modifier.padding(top = 4.dp))
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(value = waDraft, onValueChange = { waDraft = it }, label = { Text("Linked WhatsApp Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Text("Used for quick WhatsApp handoff and profile verification.", style = MaterialTheme.typography.labelSmall, color = CallixTextSecondary, modifier = Modifier.padding(top = 4.dp))
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    onUpdateSettings(mapOf("displayName" to nameDraft.trim()))
                    onUpdateAppSettings { it.copy(linkedWhatsApp = waDraft.trim()) }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Save Profile Changes") }
        }

        IosGroupedCard(contentPadding = PaddingValues(16.dp)) {
            Text("How Others See Me", style = MaterialTheme.typography.titleMedium, color = CallixTextPrimary)
            Text("Community tags saved by people who have your number.", style = MaterialTheme.typography.bodyMedium, color = CallixTextSecondary)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                settings.howOthersSeeMe.forEach { tag ->
                    Surface(shape = RoundedCornerShape(50), color = ElectricBlueSoft) {
                        Text(tag, style = MaterialTheme.typography.labelMedium, color = ElectricBlue, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                }
            }
        }

        IosGroupedCard {
            SectionSwitchRow(
                title = "Phone Number Verified",
                description = "Displays the blue Verified badge next to your Caller ID card.",
                checked = settings.phoneVerified,
                onCheckedChange = { v -> onUpdateAppSettings { it.copy(phoneVerified = v) } },
            )
            IosGroupDivider()
            SectionActionRow(
                title = "Export My Data",
                description = "Download a portable JSON/text copy of your Callix profile and tags.",
                actionLabel = "Export",
                onClick = {
                    DeviceTelecomHelper.shareTextExport(
                        context,
                        "Callix Profile Export",
                        "Name: ${profile.displayName}\nPhone: ${profile.phoneNumber}\nEmail: ${profile.email}\nTags: ${settings.howOthersSeeMe.joinToString()}",
                    )
                },
            )
            IosGroupDivider()
            SectionActionRow(
                title = "Delete Account / Sign Out",
                description = "Sign out and revoke active local and cloud session credentials.",
                actionLabel = "Sign Out",
                tint = CallixRed,
                onClick = onSignOut,
            )
        }
    }
}

@Composable
fun SettingsSubscriptionPage(
    profile: UserProfile,
    settings: CallixAppSettings,
    onBack: () -> Unit,
    onOpenPaywall: () -> Unit,
    onRestorePurchases: () -> Unit,
    onUpdateAppSettings: ((CallixAppSettings) -> CallixAppSettings) -> Unit,
    onResetSection: (SettingsSection) -> Unit,
) {
    val context = LocalContext.current
    SettingsDetailScaffold("Subscription", "Plan comparison, billing & referrals", SettingsSection.SUBSCRIPTION, onBack, onResetSection) {
        IosGroupedCard(contentPadding = PaddingValues(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Verified, contentDescription = null, tint = ElectricBlue)
                Spacer(Modifier.width(8.dp))
                Text("Current Plan: ${profile.subscriptionTier.uppercase()}", style = MaterialTheme.typography.titleLarge, color = CallixTextPrimary)
            }
            Text("Includes Free Caller ID or Pro perks (Live Voice Changer, Call Recording, Who Viewed Profile).", style = MaterialTheme.typography.bodyMedium, color = CallixTextSecondary)
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(CallixCardElevated).padding(12.dp)) {
                    Text("Free", style = MaterialTheme.typography.labelLarge, color = CallixTextPrimary)
                    Text("• Caller ID\n• T9 Dialer\n• Basic Spam", style = MaterialTheme.typography.labelSmall, color = CallixTextSecondary)
                }
                Column(modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(ElectricBlueSoft).padding(12.dp)) {
                    Text("Callix Pro", style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                    Text("• Voice Changer\n• Profile Viewers\n• Auto-Record + AI", style = MaterialTheme.typography.labelSmall, color = CallixTextPrimary)
                }
            }
            Spacer(Modifier.height(10.dp))
            Button(onClick = onOpenPaywall, colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue), modifier = Modifier.fillMaxWidth()) {
                Text("View Plans & Upgrade")
            }
        }

        IosGroupedCard {
            SectionSwitchRow(
                title = "Yearly Billing Discount (Save 42%)",
                description = "Switch default paywall selection between Monthly ($4.99) and Yearly ($34.99).",
                checked = settings.billingCycleYearly,
                onCheckedChange = { y -> onUpdateAppSettings { it.copy(billingCycleYearly = y) } },
            )
            IosGroupDivider()
            SectionActionRow(
                title = "Restore Purchases",
                description = "Sync existing Google Play Billing entitlements on this device.",
                actionLabel = "Restore",
                onClick = onRestorePurchases,
            )
            IosGroupDivider()
            SectionActionRow(
                title = "Manage Play Store Subscription",
                description = "Open Google Play Subscriptions page to cancel or change renewal.",
                actionLabel = "Open Play",
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/account/subscriptions")))
                    }
                },
            )
            IosGroupDivider()
            SectionActionRow(
                title = "Referral Code: ${settings.referralCode}",
                description = "Share with friends to earn 1 free month of Callix Pro.",
                actionLabel = "Share Code",
                tint = CallixPurple,
                onClick = {
                    DeviceTelecomHelper.shareTextExport(context, "Join me on Callix Pro", "Use referral code ${settings.referralCode} for 1 free month of Callix Pro!")
                },
            )
        }
    }
}

@Composable
fun SettingsCallsPage(
    settings: CallixAppSettings,
    onBack: () -> Unit,
    onUpdateAppSettings: ((CallixAppSettings) -> CallixAppSettings) -> Unit,
    onResetSection: (SettingsSection) -> Unit,
) {
    var forwardDraft by remember(settings.callForwardingNumber) { mutableStateOf(settings.callForwardingNumber) }
    var newQuickReply by remember { mutableStateOf("") }

    SettingsDetailScaffold("Calls", "SIM preferences, forwarding & recording", SettingsSection.CALLS, onBack, onResetSection) {
        IosGroupedCard {
            SectionChipsRow(
                title = "Default Calling SIM",
                description = "Preferred SIM slot when dialing from Keypad, Contacts, or Favorites.",
                options = listOf("SIM 1", "SIM 2"),
                selected = "SIM ${settings.defaultSimSlot}",
                onSelect = { sel -> onUpdateAppSettings { it.copy(defaultSimSlot = if (sel == "SIM 2") 2 else 1) } },
            )
            IosGroupDivider()
            SectionSwitchRow("Call Waiting", "Notify you of another incoming call while already on an active call.", settings.callWaiting) { v ->
                onUpdateAppSettings { it.copy(callWaiting = v) }
            }
            IosGroupDivider()
            SectionSwitchRow("Call Forwarding", "Forward unanswered or busy calls to another number.", settings.callForwardingEnabled) { v ->
                onUpdateAppSettings { it.copy(callForwardingEnabled = v) }
            }
            if (settings.callForwardingEnabled) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    OutlinedTextField(
                        value = forwardDraft,
                        onValueChange = {
                            forwardDraft = it
                            onUpdateAppSettings { s -> s.copy(callForwardingNumber = it) }
                        },
                        label = { Text("Forwarding Number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            IosGroupDivider()
            SectionSwitchRow("Auto-Answer on Headset", "Automatically answer verified calls after 3s when Bluetooth headset is connected.", settings.autoAnswerHeadset) { v ->
                onUpdateAppSettings { it.copy(autoAnswerHeadset = v) }
            }
            IosGroupDivider()
            SectionSwitchRow("Vibrate on Connect", "Gentle haptic pulse the moment the remote party answers.", settings.vibrateOnConnect) { v ->
                onUpdateAppSettings { it.copy(vibrateOnConnect = v) }
            }
            IosGroupDivider()
            SectionSwitchRow("Proximity Auto-Speaker", "Automatically route audio to speakerphone when moved away from your ear.", settings.proximityAutoSpeaker) { v ->
                onUpdateAppSettings { it.copy(proximityAutoSpeaker = v) }
            }
            IosGroupDivider()
            SectionChipsRow(
                title = "Call Recording Rules",
                description = "Choose which calls trigger recording with legal consent announcement.",
                options = listOf("All", "Unknown Only", "Selected Contacts"),
                selected = settings.recordingRule,
                onSelect = { r -> onUpdateAppSettings { it.copy(recordingRule = r) } },
            )
        }

        IosGroupedCard(contentPadding = PaddingValues(16.dp)) {
            Text("Quick-Reply Templates", style = MaterialTheme.typography.titleMedium, color = CallixTextPrimary)
            Text("Customize messages shown on the incoming call screen.", style = MaterialTheme.typography.bodyMedium, color = CallixTextSecondary)
            Spacer(Modifier.height(8.dp))
            settings.quickReplies.forEachIndexed { idx, reply ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(12.dp)).background(CallixCardElevated).padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(reply, style = MaterialTheme.typography.bodyMedium, color = CallixTextPrimary, modifier = Modifier.weight(1f))
                    IconButton(onClick = {
                        onUpdateAppSettings { s -> s.copy(quickReplies = s.quickReplies.filterIndexed { i, _ -> i != idx }) }
                    }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Remove template", tint = CallixRed, modifier = Modifier.size(18.dp))
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = newQuickReply, onValueChange = { newQuickReply = it }, label = { Text("Add quick reply") }, singleLine = true, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        if (newQuickReply.isNotBlank()) {
                            val txt = newQuickReply.trim()
                            onUpdateAppSettings { s -> s.copy(quickReplies = s.quickReplies + txt) }
                            newQuickReply = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                ) { Text("Add") }
            }
        }
    }
}

@Composable
fun SettingsRingtonesSoundsPage(
    settings: CallixAppSettings,
    onBack: () -> Unit,
    onUpdateAppSettings: ((CallixAppSettings) -> CallixAppSettings) -> Unit,
    onResetSection: (SettingsSection) -> Unit,
) {
    val context = LocalContext.current
    SettingsDetailScaffold("Ringtones & Sounds", "Tones, haptics & smart ringing behavior", SettingsSection.RINGTONES_SOUNDS, onBack, onResetSection) {
        IosGroupedCard {
            SectionChipsRow(
                title = "Global Ringtone",
                description = "Default melody for incoming calls unless overridden per contact.",
                options = MockSeedData.ringtoneCatalog,
                selected = settings.globalRingtone,
                onSelect = { tone ->
                    onUpdateAppSettings { it.copy(globalRingtone = tone) }
                    DeviceTelecomHelper.previewRingtone(context)
                },
            )
            IosGroupDivider()
            SectionChipsRow(
                title = "Message Tone",
                description = "Audio alert played for incoming SMS inbox threads.",
                options = listOf("Crystal Ping", "Soft Chime", "Blue Spark", "Silent"),
                selected = settings.messageTone,
                onSelect = { t -> onUpdateAppSettings { it.copy(messageTone = t) } },
            )
            IosGroupDivider()
            SectionChipsRow(
                title = "Vibration Pattern",
                description = "Tactile haptic pattern synchronized with incoming calls.",
                options = MockSeedData.vibrationPatterns,
                selected = settings.globalVibrationPattern,
                onSelect = { p ->
                    onUpdateAppSettings { it.copy(globalVibrationPattern = p) }
                    DeviceTelecomHelper.previewVibrationPattern(context, p)
                },
            )
            IosGroupDivider()
            SectionSwitchRow("Rising Volume Curve", "Gradually increase ringtone volume over the first 4 seconds.", settings.risingVolumeCurve) { v ->
                onUpdateAppSettings { it.copy(risingVolumeCurve = v) }
            }
            IosGroupDivider()
            SectionSwitchRow("Flash Alert on Ring", "Blink camera LED on incoming calls when in silent environments.", settings.flashOnRing) { v ->
                onUpdateAppSettings { it.copy(flashOnRing = v) }
            }
            IosGroupDivider()
            SectionSwitchRow("Silence When Flipped", "Mute ringing automatically when placing phone face-down.", settings.silenceWhenFlipped) { v ->
                onUpdateAppSettings { it.copy(silenceWhenFlipped = v) }
            }
            IosGroupDivider()
            SectionActionRow(
                title = "Preview Sound & Haptic",
                description = "Test your active ringtone and vibration pattern right now.",
                actionLabel = "Play Preview",
                onClick = {
                    DeviceTelecomHelper.previewRingtone(context)
                    DeviceTelecomHelper.previewVibrationPattern(context, settings.globalVibrationPattern)
                },
            )
        }
    }
}

@Composable
fun SettingsCallerIdSpamPage(
    settings: CallixAppSettings,
    onBack: () -> Unit,
    onUpdateSettings: (Map<String, Any>) -> Unit,
    onUpdateAppSettings: ((CallixAppSettings) -> CallixAppSettings) -> Unit,
    onResetSection: (SettingsSection) -> Unit,
) {
    SettingsDetailScaffold("Caller ID & Spam", "Real-time shield & community protection", SettingsSection.CALLER_ID_SPAM, onBack, onResetSection) {
        IosGroupedCard {
            SectionSwitchRow("Enable Live Caller ID", "Identify unknown callers with best-known name, carrier, and spam score.", settings.callerIdEnabled) { v ->
                onUpdateAppSettings { it.copy(callerIdEnabled = v) }
                onUpdateSettings(mapOf("callerIdEnabled" to v))
            }
            IosGroupDivider()
            SectionSwitchRow("Show Unknown Names", "Display community-contributed names even for unsaved numbers.", settings.showUnknownNames) { v ->
                onUpdateAppSettings { it.copy(showUnknownNames = v) }
            }
            IosGroupDivider()
            SectionChipsRow(
                title = "Spam Sensitivity",
                description = "Controls threshold for flagging telemarketers and suspected robocalls.",
                options = listOf("Low", "Medium", "High"),
                selected = settings.spamSensitivity,
                onSelect = { lvl -> onUpdateAppSettings { it.copy(spamSensitivity = lvl) } },
            )
            IosGroupDivider()
            SectionSwitchRow("Auto-Block High Risk Spam", "Automatically reject calls scoring 80%+ spam.", settings.autoBlockSpam) { v ->
                onUpdateAppSettings { it.copy(autoBlockSpam = v) }
                onUpdateSettings(mapOf("silenceSpam" to v))
            }
            IosGroupDivider()
            SectionSwitchRow("Block Hidden / Private Numbers", "Reject callers withholding their CLI number.", settings.blockHiddenNumbers) { v ->
                onUpdateAppSettings { it.copy(blockHiddenNumbers = v) }
            }
            IosGroupDivider()
            SectionSwitchRow("Block Unknown Callers", "Only allow calls from your saved Contacts or Whitelist.", settings.blockUnknownCallers) { v ->
                onUpdateAppSettings { it.copy(blockUnknownCallers = v) }
                onUpdateSettings(mapOf("blockUnknownCallers" to v))
            }
            IosGroupDivider()
            SectionSwitchRow("Block International Numbers", "Silence unsolicited calls from outside your home country code.", settings.blockInternational) { v ->
                onUpdateAppSettings { it.copy(blockInternational = v) }
            }
            IosGroupDivider()
            SectionSwitchRow("Community Reports", "Contribute anonymous spam scores to protect Callix members.", settings.communityReportsEnabled) { v ->
                onUpdateAppSettings { it.copy(communityReportsEnabled = v) }
            }
            IosGroupDivider()
            SectionSwitchRow("My Number Visible in Directory", "Allow verified Callix users to look up your public display card.", settings.myNumberVisibleInDb) { v ->
                onUpdateAppSettings { it.copy(myNumberVisibleInDb = v) }
            }
        }
    }
}

@Composable
fun SettingsBlockedPage(
    settings: CallixAppSettings,
    blockedNumbers: List<BlockedNumber>,
    onBack: () -> Unit,
    onBlockNumber: (phone: String, label: String, reason: String) -> Unit,
    onUnblockNumber: (String) -> Unit,
    onUpdateAppSettings: ((CallixAppSettings) -> CallixAppSettings) -> Unit,
    onResetSection: (SettingsSection) -> Unit,
) {
    var search by remember { mutableStateOf("") }
    var newPhone by remember { mutableStateOf("") }
    var newWhitelist by remember { mutableStateOf("") }

    SettingsDetailScaffold("Blocked & Do Not Disturb", "Block list, whitelist & quiet hours", SettingsSection.BLOCKED, onBack, onResetSection) {
        IosGroupedCard(contentPadding = PaddingValues(16.dp)) {
            Text("Searchable Block List (${blockedNumbers.size})", style = MaterialTheme.typography.titleMedium, color = CallixTextPrimary)
            Text("Blocked numbers cannot ring your phone or leave spam SMS.", style = MaterialTheme.typography.bodyMedium, color = CallixTextSecondary)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = search, onValueChange = { search = it }, label = { Text("Search blocked numbers") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = newPhone, onValueChange = { newPhone = it }, label = { Text("Number to block") }, singleLine = true, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        if (newPhone.isNotBlank()) {
                            onBlockNumber(newPhone.trim(), "Manual Block", "Blocked in Settings")
                            newPhone = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CallixRed),
                ) { Text("Block") }
            }
            Spacer(Modifier.height(8.dp))
            blockedNumbers.filter {
                search.isBlank() || it.phoneNumber.contains(search, true) || it.label.contains(search, true)
            }.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(12.dp)).background(CallixCardElevated).padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.phoneNumber, style = MaterialTheme.typography.labelLarge, color = CallixTextPrimary)
                        if (item.label.isNotBlank()) Text(item.label, style = MaterialTheme.typography.labelSmall, color = CallixTextSecondary)
                    }
                    IconButton(onClick = { onUnblockNumber(item.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Unblock", tint = CallixRed, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        IosGroupedCard {
            SectionSwitchRow("Block SMS from Blocked Numbers", "Hide text messages sent by numbers in your block list.", settings.filterBlockedMessages) { v ->
                onUpdateAppSettings { it.copy(filterBlockedMessages = v) }
            }
            IosGroupDivider()
            SectionSwitchRow("Do Not Disturb (DND) Schedule", "Mute calls during ${settings.dndScheduleWindow} except Whitelist contacts.", settings.dndEnabled) { v ->
                onUpdateAppSettings { it.copy(dndEnabled = v) }
            }
        }

        IosGroupedCard(contentPadding = PaddingValues(16.dp)) {
            Text("VIP Whitelist (${settings.whitelistNumbers.size})", style = MaterialTheme.typography.titleMedium, color = CallixGreen)
            Text("Always allow calls from these numbers even when DND is active.", style = MaterialTheme.typography.bodyMedium, color = CallixTextSecondary)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = newWhitelist, onValueChange = { newWhitelist = it }, label = { Text("Add VIP number") }, singleLine = true, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        if (newWhitelist.isNotBlank()) {
                            val num = newWhitelist.trim()
                            onUpdateAppSettings { it.copy(whitelistNumbers = (it.whitelistNumbers + num).distinct()) }
                            newWhitelist = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CallixGreen),
                ) { Text("Allow") }
            }
            Spacer(Modifier.height(6.dp))
            settings.whitelistNumbers.forEach { vip ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(vip, style = MaterialTheme.typography.bodyMedium, color = CallixTextPrimary, modifier = Modifier.weight(1f))
                    IconButton(onClick = { onUpdateAppSettings { it.copy(whitelistNumbers = it.whitelistNumbers - vip) } }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Remove VIP", tint = CallixTextSecondary, modifier = Modifier.size(17.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsMessagesPage(
    settings: CallixAppSettings,
    onBack: () -> Unit,
    onUpdateAppSettings: ((CallixAppSettings) -> CallixAppSettings) -> Unit,
    onResetSection: (SettingsSection) -> Unit,
) {
    val context = LocalContext.current
    var isDefaultSms by remember { mutableStateOf(DeviceTelecomHelper.isDefaultSmsApp(context)) }
    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        isDefaultSms = DeviceTelecomHelper.isDefaultSmsApp(context)
    }

    SettingsDetailScaffold("Messages", "Default SMS role, spam filter & OTP cleanup", SettingsSection.MESSAGES, onBack, onResetSection) {
        IosGroupedCard {
            SectionActionRow(
                title = "Default SMS App",
                description = if (isDefaultSms) "Callix is actively managing your SMS inbox & spam filter." else "Set Callix as your default messaging app via Android RoleManager.",
                actionLabel = if (isDefaultSms) "Active" else "Set Default",
                tint = if (isDefaultSms) CallixGreen else ElectricBlue,
                onClick = { DeviceTelecomHelper.createDefaultSmsIntent(context)?.let { roleLauncher.launch(it) } },
            )
            IosGroupDivider()
            SectionSwitchRow("Smart SMS Spam Filter", "Move phishing links, lottery scams, and promo blasts to Spam.", settings.smsSpamFilter) { v ->
                onUpdateAppSettings { it.copy(smsSpamFilter = v) }
            }
            IosGroupDivider()
            SectionSwitchRow("Message Cloud Backup", "Cache and sync SMS conversations safely in Room & Cloud.", settings.smsBackupEnabled) { v ->
                onUpdateAppSettings { it.copy(smsBackupEnabled = v) }
            }
            IosGroupDivider()
            SectionSwitchRow("Delivery Reports", "Show carrier confirmation when an SMS message is delivered.", settings.smsDeliveryReports) { v ->
                onUpdateAppSettings { it.copy(smsDeliveryReports = v) }
            }
            IosGroupDivider()
            SectionSwitchRow("Link Preview", "Render rich previews for trusted HTTPS URLs inside messages.", settings.smsLinkPreview) { v ->
                onUpdateAppSettings { it.copy(smsLinkPreview = v) }
            }
            IosGroupDivider()
            SectionSwitchRow("Auto-Delete OTP Messages", "Clean up 2FA verification codes automatically after 24 hours.", settings.autoDeleteOtp) { v ->
                onUpdateAppSettings { it.copy(autoDeleteOtp = v) }
            }
            IosGroupDivider()
            SectionSwitchRow("Notification Quick Reply", "Reply directly from incoming SMS notification banners.", settings.smsQuickReplyEnabled) { v ->
                onUpdateAppSettings { it.copy(smsQuickReplyEnabled = v) }
            }
        }
    }
}
