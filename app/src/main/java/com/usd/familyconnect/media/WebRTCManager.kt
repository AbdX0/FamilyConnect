package com.usd.familyconnect.media

import android.content.Context
import android.util.Log
import org.webrtc.*
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Manages low-level WebRTC operations including PeerConnection, MediaStreams, and SDP/ICE signaling.
 */
class WebRTCManager(
    private val context: Context,
    private val eglBase: EglBase
) {
    private val TAG = "FamilyConnectCall"
    private val executor: ExecutorService = Executors.newSingleThreadExecutor()

    private var peerConnectionFactory: PeerConnectionFactory? = null
    private var peerConnection: PeerConnection? = null
    private var localVideoSource: VideoSource? = null
    private var localVideoTrack: VideoTrack? = null
    private var localAudioSource: AudioSource? = null
    private var localAudioTrack: AudioTrack? = null
    private var videoCapturer: CameraVideoCapturer? = null

    init {
        initPeerConnectionFactory()
    }

    private fun initPeerConnectionFactory() {
        if (peerConnectionFactory != null) return

        val options = PeerConnectionFactory.InitializationOptions.builder(context)
            .setEnableInternalTracer(true)
            .setFieldTrials("WebRTC-H264HighProfile/Enabled/")
            .createInitializationOptions()
        PeerConnectionFactory.initialize(options)

        val factoryOptions = PeerConnectionFactory.Options()
        val defaultVideoEncoderFactory = DefaultVideoEncoderFactory(eglBase.eglBaseContext, true, true)
        val defaultVideoDecoderFactory = DefaultVideoDecoderFactory(eglBase.eglBaseContext)

        peerConnectionFactory = PeerConnectionFactory.builder()
            .setOptions(factoryOptions)
            .setVideoEncoderFactory(defaultVideoEncoderFactory)
            .setVideoDecoderFactory(defaultVideoDecoderFactory)
            .createPeerConnectionFactory()
        
        Log.d(TAG, "PeerConnectionFactory initialized")
    }

    fun createPeerConnection(observer: PeerConnection.Observer): PeerConnection? {
        val iceServers = listOf(
            PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer()
        )
        val rtcConfig = PeerConnection.RTCConfiguration(iceServers)
        rtcConfig.sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
        
        peerConnection = peerConnectionFactory?.createPeerConnection(rtcConfig, observer)
        Log.d(TAG, "PeerConnection created")
        return peerConnection
    }

    fun initLocalTracks(videoEnabled: Boolean) {
        // Audio
        localAudioSource = peerConnectionFactory?.createAudioSource(MediaConstraints())
        localAudioTrack = peerConnectionFactory?.createAudioTrack("ARDAMSa0", localAudioSource)
        
        // Video
        if (videoEnabled) {
            videoCapturer = createVideoCapturer()
            localVideoSource = peerConnectionFactory?.createVideoSource(false)
            videoCapturer?.initialize(SurfaceTextureHelper.create("CaptureThread", eglBase.eglBaseContext), context, localVideoSource?.capturerObserver)
            videoCapturer?.startCapture(1280, 720, 30)
            localVideoTrack = peerConnectionFactory?.createVideoTrack("ARDAMSv0", localVideoSource)
        }

        Log.d(TAG, "Local tracks initialized (video=$videoEnabled)")
    }

    fun startLocalPreview(renderer: VideoSink) {
        localVideoTrack?.addSink(renderer)
    }

    fun addLocalStreamToPeer() {
        val streamIds = listOf("ARDAMS")
        peerConnection?.addTrack(localAudioTrack, streamIds)
        localVideoTrack?.let {
            peerConnection?.addTrack(it, streamIds)
        }
        Log.d(TAG, "Local tracks added to PeerConnection")
    }

    private fun createVideoCapturer(): CameraVideoCapturer? {
        val enumerator = Camera2Enumerator(context)
        val deviceNames = enumerator.deviceNames

        // Try to find front facing camera
        for (deviceName in deviceNames) {
            if (enumerator.isFrontFacing(deviceName)) {
                val capturer = enumerator.createCapturer(deviceName, null)
                if (capturer != null) return capturer
            }
        }

        // Fallback to any camera
        for (deviceName in deviceNames) {
            if (!enumerator.isFrontFacing(deviceName)) {
                val capturer = enumerator.createCapturer(deviceName, null)
                if (capturer != null) return capturer
            }
        }
        return null
    }

    fun createOffer(observer: SdpObserver) {
        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "true"))
        }
        peerConnection?.createOffer(object : SdpObserver by observer {
            override fun onCreateSuccess(desc: SessionDescription?) {
                peerConnection?.setLocalDescription(observer, desc)
                observer.onCreateSuccess(desc)
            }
        }, constraints)
    }

    fun createAnswer(observer: SdpObserver) {
        val constraints = MediaConstraints()
        peerConnection?.createAnswer(object : SdpObserver by observer {
            override fun onCreateSuccess(desc: SessionDescription?) {
                peerConnection?.setLocalDescription(observer, desc)
                observer.onCreateSuccess(desc)
            }
        }, constraints)
    }

    fun setRemoteDescription(sdp: String, isOffer: Boolean, observer: SdpObserver) {
        val type = if (isOffer) SessionDescription.Type.OFFER else SessionDescription.Type.ANSWER
        val desc = SessionDescription(type, sdp)
        peerConnection?.setRemoteDescription(observer, desc)
    }

    fun addIceCandidate(candidate: IceCandidate) {
        peerConnection?.addIceCandidate(candidate)
    }

    fun switchCamera() {
        videoCapturer?.switchCamera(null)
    }

    fun setAudioEnabled(enabled: Boolean) {
        localAudioTrack?.setEnabled(enabled)
    }

    fun setVideoEnabled(enabled: Boolean) {
        localVideoTrack?.setEnabled(enabled)
    }

    fun cleanup() {
        executor.execute {
            videoCapturer?.stopCapture()
            videoCapturer?.dispose()
            localVideoSource?.dispose()
            localAudioSource?.dispose()
            peerConnection?.close()
            peerConnection?.dispose()
            
            videoCapturer = null
            localVideoSource = null
            localVideoTrack = null
            localAudioSource = null
            localAudioTrack = null
            peerConnection = null
            Log.d(TAG, "WebRTCManager cleaned up (Factory preserved)")
        }
    }
}
