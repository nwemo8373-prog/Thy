package com.example.data.device

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CallLog
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.data.DeviceTelecomHelper
import com.example.domain.model.CallDirection
import com.example.domain.model.CallLogEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DeviceCallLogProvider {

    fun hasReadPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG) == PackageManager.PERMISSION_GRANTED

    fun hasWritePermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALL_LOG) == PackageManager.PERMISSION_GRANTED

    suspend fun loadCallLogs(context: Context, limit: Int = 150): List<CallLogEntry> = withContext(Dispatchers.IO) {
        if (!hasReadPermission(context)) return@withContext emptyList()

        val logs = mutableListOf<CallLogEntry>()
        val formatter = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
        val projection = arrayOf(
            CallLog.Calls._ID,
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.NUMBER,
            CallLog.Calls.TYPE,
            CallLog.Calls.DATE,
            CallLog.Calls.DURATION,
            CallLog.Calls.PHONE_ACCOUNT_ID,
            CallLog.Calls.CACHED_PHOTO_URI,
        )

        runCatching {
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                projection,
                null,
                null,
                "${CallLog.Calls.DATE} DESC",
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(CallLog.Calls._ID)
                val nameIdx = cursor.getColumnIndex(CallLog.Calls.CACHED_NAME)
                val numIdx = cursor.getColumnIndex(CallLog.Calls.NUMBER)
                val typeIdx = cursor.getColumnIndex(CallLog.Calls.TYPE)
                val dateIdx = cursor.getColumnIndex(CallLog.Calls.DATE)
                val durIdx = cursor.getColumnIndex(CallLog.Calls.DURATION)
                val acctIdx = cursor.getColumnIndex(CallLog.Calls.PHONE_ACCOUNT_ID)
                val photoIdx = cursor.getColumnIndex(CallLog.Calls.CACHED_PHOTO_URI)

                while (cursor.moveToNext() && logs.size < limit) {
                    val id = if (idIdx >= 0) cursor.getString(idIdx).orEmpty() else "${logs.size}"
                    val rawNumber = if (numIdx >= 0) cursor.getString(numIdx).orEmpty().ifBlank { "Private Number" } else "Unknown"
                    val cachedName = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
                    val type = if (typeIdx >= 0) cursor.getInt(typeIdx) else CallLog.Calls.INCOMING_TYPE
                    val dateMs = if (dateIdx >= 0) cursor.getLong(dateIdx) else System.currentTimeMillis()
                    val durationSec = if (durIdx >= 0) cursor.getInt(durIdx) else 0
                    val acctId = if (acctIdx >= 0) cursor.getString(acctIdx).orEmpty() else ""
                    val photoUri = if (photoIdx >= 0) cursor.getString(photoIdx).orEmpty() else ""

                    val direction = when (type) {
                        CallLog.Calls.OUTGOING_TYPE -> CallDirection.OUTGOING
                        CallLog.Calls.MISSED_TYPE -> CallDirection.MISSED
                        CallLog.Calls.REJECTED_TYPE, CallLog.Calls.BLOCKED_TYPE -> CallDirection.SPAM_BLOCKED
                        else -> CallDirection.INCOMING
                    }

                    val geo = DeviceTelecomHelper.resolveCountryAndCarrier(rawNumber)
                    val simSlot = if (acctId.contains("2")) 2 else 1

                    logs.add(
                        CallLogEntry(
                            id = "sys_log_$id",
                            displayName = cachedName.ifBlank { rawNumber },
                            phoneNumber = rawNumber,
                            direction = direction,
                            timestampLabel = formatter.format(Date(dateMs)),
                            durationSeconds = durationSec,
                            simSlot = simSlot,
                            spamScore = if (direction == CallDirection.SPAM_BLOCKED) 90 else 0,
                            callerTag = if (cachedName.isNotBlank()) "Device Contact" else geo.country,
                            photoUri = photoUri,
                            callQuality = if (durationSec > 0) "Carrier HD" else direction.name,
                            countryLabel = geo.country,
                            carrierLabel = geo.carrier,
                            callVia = "SIM $simSlot",
                            createdAtMillis = dateMs,
                        )
                    )
                }
            }
        }.onFailure {
            Log.w("DeviceCallLog", "Failed querying device CallLog: ${it.message}")
        }

        logs
    }

    suspend fun deleteCallLogEntry(context: Context, logId: String): Boolean = withContext(Dispatchers.IO) {
        if (!hasWritePermission(context)) return@withContext false
        if (!logId.startsWith("sys_log_")) return@withContext false
        val rawId = logId.removePrefix("sys_log_")
        runCatching {
            context.contentResolver.delete(
                CallLog.Calls.CONTENT_URI,
                "${CallLog.Calls._ID} = ?",
                arrayOf(rawId),
            ) > 0
        }.getOrDefault(false)
    }
}
