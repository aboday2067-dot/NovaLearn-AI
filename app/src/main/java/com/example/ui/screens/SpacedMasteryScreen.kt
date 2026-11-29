package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AdvancedStrings
import com.example.core.AppStrings
import com.example.core.label
import com.example.core.localizedTitle
import com.example.data.SpacedMasteryEngine
import com.example.model.LessonCatalogItem
import com.example.model.LessonProgress
import com.example.model.NovaWorld
import com.example.model.PracticeRecord
import com.example.model.ReviewUrgency
import com.example.model.UiState
import com.example.model.WorldMasteryPoint
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.NovaPurple
import com.example.ui.theme.SkyBlue

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpacedMasteryScreen(
    strings: AppStrings,
    advStrings: AdvancedStrings,
    progressState: UiState<List<LessonProgress>>,
    recordsState: UiState<List<PracticeRecord>>,
    isSpeaking: Boolean,
    speakingId: String?,
    onAutoBriefPlan: (overallMastery: Int, topLessonTitle: String?, topReason: String?, dailyMinutes: Int) -> Unit,
    onBack: () -> Unit,
    onOpenLesson: (LessonCatalogItem) -> Unit,
    onStartQuickDrill: (NovaWorld, String) -> Unit,
    onSpeakOrStop: (utteranceId: String, text: String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val progressList = (progressState as? UiState.Success)?.data.orEmpty()
    val records = (recordsState as? UiState.Success)?.data.orEmpty()

    val worldPoints = remember(progressList, records) {
        SpacedMasteryEngine.buildWorldMastery(progressList, records)
    }
    val reviewQueue = remember(progressList, records) {
        SpacedMasteryEngine.buildReviewQueue(progressList, records)
    }

    val topDailyItems = remember(reviewQueue) { reviewQueue.take(3) }
    val totalDailyMinutes = remember(topDailyItems) { topDailyItems.sumOf { it.recommendedMinutes } }
    val overallMastery = remember(worldPoints) {
        if (worldPoints.isEmpty()) 0 else worldPoints.sumOf { it.masteryPercent } / worldPoints.size
    }

    var briefedOnce by remember { mutableStateOf(false) }
    LaunchedEffect(progressState, recordsState) {
        if (!briefedOnce && progressState !is UiState.Loading && recordsState !is UiState.Loading) {
            briefedOnce = true
            val top = topDailyItems.firstOrNull()
            val topTitle = top?.let { if (strings.isArabic) it.lesson.titleAr else it.lesson.titleEn }
            val topReason = top?.let { if (strings.isArabic) it.reasonAr else it.reasonEn }
            onAutoBriefPlan(overallMastery, topTitle, topReason, totalDailyMinutes)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("radar_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = advStrings.back)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = advStrings.radarTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = advStrings.radarSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 4-World Mastery Radar Canvas Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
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
                            Icon(Icons.Rounded.Radar, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(advStrings.radarWebTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "$overallMastery%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        FourWorldRadarCanvas(
                            points = worldPoints,
                            primaryColor = MaterialTheme.colorScheme.primary,
                            gridColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        worldPoints.forEach { point ->
                            val dotColor = when (point.world) {
                                NovaWorld.SCHOOL -> ForestGreen
                                NovaWorld.UNIVERSITY -> SkyBlue
                                NovaWorld.PROFESSIONAL -> NovaPurple
                                NovaWorld.RESEARCH -> MaterialTheme.colorScheme.primary
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = dotColor,
                                        modifier = Modifier.size(8.dp)
                                    ) {}
                                    Text(
                                        text = "${point.world.localizedTitle(strings.isArabic)}: ${point.masteryPercent}% (${point.completedCount}/${point.totalCount})",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Daily Plan Summary Card
        item {
            val planUtteranceId = "radar_daily_plan"
            val speakingPlan = isSpeaking && speakingId == planUtteranceId
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "${advStrings.dailyPlanTitle} (~${totalDailyMinutes}m)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(
                            onClick = {
                                val summary = topDailyItems.joinToString(". ") { item ->
                                    val t = if (strings.isArabic) item.lesson.titleAr else item.lesson.titleEn
                                    val r = if (strings.isArabic) item.reasonAr else item.reasonEn
                                    "$t: $r"
                                }
                                val prefix = if (strings.isArabic) {
                                    "خطة مراجعتك الذكية اليوم تستغرق $totalDailyMinutes دقيقة. "
                                } else {
                                    "Your smart review plan today takes $totalDailyMinutes minutes. "
                                }
                                onSpeakOrStop(planUtteranceId, prefix + summary)
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("radar_speak_plan_button")
                        ) {
                            Icon(
                                imageVector = if (speakingPlan) Icons.Rounded.StopCircle else Icons.Rounded.VolumeUp,
                                contentDescription = advStrings.readPlanAloud,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Text(
                        text = if (strings.isArabic) {
                            "ركّز اليوم على أعلى 3 دروس أولويةً في القائمة بالأسفل لرفع نسبة إتقانك الكلية ($overallMastery%)."
                        } else {
                            "Focus today on the top 3 prioritized topics below to lift your overall mastery ($overallMastery%)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Text(
                text = advStrings.reviewQueueTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(reviewQueue, key = { it.lesson.id }) { item ->
            val title = if (strings.isArabic) item.lesson.titleAr else item.lesson.titleEn
            val reason = if (strings.isArabic) item.reasonAr else item.reasonEn
            val badgeContainer = when (item.urgency) {
                ReviewUrgency.NEEDS_REINFORCEMENT -> MaterialTheme.colorScheme.errorContainer
                ReviewUrgency.DUE_REVIEW -> MaterialTheme.colorScheme.tertiaryContainer
                ReviewUrgency.NOT_STARTED -> MaterialTheme.colorScheme.secondaryContainer
                ReviewUrgency.MASTERED -> MaterialTheme.colorScheme.primaryContainer
            }
            val badgeTextColor = when (item.urgency) {
                ReviewUrgency.NEEDS_REINFORCEMENT -> MaterialTheme.colorScheme.onErrorContainer
                ReviewUrgency.DUE_REVIEW -> MaterialTheme.colorScheme.onTertiaryContainer
                ReviewUrgency.NOT_STARTED -> MaterialTheme.colorScheme.onSecondaryContainer
                ReviewUrgency.MASTERED -> MaterialTheme.colorScheme.onPrimaryContainer
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = badgeContainer
                        ) {
                            Text(
                                text = "${item.urgency.label(advStrings)} • ${item.recommendedMinutes}m",
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeTextColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = "${item.masteryPercent}%",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LinearProgressIndicator(
                        progress = { item.masteryPercent / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onOpenLesson(item.lesson) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("radar_open_${item.lesson.id}")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(advStrings.openLessonBtn)
                        }
                        FilledTonalButton(
                            onClick = { onStartQuickDrill(item.lesson.world, title) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("radar_drill_${item.lesson.id}")
                        ) {
                            Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(advStrings.quickDrillBtn)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun FourWorldRadarCanvas(
    points: List<WorldMasteryPoint>,
    primaryColor: Color,
    gridColor: Color
) {
    Canvas(modifier = Modifier.size(196.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension * 0.42f

        // Concentric grid diamonds (25%, 50%, 75%, 100%)
        listOf(0.25f, 0.5f, 0.75f, 1.0f).forEach { ring ->
            val r = radius * ring
            val ringPath = Path().apply {
                moveTo(center.x, center.y - r)
                lineTo(center.x + r, center.y)
                lineTo(center.x, center.y + r)
                lineTo(center.x - r, center.y)
                close()
            }
            drawPath(ringPath, color = gridColor, style = Stroke(width = 1.5.dp.toPx()))
        }

        // Orthogonal axes
        drawLine(gridColor, Offset(center.x, center.y - radius), Offset(center.x, center.y + radius), strokeWidth = 1.2.dp.toPx())
        drawLine(gridColor, Offset(center.x - radius, center.y), Offset(center.x + radius, center.y), strokeWidth = 1.2.dp.toPx())

        val values = NovaWorld.entries.map { w ->
            val pct = points.firstOrNull { it.world == w }?.masteryPercent ?: 0
            (pct / 100f).coerceIn(0.12f, 1f)
        }

        val top = Offset(center.x, center.y - radius * values[0])
        val right = Offset(center.x + radius * values[1], center.y)
        val bottom = Offset(center.x, center.y + radius * values[2])
        val left = Offset(center.x - radius * values[3], center.y)

        val poly = Path().apply {
            moveTo(top.x, top.y)
            lineTo(right.x, right.y)
            lineTo(bottom.x, bottom.y)
            lineTo(left.x, left.y)
            close()
        }
        drawPath(poly, color = primaryColor.copy(alpha = 0.24f))
        drawPath(poly, color = primaryColor, style = Stroke(width = 3.dp.toPx()))

        listOf(
            top to ForestGreen,
            right to SkyBlue,
            bottom to NovaPurple,
            left to primaryColor
        ).forEach { (pt, dotColor) ->
            drawCircle(color = dotColor, radius = 6.dp.toPx(), center = pt)
        }
    }
}
