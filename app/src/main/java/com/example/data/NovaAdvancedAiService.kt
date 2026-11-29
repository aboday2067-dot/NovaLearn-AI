package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.model.DebateMessage
import com.example.model.LessonProgress
import com.example.model.NovaCatalog
import com.example.model.NovaWorld
import com.example.model.PracticeRecord
import com.example.model.ReviewUrgency
import com.example.model.SocraticDebateTurnResult
import com.example.model.SpacedReviewItem
import com.example.model.TeachMessage
import com.example.model.TeachNovaTurnResult
import com.example.model.VisualLensAnalysis
import com.example.model.WorldMasteryPoint
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import kotlin.math.max

private const val TAG = "NovaAdvancedAi"
private const val AI_TIMEOUT_MS = 60_000L

class NovaAdvancedAiService {

    private val visualLensSchema = Schema.obj(
        properties = mapOf(
            "detectedTopic" to Schema.string("Short academic topic detected in the photo"),
            "whatYouDidRight" to Schema.string("Encouraging summary of valid steps or setup visible in the image"),
            "mistakeOrGap" to Schema.string("Pinpointed error, missing constraint, or key gap to resolve"),
            "stepByStepHints" to Schema.array(Schema.string(), "3-4 progressive hints guiding toward the solution without giving away the raw final answer immediately"),
            "guidingQuestion" to Schema.string("One thoughtful Socratic prompt asking the learner to perform the next step"),
            "masteryReadinessScore" to Schema.integer("Estimated comprehension readiness score 0..100")
        )
    )

