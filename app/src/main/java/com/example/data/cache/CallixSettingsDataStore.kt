package com.example.data.cache

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.callixDataStore by preferencesDataStore(name = "callix_settings_prefs")

enum class SettingsSection(val titleEn: String, val titleAr: String) {
    PROFILE_ACCOUNT("Profile & Account", "الملف الشخصي والحساب"),
    SUBSCRIPTION("Subscription", "الاشتراك"),
    CALLS("Calls", "المكالمات"),
    RINGTONES_SOUNDS("Ringtones & Sounds", "النغمات والأصوات"),
    CALLER_ID_SPAM("Caller ID & Spam", "كاشف الهوية والإزعاج"),
    BLOCKED("Blocked & Do Not Disturb", "الحظر وعدم الإزعاج"),
    MESSAGES("Messages", "الرسائل"),
    VIDEO_VOICE("Video & Voice", "الفيديو والصوت"),
    CONTACTS("Contacts", "جهات الاتصال"),
    SHARE_WHATSAPP("Share to WhatsApp", "المشاركة عبر واتساب"),
    PRIVACY_SECURITY("Privacy & Security", "الخصوصية والأمان"),
    APPEARANCE("Appearance", "المظهر واللغة"),
    BACKUP_RESTORE("Backup & Restore", "النسخ الاحتياطي والاستعادة"),
    ABOUT_HELP("About & Help", "حول التطبيق والمساعدة"),
}

data class CustomVoicePreset(
    val id: String,
    val name: String,
    val pitch: Float,
    val speed: Float,
    val reverb: Float,
    val formant: Float,
)

data class CallixAppSettings(
    // 1. Profile & Account
    val profilePhotoUri: String = "",
    val linkedWhatsApp: String = "+1 415 890 4421",
    val phoneVerified: Boolean = true,
    val howOthersSeeMe: List<String> = listOf("Callix Verified", "Tech Lead", "Mobile Architect"),
    // 2. Subscription
    val billingCycleYearly: Boolean = true,
    val referralCode: String = "CALLIX-PRO-25",
    // 3. Calls
    val defaultSimSlot: Int = 1,
    val callWaiting: Boolean = true,
    val callForwardingEnabled: Boolean = false,
    val callForwardingNumber: String = "",
    val autoAnswerHeadset: Boolean = false,
    val vibrateOnConnect: Boolean = true,
    val proximityAutoSpeaker: Boolean = true,
    val recordingRule: String = "Unknown Only", // All / Unknown Only / Selected Contacts
    val quickReplies: List<String> = listOf(
        "I'll call you back in 10 minutes.",
        "In a meeting right now — text me!",
        "On my way, talk soon.",
    ),
    val autoDeleteCallLogsDays: Int = 90, // 0 = Never, 30, 90, 365
    // 4. Ringtones & Sounds
    val globalRingtone: String = "Callix Pulse",
    val messageTone: String = "Crystal Ping",
    val risingVolumeCurve: Boolean = true,
    val globalVibrationPattern: String = "Heartbeat",
    val flashOnRing: Boolean = true,
    val silenceWhenFlipped: Boolean = true,
    // 5. Caller ID & Spam
    val callerIdEnabled: Boolean = true,
    val showUnknownNames: Boolean = true,
    val spamSensitivity: String = "High", // Low / Medium / High
    val autoBlockSpam: Boolean = true,
    val blockHiddenNumbers: Boolean = false,
    val blockInternational: Boolean = false,
    val blockUnknownCallers: Boolean = false,
    val communityReportsEnabled: Boolean = true,
    val myNumberVisibleInDb: Boolean = true,
    // 6. Blocked & DND
    val filterBlockedMessages: Boolean = true,
    val whitelistNumbers: List<String> = listOf("+971 50 391 8820", "+1 415 729 1044"),
    val dndEnabled: Boolean = false,
    val dndScheduleWindow: String = "22:00 - 07:00",
    // 7. Messages
    val smsSpamFilter: Boolean = true,
    val smsBackupEnabled: Boolean = true,
    val smsDeliveryReports: Boolean = true,
    val smsLinkPreview: Boolean = false,
    val autoDeleteOtp: Boolean = true,
    val smsQuickReplyEnabled: Boolean = true,
    // 8. Video & Voice
    val videoQuality: String = "Full HD", // Full HD / HD / Data Saver
    val dataSaverVideo: Boolean = false,
    val defaultFrontCamera: Boolean = true,
    val beautyFilterDefault: Boolean = true,
    val backgroundBlurDefault: Boolean = false,
    val noiseCancellationDefault: Boolean = true,
    val defaultVoicePresetId: String = "normal",
    val customVoicePresets: List<CustomVoicePreset> = emptyList(),
    // 9. Contacts
    val syncGoogleContacts: Boolean = true,
    val contactSortOrder: String = "First Name", // First Name / Last Name
    val defaultPhotoSource: String = "Saved Contact", // Mine / Saved Contact
    val showSavedByOthers: Boolean = true,
    // 10. Share to WhatsApp
    val showWhatsAppButtons: Boolean = true,
    val whatsAppType: String = "Normal", // Normal / Business
    val autoAddCountryCode: Boolean = true,
    // 11. Privacy & Security
    val appLockEnabled: Boolean = false,
    val appLockMethod: String = "Biometric", // Biometric / PIN
    val hideRecentPreviews: Boolean = false,
    val hideSensitiveCalls: Boolean = false,
    val lowDataUsageMode: Boolean = false,
    val cacheSizeMb: Int = 14,
    // 12. Appearance
    val accentColorKey: String = "Electric Blue", // Electric Blue / Cyan Glow / Royal Violet / Emerald
    val iconStyle: String = "Obsidian Ring", // Obsidian Ring / Pure Minimal / Neon Pulse
    val fontSizeScale: String = "Default", // Compact / Default / Large
    val callScreenTheme: String = "Cinematic", // Cinematic / Classic / Minimal
    val animationsEnabled: Boolean = true,
    val languageCode: String = "en",
    // 13. Backup & Restore
    val cloudBackupEnabled: Boolean = true,
    val autoBackupFrequency: String = "Daily", // Daily / Weekly / Manual
    val lastBackupEpochMillis: Long = 0L,
)

