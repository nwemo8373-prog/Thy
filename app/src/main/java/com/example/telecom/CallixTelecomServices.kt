package com.example.telecom

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import android.provider.Telephony
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.CallScreeningService
import android.telecom.InCallService
import android.telecom.VideoProfile
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.data.cache.CallixRoomDatabase
import com.example.data.cache.CallixSettingsDataStore
import com.example.data.device.DeviceContactsProvider
import com.example.data.device.DeviceSmsProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

data class TelecomCallSnapshot(
    val phoneNumber: String = "",
    val state: Int = Call.STATE_NEW,
    val isIncomingRinging: Boolean = false,
    val isActive: Boolean = false,
    val isOnHold: Boolean = false,
    val isMuted: Boolean = false,
    val audioRoute: Int = CallAudioState.ROUTE_EARPIECE,
    val supportedRouteMask: Int = CallAudioState.ROUTE_EARPIECE or CallAudioState.ROUTE_SPEAKER,
)

object ActiveTelecomBridge {
    private val _systemCall = MutableStateFlow<Call?>(null)
    val systemCall = _systemCall.asStateFlow()

    private val _callSnapshot = MutableStateFlow<TelecomCallSnapshot?>(null)
    val callSnapshot = _callSnapshot.asStateFlow()

    private val _incomingSmsSnippet = MutableStateFlow<Pair<String, String>?>(null)
    val incomingSmsSnippet = _incomingSmsSnippet.asStateFlow()

    @Volatile
    private var inCallServiceRef: CallixInCallService? = null

    fun attachService(service: CallixInCallService?) {
        inCallServiceRef = service
    }

    fun updateSystemCall(call: Call?, audioState: CallAudioState? = null) {
        _systemCall.value = call
        if (call == null) {
            _callSnapshot.value = null
            return
        }
        val state = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            call.details?.state ?: Call.STATE_NEW
        } else {
            @Suppress("DEPRECATION")
            call.state
        }
        val number = call.details?.handle?.schemeSpecificPart.orEmpty()
        val audio = audioState ?: inCallServiceRef?.callAudioState
        _callSnapshot.value = TelecomCallSnapshot(
            phoneNumber = number,
            state = state,
            isIncomingRinging = state == Call.STATE_RINGING,
            isActive = state == Call.STATE_ACTIVE || state == Call.STATE_CONNECTING || state == Call.STATE_DIALING,
            isOnHold = state == Call.STATE_HOLDING,
            isMuted = audio?.isMuted ?: false,
            audioRoute = audio?.route ?: CallAudioState.ROUTE_EARPIECE,
            supportedRouteMask = audio?.supportedRouteMask ?: (CallAudioState.ROUTE_EARPIECE or CallAudioState.ROUTE_SPEAKER),
        )
    }

    fun updateAudioState(audioState: CallAudioState) {
        val call = _systemCall.value ?: return
        updateSystemCall(call, audioState)
    }

    fun answerActiveCall() {
        _systemCall.value?.answer(VideoProfile.STATE_AUDIO_ONLY)
    }

    fun declineOrDisconnectActiveCall() {
        val call = _systemCall.value ?: return
        val state = _callSnapshot.value?.state ?: Call.STATE_NEW
        if (state == Call.STATE_RINGING) {
            call.reject(false, null)
        } else {
            call.disconnect()
        }
    }

    fun setHold(hold: Boolean) {
        val call = _systemCall.value ?: return
        if (hold) call.hold() else call.unhold()
    }

    fun setMuted(muted: Boolean) {
        inCallServiceRef?.setMuted(muted)
    }

    fun setAudioRoute(route: Int) {
        inCallServiceRef?.setAudioRoute(route)
    }

    fun sendDtmf(digit: Char) {
        val call = _systemCall.value ?: return
        call.playDtmfTone(digit)
        call.stopDtmfTone()
    }

    fun onSmsReceived(sender: String, body: String) {
        _incomingSmsSnippet.value = sender to body
    }
}

class CallixInCallService : InCallService() {

    companion object {
        private const val CHANNEL_INCOMING_CALL = "callix_incoming_call_v1"
        private const val INCOMING_NOTIFICATION_ID = 4401
        const val ACTION_ANSWER_CALL = "com.example.telecom.ACTION_ANSWER_CALL"
        const val ACTION_DECLINE_CALL = "com.example.telecom.ACTION_DECLINE_CALL"
    }