    private val visualLensModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = visualLensSchema
            }
        )
    }

    private val teachNovaSchema = Schema.obj(
        properties = mapOf(
            "studentReaction" to Schema.string("Nova speaking in character as a curious beginner student reacting warmly to the teacher's explanation"),
            "studentQuestion" to Schema.string("One pointed follow-up question asking why/how something works, or testing edge cases"),
            "subtleMisconceptionToSpot" to Schema.string("A deliberate naive student misconception for the learner to catch and correct, or empty string if mastered"),
            "clarityScore" to Schema.integer("How clear, accurate, and intuitive the learner's teaching is so far (0..100)"),
            "conceptsCovered" to Schema.array(Schema.string(), "2-4 key concepts successfully explained by the learner"),
            "mastered" to Schema.boolean("True when clarityScore >= 82 and key concepts are solidly explained")
        )
    )

    private val teachNovaModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = teachNovaSchema
            }
        )
    }

    private val debateSchema = Schema.obj(
        properties = mapOf(
            "counterArgument" to Schema.string("Rigorous, respectful Socratic counter-argument or alternative interpretation challenging the thesis"),
            "evidenceChallenge" to Schema.string("Specific question probing empirical evidence, edge cases, controls, or hidden assumptions"),
            "logicScore" to Schema.integer("Academic rigor, coherence, and evidence score 0..100"),
            "strengthFeedback" to Schema.string("What was logically or scientifically strong in the learner's argument"),
            "synthesisTakeaway" to Schema.string("Concise synthesis insight combining the learner's point with the critique")
        )
    )

    private val debateModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = debateSchema
            }
        )
    }

    suspend fun analyzeProblemImage(
        bitmap: Bitmap,
        questionHint: String,
        world: NovaWorld,
        isArabic: Boolean
    ): VisualLensAnalysis {
        val scaled = BitmapDownsampler.scaleBitmap(bitmap, maxDim = 1280)
        val langNote = if (isArabic) {
            "All JSON string values MUST be in clear, encouraging Modern Standard Arabic."
        } else {
            "All JSON string values MUST be in clear, encouraging English."
        }
        val extraHint = questionHint.trim().ifBlank {
            "Inspect the problem or handwritten solution carefully and guide the learner step by step."
        }
        val prompt = """
            You are Nova Visual Problem Lens for ${world.titleEn}.
            Analyze the attached image (equation, problem statement, code, diagram, or handwritten notes).
            Learner's note: "$extraHint".
            $langNote
            Be pedagogically brilliant: celebrate what is right, pinpoint any mistake or conceptual gap, give 3-4 progressive scaffolding hints WITHOUT bluntly spoiling the final answer first, and end with a guiding question.
        """.trimIndent()

        val response = withTimeout(AI_TIMEOUT_MS) {
            visualLensModel.generateContent(
                content {
                    image(scaled)
                    text(prompt)
                }
            )
        }
        val json = JSONObject(response.text ?: throw IllegalStateException("Empty vision response"))
        val hintsArr = json.optJSONArray("stepByStepHints")
        return VisualLensAnalysis(
            detectedTopic = json.optString("detectedTopic", world.titleEn),
            whatYouDidRight = json.optString("whatYouDidRight", ""),
            mistakeOrGap = json.optString("mistakeOrGap", ""),
            stepByStepHints = (0 until (hintsArr?.length() ?: 0)).map { hintsArr!!.getString(it) },
            guidingQuestion = json.optString("guidingQuestion", ""),
            masteryReadinessScore = json.optInt("masteryReadinessScore", 75).coerceIn(0, 100)
        )
    }

    suspend fun evaluateTeachNovaTurn(
        topic: String,
        world: NovaWorld,
        history: List<TeachMessage>,
        learnerExplanation: String,
        isArabic: Boolean
    ): TeachNovaTurnResult {
        val langNote = if (isArabic) {
            "All JSON text fields MUST be in warm, conversational Arabic."
        } else {
            "All JSON text fields MUST be in warm, conversational English."
        }
        val transcript = history.takeLast(6).joinToString("\n") { msg ->
            if (msg.isLearner) "Teacher (Learner): ${msg.text}" else "Student (Nova): ${msg.text}"
        }
        val prompt = """
            You are playing a ROLE REVERSAL (Feynman Technique) in ${world.titleEn} on the topic "$topic".
            The USER is the Teacher, and YOU (Nova) are an eager, curious beginner student.
            Conversation so far:
            $transcript
            Latest explanation from Teacher: "$learnerExplanation"
            $langNote
            Rules:
            1. React warmly in character as a student (studentReaction).
            2. Unless clarityScore >= 85, include ONE plausible naive misconception in subtleMisconceptionToSpot so the teacher gets to correct you, or leave empty if their explanation completely cleared everything up.
            3. Ask a sharp beginner question (studentQuestion) pushing for deeper intuition ("why does that happen?" or "what if X changes?").
            4. Score clarityScore 0..100 realistically based on how well the teacher explained the core mechanism and corrected prior confusion.
        """.trimIndent()

        val response = withTimeout(AI_TIMEOUT_MS) {
            teachNovaModel.generateContent(prompt)
        }
        val json = JSONObject(response.text ?: throw IllegalStateException("Empty Teach-Nova response"))
        val conceptsArr = json.optJSONArray("conceptsCovered")
        val score = json.optInt("clarityScore", 65).coerceIn(0, 100)
        return TeachNovaTurnResult(
            studentReaction = json.optString("studentReaction", ""),
            studentQuestion = json.optString("studentQuestion", ""),
            subtleMisconceptionToSpot = json.optString("subtleMisconceptionToSpot", ""),
            clarityScore = score,
            conceptsCovered = (0 until (conceptsArr?.length() ?: 0)).map { conceptsArr!!.getString(it) },
            mastered = json.optBoolean("mastered", score >= 82)
        )
    }

    suspend fun evaluateDebateTurn(
        thesis: String,
        world: NovaWorld,
        history: List<DebateMessage>,
        learnerArgument: String,
        isArabic: Boolean
    ): SocraticDebateTurnResult {
        val langNote = if (isArabic) {
            "All JSON text fields MUST be in rigorous, eloquent Modern Standard Arabic."
        } else {
            "All JSON text fields MUST be in rigorous, scholarly English."
        }
        val transcript = history.takeLast(6).joinToString("\n") { msg ->
            if (msg.isLearner) "Advocate: ${msg.text}" else "Socratic Opponent (Nova): ${msg.counterArgument}"
        }
        val prompt = """
            You are Nova Socratic Debate Partner in ${world.titleEn}.
            Core Thesis / Hypothesis under debate: "$thesis".
            Prior rounds:
            $transcript
            Advocate's latest argument: "$learnerArgument"
            $langNote
            Respond as an intellectual sparring partner & peer reviewer:
            - Present a sharp, constructive counterArgument or boundary condition.
            - Issue a specific evidenceChallenge probing causality, controls, scalability, or counter-examples.
            - Score logicScore (0..100) on evidence, falsifiability, and logical coherence.
            - Praise what strengthened their case (strengthFeedback) and summarize a balanced synthesisTakeaway.
        """.trimIndent()

        val response = withTimeout(AI_TIMEOUT_MS) {
            debateModel.generateContent(prompt)
        }
        val json = JSONObject(response.text ?: throw IllegalStateException("Empty debate response"))
        return SocraticDebateTurnResult(
            counterArgument = json.optString("counterArgument", ""),
            evidenceChallenge = json.optString("evidenceChallenge", ""),
            logicScore = json.optInt("logicScore", 70).coerceIn(0, 100),
            strengthFeedback = json.optString("strengthFeedback", ""),
            synthesisTakeaway = json.optString("synthesisTakeaway", "")
        )
    }

    companion object {
        fun mapFriendlyError(e: Throwable, isArabic: Boolean): String {
            if (e is CancellationException && e !is TimeoutCancellationException) throw e
            Log.e(TAG, "Advanced AI error", e)
            val msg = e.localizedMessage.orEmpty()
            return when {
                e is TimeoutCancellationException ->
                    if (isArabic) "انتهت مهلة التحليل (60 ثانية). حاول مرة أخرى."
                    else "Analysis timed out after 60s. Please try again."
                msg.contains("App Check", ignoreCase = true) ->
                    if (isArabic) {
                        "رمز Firebase App Check غير مسجل لهذا الهاتف (نسخة Debug). افتح الملف الشخصي ← لوحة الإدارة لنسخ رمز التطوير وإضافته في Firebase Console."
                    } else {
                        "Firebase App Check token isn't registered for this debug build. Open Profile -> Admin Dashboard to copy this device's Debug Token and register it in Firebase Console."
                    }
                else -> msg.ifBlank { if (isArabic) "حدث خطأ أثناء الاتصال بنوفا." else "Unable to reach Nova right now." }
            }
        }
    }
}

