package com.example.core.firebase

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp

object FirebaseAvailability {
    private const val TAG = "FirebaseAvailability"

    /**
     * Safely checks whether Firebase has been initialized (e.g., via google-services.json).
     * Never throws when google-services.json is absent on GitHub or CI builds.
     */
    fun isFirebaseAvailable(context: Context): Boolean {
        val appContext = context.applicationContext ?: context
        if (FirebaseApp.getApps(appContext).isNotEmpty()) {
            return true
        }
        return try {
            FirebaseApp.initializeApp(appContext) != null &&
                FirebaseApp.getApps(appContext).isNotEmpty()
        } catch (e: Exception) {
            Log.w(TAG, "Firebase is not configured in this build: ${e.message}")
            false
        }
    }

    /**
     * Dynamically resolves a string resource by name so resources generated from
     * google-services.json (like default_web_client_id) are never hard-referenced
     * at compile time.
     */
    fun getDynamicStringResource(context: Context, resourceName: String): String? {
        return try {
            val resId = context.resources.getIdentifier(resourceName, "string", context.packageName)
            if (resId == 0) null else context.getString(resId).takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    fun getGoogleWebClientId(context: Context): String? =
        getDynamicStringResource(context, "default_web_client_id")

    fun getFirestoreDatabaseId(context: Context): String =
        getDynamicStringResource(context, "firestore_database_id") ?: "(default)"
}
