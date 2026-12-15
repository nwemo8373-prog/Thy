package com.example.data.cache

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.domain.model.CallDirection
import com.example.domain.model.CallLogEntry
import com.example.domain.model.ContactRecord
import com.example.domain.model.SmsMessage
import com.example.domain.model.SmsThread
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "cached_contacts")
data class CachedContactEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val displayName: String,
    val phoneNumber: String,
    val notes: String,
    val favorite: Boolean,
    val blocked: Boolean,
    val customRingtone: String,
    val vibrationPattern: String,
    val callBackground: String,
    val photoUri: String,
    val savedByOthersCsv: String,
    val dirtySync: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "cached_call_logs")
data class CachedCallLogEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val displayName: String,
    val phoneNumber: String,
    val directionName: String,
    val timestampLabel: String,
    val durationSeconds: Int,
    val simSlot: Int,
    val spamScore: Int,
    val callerTag: String,
    val communityReports: Int,
    val photoUri: String,
    val transcriptSample: String,
    val notes: String = "",
    val recorded: Boolean = false,
    val callQuality: String = "HD · 18ms",
    val countryLabel: String = "International",
    val carrierLabel: String = "Callix VoLTE",
    val callVia: String = "SIM 1",
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "cached_sms_threads")
data class CachedSmsThreadEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val senderName: String,
    val phoneNumber: String,
    val lastMessage: String,
    val timeLabel: String,
    val unreadCount: Int,
    val spamFlagged: Boolean,
    val spamScore: Int,
    val messagesJson: String,
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "blocked_numbers")
data class BlockedNumberEntity(
    @PrimaryKey val normalizedNumber: String,
    val phoneNumber: String,
    val label: String,
    val reason: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "contact_customizations")
