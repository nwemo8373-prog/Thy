package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.auth.LocalAuthStore
import com.example.core.firebase.FirebaseAvailability
import com.example.data.AiCallSummaryRepository
import com.example.data.LocalCallixRepository
import com.example.domain.model.ContactRecord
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
    fun `viewmodel T9 search caller id and Arabic RTL localization work offline`() = runTest {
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

        val arStrings = stringsForLanguage("ar")
        assertTrue(arStrings.isRtl)
        assertEquals("لوحة المفاتيح", arStrings.tabKeypad)
    }
}
