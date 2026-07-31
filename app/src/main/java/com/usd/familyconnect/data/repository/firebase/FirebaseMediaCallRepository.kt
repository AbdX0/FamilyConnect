package com.usd.familyconnect.data.repository.firebase

import android.util.Log
import com.usd.familyconnect.data.model.CallConnectionState
import com.usd.familyconnect.data.model.IceCandidateModel
import com.usd.familyconnect.data.repository.CallRepository
import com.usd.familyconnect.data.repository.MediaCallRepository
import com.usd.familyconnect.media.MediaCallManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.webrtc.*

/**
 * Implementation of [MediaCallRepository] using WebRTC and Firebase.
 */
class FirebaseMediaCallRepository(
    private val callManager: MediaCallManager,
    private val callRepository: CallRepository
) : MediaCallRepository {

    private val TAG = "FamilyConnectCall"
    private val repositoryScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    
    private val _remoteVideoTrack = MutableStateFlow<VideoTrack?>(null)
    
    private var currentCallId: String? = null
    private var isCaller = false

    override suspend fun startAudioCall(callId: String): Result<Unit> = runCatching {
        _remoteVideoTrack.value = null
        setupCall(callId, videoEnabled = false, isCaller = true)
    }

    override fun observeConnectionState(): Flow<CallConnectionState> = callManager.connectionState
    
    override fun observeRemoteVideoTrack(): Flow<VideoTrack?> = _remoteVideoTrack.asStateFlow()

    override suspend fun joinAudioCall(callId: String): Result<Unit> = runCatching {
        _remoteVideoTrack.value = null
        val callRequest = callRepository.listenToCall(callId)
            .filterNotNull()
            .filter { it.offer != null } // Wait for offer
            .first()
        val offerSdp = callRequest.offer ?: throw Exception("Offer not found")
        setupCall(callId, videoEnabled = false, isCaller = false, offerSdp = offerSdp)
    }

    override suspend fun startVideoCall(callId: String): Result<Unit> = runCatching {
        _remoteVideoTrack.value = null
        setupCall(callId, videoEnabled = true, isCaller = true)
    }

    override suspend fun joinVideoCall(callId: String): Result<Unit> = runCatching {
        _remoteVideoTrack.value = null
        val callRequest = callRepository.listenToCall(callId)
            .filterNotNull()
            .filter { it.offer != null } // Wait for offer
            .first()
        val offerSdp = callRequest.offer ?: throw Exception("Offer not found")
        setupCall(callId, videoEnabled = true, isCaller = false, offerSdp = offerSdp)
    }

    private fun setupCall(callId: String, videoEnabled: Boolean, isCaller: Boolean, offerSdp: String? = null) {
        this.currentCallId = callId
        this.isCaller = isCaller

        val observer = object : PeerConnection.Observer {
            override fun onIceCandidate(candidate: IceCandidate?) {
                candidate?.let {
                    repositoryScope.launch {
                        callRepository.sendIceCandidate(
                            callId, 
                            IceCandidateModel(it.sdpMid, it.sdpMLineIndex, it.sdp),
                            isCaller
                        )
                    }
                }
            }
            override fun onIceCandidatesRemoved(p0: Array<out IceCandidate>?) {}
            override fun onDataChannel(p0: DataChannel?) {}
            override fun onIceConnectionChange(state: PeerConnection.IceConnectionState?) {
                Log.d(TAG, "ICE Connection state: $state")
                repositoryScope.launch {
                    when (state) {
                        PeerConnection.IceConnectionState.CONNECTED, 
                        PeerConnection.IceConnectionState.COMPLETED -> {
                            // Manager will handle internal state, but we could update UI here if needed
                        }
                        PeerConnection.IceConnectionState.DISCONNECTED,
                        PeerConnection.IceConnectionState.FAILED -> {
                            // Handle failure
                        }
                        else -> {}
                    }
                }
            }
            override fun onIceConnectionReceivingChange(p0: Boolean) {}
            override fun onIceGatheringChange(p0: PeerConnection.IceGatheringState?) {}
            override fun onSignalingChange(p0: PeerConnection.SignalingState?) {}
            override fun onAddStream(stream: MediaStream?) {}
            override fun onRemoveStream(p0: MediaStream?) {}
            override fun onRenegotiationNeeded() {}
            override fun onAddTrack(receiver: RtpReceiver?, streams: Array<out MediaStream>?) {
                val track = receiver?.track()
                if (track is VideoTrack) {
                    Log.d(TAG, "Remote Video Track Added")
                    _remoteVideoTrack.value = track
                }
            }
        }

        val sdpObserver = object : SdpObserver {
            override fun onCreateSuccess(desc: SessionDescription?) {
                desc?.let {
                    repositoryScope.launch {
                        if (isCaller) {
                            callRepository.sendOffer(callId, it.description)
                        } else {
                            callRepository.sendAnswer(callId, it.description)
                        }
                    }
                }
            }
            override fun onSetSuccess() {}
            override fun onCreateFailure(p0: String?) {}
            override fun onSetFailure(p0: String?) {}
        }

        if (isCaller) {
            callManager.startCall(callId, videoEnabled, observer, sdpObserver)
        } else {
            callManager.joinCall(callId, videoEnabled, offerSdp!!, observer, sdpObserver)
        }

        // Listen for ICE Candidates
        callRepository.listenIceCandidates(callId, isCaller).onEach { candidates ->
            candidates.forEach { callManager.addIceCandidate(it) }
        }.launchIn(repositoryScope)

        // If caller, listen for Answer
        if (isCaller) {
            callRepository.listenToCall(callId).filterNotNull()
                .map { it.answer }
                .filterNotNull()
                .take(1)
                .onEach { answerSdp ->
                    callManager.onAnswerReceived(answerSdp, sdpObserver)
                }.launchIn(repositoryScope)
        }
    }

    override suspend fun leaveCall(): Result<Unit> = runCatching {
        callManager.disconnect()
        currentCallId?.let { callRepository.endCall(it) }
        currentCallId = null
    }

    override suspend fun muteMicrophone(): Result<Unit> = runCatching { callManager.mute() }
    override suspend fun unmuteMicrophone(): Result<Unit> = runCatching { callManager.unmute() }
    override suspend fun enableCamera(): Result<Unit> = runCatching { callManager.enableCamera() }
    override suspend fun disableCamera(): Result<Unit> = runCatching { callManager.disableCamera() }
    override suspend fun switchCamera(): Result<Unit> = runCatching { callManager.switchCamera() }

    override fun initLocalPreview(renderer: VideoSink) {
        callManager.initLocalPreview(renderer)
    }
}
