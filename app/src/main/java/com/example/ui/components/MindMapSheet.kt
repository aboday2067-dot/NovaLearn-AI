package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.MindMapGraph
import com.example.model.UiState
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MindMapSheet(
    isArabic: Boolean,
    topic: String,
    state: UiState<MindMapGraph>,
    isSpeaking: Boolean,
    speakingId: String?,
    onSpeakOrStop: (utteranceId: String, text: String) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedBranchIndex by remember { mutableIntStateOf(0) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.AccountTree, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(
                            text = if (isArabic) "خريطة نوفا الذهنية" else "Nova Visual Mind Map",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = topic,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onRetry,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("mindmap_refresh_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = if (isArabic) "تحديث" else "Regenerate")
                }
            }

            when (state) {
                is UiState.Loading, UiState.Idle, is UiState.Streaming -> {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = if (isArabic) "يرسم نوفا الخريطة الذهنية التفاعلية..." else "Nova is mapping core concepts...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                is UiState.Error -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(state.message, color = MaterialTheme.colorScheme.onErrorContainer)
                            Button(
                                onClick = onRetry,
                                modifier = Modifier.heightIn(min = 48.dp).testTag("mindmap_retry_button")
                            ) {
                                Text(if (isArabic) "إعادة المحاولة" else "Retry")
                            }
                        }
                    }
                }
                is UiState.Success -> {
                    val graph = state.data
                    val branches = graph.branches
                    val safeIdx = selectedBranchIndex.coerceIn(0, (branches.size - 1).coerceAtLeast(0))
                    val primaryColor = MaterialTheme.colorScheme.primary
                    val secondaryColor = MaterialTheme.colorScheme.secondary
                    val tertiaryColor = MaterialTheme.colorScheme.tertiary
                    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerHighest

                    val mindMapUtteranceId = "mindmap_${graph.centerTopic}"
                    val isThisSpeaking = isSpeaking && speakingId == mindMapUtteranceId

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier.fillMaxWidth().height(210.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val cx = size.width / 2f
                                    val cy = size.height / 2f
                                    val radius = min(size.width, size.height) * 0.36f
                                    val palette = listOf(primaryColor, secondaryColor, tertiaryColor)

                                    val count = branches.size.coerceAtLeast(1)
                                    for (i in 0 until count) {
                                        val angle = (-Math.PI / 2.0) + (2.0 * Math.PI * i / count)
                                        val bx = cx + (radius * cos(angle)).toFloat()
                                        val by = cy + (radius * sin(angle)).toFloat()
                                        val col = palette[i % palette.size]
                                        val selected = i == safeIdx
                                        drawLine(
                                            color = col.copy(alpha = if (selected) 0.95f else 0.4f),
                                            start = Offset(cx, cy),
                                            end = Offset(bx, by),
                                            strokeWidth = if (selected) 6f else 3f,
                                            cap = StrokeCap.Round
                                        )
                                        drawCircle(
                                            color = if (selected) col else col.copy(alpha = 0.35f),
                                            radius = if (selected) 26f else 19f,
                                            center = Offset(bx, by)
                                        )
                                        drawCircle(
                                            color = surfaceColor,
                                            radius = if (selected) 10f else 8f,
                                            center = Offset(bx, by)
                                        )
                                    }

                                    drawCircle(
                                        color = primaryColor,
                                        radius = 36f,
                                        center = Offset(cx, cy)
                                    )
                                    drawCircle(
                                        color = Color.White.copy(alpha = 0.2f),
                                        radius = 44f,
                                        center = Offset(cx, cy)
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    Text(
                                        text = graph.centerTopic,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            if (graph.summary.isNotBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = graph.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            val script = buildString {
                                                append(graph.centerTopic).append(". ").append(graph.summary).append(". ")
                                                branches.forEach { b -> append(b.title).append(": ").append(b.detail).append(". ") }
                                            }
                                            onSpeakOrStop(mindMapUtteranceId, script)
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize().testTag("mindmap_speak_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isThisSpeaking) Icons.Rounded.StopCircle else Icons.Rounded.VolumeUp,
                                            contentDescription = if (isArabic) "استمع" else "Listen",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    branches.forEachIndexed { idx, branch ->
                        val isSelected = idx == safeIdx
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                else MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedBranchIndex = idx }
                                .testTag("mindmap_branch_$idx")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${idx + 1}. ${branch.title}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                if (branch.detail.isNotBlank()) {
                                    Text(
                                        text = branch.detail,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                if (branch.subNodes.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        branch.subNodes.forEach { sub ->
                                            AssistChip(
                                                onClick = { selectedBranchIndex = idx },
                                                label = { Text(sub, style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(if (isArabic) "إغلاق" else "Close")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
