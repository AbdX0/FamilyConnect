package com.usd.familyconnect.data.model

import java.util.Date

/**
 * Domain model for a call signaling request stored in Firestore.
 */
data class CallRequest(
    val callId: String = "",
    val callerId: String = "",
    val callerName: String = "",
    val receiverId: String = "",
    val receiverName: String = "",
    val callType: CallType = CallType.AUDIO,
    val status: CallStatus = CallStatus.RINGING,
    val offer: String? = null,
    val answer: String? = null,
    val createdAt: Date = Date(),
    val answeredAt: Date? = null,
    val endedAt: Date? = null
)
