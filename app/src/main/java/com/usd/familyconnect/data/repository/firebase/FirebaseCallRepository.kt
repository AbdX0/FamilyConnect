package com.usd.familyconnect.data.repository.firebase

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import com.usd.familyconnect.data.model.CallRequest
import com.usd.familyconnect.data.model.CallStatus
import com.usd.familyconnect.data.model.IceCandidateModel
import com.usd.familyconnect.data.repository.CallRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date

/**
 * Firestore implementation of [CallRepository] for call signaling.
 */
class FirebaseCallRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : CallRepository {

    private val TAG = "FamilyConnectCall"
    private val callsCollection = firestore.collection("calls")

    override suspend fun createCall(request: CallRequest): Result<String> = runCatching {
        val docRef = callsCollection.document()
        val finalRequest = request.copy(callId = docRef.id)
        docRef.set(finalRequest).await()
        Log.d(TAG, "Call created in Firestore: ${docRef.id}")
        docRef.id
    }

    override fun listenIncomingCalls(userId: String): Flow<List<CallRequest>> = callbackFlow {
        val subscription = callsCollection
            .whereEqualTo("receiverId", userId)
            .whereEqualTo("status", CallStatus.RINGING.name)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val requests = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(CallRequest::class.java)?.copy(callId = doc.id)
                } ?: emptyList()

                trySend(requests)
            }

        awaitClose { subscription.remove() }
    }

    override fun listenToCall(callId: String): Flow<CallRequest?> = 
        callsCollection.document(callId).snapshots().map { snapshot ->
            snapshot.toObject(CallRequest::class.java)?.copy(callId = snapshot.id)
        }

    override suspend fun sendAnswer(callId: String, answer: String): Result<Unit> = runCatching {
        callsCollection.document(callId).update("answer", answer).await()
        Log.d(TAG, "SDP Answer sent for call: $callId")
    }

    override suspend fun sendOffer(callId: String, offer: String): Result<Unit> = runCatching {
        callsCollection.document(callId).update("offer", offer).await()
        Log.d(TAG, "SDP Offer updated for call: $callId")
    }

    override suspend fun sendIceCandidate(callId: String, candidate: IceCandidateModel, isCaller: Boolean): Result<Unit> = runCatching {
        val collectionName = if (isCaller) "callerCandidates" else "receiverCandidates"
        callsCollection.document(callId).collection(collectionName).add(candidate).await()
        Log.d(TAG, "ICE Candidate sent for call: $callId (isCaller=$isCaller)")
    }

    override fun listenIceCandidates(callId: String, isCaller: Boolean): Flow<List<IceCandidateModel>> = callbackFlow {
        val collectionName = if (isCaller) "receiverCandidates" else "callerCandidates"
        val subscription = callsCollection.document(callId).collection(collectionName)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val candidates = snapshot?.documents?.mapNotNull { it.toObject(IceCandidateModel::class.java) } ?: emptyList()
                trySend(candidates)
            }
        awaitClose { subscription.remove() }
    }

    override suspend fun acceptCall(callId: String): Result<Unit> = runCatching {
        callsCollection.document(callId).update(
            "status", CallStatus.ACCEPTED.name,
            "answeredAt", Date()
        ).await()
        Log.d(TAG, "Call accepted: $callId")
    }

    override suspend fun rejectCall(callId: String): Result<Unit> = runCatching {
        callsCollection.document(callId).update(
            "status", CallStatus.REJECTED.name,
            "endedAt", Date()
        ).await()
        Log.d(TAG, "Call rejected: $callId")
    }

    override suspend fun endCall(callId: String): Result<Unit> = runCatching {
        callsCollection.document(callId).update(
            "status", CallStatus.ENDED.name,
            "endedAt", Date()
        ).await()
        Log.d(TAG, "Call ended: $callId")
    }

    override suspend fun cancelCall(callId: String): Result<Unit> = runCatching {
        callsCollection.document(callId).update(
            "status", CallStatus.CANCELLED.name,
            "endedAt", Date()
        ).await()
        Log.d(TAG, "Call cancelled: $callId")
    }

    override suspend fun timeoutCall(callId: String): Result<Unit> = runCatching {
        callsCollection.document(callId).update(
            "status", CallStatus.TIMEOUT.name,
            "endedAt", Date()
        ).await()
        Log.d(TAG, "Call timed out: $callId")
    }

    override suspend fun cleanupCall(callId: String): Result<Unit> = runCatching {
        callsCollection.document(callId).delete().await()
        Log.d(TAG, "Call data cleaned up: $callId")
    }
}
