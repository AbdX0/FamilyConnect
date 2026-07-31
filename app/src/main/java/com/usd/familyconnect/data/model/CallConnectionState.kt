package com.usd.familyconnect.data.model

/**
 * Represents the various states of a media connection during a call.
 */
enum class CallConnectionState {
    IDLE,
    CONNECTING,
    RINGING,
    CONNECTED,
    RECONNECTING,
    DISCONNECTED,
    FAILED
}
