package com.usd.familyconnect.data.repository.firebase

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.usd.familyconnect.data.model.Presence
import com.usd.familyconnect.data.repository.PresenceRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Date

/**
 * Firestore implementation of [PresenceRepository].
 */
class FirebasePresenceRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : PresenceRepository {

    private val presenceCollection = firestore.collection("presence")

    override suspend fun setOnline(userId: String): Result<Unit> = runCatching {
        val updates = mapOf(
            "userId" to userId,
            "isOnline" to true,
            "lastSeen" to Date(),
            "updatedAt" to Date()
        )
        presenceCollection.document(userId).set(updates, SetOptions.merge()).await()
    }

    override suspend fun setOffline(userId: String): Result<Unit> = runCatching {
        val updates = mapOf(
            "isOnline" to false,
            "lastSeen" to Date(),
            "updatedAt" to Date()
        )
        presenceCollection.document(userId).set(updates, SetOptions.merge()).await()
    }

    override suspend fun updateDeviceToken(userId: String, token: String): Result<Unit> = runCatching {
        val updates = mapOf(
            "deviceToken" to token,
            "updatedAt" to Date()
        )
        presenceCollection.document(userId).set(updates, SetOptions.merge()).await()
    }

    override suspend fun updateCallingStatus(userId: String, callId: String): Result<Unit> = runCatching {
        val updates = mapOf(
            "isCalling" to true,
            "currentCallId" to callId,
            "updatedAt" to Date()
        )
        presenceCollection.document(userId).set(updates, SetOptions.merge()).await()
    }

    override suspend fun clearCallingStatus(userId: String): Result<Unit> = runCatching {
        val updates = mapOf(
            "isCalling" to false,
            "currentCallId" to null,
            "updatedAt" to Date()
        )
        presenceCollection.document(userId).set(updates, SetOptions.merge()).await()
    }

    override fun observePresence(userId: String): Flow<Presence?> = callbackFlow {
        val subscription = presenceCollection.document(userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(snapshot?.toObject(Presence::class.java))
            }
        awaitClose { subscription.remove() }
    }

    override fun observeAllPresence(): Flow<List<Presence>> = callbackFlow {
        val subscription = presenceCollection
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val presences = snapshot?.documents?.mapNotNull { it.toObject(Presence::class.java) } ?: emptyList()
                trySend(presences)
            }
        awaitClose { subscription.remove() }
    }
}
