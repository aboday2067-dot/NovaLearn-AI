package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.AppStrings
import com.example.core.LiveSpeechHelper
import com.example.core.localizedDesc
import com.example.core.localizedTitle
import com.example.model.NovaChatMessage
import com.example.model.NovaNote
import com.example.model.NovaRole
import com.example.model.NovaWorld
import com.example.model.UiState

@Composable
fun NovaCompanionScreen(
    strings: AppStrings,
    selectedRole: NovaRole,
    selectedWorld: NovaWorld,
    activeTopic: String,
    messages: List<NovaChatMessage>,
    isStreaming: Boolean,
    chatError: String?,
    notesState: UiState<List<NovaNote>>,
    autoVoiceEnabled: Boolean,
    isSpeaking: Boolean,
    speakingMessageId: String?,
    onToggleAutoVoice: (Boolean) -> Unit,
    onSpeakOrStopMessage: (msgId: String, text: String) -> Unit,
    onSelectRole: (NovaRole) -> Unit,
    onSendMessage: (String) -> Unit,
    onSaveNote: (topic: String, content: String) -> Unit,
    onDeleteNote: (String) -> Unit,
    voiceAutoSend: Boolean = true,
    onToggleVoiceAutoSend: (Boolean) -> Unit = {},
    onOpenMindMap: () -> Unit = {},
    lockedScopeLabel: String? = null,
    modifier: Modifier = Modifier
) {
    var inputText by remember { mutableStateOf("") }
    val context = LocalContext.current
    val speechHelper = remember(context) { LiveSpeechHelper(context.applicationContext) }
    val isListening by speechHelper.isListening.collectAsStateWithLifecycle()
    val partialSpeech by speechHelper.partialText.collectAsStateWithLifecycle()
    val speechError by speechHelper.lastError.collectAsStateWithLifecycle()

    DisposableEffect(speechHelper) {
        onDispose { speechHelper.release() }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                if (voiceAutoSend && !isStreaming) {
                    onSendMessage(spoken)
                } else {
                    inputText = if (inputText.isBlank()) spoken else "$inputText $spoken"
                }
            }
        }
    }

    val launchSpeechOrFallback: () -> Unit = {
        if (isListening) {
            speechHelper.stopListening()
        } else if (speechHelper.isAvailable()) {
            speechHelper.startListening(strings.isArabic) { spoken ->
                if (voiceAutoSend && !isStreaming) {
                    onSendMessage(spoken)
                } else {
                    inputText = if (inputText.isBlank()) spoken else "$inputText $spoken"
                }
            }
        } else {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (strings.isArabic) "ar-SA" else "en-US")
            }
            if (intent.resolveActivity(context.packageManager) != null) {
                speechLauncher.launch(intent)
            }
        }
    }

    val audioPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchSpeechOrFallback()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Role Selector Header (Teacher / Guide / Partner)
        Surface(
            tonalElevation = 1.dp,
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(NovaRole.entries) { role ->
                        FilterChip(
                            selected = role == selectedRole,
                            onClick = { onSelectRole(role) },
                            label = { Text(role.localizedTitle(strings.isArabic)) },
                            modifier = Modifier.testTag("nova_role_${role.name.lowercase()}")
                        )
                    }
                    item {
                        FilterChip(
                            selected = autoVoiceEnabled,
                            onClick = { onToggleAutoVoice(!autoVoiceEnabled) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.RecordVoiceOver,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(strings.novaAutoVoiceLabel) },
                            modifier = Modifier.testTag("nova_auto_voice_toggle")
                        )
                    }
                    item {
                        FilterChip(
                            selected = voiceAutoSend,
                            onClick = { onToggleVoiceAutoSend(!voiceAutoSend) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(if (strings.isArabic) "إرسال صوتي تلقائي" else "Auto-Send Mic")
                            },
                            modifier = Modifier.testTag("nova_voice_autosend_toggle")
                        )
                    }
                }
                Text(
                    text = "${selectedRole.localizedTitle(strings.isArabic)}: ${selectedRole.localizedDesc(strings.isArabic)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!lockedScopeLabel.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth().testTag("nova_locked_scope_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (strings.isArabic) "مقيد بالمنهج المختار: $lockedScopeLabel"
                                else "Strict Curriculum Lock: $lockedScopeLabel",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }

        // Conversation + Saved Nova Notes
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_nova_avatar),
                                    contentDescription = "Nova",
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                                Column {
                                    Text(
                                        text = if (strings.isArabic) "أهلاً بك! أنا نوفا" else "Hi! I'm Nova",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${selectedWorld.localizedTitle(strings.isArabic)} • $activeTopic",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Text(
                                text = if (strings.isArabic) {
                                    "اسألني كمعلم أو مرشد أو شريك تفكير! جرّب أحد الاقتراحات:"
                                } else {
                                    "Ask me in Teacher, Guide, or Partner mode! Try a starter prompt:"
                                },
                                style = MaterialTheme.typography.bodyMedium
                            )
                            val starters = if (strings.isArabic) {
                                listOf(
                                    "اشرح لي $activeTopic بمثال من الحياة اليومية",
                                    "ما أهم الأخطاء الشائعة في $activeTopic؟",
                                    "اختبر فهمي بسؤال قصير خطوة بخطوة"
                                )
                            } else {
                                listOf(
                                    "Explain $activeTopic with an everyday analogy",
                                    "What misconceptions should I watch out for in $activeTopic?",
                                    "Challenge me step-by-step on $activeTopic"
                                )
                            }
                            starters.forEachIndexed { idx, prompt ->
                                Surface(
                                    onClick = { onSendMessage(prompt) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("nova_starter_prompt_$idx")
                                ) {
                                    Text(
                                        text = prompt,
                                        modifier = Modifier.padding(12.dp),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (msg.isUser) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = if (msg.isUser) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth(0.9f)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (!msg.isUser) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Nova (${msg.role.localizedTitle(strings.isArabic)})",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                    if (!msg.isStreaming && msg.text.isNotBlank()) {
                                        val isThisSpeaking = isSpeaking && speakingMessageId == msg.id
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = { onSpeakOrStopMessage(msg.id, msg.text) },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("speak_nova_reply_${msg.id}")
                                            ) {
                                                Icon(
                                                    imageVector = if (isThisSpeaking) Icons.Rounded.StopCircle else Icons.Rounded.VolumeUp,
                                                    contentDescription = if (isThisSpeaking) strings.stopVoice else strings.listenToNova,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            TextButton(
                                                onClick = { onSaveNote(activeTopic, msg.text) },
                                                modifier = Modifier.testTag("save_nova_reply_${msg.id}")
                                            ) {
                                                Icon(
                                                    Icons.Rounded.BookmarkAdd,
                                                    contentDescription = strings.saveToNotes,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(strings.saveToNotes, style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }
                            if (msg.text.isBlank() && msg.isStreaming) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Text(text = msg.text, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            if (chatError != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = chatError,
                            modifier = Modifier.padding(14.dp),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            val savedNotes = (notesState as? UiState.Success)?.data.orEmpty()
            if (savedNotes.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = strings.savedNotesHeader,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(savedNotes, key = { it.id }) { note ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${note.topic} • ${NovaRole.fromRaw(note.role).localizedTitle(strings.isArabic)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { onDeleteNote(note.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete)
                                }
                            }
                            Text(
                                text = note.content,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 4
                            )
                        }
                    }
                }
            }
        }

        // Quick Friend & Teacher Actions + Input Bar
        Surface(
            tonalElevation = 4.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        AssistChip(
                            onClick = {
                                if (!isStreaming) {
                                    onSendMessage(
                                        if (strings.isArabic) "اختبر فهمي الآن بسؤال تفاعلي حول $activeTopic وانتظر إجابتي لتصححها لي"
                                        else "Quiz me right now with an interactive question on $activeTopic and wait for my answer!"
                                    )
                                }
                            },
                            leadingIcon = { Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(strings.chipQuizMe) },
                            modifier = Modifier.testTag("nova_quick_quiz_chip")
                        )
                    }
                    item {
                        AssistChip(
                            onClick = {
                                if (!isStreaming) {
                                    onSendMessage(
                                        if (strings.isArabic) "تحدث معي كصديقي الذكي: لدي فكرة حول $activeTopic وأريد أن نناقشها ونطورها معاً!"
                                        else "Talk with me like a study friend: I want to brainstorm and share ideas about $activeTopic together!"
                                    )
                                }
                            },
                            leadingIcon = { Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(strings.chipShareIdea) },
                            modifier = Modifier.testTag("nova_quick_idea_chip")
                        )
                    }
                    item {
                        AssistChip(
                            onClick = {
                                if (!isStreaming) {
                                    onSendMessage(
                                        if (strings.isArabic) "راجع معي كل دروسي المنجزة والمتبقية ودرجاتي، واقترح لي خطوة المتابعة القادمة."
                                        else "Review all my completed and remaining lessons plus my scores, and tell me what we should tackle next!"
                                    )
                                }
                            },
                            leadingIcon = { Icon(Icons.Rounded.Timeline, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(strings.chipReviewProgress) },
                            modifier = Modifier.testTag("nova_quick_progress_chip")
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenMindMap,
                            leadingIcon = { Icon(Icons.Rounded.AccountTree, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(if (strings.isArabic) "خريطة ذهنية" else "Mind Map") },
                            modifier = Modifier.testTag("nova_quick_mindmap_chip")
                        )
                    }
                }
                if (isListening || !speechError.isNullOrBlank()) {
                    Surface(
                        color = if (isListening) MaterialTheme.colorScheme.tertiaryContainer
                        else MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = when {
                                isListening && partialSpeech.isNotBlank() -> partialSpeech
                                isListening -> if (strings.isArabic) "أستمع إليك الآن... تحدث مع نوفا" else "Listening... Speak to Nova"
                                else -> speechError.orEmpty()
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isListening) MaterialTheme.colorScheme.onTertiaryContainer
                            else MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }
                Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text(strings.askNovaHint) },
                    shape = RoundedCornerShape(20.dp),
                    maxLines = 3,
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) {
                                    launchSpeechOrFallback()
                                } else {
                                    audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("nova_voice_input_button")
                        ) {
                            Icon(
                                imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = strings.voiceInput,
                                tint = if (isListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nova_chat_input")
                )

                Surface(
                    onClick = {
                        val toSend = inputText
                        inputText = ""
                        onSendMessage(toSend)
                    },
                    enabled = !isStreaming && inputText.isNotBlank(),
                    shape = CircleShape,
                    color = if (!isStreaming && inputText.isNotBlank()) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("nova_chat_send_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isStreaming) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = strings.send,
                                tint = if (inputText.isNotBlank()) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            }
        }
    }
}
