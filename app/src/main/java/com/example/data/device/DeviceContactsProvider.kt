package com.example.data.device

import android.Manifest
import android.content.ContentProviderOperation
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.data.cache.ContactCustomizationEntity
import com.example.domain.model.ContactRecord
import com.example.domain.model.DuplicateMergeSuggestion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object DeviceContactsProvider {

    fun hasReadPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    fun hasWritePermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CONTACTS) == PackageManager.PERMISSION_GRANTED

    suspend fun loadDeviceContacts(
        context: Context,
        userId: String,
        customizations: Map<String, ContactCustomizationEntity> = emptyMap(),
    ): List<ContactRecord> = withContext(Dispatchers.IO) {
        if (!hasReadPermission(context)) return@withContext emptyList()

        val resolver = context.contentResolver
        val groupTitles = loadGroupTitles(context)
        val contactGroupMap = loadContactGroupMembership(context, groupTitles)
        val notesMap = loadContactNotes(context)

        val resultMap = LinkedHashMap<String, ContactRecord>()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.PHOTO_URI,
            ContactsContract.CommonDataKinds.Phone.STARRED,
        )

        runCatching {
            resolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} COLLATE NOCASE ASC",
            )?.use { cursor ->
                val idxContactId = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val idxName = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
                val idxNumber = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val idxPhoto = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_URI)
                val idxStarred = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.STARRED)

                while (cursor.moveToNext()) {
                    val rawContactId = if (idxContactId >= 0) cursor.getString(idxContactId).orEmpty() else ""
                    val rawName = if (idxName >= 0) cursor.getString(idxName).orEmpty() else ""
                    val rawPhone = if (idxNumber >= 0) cursor.getString(idxNumber).orEmpty().trim() else ""
                    if (rawPhone.isBlank()) continue

                    val norm = rawPhone.filter { it.isDigit() }
                    val key = "${rawContactId}_$norm"
                    if (resultMap.containsKey(key)) continue

                    val custom = customizations[norm]
                    val starred = if (idxStarred >= 0) cursor.getInt(idxStarred) == 1 else false
                    val photoUri = if (idxPhoto >= 0) cursor.getString(idxPhoto).orEmpty() else ""
                    val group = custom?.groupName?.takeIf { it.isNotBlank() }
                        ?: contactGroupMap[rawContactId]
                        ?: if (starred) "VIP" else "General"
                    val note = custom?.notes?.takeIf { it.isNotBlank() }
                        ?: notesMap[rawContactId].orEmpty()

                    resultMap[key] = ContactRecord(
                        id = "dev_$key",
                        userId = userId,
                        displayName = custom?.customDisplayName?.takeIf { it.isNotBlank() }
                            ?: rawName.ifBlank { rawPhone },
                        phoneNumber = rawPhone,
                        notes = note,
                        favorite = starred,
                        blocked = false,
                        customRingtone = custom?.customRingtone ?: "Callix Pulse",
                        vibrationPattern = custom?.vibrationPattern ?: "Heartbeat",
                        callBackground = custom?.callBackground ?: "Midnight Blue",
                        photoUri = photoUri,
                        groupName = group,
                        sourceContactId = rawContactId.ifBlank { null },
                        savedByOthers = emptyList(),
                    )
                }
            }
        }.onFailure {
            Log.w("DeviceContacts", "Failed querying device contacts: ${it.message}")
        }

        resultMap.values.toList()
    }

    suspend fun insertDeviceContact(
        context: Context,
        displayName: String,
        phoneNumber: String,
        notes: String = "",
    ): Boolean = withContext(Dispatchers.IO) {
        if (!hasWritePermission(context)) return@withContext false
        val ops = ArrayList<ContentProviderOperation>().apply {
            add(
                ContentProviderOperation.newInsert(ContactsContract.RawContacts.CONTENT_URI)
                    .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                    .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
                    .build()
            )
            add(
                ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                    .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, displayName)
                    .build()
            )
            add(
                ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                    .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, phoneNumber)
                    .withValue(ContactsContract.CommonDataKinds.Phone.TYPE, ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE)
                    .build()
            )
            if (notes.isNotBlank()) {
                add(
                    ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                        .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                        .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE)
                        .withValue(ContactsContract.CommonDataKinds.Note.NOTE, notes)
                        .build()
                )
            }
        }
        runCatching {
            context.contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)
            true
        }.getOrElse {
            Log.w("DeviceContacts", "Insert contact failed: ${it.message}")
            false
        }
    }

    suspend fun setDeviceContactFavorite(
        context: Context,
        sourceContactId: String,
        favorite: Boolean,
    ): Boolean = withContext(Dispatchers.IO) {
        if (!hasWritePermission(context)) return@withContext false
        val idLong = sourceContactId.toLongOrNull() ?: return@withContext false
        val values = ContentValues().apply {
            put(ContactsContract.Contacts.STARRED, if (favorite) 1 else 0)
        }
        val uri = ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, idLong)
        runCatching {
            context.contentResolver.update(uri, values, null, null) > 0
        }.getOrDefault(false)
    }

    suspend fun deleteDeviceContact(
        context: Context,
        sourceContactId: String,
    ): Boolean = withContext(Dispatchers.IO) {
        if (!hasWritePermission(context)) return@withContext false
        val idLong = sourceContactId.toLongOrNull() ?: return@withContext false
        val uri = ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, idLong)
        runCatching {
            context.contentResolver.delete(uri, null, null) > 0
        }.getOrDefault(false)
    }

    fun findSmartMergeSuggestions(contacts: List<ContactRecord>): List<DuplicateMergeSuggestion> {
        if (contacts.size < 2) return emptyList()
        val suggestions = mutableListOf<DuplicateMergeSuggestion>()
        val seenPairs = HashSet<String>()

        for (i in contacts.indices) {
            for (j in i + 1 until contacts.size) {
                val a = contacts[i]
                val b = contacts[j]
                val digitsA = a.phoneNumber.filter { it.isDigit() }.takeLast(9)
                val digitsB = b.phoneNumber.filter { it.isDigit() }.takeLast(9)
                val nameA = a.displayName.trim().lowercase()
                val nameB = b.displayName.trim().lowercase()

                val reason = when {
                    digitsA.length >= 7 && digitsA == digitsB -> "Same phone number (${a.phoneNumber})"
                    nameA.isNotBlank() && nameA == nameB -> "Identical name (${a.displayName})"
                    else -> null
                } ?: continue

                val pairKey = listOf(a.id, b.id).sorted().joinToString("::")
                if (seenPairs.add(pairKey)) {
                    suggestions.add(
                        DuplicateMergeSuggestion(
                            id = "merge_$pairKey",
                            primary = a,
                            duplicate = b,
                            reason = reason,
                        )
                    )
                }
            }
        }
        return suggestions
    }

    private fun loadGroupTitles(context: Context): Map<String, String> {
        val map = HashMap<String, String>()
        runCatching {
            context.contentResolver.query(
                ContactsContract.Groups.CONTENT_URI,
                arrayOf(ContactsContract.Groups._ID, ContactsContract.Groups.TITLE),
                "${ContactsContract.Groups.DELETED} = 0",
                null,
                null,
            )?.use { c ->
                val idIdx = c.getColumnIndex(ContactsContract.Groups._ID)
                val titleIdx = c.getColumnIndex(ContactsContract.Groups.TITLE)
                while (c.moveToNext()) {
                    val id = if (idIdx >= 0) c.getString(idIdx).orEmpty() else ""
                    val title = if (titleIdx >= 0) c.getString(titleIdx).orEmpty() else ""
                    if (id.isNotBlank() && title.isNotBlank()) map[id] = title
                }
            }
        }
        return map
    }

    private fun loadContactGroupMembership(context: Context, titles: Map<String, String>): Map<String, String> {
        val result = HashMap<String, String>()
        runCatching {
            context.contentResolver.query(
                ContactsContract.Data.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.GroupMembership.CONTACT_ID,
                    ContactsContract.CommonDataKinds.GroupMembership.GROUP_ROW_ID,
                ),
                "${ContactsContract.Data.MIMETYPE} = ?",
                arrayOf(ContactsContract.CommonDataKinds.GroupMembership.CONTENT_ITEM_TYPE),
                null,
            )?.use { c ->
                val contactIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.GroupMembership.CONTACT_ID)
                val groupIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.GroupMembership.GROUP_ROW_ID)
                while (c.moveToNext()) {
                    val contactId = if (contactIdx >= 0) c.getString(contactIdx).orEmpty() else ""
                    val groupId = if (groupIdx >= 0) c.getString(groupIdx).orEmpty() else ""
                    val title = titles[groupId]
                    if (contactId.isNotBlank() && !title.isNullOrBlank() && !result.containsKey(contactId)) {
                        result[contactId] = title
                    }
                }
            }
        }
        return result
    }

    private fun loadContactNotes(context: Context): Map<String, String> {
        val result = HashMap<String, String>()
        runCatching {
            context.contentResolver.query(
                ContactsContract.Data.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Note.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Note.NOTE,
                ),
                "${ContactsContract.Data.MIMETYPE} = ?",
                arrayOf(ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE),
                null,
            )?.use { c ->
                val contactIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Note.CONTACT_ID)
                val noteIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Note.NOTE)
                while (c.moveToNext()) {
                    val contactId = if (contactIdx >= 0) c.getString(contactIdx).orEmpty() else ""
                    val note = if (noteIdx >= 0) c.getString(noteIdx).orEmpty() else ""
                    if (contactId.isNotBlank() && note.isNotBlank()) result[contactId] = note
                }
            }
        }
        return result
    }
}
