package com.usd.familyconnect.data.model

import java.util.Date

/**
 * Type of media stored in the shared gallery.
 */
enum class MediaType {
    IMAGE,
    VIDEO,
    DOCUMENT
}

/**
 * Domain model representing a media item (photo or video) in the shared family gallery.
 */
data class MediaItem(
    val id: String = "",
    val uploaderId: String = "",
    val uploaderName: String = "",
    val mediaType: MediaType = MediaType.IMAGE,
    val downloadUrl: String = "",
    val thumbnailUrl: String? = null,
    val uploadedAt: Date = Date(),
    val fileSize: Long = 0L,
    val duration: Long? = null // Optional, in milliseconds (for videos)
)
