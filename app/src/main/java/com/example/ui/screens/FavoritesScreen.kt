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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.automirrored.filled.PhoneCallback
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.data.MockSeedData
import com.example.domain.model.CallReminder
import com.example.domain.model.CallixLocalizedStrings
import com.example.domain.model.ContactRecord
import com.example.ui.components.CallixTopHeader
import com.example.ui.components.ContactAvatar
import com.example.ui.components.IosGroupDivider
import com.example.ui.components.IosGroupedCard
import com.example.ui.components.WhatsAppPillButton
import com.example.ui.theme.CallixAmber
import com.example.ui.theme.CallixBlack
import com.example.ui.theme.CallixCard
import com.example.ui.theme.CallixCardElevated
import com.example.ui.theme.CallixGreen
import com.example.ui.theme.CallixGreenSoft
import com.example.ui.theme.CallixRed
import com.example.ui.theme.CallixRedSoft
import com.example.ui.theme.CallixSeparator
import com.example.ui.theme.CallixTextPrimary
import com.example.ui.theme.CallixTextSecondary
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FavoritesScreen(
    strings: CallixLocalizedStrings,
    favorites: List<ContactRecord>,
    reminders: List<CallReminder>,
    selectedSimSlot: Int,
    isPro: Boolean,
    onToggleSim: () -> Unit,
    onOpenSettings: () -> Unit,
    onCallAudio: (ContactRecord) -> Unit,
    onCallVideo: (ContactRecord) -> Unit,
    onOpenContact: (ContactRecord) -> Unit,
    onToggleReminder: (CallReminder) -> Unit,
    onSimulateIncomingVerified: () -> Unit,
    onSimulateIncomingSpam: () -> Unit,
) {
    val context = LocalContext.current
    val activeSim = MockSeedData.simSlots.firstOrNull { it.slotIndex == selectedSimSlot } ?: MockSeedData.simSlots.first()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CallixBlack),
    ) {
        CallixTopHeader(
            title = strings.tabFavorites,
            subtitle = strings.callerIdShieldActive,
            isPro = isPro,
            onProfileClick = onOpenSettings,
            trailingAction = {
                Surface(
                    onClick = onToggleSim,
                    shape = RoundedCornerShape(50),
                    color = CallixCardElevated,
                    border = androidx.compose.foundation.BorderStroke(0.8.dp, CallixSeparator),
                    modifier = Modifier.testTag("favorites_sim_selector"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SimCard,
                            contentDescription = "Active SIM",
                            tint = ElectricBlue,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = activeSim.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = CallixTextPrimary,
                        )
                    }
                }
            },
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Live Incoming Call Demo Triggers for immediate testing
            item {
                IosGroupedCard(contentPadding = PaddingValues(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = ElectricBlue,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Incoming Call & Caller ID Preview",
                            style = MaterialTheme.typography.labelLarge,
                            color = CallixTextPrimary,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            onClick = onSimulateIncomingVerified,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("simulate_verified_call"),
                            shape = RoundedCornerShape(14.dp),
                            color = ElectricBlueSoft,
                            border = androidx.compose.foundation.BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.45f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(Icons.AutoMirrored.Filled.PhoneCallback, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("HD Contact Call", style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                            }
                        }

                        Surface(
                            onClick = onSimulateIncomingSpam,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("simulate_spam_call"),
                            shape = RoundedCornerShape(14.dp),
                            color = CallixRedSoft,
                            border = androidx.compose.foundation.BorderStroke(1.dp, CallixRed.copy(alpha = 0.45f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(Icons.Filled.Shield, contentDescription = null, tint = CallixRed, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Spam Call Alert", style = MaterialTheme.typography.labelLarge, color = CallixRed)
                            }
                        }
                    }
                }
            }

            // Favorites 2-column grid rows
            if (favorites.isEmpty()) {
                item {
                    IosGroupedCard(contentPadding = PaddingValues(24.dp)) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = CallixAmber, modifier = Modifier.size(34.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("No Favorites Yet", style = MaterialTheme.typography.titleMedium, color = CallixTextPrimary)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Star contacts in the Contacts tab for instant audio, HD video, and WhatsApp access.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CallixTextSecondary,
                            )
                        }
                    }
                }
            } else {
                items(favorites.chunked(2), key = { row -> row.joinToString("_") { it.id } }) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        pair.forEach { contact ->
                            FavoriteQuickCard(
                                contact = contact,
                                whatsAppLabel = strings.openInWhatsApp,
                                modifier = Modifier.weight(1f),
                                onCardClick = { onOpenContact(contact) },
                                onAudioClick = { onCallAudio(contact) },
                                onVideoClick = { onCallVideo(contact) },
                                onWhatsAppClick = { DeviceTelecomHelper.openWhatsApp(context, contact.phoneNumber) },
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            // Call Scheduler / Reminders Section
            if (reminders.isNotEmpty()) {
                item {
                    Text(
                        text = strings.scheduleCall,
                        style = MaterialTheme.typography.titleMedium,
                        color = CallixTextPrimary,
                        modifier = Modifier.padding(top = 6.dp, start = 4.dp),
                    )
                }
                item {
                    IosGroupedCard {
                        reminders.forEachIndexed { idx, reminder ->
                            ReminderRow(
                                reminder = reminder,
                                onToggle = { onToggleReminder(reminder) },
                            )
                            if (idx < reminders.lastIndex) {
                                IosGroupDivider()
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun FavoriteQuickCard(
    contact: ContactRecord,
    whatsAppLabel: String,
    modifier: Modifier = Modifier,
    onCardClick: () -> Unit,
    onAudioClick: () -> Unit,
    onVideoClick: () -> Unit,
    onWhatsAppClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(CallixCard)
            .border(0.6.dp, CallixSeparator, RoundedCornerShape(22.dp))
            .clickable(onClick = onCardClick)
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ContactAvatar(name = contact.displayName, photoUri = contact.photoUri, size = 56.dp)
        Spacer(Modifier.height(10.dp))
        Text(
            text = contact.displayName,
            style = MaterialTheme.typography.titleMedium,
            color = CallixTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = contact.customRingtone,
            style = MaterialTheme.typography.labelSmall,
            color = CallixTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(CallixGreenSoft)
                    .clickable(onClick = onAudioClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Call, contentDescription = "Audio call ${contact.displayName}", tint = CallixGreen, modifier = Modifier.size(20.dp))
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(ElectricBlueSoft)
                    .clickable(onClick = onVideoClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Videocam, contentDescription = "Video call ${contact.displayName}", tint = ElectricBlue, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        WhatsAppPillButton(
            label = "WhatsApp",
            onClick = onWhatsAppClick,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ReminderRow(
    reminder: CallReminder,
    onToggle: () -> Unit,
) {
    val formatter = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
    val timeLabel = formatter.format(Date(reminder.scheduledAtMillis))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onToggle)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onToggle) {
            Icon(
                imageVector = if (reminder.completed) Icons.Filled.CheckCircle else Icons.Filled.Schedule,
                contentDescription = "Toggle reminder",
                tint = if (reminder.completed) CallixGreen else ElectricBlue,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = reminder.contactName,
                style = MaterialTheme.typography.bodyLarge,
                color = if (reminder.completed) CallixTextSecondary else CallixTextPrimary,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = "${reminder.note} · $timeLabel",
                style = MaterialTheme.typography.bodyMedium,
                color = CallixTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
