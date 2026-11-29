package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.LearnerDirectoryItem
import com.example.model.LiveCallRoom
import com.example.ui.components.UserAvatarView
import com.example.ui.theme.ForestGreen
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveCallScreen(
    isArabic: Boolean,
    room: LiveCallRoom?,
    currentUserId: String,
    peers: List<LearnerDirectoryItem>,
    onJoinCall: (LiveCallRoom) -> Unit,
    onLeaveOrEndCall: (LiveCallRoom) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isVideoCall = room?.callType != "AUDIO"

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    var micMuted by remember { mutableStateOf(false) }
    var speakerOn by remember { mutableStateOf(isVideoCall) }
    var cameraEnabled by remember { mutableStateOf(isVideoCall) }
    var useFrontCamera by remember { mutableStateOf(true) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var elapsedSec by remember { mutableIntStateOf(0) }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasAudioPermission = results[Manifest.permission.RECORD_AUDIO] ?: hasAudioPermission
        hasCameraPermission = results[Manifest.permission.CAMERA] ?: hasCameraPermission
    }

    LaunchedEffect(room?.id, isVideoCall) {
        val needed = buildList {
            if (!hasAudioPermission) add(Manifest.permission.RECORD_AUDIO)
            if (isVideoCall && !hasCameraPermission) add(Manifest.permission.CAMERA)
        }
        if (needed.isNotEmpty()) {
            permLauncher.launch(needed.toTypedArray())
        }
    }

    LaunchedEffect(room?.id) {
        if (room != null && currentUserId !in room.activeUids && room.status != "ENDED") {
            onJoinCall(room)
        }
    }

    LaunchedEffect(room?.status) {
        while (room != null && room.status != "ENDED") {
            delay(1000L)
            elapsedSec++
        }
    }

    // Configure device AudioManager cleanly during active call
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    LaunchedEffect(micMuted, speakerOn) {
        runCatching {
            audioManager?.mode = AudioManager.MODE_IN_COMMUNICATION
            audioManager?.isMicrophoneMute = micMuted
            @Suppress("DEPRECATION")
            audioManager?.isSpeakerphoneOn = speakerOn
        }
    }
    DisposableEffect(audioManager) {
        onDispose {
            runCatching {
                audioManager?.isMicrophoneMute = false
                @Suppress("DEPRECATION")
                audioManager?.isSpeakerphoneOn = false
                audioManager?.mode = AudioManager.MODE_NORMAL
            }
        }
    }

    val exitCall: () -> Unit = {
        room?.let { onLeaveOrEndCall(it) }
        onBack()
    }

    BackHandler { exitCall() }

    val previewView = remember { PreviewView(context) }
    LaunchedEffect(isVideoCall, hasCameraPermission, cameraEnabled, useFrontCamera) {
        if (!isVideoCall || !hasCameraPermission || !cameraEnabled) return@LaunchedEffect
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            try {
                val provider = future.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val selector = if (useFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }
                provider.unbindAll()
                provider.bindToLifecycle(lifecycleOwner, selector, preview)
                cameraError = null
            } catch (e: Exception) {
                cameraError = e.localizedMessage
            }
        }, ContextCompat.getMainExecutor(context))
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                ProcessCameraProvider.getInstance(context).get().unbindAll()
            }
        }
    }

    val mins = elapsedSec / 60
    val secs = elapsedSec % 60
    val timerText = String.format("%02d:%02d", mins, secs)
    val peerMap = remember(peers) { peers.associateBy { it.userId } }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0E1514))
    ) {
        if (isVideoCall && hasCameraPermission && cameraEnabled && cameraError == null) {
            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Status Header
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.Black.copy(alpha = 0.55f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = room?.targetName ?: if (isArabic) "مكالمة نوفا" else "Nova Live Call",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = when {
                            room?.status == "ENDED" -> if (isArabic) "انتهت المكالمة" else "Call Ended"
                            isVideoCall -> if (isArabic) "مكالمة فيديو مباشرة • $timerText" else "Live Video Call • $timerText"
                            else -> if (isArabic) "مكالمة صوتية مباشرة • $timerText" else "Live Voice Call • $timerText"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = ForestGreen
                    )
                }
            }

            // Active Participants Grid / Fallback Center
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!hasAudioPermission || (isVideoCall && !hasCameraPermission)) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (isArabic) "مطلوب إذن الكاميرا والميكروفون للمكالمة"
                                else "Camera & Microphone permissions needed for the call",
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall
                            )
                            Button(onClick = {
                                permLauncher.launch(
                                    arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
                                )
                            }) {
                                Text(if (isArabic) "منح الأذونات" else "Grant Permissions")
                            }
                        }
                    }
                }

                val activeIds = room?.activeUids.orEmpty()
                if (activeIds.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        activeIds.forEach { participantUid ->
                            val peer = peerMap[participantUid]
                            val name = peer?.displayName?.ifBlank { null }
                                ?: if (participantUid == room?.hostId) room.hostName
                                else if (participantUid == currentUserId) (if (isArabic) "أنت" else "You")
                                else "Peer"
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color.Black.copy(alpha = 0.6f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    UserAvatarView(
                                        displayName = name,
                                        avatarBase64 = peer?.avatarBase64,
                                        size = 54.dp
                                    )
                                    Text(
                                        text = name,
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // WhatsApp-style Bottom Call Bar
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color.Black.copy(alpha = 0.72f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledIconButton(
                        onClick = { micMuted = !micMuted },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = if (micMuted) Color.White else Color.DarkGray,
                            contentColor = if (micMuted) Color.Black else Color.White
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("call_toggle_mic")
                    ) {
                        Icon(
                            if (micMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                            contentDescription = if (isArabic) "كتم الصوت" else "Mute"
                        )
                    }

                    FilledIconButton(
                        onClick = { speakerOn = !speakerOn },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = if (speakerOn) Color.White else Color.DarkGray,
                            contentColor = if (speakerOn) Color.Black else Color.White
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("call_toggle_speaker")
                    ) {
                        Icon(
                            if (speakerOn) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            contentDescription = if (isArabic) "مكبر الصوت" else "Speaker"
                        )
                    }

                    if (isVideoCall) {
                        FilledIconButton(
                            onClick = { cameraEnabled = !cameraEnabled },
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = if (!cameraEnabled) Color.White else Color.DarkGray,
                                contentColor = if (!cameraEnabled) Color.Black else Color.White
                            ),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                if (cameraEnabled) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                                contentDescription = if (isArabic) "تبديل الكاميرا" else "Toggle Video"
                            )
                        }

                        FilledIconButton(
                            onClick = { useFrontCamera = !useFrontCamera },
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = Color.DarkGray,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                Icons.Rounded.Cameraswitch,
                                contentDescription = if (isArabic) "قلب الكاميرا" else "Switch Camera"
                            )
                        }
                    }

                    FilledIconButton(
                        onClick = exitCall,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .testTag("call_end_button")
                    ) {
                        Icon(Icons.Rounded.CallEnd, contentDescription = if (isArabic) "إنهاء" else "End Call")
                    }
                }
            }
        }
    }
}
