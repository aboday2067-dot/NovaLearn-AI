package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.AvatarImageProcessor
import com.example.core.VoiceNoteAudioHelper
import com.example.model.ChatMessageType
import com.example.model.LiveCallRoom
import com.example.model.UiState
import com.example.model.WhatsAppMessage
import com.example.ui.components.UserAvatarView
import com.example.ui.theme.ForestGreen
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WhatsAppChatRoomScreen(
    isArabic: Boolean,
    isGroup: Boolean,
    targetId: String,
    roomTitle: String,
    currentUserId: String,
    messagesState: UiState<List<WhatsAppMessage>>,
    activeCallForRoom: LiveCallRoom?,
    isNovaReplying: Boolean = false,
    onBack: () -> Unit,
    onSendText: (text: String, replyTo: WhatsAppMessage?) -> Unit,
    onSendVoiceNote: (durationSec: Int, audioBase64: String) -> Unit,
    onSendImage: (uri: Uri, caption: String, replyTo: WhatsAppMessage?) -> Unit = { _, _, _ -> },
    onAskNovaInChat: (prompt: String) -> Unit = {},
    onStartAudioCall: () -> Unit,
    onStartVideoCall: () -> Unit,
    onJoinActiveCall: (LiveCallRoom) -> Unit,
    onOpenChallenge: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val voiceHelper = remember(context) { VoiceNoteAudioHelper(context.applicationContext) }
    val isRecording by voiceHelper.isRecording.collectAsStateWithLifecycle()
    val playingMessageId by voiceHelper.playingMessageId.collectAsStateWithLifecycle()
    var recordSeconds by remember { mutableIntStateOf(0) }
    var draftText by remember { mutableStateOf("") }
    var micError by remember { mutableStateOf<String?>(null) }
    var replyTarget by remember { mutableStateOf<WhatsAppMessage?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val caption = draftText.trim()
            val reply = replyTarget
            draftText = ""
            replyTarget = null
            onSendImage(uri, caption, reply)
        }
    }

    DisposableEffect(voiceHelper) {
        onDispose { voiceHelper.release() }
    }

    BackHandler {
        voiceHelper.release()
        onBack()
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordSeconds = 0
            while (isRecording && recordSeconds < 21) {
                delay(1000L)
                recordSeconds++
                if (recordSeconds >= 20) {
                    val recorded = voiceHelper.stopRecording()
                    if (recorded != null) {
                        onSendVoiceNote(recorded.first, recorded.second)
                    }
                    break
                }
            }
        }
    }

    val recordPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micError = null
            if (!voiceHelper.startRecording()) {
                micError = if (isArabic) "تعذر تشغيل الميكروفون على هذا الجهاز" else "Unable to start microphone"
            }
        } else {
            micError = if (isArabic) "يرجى منح إذن الميكروفون لتسجيل رسالة صوتية" else "Microphone permission required for voice notes"
        }
    }

    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    val listState = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // WhatsApp-style Header
        Surface(
            tonalElevation = 3.dp,
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = {
                        voiceHelper.release()
                        onBack()
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("chat_room_back")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = if (isArabic) "رجوع" else "Back")
                }

                UserAvatarView(displayName = roomTitle, avatarBase64 = null, size = 40.dp)

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = roomTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            isGroup && isArabic -> "مجموعة دراسية حية"
                            isGroup -> "Live Study Group"
                            isArabic -> "دردشة فردية مشفرة"
                            else -> "Direct Peer Chat"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                IconButton(
                    onClick = {
                        val q = draftText.trim()
                        draftText = ""
                        onAskNovaInChat(q)
                    },
                    enabled = !isNovaReplying,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("chat_room_ask_nova")
                ) {
                    if (isNovaReplying) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = if (isArabic) "اسأل @نوفا" else "Ask @Nova",
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
                IconButton(
                    onClick = onStartAudioCall,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("chat_room_audio_call")
                ) {
                    Icon(
                        Icons.Rounded.Call,
                        contentDescription = if (isArabic) "مكالمة صوتية" else "Voice Call",
                        tint = ForestGreen
                    )
                }
                IconButton(
                    onClick = onStartVideoCall,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("chat_room_video_call")
                ) {
                    Icon(
                        Icons.Rounded.Videocam,
                        contentDescription = if (isArabic) "مكالمة فيديو" else "Video Call",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Active Ringing / Live Call Join Banner
        if (activeCallForRoom != null && activeCallForRoom.status != "ENDED") {
            Surface(
                color = ForestGreen.copy(alpha = 0.16f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) {
                                if (activeCallForRoom.callType == "VIDEO") "مكالمة فيديو جارية الآن" else "مكالمة صوتية جارية الآن"
                            } else {
                                if (activeCallForRoom.callType == "VIDEO") "Live Video Call in progress" else "Live Voice Call in progress"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = ForestGreen
                        )
                        Text(
                            text = "${activeCallForRoom.hostName} • ${activeCallForRoom.activeUids.size} ${if (isArabic) "مشارك" else "active"}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Button(
                        onClick = { onJoinActiveCall(activeCallForRoom) },
                        colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(if (isArabic) "انضمام" else "Join")
                    }
                }
            }
        }

        // Message Feed
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (messagesState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                        Text(messagesState.message, color = MaterialTheme.colorScheme.error)
                    }
                }
                else -> {
                    if (messages.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = if (isArabic) {
                                    "ابدأ المحادثة الآن برسالة نصية، تسجيل صوتي، أو مكالمة مرئية!"
                                } else {
                                    "Start chatting with text, voice notes, or a live audio/video call!"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(messages, key = { it.id }) { msg ->
                                WhatsAppBubble(
                                    msg = msg,
                                    isMine = msg.senderId == currentUserId,
                                    isGroup = isGroup,
                                    isArabic = isArabic,
                                    isPlayingVoice = playingMessageId == msg.id,
                                    onReply = { replyTarget = msg },
                                    onToggleVoiceNote = {
                                        voiceHelper.playOrStopBase64(msg.id, msg.audioBase64)
                                    },
                                    onOpenChallenge = { cid -> onOpenChallenge(cid) }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (micError != null) {
            Surface(color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = micError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }

        // Reply Quote Preview Banner
        replyTarget?.let { target ->
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) "رد على ${target.senderName}" else "Replying to ${target.senderName}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = target.text.ifBlank { if (isArabic) "رسالة وسائط" else "Media message" },
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { replyTarget = null },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = if (isArabic) "إلغاء الرد" else "Cancel reply")
                    }
                }
            }
        }

        // Composer Bar
        Surface(tonalElevation = 4.dp, color = MaterialTheme.colorScheme.surfaceContainer) {
            if (isRecording) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.error)
                        )
                        Text(
                            text = if (isArabic) "جاري تسجيل رسالة صوتية... ${recordSeconds}ث / 20ث"
                            else "Recording voice note... ${recordSeconds}s / 20s",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IconButton(
                            onClick = { voiceHelper.cancelRecording() },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = if (isArabic) "إلغاء" else "Cancel")
                        }
                        FilledIconButton(
                            onClick = {
                                val recorded = voiceHelper.stopRecording()
                                if (recorded != null) {
                                    onSendVoiceNote(recorded.first, recorded.second)
                                }
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = if (isArabic) "إرسال" else "Send")
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("whatsapp_photo_button")
                    ) {
                        Icon(
                            Icons.Rounded.Image,
                            contentDescription = if (isArabic) "إرسال صورة مسألة" else "Send problem photo",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    OutlinedTextField(
                        value = draftText,
                        onValueChange = { draftText = it },
                        placeholder = {
                            Text(if (isArabic) "رسالة... أو اكتب @نوفا" else "Message or @Nova...")
                        },
                        maxLines = 4,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("whatsapp_message_input")
                    )

                    if (draftText.isNotBlank()) {
                        FilledIconButton(
                            onClick = {
                                val txt = draftText
                                val rep = replyTarget
                                draftText = ""
                                replyTarget = null
                                onSendText(txt, rep)
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("whatsapp_send_text_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = if (isArabic) "إرسال" else "Send")
                        }
                    } else {
                        FilledIconButton(
                            onClick = {
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) {
                                    micError = null
                                    if (!voiceHelper.startRecording()) {
                                        micError = if (isArabic) "تعذر بدء التسجيل الصوتي" else "Microphone unavailable"
                                    }
                                } else {
                                    recordPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("whatsapp_mic_button")
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = if (isArabic) "رسالة صوتية" else "Record voice note")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WhatsAppBubble(
    msg: WhatsAppMessage,
    isMine: Boolean,
    isGroup: Boolean,
    isArabic: Boolean,
    isPlayingVoice: Boolean,
    onReply: () -> Unit,
    onToggleVoiceNote: () -> Unit,
    onOpenChallenge: (String) -> Unit
) {
    val msgType = ChatMessageType.fromRaw(msg.messageType)
    val bubbleColor = when {
        msg.aiMentorReply -> MaterialTheme.colorScheme.tertiaryContainer
        msgType == ChatMessageType.CALL_EVENT -> MaterialTheme.colorScheme.secondaryContainer
        isMine -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val timeFormatted = remember(msg.createdAt) {
        val millis = msg.createdAt?.toDate()?.time ?: System.currentTimeMillis()
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(millis))
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (msgType == ChatMessageType.CALL_EVENT) {
            Arrangement.Center
        } else if (isMine) {
            Arrangement.End
        } else {
            Arrangement.Start
        }
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isMine) 16.dp else 4.dp,
                bottomEnd = if (isMine) 4.dp else 16.dp
            ),
            color = bubbleColor,
            tonalElevation = 1.dp,
            modifier = Modifier.widthIn(max = 304.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if ((isGroup || !isMine || msg.aiMentorReply) && msgType != ChatMessageType.CALL_EVENT) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (msg.aiMentorReply) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = msg.senderName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (msg.aiMentorReply) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Quoted Reply Snippet
                if (!msg.replyToSenderName.isNullOrBlank() && !msg.replyToPreview.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                            Text(
                                text = msg.replyToSenderName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = msg.replyToPreview,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                when (msgType) {
                    ChatMessageType.IMAGE -> {
                        val bmp = remember(msg.imageBase64) {
                            AvatarImageProcessor.decodeAvatarBitmap(msg.imageBase64)
                        }
                        if (bmp != null) {
                            Image(
                                bitmap = bmp,
                                contentDescription = msg.text.ifBlank { "Shared image" },
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 220.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }
                        if (msg.text.isNotBlank()) {
                            Text(text = msg.text, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    ChatMessageType.VOICE_NOTE -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = onToggleVoiceNote,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = if (isPlayingVoice) Icons.Rounded.StopCircle else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlayingVoice) "Stop" else "Play",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column {
                                Text(
                                    text = if (isArabic) "ملاحظة صوتية" else "Voice Note",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${msg.durationSec.coerceAtLeast(1)}s",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    ChatMessageType.CHALLENGE_INVITE -> {
                        Text(text = msg.text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        val cid = msg.challengeId
                        if (!cid.isNullOrBlank()) {
                            TextButton(onClick = { onOpenChallenge(cid) }) {
                                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isArabic) "دخول التحدي المباشر" else "Enter Live Challenge")
                            }
                        }
                    }
                    else -> {
                        Text(
                            text = msg.text,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (msgType != ChatMessageType.CALL_EVENT) {
                        IconButton(
                            onClick = onReply,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Reply,
                                contentDescription = if (isArabic) "رد" else "Reply",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = timeFormatted,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isMine && msgType != ChatMessageType.CALL_EVENT) {
                        Icon(
                            Icons.Rounded.DoneAll,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = Color(0xFF00897B)
                        )
                    }
                }
            }
        }
    }
}
