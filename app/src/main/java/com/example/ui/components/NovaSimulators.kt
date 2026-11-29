package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppStrings
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NovaPurple
import com.example.ui.theme.SkyBlue
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun LabMetricChip(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
    }
}

private enum class PlanetGravity(val labelEn: String, val labelAr: String, val g: Float) {
    EARTH("Earth (9.81)", "الأرض (9.81)", 9.81f),
    MOON("Moon (1.62)", "القمر (1.62)", 1.62f),
    MARS("Mars (3.71)", "المريخ (3.71)", 3.71f),
    JUPITER("Jupiter (24.8)", "المشتري (24.8)", 24.79f)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhysicsPlanetsLabCard(
    strings: AppStrings,
    onSave: (title: String, summary: String, score: Int) -> Unit
) {
    var planet by remember { mutableStateOf(PlanetGravity.EARTH) }
    var angleDeg by remember { mutableFloatStateOf(45f) }
    var velocity by remember { mutableFloatStateOf(26f) }
    var airDrag by remember { mutableStateOf(true) }

    val g = planet.g
    val rad = angleDeg * (PI.toFloat() / 180f)
    val vx = velocity * cos(rad)
    val vy = velocity * sin(rad)
    val flightTime = (2f * vy) / g
    val maxHeight = (vy * vy) / (2f * g)
    val vacuumRange = vx * flightTime
    val dragFactor = if (airDrag) 0.78f else 1f
    val actualRange = vacuumRange * dragFactor
    val score = (100 - abs(angleDeg - 45f) * 1.4f).roundToInt().coerceIn(50, 100)

    val curveColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)

    Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = if (strings.isArabic) "مختبر الفيزياء: مقذوفات الكواكب ومقاومة الهواء" else "Physics Lab: Multi-Planet Ballistics & Drag",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PlanetGravity.entries.forEach { p ->
                    FilterChip(
                        selected = p == planet,
                        onClick = { planet = p },
                        label = { Text(if (strings.isArabic) p.labelAr else p.labelEn) }
                    )
                }
            }

            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth().height(175.dp)) {
                Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                    val groundY = size.height - 10f
                    val scaleRange = (vacuumRange * 1.1f).coerceAtLeast(40f)
                    val scaleH = (maxHeight * 1.15f).coerceAtLeast(15f)
                    drawLine(gridColor, Offset(0f, groundY), Offset(size.width, groundY), strokeWidth = 3f)

                    val vacPath = Path()
                    val dragPath = Path()
                    val steps = 40
                    for (i in 0..steps) {
                        val t = (i.toFloat() / steps) * flightTime
                        val x = vx * t
                        val y = (vy * t - 0.5f * g * t * t).coerceAtLeast(0f)
                        val px = (x / scaleRange).coerceIn(0f, 1f) * size.width
                        val py = groundY - (y / scaleH).coerceIn(0f, 1f) * (groundY - 12f)
                        if (i == 0) vacPath.moveTo(px, py) else vacPath.lineTo(px, py)

                        val dx = x * dragFactor * (1f - 0.08f * (i.toFloat() / steps))
                        val dy = y * (if (airDrag) 0.9f else 1f)
                        val dpx = (dx / scaleRange).coerceIn(0f, 1f) * size.width
                        val dpy = groundY - (dy / scaleH).coerceIn(0f, 1f) * (groundY - 12f)
                        if (i == 0) dragPath.moveTo(dpx, dpy) else dragPath.lineTo(dpx, dpy)
                    }
                    if (airDrag) {
                        drawPath(vacPath, color = SkyBlue.copy(alpha = 0.35f), style = Stroke(width = 4f))
                        drawPath(dragPath, brush = Brush.horizontalGradient(listOf(curveColor, NovaPurple)), style = Stroke(width = 7f, cap = StrokeCap.Round))
                    } else {
                        drawPath(vacPath, brush = Brush.horizontalGradient(listOf(curveColor, SkyBlue)), style = Stroke(width = 7f, cap = StrokeCap.Round))
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                LabMetricChip(if (strings.isArabic) "المدى" else "Range", "${actualRange.roundToInt()} m")
                LabMetricChip(if (strings.isArabic) "أقصى ارتفاع" else "Peak", "${maxHeight.roundToInt()} m")
                LabMetricChip(if (strings.isArabic) "الزمن" else "Time", "${(flightTime * 10).roundToInt() / 10.0} s")
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (strings.isArabic) "تفعيل مقاومة الهواء" else "Air Resistance (Drag)", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = airDrag, onCheckedChange = { airDrag = it })
            }

            Text(if (strings.isArabic) "زاوية الإطلاق: ${angleDeg.roundToInt()}°" else "Angle: ${angleDeg.roundToInt()}°", style = MaterialTheme.typography.labelLarge)
            Slider(value = angleDeg, onValueChange = { angleDeg = it }, valueRange = 15f..80f, modifier = Modifier.testTag("projectile_angle_slider"))

            Text(if (strings.isArabic) "السرعة: ${velocity.roundToInt()} م/ث" else "Velocity: ${velocity.roundToInt()} m/s", style = MaterialTheme.typography.labelLarge)
            Slider(value = velocity, onValueChange = { velocity = it }, valueRange = 10f..45f, modifier = Modifier.testTag("projectile_velocity_slider"))

            Button(
                onClick = {
                    val summary = "${planet.labelEn}: Range ${actualRange.roundToInt()}m, Peak ${maxHeight.roundToInt()}m, Drag=$airDrag"
                    onSave("Physics (${planet.labelEn.substringBefore(" ")})", summary, score)
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("save_projectile_experiment_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.saveExperiment)
            }
        }
    }
}

