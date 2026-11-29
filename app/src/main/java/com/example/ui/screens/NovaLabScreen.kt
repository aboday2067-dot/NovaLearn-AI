package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppStrings
import com.example.core.localizedTitle
import com.example.model.LabType
import com.example.model.NovaWorld
import com.example.model.PracticeRecord
import com.example.model.UiState
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NovaPurple
import com.example.ui.theme.SkyBlue
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun NovaLabScreen(
    strings: AppStrings,
    selectedLab: LabType,
    recordsState: UiState<List<PracticeRecord>>,
    onSelectLab: (LabType) -> Unit,
    onSaveExperiment: (world: NovaWorld, labType: LabType, title: String, summary: String, score: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val labTabs = remember {
        listOf(
            LabType.PROJECTILE_LAB,
            LabType.COMPOUND_LAB,
            LabType.ALGORITHM_LAB,
            LabType.RESEARCH_SYNTHESIS
        )
    }

    val records = (recordsState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.Science,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (strings.isArabic) "مختبر نوفا التفاعلي" else "Nova Interactive Practice Lab",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(labTabs) { lab ->
                        FilterChip(
                            selected = lab == selectedLab,
                            onClick = { onSelectLab(lab) },
                            label = { Text(lab.localizedTitle(strings.isArabic)) },
                            modifier = Modifier.testTag("lab_tab_${lab.name.lowercase()}")
                        )
                    }
                }
            }
        }

        item {
            when (selectedLab) {
                LabType.PROJECTILE_LAB -> ProjectileLabCard(
                    strings = strings,
                    onSave = { title, summary, score ->
                        onSaveExperiment(NovaWorld.SCHOOL, LabType.PROJECTILE_LAB, title, summary, score)
                    }
                )
                LabType.COMPOUND_LAB -> CompoundGrowthLabCard(
                    strings = strings,
                    onSave = { title, summary, score ->
                        onSaveExperiment(NovaWorld.PROFESSIONAL, LabType.COMPOUND_LAB, title, summary, score)
                    }
                )
                LabType.ALGORITHM_LAB -> BinarySearchLabCard(
                    strings = strings,
                    onSave = { title, summary, score ->
                        onSaveExperiment(NovaWorld.UNIVERSITY, LabType.ALGORITHM_LAB, title, summary, score)
                    }
                )
                else -> ResearchSynthesisLabCard(
                    strings = strings,
                    onSave = { title, summary, score ->
                        onSaveExperiment(NovaWorld.RESEARCH, LabType.RESEARCH_SYNTHESIS, title, summary, score)
                    }
                )
            }
        }

        item {
            Text(
                text = strings.practiceRecordsHeader,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (records.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (strings.isArabic) {
                            "جرب أي مختبر أعلاه واحفظ نتيجتك لتظهر هنا في سجل الممارسة."
                        } else {
                            "Run any lab experiment above and save your result to build your Practice Record."
                        },
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            items(records, key = { it.id }) { rec ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = rec.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = rec.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "${rec.score}%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun ProjectileLabCard(
    strings: AppStrings,
    onSave: (title: String, summary: String, score: Int) -> Unit
) {
    var angleDeg by remember { mutableFloatStateOf(45f) }
    var velocity by remember { mutableFloatStateOf(24f) }

    val g = 9.81f
    val rad = angleDeg * (PI.toFloat() / 180f)
    val vx = velocity * cos(rad)
    val vy = velocity * sin(rad)
    val flightTime = (2f * vy) / g
    val maxHeight = (vy * vy) / (2f * g)
    val range = vx * flightTime
    val optimalityScore = (100 - (kotlin.math.abs(angleDeg - 45f) * 1.6f)).roundToInt().coerceIn(40, 100)

    val curveColor = MaterialTheme.colorScheme.primary
    val accentColor = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)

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
            Text(
                text = LabType.PROJECTILE_LAB.localizedTitle(strings.isArabic),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    val maxRangeScale = 165f
                    val maxHeightScale = 85f
                    val groundY = size.height - 10f

                    // Ground & guide grid
                    drawLine(gridColor, Offset(0f, groundY), Offset(size.width, groundY), strokeWidth = 3f)
                    drawLine(gridColor, Offset(0f, groundY * 0.5f), Offset(size.width, groundY * 0.5f), strokeWidth = 1.5f)

                    val path = Path()
                    val steps = 40
                    var peakPoint = Offset(0f, groundY)
                    for (i in 0..steps) {
                        val t = (i.toFloat() / steps) * flightTime
                        val x = vx * t
                        val y = vy * t - 0.5f * g * t * t
                        val px = (x / maxRangeScale).coerceIn(0f, 1f) * size.width
                        val py = groundY - (y / maxHeightScale).coerceIn(0f, 1f) * (groundY - 12f)
                        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                        if (i == steps / 2) peakPoint = Offset(px, py)
                    }
                    drawPath(
                        path = path,
                        brush = Brush.horizontalGradient(listOf(curveColor, accentColor, NovaPurple)),
                        style = Stroke(width = 7f, cap = StrokeCap.Round)
                    )
                    drawCircle(color = NovaPurple, radius = 10f, center = peakPoint)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricChip(
                    label = if (strings.isArabic) "المدى" else "Range",
                    value = "${range.roundToInt()} m"
                )
                MetricChip(
                    label = if (strings.isArabic) "أقصى ارتفاع" else "Max Height",
                    value = "${maxHeight.roundToInt()} m"
                )
                MetricChip(
                    label = if (strings.isArabic) "الزمن" else "Flight",
                    value = "${(flightTime * 10).roundToInt() / 10.0} s"
                )
            }

            Text(
                text = if (strings.isArabic) "زاوية الإطلاق: ${angleDeg.roundToInt()}°" else "Launch Angle: ${angleDeg.roundToInt()}°",
                style = MaterialTheme.typography.labelLarge
            )
            Slider(
                value = angleDeg,
                onValueChange = { angleDeg = it },
                valueRange = 15f..80f,
                modifier = Modifier.testTag("projectile_angle_slider")
            )

            Text(
                text = if (strings.isArabic) "السرعة الابتدائية: ${velocity.roundToInt()} م/ث" else "Initial Velocity: ${velocity.roundToInt()} m/s",
                style = MaterialTheme.typography.labelLarge
            )
            Slider(
                value = velocity,
                onValueChange = { velocity = it },
                valueRange = 10f..40f,
                modifier = Modifier.testTag("projectile_velocity_slider")
            )

            Button(
                onClick = {
                    val title = if (strings.isArabic) {
                        "تجربة مقذوف (${angleDeg.roundToInt()}°، ${velocity.roundToInt()} م/ث)"
                    } else {
                        "Projectile Run (${angleDeg.roundToInt()}°, ${velocity.roundToInt()} m/s)"
                    }
                    val summary = "Range: ${range.roundToInt()}m | Max Height: ${maxHeight.roundToInt()}m | Flight: ${(flightTime * 10).roundToInt() / 10.0}s"
                    onSave(title, summary, optimalityScore)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("save_projectile_experiment_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.saveExperiment)
            }
        }
    }
}

@Composable
private fun CompoundGrowthLabCard(
    strings: AppStrings,
    onSave: (title: String, summary: String, score: Int) -> Unit
) {
    var ratePct by remember { mutableFloatStateOf(10f) }
    var years by remember { mutableFloatStateOf(15f) }
    val principal = 1000.0
    val finalValue = principal * (1.0 + ratePct / 100.0).pow(years.toDouble())
    val linearValue = principal * (1.0 + (ratePct / 100.0) * years.toDouble())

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
            Text(
                text = LabType.COMPOUND_LAB.localizedTitle(strings.isArabic),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    val maxVal = (principal * 1.2.pow(30.0)).toFloat()
                    val expPath = Path()
                    val linPath = Path()
                    val steps = years.roundToInt().coerceAtLeast(2)
                    for (t in 0..steps) {
                        val px = (t.toFloat() / steps) * size.width
                        val eVal = (principal * (1.0 + ratePct / 100.0).pow(t.toDouble())).toFloat()
                        val lVal = (principal * (1.0 + (ratePct / 100.0) * t)).toFloat()
                        val pyExp = size.height - ((eVal / maxVal).coerceIn(0f, 1f) * (size.height - 12f))
                        val pyLin = size.height - ((lVal / maxVal).coerceIn(0f, 1f) * (size.height - 12f))
                        if (t == 0) {
                            expPath.moveTo(px, pyExp)
                            linPath.moveTo(px, pyLin)
                        } else {
                            expPath.lineTo(px, pyExp)
                            linPath.lineTo(px, pyLin)
                        }
                    }
                    drawPath(linPath, color = SkyBlue, style = Stroke(width = 4f))
                    drawPath(expPath, color = ForestGreen, style = Stroke(width = 7f, cap = StrokeCap.Round))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricChip(
                    label = if (strings.isArabic) "القيمة المركبة" else "Compound",
                    value = "$${finalValue.roundToInt()}"
                )
                MetricChip(
                    label = if (strings.isArabic) "النمو الخطي" else "Linear",
                    value = "$${linearValue.roundToInt()}"
                )
                MetricChip(
                    label = if (strings.isArabic) "المضاعف" else "Multiplier",
                    value = "${((finalValue / principal) * 10).roundToInt() / 10.0}x"
                )
            }

            Text(
                text = if (strings.isArabic) "معدل النمو السنوي: ${ratePct.roundToInt()}%" else "Annual Growth Rate: ${ratePct.roundToInt()}%",
                style = MaterialTheme.typography.labelLarge
            )
            Slider(
                value = ratePct,
                onValueChange = { ratePct = it },
                valueRange = 2f..20f
            )

            Text(
                text = if (strings.isArabic) "عدد السنوات: ${years.roundToInt()}" else "Time Horizon: ${years.roundToInt()} yrs",
                style = MaterialTheme.typography.labelLarge
            )
            Slider(
                value = years,
                onValueChange = { years = it },
                valueRange = 5f..30f
            )

            Button(
                onClick = {
                    val summary = "Principal $1000 @ ${ratePct.roundToInt()}% for ${years.roundToInt()} yrs -> $${finalValue.roundToInt()} vs $${linearValue.roundToInt()} linear"
                    onSave("Compound Growth (${ratePct.roundToInt()}%, ${years.roundToInt()}y)", summary, 92)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("save_compound_experiment_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.saveExperiment)
            }
        }
    }
}

@Composable
private fun BinarySearchLabCard(
    strings: AppStrings,
    onSave: (title: String, summary: String, score: Int) -> Unit
) {
    val sortedArray = remember { listOf(4, 9, 14, 21, 27, 33, 42, 48, 55, 63, 71, 79, 86, 92, 99) }
    var targetIndex by remember { mutableIntStateOf(10) }
    val target = sortedArray[targetIndex]

    val trace = remember(target) {
        val steps = mutableListOf<Triple<Int, Int, Int>>() // low, mid, high
        var lo = 0
        var hi = sortedArray.lastIndex
        while (lo <= hi) {
            val mid = (lo + hi) / 2
            steps.add(Triple(lo, mid, hi))
            if (sortedArray[mid] == target) break
            if (sortedArray[mid] < target) lo = mid + 1 else hi = mid - 1
        }
        steps
    }

    val lastStep = trace.last()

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
            Text(
                text = LabType.ALGORITHM_LAB.localizedTitle(strings.isArabic),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = if (strings.isArabic) "القيمة المستهدفة: $target (مقارنات: ${trace.size})" else "Target Value: $target (Comparisons: ${trace.size} vs ${targetIndex + 1} linear)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                sortedArray.forEachIndexed { idx, value ->
                    val inRange = idx in lastStep.first..lastStep.third
                    val isFound = idx == lastStep.second
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                when {
                                    isFound -> ForestGreen
                                    inRange -> SkyBlue.copy(alpha = 0.25f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$value",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isFound) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            trace.forEachIndexed { stepIdx, (lo, mid, hi) ->
                Text(
                    text = "Step ${stepIdx + 1}: lo=$lo, mid=$mid (${sortedArray[mid]}), hi=$hi",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Slider(
                value = targetIndex.toFloat(),
                onValueChange = { targetIndex = it.roundToInt().coerceIn(0, sortedArray.lastIndex) },
                valueRange = 0f..(sortedArray.lastIndex.toFloat())
            )

            Button(
                onClick = {
                    val summary = "Target $target found at index ${lastStep.second} in ${trace.size} steps (O(log n))"
                    onSave("Binary Search Target $target", summary, 96)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("save_algo_experiment_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.saveExperiment)
            }
        }
    }
}

@Composable
private fun ResearchSynthesisLabCard(
    strings: AppStrings,
    onSave: (title: String, summary: String, score: Int) -> Unit
) {
    var independentVar by remember { mutableStateOf("") }
    var dependentVar by remember { mutableStateOf("") }
    var hypothesis by remember { mutableStateOf("") }

    val completeness = listOf(independentVar, dependentVar, hypothesis)
        .count { it.trim().length >= 3 } * 33 + 1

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
            Text(
                text = LabType.RESEARCH_SYNTHESIS.localizedTitle(strings.isArabic),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = independentVar,
                onValueChange = { independentVar = it },
                label = { Text(if (strings.isArabic) "المتغير المستقل" else "Independent Variable") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = dependentVar,
                onValueChange = { dependentVar = it },
                label = { Text(if (strings.isArabic) "المتغير التابع" else "Dependent Variable") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = hypothesis,
                onValueChange = { hypothesis = it },
                label = { Text(if (strings.isArabic) "الفرضية القابلة للاختبار" else "Falsifiable Hypothesis") },
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val summary = "IV: $independentVar | DV: $dependentVar | H1: $hypothesis"
                    onSave("Research Hypothesis Draft", summary, completeness.coerceIn(50, 100))
                },
                enabled = independentVar.isNotBlank() && dependentVar.isNotBlank() && hypothesis.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("save_research_experiment_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.saveExperiment)
            }
        }
    }
}

@Composable
private fun MetricChip(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
    }
}