object SpacedMasteryEngine {
    fun buildWorldMastery(
        progressList: List<LessonProgress>,
        practiceRecords: List<PracticeRecord>
    ): List<WorldMasteryPoint> {
        val progressMap = progressList.associateBy { it.lessonId }
        return NovaWorld.entries.map { world ->
            val worldLessons = NovaCatalog.lessons.filter { it.world == world }
            val worldRecords = practiceRecords.filter { it.world == world.name }
            val lessonAvg = if (worldLessons.isEmpty()) 0 else {
                worldLessons.sumOf { lesson ->
                    val p = progressMap[lesson.id]
                    when {
                        p == null -> 0
                        p.completed -> maxOf(p.masteryScore.toInt(), 80)
                        else -> p.masteryScore.toInt()
                    }
                } / worldLessons.size
            }
            val practiceAvg = if (worldRecords.isEmpty()) lessonAvg else {
                worldRecords.take(5).map { it.score.toInt() }.average().toInt()
            }
            val combined = if (worldRecords.isEmpty()) {
                lessonAvg
            } else {
                ((lessonAvg * 0.65) + (practiceAvg * 0.35)).toInt().coerceIn(0, 100)
            }
            val completedCount = worldLessons.count { progressMap[it.id]?.completed == true }
            WorldMasteryPoint(
                world = world,
                masteryPercent = combined,
                completedCount = completedCount,
                totalCount = worldLessons.size
            )
        }
    }

