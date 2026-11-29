package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ChallengeParticipant
import com.example.model.ChallengeQuestion
import com.example.model.LiveChallengeRoom
import com.example.model.UiState
import com.example.ui.theme.AmberGold
import org.json.JSONArray

@Composable
fun LiveChallengeArenaScreen(
    isArabic: Boolean,
    challenge: LiveChallengeRoom?,
    participantsState: UiState<List<ChallengeParticipant>>,
    currentUserId: String,
    onSubmitProgress: (scorePercent: Int, answeredCount: Int, finished: Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val questions = remember(challenge?.questionsJson) {
        parseQuestions(challenge?.questionsJson)
    }

    var currentIdx by remember(challenge?.id) { mutableIntStateOf(0) }
    var selectedOption by remember(challenge?.id, currentIdx) { mutableStateOf<Int?>(null) }
    var correctCount by remember(challenge?.id) { mutableIntStateOf(0) }
    var finished by remember(challenge?.id) { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = if (isArabic) "رجوع" else "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = challenge?.title ?: if (isArabic) "التحدي المباشر" else "Live Challenge",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${challenge?.topic.orEmpty()} • ${challenge?.hostName.orEmpty()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = AmberGold.copy(alpha = 0.2f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = AmberGold, modifier = Modifier.size(16.dp))
                        Text(
                            text = "${challenge?.participantCount ?: 1}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (challenge == null || questions.isEmpty()) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        } else if (!finished) {
            val q = questions[currentIdx.coerceIn(0, questions.lastIndex)]
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isArabic) "السؤال ${currentIdx + 1} من ${questions.size}"
                                else "Question ${currentIdx + 1} of ${questions.size}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${(correctCount * 100) / questions.size}%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        LinearProgressIndicator(
                            progress = { (currentIdx + 1).toFloat() / questions.size.toFloat() },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = q.question,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        q.options.forEachIndexed { idx, opt ->
                            val isChosen = selectedOption == idx
                            val isRight = idx == q.correctIndex
                            val container = when {
                                selectedOption == null -> MaterialTheme.colorScheme.surfaceVariant
                                isRight -> MaterialTheme.colorScheme.primaryContainer
                                isChosen && !isRight -> MaterialTheme.colorScheme.errorContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                            Surface(
                                onClick = {
                                    if (selectedOption == null) {
                                        selectedOption = idx
                                        if (idx == q.correctIndex) correctCount++
                                        val pct = (correctCount * 100) / questions.size
                                        val isLast = currentIdx == questions.lastIndex
                                        onSubmitProgress(pct, currentIdx + 1, isLast)
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = container,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("live_challenge_option_$idx")
                            ) {
                                Text(
                                    text = opt,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }

                        if (selectedOption != null) {
                            if (q.explanation.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = q.explanation,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    if (currentIdx < questions.lastIndex) {
                                        currentIdx++
                                    } else {
                                        finished = true
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Text(
                                    if (currentIdx < questions.lastIndex) {
                                        if (isArabic) "السؤال التالي" else "Next Question"
                                    } else {
                                        if (isArabic) "عرض النتائج النهائية" else "Finish & View Standings"
                                    }
                                )
                            }
                        }
                    }
                }
            }
        } else {
            val finalScore = (correctCount * 100) / questions.size
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = AmberGold, modifier = Modifier.size(40.dp))
                        Text(
                            text = if (isArabic) "نتيجتك النهائية: $finalScore%" else "Final Score: $finalScore%",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(if (isArabic) "العودة للمجتمع" else "Back to Community")
                        }
                    }
                }
            }
        }

        // Real-Time Firestore Leaderboard
        item {
            Text(
                text = if (isArabic) "لوحة الصدارة المباشرة" else "Live Leaderboard",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        when (participantsState) {
            is UiState.Loading -> {
                item { CircularProgressIndicator(modifier = Modifier.size(24.dp)) }
            }
            is UiState.Error -> {
                item { Text(participantsState.message, color = MaterialTheme.colorScheme.error) }
            }
            is UiState.Success -> {
                val list = participantsState.data
                if (list.isEmpty()) {
                    item {
                        Text(
                            text = if (isArabic) "كن أول من يسجل نقطة في هذا التحدي!" else "Be the first to score in this challenge!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    itemsIndexed(list, key = { _, item -> item.userId }) { index, part ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (part.userId == currentUserId) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = "#${index + 1}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (index == 0) AmberGold else MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = part.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (part.finished) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${part.score}%",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
            else -> Unit
        }
    }
}

private fun parseQuestions(jsonStr: String?): List<ChallengeQuestion> {
    if (jsonStr.isNullOrBlank()) return emptyList()
    return runCatching {
        val arr = JSONArray(jsonStr)
        (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            val optsArr = obj.getJSONArray("options")
            val opts = (0 until optsArr.length()).map { optsArr.getString(it) }
            ChallengeQuestion(
                question = obj.optString("question"),
                options = opts,
                correctIndex = obj.optInt("correctIndex", 0).coerceIn(0, (opts.size - 1).coerceAtLeast(0)),
                explanation = obj.optString("explanation")
            )
        }
    }.getOrDefault(emptyList())
}
