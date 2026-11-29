package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppStrings
import com.example.core.localizedTitle
import com.example.model.CodeSandboxResult
import com.example.model.LabType
import com.example.model.NovaWorld
import com.example.model.PracticeRecord
import com.example.model.ProgrammingLanguage
import com.example.model.UiState
import com.example.model.UniversalScienceResult
import com.example.ui.components.AstronomyOrbitsLabCard
import com.example.ui.components.BiologyEnzymeLabCard
import com.example.ui.components.ChemistryPhLabCard
import com.example.ui.components.CircuitsOhmLabCard
import com.example.ui.components.LabMetricChip
import com.example.ui.components.MathCalculusLabCard
import com.example.ui.components.PhysicsPlanetsLabCard
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SkyBlue
import kotlin.math.pow
import kotlin.math.roundToInt

@Composable
fun NovaLabScreen(
    strings: AppStrings,
    selectedLab: LabType,
    recordsState: UiState<List<PracticeRecord>>,
    codeSandboxState: UiState<CodeSandboxResult>,
    scienceSimState: UiState<UniversalScienceResult>,
    onSelectLab: (LabType) -> Unit,
    onRunCodeSandbox: (ProgrammingLanguage, String, String) -> Unit,
    onRunUniversalScience: (discipline: String, idea: String, params: String) -> Unit,
    onSpeakLabText: (String, String) -> Unit,
    onSaveExperiment: (world: NovaWorld, labType: LabType, title: String, summary: String, score: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val labTabs = remember {
        listOf(
            LabType.UNIVERSAL_SCIENCE_LAB,
            LabType.CODING_LAB,
            LabType.PROJECTILE_LAB,
            LabType.CHEMISTRY_LAB,
            LabType.BIOLOGY_LAB,
            LabType.MATH_LAB,
            LabType.ASTRONOMY_LAB,
            LabType.CIRCUIT_LAB,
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
                    Icon(Icons.Rounded.Science, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(
                            text = if (strings.isArabic) "مختبر نوفا الشامل لكل العلوم والبرمجة" else "Nova Universal Science & Code Lab",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (strings.isArabic) {
                                "محاكاة واقعية للفيزياء، الكيمياء، الأحياء، الرياضيات، الفلك، الدوائر، البرمجة وأي علم في الكون"
                            } else {
                                "Realistic interactive simulators for Programming and every Science in the universe"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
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
                LabType.UNIVERSAL_SCIENCE_LAB -> UniversalScienceSimulatorCard(
                    strings = strings,
                    state = scienceSimState,
                    onRun = onRunUniversalScience,
                    onSpeak = onSpeakLabText,
                    onSave = { title, summary, score ->
                        onSaveExperiment(NovaWorld.RESEARCH, LabType.UNIVERSAL_SCIENCE_LAB, title, summary, score)
                    }
                )
                LabType.CODING_LAB -> CodingIdeLabCard(
                    strings = strings,
                    state = codeSandboxState,
                    onRunCode = onRunCodeSandbox,
                    onSpeak = onSpeakLabText,
                    onSave = { title, summary, score ->
                        onSaveExperiment(NovaWorld.PROFESSIONAL, LabType.CODING_LAB, title, summary, score)
                    }
                )
                LabType.PROJECTILE_LAB -> PhysicsPlanetsLabCard(strings) { t, s, sc ->
                    onSaveExperiment(NovaWorld.SCHOOL, LabType.PROJECTILE_LAB, t, s, sc)
                }
                LabType.CHEMISTRY_LAB -> ChemistryPhLabCard(strings) { t, s, sc ->
                    onSaveExperiment(NovaWorld.SCHOOL, LabType.CHEMISTRY_LAB, t, s, sc)
                }
                LabType.BIOLOGY_LAB -> BiologyEnzymeLabCard(strings) { t, s, sc ->
                    onSaveExperiment(NovaWorld.UNIVERSITY, LabType.BIOLOGY_LAB, t, s, sc)
                }
                LabType.MATH_LAB -> MathCalculusLabCard(strings) { t, s, sc ->
                    onSaveExperiment(NovaWorld.UNIVERSITY, LabType.MATH_LAB, t, s, sc)
                }
                LabType.ASTRONOMY_LAB -> AstronomyOrbitsLabCard(strings) { t, s, sc ->
                    onSaveExperiment(NovaWorld.RESEARCH, LabType.ASTRONOMY_LAB, t, s, sc)
                }
                LabType.CIRCUIT_LAB -> CircuitsOhmLabCard(strings) { t, s, sc ->
                    onSaveExperiment(NovaWorld.UNIVERSITY, LabType.CIRCUIT_LAB, t, s, sc)
                }
                LabType.COMPOUND_LAB -> CompoundGrowthLabCard(strings) { t, s, sc ->
                    onSaveExperiment(NovaWorld.PROFESSIONAL, LabType.COMPOUND_LAB, t, s, sc)
                }
                LabType.ALGORITHM_LAB -> BinarySearchLabCard(strings) { t, s, sc ->
                    onSaveExperiment(NovaWorld.UNIVERSITY, LabType.ALGORITHM_LAB, t, s, sc)
                }
                else -> ResearchSynthesisLabCard(strings) { t, s, sc ->
                    onSaveExperiment(NovaWorld.RESEARCH, LabType.RESEARCH_SYNTHESIS, t, s, sc)
                }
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
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (strings.isArabic) "شغّل أي محاكاة أو تجربة بالأعلى واحفظ النتيجة لتظهر في سجل الممارسة."
                        else "Run any experiment or code sandbox above and save your result to build your Practice Record.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            items(records, key = { it.id }) { rec ->
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(rec.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(rec.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.width(10.dp))
                        Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.primaryContainer) {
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UniversalScienceSimulatorCard(
    strings: AppStrings,
    state: UiState<UniversalScienceResult>,
    onRun: (String, String, String) -> Unit,
    onSpeak: (String, String) -> Unit,
    onSave: (String, String, Int) -> Unit
) {
    val disciplines = remember(strings.isArabic) {
        if (strings.isArabic) {
            listOf("الفيزياء الكمية", "الطب وعلم الأعصاب", "الهندسة الوراثية", "الفيزياء الفلكية", "الديناميكا الحرارية", "الروبوتات والذكاء الاصطناعي", "الجيولوجيا والمناخ")
        } else {
            listOf("Quantum Mechanics", "Medicine & Neuroscience", "Genetics & CRISPR", "Astrophysics", "Thermodynamics", "Robotics & AI", "Geology & Climate")
        }
    }
    var selectedDiscipline by remember { mutableStateOf(disciplines.first()) }
    var experimentPrompt by remember { mutableStateOf("") }
    var parameters by remember { mutableStateOf("") }

    Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = if (strings.isArabic) "محاكي الكون العلمي الشامل (أي علم أو تجربة)" else "Universal Cosmic Science Simulator (Any Field)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                disciplines.forEach { d ->
                    FilterChip(selected = selectedDiscipline == d, onClick = { selectedDiscipline = d }, label = { Text(d) })
                }
            }
            OutlinedTextField(
                value = experimentPrompt,
                onValueChange = { experimentPrompt = it },
                label = { Text(if (strings.isArabic) "صف التجربة أو الظاهرة (مثلاً: تشابك كمي، تفاعل دواء، ثقب أسود...)" else "Describe any experiment or phenomenon in any science") },
                modifier = Modifier.fillMaxWidth().testTag("universal_science_prompt")
            )
            OutlinedTextField(
                value = parameters,
                onValueChange = { parameters = it },
                label = { Text(if (strings.isArabic) "المعطيات والظروف الابتدائية (اختياري)" else "Initial Parameters / Conditions (optional)") },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { onRun(selectedDiscipline, experimentPrompt, parameters) },
                enabled = experimentPrompt.isNotBlank() && state !is UiState.Loading,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("run_universal_science_btn")
            ) {
                if (state is UiState.Loading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (strings.isArabic) "تشغيل المحاكاة الواقعية الآن" else "Run Realistic Simulation")
                }
            }

            when (state) {
                is UiState.Error -> {
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.errorContainer) {
                        Text(state.message, modifier = Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
                is UiState.Success -> {
                    val res = state.data
                    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("${res.discipline}: ${res.experimentTitle}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                IconButton(
                                    onClick = { onSpeak("sci_read_${res.experimentTitle}", "${res.experimentTitle}. ${res.calculatedOutcome}. ${res.realWorldInsight}") },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Rounded.VolumeUp, contentDescription = strings.listenToNova, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                            if (res.governingEquations.isNotBlank()) {
                                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                    Text(res.governingEquations, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                                }
                            }
                            Text(res.calculatedOutcome, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                            res.mechanismSteps.forEachIndexed { i, step ->
                                Text("${i + 1}. $step", style = MaterialTheme.typography.bodySmall)
                            }
                            Text(res.realWorldInsight, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Button(
                                onClick = { onSave(res.experimentTitle, "${res.discipline}: ${res.calculatedOutcome}", res.precisionScore) },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.saveExperiment)
                            }
                        }
                    }
                }
                else -> Unit
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CodingIdeLabCard(
    strings: AppStrings,
    state: UiState<CodeSandboxResult>,
    onRunCode: (ProgrammingLanguage, String, String) -> Unit,
    onSpeak: (String, String) -> Unit,
    onSave: (String, String, Int) -> Unit
) {
    var lang by remember { mutableStateOf(ProgrammingLanguage.PYTHON) }
    var code by remember(lang) { mutableStateOf(lang.starterCode) }
    var customInput by remember { mutableStateOf("") }

    Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Code, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = if (strings.isArabic) "بيئة البرمجة والتتبع الحي (IDE)" else "Live Programming IDE & Execution Tracer",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ProgrammingLanguage.entries.forEach { p ->
                    FilterChip(selected = lang == p, onClick = { lang = p }, label = { Text(p.label) })
                }
            }

            OutlinedTextField(
                value = code,
                onValueChange = { code = it },
                label = { Text("${lang.label} Source Code") },
                textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily),
                modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp).testTag("coding_ide_input")
            )

            OutlinedTextField(
                value = customInput,
                onValueChange = { customInput = it },
                label = { Text(if (strings.isArabic) "مدخلات التشغيل (stdin) - اختياري" else "Program Input (stdin) - Optional") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { onRunCode(lang, code, customInput) },
                enabled = code.isNotBlank() && state !is UiState.Loading,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("run_code_sandbox_btn")
            ) {
                if (state is UiState.Loading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (strings.isArabic) "تشغيل وتتبع الكود" else "Run & Trace Code")
                }
            }

            when (state) {
                is UiState.Error -> {
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.errorContainer) {
                        Text(state.message, modifier = Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
                is UiState.Success -> {
                    val res = state.data
                    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(if (strings.isArabic) "مخرجات التنفيذ (Stdout)" else "Execution Output", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                IconButton(
                                    onClick = { onSpeak("code_read_${res.language}", "${res.simulatedOutput}. ${res.bugsOrImprovements}") },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Rounded.VolumeUp, contentDescription = strings.listenToNova, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                            Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFF0E1726), modifier = Modifier.fillMaxWidth()) {
                                Text(res.simulatedOutput, fontFamily = JetBrainsMonoFontFamily, color = Color(0xFF7CE38B), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                LabMetricChip("Time", res.timeComplexity)
                                LabMetricChip("Space", res.spaceComplexity)
                                LabMetricChip("Score", "${res.masteryScore}%")
                            }
                            res.stepByStepTrace.forEachIndexed { idx, line ->
                                Text("${idx + 1}. $line", style = MaterialTheme.typography.bodySmall)
                            }
                            Text(res.bugsOrImprovements, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            Button(
                                onClick = { onSave("Code (${res.language})", "Time ${res.timeComplexity} | ${res.simulatedOutput.take(200)}", res.masteryScore) },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.saveExperiment)
                            }
                        }
                    }
                }
                else -> Unit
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

    Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(LabType.COMPOUND_LAB.localizedTitle(strings.isArabic), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth().height(160.dp)) {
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
                            expPath.moveTo(px, pyExp); linPath.moveTo(px, pyLin)
                        } else {
                            expPath.lineTo(px, pyExp); linPath.lineTo(px, pyLin)
                        }
                    }
                    drawPath(linPath, color = SkyBlue, style = Stroke(width = 4f))
                    drawPath(expPath, color = ForestGreen, style = Stroke(width = 7f, cap = StrokeCap.Round))
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                LabMetricChip(if (strings.isArabic) "مركب" else "Compound", "$${finalValue.roundToInt()}")
                LabMetricChip(if (strings.isArabic) "خطي" else "Linear", "$${linearValue.roundToInt()}")
                LabMetricChip(if (strings.isArabic) "المضاعف" else "Multiplier", "${((finalValue / principal) * 10).roundToInt() / 10.0}x")
            }
            Slider(value = ratePct, onValueChange = { ratePct = it }, valueRange = 2f..20f)
            Slider(value = years, onValueChange = { years = it }, valueRange = 5f..30f)
            Button(
                onClick = { onSave("Compound Growth (${ratePct.roundToInt()}%, ${years.roundToInt()}y)", "$1000 -> $${finalValue.roundToInt()} vs $${linearValue.roundToInt()}", 92) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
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
        val steps = mutableListOf<Triple<Int, Int, Int>>()
        var lo = 0; var hi = sortedArray.lastIndex
        while (lo <= hi) {
            val mid = (lo + hi) / 2
            steps.add(Triple(lo, mid, hi))
            if (sortedArray[mid] == target) break
            if (sortedArray[mid] < target) lo = mid + 1 else hi = mid - 1
        }
        steps
    }
    val lastStep = trace.last()

    Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(LabType.ALGORITHM_LAB.localizedTitle(strings.isArabic), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                text = if (strings.isArabic) "القيمة المستهدفة: $target (مقارنات: ${trace.size})" else "Target: $target (${trace.size} comparisons)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                sortedArray.forEachIndexed { idx, value ->
                    val inRange = idx in lastStep.first..lastStep.third
                    val isFound = idx == lastStep.second
                    Box(
                        modifier = Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(8.dp)).background(
                            when {
                                isFound -> ForestGreen
                                inRange -> SkyBlue.copy(alpha = 0.25f)
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            }
                        ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("$value", fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall, color = if (isFound) Color.White else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
            trace.forEachIndexed { stepIdx, (lo, mid, hi) ->
                Text("Step ${stepIdx + 1}: lo=$lo, mid=$mid (${sortedArray[mid]}), hi=$hi", fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.bodySmall)
            }
            Slider(value = targetIndex.toFloat(), onValueChange = { targetIndex = it.roundToInt().coerceIn(0, sortedArray.lastIndex) }, valueRange = 0f..(sortedArray.lastIndex.toFloat()))
            Button(
                onClick = { onSave("Binary Search $target", "Target $target found at index ${lastStep.second} in ${trace.size} steps", 96) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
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
    var iv by remember { mutableStateOf("") }
    var dv by remember { mutableStateOf("") }
    var hyp by remember { mutableStateOf("") }
    val score = (listOf(iv, dv, hyp).count { it.trim().length >= 3 } * 33 + 1).coerceIn(50, 100)

    Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(LabType.RESEARCH_SYNTHESIS.localizedTitle(strings.isArabic), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            OutlinedTextField(value = iv, onValueChange = { iv = it }, label = { Text(if (strings.isArabic) "المتغير المستقل" else "Independent Variable") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = dv, onValueChange = { dv = it }, label = { Text(if (strings.isArabic) "المتغير التابع" else "Dependent Variable") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = hyp, onValueChange = { hyp = it }, label = { Text(if (strings.isArabic) "الفرضية القابلة للاختبار" else "Falsifiable Hypothesis") }, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = { onSave("Research Hypothesis", "IV: $iv | DV: $dv | H1: $hyp", score) },
                enabled = iv.isNotBlank() && dv.isNotBlank() && hyp.isNotBlank(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.saveExperiment)
            }
        }
    }
}
