package com.usd.familyconnect.data.model

import java.util.Date

/**
 * Domain model representing a chat between two users.
 */
data class Chat(
    val id: String = "",
    val uids: List<String> = emptyList(), // Array of participant UIDs
    val lastMessage: String = "",
    val lastMessageTimestamp: Date = Date(),
    val typingStatus: Map<String, Boolean> = emptyMap() // Map of userId to typing state
)
