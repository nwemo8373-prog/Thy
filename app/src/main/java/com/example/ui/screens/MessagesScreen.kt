package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DeviceTelecomHelper
import com.example.data.device.DeviceSmsProvider
import com.example.domain.model.CallixLocalizedStrings
import com.example.domain.model.SmsThread
import com.example.ui.components.CallerIdBadge
import com.example.ui.components.CallixTopHeader
import com.example.ui.components.ContactAvatar
import com.example.ui.components.WhatsAppPillButton
import com.example.ui.theme.CallixBlack
import com.example.ui.theme.CallixCard
import com.example.ui.theme.CallixCardElevated
import com.example.ui.theme.CallixGreen
import com.example.ui.theme.CallixRed
import com.example.ui.theme.CallixSeparator
import com.example.ui.theme.CallixTextPrimary
import com.example.ui.theme.CallixTextSecondary
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft

@Composable
fun MessagesScreen(
    strings: CallixLocalizedStrings,
    threads: List<SmsThread>,
    activeThreadId: String?,
    isPro: Boolean,
    onSelectThread: (String?) -> Unit,
    onSendMessage: (name: String, phone: String, body: String) -> Unit,
    onToggleSpam: (String) -> Unit,
    onDeleteThread: (String) -> Unit,
    onBlockNumber: (phone: String, label: String, reason: String) -> Unit,
    onCallAudio: (name: String, phone: String) -> Unit,
    onCallVideo: (name: String, phone: String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPermissions: () -> Unit = {},
) {
    val activeThread = remember(threads, activeThreadId) {
        threads.firstOrNull { it.id == activeThreadId }
    }

    if (activeThread != null) {
        BackHandler { onSelectThread(null) }
        SmsConversationScreen(
            thread = activeThread,
            strings = strings,
            onBack = { onSelectThread(null) },
            onSend = { text -> onSendMessage(activeThread.senderName, activeThread.phoneNumber, text) },
            onToggleSpam = { onToggleSpam(activeThread.id) },
            onBlock = { onBlockNumber(activeThread.phoneNumber, activeThread.senderName, "Blocked from SMS") },
            onCallAudio = { onCallAudio(activeThread.senderName, activeThread.phoneNumber) },
            onCallVideo = { onCallVideo(activeThread.senderName, activeThread.phoneNumber) },
        )
        return
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableIntStateOf(0) }
    var showComposeDialog by remember { mutableStateOf(false) }

    val filtered = remember(threads, searchQuery, selectedTab) {
        val q = searchQuery.trim().lowercase()
        threads.filter { t ->
            val tabOk = if (selectedTab == 0) !t.spamFlagged else t.spamFlagged
            val queryOk = q.isEmpty() ||
                t.senderName.lowercase().contains(q) ||
                t.phoneNumber.contains(q) ||
                t.lastMessage.lowercase().contains(q)
            tabOk && queryOk
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CallixBlack),
    ) {
        CallixTopHeader(
            title = strings.tabMessages,
            subtitle = "SMS Spam Filter Active",
            isPro = isPro,
            onProfileClick = onOpenSettings,
            trailingAction = {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(ElectricBlueSoft)
                        .clickable { showComposeDialog = true }
                        .testTag("compose_sms_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "New SMS", tint = ElectricBlue)
                }
            },
        )

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(strings.searchMessagesPlaceholder) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = CallixTextSecondary) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
        )

        // Inbox / Spam Segmented Pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(CallixCard)
                .padding(4.dp),
        ) {
            listOf(strings.inboxTab, strings.spamTab).forEachIndexed { idx, label ->
                val active = selectedTab == idx
                val spamCount = threads.count { it.spamFlagged }
                val text = if (idx == 1 && spamCount > 0) "$label ($spamCount)" else label
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) CallixCardElevated else Color.Transparent)
                        .clickable { selectedTab = idx }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) CallixTextPrimary else CallixTextSecondary,
                    )
                }
            }
        }

        val ctx = LocalContext.current
        val hasSmsPerm = remember(threads) { DeviceSmsProvider.hasReadSmsPermission(ctx) }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!hasSmsPerm) {
                item(key = "sms_permission_banner") {
                    androidx.compose.material3.Surface(
                        onClick = onOpenPermissions,
                        shape = RoundedCornerShape(16.dp),
                        color = CallixCard,
                        border = androidx.compose.foundation.BorderStroke(0.8.dp, ElectricBlue.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth().testTag("sms_permission_banner"),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.Shield, contentDescription = null, tint = ElectricBlue)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Enable Real SMS Inbox", style = MaterialTheme.typography.labelLarge, color = CallixTextPrimary)
                                Text("Grant SMS permissions or set Callix as default SMS app.", style = MaterialTheme.typography.labelSmall, color = CallixTextSecondary)
                            }
                            Text("Enable", style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                        }
                    }
                }
            }
            items(filtered, key = { it.id }) { thread ->
                SmsThreadRow(
                    thread = thread,
                    onClick = { onSelectThread(thread.id) },
                    onDelete = { onDeleteThread(thread.id) },
                )
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showComposeDialog) {
        NewSmsDialog(
            onDismiss = { showComposeDialog = false },
            onSend = { phone, body ->
                onSendMessage(phone, phone, body)
                showComposeDialog = false
            },
        )
    }
}

