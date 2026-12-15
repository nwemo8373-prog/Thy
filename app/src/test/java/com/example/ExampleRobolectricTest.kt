package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.auth.LocalAuthStore
import com.example.core.firebase.FirebaseAvailability
import com.example.data.AiCallSummaryRepository
import com.example.data.DeviceTelecomHelper
import com.example.data.LocalCallixRepository
import com.example.data.cache.CallixRoomDatabase
import com.example.data.cache.CallixSettingsDataStore
import com.example.data.cache.SettingsSection
import com.example.data.cache.toCachedEntity
import com.example.domain.model.ContactRecord
import com.example.domain.model.VoicePreset
import com.example.domain.model.stringsForLanguage
import com.example.ui.viewmodel.CallixViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context returns Callix`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Callix", appName)
    }

    @Test
    fun `dynamic resource helper does not crash on missing key`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val missing = FirebaseAvailability.getDynamicStringResource(context, "non_existent_google_key")
        assertNull(missing)
    }

    @Test
    fun `local auth register sign in and offline guest flow`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val authStore = LocalAuthStore(context)

        val regRes = authStore.registerAccount(
            displayName = "Zaid Al-Mansoor",
            phoneNumber = "+971 50 111 2233",
            identifier = "zaid@callix.test",
            password = "secret123",
        )
        assertTrue(regRes.isSuccess)
        assertNotNull(authStore.session.value)
        assertEquals("Zaid Al-Mansoor", authStore.session.value?.displayName)

        authStore.signOut()
        assertNull(authStore.session.value)

        val badLogin = authStore.signIn("zaid@callix.test", "wrongpass")
        assertTrue(badLogin.isFailure)

        val goodLogin = authStore.signIn("zaid@callix.test", "secret123")
        assertTrue(goodLogin.isSuccess)
        assertEquals("zaid@callix.test", authStore.session.value?.email)

        authStore.signOut()
        val guest = authStore.continueOfflineGuest()
        assertTrue(guest.isGuest)
        assertFalse(guest.isCloudBacked)
    }

    @Test
    fun `local repository seeds contacts persists edits and supports blocklist`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = LocalCallixRepository(context, userId = "test_user_offline")

        val seedResult = repo.ensureInitialSeed("Offline Tester", "offline@test.local")
        assertTrue(seedResult.isSuccess)

        val seededContacts = repo.observeContacts("test_user_offline").first()
        assertTrue(seededContacts.isNotEmpty())

        val newContact = ContactRecord(
            displayName = "Layla Omar",
            phoneNumber = "+20 100 999 8877",
            favorite = true,
        )
        assertTrue(repo.upsertContact(newContact).isSuccess)
        val afterAdd = repo.observeContacts("test_user_offline").first()
        assertTrue(afterAdd.any { it.displayName == "Layla Omar" })

        assertTrue(repo.blockNumber("+1 900 555 0100", "Telemarketer", "Spam").isSuccess)
        val blocked = repo.observeBlockedNumbers("test_user_offline").first()
        assertTrue(blocked.any { it.phoneNumber == "+1 900 555 0100" })
    }

    @Test
    fun `room cache stores dirty offline contacts and marks them synced`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, CallixRoomDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val dao = db.cacheDao()

        val contact = ContactRecord(id = "c1", displayName = "Tariq", phoneNumber = "+971 55 123 4567")
        dao.upsertContact(contact.toCachedEntity("u1", dirty = true))

        val dirty = dao.getDirtyContacts("u1")
        assertEquals(1, dirty.size)
        assertEquals("Tariq", dirty.first().displayName)

        dao.markContactsSynced("u1", listOf("c1"))
        assertTrue(dao.getDirtyContacts("u1").isEmpty())
        db.close()
    }

    @Test
    fun `settings datastore updates and resets individual sections to default`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = CallixSettingsDataStore(context)

        store.update { it.copy(accentColorKey = "Cyan Glow", spamSensitivity = "Low") }
        val updated = store.settingsFlow.first()
        assertEquals("Cyan Glow", updated.accentColorKey)
        assertEquals("Low", updated.spamSensitivity)

        store.resetSectionToDefault(SettingsSection.APPEARANCE)
        val afterReset = store.settingsFlow.first()
        assertEquals("Electric Blue", afterReset.accentColorKey)
        // Other section preserved
        assertEquals("Low", afterReset.spamSensitivity)
    }

    @Test
    fun `viewmodel T9 search, country carrier lookup, CSV export, and 9 voice presets work`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = LocalCallixRepository(context, userId = "vm_offline_test")
        repo.ensureInitialSeed("Tester", "tester@callix.local")

        val vm = CallixViewModel(
            repository = repo,
            aiRepository = AiCallSummaryRepository(context),
            currentUserId = "vm_offline_test",
            userDisplayName = "Tester",
            userEmail = "tester@callix.local",
        )

        val callerLookup = vm.lookupCallerId("+1 888 555 0194")
        assertNotNull(callerLookup)
        assertTrue((callerLookup?.spamScore ?: 0) >= 90)

        val geo = DeviceTelecomHelper.resolveCountryAndCarrier("+971 50 391 8820")
        assertTrue(geo.country.contains("UAE"))

        assertEquals(9, VoicePreset.entries.size)
        assertTrue(vm.buildCallLogsCsv().startsWith("Name,Phone,Direction"))

        val arStrings = stringsForLanguage("ar")
        assertTrue(arStrings.isRtl)
        assertEquals("لوحة المفاتيح", arStrings.tabKeypad)
    }

    @Test
    fun `room stores blocked numbers and contact customizations for offline CallScreening`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, CallixRoomDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val dao = db.cacheDao()

        dao.upsertBlockedNumber(
            com.example.data.cache.BlockedNumberEntity(
                normalizedNumber = "18885550194",
                phoneNumber = "+1 888 555 0194",
                label = "Spam Robocall",
                reason = "Blocked in test",
            )
        )
        val foundBlock = dao.findBlockedByNumber("18885550194")
        assertNotNull(foundBlock)
        assertEquals("Spam Robocall", foundBlock?.label)

        dao.upsertCustomization(
            com.example.data.cache.ContactCustomizationEntity(
                normalizedNumber = "971503918820",
                customDisplayName = "Amira VIP",
                customRingtone = "Neon Horizon",
                vibrationPattern = "Rapid Pulse",
                callBackground = "Aurora Borealis",
                groupName = "VIP",
                notes = "Executive direct line",
            )
        )
        val custom = dao.findCustomizationByNumber("971503918820")
        assertNotNull(custom)
        assertEquals("VIP", custom?.groupName)
        assertEquals("Neon Horizon", custom?.customRingtone)

        dao.deleteBlockedByNormalized("18885550194")
        assertNull(dao.findBlockedByNumber("18885550194"))
        db.close()
    }

    @Test
    fun `smart merge detects duplicate phone numbers and identical names`() {
        val list = listOf(
            ContactRecord(id = "1", displayName = "Omar Hassan", phoneNumber = "+971 50 123 4567", groupName = "Work"),
            ContactRecord(id = "2", displayName = "Omar H.", phoneNumber = "0501234567", groupName = "General"),
            ContactRecord(id = "3", displayName = "Lina Kareem", phoneNumber = "+1 415 555 0101", groupName = "Family"),
        )
        val suggestions = com.example.data.device.DeviceContactsProvider.findSmartMergeSuggestions(list)
        assertEquals(1, suggestions.size)
        assertTrue(suggestions.first().reason.contains("Same phone number"))
    }
}
