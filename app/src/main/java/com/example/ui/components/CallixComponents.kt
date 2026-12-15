package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.theme.CallixAmber
import com.example.ui.theme.CallixAmberSoft
import com.example.ui.theme.CallixCard
import com.example.ui.theme.CallixCardElevated
import com.example.ui.theme.CallixGreen
import com.example.ui.theme.CallixGreenSoft
import com.example.ui.theme.CallixPurple
import com.example.ui.theme.CallixPurpleSoft
import com.example.ui.theme.CallixRed
import com.example.ui.theme.CallixRedSoft
import com.example.ui.theme.CallixSeparator
import com.example.ui.theme.CallixTextPrimary
import com.example.ui.theme.CallixTextSecondary
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft
import com.example.ui.viewmodel.AiSummaryUiState
import kotlin.math.abs

@Composable
fun CallixTopHeader(
    title: String,
    subtitle: String? = null,
    isPro: Boolean = false,
    onProfileClick: () -> Unit,
    trailingAction: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = CallixTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (isPro) {
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(ElectricBlueSoft)
                            .border(1.dp, ElectricBlue.copy(alpha = 0.45f), RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = "PRO",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricBlue,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = CallixGreen,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = CallixTextSecondary,
                    )
                }
            }
        }
        if (trailingAction != null) {
            trailingAction()
            Spacer(Modifier.width(8.dp))
        }
        Box(
            modifier = Modifier
                .size(44.dp)
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .background(CallixCardElevated)
                .border(1.dp, ElectricBlue.copy(alpha = 0.4f), CircleShape)
                .clickable(onClick = onProfileClick)
                .testTag("profile_settings_button"),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Person,
                contentDescription = "Open Settings & Profile",
                tint = ElectricBlue,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
fun ContactAvatar(
    name: String,
    photoUri: String = "",
    size: Dp = 46.dp,
    isSpam: Boolean = false,
) {
    val initials = remember(name) {
        name.trim().split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .ifBlank { "#" }
    }
    val gradientColors = remember(name, isSpam) {
        if (isSpam) {
            listOf(CallixRed, Color(0xFF8B1A1A))
        } else {
            val palettes = listOf(
                listOf(ElectricBlue, Color(0xFF0040A8)),
                listOf(CyanGlow, Color(0xFF006D8A)),
                listOf(CallixPurple, Color(0xFF5D1D99)),
                listOf(CallixGreen, Color(0xFF147533)),
                listOf(CallixAmber, Color(0xFF9A5600)),
            )
            palettes[abs(name.hashCode()) % palettes.size]
        }
    }

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(gradientColors)),
        contentAlignment = Alignment.Center,
    ) {
        if (photoUri.isNotBlank()) {
            AsyncImage(
                model = photoUri,
                contentDescription = "$name photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        } else if (isSpam) {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = "Spam caller",
                tint = Color.White,
                modifier = Modifier.size(size * 0.48f),
            )
        } else {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun CallerIdBadge(
    spamScore: Int,
    tag: String,
    reportsCount: Int = 0,
) {
    val isHighSpam = spamScore >= 70
    val isSuspicious = spamScore in 35..69
    val bgColor = when {
        isHighSpam -> CallixRedSoft
        isSuspicious -> CallixAmberSoft
        else -> CallixGreenSoft
    }
    val fgColor = when {
        isHighSpam -> CallixRed
        isSuspicious -> CallixAmber
        else -> CallixGreen
    }
    val icon = when {
        isHighSpam || isSuspicious -> Icons.Filled.Warning
        else -> Icons.Filled.CheckCircle
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fgColor,
            modifier = Modifier.size(12.dp),
        )
        Spacer(Modifier.width(4.dp))
        val text = buildString {
            if (isHighSpam) append("Spam $spamScore%")
            else if (isSuspicious) append("Risk $spamScore%")
            else append(tag.ifBlank { "Verified" })
            if (reportsCount > 0) append(" · $reportsCount reports")
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fgColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun WhatsAppPillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(50),
        color = Color(0xFF1A3A28),
        border = androidx.compose.foundation.BorderStroke(1.dp, CallixGreen.copy(alpha = 0.4f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Chat,
                contentDescription = null,
                tint = CallixGreen,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = CallixGreen,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun IosGroupedCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(CallixCard)
            .border(0.6.dp, CallixSeparator.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
            .padding(contentPadding),
        content = content,
    )
}

@Composable
fun IosGroupDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 56.dp),
        thickness = 0.6.dp,
        color = CallixSeparator,
    )
}

@Composable
fun IosSettingsRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String? = null,
    badge: String? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(iconTint.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = CallixTextPrimary,
                fontWeight = FontWeight.Medium,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CallixTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (!badge.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(ElectricBlueSoft)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricBlue,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.width(6.dp))
        }
        Icon(
            imageVector = Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = CallixTextSecondary,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
fun AiSummaryModalDialog(
    state: AiSummaryUiState,
    onDismiss: () -> Unit,
) {
    if (state is AiSummaryUiState.Idle) return

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CallixCard,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(CallixPurpleSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = CallixPurple,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "AI Call Summary",
                    style = MaterialTheme.typography.titleLarge,
                    color = CallixTextPrimary,
                )
            }
        },
        text = {
            when (state) {
                AiSummaryUiState.Loading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CircularProgressIndicator(color = ElectricBlue)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Analyzing transcript & extracting action items...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CallixTextSecondary,
                        )
                    }
                }
                is AiSummaryUiState.Success -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = state.contactName,
                                style = MaterialTheme.typography.titleMedium,
                                color = CallixTextPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(ElectricBlueSoft)
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            ) {
                                Text(
                                    text = state.sentiment,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricBlue,
                                )
                            }
                        }
                        Text(
                            text = state.summaryText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CallixTextPrimary,
                        )
                        if (state.actionItems.isNotEmpty()) {
                            Text(
                                text = "Action Items",
                                style = MaterialTheme.typography.labelLarge,
                                color = ElectricBlue,
                            )
                            state.actionItems.forEach { item ->
                                Text(
                                    text = "• $item",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CallixTextSecondary,
                                )
                            }
                        }
                    }
                }
                is AiSummaryUiState.Error -> {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CallixRed,
                    )
                }
                AiSummaryUiState.Idle -> Unit
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
            ) {
                Text("Done")
            }
        },
    )
}

