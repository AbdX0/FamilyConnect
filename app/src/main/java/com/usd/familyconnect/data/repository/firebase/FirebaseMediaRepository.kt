package com.usd.familyconnect.data.repository.firebase

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.storage.FirebaseStorage
import com.usd.familyconnect.data.model.MediaItem
import com.usd.familyconnect.data.model.MediaType
import com.usd.familyconnect.data.model.ChatMessage
import com.usd.familyconnect.data.model.MessageType
import com.usd.familyconnect.data.repository.MediaRepository
import com.usd.familyconnect.data.repository.UploadStatus
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Firebase implementation of the [MediaRepository].
 */
class FirebaseMediaRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()
) : MediaRepository {

    private val TAG = "GalleryRepo"
    private val storageRef = storage.reference.child("gallery")

    override fun getGalleryItems(): Flow<List<MediaItem>> = callbackFlow {
        Log.d(TAG, "getGalleryItems: Listening to collectionGroup('messages')")
        val subscription = firestore.collectionGroup("messages")
            .whereIn("type", listOf(
                MessageType.IMAGE.name, 
                MessageType.VIDEO.name, 
                MessageType.DOCUMENT.name
            ))
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "Error fetching media from chats: ${error.message}", error)
                    close(error)
                    return@addSnapshotListener
                }

                val items = snapshot?.documents?.mapNotNull { doc ->
                    val msg = doc.toObject(ChatMessage::class.java) ?: return@mapNotNull null
                    MediaItem(
                        id = doc.id,
                        uploaderId = msg.senderId,
                        uploaderName = "Family Member", 
                        mediaType = when(msg.type) {
                            MessageType.VIDEO -> MediaType.VIDEO
                            MessageType.DOCUMENT -> MediaType.DOCUMENT
                            else -> MediaType.IMAGE
                        },
                        downloadUrl = msg.content,
                        uploadedAt = msg.timestamp
                    )
                } ?: emptyList()

                Log.d(TAG, "getGalleryItems: Emitting ${items.size} items")
                trySend(items)
            }

        awaitClose { subscription.remove() }
    }

    override fun uploadMedia(mediaItem: MediaItem, fileData: ByteArray): Flow<UploadStatus> = callbackFlow {
        // Gallery now mirrors chats, so standalone uploads might not be needed 
        // or should send a message instead. For now, keeping legacy interface empty.
        trySend(UploadStatus.Error("Gallery is now synced with chats. Send photos in chat to see them here."))
        close()
        awaitClose { }
    }

    override suspend fun deleteMedia(mediaId: String, storageUrl: String): Result<Unit> = runCatching {
        // Deleting from gallery means deleting the original message
        // This requires knowing the chat path. Since it's a collectionGroup doc,
        // we can get the parent path.
        val snapshot = firestore.collectionGroup("messages")
            .whereEqualTo(com.google.firebase.firestore.FieldPath.documentId(), mediaId)
            .get()
            .await()
        
        snapshot.documents.firstOrNull()?.reference?.delete()?.await()
        
        try {
            storage.getReferenceFromUrl(storageUrl).delete().await()
        } catch (e: Exception) {
            Log.e(TAG, "Storage deletion failed", e)
        }
    }
}
