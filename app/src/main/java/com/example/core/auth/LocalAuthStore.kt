package com.example.core.auth

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID

sealed interface CallixSession {
    val uid: String
    val displayName: String
    val email: String
    val phoneNumber: String
    val isCloudBacked: Boolean

    data class FirebaseCloud(
        override val uid: String,
        override val displayName: String,
        override val email: String,
        override val phoneNumber: String = "+1 415 890 4421",
    ) : CallixSession {
        override val isCloudBacked: Boolean = true
    }

    data class LocalOffline(
        override val uid: String,
        override val displayName: String,
        override val email: String,
        override val phoneNumber: String,
        val isGuest: Boolean = false,
    ) : CallixSession {
        override val isCloudBacked: Boolean = false
    }
}

data class LocalAccountRecord(
    val uid: String,
    val displayName: String,
    val phoneNumber: String,
    val identifier: String,
    val saltBase64: String,
    val passwordHashBase64: String,
)

class LocalAuthStore(context: Context) {
    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    private val _session = MutableStateFlow(loadActiveSession())
    val session: StateFlow<CallixSession.LocalOffline?> = _session.asStateFlow()

    fun registerAccount(
        displayName: String,
        phoneNumber: String,
        identifier: String,
        password: String,
    ): Result<CallixSession.LocalOffline> {
        val cleanName = displayName.trim().take(60)
        val cleanPhone = phoneNumber.trim().ifBlank { "+1 415 890 4421" }.take(30)
        val cleanId = identifier.trim().lowercase().take(120)

        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Please enter your full name (at least 2 characters)."))
        }
        if (cleanId.length < 3) {
            return Result.failure(IllegalArgumentException("Please enter a valid email or username."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        }

        val existingAccounts = loadAccounts()
        if (existingAccounts.any { it.identifier.equals(cleanId, ignoreCase = true) }) {
            return Result.failure(IllegalArgumentException("An account with this email/username already exists. Please sign in."))
        }

        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hashB64 = hashPassword(password, salt)
        val newUid = "local_${UUID.randomUUID().toString().replace("-", "").take(16)}"

        val record = LocalAccountRecord(
            uid = newUid,
            displayName = cleanName,
            phoneNumber = cleanPhone,
            identifier = cleanId,
            saltBase64 = saltB64,
            passwordHashBase64 = hashB64,
        )
        saveAccounts(existingAccounts + record)

        val session = CallixSession.LocalOffline(
            uid = newUid,
            displayName = cleanName,
            email = cleanId,
            phoneNumber = cleanPhone,
            isGuest = false,
        )
        persistActiveSession(session)
        _session.value = session
        return Result.success(session)
    }

    fun signIn(
        identifier: String,
        password: String,
    ): Result<CallixSession.LocalOffline> {
        val cleanId = identifier.trim().lowercase()
        if (cleanId.isBlank() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter your email/username and password."))
        }
        val account = loadAccounts().firstOrNull { it.identifier.equals(cleanId, ignoreCase = true) }
            ?: return Result.failure(IllegalArgumentException("Account not found. Create an account or continue offline."))

        val salt = Base64.decode(account.saltBase64, Base64.NO_WRAP)
        val candidateHash = hashPassword(password, salt)
        if (!MessageDigest.isEqual(candidateHash.toByteArray(), account.passwordHashBase64.toByteArray())) {
            return Result.failure(IllegalArgumentException("Incorrect password."))
        }

        val session = CallixSession.LocalOffline(
            uid = account.uid,
            displayName = account.displayName,
            email = account.identifier,
            phoneNumber = account.phoneNumber,
            isGuest = false,
        )
        persistActiveSession(session)
        _session.value = session
        return Result.success(session)
    }

    fun continueOfflineGuest(): CallixSession.LocalOffline {
        val session = CallixSession.LocalOffline(
            uid = "local_offline_guest",
            displayName = "Callix Offline User",
            email = "offline@callix.local",
            phoneNumber = "+1 415 890 4421",
            isGuest = true,
        )
        persistActiveSession(session)
        _session.value = session
        return session
    }

    fun signOut() {
        prefs.edit().remove(KEY_ACTIVE_SESSION).apply()
        _session.value = null
    }

    private fun hashPassword(password: String, salt: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        val hashed = digest.digest(password.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(hashed, Base64.NO_WRAP)
    }

    private fun loadAccounts(): List<LocalAccountRecord> {
        val raw = prefs.getString(KEY_ACCOUNTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        LocalAccountRecord(
                            uid = obj.getString("uid"),
                            displayName = obj.getString("displayName"),
                            phoneNumber = obj.optString("phoneNumber", "+1 415 890 4421"),
                            identifier = obj.getString("identifier"),
                            saltBase64 = obj.getString("saltBase64"),
                            passwordHashBase64 = obj.getString("passwordHashBase64"),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveAccounts(accounts: List<LocalAccountRecord>) {
        val arr = JSONArray()
        accounts.forEach { acc ->
            arr.put(
                JSONObject().apply {
                    put("uid", acc.uid)
                    put("displayName", acc.displayName)
                    put("phoneNumber", acc.phoneNumber)
                    put("identifier", acc.identifier)
                    put("saltBase64", acc.saltBase64)
                    put("passwordHashBase64", acc.passwordHashBase64)
                }
            )
        }
        prefs.edit().putString(KEY_ACCOUNTS, arr.toString()).apply()
    }

    private fun loadActiveSession(): CallixSession.LocalOffline? {
        val raw = prefs.getString(KEY_ACTIVE_SESSION, null) ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            CallixSession.LocalOffline(
                uid = obj.getString("uid"),
                displayName = obj.getString("displayName"),
                email = obj.optString("email", ""),
                phoneNumber = obj.optString("phoneNumber", "+1 415 890 4421"),
                isGuest = obj.optBoolean("isGuest", false),
            )
        }.getOrNull()
    }

    private fun persistActiveSession(session: CallixSession.LocalOffline) {
        val obj = JSONObject().apply {
            put("uid", session.uid)
            put("displayName", session.displayName)
            put("email", session.email)
            put("phoneNumber", session.phoneNumber)
            put("isGuest", session.isGuest)
        }
        prefs.edit().putString(KEY_ACTIVE_SESSION, obj.toString()).apply()
    }

    private companion object {
        const val PREFS_NAME = "callix_local_auth"
        const val KEY_ACCOUNTS = "accounts_json"
        const val KEY_ACTIVE_SESSION = "active_session_json"
    }
}
