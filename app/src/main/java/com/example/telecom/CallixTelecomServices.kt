package com.example.telecom

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.provider.Telephony
import android.telecom.Call
import android.telecom.InCallService
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object ActiveTelecomBridge {
    private val _systemCall = MutableStateFlow<Call?>(null)
    val systemCall = _systemCall.asStateFlow()

    private val _incomingSmsSnippet = MutableStateFlow<Pair<String, String>?>(null)
    val incomingSmsSnippet = _incomingSmsSnippet.asStateFlow()

    fun updateSystemCall(call: Call?) {
        _systemCall.value = call
    }

    fun onSmsReceived(sender: String, body: String) {
        _incomingSmsSnippet.value = sender to body
    }
}

class CallixInCallService : InCallService() {
    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        Log.d("CallixInCallService", "Call added: ${call.details?.handle}")
        ActiveTelecomBridge.updateSystemCall(call)
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        Log.d("CallixInCallService", "Call removed")
        if (ActiveTelecomBridge.systemCall.value == call) {
            ActiveTelecomBridge.updateSystemCall(null)
        }
    }
}

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (Telephony.Sms.Intents.SMS_DELIVER_ACTION == intent.action ||
            Telephony.Sms.Intents.SMS_RECEIVED_ACTION == intent.action
        ) {
            val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
            val sender = messages.firstOrNull()?.displayOriginatingAddress ?: "Unknown"
            val body = messages.joinToString("") { it.messageBody.orEmpty() }
            if (body.isNotBlank()) {
                ActiveTelecomBridge.onSmsReceived(sender, body)
            }
        }
    }
}

class MmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Log.d("CallixMmsReceiver", "WAP push received: ${intent.action}")
    }
}

class HeadlessSmsSendService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d("HeadlessSmsSend", "Quick response intent: ${intent?.data}")
        stopSelf(startId)
        return START_NOT_STICKY
    }
}