    private val callCallback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            ActiveTelecomBridge.updateSystemCall(call, callAudioState)
            if (state != Call.STATE_RINGING) {
                cancelIncomingNotification()
            }
        }

        override fun onDetailsChanged(call: Call, details: Call.Details) {
            ActiveTelecomBridge.updateSystemCall(call, callAudioState)
        }
    }

    override fun onCreate() {
        super.onCreate()
        ActiveTelecomBridge.attachService(this)
    }

    override fun onDestroy() {
        ActiveTelecomBridge.attachService(null)
        cancelIncomingNotification()
        super.onDestroy()
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        Log.d("CallixInCallService", "Call added: ${call.details?.handle}")
        call.registerCallback(callCallback)
        ActiveTelecomBridge.updateSystemCall(call, callAudioState)

        val state = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            call.details?.state ?: Call.STATE_NEW
        } else {
            @Suppress("DEPRECATION")
            call.state
        }
        val number = call.details?.handle?.schemeSpecificPart.orEmpty().ifBlank { "Unknown Caller" }
        if (state == Call.STATE_RINGING) {
            postIncomingCallNotification(number)
        }
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        call.unregisterCallback(callCallback)
        cancelIncomingNotification()
        if (ActiveTelecomBridge.systemCall.value == call) {
            ActiveTelecomBridge.updateSystemCall(null)
        }
    }

    override fun onCallAudioStateChanged(audioState: CallAudioState) {
        super.onCallAudioStateChanged(audioState)
        ActiveTelecomBridge.updateAudioState(audioState)
    }

    private fun postIncomingCallNotification(callerNumber: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_INCOMING_CALL,
                "Incoming Calls",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Full-screen incoming Callix call alerts"
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(channel)
        }

        val fullScreenIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("callix_incoming_number", callerNumber)
        }
        val fullScreenPending = PendingIntent.getActivity(
            this,
            100,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val answerIntent = Intent(this, CallActionReceiver::class.java).apply { action = ACTION_ANSWER_CALL }
        val answerPending = PendingIntent.getBroadcast(
            this,
            101,
            answerIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val declineIntent = Intent(this, CallActionReceiver::class.java).apply { action = ACTION_DECLINE_CALL }
        val declinePending = PendingIntent.getBroadcast(
            this,
            102,
            declineIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_INCOMING_CALL)
            .setSmallIcon(android.R.drawable.sym_call_incoming)
            .setContentTitle(callerNumber)
            .setContentText("Incoming Callix Audio/HD Call")
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setFullScreenIntent(fullScreenPending, true)
            .setContentIntent(fullScreenPending)
            .addAction(android.R.drawable.sym_action_call, "Answer", answerPending)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Decline", declinePending)
            .build()

        nm.notify(INCOMING_NOTIFICATION_ID, notification)
    }

    private fun cancelIncomingNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        nm.cancel(INCOMING_NOTIFICATION_ID)
    }
}

class CallActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            CallixInCallService.ACTION_ANSWER_CALL -> ActiveTelecomBridge.answerActiveCall()
            CallixInCallService.ACTION_DECLINE_CALL -> ActiveTelecomBridge.declineOrDisconnectActiveCall()
        }
    }
}

class CallixCallScreeningService : CallScreeningService() {

    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.IO + serviceJob)

    override fun onScreenCall(callDetails: Call.Details) {
        val rawHandle = callDetails.handle?.schemeSpecificPart.orEmpty()
        val normalized = rawHandle.filter { it.isDigit() }
        val isIncoming = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            callDetails.callDirection == Call.Details.DIRECTION_INCOMING
        } else {
            true
        }

        if (!isIncoming) {
            respondToCall(callDetails, CallResponse.Builder().build())
            return
        }

        serviceScope.launch {
            val shouldBlock = withTimeoutOrNull(1800L) {
                evaluateShouldBlock(rawHandle, normalized)
            } ?: false

            val response = if (shouldBlock) {
                CallResponse.Builder()
                    .setDisallowCall(true)
                    .setRejectCall(true)
                    .setSkipCallLog(false)
                    .setSkipNotification(true)
                    .build()
            } else {
                CallResponse.Builder().build()
            }
            respondToCall(callDetails, response)
        }
    }

    private suspend fun evaluateShouldBlock(rawHandle: String, normalized: String): Boolean {
        val settings = runCatching { CallixSettingsDataStore(applicationContext).settingsFlow.first() }
            .getOrNull()
        val dao = CallixRoomDatabase.getInstance(applicationContext).cacheDao()

        if (settings != null && settings.whitelistNumbers.any { it.filter { c -> c.isDigit() }.takeLast(9) == normalized.takeLast(9) }) {
            return false
        }

        if (normalized.isNotBlank()) {
            val exact = dao.findBlockedByNumber(normalized)
            val tailMatch = if (normalized.length >= 7) dao.findBlockedByNumber(normalized.takeLast(9)) else null
            if (exact != null || tailMatch != null) {
                return true
            }
        }

        if (settings?.blockHiddenNumbers == true && (rawHandle.isBlank() || normalized.isEmpty())) {
            return true
        }

        if (settings?.blockUnknownCallers == true && normalized.isNotBlank()) {
            val savedContacts = DeviceContactsProvider.loadDeviceContacts(applicationContext, "screening")
            val isKnown = savedContacts.any {
                it.phoneNumber.filter { c -> c.isDigit() }.takeLast(9) == normalized.takeLast(9)
            }
            if (!isKnown) return true
        }

        return false
    }

    override fun onDestroy() {
        serviceJob.cancel()
        super.onDestroy()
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
                DeviceSmsProvider.showIncomingSmsNotification(context, sender, body)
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
