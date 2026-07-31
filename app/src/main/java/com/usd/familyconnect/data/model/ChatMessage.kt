package com.usd.familyconnect.data.model

import java.util.Date

enum class MessageType {
    TEXT,
    IMAGE,
    VIDEO,
    DOCUMENT
}

data class ChatMessage(
    val id: String = "",
    val senderId: String = "",
    val receiverId: String = "",
    val content: String = "",
    val type: MessageType = MessageType.TEXT,
    val timestamp: Date = Date(),
    val isSeen: Boolean = false,
    val isDelivered: Boolean = false
)