class CallixSettingsDataStore(context: Context) {
    private val appContext = context.applicationContext
    private val dataStore = appContext.callixDataStore

    val settingsFlow: Flow<CallixAppSettings> = dataStore.data.map { prefs ->
        val rawJson = prefs[KEY_SETTINGS_JSON]
        if (rawJson.isNullOrBlank()) {
            CallixAppSettings()
        } else {
            decodeSettings(rawJson)
        }
    }

    suspend fun update(transform: (CallixAppSettings) -> CallixAppSettings) {
        dataStore.edit { prefs ->
            val current = prefs[KEY_SETTINGS_JSON]?.let(::decodeSettings) ?: CallixAppSettings()
            val next = transform(current)
            prefs[KEY_SETTINGS_JSON] = encodeSettings(next)
        }
    }

    suspend fun resetSectionToDefault(section: SettingsSection) {
        val defaults = CallixAppSettings()
        update { cur ->
            when (section) {
                SettingsSection.PROFILE_ACCOUNT -> cur.copy(
                    profilePhotoUri = defaults.profilePhotoUri,
                    linkedWhatsApp = defaults.linkedWhatsApp,
                    phoneVerified = defaults.phoneVerified,
                    howOthersSeeMe = defaults.howOthersSeeMe,
                )
                SettingsSection.SUBSCRIPTION -> cur.copy(
                    billingCycleYearly = defaults.billingCycleYearly,
                    referralCode = defaults.referralCode,
                )
                SettingsSection.CALLS -> cur.copy(
                    defaultSimSlot = defaults.defaultSimSlot,
                    callWaiting = defaults.callWaiting,
                    callForwardingEnabled = defaults.callForwardingEnabled,
                    callForwardingNumber = defaults.callForwardingNumber,
                    autoAnswerHeadset = defaults.autoAnswerHeadset,
                    vibrateOnConnect = defaults.vibrateOnConnect,
                    proximityAutoSpeaker = defaults.proximityAutoSpeaker,
                    recordingRule = defaults.recordingRule,
                    quickReplies = defaults.quickReplies,
                    autoDeleteCallLogsDays = defaults.autoDeleteCallLogsDays,
                )
                SettingsSection.RINGTONES_SOUNDS -> cur.copy(
                    globalRingtone = defaults.globalRingtone,
                    messageTone = defaults.messageTone,
                    risingVolumeCurve = defaults.risingVolumeCurve,
                    globalVibrationPattern = defaults.globalVibrationPattern,
                    flashOnRing = defaults.flashOnRing,
                    silenceWhenFlipped = defaults.silenceWhenFlipped,
                )
                SettingsSection.CALLER_ID_SPAM -> cur.copy(
                    callerIdEnabled = defaults.callerIdEnabled,
                    showUnknownNames = defaults.showUnknownNames,
                    spamSensitivity = defaults.spamSensitivity,
                    autoBlockSpam = defaults.autoBlockSpam,
                    blockHiddenNumbers = defaults.blockHiddenNumbers,
                    blockInternational = defaults.blockInternational,
                    blockUnknownCallers = defaults.blockUnknownCallers,
                    communityReportsEnabled = defaults.communityReportsEnabled,
                    myNumberVisibleInDb = defaults.myNumberVisibleInDb,
                )
                SettingsSection.BLOCKED -> cur.copy(
                    filterBlockedMessages = defaults.filterBlockedMessages,
                    whitelistNumbers = defaults.whitelistNumbers,
                    dndEnabled = defaults.dndEnabled,
                    dndScheduleWindow = defaults.dndScheduleWindow,
                )
                SettingsSection.MESSAGES -> cur.copy(
                    smsSpamFilter = defaults.smsSpamFilter,
                    smsBackupEnabled = defaults.smsBackupEnabled,
                    smsDeliveryReports = defaults.smsDeliveryReports,
                    smsLinkPreview = defaults.smsLinkPreview,
                    autoDeleteOtp = defaults.autoDeleteOtp,
                    smsQuickReplyEnabled = defaults.smsQuickReplyEnabled,
                )
                SettingsSection.VIDEO_VOICE -> cur.copy(
                    videoQuality = defaults.videoQuality,
                    dataSaverVideo = defaults.dataSaverVideo,
                    defaultFrontCamera = defaults.defaultFrontCamera,
                    beautyFilterDefault = defaults.beautyFilterDefault,
                    backgroundBlurDefault = defaults.backgroundBlurDefault,
                    noiseCancellationDefault = defaults.noiseCancellationDefault,
                    defaultVoicePresetId = defaults.defaultVoicePresetId,
                )
                SettingsSection.CONTACTS -> cur.copy(
                    syncGoogleContacts = defaults.syncGoogleContacts,
                    contactSortOrder = defaults.contactSortOrder,
                    defaultPhotoSource = defaults.defaultPhotoSource,
                    showSavedByOthers = defaults.showSavedByOthers,
                )
                SettingsSection.SHARE_WHATSAPP -> cur.copy(
                    showWhatsAppButtons = defaults.showWhatsAppButtons,
                    whatsAppType = defaults.whatsAppType,
                    autoAddCountryCode = defaults.autoAddCountryCode,
                )
                SettingsSection.PRIVACY_SECURITY -> cur.copy(
                    appLockEnabled = defaults.appLockEnabled,
                    appLockMethod = defaults.appLockMethod,
                    hideRecentPreviews = defaults.hideRecentPreviews,
                    hideSensitiveCalls = defaults.hideSensitiveCalls,
                    lowDataUsageMode = defaults.lowDataUsageMode,
                    cacheSizeMb = defaults.cacheSizeMb,
                )
                SettingsSection.APPEARANCE -> cur.copy(
                    accentColorKey = defaults.accentColorKey,
                    iconStyle = defaults.iconStyle,
                    fontSizeScale = defaults.fontSizeScale,
                    callScreenTheme = defaults.callScreenTheme,
                    animationsEnabled = defaults.animationsEnabled,
                    languageCode = defaults.languageCode,
                )
                SettingsSection.BACKUP_RESTORE -> cur.copy(
                    cloudBackupEnabled = defaults.cloudBackupEnabled,
                    autoBackupFrequency = defaults.autoBackupFrequency,
                )
                SettingsSection.ABOUT_HELP -> cur
            }
        }
    }

