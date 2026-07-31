package com.usd.familyconnect.data.repository

import com.usd.familyconnect.data.model.MediaItem
import kotlinx.coroutines.flow.Flow

/**
 * Represents the status of a media upload operation.
 */
sealed interface UploadStatus {
    data object Idle : UploadStatus
    data class Progress(val percentage: Float) : UploadStatus
    data object Success : UploadStatus
    data class Error(val message: String) : UploadStatus
}

/**
 * Interface defining the contract for gallery and media data operations.
 */
interface MediaRepository {
    /**
     * Retrieves a stream of all media items in the shared gallery.
     */
    fun getGalleryItems(): Flow<List<MediaItem>>

    /**
     * Uploads a new media item to the shared gallery.
     * Returns a Flow to track the upload progress.
     */
    fun uploadMedia(mediaItem: MediaItem, fileData: ByteArray): Flow<UploadStatus>

    /**
     * Deletes a media item from the gallery and its associated storage file.
     */
    suspend fun deleteMedia(mediaId: String, storageUrl: String): Result<Unit>
}
