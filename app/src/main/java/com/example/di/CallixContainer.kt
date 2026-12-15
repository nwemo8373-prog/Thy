package com.example.di

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.core.auth.CallixSession
import com.example.core.firebase.FirebaseAvailability
import com.example.data.AiCallSummaryRepository
import com.example.data.CallixFirestoreRepository
import com.example.data.CallixRepository
import com.example.data.LocalCallixRepository
import com.example.data.cache.CallixCacheDao
import com.example.data.cache.CallixRoomDatabase
import com.example.data.cache.CallixSettingsDataStore
import com.example.data.cache.ConnectivityMonitor
import com.example.data.device.CallRecordingHelper
import com.example.data.network.CallerIdLookupRepository
import com.example.data.network.WebRtcSignalingRepository
import com.example.ui.viewmodel.CallixViewModel
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Lightweight constructor-injection dependency container wiring Room, DataStore,
 * Telecom helpers, Retrofit Caller ID, WebRTC signaling, AI repository, and CallixViewModel.
 */
class CallixContainer(context: Context) {
    val appContext: Context = context.applicationContext

    val database: CallixRoomDatabase by lazy { CallixRoomDatabase.getInstance(appContext) }
    val cacheDao: CallixCacheDao by lazy { database.cacheDao() }
    val settingsStore: CallixSettingsDataStore by lazy { CallixSettingsDataStore(appContext) }
    val connectivityMonitor: ConnectivityMonitor by lazy { ConnectivityMonitor(appContext) }
    val aiRepository: AiCallSummaryRepository by lazy { AiCallSummaryRepository(appContext) }
    val callerIdApiRepository: CallerIdLookupRepository by lazy { CallerIdLookupRepository() }
    val webRtcSignalingRepository: WebRtcSignalingRepository by lazy { WebRtcSignalingRepository(appContext) }
    val callRecordingHelper: CallRecordingHelper by lazy { CallRecordingHelper(appContext) }

    fun createRepository(session: CallixSession): CallixRepository {
        return if (session.isCloudBacked && FirebaseAvailability.isFirebaseAvailable(appContext)) {
            val databaseId = FirebaseAvailability.getFirestoreDatabaseId(appContext)
            val db = FirebaseFirestore.getInstance(databaseId)
            CallixFirestoreRepository(db)
        } else {
            LocalCallixRepository(
                context = appContext,
                userId = session.uid,
                defaultPhoneNumber = session.phoneNumber,
            )
        }
    }

    fun viewModelFactory(session: CallixSession): ViewModelProvider.Factory =
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return CallixViewModel(
                    repository = createRepository(session),
                    aiRepository = aiRepository,
                    cacheDao = cacheDao,
                    settingsStore = settingsStore,
                    connectivityMonitor = connectivityMonitor,
                    appContext = appContext,
                    callerIdApiRepository = callerIdApiRepository,
                    webRtcSignalingRepository = webRtcSignalingRepository,
                    callRecordingHelper = callRecordingHelper,
                    currentUserId = session.uid,
                    userDisplayName = session.displayName,
                    userEmail = session.email,
                ) as T
            }
        }
}
