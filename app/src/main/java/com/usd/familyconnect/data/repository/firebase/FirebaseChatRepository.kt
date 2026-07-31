package com.usd.familyconnect.data.repository.firebase

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import com.usd.familyconnect.data.model.ChatMessage
import com.usd.familyconnect.data.repository.ChatRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.tasks.await

class FirebaseChatRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : ChatRepository {

    private val TAG = "FamilyConnectFamily"
    private val chatCollection = firestore.collection("chats")

    override fun getMessages(myUid: String, otherUid: String): Flow<List<ChatMessage>> {
        val chatId = getChatId(myUid, otherUid)
        return chatCollection.document(chatId).collection("messages")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { it.toObject(ChatMessage::class.java)?.copy(id = it.id) }
            }
            .onStart {
                migrateChatIfNecessary(chatId, listOf(myUid, otherUid))
            }
    }

    override suspend fun sendMessage(message: ChatMessage): Result<Unit> = runCatching {
        val chatId = getChatId(message.senderId, message.receiverId)
        val uids = listOf(message.senderId, message.receiverId)
        
        // 1. Add message to sub-collection
        chatCollection.document(chatId).collection("messages").add(message).await()
        
        // 2. Update parent document with metadata and uids (Production schema)
        val updates = mapOf(
            "uids" to uids,
            "lastMessage" to message.content,
            "lastMessageTimestamp" to message.timestamp
        )
        chatCollection.document(chatId).set(updates, SetOptions.merge()).await()
        
        Log.d(TAG, "Message sent and parent updated for $chatId")
    }

    override suspend fun markAsSeen(messageId: String): Result<Unit> = runCatching {
        // Implement when needed
    }

    override fun observeTypingStatus(myUid: String, otherUid: String): Flow<Boolean> {
        val chatId = getChatId(myUid, otherUid)
        return chatCollection.document(chatId).snapshots().map { 
            it.getBoolean("typing_$otherUid") ?: false
        }
    }

    override suspend fun setTypingStatus(myUid: String, otherUid: String, isTyping: Boolean): Result<Unit> = runCatching {
        val chatId = getChatId(myUid, otherUid)
        val uids = listOf(myUid, otherUid)
        
        // Using set with merge to ensure 'uids' exists even if typing is the first action
        val updates = mapOf(
            "uids" to uids,
            "typing_$myUid" to isTyping
        )
        chatCollection.document(chatId).set(updates, SetOptions.merge()).await()
    }

    private suspend fun migrateChatIfNecessary(chatId: String, uids: List<String>) {
        try {
            val docRef = chatCollection.document(chatId)
            val snapshot = docRef.get().await()
            if (!snapshot.exists() || !snapshot.contains("uids")) {
                Log.d(TAG, "Migrating chat document $chatId to include uids array")
                docRef.set(mapOf("uids" to uids), SetOptions.merge()).await()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to migrate chat $chatId", e)
        }
    }

    private fun getChatId(uid1: String, uid2: String): String {
        return if (uid1 < uid2) "${uid1}_${uid2}" else "${uid2}_${uid1}"
    }
}
