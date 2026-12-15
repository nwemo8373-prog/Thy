package com.example.data

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.telecom.TelecomManager
import android.util.Log
import com.example.core.firebase.findActivity

data class CountryCarrierInfo(
    val country: String,
    val carrier: String,
)

object DeviceTelecomHelper {

    fun isDefaultDialer(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            roleManager?.isRoleHeld(RoleManager.ROLE_DIALER) == true
        } else {
            val tm = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
            tm?.defaultDialerPackage == context.packageName
        }
    }

    fun isDefaultSmsApp(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            roleManager?.isRoleHeld(RoleManager.ROLE_SMS) == true
        } else {
            android.provider.Telephony.Sms.getDefaultSmsPackage(context) == context.packageName
        }
    }

    fun createDefaultDialerIntent(context: Context): Intent? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager?.isRoleAvailable(RoleManager.ROLE_DIALER) == true) {
                roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER)
            } else {
                null
            }
        } else {
            Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER).apply {
                putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, context.packageName)
            }
        }
    }

    fun createDefaultSmsIntent(context: Context): Intent? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager?.isRoleAvailable(RoleManager.ROLE_SMS) == true) {
                roleManager.createRequestRoleIntent(RoleManager.ROLE_SMS)
            } else {
                null
            }
        } else {
            Intent(android.provider.Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT).apply {
                putExtra(android.provider.Telephony.Sms.Intents.EXTRA_PACKAGE_NAME, context.packageName)
            }
        }
    }

    fun openWhatsApp(
        context: Context,
        phoneNumber: String,
        businessPreferred: Boolean = false,
        autoAddCountryCode: Boolean = true,
    ): Boolean {
        var digits = phoneNumber.filter { it.isDigit() }
        if (digits.isEmpty()) return false
        if (autoAddCountryCode && digits.length == 10 && !phoneNumber.trim().startsWith("+")) {
            digits = "1$digits"
        }
        val uri = Uri.parse("https://wa.me/$digits")
        val targetPkg = if (businessPreferred) "com.whatsapp.w4b" else "com.whatsapp"
        val targeted = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage(targetPkg)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(targeted)
            true
        } catch (_: Exception) {
            val fallback = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(fallback)
                true
            } catch (e: Exception) {
                Log.w("DeviceTelecom", "Could not open WhatsApp link: ${e.message}")
                false
            }
        }
    }

    fun resolveCountryAndCarrier(phoneNumber: String): CountryCarrierInfo {
        val clean = phoneNumber.trim()
        val digits = clean.filter { it.isDigit() }
        return when {
            clean.startsWith("+971") || digits.startsWith("971") -> CountryCarrierInfo("UAE 🇦🇪", "e& / du 5G")
            clean.startsWith("+966") || digits.startsWith("966") -> CountryCarrierInfo("Saudi Arabia 🇸🇦", "stc 5G")
            clean.startsWith("+20") || digits.startsWith("20") -> CountryCarrierInfo("Egypt 🇪🇬", "Vodafone EG")
            clean.startsWith("+44") || digits.startsWith("44") -> CountryCarrierInfo("United Kingdom 🇬🇧", "EE / Vodafone UK")
            clean.startsWith("+46") || digits.startsWith("46") -> CountryCarrierInfo("Sweden 🇸🇪", "Telia SE")
            clean.startsWith("+1 800") || clean.startsWith("+1 888") -> CountryCarrierInfo("US Toll-Free 🇺🇸", "Toll-Free VoIP")
            clean.startsWith("+1") || digits.startsWith("1") || digits.length == 10 -> CountryCarrierInfo("United States 🇺🇸", "Callix / AT&T 5G")
            else -> CountryCarrierInfo("International 🌐", "Global Carrier")
        }
    }

    fun shareTextExport(context: Context, title: String, content: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, content)
        }
        val chooser = Intent.createChooser(intent, title).apply {
            if (context.findActivity() == null) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        try {
            context.startActivity(chooser)
        } catch (e: Exception) {
            Log.w("DeviceTelecom", "Unable to launch export chooser: ${e.message}")
        }
    }

    fun launchSystemDialerOrCall(context: Context, phoneNumber: String, directCallGranted: Boolean) {
        val clean = phoneNumber.trim()
        if (clean.isEmpty()) return
        val action = if (directCallGranted) Intent.ACTION_CALL else Intent.ACTION_DIAL
        val intent = Intent(action, Uri.parse("tel:$clean")).apply {
            if (context.findActivity() == null) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.w("DeviceTelecom", "Unable to start dial intent: ${e.message}")
        }
    }

    fun launchSystemSms(context: Context, phoneNumber: String, body: String = "") {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${phoneNumber.trim()}")).apply {
            if (body.isNotBlank()) putExtra("sms_body", body)
            if (context.findActivity() == null) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.w("DeviceTelecom", "Unable to start SMS intent: ${e.message}")
        }
    }

    fun previewVibrationPattern(context: Context, patternName: String) {
        if (patternName == "Silent") return
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return

        val timings = when (patternName) {
            "Heartbeat" -> longArrayOf(0, 70, 90, 140)
            "Double Tap" -> longArrayOf(0, 50, 70, 50)
            "Rapid Pulse" -> longArrayOf(0, 40, 40, 40, 40, 40)
            "Gentle Wave" -> longArrayOf(0, 180, 120, 180)
            else -> longArrayOf(0, 80)
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(timings, -1)
            }
        } catch (_: Exception) {
        }
    }

    fun playDtmfTone(digit: Char) {
        val tone = when (digit) {
            '0' -> ToneGenerator.TONE_DTMF_0
            '1' -> ToneGenerator.TONE_DTMF_1
            '2' -> ToneGenerator.TONE_DTMF_2
            '3' -> ToneGenerator.TONE_DTMF_3
            '4' -> ToneGenerator.TONE_DTMF_4
            '5' -> ToneGenerator.TONE_DTMF_5
            '6' -> ToneGenerator.TONE_DTMF_6
            '7' -> ToneGenerator.TONE_DTMF_7
            '8' -> ToneGenerator.TONE_DTMF_8
            '9' -> ToneGenerator.TONE_DTMF_9
            '*' -> ToneGenerator.TONE_DTMF_S
            '#' -> ToneGenerator.TONE_DTMF_P
            else -> return
        }
        try {
            val tg = ToneGenerator(AudioManager.STREAM_DTMF, 45)
            tg.startTone(tone, 90)
        } catch (_: Exception) {
        }
    }

    fun previewRingtone(context: Context) {
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            val ringtone = RingtoneManager.getRingtone(context, uri)
            ringtone?.play()
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                try {
                    if (ringtone?.isPlaying == true) ringtone.stop()
                } catch (_: Exception) {
                }
            }, 1200L)
        } catch (_: Exception) {
        }
    }
}
