package com.example.data.device

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Telephony
import android.telephony.SmsManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.domain.model.ContactRecord
import com.example.domain.model.SmsMessage
import com.example.domain.model.SmsThread
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DeviceSmsProvider {

    private const val CHANNEL_ID_SMS = "callix_sms_channel"

    fun hasReadSmsPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED

    fun hasSendSmsPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED

    suspend fun loadDeviceSmsThreads(
        context: Context,
        contacts: List<ContactRecord>,
        limitRows: Int = 200,
    ): List<SmsThread> = withContext(Dispatchers.IO) {
        if (!hasReadSmsPermission(context)) return@withContext emptyList()

        val fmt = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
        val contactLookup = contacts.associateBy { it.phoneNumber.filter { ch -> ch.isDigit() }.takeLast(9) }
        val grouped = LinkedHashMap<String, MutableList<Pair<Long, SmsMessage>>>()
        val addressForGroup = HashMap<String, String>()
        val unreadCounts = HashMap<String, Int>()

        val projection = arrayOf(
            Telephony.Sms._ID,
            Telephony.Sms.THREAD_ID,
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE,
            Telephony.Sms.TYPE,
            Telephony.Sms.READ,
        )

        runCatching {
            context.contentResolver.query(
                Telephony.Sms.CONTENT_URI,
                projection,
                null,
                null,
                "${Telephony.Sms.DATE} DESC",
            )?.use { c ->
                val idIdx = c.getColumnIndex(Telephony.Sms._ID)
                val threadIdx = c.getColumnIndex(Telephony.Sms.THREAD_ID)
                val addrIdx = c.getColumnIndex(Telephony.Sms.ADDRESS)
                val bodyIdx = c.getColumnIndex(Telephony.Sms.BODY)
                val dateIdx = c.getColumnIndex(Telephony.Sms.DATE)
                val typeIdx = c.getColumnIndex(Telephony.Sms.TYPE)
                val readIdx = c.getColumnIndex(Telephony.Sms.READ)

                var count = 0
                while (c.moveToNext() && count < limitRows) {
                    count++
                    val id = if (idIdx >= 0) c.getString(idIdx).orEmpty() else "$count"
                    val threadId = if (threadIdx >= 0) c.getString(threadIdx).orEmpty() else id
                    val address = if (addrIdx >= 0) c.getString(addrIdx).orEmpty().ifBlank { "Unknown" } else "Unknown"
                    val body = if (bodyIdx >= 0) c.getString(bodyIdx).orEmpty() else ""
                    val dateMs = if (dateIdx >= 0) c.getLong(dateIdx) else System.currentTimeMillis()
                    val type = if (typeIdx >= 0) c.getInt(typeIdx) else Telephony.Sms.MESSAGE_TYPE_INBOX
                    val read = if (readIdx >= 0) c.getInt(readIdx) == 1 else true

                    val key = "sys_sms_${threadId.ifBlank { address }}"
                    addressForGroup.putIfAbsent(key, address)
                    if (!read) {
                        unreadCounts[key] = (unreadCounts[key] ?: 0) + 1
                    }
                    val msg = SmsMessage(
                        id = "sms_msg_$id",
                        text = body,
                        timeLabel = fmt.format(Date(dateMs)),
                        fromMe = type == Telephony.Sms.MESSAGE_TYPE_SENT || type == Telephony.Sms.MESSAGE_TYPE_OUTBOX,
                    )
                    grouped.getOrPut(key) { mutableListOf() }.add(dateMs to msg)
                }
            }
        }.onFailure {
            Log.w("DeviceSmsProvider", "Failed querying Telephony.Sms: ${it.message}")
        }

        grouped.entries.map { (key, pairs) ->
            val sorted = pairs.sortedBy { it.first }
            val address = addressForGroup[key].orEmpty()
            val norm = address.filter { it.isDigit() }.takeLast(9)
            val matchedName = contactLookup[norm]?.displayName ?: address
            val last = sorted.last().second
            val isSpam = looksLikeSpamSms(last.text)
            SmsThread(
                id = key,
                senderName = matchedName,
                phoneNumber = address,
                lastMessage = last.text,
                timeLabel = last.timeLabel,
                unreadCount = unreadCounts[key] ?: 0,
                spamFlagged = isSpam,
                spamScore = if (isSpam) 88 else 0,
                messages = sorted.map { it.second },
            )
        }
    }

    fun sendSmsMessage(context: Context, destinationAddress: String, messageBody: String): Boolean {
        if (!hasSendSmsPermission(context) || destinationAddress.isBlank() || messageBody.isBlank()) return false
        return try {
            val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            } ?: return false

            val parts = smsManager.divideMessage(messageBody)
            if (parts.size > 1) {
                smsManager.sendMultipartTextMessage(destinationAddress, null, parts, null, null)
            } else {
                smsManager.sendTextMessage(destinationAddress, null, messageBody, null, null)
            }

            // Record into Telephony.Sms.Sent if Callix holds default SMS role
            if (Telephony.Sms.getDefaultSmsPackage(context) == context.packageName) {
                val values = ContentValues().apply {
                    put(Telephony.Sms.ADDRESS, destinationAddress)
                    put(Telephony.Sms.BODY, messageBody)
                    put(Telephony.Sms.DATE, System.currentTimeMillis())
                    put(Telephony.Sms.READ, 1)
                }
                runCatching { context.contentResolver.insert(Telephony.Sms.Sent.CONTENT_URI, values) }
            }
            true
        } catch (e: Exception) {
            Log.w("DeviceSmsProvider", "SMS send failed: ${e.message}")
            false
        }
    }

    fun showIncomingSmsNotification(context: Context, sender: String, body: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID_SMS, "Callix Messages", NotificationManager.IMPORTANCE_HIGH)
            nm.createNotificationChannel(channel)
        }
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            sender.hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID_SMS)
            .setSmallIcon(android.R.drawable.sym_action_chat)
            .setContentTitle(sender)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        nm.notify(sender.hashCode(), notification)
    }

    private fun looksLikeSpamSms(text: String): Boolean {
        val lower = text.lowercase()
        return lower.contains("claim your prize") ||
            lower.contains("suspended wallet") ||
            lower.contains("bit.ly/") ||
            lower.contains("urgent: claim")
    }
}
