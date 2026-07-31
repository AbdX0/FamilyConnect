package com.usd.familyconnect.data.repository

import com.usd.familyconnect.data.model.CallConnectionState
import kotlinx.coroutines.flow.Flow

/**
 * Interface defining the abstraction for media-related call operations.
 * This decouples the application from any specific calling SDK.
 */
interface MediaCallRepository {

    // Audio Controls
    suspend fun startAudioCall(callId: String): Result<Unit>
    suspend fun joinAudioCall(callId: String): Result<Unit>

    // Video Controls
    suspend fun startVideoCall(callId: String): Result<Unit>
    suspend fun joinVideoCall(callId: String): Result<Unit>

    // General Call Controls
    suspend fun leaveCall(): Result<Unit>
    suspend fun muteMicrophone(): Result<Unit>
    suspend fun unmuteMicrophone(): Result<Unit>
    suspend fun enableCamera(): Result<Unit>
    suspend fun disableCamera(): Result<Unit>
    suspend fun switchCamera(): Result<Unit>

    // State Observation
    fun observeConnectionState(): Flow<CallConnectionState>
    fun observeRemoteVideoTrack(): Flow<org.webrtc.VideoTrack?>

    // Preview
    fun initLocalPreview(renderer: org.webrtc.VideoSink)
}
