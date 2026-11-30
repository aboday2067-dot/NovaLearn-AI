package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.localizedTitle
import com.example.model.ExamResultSummary
import com.example.model.NovaCatalog
import com.example.model.NovaWorld
import com.example.model.TimedExamPack
import com.example.model.UiState
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay

@Composable
fun FlashcardsAndExamScreen(
    isArabic: Boolean,
    selectedWorld: NovaWorld,
    initialTopic: String,
    packState: UiState<TimedExamPack>,
    lastExamSummary: ExamResultSummary?,
    onLoadPack: (world: NovaWorld, topic: String) -> Unit,
    onSubmitTimedExam: (
        world: NovaWorld,
        title: String,
        correctCount: Int,
        totalCount: Int,
        elapsedSeconds: Int,
        weakTopics: List<String>
    ) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var activeTopic by remember(initialTopic) { mutableStateOf(initialTopic) }
    var activeWorld by remember(selectedWorld) { mutableStateOf(selectedWorld) }
    var isExamMode by remember { mutableStateOf(false) }

    LaunchedEffect(activeWorld, activeTopic) {
        if (packState is UiState.Idle) {
            onLoadPack(activeWorld, activeTopic)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("flashcards_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = if (isArabic) "رجوع" else "Back")
                    }
                    Column {
                        Text(
                            text = if (isArabic) "البطاقات والامتحان المؤقت" else "Flashcards & Timed Exam",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${activeWorld.localizedTitle(isArabic)} • $activeTopic",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                IconButton(
                    onClick = { onLoadPack(activeWorld, activeTopic) },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("flashcards_reload_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = if (isArabic) "توليد جديد" else "Regenerate")
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(NovaCatalog.lessons.take(8)) { lesson ->
                    val title = if (isArabic) lesson.titleAr else lesson.titleEn
                    FilterChip(
                        selected = activeTopic == title,
                        onClick = {
                            activeTopic = title
                            activeWorld = lesson.world
                            isExamMode = false
                            onLoadPack(lesson.world, title)
                        },
                        label = { Text(title, maxLines = 1) }
                    )
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = !isExamMode,
                    onClick = { isExamMode = false },
                    leadingIcon = { Icon(Icons.Rounded.Style, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(if (isArabic) "البطاقات الذكية" else "Flashcards") },
                    modifier = Modifier.weight(1f).testTag("tab_flashcards_mode")
                )
                FilterChip(
                    selected = isExamMode,
                    onClick = { isExamMode = true },
                    leadingIcon = { Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(if (isArabic) "امتحان مؤقت" else "Timed Exam") },
                    modifier = Modifier.weight(1f).testTag("tab_timed_exam_mode")
                )
            }
        }

        when (packState) {
            is UiState.Loading, UiState.Idle, is UiState.Streaming -> {
                item {
                    Box(modifier = Modifier.fillMaxWidth().height(220.dp), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = if (isArabic) "يُحضّر نوفا البطاقات وأسئلة الامتحان المؤقت..." else "Nova is crafting flashcards & timed exam...",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(packState.message, color = MaterialTheme.colorScheme.onErrorContainer)
                            Button(onClick = { onLoadPack(activeWorld, activeTopic) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text(if (isArabic) "إعادة المحاولة" else "Retry")
                            }
                        }
                    }
                }
            }
            is UiState.Success -> {
                val pack = packState.data
                if (!isExamMode) {
                    item {
                        FlashcardDeckSection(
                            isArabic = isArabic,
                            pack = pack,
                            onSwitchToExam = { isExamMode = true }
                        )
                    }
                } else {
                    item {
                        TimedExamSection(
                            isArabic = isArabic,
                            pack = pack,
                            summary = lastExamSummary,
                            onSubmit = { correct, total, elapsed, weak ->
                                onSubmitTimedExam(activeWorld, pack.title, correct, total, elapsed, weak)
                            },
                            onRetryNewPack = {
                                isExamMode = false
                                onLoadPack(activeWorld, activeTopic)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FlashcardDeckSection(
    isArabic: Boolean,
    pack: TimedExamPack,
    onSwitchToExam: () -> Unit
) {
    val cards = pack.flashcards
    if (cards.isEmpty()) {
        Text(if (isArabic) "لا توجد بطاقات متاحة" else "No flashcards generated.")
        return
    }
    var currentIdx by remember(pack) { mutableIntStateOf(0) }
    var flipped by remember(pack, currentIdx) { mutableStateOf(false) }
    val card = cards[currentIdx.coerceIn(0, cards.lastIndex)]

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LinearProgressIndicator(
            progress = { (currentIdx + 1).toFloat() / cards.size.toFloat() },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp))
        )
        Text(
            text = "${currentIdx + 1} / ${cards.size}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )

        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (flipped) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerHigh
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 220.dp)
                .clickable { flipped = !flipped }
                .testTag("flashcard_flip_surface")
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Flip, contentDescription = null, modifier = Modifier.size(14.dp))
                        Text(
                            text = if (flipped) {
                                if (isArabic) "الإجابة والشرح (انقر للقلب)" else "Answer (tap to flip)"
                            } else {
                                if (isArabic) "السؤال / المفهوم (انقر للكشف)" else "Concept / Prompt (tap to reveal)"
                            },
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (flipped) card.back else card.front,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                if (card.hint.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = AmberGold, modifier = Modifier.size(16.dp))
                            Text(card.hint, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = {
                    if (currentIdx > 0) {
                        currentIdx--
                        flipped = false
                    }
                },
                enabled = currentIdx > 0,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Text(if (isArabic) "السابق" else "Previous")
            }
            Button(
                onClick = {
                    if (currentIdx < cards.lastIndex) {
                        currentIdx++
                        flipped = false
                    } else {
                        onSwitchToExam()
                    }
                },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("flashcard_next_button")
            ) {
                Text(
                    if (currentIdx < cards.lastIndex) {
                        if (isArabic) "التالي" else "Next Card"
                    } else {
                        if (isArabic) "ابدأ الامتحان المؤقت" else "Start Timed Exam"
                    }
                )
            }
        }
    }
}

@Composable
private fun TimedExamSection(
    isArabic: Boolean,
    pack: TimedExamPack,
    summary: ExamResultSummary?,
    onSubmit: (correctCount: Int, totalCount: Int, elapsedSeconds: Int, weakTopics: List<String>) -> Unit,
    onRetryNewPack: () -> Unit
) {
    val totalSeconds = remember(pack) { (pack.durationMinutes.coerceIn(2, 15)) * 60 }
    var remainingSec by remember(pack) { mutableIntStateOf(totalSeconds) }
    var examSubmitted by remember(pack) { mutableStateOf(false) }
    val selectedAnswers = remember(pack) { mutableStateMapOf<Int, Int>() }

    fun finishExam() {
        if (examSubmitted) return
        examSubmitted = true
        val questions = pack.questions
        var correct = 0
        val weak = mutableListOf<String>()
        questions.forEachIndexed { idx, q ->
            if (selectedAnswers[idx] == q.correctIndex) {
                correct++
            } else {
                weak += q.question.take(70)
            }
        }
        onSubmit(correct, questions.size, (totalSeconds - remainingSec).coerceAtLeast(1), weak)
    }

    LaunchedEffect(pack, examSubmitted) {
        while (!examSubmitted && remainingSec > 0) {
            delay(1000L)
            remainingSec--
            if (remainingSec == 0) {
                finishExam()
            }
        }
    }

    val mins = remainingSec / 60
    val secs = remainingSec % 60
    val timerFormatted = String.format("%02d:%02d", mins, secs)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (remainingSec <= 30) MaterialTheme.colorScheme.errorContainer
            else MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = if (remainingSec <= 30) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (isArabic) "الوقت المتبقي" else "Time Remaining",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = timerFormatted,
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (remainingSec <= 30) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }
        }

        if (summary != null && examSubmitted) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (summary.scorePercent >= 70) ForestGreen.copy(alpha = 0.16f)
                    else MaterialTheme.colorScheme.tertiaryContainer
                )
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isArabic) "النتيجة النهائية: ${summary.scorePercent}%" else "Final Score: ${summary.scorePercent}%",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isArabic) {
                            "أجبت بشكل صحيح على ${summary.correctCount} من ${summary.totalCount} في ${summary.elapsedSeconds} ثانية."
                        } else {
                            "Answered ${summary.correctCount} of ${summary.totalCount} correctly in ${summary.elapsedSeconds}s."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedButton(onClick = onRetryNewPack, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(if (isArabic) "توليد امتحان جديد" else "Generate New Exam")
                    }
                }
            }
        }

        pack.questions.forEachIndexed { qIdx, q ->
            val picked = selectedAnswers[qIdx]
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${qIdx + 1}. ${q.question}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    q.options.forEachIndexed { optIdx, opt ->
                        val isSelected = picked == optIdx
                        val isCorrect = optIdx == q.correctIndex
                        val bg = when {
                            examSubmitted && isCorrect -> ForestGreen.copy(alpha = 0.16f)
                            examSubmitted && isSelected && !isCorrect -> MaterialTheme.colorScheme.errorContainer
                            isSelected -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surface
                        }
                        Surface(
                            onClick = { if (!examSubmitted) selectedAnswers[qIdx] = optIdx },
                            shape = RoundedCornerShape(12.dp),
                            color = bg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = isSelected, onClick = { if (!examSubmitted) selectedAnswers[qIdx] = optIdx })
                                Spacer(Modifier.width(4.dp))
                                Text(opt, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    if (examSubmitted && q.explanation.isNotBlank()) {
                        Text(
                            text = q.explanation,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        if (!examSubmitted) {
            Button(
                onClick = { finishExam() },
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("submit_timed_exam_button")
            ) {
                Text(if (isArabic) "إنهاء وتصحيح الامتحان الآن" else "Finish & Grade Exam")
            }
        }
    }
}
