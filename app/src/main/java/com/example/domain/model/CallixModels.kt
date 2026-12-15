package com.example.domain.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Callix Member",
    val phoneNumber: String = "+1 415 890 4421",
    val email: String = "",
    val subscriptionTier: String = "free",
    val languageCode: String = "en",
    val blockUnknownCallers: Boolean = false,
    val silenceSpam: Boolean = true,
    val callerIdEnabled: Boolean = true,
    val callRecordingConsent: Boolean = false,
    val profileViewsCount: Long = 12L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ContactRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val phoneNumber: String = "",
    val notes: String = "",
    val favorite: Boolean = false,
    val blocked: Boolean = false,
    val customRingtone: String = "Callix Pulse",
    val vibrationPattern: String = "Heartbeat",
    val callBackground: String = "Midnight Blue",
    val photoUri: String = "",
    val savedByOthers: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BlockedNumber(
    @DocumentId val id: String = "",
    val userId: String = "",
    val phoneNumber: String = "",
    val label: String = "",
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CallReminder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val contactName: String = "",
    val phoneNumber: String = "",
    val scheduledAtMillis: Long = 0L,
    val note: String = "",
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AiCallSummary(
    @DocumentId val id: String = "",
    val userId: String = "",
    val contactName: String = "",
    val phoneNumber: String = "",
    val transcriptSnippet: String = "",
    val summaryText: String = "",
    val actionItems: List<String> = emptyList(),
    val sentiment: String = "Neutral",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SpamReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val phoneNumber: String = "",
    val reportedName: String = "",
    val category: String = "telemarketer",
    val spamScore: Long = 80L,
    val comment: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class CallDirection {
    INCOMING,
    OUTGOING,
    MISSED,
    SPAM_BLOCKED,
}

data class CallLogEntry(
    val id: String,
    val displayName: String,
    val phoneNumber: String,
    val direction: CallDirection,
    val timestampLabel: String,
    val durationSeconds: Int,
    val simSlot: Int = 1,
    val spamScore: Int = 0,
    val callerTag: String = "",
    val communityReports: Int = 0,
    val photoUri: String = "",
    val transcriptSample: String = "",
)

data class SmsMessage(
    val id: String,
    val text: String,
    val timeLabel: String,
    val fromMe: Boolean,
)

data class SmsThread(
    val id: String,
    val senderName: String,
    val phoneNumber: String,
    val lastMessage: String,
    val timeLabel: String,
    val unreadCount: Int,
    val spamFlagged: Boolean,
    val spamScore: Int = 0,
    val messages: List<SmsMessage>,
)

data class CallerIdLookupResult(
    val phoneNumber: String,
    val bestKnownName: String,
    val spamScore: Int,
    val communityReports: Int,
    val category: String,
    val verifiedBusiness: Boolean,
    val savedByOthersTags: List<String>,
)

enum class VoicePreset(
    val id: String,
    val titleEn: String,
    val titleAr: String,
    val pitchFactor: Float,
    val echoAmount: Float,
    val robotize: Boolean = false,
) {
    NORMAL("normal", "Natural", "طبيعي", 1.0f, 0f, false),
    DEEP("deep", "Deep", "عميق", 0.72f, 0.1f, false),
    KID("kid", "Kid", "طفل", 1.48f, 0f, false),
    ROBOT("robot", "Robot", "روبوت", 0.92f, 0.2f, true),
    WOMAN("woman", "Woman", "امرأة", 1.28f, 0f, false),
    MAN("man", "Man", "رجل", 0.82f, 0f, false),
    ECHO("echo", "Echo", "صدى", 1.0f, 0.65f, false),
}

enum class CallBackgroundStyle(val title: String, val gradientHexStart: Long, val gradientHexEnd: Long) {
    MIDNIGHT_BLUE("Midnight Blue", 0xFF00142D, 0xFF000000),
    AURORA("Aurora Cyan", 0xFF022B3A, 0xFF071330),
    CRIMSON_GLASS("Crimson Velvet", 0xFF2D0712, 0xFF000000),
    ROYAL_VIOLET("Royal Violet", 0xFF1F0A38, 0xFF000000),
    PURE_OBSIDIAN("Pure Obsidian", 0xFF141418, 0xFF000000),
}

data class SimSlot(
    val slotIndex: Int,
    val label: String,
    val carrier: String,
    val number: String,
)

data class ProfileVisitor(
    val id: String,
    val viewerName: String,
    val location: String,
    val timeAgo: String,
    val tagHint: String,
)

enum class SubscriptionPlan(val tierId: String, val title: String, val priceLabel: String, val badge: String?) {
    FREE("free", "Callix Free", "$0 / mo", null),
    MONTHLY("monthly", "Callix Pro Monthly", "$4.99 / mo", "Flexible"),
    YEARLY("yearly", "Callix Pro Yearly", "$34.99 / yr", "Save 42%"),
}

data class ActiveCallSession(
    val contactName: String,
    val phoneNumber: String,
    val photoUri: String = "",
    val callerTag: String = "",
    val spamScore: Int = 0,
    val isVideoCall: Boolean = false,
    val isIncomingRinging: Boolean = false,
    val callBackground: CallBackgroundStyle = CallBackgroundStyle.MIDNIGHT_BLUE,
    val customRingtone: String = "Callix Pulse",
    val vibrationPattern: String = "Heartbeat",
    val simSlot: Int = 1,
    val muted: Boolean = false,
    val speakerOn: Boolean = false,
    val frontCamera: Boolean = true,
    val screenSharing: Boolean = false,
    val pipMode: Boolean = false,
    val recording: Boolean = false,
    val voicePreset: VoicePreset = VoicePreset.NORMAL,
    val pitchSlider: Float = 1.0f,
    val elapsedSeconds: Int = 0,
)

enum class CallixTab(val route: String) {
    FAVORITES("favorites"),
    RECENTS("recents"),
    CONTACTS("contacts"),
    KEYPAD("keypad"),
    MESSAGES("messages"),
}

enum class AppLanguage(val code: String, val label: String) {
    ENGLISH("en", "English"),
    ARABIC("ar", "العربية (RTL)"),
}
