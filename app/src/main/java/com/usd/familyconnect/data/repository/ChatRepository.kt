package com.usd.familyconnect.data.repository

import com.usd.familyconnect.data.model.ChatMessage
import kotlinx.coroutines.flow.Flow

interface ChatRepository {
    fun getMessages(myUid: String, otherUid: String): Flow<List<ChatMessage>>
    suspend fun sendMessage(message: ChatMessage): Result<Unit>
    suspend fun markAsSeen(messageId: String): Result<Unit>
    fun observeTypingStatus(myUid: String, otherUid: String): Flow<Boolean>
    suspend fun setTypingStatus(myUid: String, otherUid: String, isTyping: Boolean): Result<Unit>
}