    private fun encodeSettings(s: CallixAppSettings): String {
        val customPresetsArr = JSONArray().apply {
            s.customVoicePresets.forEach { p ->
                put(
                    JSONObject().apply {
                        put("id", p.id)
                        put("name", p.name)
                        put("pitch", p.pitch.toDouble())
                        put("speed", p.speed.toDouble())
                        put("reverb", p.reverb.toDouble())
                        put("formant", p.formant.toDouble())
                    }
                )
            }
        }
        return JSONObject().apply {
            put("profilePhotoUri", s.profilePhotoUri)
            put("linkedWhatsApp", s.linkedWhatsApp)
            put("phoneVerified", s.phoneVerified)
            put("howOthersSeeMe", JSONArray(s.howOthersSeeMe))
            put("billingCycleYearly", s.billingCycleYearly)
            put("referralCode", s.referralCode)
            put("defaultSimSlot", s.defaultSimSlot)
            put("callWaiting", s.callWaiting)
            put("callForwardingEnabled", s.callForwardingEnabled)
            put("callForwardingNumber", s.callForwardingNumber)
            put("autoAnswerHeadset", s.autoAnswerHeadset)
            put("vibrateOnConnect", s.vibrateOnConnect)
            put("proximityAutoSpeaker", s.proximityAutoSpeaker)
            put("recordingRule", s.recordingRule)
            put("quickReplies", JSONArray(s.quickReplies))
            put("autoDeleteCallLogsDays", s.autoDeleteCallLogsDays)
            put("globalRingtone", s.globalRingtone)
            put("messageTone", s.messageTone)
            put("risingVolumeCurve", s.risingVolumeCurve)
            put("globalVibrationPattern", s.globalVibrationPattern)
            put("flashOnRing", s.flashOnRing)
            put("silenceWhenFlipped", s.silenceWhenFlipped)
            put("callerIdEnabled", s.callerIdEnabled)
            put("showUnknownNames", s.showUnknownNames)
            put("spamSensitivity", s.spamSensitivity)
            put("autoBlockSpam", s.autoBlockSpam)
            put("blockHiddenNumbers", s.blockHiddenNumbers)
            put("blockInternational", s.blockInternational)
            put("blockUnknownCallers", s.blockUnknownCallers)
            put("communityReportsEnabled", s.communityReportsEnabled)
            put("myNumberVisibleInDb", s.myNumberVisibleInDb)
            put("filterBlockedMessages", s.filterBlockedMessages)
            put("whitelistNumbers", JSONArray(s.whitelistNumbers))
            put("dndEnabled", s.dndEnabled)
            put("dndScheduleWindow", s.dndScheduleWindow)
            put("smsSpamFilter", s.smsSpamFilter)
            put("smsBackupEnabled", s.smsBackupEnabled)
            put("smsDeliveryReports", s.smsDeliveryReports)
            put("smsLinkPreview", s.smsLinkPreview)
            put("autoDeleteOtp", s.autoDeleteOtp)
            put("smsQuickReplyEnabled", s.smsQuickReplyEnabled)
            put("videoQuality", s.videoQuality)
            put("dataSaverVideo", s.dataSaverVideo)
            put("defaultFrontCamera", s.defaultFrontCamera)
            put("beautyFilterDefault", s.beautyFilterDefault)
            put("backgroundBlurDefault", s.backgroundBlurDefault)
            put("noiseCancellationDefault", s.noiseCancellationDefault)
            put("defaultVoicePresetId", s.defaultVoicePresetId)
            put("customVoicePresets", customPresetsArr)
            put("syncGoogleContacts", s.syncGoogleContacts)
            put("contactSortOrder", s.contactSortOrder)
            put("defaultPhotoSource", s.defaultPhotoSource)
            put("showSavedByOthers", s.showSavedByOthers)
            put("showWhatsAppButtons", s.showWhatsAppButtons)
            put("whatsAppType", s.whatsAppType)
            put("autoAddCountryCode", s.autoAddCountryCode)
            put("appLockEnabled", s.appLockEnabled)
            put("appLockMethod", s.appLockMethod)
            put("hideRecentPreviews", s.hideRecentPreviews)
            put("hideSensitiveCalls", s.hideSensitiveCalls)
            put("lowDataUsageMode", s.lowDataUsageMode)
            put("cacheSizeMb", s.cacheSizeMb)
            put("accentColorKey", s.accentColorKey)
            put("iconStyle", s.iconStyle)
            put("fontSizeScale", s.fontSizeScale)
            put("callScreenTheme", s.callScreenTheme)
            put("animationsEnabled", s.animationsEnabled)
            put("languageCode", s.languageCode)
            put("cloudBackupEnabled", s.cloudBackupEnabled)
            put("autoBackupFrequency", s.autoBackupFrequency)
            put("lastBackupEpochMillis", s.lastBackupEpochMillis)
        }.toString()
    }