@Composable
fun ChemistryPhLabCard(
    strings: AppStrings,
    onSave: (title: String, summary: String, score: Int) -> Unit
) {
    var baseVolumeMl by remember { mutableFloatStateOf(25f) } // 0..50 mL of 0.1M NaOH added to 25mL 0.1M HCl
    val acidVol = 25f
    val diff = (baseVolumeMl - acidVol)
    val ph = when {
        abs(diff) < 0.4f -> 7.0f
        diff < 0f -> (-kotlin.math.log10(((-diff * 0.1f) / (acidVol + baseVolumeMl)).toDouble())).toFloat().coerceIn(1f, 6.8f)
        else -> (14.0 + kotlin.math.log10(((diff * 0.1f) / (acidVol + baseVolumeMl)).toDouble())).toFloat().coerceIn(7.2f, 13.3f)
    }
    val phColor = when {
        ph < 4.5f -> Color(0xFFE53935)
        ph < 6.5f -> AmberGold
        ph <= 7.5f -> ForestGreen
        ph < 10.5f -> SkyBlue
        else -> NovaPurple
    }

    Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = if (strings.isArabic) "مختبر الكيمياء: المعايرة ودرجة الحموضة (pH)" else "Chemistry Lab: Acid-Base Titration & pH Curve",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth().height(165.dp)) {
                Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                    val path = Path()
                    val steps = 50
                    for (i in 0..steps) {
                        val v = i.toFloat()
                        val d = v - 25f
                        val p = when {
                            abs(d) < 0.5f -> 7f
                            d < 0f -> (-kotlin.math.log10(((-d * 0.1f) / (25f + v)).toDouble())).toFloat().coerceIn(1f, 6.8f)
                            else -> (14.0 + kotlin.math.log10(((d * 0.1f) / (25f + v)).toDouble())).toFloat().coerceIn(7.2f, 13.3f)
                        }
                        val px = (v / 50f) * size.width
                        val py = size.height - ((p / 14f) * (size.height - 10f))
                        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    drawLine(Color.Gray.copy(alpha = 0.3f), Offset(0f, size.height * 0.5f), Offset(size.width, size.height * 0.5f), 2f)
                    drawPath(path, brush = Brush.horizontalGradient(listOf(Color(0xFFE53935), ForestGreen, NovaPurple)), style = Stroke(width = 6f, cap = StrokeCap.Round))
                    val curX = (baseVolumeMl / 50f) * size.width
                    val curY = size.height - ((ph / 14f) * (size.height - 10f))
                    drawCircle(color = phColor, radius = 12f, center = Offset(curX, curY))
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                LabMetricChip("pH", "${(ph * 10).roundToInt() / 10.0}")
                LabMetricChip(if (strings.isArabic) "حجم القاعدة NaOH" else "NaOH Added", "${baseVolumeMl.roundToInt()} mL")
                LabMetricChip(
                    if (strings.isArabic) "الحالة" else "State",
                    when {
                        ph < 6.5f -> if (strings.isArabic) "حمضي" else "Acidic"
                        ph <= 7.5f -> if (strings.isArabic) "متعادل" else "Neutral"
                        else -> if (strings.isArabic) "قاعدي" else "Basic"
                    }
                )
            }

            Slider(value = baseVolumeMl, onValueChange = { baseVolumeMl = it }, valueRange = 0f..50f)

            Button(
                onClick = {
                    val phRound = (ph * 10).roundToInt() / 10.0
                    val score = if (abs(ph - 7.0f) < 1.2f) 98 else 88
                    onSave("Titration (NaOH ${baseVolumeMl.roundToInt()} mL)", "25mL 0.1M HCl + ${baseVolumeMl.roundToInt()}mL NaOH -> pH $phRound", score)
                },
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
fun BiologyEnzymeLabCard(
    strings: AppStrings,
    onSave: (title: String, summary: String, score: Int) -> Unit
) {
    var tempC by remember { mutableFloatStateOf(37f) }
    var ph by remember { mutableFloatStateOf(7.2f) }

    fun enzymeRate(t: Float, p: Float): Float {
        val tempFactor = exp(-((t - 37.5f) / 14f).pow(2)).let { if (t > 55f) it * 0.25f else it }
        val phFactor = exp(-((p - 7.2f) / 2.1f).pow(2))
        return (100f * tempFactor * phFactor).coerceIn(0f, 100f)
    }

    val rate = enzymeRate(tempC, ph)
    val denatured = tempC > 54f || ph < 3.5f || ph > 10.5f

    Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = if (strings.isArabic) "مختبر الأحياء: حركية الإنزيمات والاستتباب الحيوي" else "Biology Lab: Enzyme Kinetics & Denaturation",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth().height(160.dp)) {
                Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                    val path = Path()
                    val steps = 50
                    for (i in 0..steps) {
                        val t = 5f + (i.toFloat() / steps) * 75f
                        val r = enzymeRate(t, ph)
                        val px = (i.toFloat() / steps) * size.width
                        val py = size.height - ((r / 100f) * (size.height - 12f))
                        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    drawPath(path, color = ForestGreen, style = Stroke(width = 6f, cap = StrokeCap.Round))
                    val curX = ((tempC - 5f) / 75f) * size.width
                    val curY = size.height - ((rate / 100f) * (size.height - 12f))
                    drawCircle(color = if (denatured) Color.Red else AmberGold, radius = 11f, center = Offset(curX, curY))
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                LabMetricChip(if (strings.isArabic) "نشاط الإنزيم" else "Activity", "${rate.roundToInt()}%")
                LabMetricChip(if (strings.isArabic) "الحرارة" else "Temp", "${tempC.roundToInt()}°C")
                LabMetricChip("pH", "${(ph * 10).roundToInt() / 10.0}")
            }

            Text(if (strings.isArabic) "درجة الحرارة: ${tempC.roundToInt()}°C" else "Temperature: ${tempC.roundToInt()}°C", style = MaterialTheme.typography.labelLarge)
            Slider(value = tempC, onValueChange = { tempC = it }, valueRange = 5f..80f)

            Text("pH: ${(ph * 10).roundToInt() / 10.0}", style = MaterialTheme.typography.labelLarge)
            Slider(value = ph, onValueChange = { ph = it }, valueRange = 2f..12f)

            Button(
                onClick = {
                    val summary = "Enzyme at ${tempC.roundToInt()}°C & pH ${(ph * 10).roundToInt() / 10.0} -> Activity ${rate.roundToInt()}% (Denatured=$denatured)"
                    onSave("Enzyme Kinetics (${tempC.roundToInt()}°C)", summary, rate.roundToInt().coerceIn(50, 100))
                },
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
fun MathCalculusLabCard(
    strings: AppStrings,
    onSave: (title: String, summary: String, score: Int) -> Unit
) {
    var mode by remember { mutableIntStateOf(0) } // 0: 0.3x^2, 1: 2sin(x)
    var x0 by remember { mutableFloatStateOf(1.2f) }

    fun f(x: Float): Float = if (mode == 0) 0.35f * x * x - 0.5f else 2.0f * sin(x)
    fun df(x: Float): Float = if (mode == 0) 0.7f * x else 2.0f * cos(x)

    val y0 = f(x0)
    val slope = df(x0)

    Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = if (strings.isArabic) "مختبر الرياضيات: المماس والمشتقة اللحظية" else "Math & Calculus: Derivative Tangent Plotter",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = mode == 0, onClick = { mode = 0 }, label = { Text("f(x)=0.35x² - 0.5") })
                FilterChip(selected = mode == 1, onClick = { mode = 1 }, label = { Text("f(x)=2·sin(x)") })
            }

            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth().height(165.dp)) {
                Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                    val midY = size.height * 0.55f
                    val midX = size.width * 0.5f
                    drawLine(Color.Gray.copy(alpha = 0.35f), Offset(0f, midY), Offset(size.width, midY), 2f)
                    drawLine(Color.Gray.copy(alpha = 0.35f), Offset(midX, 0f), Offset(midX, size.height), 2f)

                    fun toScreen(x: Float, y: Float): Offset {
                        val sx = midX + (x / 4f) * (size.width * 0.48f)
                        val sy = midY - (y / 4f) * (size.height * 0.45f)
                        return Offset(sx, sy)
                    }

                    val curve = Path()
                    for (i in 0..60) {
                        val x = -4f + (i / 60f) * 8f
                        val pt = toScreen(x, f(x))
                        if (i == 0) curve.moveTo(pt.x, pt.y) else curve.lineTo(pt.x, pt.y)
                    }
                    drawPath(curve, color = SkyBlue, style = Stroke(width = 6f, cap = StrokeCap.Round))

                    // Tangent line at x0
                    val pA = toScreen(x0 - 1.5f, y0 - 1.5f * slope)
                    val pB = toScreen(x0 + 1.5f, y0 + 1.5f * slope)
                    drawLine(NovaPurple, pA, pB, strokeWidth = 5f, cap = StrokeCap.Round)
                    drawCircle(AmberGold, radius = 10f, center = toScreen(x0, y0))
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                LabMetricChip("x₀", "${(x0 * 10).roundToInt() / 10.0}")
                LabMetricChip("f(x₀)", "${(y0 * 100).roundToInt() / 100.0}")
                LabMetricChip("f'(x₀)", "${(slope * 100).roundToInt() / 100.0}")
            }

            Slider(value = x0, onValueChange = { x0 = it }, valueRange = -3.2f..3.2f)

            Button(
                onClick = {
                    val fn = if (mode == 0) "0.35x^2-0.5" else "2sin(x)"
                    onSave("Calculus ($fn)", "At x0=${(x0 * 10).roundToInt() / 10.0}, f(x0)=${(y0 * 100).roundToInt() / 100.0}, slope=${(slope * 100).roundToInt() / 100.0}", 94)
                },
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
fun AstronomyOrbitsLabCard(
    strings: AppStrings,
    onSave: (title: String, summary: String, score: Int) -> Unit
) {
    var radiusScale by remember { mutableFloatStateOf(1.0f) } // AU / normalized
    var velocityRatio by remember { mutableFloatStateOf(1.0f) } // v / v_circular

    val escapeReached = velocityRatio >= 1.414f
    val vOrbitalKmS = (29.78f / sqrt(radiusScale)).let { (it * 10).roundToInt() / 10.0 }
    val vEscapeKmS = (29.78f * sqrt(2f / radiusScale)).let { (it * 10).roundToInt() / 10.0 }

    Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = if (strings.isArabic) "مختبر الفلك: المدارات وسرعة الإفلات الكونية" else "Astronomy Lab: Orbital & Escape Velocity",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Surface(shape = RoundedCornerShape(16.dp), color = Color(0xFF0A1024), modifier = Modifier.fillMaxWidth().height(165.dp)) {
                Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                    val center = Offset(size.width * 0.5f, size.height * 0.5f)
                    val baseR = (minOf(size.width, size.height) * 0.25f) * radiusScale.coerceIn(0.6f, 1.4f)
                    drawCircle(AmberGold, radius = 16f, center = center)
                    if (!escapeReached) {
                        val stretch = (1f + (velocityRatio - 1f) * 0.55f).coerceIn(0.65f, 1.45f)
                        drawOval(
                            color = SkyBlue,
                            topLeft = Offset(center.x - baseR * stretch, center.y - baseR),
                            size = Size(baseR * 2f * stretch, baseR * 2f),
                            style = Stroke(width = 4f)
                        )
                        drawCircle(ForestGreen, radius = 8f, center = Offset(center.x + baseR * stretch, center.y))
                    } else {
                        val escapePath = Path().apply {
                            moveTo(center.x - baseR, center.y + baseR * 0.6f)
                            quadraticTo(center.x, center.y - baseR * 1.1f, size.width, 10f)
                        }
                        drawPath(escapePath, color = Color(0xFFFF7043), style = Stroke(width = 5f, cap = StrokeCap.Round))
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                LabMetricChip("v_orbit", "$vOrbitalKmS km/s")
                LabMetricChip("v_escape", "$vEscapeKmS km/s")
                LabMetricChip(
                    if (strings.isArabic) "المدار" else "Orbit",
                    when {
                        escapeReached -> if (strings.isArabic) "إفلات!" else "Escape!"
                        abs(velocityRatio - 1f) < 0.08f -> if (strings.isArabic) "دائري" else "Circular"
                        else -> if (strings.isArabic) "إهليلجي" else "Elliptical"
                    }
                )
            }

            Text(if (strings.isArabic) "نصف قطر المدار: ${(radiusScale * 10).roundToInt() / 10.0} AU" else "Orbit Radius: ${(radiusScale * 10).roundToInt() / 10.0} AU", style = MaterialTheme.typography.labelLarge)
            Slider(value = radiusScale, onValueChange = { radiusScale = it }, valueRange = 0.6f..1.6f)

            Text(if (strings.isArabic) "نسبة السرعة (v / v_circ): ${(velocityRatio * 100).roundToInt()}%" else "Velocity Ratio (v / v_circ): ${(velocityRatio * 100).roundToInt()}%", style = MaterialTheme.typography.labelLarge)
            Slider(value = velocityRatio, onValueChange = { velocityRatio = it }, valueRange = 0.7f..1.6f)

            Button(
                onClick = {
                    onSave("Orbital Sim (${(radiusScale * 10).roundToInt() / 10.0} AU)", "v_orbit=$vOrbitalKmS km/s, v_escape=$vEscapeKmS km/s, ratio=${(velocityRatio * 100).roundToInt()}%", 93)
                },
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
fun CircuitsOhmLabCard(
    strings: AppStrings,
    onSave: (title: String, summary: String, score: Int) -> Unit
) {
    var voltage by remember { mutableFloatStateOf(12f) }
    var r1 by remember { mutableFloatStateOf(100f) }
    var r2 by remember { mutableFloatStateOf(200f) }
    var isParallel by remember { mutableStateOf(false) }

    val rEq = if (isParallel) (r1 * r2) / (r1 + r2) else (r1 + r2)
    val currentMa = (voltage / rEq) * 1000f
    val powerMw = voltage * currentMa

    Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = if (strings.isArabic) "مختبر الدوائر الكهربائية: قانون أوم والقدرة" else "Electrical Engineering: Ohm's Law & Circuit",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (isParallel) {
                        if (strings.isArabic) "التوصيل: على التوازي (Parallel)" else "Topology: Parallel (R1 || R2)"
                    } else {
                        if (strings.isArabic) "التوصيل: على التوالي (Series)" else "Topology: Series (R1 + R2)"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Switch(checked = isParallel, onCheckedChange = { isParallel = it })
            }

            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth().height(120.dp)) {
                Canvas(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    val left = 24f
                    val right = size.width - 24f
                    val top = 20f
                    val bot = size.height - 20f
                    drawRect(
                        color = if (currentMa > 150f) AmberGold else ForestGreen,
                        topLeft = Offset(left, top),
                        size = Size(right - left, bot - top),
                        style = Stroke(width = 6f)
                    )
                    drawCircle(SkyBlue, radius = 14f, center = Offset(left, (top + bot) / 2f))
                    drawRect(NovaPurple, topLeft = Offset((left + right) * 0.3f, top - 10f), size = Size(48f, 20f))
                    drawRect(NovaPurple, topLeft = Offset((left + right) * 0.65f, top - 10f), size = Size(48f, 20f))
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                LabMetricChip("R_eq", "${rEq.roundToInt()} Ω")
                LabMetricChip("I", "${currentMa.roundToInt()} mA")
                LabMetricChip("P", "${powerMw.roundToInt()} mW")
            }

            Text("${if (strings.isArabic) "الجهد" else "Voltage"}: ${voltage.roundToInt()} V", fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelLarge)
            Slider(value = voltage, onValueChange = { voltage = it }, valueRange = 3f..24f)

            Text("R1: ${r1.roundToInt()} Ω  |  R2: ${r2.roundToInt()} Ω", fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelLarge)
            Slider(value = r1, onValueChange = { r1 = it }, valueRange = 20f..500f)
            Slider(value = r2, onValueChange = { r2 = it }, valueRange = 20f..500f)

            Button(
                onClick = {
                    val topo = if (isParallel) "Parallel" else "Series"
                    onSave("Circuit $topo (${voltage.roundToInt()}V)", "R_eq=${rEq.roundToInt()}Ω, I=${currentMa.roundToInt()}mA, P=${powerMw.roundToInt()}mW", 95)
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.saveExperiment)
            }
        }
    }
}
