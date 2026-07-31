package com.usd.familyconnect.data.model

import java.util.Date

/**
 * Represents a historical record of a completed call.
 */
data class CallHistory(
    val callId: String = "",
    val callerId: String = "",
    val receiverId: String = "",
    val type: CallType = CallType.AUDIO,
    val status: CallStatus = CallStatus.ENDED,
    val startedAt: Date = Date(),
    val answeredAt: Date? = null,
    val endedAt: Date? = null,
    val durationSeconds: Long = 0L
)
