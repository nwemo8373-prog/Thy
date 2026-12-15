package com.example.data.network

import android.content.Context
import android.util.Log
import com.example.core.firebase.FirebaseAvailability
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await

data class WebRtcSignalRoomState(
    val roomId: String = "",
    val callerUid: String = "",
    val calleeNumber: String = "",
    val sdpOffer: String = "",
    val sdpAnswer: String = "",
    val status: String = "idle", // idle, offering, connected, ended
    val iceCandidatesCount: Int = 0,
)

class WebRtcSignalingRepository(private val context: Context) {

    private fun firestoreOrNull(): FirebaseFirestore? {
        if (!FirebaseAvailability.isFirebaseAvailable(context)) return null
        return runCatching {
            val dbId = FirebaseAvailability.getFirestoreDatabaseId(context)
            FirebaseFirestore.getInstance(dbId)
        }.getOrNull()
    }

    suspend fun createOrJoinRoom(
        roomId: String,
        callerUid: String,
        calleeNumber: String,
        sdpOfferStub: String,
    ): Result<Unit> {
        val db = firestoreOrNull() ?: return Result.success(Unit)
        return runCatching {
            val payload = hashMapOf(
                "roomId" to roomId,
                "callerUid" to callerUid,
                "calleeNumber" to calleeNumber,
                "sdpOffer" to sdpOfferStub,
                "status" to "offering",
                "updatedAt" to System.currentTimeMillis(),
            )
            db.collection("webrtc_rooms")
                .document(roomId)
                .set(payload, SetOptions.merge())
                .await()
            Unit
        }.onFailure {
            Log.w("WebRtcSignaling", "Room publish skipped: ${it.message}")
        }
    }

    suspend fun publishAnswerAndIce(
        roomId: String,
        sdpAnswer: String,
        iceCandidate: String,
    ) {
        val db = firestoreOrNull() ?: return
        runCatching {
            val roomRef = db.collection("webrtc_rooms").document(roomId)
            roomRef.set(
                mapOf(
                    "sdpAnswer" to sdpAnswer,
                    "status" to "connected",
                    "updatedAt" to System.currentTimeMillis(),
                ),
                SetOptions.merge(),
            ).await()
            roomRef.collection("ice_candidates")
                .add(mapOf("candidate" to iceCandidate, "ts" to System.currentTimeMillis()))
                .await()
        }
    }

    suspend fun endRoom(roomId: String) {
        val db = firestoreOrNull() ?: return
        runCatching {
            db.collection("webrtc_rooms")
                .document(roomId)
                .set(mapOf("status" to "ended", "updatedAt" to System.currentTimeMillis()), SetOptions.merge())
                .await()
        }
    }

    fun observeRoom(roomId: String): Flow<WebRtcSignalRoomState> {
        val db = firestoreOrNull() ?: return flowOf(WebRtcSignalRoomState(roomId = roomId, status = "local_p2p"))
        return callbackFlow {
            val listener = db.collection("webrtc_rooms")
                .document(roomId)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        trySend(WebRtcSignalRoomState(roomId = roomId, status = "offline_fallback"))
                        return@addSnapshotListener
                    }
                    if (snap != null && snap.exists()) {
                        trySend(
                            WebRtcSignalRoomState(
                                roomId = roomId,
                                callerUid = snap.getString("callerUid").orEmpty(),
                                calleeNumber = snap.getString("calleeNumber").orEmpty(),
                                sdpOffer = snap.getString("sdpOffer").orEmpty(),
                                sdpAnswer = snap.getString("sdpAnswer").orEmpty(),
                                status = snap.getString("status").orEmpty(),
                            )
                        )
                    }
                }
            awaitClose { listener.remove() }
        }
    }
}
