package com.usd.familyconnect.features.call

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.usd.familyconnect.data.model.CallRequest
import com.usd.familyconnect.data.model.CallType
import com.usd.familyconnect.ui.theme.AppColors
import com.usd.familyconnect.ui.theme.AppDimensions
import org.webrtc.EglBase
import org.webrtc.RendererCommon
import org.webrtc.SurfaceViewRenderer

@Composable
fun CallScreen(
    callRequest: CallRequest,
    viewModel: CallViewModel,
    eglContext: EglBase.Context,
    onCallEnded: () -> Unit
) {
    val callState by viewModel.callState.collectAsState()
    val isMuted by viewModel.isMuted.collectAsState()
    val isCameraEnabled by viewModel.isCameraEnabled.collectAsState()
    val isSpeakerOn by viewModel.isSpeakerOn.collectAsState()
    val duration by viewModel.callDurationSeconds.collectAsState()

    LaunchedEffect(callState) {
        if (callState == com.usd.familyconnect.data.model.CallStatus.ENDED) {
            onCallEnded()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (callRequest.callType == CallType.VIDEO) {
            VideoCallContent(eglContext, viewModel)
        } else {
            AudioCallContent(callRequest, duration)
        }

        // Overlay Controls
        CallControls(
            isMuted = isMuted,
            isCameraEnabled = isCameraEnabled,
            isSpeakerOn = isSpeakerOn,
            isVideoCall = callRequest.callType == CallType.VIDEO,
            onMuteToggle = { viewModel.toggleMute() },
            onCameraToggle = { viewModel.toggleCamera() },
            onFlipCamera = { viewModel.switchCamera() },
            onSpeakerToggle = { viewModel.toggleSpeaker() },
            onEndCall = { viewModel.endCall() },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 48.dp)
        )
        
        // Top Info
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 64.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = callRequest.receiverName,
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            if (callRequest.callType == CallType.VIDEO) {
                Text(
                    text = formatDuration(duration),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@Composable
fun VideoCallContent(eglContext: EglBase.Context, viewModel: CallViewModel) {
    val remoteVideoTrack by viewModel.remoteVideoTrack.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        // Remote Video (Full Screen)
        AndroidView(
            factory = { context ->
                SurfaceViewRenderer(context).apply {
                    init(eglContext, null)
                    setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
                    setMirror(false)
                }
            },
            update = { renderer ->
                remoteVideoTrack?.addSink(renderer)
            },
            onRelease = { renderer ->
                remoteVideoTrack?.removeSink(renderer)
                renderer.release()
            },
            modifier = Modifier.fillMaxSize()
        )

        // Local Preview (Small Overlay)
        Card(
            modifier = Modifier
                .size(120.dp, 180.dp)
                .align(Alignment.TopEnd)
                .padding(16.dp),
            shape = MaterialTheme.shapes.medium,
            elevation = CardDefaults.cardElevation(8.dp)
        ) {
            AndroidView(
                factory = { context ->
                    SurfaceViewRenderer(context).apply {
                        init(eglContext, null)
                        setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
                        setMirror(true)
                        viewModel.initLocalPreview(this)
                    }
                },
                onRelease = { renderer ->
                    renderer.release()
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun AudioCallContent(callRequest: CallRequest, duration: Long) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Large Profile Placeholder
        Box(
            modifier = Modifier
                .size(200.dp)
                .clip(CircleShape)
                .background(AppColors.Primary.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                modifier = Modifier.size(120.dp),
                tint = AppColors.Primary
            )
        }
        
        Spacer(modifier = Modifier.height(32.dp))
        
        Text(
            text = formatDuration(duration),
            style = MaterialTheme.typography.displayMedium,
            color = Color.White,
            fontWeight = FontWeight.Light
        )
        
        Text(
            text = "Ongoing Audio Call",
            style = MaterialTheme.typography.titleLarge,
            color = Color.White.copy(alpha = 0.6f)
        )
    }
}

@Composable
fun CallControls(
    isMuted: Boolean,
    isCameraEnabled: Boolean,
    isSpeakerOn: Boolean,
    isVideoCall: Boolean,
    onMuteToggle: () -> Unit,
    onCameraToggle: () -> Unit,
    onFlipCamera: () -> Unit,
    onSpeakerToggle: () -> Unit,
    onEndCall: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Mute
        IconButton(
            onClick = onMuteToggle,
            modifier = Modifier
                .size(64.dp)
                .background(if (isMuted) Color.White else Color.White.copy(alpha = 0.2f), CircleShape)
        ) {
            Icon(
                imageVector = if (isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                contentDescription = "Mute",
                tint = if (isMuted) Color.Black else Color.White
            )
        }

        if (isVideoCall) {
            // Camera Toggle
            IconButton(
                onClick = onCameraToggle,
                modifier = Modifier
                    .size(64.dp)
                    .background(if (!isCameraEnabled) Color.White else Color.White.copy(alpha = 0.2f), CircleShape)
            ) {
                Icon(
                    imageVector = if (isCameraEnabled) Icons.Default.Videocam else Icons.Default.VideocamOff,
                    contentDescription = "Camera",
                    tint = if (!isCameraEnabled) Color.Black else Color.White
                )
            }
            
            // Flip Camera
            IconButton(
                onClick = onFlipCamera,
                modifier = Modifier
                    .size(64.dp)
                    .background(Color.White.copy(alpha = 0.2f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.FlipCameraAndroid,
                    contentDescription = "Flip",
                    tint = Color.White
                )
            }
        } else {
            // Speaker
            IconButton(
                onClick = onSpeakerToggle,
                modifier = Modifier
                    .size(64.dp)
                    .background(if (isSpeakerOn) Color.White else Color.White.copy(alpha = 0.2f), CircleShape)
            ) {
                Icon(
                    imageVector = if (isSpeakerOn) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                    contentDescription = "Speaker",
                    tint = if (isSpeakerOn) Color.Black else Color.White
                )
            }
        }

        // End Call
        IconButton(
            onClick = onEndCall,
            modifier = Modifier
                .size(80.dp)
                .background(AppColors.Error, CircleShape)
        ) {
            Icon(
                imageVector = Icons.Default.CallEnd,
                contentDescription = "End Call",
                tint = Color.White,
                modifier = Modifier.size(40.dp)
            )
        }
    }
}

private fun formatDuration(seconds: Long): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return "%02d:%02d".format(mins, secs)
}