@Composable
fun ReportSpamDialog(
    phoneNumber: String,
    initialName: String,
    onDismiss: () -> Unit,
    onSubmit: (reportedName: String, category: String, spamScore: Int, comment: String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var category by remember { mutableStateOf("telemarketer") }
    var comment by remember { mutableStateOf("") }
    val categories = listOf("telemarketer", "scam", "robocall", "fraud", "other")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CallixCard,
        title = {
            Text("Report Caller ID / Spam", color = CallixTextPrimary)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = phoneNumber,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ElectricBlue,
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Known Caller Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    categories.take(3).forEach { cat ->
                        val selected = category == cat
                        Surface(
                            onClick = { category = cat },
                            shape = RoundedCornerShape(50),
                            color = if (selected) CallixRedSoft else CallixCardElevated,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (selected) CallixRed else CallixSeparator,
                            ),
                        ) {
                            Text(
                                text = cat.replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) CallixRed else CallixTextSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("Details (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val score = if (category == "fraud" || category == "scam") 95 else 82
                    onSubmit(name.ifBlank { "Spam Caller" }, category, score, comment)
                },
                colors = ButtonDefaults.buttonColors(containerColor = CallixRed),
            ) {
                Text("Submit Report")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = CallixTextSecondary)
            }
        },
    )
}

@Composable
fun ScheduleCallbackDialog(
    contactName: String,
    phoneNumber: String,
    onDismiss: () -> Unit,
    onSchedule: (delayMinutes: Int, note: String) -> Unit,
) {
    var selectedMinutes by remember { mutableIntStateOf(60) }
    var note by remember { mutableStateOf("Follow-up call") }
    val options = listOf(15 to "15m", 60 to "1h", 180 to "3h", 1440 to "Tomorrow")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CallixCard,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Schedule, contentDescription = null, tint = ElectricBlue)
                Spacer(Modifier.width(8.dp))
                Text("Schedule Callback", color = CallixTextPrimary)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("$contactName · $phoneNumber", color = CallixTextSecondary, style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    options.forEach { (mins, label) ->
                        val active = selectedMinutes == mins
                        OutlinedButton(
                            onClick = { selectedMinutes = mins },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (active) ElectricBlueSoft else Color.Transparent,
                                contentColor = if (active) ElectricBlue else CallixTextSecondary,
                            ),
                        ) {
                            Text(label, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Reminder note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSchedule(selectedMinutes, note) },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
            ) {
                Text("Set Reminder")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = CallixTextSecondary)
            }
        },
    )
}