data class ContactCustomizationEntity(
    @PrimaryKey val normalizedNumber: String,
    val customDisplayName: String,
    val customRingtone: String,
    val vibrationPattern: String,
    val callBackground: String,
    val groupName: String,
    val notes: String,
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Dao
interface CallixCacheDao {
    @Query("SELECT * FROM cached_contacts WHERE userId = :userId ORDER BY displayName COLLATE NOCASE ASC")
    fun observeContacts(userId: String): Flow<List<CachedContactEntity>>

    @Query("SELECT * FROM cached_contacts WHERE userId = :userId AND dirtySync = 1")
    suspend fun getDirtyContacts(userId: String): List<CachedContactEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertContacts(items: List<CachedContactEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertContact(item: CachedContactEntity)

    @Query("DELETE FROM cached_contacts WHERE userId = :userId AND id = :contactId")
    suspend fun deleteContact(userId: String, contactId: String)

    @Query("UPDATE cached_contacts SET dirtySync = 0 WHERE userId = :userId AND id IN (:ids)")
    suspend fun markContactsSynced(userId: String, ids: List<String>)

    @Query("SELECT * FROM cached_call_logs WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observeCallLogs(userId: String): Flow<List<CachedCallLogEntity>>

    @Query("SELECT COUNT(*) FROM cached_call_logs WHERE userId = :userId")
    suspend fun countCallLogs(userId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCallLogs(items: List<CachedCallLogEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCallLog(item: CachedCallLogEntity)

    @Query("DELETE FROM cached_call_logs WHERE userId = :userId AND id = :logId")
    suspend fun deleteCallLog(userId: String, logId: String)

    @Query("DELETE FROM cached_call_logs WHERE userId = :userId AND id IN (:ids)")
    suspend fun deleteCallLogsByIds(userId: String, ids: List<String>)

    @Query("DELETE FROM cached_call_logs WHERE userId = :userId AND createdAtMillis < :cutoffMillis")
    suspend fun deleteCallLogsOlderThan(userId: String, cutoffMillis: Long)

    @Query("SELECT * FROM cached_sms_threads WHERE userId = :userId ORDER BY updatedAtMillis DESC")
    fun observeSmsThreads(userId: String): Flow<List<CachedSmsThreadEntity>>

    @Query("SELECT COUNT(*) FROM cached_sms_threads WHERE userId = :userId")
    suspend fun countSmsThreads(userId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSmsThreads(items: List<CachedSmsThreadEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSmsThread(item: CachedSmsThreadEntity)

    @Query("DELETE FROM cached_sms_threads WHERE userId = :userId AND id = :threadId")
    suspend fun deleteSmsThread(userId: String, threadId: String)

    @Query("DELETE FROM cached_call_logs WHERE userId = :userId")
    suspend fun clearCallLogs(userId: String)

    // Real-device CallScreeningService & Blocklist Room queries
    @Query("SELECT * FROM blocked_numbers ORDER BY createdAtMillis DESC")
    fun observeBlockedEntities(): Flow<List<BlockedNumberEntity>>

    @Query("SELECT * FROM blocked_numbers WHERE normalizedNumber = :normalized LIMIT 1")
    suspend fun findBlockedByNumber(normalized: String): BlockedNumberEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBlockedNumber(item: BlockedNumberEntity)

    @Query("DELETE FROM blocked_numbers WHERE normalizedNumber = :normalized")
    suspend fun deleteBlockedByNormalized(normalized: String)

    // Per-contact customization Room queries
    @Query("SELECT * FROM contact_customizations")
    fun observeContactCustomizations(): Flow<List<ContactCustomizationEntity>>

    @Query("SELECT * FROM contact_customizations WHERE normalizedNumber = :normalized LIMIT 1")
    suspend fun findCustomizationByNumber(normalized: String): ContactCustomizationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomization(item: ContactCustomizationEntity)
}

@Database(
    entities = [
        CachedContactEntity::class,
        CachedCallLogEntity::class,
        CachedSmsThreadEntity::class,
        BlockedNumberEntity::class,
        ContactCustomizationEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class CallixRoomDatabase : RoomDatabase() {
    abstract fun cacheDao(): CallixCacheDao

    companion object {
        @Volatile
        private var instance: CallixRoomDatabase? = null

        fun getInstance(context: Context): CallixRoomDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CallixRoomDatabase::class.java,
                    "callix_offline_cache.db",
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}

fun ContactRecord.toCachedEntity(userId: String, dirty: Boolean = false): CachedContactEntity =
    CachedContactEntity(
        id = id.ifBlank { "c_${phoneNumber.filter { it.isDigit() }}" },
        userId = userId,
        displayName = displayName,
        phoneNumber = phoneNumber,
        notes = notes,
        favorite = favorite,
        blocked = blocked,
        customRingtone = customRingtone,
        vibrationPattern = vibrationPattern,
        callBackground = callBackground,
        photoUri = photoUri,
        savedByOthersCsv = savedByOthers.joinToString("|"),
        dirtySync = dirty,
    )

fun CachedContactEntity.toDomainModel(): ContactRecord = ContactRecord(
    id = id,
    userId = userId,
    displayName = displayName,
    phoneNumber = phoneNumber,
    notes = notes,
    favorite = favorite,
    blocked = blocked,
    customRingtone = customRingtone,
    vibrationPattern = vibrationPattern,
    callBackground = callBackground,
    photoUri = photoUri,
    savedByOthers = savedByOthersCsv.split("|").filter { it.isNotBlank() },
)

fun CallLogEntry.toCachedEntity(userId: String): CachedCallLogEntity = CachedCallLogEntity(
    id = id,
    userId = userId,
    displayName = displayName,
    phoneNumber = phoneNumber,
    directionName = direction.name,
    timestampLabel = timestampLabel,
    durationSeconds = durationSeconds,
    simSlot = simSlot,
    spamScore = spamScore,
    callerTag = callerTag,
    communityReports = communityReports,
    photoUri = photoUri,
    transcriptSample = transcriptSample,
    notes = notes,
    recorded = recorded,
    callQuality = callQuality,
    countryLabel = countryLabel,
    carrierLabel = carrierLabel,
    callVia = callVia,
    createdAtMillis = createdAtMillis,
)

fun CachedCallLogEntity.toDomainModel(): CallLogEntry = CallLogEntry(
    id = id,
    displayName = displayName,
    phoneNumber = phoneNumber,
    direction = runCatching { CallDirection.valueOf(directionName) }.getOrDefault(CallDirection.INCOMING),
    timestampLabel = timestampLabel,
    durationSeconds = durationSeconds,
    simSlot = simSlot,
    spamScore = spamScore,
    callerTag = callerTag,
    communityReports = communityReports,
    photoUri = photoUri,
    transcriptSample = transcriptSample,
    notes = notes,
    recorded = recorded,
    callQuality = callQuality,
    countryLabel = countryLabel,
    carrierLabel = carrierLabel,
    callVia = callVia,
    createdAtMillis = createdAtMillis,
)

fun SmsThread.toCachedEntity(userId: String, updatedAtMillis: Long = System.currentTimeMillis()): CachedSmsThreadEntity {
    val arr = JSONArray()
    messages.forEach { msg ->
        arr.put(
            JSONObject().apply {
                put("id", msg.id)
                put("text", msg.text)
                put("timeLabel", msg.timeLabel)
                put("fromMe", msg.fromMe)
            }
        )
    }
    return CachedSmsThreadEntity(
        id = id,
        userId = userId,
        senderName = senderName,
        phoneNumber = phoneNumber,
        lastMessage = lastMessage,
        timeLabel = timeLabel,
        unreadCount = unreadCount,
        spamFlagged = spamFlagged,
        spamScore = spamScore,
        messagesJson = arr.toString(),
        updatedAtMillis = updatedAtMillis,
    )
}

fun CachedSmsThreadEntity.toDomainModel(): SmsThread {
    val msgs = runCatching {
        val arr = JSONArray(messagesJson)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    SmsMessage(
                        id = o.getString("id"),
                        text = o.getString("text"),
                        timeLabel = o.optString("timeLabel", ""),
                        fromMe = o.optBoolean("fromMe", false),
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
    return SmsThread(
        id = id,
        senderName = senderName,
        phoneNumber = phoneNumber,
        lastMessage = lastMessage,
        timeLabel = timeLabel,
        unreadCount = unreadCount,
        spamFlagged = spamFlagged,
        spamScore = spamScore,
        messages = msgs,
    )
}
