package com.usd.familyconnect.utils

import com.usd.familyconnect.data.model.CallStatus
import com.usd.familyconnect.data.repository.CallRepository
import com.usd.familyconnect.data.repository.PresenceRepository
import kotlinx.coroutines.*
import java.util.*

/**
 * Manages call timeouts and ensures cleanup of stale call states.
 */
class CallTimeoutManager(
    private val callRepository: CallRepository,
    private val presenceRepository: PresenceRepository,
    private val scope: CoroutineScope
) {
    private var timeoutJob: Job? = null

    /**
     * Starts a 60-second timer for an outgoing call.
     */
    fun startTimeoutTimer(callId: String, callerId: String, receiverId: String) {
        timeoutJob?.cancel()
        timeoutJob = scope.launch {
            delay(60_000) // 60 seconds
            handleTimeout(callId, callerId, receiverId)
        }
    }

    /**
     * Cancels any active timeout timer (e.g. when call is accepted or rejected).
     */
    fun cancelTimer() {
        timeoutJob?.cancel()
        timeoutJob = null
    }

    private suspend fun handleTimeout(callId: String, callerId: String, receiverId: String) {
        // Update call status to TIMEOUT in Firestore
        callRepository.timeoutCall(callId)
        
        // Clear presence status for both parties
        presenceRepository.clearCallingStatus(callerId)
        presenceRepository.clearCallingStatus(receiverId)
    }
}
