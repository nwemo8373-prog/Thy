package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.DeviceTelecomHelper
import com.example.ui.components.IosGroupedCard
import com.example.ui.theme.CallixAmber
import com.example.ui.theme.CallixBlack
import com.example.ui.theme.CallixCard
import com.example.ui.theme.CallixCardElevated
import com.example.ui.theme.CallixGreen
import com.example.ui.theme.CallixGreenSoft
import com.example.ui.theme.CallixSeparator
import com.example.ui.theme.CallixTextPrimary
import com.example.ui.theme.CallixTextSecondary
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft

private data class PermissionGroupUi(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val permissions: List<String>,
)

fun allCallixRuntimePermissions(): List<String> = buildList {
    add(Manifest.permission.READ_CONTACTS)
    add(Manifest.permission.WRITE_CONTACTS)
    add(Manifest.permission.READ_CALL_LOG)
    add(Manifest.permission.WRITE_CALL_LOG)
    add(Manifest.permission.CALL_PHONE)
    add(Manifest.permission.READ_PHONE_STATE)
    add(Manifest.permission.ANSWER_PHONE_CALLS)
    add(Manifest.permission.READ_SMS)
    add(Manifest.permission.SEND_SMS)
    add(Manifest.permission.RECEIVE_SMS)
    add(Manifest.permission.CAMERA)
    add(Manifest.permission.RECORD_AUDIO)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        add(Manifest.permission.POST_NOTIFICATIONS)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        add(Manifest.permission.BLUETOOTH_CONNECT)
    }
}

fun missingCallixPermissions(context: Context): List<String> =
    allCallixRuntimePermissions().filter {
        ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
    }