    fun buildReviewQueue(
        progressList: List<LessonProgress>,
        practiceRecords: List<PracticeRecord>,
        nowEpochSeconds: Long = System.currentTimeMillis() / 1000L
    ): List<SpacedReviewItem> {
        val progressMap = progressList.associateBy { it.lessonId }

        return NovaCatalog.lessons.map { lesson ->
            val progress = progressMap[lesson.id]
            val relatedScores = practiceRecords.filter { record ->
                record.title.contains(lesson.titleEn.take(10), ignoreCase = true) ||
                    record.title.contains(lesson.titleAr.take(8), ignoreCase = true) ||
                    (record.world == lesson.world.name && record.labType == lesson.recommendedLab.name)
            }.map { it.score.toInt() }

            val baseMastery = when {
                progress?.completed == true -> maxOf(progress.masteryScore.toInt(), 75)
                progress != null -> progress.masteryScore.toInt()
                relatedScores.isNotEmpty() -> relatedScores.average().toInt()
                else -> 0
            }
            val combinedMastery = if (relatedScores.isNotEmpty() && baseMastery > 0) {
                ((baseMastery * 0.6) + (relatedScores.last() * 0.4)).toInt().coerceIn(0, 100)
            } else {
                baseMastery.coerceIn(0, 100)
            }

            val updatedSec = progress?.updatedAt?.seconds ?: 0L
            val ageHours = if (updatedSec > 0L) max(0L, (nowEpochSeconds - updatedSec) / 3600L) else 0L

            val (urgency, urgencyScore, reasonEn, reasonAr) = when {
                (relatedScores.any { it < 75 } || (progress != null && !progress.completed && combinedMastery in 1..74)) -> {
                    Quad(
                        ReviewUrgency.NEEDS_REINFORCEMENT,
                        100 - combinedMastery,
                        "Recent score below 75% — a quick 4-question drill will lock it in.",
                        "النتيجة الأخيرة أقل من 75% — تدريب سريع من 4 أسئلة سيثبّت الفهم."
                    )
                }
                progress?.completed == true && ageHours >= 24L -> {
                    Quad(
                        ReviewUrgency.DUE_REVIEW,
                        75 + (ageHours / 24L).toInt().coerceAtMost(20),
                        "Completed ${ageHours / 24L}d ago — due for spaced repetition refresh.",
                        "أُنجز منذ ${ageHours / 24L} يوم — مستحق للمراجعة بالتكرار المتباعد."
                    )
                }
                progress?.completed != true -> {
                    Quad(
                        ReviewUrgency.NOT_STARTED,
                        60,
                        "Unexplored core concept in ${lesson.world.titleEn}.",
                        "مفهوم أساسي لم يكتمل بعد في ${lesson.world.titleAr}."
                    )
                }
                else -> {
                    Quad(
                        ReviewUrgency.MASTERED,
                        25 - (combinedMastery / 5),
                        "Freshly mastered ($combinedMastery%) — keep momentum with a quick check.",
                        "متقن حالياً ($combinedMastery%) — حافظ على زخمك بمراجعة خفيفة."
                    )
                }
            }

            SpacedReviewItem(
                lesson = lesson,
                masteryPercent = combinedMastery,
                urgency = urgency,
                reasonEn = reasonEn,
                reasonAr = reasonAr,
                urgencyScore = urgencyScore,
                recommendedMinutes = when (urgency) {
                    ReviewUrgency.NEEDS_REINFORCEMENT -> 6
                    ReviewUrgency.DUE_REVIEW -> 4
                    ReviewUrgency.NOT_STARTED -> lesson.durationMinutes
                    ReviewUrgency.MASTERED -> 3
                }
            )
        }.sortedByDescending { it.urgencyScore }
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}

object BitmapDownsampler {
    fun scaleBitmap(bitmap: Bitmap, maxDim: Int = 1280): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / max(w, h).toFloat()
        val targetW = max(1, (w * ratio).toInt())
        val targetH = max(1, (h * ratio).toInt())
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    suspend fun decodeFromUri(context: Context, uri: Uri, maxDim: Int = 1280): Bitmap? =
        withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            var sampleSize = 1
            while ((bounds.outWidth / sampleSize) > maxDim * 2 || (bounds.outHeight / sampleSize) > maxDim * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null
            scaleBitmap(decoded, maxDim)
        }
}
