package com.usd.familyconnect.data.repository

import com.usd.familyconnect.data.model.CallRequest
import com.usd.familyconnect.data.model.IceCandidateModel
import kotlinx.coroutines.flow.Flow

/**
 * Interface defining call signaling operations.
 */
interface CallRepository {
    /**
     * Initiates a new call request.
     */
    suspend fun createCall(request: CallRequest): Result<String>

    /**
     * Listens for incoming calls for the current user.
     */
    fun listenIncomingCalls(userId: String): Flow<List<CallRequest>>

    /**
     * Listens for updates to a specific call.
     */
    fun listenToCall(callId: String): Flow<CallRequest?>

    /**
     * Sends the SDP answer for a call.
     */
    suspend fun sendAnswer(callId: String, answer: String): Result<Unit>

    /**
     * Sends the SDP offer for a call.
     */
    suspend fun sendOffer(callId: String, offer: String): Result<Unit>

    /**
     * Sends an ICE candidate for a call.
     */
    suspend fun sendIceCandidate(callId: String, candidate: IceCandidateModel, isCaller: Boolean): Result<Unit>

    /**
     * Listens for ICE candidates from the remote peer.
     */
    fun listenIceCandidates(callId: String, isCaller: Boolean): Flow<List<IceCandidateModel>>

    /**
     * Updates call status to ACCEPTED.
     */
    suspend fun acceptCall(callId: String): Result<Unit>

    /**
     * Updates call status to REJECTED.
     */
    suspend fun rejectCall(callId: String): Result<Unit>

    /**
     * Updates call status to ENDED.
     */
    suspend fun endCall(callId: String): Result<Unit>

    /**
     * Updates call status to MISSED.
     */
    suspend fun cancelCall(callId: String): Result<Unit>

    /**
     * Updates call status to TIMEOUT.
     */
    suspend fun timeoutCall(callId: String): Result<Unit>

    /**
     * Cleans up all signaling data for a call.
     */
    suspend fun cleanupCall(callId: String): Result<Unit>
}