@Composable
private fun SmsThreadRow(
    thread: SmsThread,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CallixCard)
            .border(0.6.dp, CallixSeparator.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ContactAvatar(
            name = thread.senderName,
            size = 46.dp,
            isSpam = thread.spamFlagged || thread.spamScore >= 70,
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = thread.senderName,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (thread.spamFlagged) CallixRed else CallixTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = thread.timeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = CallixTextSecondary,
                )
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = thread.lastMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = CallixTextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (thread.spamFlagged) {
                Spacer(Modifier.height(4.dp))
                CallerIdBadge(spamScore = thread.spamScore, tag = "SMS Spam", reportsCount = 0)
            }
        }
        Spacer(Modifier.width(6.dp))
        Column(horizontalAlignment = Alignment.End) {
            if (thread.unreadCount > 0) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(ElectricBlue),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = thread.unreadCount.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete thread", tint = CallixTextSecondary, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun SmsConversationScreen(
    thread: SmsThread,
    strings: CallixLocalizedStrings,
    onBack: () -> Unit,
    onSend: (String) -> Unit,
    onToggleSpam: () -> Unit,
    onBlock: () -> Unit,
    onCallAudio: () -> Unit,
    onCallVideo: () -> Unit,
) {
    val context = LocalContext.current
    var draft by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CallixBlack),
    ) {
        // Conversation Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CallixCard)
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = ElectricBlue)
            }
            ContactAvatar(name = thread.senderName, size = 38.dp, isSpam = thread.spamFlagged)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(thread.senderName, style = MaterialTheme.typography.titleMedium, color = CallixTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(thread.phoneNumber, style = MaterialTheme.typography.labelSmall, color = CallixTextSecondary)
            }
            IconButton(onClick = onCallAudio) {
                Icon(Icons.Filled.Call, contentDescription = "Call", tint = CallixGreen)
            }
            IconButton(onClick = onCallVideo) {
                Icon(Icons.Filled.Videocam, contentDescription = "Video Call", tint = ElectricBlue)
            }
            IconButton(onClick = onToggleSpam) {
                Icon(Icons.Filled.Shield, contentDescription = "Toggle Spam", tint = if (thread.spamFlagged) CallixRed else CallixTextSecondary)
            }
            IconButton(onClick = onBlock) {
                Icon(Icons.Filled.Block, contentDescription = "Block", tint = CallixRed)
            }
        }

        // Open in WhatsApp action bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
        ) {
            WhatsAppPillButton(
                label = strings.openInWhatsApp,
                onClick = { DeviceTelecomHelper.openWhatsApp(context, thread.phoneNumber) },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(thread.messages, key = { it.id }) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.fromMe) Arrangement.End else Arrangement.Start,
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 280.dp)
                            .clip(
                                RoundedCornerShape(
                                    topStart = 18.dp,
                                    topEnd = 18.dp,
                                    bottomStart = if (msg.fromMe) 18.dp else 4.dp,
                                    bottomEnd = if (msg.fromMe) 4.dp else 18.dp,
                                )
                            )
                            .background(if (msg.fromMe) ElectricBlue else CallixCardElevated)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = msg.text,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = msg.timeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.7f),
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CallixCard)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("iMessage / SMS...") },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (draft.isNotBlank()) ElectricBlue else CallixCardElevated)
                    .clickable(enabled = draft.isNotBlank()) {
                        onSend(draft)
                        draft = ""
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun NewSmsDialog(
    onDismiss: () -> Unit,
    onSend: (phone: String, body: String) -> Unit,
) {
    var phone by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CallixCard,
        title = { Text("New SMS Message", color = CallixTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Recipient Phone Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Message") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSend(phone.trim(), body.trim()) },
                enabled = phone.isNotBlank() && body.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
            ) {
                Text("Send")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = CallixTextSecondary)
            }
        },
    )
}
