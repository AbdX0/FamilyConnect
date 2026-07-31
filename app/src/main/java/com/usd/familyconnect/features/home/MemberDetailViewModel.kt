package com.usd.familyconnect.features.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.usd.familyconnect.data.model.ChatMessage
import com.usd.familyconnect.data.model.MessageType
import com.usd.familyconnect.data.repository.ChatRepository
import com.usd.familyconnect.data.repository.firebase.FirebaseChatRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*

class MemberDetailViewModel(
    private val chatRepository: ChatRepository = FirebaseChatRepository()
) : ViewModel() {

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private var myUid: String = ""
    private var otherUid: String = ""

    fun init(myUid: String, otherUid: String) {
        this.myUid = myUid
        this.otherUid = otherUid
        loadMessages()
    }

    private fun loadMessages() {
        chatRepository.getMessages(myUid, otherUid)
            .onEach { _messages.value = it }
            .launchIn(viewModelScope)
    }

    fun sendMessage(content: String, type: MessageType = MessageType.TEXT) {
        val message = ChatMessage(
            senderId = myUid,
            receiverId = otherUid,
            content = content,
            type = type,
            timestamp = Date()
        )
        viewModelScope.launch {
            chatRepository.sendMessage(message)
        }
    }
}