    private fun decodeSettings(raw: String): CallixAppSettings = runCatching {
        val o = JSONObject(raw)
        val def = CallixAppSettings()
        fun strList(key: String, fallback: List<String>): List<String> {
            val arr = o.optJSONArray(key) ?: return fallback
            return buildList {
                for (i in 0 until arr.length()) add(arr.getString(i))
            }
        }
        val presetsArr = o.optJSONArray("customVoicePresets")
        val customPresets = buildList {
            if (presetsArr != null) {
                for (i in 0 until presetsArr.length()) {
                    val p = presetsArr.getJSONObject(i)
                    add(
                        CustomVoicePreset(
                            id = p.getString("id"),
                            name = p.getString("name"),
                            pitch = p.optDouble("pitch", 1.0).toFloat(),
                            speed = p.optDouble("speed", 1.0).toFloat(),
                            reverb = p.optDouble("reverb", 0.0).toFloat(),
                            formant = p.optDouble("formant", 1.0).toFloat(),
                        )
                    )
                }
            }
        }
        CallixAppSettings(
            profilePhotoUri = o.optString("profilePhotoUri", def.profilePhotoUri),
            linkedWhatsApp = o.optString("linkedWhatsApp", def.linkedWhatsApp),
            phoneVerified = o.optBoolean("phoneVerified", def.phoneVerified),
            howOthersSeeMe = strList("howOthersSeeMe", def.howOthersSeeMe),
            billingCycleYearly = o.optBoolean("billingCycleYearly", def.billingCycleYearly),
            referralCode = o.optString("referralCode", def.referralCode),
            defaultSimSlot = o.optInt("defaultSimSlot", def.defaultSimSlot),
            callWaiting = o.optBoolean("callWaiting", def.callWaiting),
            callForwardingEnabled = o.optBoolean("callForwardingEnabled", def.callForwardingEnabled),
            callForwardingNumber = o.optString("callForwardingNumber", def.callForwardingNumber),
            autoAnswerHeadset = o.optBoolean("autoAnswerHeadset", def.autoAnswerHeadset),
            vibrateOnConnect = o.optBoolean("vibrateOnConnect", def.vibrateOnConnect),
            proximityAutoSpeaker = o.optBoolean("proximityAutoSpeaker", def.proximityAutoSpeaker),
            recordingRule = o.optString("recordingRule", def.recordingRule),
            quickReplies = strList("quickReplies", def.quickReplies),
            autoDeleteCallLogsDays = o.optInt("autoDeleteCallLogsDays", def.autoDeleteCallLogsDays),
            globalRingtone = o.optString("globalRingtone", def.globalRingtone),
            messageTone = o.optString("messageTone", def.messageTone),
            risingVolumeCurve = o.optBoolean("risingVolumeCurve", def.risingVolumeCurve),
            globalVibrationPattern = o.optString("globalVibrationPattern", def.globalVibrationPattern),
            flashOnRing = o.optBoolean("flashOnRing", def.flashOnRing),
            silenceWhenFlipped = o.optBoolean("silenceWhenFlipped", def.silenceWhenFlipped),
            callerIdEnabled = o.optBoolean("callerIdEnabled", def.callerIdEnabled),
            showUnknownNames = o.optBoolean("showUnknownNames", def.showUnknownNames),
            spamSensitivity = o.optString("spamSensitivity", def.spamSensitivity),
            autoBlockSpam = o.optBoolean("autoBlockSpam", def.autoBlockSpam),
            blockHiddenNumbers = o.optBoolean("blockHiddenNumbers", def.blockHiddenNumbers),
            blockInternational = o.optBoolean("blockInternational", def.blockInternational),
            blockUnknownCallers = o.optBoolean("blockUnknownCallers", def.blockUnknownCallers),
            communityReportsEnabled = o.optBoolean("communityReportsEnabled", def.communityReportsEnabled),
            myNumberVisibleInDb = o.optBoolean("myNumberVisibleInDb", def.myNumberVisibleInDb),
            filterBlockedMessages = o.optBoolean("filterBlockedMessages", def.filterBlockedMessages),
            whitelistNumbers = strList("whitelistNumbers", def.whitelistNumbers),
            dndEnabled = o.optBoolean("dndEnabled", def.dndEnabled),
            dndScheduleWindow = o.optString("dndScheduleWindow", def.dndScheduleWindow),
            smsSpamFilter = o.optBoolean("smsSpamFilter", def.smsSpamFilter),
            smsBackupEnabled = o.optBoolean("smsBackupEnabled", def.smsBackupEnabled),
            smsDeliveryReports = o.optBoolean("smsDeliveryReports", def.smsDeliveryReports),
            smsLinkPreview = o.optBoolean("smsLinkPreview", def.smsLinkPreview),
            autoDeleteOtp = o.optBoolean("autoDeleteOtp", def.autoDeleteOtp),
            smsQuickReplyEnabled = o.optBoolean("smsQuickReplyEnabled", def.smsQuickReplyEnabled),
            videoQuality = o.optString("videoQuality", def.videoQuality),
            dataSaverVideo = o.optBoolean("dataSaverVideo", def.dataSaverVideo),
            defaultFrontCamera = o.optBoolean("defaultFrontCamera", def.defaultFrontCamera),
            beautyFilterDefault = o.optBoolean("beautyFilterDefault", def.beautyFilterDefault),
            backgroundBlurDefault = o.optBoolean("backgroundBlurDefault", def.backgroundBlurDefault),
            noiseCancellationDefault = o.optBoolean("noiseCancellationDefault", def.noiseCancellationDefault),
            defaultVoicePresetId = o.optString("defaultVoicePresetId", def.defaultVoicePresetId),
            customVoicePresets = customPresets,
            syncGoogleContacts = o.optBoolean("syncGoogleContacts", def.syncGoogleContacts),
            contactSortOrder = o.optString("contactSortOrder", def.contactSortOrder),
            defaultPhotoSource = o.optString("defaultPhotoSource", def.defaultPhotoSource),
            showSavedByOthers = o.optBoolean("showSavedByOthers", def.showSavedByOthers),
            showWhatsAppButtons = o.optBoolean("showWhatsAppButtons", def.showWhatsAppButtons),
            whatsAppType = o.optString("whatsAppType", def.whatsAppType),
            autoAddCountryCode = o.optBoolean("autoAddCountryCode", def.autoAddCountryCode),
            appLockEnabled = o.optBoolean("appLockEnabled", def.appLockEnabled),
            appLockMethod = o.optString("appLockMethod", def.appLockMethod),
            hideRecentPreviews = o.optBoolean("hideRecentPreviews", def.hideRecentPreviews),
            hideSensitiveCalls = o.optBoolean("hideSensitiveCalls", def.hideSensitiveCalls),
            lowDataUsageMode = o.optBoolean("lowDataUsageMode", def.lowDataUsageMode),
            cacheSizeMb = o.optInt("cacheSizeMb", def.cacheSizeMb),
            accentColorKey = o.optString("accentColorKey", def.accentColorKey),
            iconStyle = o.optString("iconStyle", def.iconStyle),
            fontSizeScale = o.optString("fontSizeScale", def.fontSizeScale),
            callScreenTheme = o.optString("callScreenTheme", def.callScreenTheme),
            animationsEnabled = o.optBoolean("animationsEnabled", def.animationsEnabled),
            languageCode = o.optString("languageCode", def.languageCode),
            cloudBackupEnabled = o.optBoolean("cloudBackupEnabled", def.cloudBackupEnabled),
            autoBackupFrequency = o.optString("autoBackupFrequency", def.autoBackupFrequency),
            lastBackupEpochMillis = o.optLong("lastBackupEpochMillis", def.lastBackupEpochMillis),
        )
    }.getOrDefault(CallixAppSettings())

    private companion object {
        val KEY_SETTINGS_JSON = stringPreferencesKey("callix_app_settings_v1")
    }
}

class ConnectivityMonitor(context: Context) {
    private val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val _isOnline = MutableStateFlow(checkCurrentConnectivity())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _isOnline.value = true
        }

        override fun onLost(network: Network) {
            _isOnline.value = checkCurrentConnectivity()
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            _isOnline.value = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }
    }

    init {
        runCatching {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm?.registerNetworkCallback(request, callback)
        }
    }

    private fun checkCurrentConnectivity(): Boolean {
        return runCatching {
            val active = cm?.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(active) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(true)
    }

    fun release() {
        runCatching { cm?.unregisterNetworkCallback(callback) }
    }
}
