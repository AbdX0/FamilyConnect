package com.usd.familyconnect.media

import android.content.Context
import android.util.Log
import com.usd.familyconnect.data.model.CallConnectionState
import com.usd.familyconnect.data.model.IceCandidateModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.webrtc.*

/**
 * Manager responsible for managing the media session lifecycle and hardware controls.
 * Integrates WebRTC for real-time communication.
 */
class MediaCallManager(private val context: Context) {

    private val TAG = "FamilyConnectCall"
    private val eglBase: EglBase = EglBase.create()
    private val webRTCManager = WebRTCManager(context, eglBase)
    private val audioManager = AppAudioManager(context)

    private val _connectionState = MutableStateFlow(CallConnectionState.IDLE)
    val connectionState: StateFlow<CallConnectionState> = _connectionState.asStateFlow()

    private var currentPeerConnection: PeerConnection? = null

    /**
     * Exposes the EglBase Context for rendering.
     */
    val eglContext: EglBase.Context get() = eglBase.eglBaseContext

    fun initLocalPreview(renderer: VideoSink) {
        webRTCManager.startLocalPreview(renderer)
    }

    fun startCall(callId: String, videoEnabled: Boolean, observer: PeerConnection.Observer, sdpObserver: SdpObserver) {
        Log.d(TAG, "MediaCallManager: Starting call $callId")
        _connectionState.value = CallConnectionState.CONNECTING
        
        audioManager.startCallAudio()
        webRTCManager.initLocalTracks(videoEnabled)
        currentPeerConnection = webRTCManager.createPeerConnection(observer)
        webRTCManager.addLocalStreamToPeer()
        
        webRTCManager.createOffer(sdpObserver)
    }

    fun joinCall(callId: String, videoEnabled: Boolean, offerSdp: String, observer: PeerConnection.Observer, sdpObserver: SdpObserver) {
        Log.d(TAG, "MediaCallManager: Joining call $callId")
        _connectionState.value = CallConnectionState.CONNECTING
        
        audioManager.startCallAudio()
        webRTCManager.initLocalTracks(videoEnabled)
        currentPeerConnection = webRTCManager.createPeerConnection(observer)
        webRTCManager.addLocalStreamToPeer()
        
        webRTCManager.setRemoteDescription(offerSdp, true, object : SdpObserver by sdpObserver {
            override fun onSetSuccess() {
                webRTCManager.createAnswer(sdpObserver)
            }
        })
    }

    fun onAnswerReceived(answerSdp: String, sdpObserver: SdpObserver) {
        Log.d(TAG, "MediaCallManager: Answer received")
        webRTCManager.setRemoteDescription(answerSdp, false, sdpObserver)
    }

    fun addIceCandidate(candidate: IceCandidateModel) {
        val rtcCandidate = IceCandidate(candidate.sdpMid, candidate.sdpMLineIndex, candidate.sdp)
        webRTCManager.addIceCandidate(rtcCandidate)
    }

    fun disconnect() {
        Log.d(TAG, "MediaCallManager: Disconnecting")
        _connectionState.value = CallConnectionState.DISCONNECTED
        audioManager.stopCallAudio()
        webRTCManager.cleanup()
        currentPeerConnection = null
        _connectionState.value = CallConnectionState.IDLE
    }

    fun mute() {
        webRTCManager.setAudioEnabled(false)
    }

    fun unmute() {
        webRTCManager.setAudioEnabled(true)
    }

    fun enableCamera() {
        webRTCManager.setVideoEnabled(true)
    }

    fun disableCamera() {
        webRTCManager.setVideoEnabled(false)
    }

    fun switchCamera() {
        webRTCManager.switchCamera()
    }
    
    fun setSpeakerOn(on: Boolean) {
        audioManager.setSpeakerphoneOn(on)
    }
}
