package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PhoneCallback
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AiCallSummary
import com.example.domain.model.CallDirection
import com.example.domain.model.CallLogEntry
import com.example.domain.model.CallReminder
import com.example.ui.components.IosGroupDivider
import com.example.ui.components.IosGroupedCard
import com.example.ui.components.ScheduleCallbackDialog
import com.example.ui.theme.CallixAmber
import com.example.ui.theme.CallixAmberSoft
import com.example.ui.theme.CallixBlack
import com.example.ui.theme.CallixCardElevated
import com.example.ui.theme.CallixGreen
import com.example.ui.theme.CallixPurple
import com.example.ui.theme.CallixPurpleSoft
import com.example.ui.theme.CallixTextPrimary
import com.example.ui.theme.CallixTextSecondary
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft
import com.example.ui.theme.MonoFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CallIntelligenceSheet(
    callLogs: List<CallLogEntry>,
    reminders: List<CallReminder>,
    aiSummaries: List<AiCallSummary>,
    onBack: () -> Unit,
    onCallBack: (CallLogEntry) -> Unit,
    onToggleReminder: (CallReminder) -> Unit,
    onScheduleReminder: (name: String, phone: String, mins: Int, note: String) -> Unit,
) {
    BackHandler(onBack = onBack)
    var showAddReminder by remember { mutableStateOf(false) }

    val importantMissed = remember(callLogs) {
        callLogs.filter { it.direction == CallDirection.MISSED && it.spamScore < 50 }.take(3)
    }

    val topContacts = remember(callLogs) {
        callLogs.filter { it.spamScore < 70 }
            .groupBy { it.displayName }
            .map { (name, list) -> name to (list.sumOf { it.durationSeconds } / 60).coerceAtLeast(list.size) }
            .sortedByDescending { it.second }
            .take(4)
    }

    val weeklyMinutes = remember(callLogs) {
        val base = listOf(18, 32, 24, 41, 29, 14, (callLogs.sumOf { it.durationSeconds } / 60).coerceAtLeast(12))
        listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Today").zip(base)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CallixBlack)
            .safeDrawingPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("intelligence_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = ElectricBlue)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Call Intelligence", style = MaterialTheme.typography.headlineMedium, color = CallixTextPrimary)
                Text("AI insights, call charts & smart callbacks", style = MaterialTheme.typography.labelMedium, color = CallixTextSecondary)
            }
            Surface(
                onClick = { showAddReminder = true },
                shape = CircleShape,
                color = ElectricBlueSoft,
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Schedule callback", tint = ElectricBlue, modifier = Modifier.padding(10.dp))
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Smart Callback Suggestion Banner
            if (importantMissed.isNotEmpty()) {
                item {
                    IosGroupedCard(contentPadding = PaddingValues(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Filled.PhoneCallback, contentDescription = null, tint = CallixAmber, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Smart Call-Back Suggestions", style = MaterialTheme.typography.titleMedium, color = CallixAmber)
                        }
                        Spacer(Modifier.height(10.dp))
                        importantMissed.forEach { missed ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(CallixAmberSoft)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(missed.displayName, style = MaterialTheme.typography.labelLarge, color = CallixTextPrimary)
                                    Text("Missed ${missed.timestampLabel} · ${missed.callerTag}", style = MaterialTheme.typography.labelSmall, color = CallixTextSecondary)
                                }
                                Button(
                                    onClick = { onCallBack(missed) },
                                    colors = ButtonDefaults.buttonColors(containerColor = CallixGreen),
                                    shape = RoundedCornerShape(50),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                ) {
                                    Text("Call Back", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }

            // Canvas Bar Chart: Call Minutes Per Day
            item {
                IosGroupedCard(contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Minutes Per Day", style = MaterialTheme.typography.titleMedium, color = CallixTextPrimary)
                            Text("Weekly voice & HD video duration", style = MaterialTheme.typography.labelSmall, color = CallixTextSecondary)
                        }
                        Text(
                            text = "${weeklyMinutes.sumOf { it.second }}m total",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                            color = ElectricBlue,
                        )
                    }
                    Spacer(Modifier.height(16.dp))

                    val maxVal = (weeklyMinutes.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                    ) {
                        val slotWidth = size.width / weeklyMinutes.size
                        val barWidth = slotWidth * 0.48f
                        weeklyMinutes.forEachIndexed { idx, (_, mins) ->
                            val frac = mins.toFloat() / maxVal.toFloat()
                            val barH = (size.height - 12.dp.toPx()) * frac.coerceAtLeast(0.08f)
                            val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                            val top = size.height - barH
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    listOf(CyanGlow, ElectricBlue)
                                ),
                                topLeft = Offset(left, top),
                                size = Size(barWidth, barH),
                                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        weeklyMinutes.forEach { (day, mins) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${mins}m", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = ElectricBlue)
                                Text(day, style = MaterialTheme.typography.labelSmall, color = CallixTextSecondary)
                            }
                        }
                    }
                }
            }

            // Most-Called Contacts Breakdown
            item {
                IosGroupedCard(contentPadding = PaddingValues(16.dp)) {
                    Text("Most-Called Contacts", style = MaterialTheme.typography.titleMedium, color = CallixTextPrimary)
                    Spacer(Modifier.height(10.dp))
                    val peak = (topContacts.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
                    topContacts.forEach { (name, score) ->
                        Column(modifier = Modifier.padding(vertical = 5.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(name, style = MaterialTheme.typography.bodyMedium, color = CallixTextPrimary)
                                Text("${score}m", style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily), color = CyanGlow)
                            }
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { (score.toFloat() / peak.toFloat()).coerceIn(0.1f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                                color = ElectricBlue,
                                trackColor = CallixCardElevated,
                            )
                        }
                    }
                }
            }

            // Scheduled Callbacks / Reminders
            item {
                Text(
                    text = "CALL SCHEDULER & REMINDERS",
                    style = MaterialTheme.typography.labelMedium,
                    color = CallixTextSecondary,
                    modifier = Modifier.padding(start = 6.dp),
                )
                Spacer(Modifier.height(6.dp))
                IosGroupedCard {
                    if (reminders.isEmpty()) {
                        Text(
                            text = "No callback reminders scheduled yet. Tap + above to set one.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CallixTextSecondary,
                            modifier = Modifier.padding(16.dp),
                        )
                    } else {
                        val fmt = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
                        reminders.forEachIndexed { idx, reminder ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleReminder(reminder) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = if (reminder.completed) Icons.Filled.CheckCircle else Icons.Filled.Schedule,
                                    contentDescription = null,
                                    tint = if (reminder.completed) CallixGreen else ElectricBlue,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(reminder.contactName, style = MaterialTheme.typography.bodyLarge, color = CallixTextPrimary, fontWeight = FontWeight.Medium)
                                    Text("${reminder.note} · ${fmt.format(Date(reminder.scheduledAtMillis))}", style = MaterialTheme.typography.labelSmall, color = CallixTextSecondary)
                                }
                            }
                            if (idx < reminders.lastIndex) IosGroupDivider()
                        }
                    }
                }
            }

            // Recent AI Call Summaries
            item {
                Text(
                    text = "RECENT AI CALL SUMMARIES",
                    style = MaterialTheme.typography.labelMedium,
                    color = CallixTextSecondary,
                    modifier = Modifier.padding(start = 6.dp),
                )
                Spacer(Modifier.height(6.dp))
                IosGroupedCard(contentPadding = PaddingValues(14.dp)) {
                    if (aiSummaries.isEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = CallixPurple, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Tap any call in Recents and choose 'Generate AI Call Summary' to extract action items.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CallixTextSecondary,
                            )
                        }
                    } else {
                        aiSummaries.take(5).forEach { summary ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(CallixPurpleSoft)
                                    .border(0.6.dp, CallixPurple.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                    .padding(12.dp),
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(summary.contactName, style = MaterialTheme.typography.labelLarge, color = CallixTextPrimary)
                                    Text(summary.sentiment, style = MaterialTheme.typography.labelSmall, color = CallixPurple)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(summary.summaryText, style = MaterialTheme.typography.bodyMedium, color = CallixTextSecondary, maxLines = 3, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showAddReminder) {
        val sample = callLogs.firstOrNull()
        ScheduleCallbackDialog(
            contactName = sample?.displayName ?: "Amira Mansour",
            phoneNumber = sample?.phoneNumber ?: "+971 50 391 8820",
            onDismiss = { showAddReminder = false },
            onSchedule = { mins, note ->
                onScheduleReminder(
                    sample?.displayName ?: "Amira Mansour",
                    sample?.phoneNumber ?: "+971 50 391 8820",
                    mins,
                    note,
                )
                showAddReminder = false
            },
        )
    }
}