@Composable
fun PermissionsFlowScreen(
    onClose: () -> Unit,
    onPermissionsUpdated: () -> Unit,
) {
    BackHandler(onBack = onClose)
    val context = LocalContext.current
    var refreshTick by remember { mutableIntStateOf(0) }

    val multiLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        refreshTick++
        onPermissionsUpdated()
    }

    val roleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        refreshTick++
        onPermissionsUpdated()
    }

    val groups = remember(refreshTick) {
        listOf(
            PermissionGroupUi(
                title = "Phone & In-Call Control",
                description = "Place calls, switch SIM slots, answer/decline incoming calls, and route Bluetooth audio.",
                icon = Icons.Filled.Call,
                permissions = buildList {
                    add(Manifest.permission.CALL_PHONE)
                    add(Manifest.permission.READ_PHONE_STATE)
                    add(Manifest.permission.ANSWER_PHONE_CALLS)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        add(Manifest.permission.BLUETOOTH_CONNECT)
                    }
                },
            ),
            PermissionGroupUi(
                title = "Call History & Spam Audit",
                description = "Read and delete real device call logs for incoming, outgoing, and missed call tracking.",
                icon = Icons.Filled.History,
                permissions = listOf(Manifest.permission.READ_CALL_LOG, Manifest.permission.WRITE_CALL_LOG),
            ),
            PermissionGroupUi(
                title = "Address Book & Smart Merge",
                description = "Load your phone contacts, sync photos, edit entries, and merge duplicate profiles.",
                icon = Icons.Filled.Contacts,
                permissions = listOf(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS),
            ),
            PermissionGroupUi(
                title = "SMS Inbox & Quick Replies",
                description = "Read SMS conversations, send real text replies, and notify on incoming messages.",
                icon = Icons.AutoMirrored.Filled.Message,
                permissions = listOf(
                    Manifest.permission.READ_SMS,
                    Manifest.permission.SEND_SMS,
                    Manifest.permission.RECEIVE_SMS,
                ),
            ),
            PermissionGroupUi(
                title = "Video, Voice Changer & Alerts",
                description = "Camera for HD video calls, microphone for live voice changing/recording, and call alerts.",
                icon = Icons.Filled.Videocam,
                permissions = buildList {
                    add(Manifest.permission.CAMERA)
                    add(Manifest.permission.RECORD_AUDIO)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        add(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
            ),
        )
    }

    val missing = remember(refreshTick) { missingCallixPermissions(context) }
    val isDialer = remember(refreshTick) { DeviceTelecomHelper.isDefaultDialer(context) }
    val isSms = remember(refreshTick) { DeviceTelecomHelper.isDefaultSmsApp(context) }
    val isScreening = remember(refreshTick) { DeviceTelecomHelper.isCallScreeningHeld(context) }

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
            IconButton(onClick = onClose, modifier = Modifier.testTag("permissions_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = CallixTextPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Permissions & System Roles", style = MaterialTheme.typography.titleLarge, color = CallixTextPrimary)
                Text(
                    text = if (missing.isEmpty()) "All device permissions granted" else "${missing.size} permissions pending",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (missing.isEmpty()) CallixGreen else CallixAmber,
                )
            }
            TextButton(onClick = onClose) {
                Text("Done", color = ElectricBlue)
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                IosGroupedCard(contentPadding = PaddingValues(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ElectricBlueSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Shield, contentDescription = null, tint = ElectricBlue)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("System Integration Roles", style = MaterialTheme.typography.titleMedium, color = CallixTextPrimary)
                            Text("Enable full OS call handling, SMS delivery, and real-time spam screening.", style = MaterialTheme.typography.bodyMedium, color = CallixTextSecondary)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    RoleActionRow(
                        label = "Default Phone / Dialer App",
                        active = isDialer,
                        onRequest = {
                            DeviceTelecomHelper.createDefaultDialerIntent(context)?.let { roleLauncher.launch(it) }
                        },
                    )
                    Spacer(Modifier.height(8.dp))
                    RoleActionRow(
                        label = "Default SMS Messaging App",
                        active = isSms,
                        onRequest = {
                            DeviceTelecomHelper.createDefaultSmsIntent(context)?.let { roleLauncher.launch(it) }
                        },
                    )
                    Spacer(Modifier.height(8.dp))
                    RoleActionRow(
                        label = "Caller ID & Spam Screening Service",
                        active = isScreening,
                        onRequest = {
                            DeviceTelecomHelper.createCallScreeningIntent(context)?.let { roleLauncher.launch(it) }
                        },
                    )
                }
            }

            items(groups) { grp ->
                val allGranted = grp.permissions.all {
                    ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
                }
                val grantedCount = grp.permissions.count {
                    ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
                }
                IosGroupedCard(contentPadding = PaddingValues(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (allGranted) CallixGreenSoft else ElectricBlueSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (allGranted) Icons.Filled.CheckCircle else grp.icon,
                                contentDescription = null,
                                tint = if (allGranted) CallixGreen else ElectricBlue,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(grp.title, style = MaterialTheme.typography.titleMedium, color = CallixTextPrimary)
                            Text(grp.description, style = MaterialTheme.typography.bodyMedium, color = CallixTextSecondary)
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            onClick = {
                                if (!allGranted) {
                                    multiLauncher.launch(grp.permissions.toTypedArray())
                                }
                            },
                            shape = RoundedCornerShape(50),
                            color = if (allGranted) CallixGreenSoft else ElectricBlueSoft,
                        ) {
                            Text(
                                text = if (allGranted) "Granted" else "Allow ($grantedCount/${grp.permissions.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (allGranted) CallixGreen else ElectricBlue,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }

        Surface(color = CallixCard, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.6.dp, CallixSeparator)
                    .padding(16.dp),
            ) {
                Button(
                    onClick = {
                        if (missing.isNotEmpty()) {
                            multiLauncher.launch(missing.toTypedArray())
                        } else {
                            onPermissionsUpdated()
                            onClose()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("grant_all_permissions_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (missing.isEmpty()) CallixGreen else ElectricBlue),
                ) {
                    Icon(Icons.Filled.Security, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (missing.isEmpty()) "All Permissions Active — Continue" else "Grant All (${missing.size}) Permissions",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun RoleActionRow(
    label: String,
    active: Boolean,
    onRequest: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CallixCardElevated)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = CallixTextPrimary, modifier = Modifier.weight(1f))
        Surface(
            onClick = { if (!active) onRequest() },
            shape = RoundedCornerShape(50),
            color = if (active) CallixGreenSoft else ElectricBlueSoft,
        ) {
            Text(
                text = if (active) "Active" else "Set Default",
                style = MaterialTheme.typography.labelSmall,
                color = if (active) CallixGreen else ElectricBlue,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}
