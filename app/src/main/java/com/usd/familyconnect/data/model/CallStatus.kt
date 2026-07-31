package com.usd.familyconnect.data.model

/**
 * Represents the current status of a call request.
 */
enum class CallStatus {
    RINGING,
    ACCEPTED,
    REJECTED,
    ENDED,
    MISSED,
    CANCELLED,
    FAILED,
    TIMEOUT
}

/**
 * Type of call being initiated.
 */
enum class CallType {
    AUDIO,
    VIDEO
}
