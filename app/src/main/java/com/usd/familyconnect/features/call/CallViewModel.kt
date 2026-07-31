package com.usd.familyconnect.features.call

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.usd.familyconnect.data.model.*
import com.usd.familyconnect.data.repository.CallRepository
import com.usd.familyconnect.data.repository.MediaCallRepository
import com.usd.familyconnect.data.repository.firebase.FirebaseCallRepository
import com.usd.familyconnect.data.repository.firebase.FirebaseMediaCallRepository
import com.usd.familyconnect.features.auth.AuthRepository
import com.usd.familyconnect.features.auth.FirebaseAuthRepository
import com.usd.familyconnect.media.MediaCallManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.webrtc.VideoSink

/**
 * ViewModel responsible for managing call signaling, WebRTC negotiation, and UI states.
 */
class CallViewModel(
    private val authRepository: AuthRepository = FirebaseAuthRepository(),
    private val callRepository: CallRepository = FirebaseCallRepository(),
    private val mediaCallRepository: MediaCallRepository? = null
) : ViewModel() {

    private val TAG = "FamilyConnectCall"
    private var activeMediaRepository: MediaCallRepository? = mediaCallRepository
    private var callLifecycleJob: Job? = null

    private val _callState = MutableStateFlow<CallStatus>(CallStatus.ENDED)
    val callState: StateFlow<CallStatus> = _callState.asStateFlow()

    private val _connectionState = MutableStateFlow(CallConnectionState.IDLE)
    val connectionState: StateFlow<CallConnectionState> = _connectionState.asStateFlow()

    private val _currentCall = MutableStateFlow<CallRequest?>(null)
    val currentCall: StateFlow<CallRequest?> = _currentCall.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _isCameraEnabled = MutableStateFlow(true)
    val isCameraEnabled: StateFlow<Boolean> = _isCameraEnabled.asStateFlow()

    private val _isSpeakerOn = MutableStateFlow(true)
    val isSpeakerOn: StateFlow<Boolean> = _isSpeakerOn.asStateFlow()

    private val _callDurationSeconds = MutableStateFlow(0L)
    val callDurationSeconds: StateFlow<Long> = _callDurationSeconds.asStateFlow()

    private val _remoteVideoTrack = MutableStateFlow<org.webrtc.VideoTrack?>(null)
    val remoteVideoTrack: StateFlow<org.webrtc.VideoTrack?> = _remoteVideoTrack.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val incomingCall: StateFlow<CallRequest?> = authRepository.currentUser
        .flatMapLatest { user ->
            if (user != null) {
                callRepository.listenIncomingCalls(user.id)
            } else {
                flowOf(emptyList())
            }
        }
        .map { it.firstOrNull() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    fun initMediaRepository(manager: MediaCallManager) {
        if (activeMediaRepository == null) {
            activeMediaRepository = FirebaseMediaCallRepository(manager, callRepository)
            
            activeMediaRepository?.observeConnectionState()?.onEach {
                _connectionState.value = it
                if (it == CallConnectionState.CONNECTED) {
                    startDurationTimer()
                }
            }?.launchIn(viewModelScope)

            activeMediaRepository?.observeRemoteVideoTrack()?.onEach {
                _remoteVideoTrack.value = it
            }?.launchIn(viewModelScope)
        }
    }

    fun initLocalPreview(renderer: VideoSink) {
        activeMediaRepository?.initLocalPreview(renderer)
    }

    fun initiateCall(receiver: FamilyMember, type: CallType) {
        viewModelScope.launch {
            val caller = (authRepository.currentUser.first()) ?: return@launch
            val request = CallRequest(
                callerId = caller.id,
                callerName = caller.fullName,
                receiverId = receiver.id,
                receiverName = receiver.fullName,
                callType = type,
                status = CallStatus.RINGING
            )

            val result = callRepository.createCall(request)
            result.onSuccess { callId ->
                _currentCall.value = request.copy(callId = callId)
                _callState.value = CallStatus.RINGING
                
                if (type == CallType.VIDEO) {
                    activeMediaRepository?.startVideoCall(callId)
                } else {
                    activeMediaRepository?.startAudioCall(callId)
                }

                observeCallStatus(callId)
            }.onFailure {
                Log.e(TAG, "Failed to initiate call", it)
            }
        }
    }

    fun acceptCall(callRequest: CallRequest) {
        viewModelScope.launch {
            _currentCall.value = callRequest
            callRepository.acceptCall(callRequest.callId)
            
            if (callRequest.callType == CallType.VIDEO) {
                activeMediaRepository?.joinVideoCall(callRequest.callId)
            } else {
                activeMediaRepository?.joinAudioCall(callRequest.callId)
            }
            
            observeCallStatus(callRequest.callId)
        }
    }

    fun rejectCall(callId: String) {
        viewModelScope.launch {
            callRepository.rejectCall(callId)
            cleanup()
        }
    }

    fun endCall() {
        viewModelScope.launch {
            val callId = _currentCall.value?.callId ?: return@launch
            callRepository.endCall(callId)
            cleanup()
        }
    }

    private fun observeCallStatus(callId: String) {
        callLifecycleJob?.cancel()
        callLifecycleJob = callRepository.listenToCall(callId)
            .filterNotNull()
            .onEach { request ->
                _currentCall.value = request
                _callState.value = request.status
                
                if (request.status == CallStatus.ENDED || 
                    request.status == CallStatus.REJECTED || 
                    request.status == CallStatus.CANCELLED) {
                    cleanup()
                }
            }
            .launchIn(viewModelScope)
    }

    private fun startDurationTimer() {
        viewModelScope.launch {
            while (_connectionState.value == CallConnectionState.CONNECTED) {
                delay(1000)
                _callDurationSeconds.value += 1
            }
        }
    }

    fun toggleMute() {
        viewModelScope.launch {
            val newMute = !_isMuted.value
            _isMuted.value = newMute
            if (newMute) activeMediaRepository?.muteMicrophone() else activeMediaRepository?.unmuteMicrophone()
        }
    }

    fun toggleCamera() {
        viewModelScope.launch {
            val newEnabled = !_isCameraEnabled.value
            _isCameraEnabled.value = newEnabled
            if (newEnabled) activeMediaRepository?.enableCamera() else activeMediaRepository?.disableCamera()
        }
    }

    fun switchCamera() {
        viewModelScope.launch {
            activeMediaRepository?.switchCamera()
        }
    }
    
    fun toggleSpeaker() {
        _isSpeakerOn.value = !_isSpeakerOn.value
        // Assume MediaCallManager handles speaker toggle internally via platform APIs
    }

    private fun cleanup() {
        viewModelScope.launch {
            activeMediaRepository?.leaveCall()
            _callState.value = CallStatus.ENDED
            _connectionState.value = CallConnectionState.IDLE
            _currentCall.value = null
            _remoteVideoTrack.value = null
            _callDurationSeconds.value = 0
            callLifecycleJob?.cancel()
        }
    }
}
