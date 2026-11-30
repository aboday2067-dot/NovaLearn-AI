package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.AdvancedStrings
import com.example.core.AppStrings
import com.example.core.LiveSpeechHelper
import com.example.core.localizedTitle
import com.example.model.DebateMessage
import com.example.model.NovaWorld

@Composable
fun SocraticDebateScreen(
    strings: AppStrings,
    advStrings: AdvancedStrings,
    selectedWorld: NovaWorld,
    messages: List<DebateMessage>,
    logicScore: Int,
    isLoading: Boolean,
    errorText: String?,
    isSpeaking: Boolean,
    speakingId: String?,
    onEnterScreen: (thesis: String) -> Unit,
    onBack: () -> Unit,
    onSelectWorld: (NovaWorld) -> Unit,
    onResetDebate: () -> Unit,
    onSubmitArgument: (thesis: String, argument: String) -> Unit,
    onSaveSynthesis: (thesis: String) -> Unit,
    onSpeakOrStop: (utteranceId: String, text: String) -> Unit,
    voiceAutoSend: Boolean = true,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val starters = remember(strings.isArabic) {
        if (strings.isArabic) {
            listOf(
                "أنظمة RAG تقلل الهلوسة، لكنها تخلق تحيزاً نحو المصادر المسترجعة الأحدث.",
                "التعقيد اللوغاريتمي O(log n) يبرر فرز البيانات دائماً حتى في الجداول الصغيرة.",
                "التركيز على LTV:CAC > 3:1 أهم من سرعة النمو المبكر للمنتجات التعليمية.",
                "زاوية 45° هي المثلى دائماً في المقذوفات حتى مع وجود مقاومة هواء قوية."
            )
        } else {
            listOf(
                "RAG reduces LLM hallucinations, yet introduces bias toward top-ranked retrieval chunks.",
                "O(log n) binary search always justifies pre-sorting, even for small dynamic datasets.",
                "Optimizing LTV:CAC > 3:1 matters more than early user growth for ed-tech sustainability.",
                "A 45° launch angle maximizes range even when strong atmospheric drag acts on the projectile."
            )
        }
    }

    var thesisText by remember(starters) { mutableStateOf(starters.first()) }
    var argumentInput by remember { mutableStateOf("") }
    val context = LocalContext.current
    val speechHelper = remember(context) { LiveSpeechHelper(context.applicationContext) }
    val isListening by speechHelper.isListening.collectAsStateWithLifecycle()
    val partialSpeech by speechHelper.partialText.collectAsStateWithLifecycle()

    DisposableEffect(speechHelper) {
        onDispose { speechHelper.release() }
    }

    LaunchedEffect(Unit) {
        onEnterScreen(thesisText)
    }

    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                if (voiceAutoSend && thesisText.isNotBlank() && !isLoading) {
                    onSubmitArgument(thesisText, spoken)
                } else {
                    argumentInput = if (argumentInput.isBlank()) spoken else "$argumentInput $spoken"
                }
            }
        }
    }

    val launchSpeechOrFallback: () -> Unit = {
        if (isListening) {
            speechHelper.stopListening()
        } else if (speechHelper.isAvailable()) {
            speechHelper.startListening(strings.isArabic) { spoken ->
                if (voiceAutoSend && thesisText.isNotBlank() && !isLoading) {
                    onSubmitArgument(thesisText, spoken)
                } else {
                    argumentInput = if (argumentInput.isBlank()) spoken else "$argumentInput $spoken"
                }
            }
        } else {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (strings.isArabic) "ar-SA" else "en-US")
            }
            runCatching { speechLauncher.launch(intent) }
        }
    }

    val audioPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchSpeechOrFallback()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {
        Surface(
            tonalElevation = 1.dp,
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("debate_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = advStrings.back)
                        }
                        Column {
                            Text(
                                text = advStrings.debateTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = advStrings.debateSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                    }
                    TextButton(
                        onClick = onResetDebate,
                        modifier = Modifier.testTag("debate_reset_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(advStrings.newSessionBtn)
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(NovaWorld.entries) { world ->
                        FilterChip(
                            selected = world == selectedWorld,
                            onClick = { onSelectWorld(world) },
                            label = { Text(world.localizedTitle(strings.isArabic)) },
                            modifier = Modifier.testTag("debate_world_${world.name.lowercase()}")
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(starters) { starter ->
                        FilterChip(
                            selected = thesisText == starter,
                            onClick = {
                                thesisText = starter
                                onResetDebate()
                            },
                            label = { Text(starter.take(36) + "...", maxLines = 1) }
                        )
                    }
                }

                OutlinedTextField(
                    value = thesisText,
                    onValueChange = { thesisText = it },
                    label = { Text(advStrings.thesisLabel) },
                    placeholder = { Text(advStrings.thesisHint) },
                    maxLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("debate_thesis_input")
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${advStrings.logicMeterLabel}: $logicScore%",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LinearProgressIndicator(
                        progress = { logicScore / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                }
            }
        }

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
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Balance, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                            Text(advStrings.emptyDebateHint, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                if (msg.isLearner) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.fillMaxWidth(0.86f)
                        ) {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                } else {
                    val speakingThis = isSpeaking && speakingId == msg.id
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.Gavel, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "${advStrings.counterArgumentLabel} • ${msg.logicScore ?: 0}%",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val spoken = "${msg.counterArgument}. ${msg.evidenceChallenge}"
                                        onSpeakOrStop(msg.id, spoken)
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("debate_speak_${msg.id}")
                                ) {
                                    Icon(
                                        imageVector = if (speakingThis) Icons.Rounded.StopCircle else Icons.Rounded.VolumeUp,
                                        contentDescription = if (speakingThis) strings.stopVoice else strings.listenToNova,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            Text(msg.counterArgument, style = MaterialTheme.typography.bodyMedium)

                            if (msg.evidenceChallenge.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.QuestionAnswer, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                                        Column {
                                            Text(advStrings.evidenceChallengeLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                            Text(msg.evidenceChallenge, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }

                            if (msg.strengthFeedback.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                        Column {
                                            Text(advStrings.strengthFeedbackLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                            Text(msg.strengthFeedback, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }

                            if (msg.synthesisTakeaway.isNotBlank()) {
                                Text(
                                    text = "${advStrings.synthesisTakeawayLabel}: ${msg.synthesisTakeaway}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (isLoading) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    }
                }
            }

            if (!errorText.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorText,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            if (messages.any { !it.isLearner }) {
                item {
                    FilledTonalButton(
                        onClick = { onSaveSynthesis(thesisText) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("debate_save_button")
                    ) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(advStrings.saveDebateBtn)
                    }
                }
            }
        }

        Surface(
            tonalElevation = 3.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (isListening) {
                    Surface(color = MaterialTheme.colorScheme.tertiaryContainer, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = partialSpeech.ifBlank {
                                if (strings.isArabic) "تحدث الآن لتقديم حجتك في المناظرة..." else "Speak your debate argument..."
                            },
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) launchSpeechOrFallback()
                            else audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("debate_voice_input_button")
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = strings.voiceInput,
                            tint = if (isListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                        )
                    }

                OutlinedTextField(
                    value = argumentInput,
                    onValueChange = { argumentInput = it },
                    placeholder = { Text(advStrings.debateInputHint) },
                    maxLines = 3,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("debate_argument_input")
                )

                IconButton(
                    onClick = {
                        val arg = argumentInput.trim()
                        if (arg.isNotEmpty() && thesisText.isNotBlank() && !isLoading) {
                            argumentInput = ""
                            onSubmitArgument(thesisText, arg)
                        }
                    },
                    enabled = argumentInput.isNotBlank() && thesisText.isNotBlank() && !isLoading,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("debate_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = strings.send, tint = MaterialTheme.colorScheme.primary)
                }
            }
            }
        }
    }
}
