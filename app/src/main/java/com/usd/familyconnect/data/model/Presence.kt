package com.usd.familyconnect.data.model

import java.util.Date

/**
 * Represents the real-time presence and status of a user.
 */
data class Presence(
    val userId: String = "",
    val isOnline: Boolean = false,
    val isCalling: Boolean = false,
    val currentCallId: String? = null,
    val lastSeen: Date = Date(),
    val deviceToken: String? = null,
    val updatedAt: Date = Date()
)
