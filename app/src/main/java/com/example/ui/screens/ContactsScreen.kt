package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DeviceTelecomHelper
import com.example.data.MockSeedData
import com.example.domain.model.CallBackgroundStyle
import com.example.domain.model.CallixLocalizedStrings
import com.example.domain.model.ContactRecord
import com.example.ui.components.CallixTopHeader
import com.example.ui.components.ContactAvatar
import com.example.ui.components.IosGroupedCard
import com.example.ui.components.ScheduleCallbackDialog
import com.example.ui.components.WhatsAppPillButton
import com.example.ui.theme.CallixAmber
import com.example.ui.theme.CallixBlack
import com.example.ui.theme.CallixCard
import com.example.ui.theme.CallixCardElevated
import com.example.ui.theme.CallixGreen
import com.example.ui.theme.CallixGreenSoft
import com.example.ui.theme.CallixPurple
import com.example.ui.theme.CallixPurpleSoft
import com.example.ui.theme.CallixRed
import com.example.ui.theme.CallixSeparator
import com.example.ui.theme.CallixTextPrimary
import com.example.ui.theme.CallixTextSecondary
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsScreen(
    strings: CallixLocalizedStrings,
    contacts: List<ContactRecord>,
    isPro: Boolean,
    profileViewsCount: Long,
    onOpenSettings: () -> Unit,
    onOpenProfileViewers: () -> Unit,
    onSaveContact: (ContactRecord) -> Unit,
    onToggleFavorite: (ContactRecord) -> Unit,
    onDeleteContact: (String) -> Unit,
    onCallAudio: (ContactRecord) -> Unit,
    onCallVideo: (ContactRecord) -> Unit,
    onMessageContact: (ContactRecord) -> Unit,
    onScheduleReminder: (name: String, phone: String, mins: Int, note: String) -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedContact by remember { mutableStateOf<ContactRecord?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val filteredContacts = remember(contacts, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) contacts
        else contacts.filter { c ->
            c.displayName.lowercase().contains(q) ||
                c.phoneNumber.contains(q) ||
                c.savedByOthers.any { it.lowercase().contains(q) }
        }
    }

    val grouped = remember(filteredContacts) {
        filteredContacts.groupBy { c ->
            val first = c.displayName.trim().firstOrNull()?.uppercaseChar() ?: '#'
            if (first in 'A'..'Z') first.toString() else "#"
        }.toSortedMap()
    }

    val alphabet = remember { ('A'..'Z').map { it.toString() } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CallixBlack),
    ) {
        CallixTopHeader(
            title = strings.tabContacts,
            subtitle = "${contacts.size} Callix contacts synced",
            isPro = isPro,
            onProfileClick = onOpenSettings,
            trailingAction = {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(ElectricBlueSoft)
                        .clickable { showAddDialog = true }
                        .testTag("add_contact_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Contact", tint = ElectricBlue)
                }
            },
        )

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(strings.searchContactsPlaceholder) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = CallixTextSecondary) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
        )

        Spacer(Modifier.height(8.dp))

        Box(modifier = Modifier.weight(1f)) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 34.dp, top = 4.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "who_viewed_banner") {
                    Surface(
                        onClick = onOpenProfileViewers,
                        shape = RoundedCornerShape(18.dp),
                        color = CallixCard,
                        border = androidx.compose.foundation.BorderStroke(0.8.dp, CallixPurple.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp)
                            .testTag("who_viewed_profile_banner"),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(CallixPurpleSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.Visibility, contentDescription = null, tint = CallixPurple)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(strings.whoViewedProfile, style = MaterialTheme.typography.titleMedium, color = CallixTextPrimary)
                                Text(
                                    text = "$profileViewsCount recent lookups · Tap to inspect",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CallixTextSecondary,
                                )
                            }
                        }
                    }
                }

                grouped.forEach { (letter, groupItems) ->
                    item(key = "header_$letter") {
                        Text(
                            text = letter,
                            style = MaterialTheme.typography.labelLarge,
                            color = ElectricBlue,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 6.dp, start = 4.dp),
                        )
                    }
                    items(groupItems, key = { it.id }) { contact ->
                        ContactListRow(
                            contact = contact,
                            onClick = { selectedContact = contact },
                            onAudioCall = { onCallAudio(contact) },
                            onVideoCall = { onCallVideo(contact) },
                        )
                    }
                }
            }

            // A-Z Index Rail
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .padding(end = 4.dp, top = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                alphabet.forEach { letter ->
                    val available = grouped.containsKey(letter)
                    Text(
                        text = letter,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (available) ElectricBlue else CallixTextSecondary.copy(alpha = 0.4f),
                        fontWeight = if (available) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(enabled = available) {
                                val keysBefore = grouped.keys.takeWhile { it != letter }
                                var targetIndex = 1 // account for who_viewed banner
                                keysBefore.forEach { k ->
                                    targetIndex += 1 + (grouped[k]?.size ?: 0)
                                }
                                scope.launch { listState.animateScrollToItem(targetIndex) }
                            }
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                    )
                }
            }
        }
    }

    selectedContact?.let { contact ->
        val fresh = contacts.firstOrNull { it.id == contact.id } ?: contact
        ContactProfileSheet(
            contact = fresh,
            strings = strings,
            onDismiss = { selectedContact = null },
            onSave = { updated ->
                onSaveContact(updated)
                selectedContact = updated
            },
            onToggleFavorite = { onToggleFavorite(fresh) },
            onDelete = {
                onDeleteContact(fresh.id)
                selectedContact = null
            },
            onCallAudio = { onCallAudio(fresh) },
            onCallVideo = { onCallVideo(fresh) },
            onMessage = { onMessageContact(fresh) },
            onScheduleReminder = onScheduleReminder,
        )
    }

    if (showAddDialog) {
        AddContactDialog(
            onDismiss = { showAddDialog = false },
            onCreate = { name, phone, notes ->
                onSaveContact(
                    ContactRecord(
                        displayName = name,
                        phoneNumber = phone,
                        notes = notes,
                        savedByOthers = listOf(name),
                    )
                )
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun ContactListRow(
    contact: ContactRecord,
    onClick: () -> Unit,
    onAudioCall: () -> Unit,
    onVideoCall: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CallixCard)
            .border(0.6.dp, CallixSeparator.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ContactAvatar(name = contact.displayName, photoUri = contact.photoUri, size = 44.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = contact.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = CallixTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (contact.favorite) {
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.Filled.Star, contentDescription = "Favorite", tint = CallixAmber, modifier = Modifier.size(14.dp))
                }
            }
            Text(
                text = contact.phoneNumber,
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                color = CallixTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (contact.savedByOthers.isNotEmpty()) {
                Text(
                    text = "Saved as: ${contact.savedByOthers.first()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricBlue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        IconButton(onClick = onAudioCall) {
            Icon(Icons.Filled.Call, contentDescription = "Call ${contact.displayName}", tint = CallixGreen)
        }
        IconButton(onClick = onVideoCall) {
            Icon(Icons.Filled.Videocam, contentDescription = "Video call ${contact.displayName}", tint = ElectricBlue)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ContactProfileSheet(
    contact: ContactRecord,
    strings: CallixLocalizedStrings,
    onDismiss: () -> Unit,
    onSave: (ContactRecord) -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit,
    onCallAudio: () -> Unit,
    onCallVideo: () -> Unit,
    onMessage: () -> Unit,
    onScheduleReminder: (name: String, phone: String, mins: Int, note: String) -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var customName by remember(contact.id) { mutableStateOf(contact.displayName) }
    var notes by remember(contact.id) { mutableStateOf(contact.notes) }
    var ringtone by remember(contact.id) { mutableStateOf(contact.customRingtone) }
    var vibration by remember(contact.id) { mutableStateOf(contact.vibrationPattern) }
    var callBg by remember(contact.id) { mutableStateOf(contact.callBackground) }
    var showReminderDialog by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            uri?.let { onSave(contact.copy(photoUri = it.toString())) }
        },
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0E0E11),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val bgStyle = CallBackgroundStyle.entries.firstOrNull { it.title == callBg } ?: CallBackgroundStyle.MIDNIGHT_BLUE
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(bgStyle.gradientHexStart), Color(bgStyle.gradientHexEnd))
                        )
                    )
                    .border(0.8.dp, CallixSeparator, RoundedCornerShape(24.dp))
                    .padding(18.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        ContactAvatar(name = contact.displayName, photoUri = contact.photoUri, size = 86.dp)
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(ElectricBlue)
                                .clickable {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = "Pick contact photo", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(contact.displayName, style = MaterialTheme.typography.headlineMedium, color = CallixTextPrimary)
                    Text(
                        text = contact.phoneNumber,
                        style = MaterialTheme.typography.bodyLarge.copy(fontFamily = MonoFontFamily),
                        color = ElectricBlue,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        IconButton(
                            onClick = onCallAudio,
                            modifier = Modifier.clip(CircleShape).background(CallixGreenSoft),
                        ) {
                            Icon(Icons.Filled.Call, contentDescription = "Audio Call", tint = CallixGreen)
                        }
                        IconButton(
                            onClick = onCallVideo,
                            modifier = Modifier.clip(CircleShape).background(ElectricBlueSoft),
                        ) {
                            Icon(Icons.Filled.Videocam, contentDescription = "HD Video", tint = ElectricBlue)
                        }
                        IconButton(
                            onClick = onMessage,
                            modifier = Modifier.clip(CircleShape).background(CallixCardElevated),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Message, contentDescription = "SMS", tint = CallixTextPrimary)
                        }
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier.clip(CircleShape).background(CallixCardElevated),
                        ) {
                            Icon(
                                imageVector = if (contact.favorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                                contentDescription = "Favorite",
                                tint = CallixAmber,
                            )
                        }
                        IconButton(
                            onClick = { showReminderDialog = true },
                            modifier = Modifier.clip(CircleShape).background(CallixCardElevated),
                        ) {
                            Icon(Icons.Filled.Schedule, contentDescription = "Schedule Callback", tint = ElectricBlue)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    WhatsAppPillButton(
                        label = strings.openInWhatsApp,
                        onClick = { DeviceTelecomHelper.openWhatsApp(context, contact.phoneNumber) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // Name as saved by others
            if (contact.savedByOthers.isNotEmpty()) {
                IosGroupedCard(contentPadding = PaddingValues(14.dp)) {
                    Text(strings.savedByOthersTitle, style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        contact.savedByOthers.forEach { tag ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(CallixCardElevated)
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(tag, style = MaterialTheme.typography.labelMedium, color = CallixTextPrimary)
                            }
                        }
                    }
                }
            }

            // Per-contact customization
            IosGroupedCard(contentPadding = PaddingValues(14.dp)) {
                Text(strings.callCustomizationTitle, style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    label = { Text("Custom Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Contact Notes") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.MusicNote, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Custom Ringtone", style = MaterialTheme.typography.labelMedium, color = CallixTextSecondary)
                }
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MockSeedData.ringtoneCatalog.forEach { tone ->
                        val active = ringtone == tone
                        Surface(
                            onClick = {
                                ringtone = tone
                                DeviceTelecomHelper.previewRingtone(context)
                            },
                            shape = RoundedCornerShape(50),
                            color = if (active) ElectricBlueSoft else CallixCardElevated,
                        ) {
                            Text(
                                text = tone,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) ElectricBlue else CallixTextSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Vibration, contentDescription = null, tint = CallixPurple, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Vibration Pattern", style = MaterialTheme.typography.labelMedium, color = CallixTextSecondary)
                }
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MockSeedData.vibrationPatterns.forEach { pat ->
                        val active = vibration == pat
                        Surface(
                            onClick = {
                                vibration = pat
                                DeviceTelecomHelper.previewVibrationPattern(context, pat)
                            },
                            shape = RoundedCornerShape(50),
                            color = if (active) CallixPurpleSoft else CallixCardElevated,
                        ) {
                            Text(
                                text = pat,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) CallixPurple else CallixTextSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Call Background", style = MaterialTheme.typography.labelMedium, color = CallixTextSecondary)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CallBackgroundStyle.entries.forEach { bg ->
                        val active = callBg == bg.title
                        Surface(
                            onClick = { callBg = bg.title },
                            shape = RoundedCornerShape(50),
                            color = if (active) ElectricBlueSoft else CallixCardElevated,
                        ) {
                            Text(
                                text = bg.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) ElectricBlue else CallixTextSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        onSave(
                            contact.copy(
                                displayName = customName.ifBlank { contact.displayName },
                                notes = notes,
                                customRingtone = ringtone,
                                vibrationPattern = vibration,
                                callBackground = callBg,
                            )
                        )
                    },
                    modifier = Modifier.weight(1f).height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                ) {
                    Text("Save Changes")
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(CallixCardElevated),
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete Contact", tint = CallixRed)
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (showReminderDialog) {
        ScheduleCallbackDialog(
            contactName = contact.displayName,
            phoneNumber = contact.phoneNumber,
            onDismiss = { showReminderDialog = false },
            onSchedule = { mins, note ->
                onScheduleReminder(contact.displayName, contact.phoneNumber, mins, note)
                showReminderDialog = false
            },
        )
    }
}

@Composable
private fun AddContactDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, phone: String, notes: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CallixCard,
        title = { Text("New Callix Contact", color = CallixTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name.trim(), phone.trim(), notes.trim()) },
                enabled = name.isNotBlank() && phone.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = CallixTextSecondary)
            }
        },
    )
}
