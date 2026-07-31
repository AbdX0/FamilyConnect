package com.usd.familyconnect.data.model

/**
 * Data model for WebRTC ICE Candidates.
 */
data class IceCandidateModel(
    val sdpMid: String = "",
    val sdpMLineIndex: Int = 0,
    val sdp: String = "",
    val serverUrl: String? = null
)
