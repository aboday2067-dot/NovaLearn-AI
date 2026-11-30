package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.example.BuildConfig
import com.example.core.diagnoseAppCheckStatus
import com.example.core.readAppCheckDebugSecret
import com.example.model.AiHealthReport
import com.example.model.ChallengeQuestion
import com.example.model.FlashcardItem
import com.example.model.MindMapBranch
import com.example.model.MindMapGraph
import com.example.model.NovaWorld
import com.example.model.TimedExamPack
import com.example.model.WhatsAppMessage
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "NovaStudyAiService"
private const val AI_TIMEOUT_MS = 60_000L
private const val FAST_TIMEOUT_MS = 35_000L

private fun JSONArray?.toCleanStrings(): List<String> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { idx -> optString(idx, "").trim().takeIf { it.isNotEmpty() } }
}

class NovaStudyAiService {

    private val flashcardsAndExamSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string("Focused study & timed exam title"),
            "durationMinutes" to Schema.integer("Recommended exam time limit in minutes (3 to 8)"),
            "flashcards" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "front" to Schema.string("Concise concept, formula name, or prompt on card front"),
                        "back" to Schema.string("Clear explanation, definition, or derivation on card back"),
                        "hint" to Schema.string("Short memory anchor or exam tip")
                    )
                ),
                description = "5 high-yield active-recall flashcards"
            ),
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string("Clear exam question"),
                        "options" to Schema.array(Schema.string(), "4 answer options"),
                        "correctIndex" to Schema.integer("0-based index 0..3"),
                        "explanation" to Schema.string("Clear rationale explaining the correct choice")
                    )
                ),
                description = "5 timed exam multiple-choice questions"
            )
        )
    )

    private val flashcardsExamModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = flashcardsAndExamSchema
            }
        )
    }

    private val mindMapSchema = Schema.obj(
        properties = mapOf(
            "centerTopic" to Schema.string("Short 2-5 word core topic label"),
            "summary" to Schema.string("2-sentence big-picture overview connecting the branches"),
            "branches" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string("Short branch heading (2-4 words)"),
                        "detail" to Schema.string("1-2 sentence explanation of this branch"),
                        "subNodes" to Schema.array(Schema.string(), "2-3 concise sub-concepts or formulas")
                    )
                ),
                description = "4 to 6 radial branches covering the full topic cleanly"
            )
        )
    )

    private val mindMapModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = mindMapSchema
            }
        )
    }

    private val bookImportSchema = Schema.obj(
        properties = mapOf(
            "suggestedUnitTitle" to Schema.string("Concise Unit or Chapter title summarizing the document"),
            "syllabusSummary" to Schema.string("Structured, high-fidelity curriculum syllabus & key formulas extracted strictly from the provided textbook content (max 4500 chars)")
        )
    )

    private val bookImportModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = bookImportSchema
            }
        )
    }

    private val chatMentorModel by lazy {
        Firebase.ai.generativeModel(modelName = "gemini-3.5-flash-lite")
    }

    private val healthPingModel by lazy {
        Firebase.ai.generativeModel(modelName = "gemini-3.5-flash-lite")
    }

    suspend fun generateFlashcardsAndTimedExam(
        world: NovaWorld,
        topic: String,
        isArabic: Boolean,
        curriculumScopeContext: String? = null
    ): TimedExamPack {
        val langNote = if (isArabic) {
            "All JSON strings MUST be in clear Modern Standard Arabic (keep technical symbols standard)."
        } else {
            "All JSON strings MUST be in clear English."
        }
        val scope = if (!curriculumScopeContext.isNullOrBlank()) {
            "\nSTRICT CURRICULUM BOUNDARY (DO NOT INCLUDE ANYTHING OUTSIDE THIS SYLLABUS):\n$curriculumScopeContext"
        } else ""

        val prompt = """
            Build an active-recall Flashcards + Timed Exam Pack for ${world.titleEn} on "$topic".
            $scope
            $langNote
            Create 5 crisp flashcards (front, back, hint) and 5 progressive multiple-choice exam questions with 4 options each and correctIndex 0..3. Set durationMinutes to 4.
        """.trimIndent()

        val response = withTimeout(AI_TIMEOUT_MS) {
            flashcardsExamModel.generateContent(prompt)
        }
        val json = JSONObject(response.text ?: throw IllegalStateException("Empty flashcards/exam response"))
        val cardsArr = json.optJSONArray("flashcards")
        val flashcards = if (cardsArr == null) emptyList() else (0 until cardsArr.length()).mapNotNull { idx ->
            val obj = cardsArr.optJSONObject(idx) ?: return@mapNotNull null
            val front = obj.optString("front", "").trim()
            val back = obj.optString("back", "").trim()
            if (front.isEmpty() || back.isEmpty()) return@mapNotNull null
            FlashcardItem(front = front, back = back, hint = obj.optString("hint", "").trim())
        }
        val qArr = json.optJSONArray("questions")
        val questions = if (qArr == null) emptyList() else (0 until qArr.length()).mapNotNull { idx ->
            val obj = qArr.optJSONObject(idx) ?: return@mapNotNull null
            val qText = obj.optString("question", "").trim()
            val opts = obj.optJSONArray("options").toCleanStrings()
            if (qText.isEmpty() || opts.isEmpty()) return@mapNotNull null
            ChallengeQuestion(
                question = qText,
                options = opts,
                correctIndex = obj.optInt("correctIndex", 0).coerceIn(0, (opts.size - 1).coerceAtLeast(0)),
                explanation = obj.optString("explanation", "").trim()
            )
        }
        return TimedExamPack(
            title = json.optString("title", topic).ifBlank { topic },
            durationMinutes = json.optInt("durationMinutes", 4).coerceIn(2, 15),
            flashcards = flashcards,
            questions = questions
        )
    }

    suspend fun generateMindMap(
        world: NovaWorld,
        topic: String,
        isArabic: Boolean,
        curriculumScopeContext: String? = null
    ): MindMapGraph {
        val langNote = if (isArabic) {
            "All JSON strings MUST be in clear Modern Standard Arabic."
        } else {
            "All JSON strings MUST be in clear English."
        }
        val scope = if (!curriculumScopeContext.isNullOrBlank()) {
            "\nStay strictly inside this syllabus:\n$curriculumScopeContext"
        } else ""
        val prompt = """
            Design an interactive visual Mind Map for ${world.titleEn} on "$topic".
            $scope
            $langNote
            Return a concise centerTopic, a 2-sentence summary, and 5 distinct radial branches (each with title, detail, and 2-3 short subNodes).
        """.trimIndent()

        val response = withTimeout(AI_TIMEOUT_MS) {
            mindMapModel.generateContent(prompt)
        }
        val json = JSONObject(response.text ?: throw IllegalStateException("Empty mind map response"))
        val branchArr = json.optJSONArray("branches")
        val branches = if (branchArr == null) emptyList() else (0 until branchArr.length()).mapNotNull { idx ->
            val obj = branchArr.optJSONObject(idx) ?: return@mapNotNull null
            val title = obj.optString("title", "").trim()
            if (title.isEmpty()) return@mapNotNull null
            MindMapBranch(
                title = title,
                detail = obj.optString("detail", "").trim(),
                subNodes = obj.optJSONArray("subNodes").toCleanStrings()
            )
        }
        return MindMapGraph(
            centerTopic = json.optString("centerTopic", topic).ifBlank { topic },
            summary = json.optString("summary", "").trim(),
            branches = branches
        )
    }

    suspend fun parseImportedBookText(
        rawText: String,
        pageBitmaps: List<Bitmap>,
        world: NovaWorld,
        subjectHint: String,
        isArabic: Boolean
    ): Pair<String, String> {
        val langNote = if (isArabic) {
            "Write suggestedUnitTitle and syllabusSummary in clear Arabic preserving any equations or technical terms."
        } else {
            "Write suggestedUnitTitle and syllabusSummary in clear English."
        }
        val instruction = """
            You are an academic curriculum archivist for ${world.titleEn} (Subject hint: "${subjectHint.ifBlank { "General" }}").
            Extract and structure the core topics, definitions, laws, and learning objectives strictly from the attached textbook pages / text so an AI tutor can teach ONLY within this syllabus.
            $langNote
        """.trimIndent()

        val inputContent = content {
            text(instruction)
            if (rawText.isNotBlank()) {
                text("Extracted Document Text:\n${rawText.take(18_000)}")
            }
            pageBitmaps.take(3).forEach { bmp ->
                image(BitmapDownsampler.scaleBitmap(bmp, maxDim = 1024))
            }
        }

        val response = withTimeout(AI_TIMEOUT_MS) {
            bookImportModel.generateContent(inputContent)
        }
        val json = JSONObject(response.text ?: throw IllegalStateException("Empty book parse response"))
        val unitTitle = json.optString("suggestedUnitTitle", subjectHint.ifBlank { "Imported Unit" }).trim().take(150)
        val summary = json.optString("syllabusSummary", rawText.take(5500)).trim().take(5500)
        return unitTitle to summary
    }

    suspend fun replyInStudyChat(
        roomTitle: String,
        world: NovaWorld,
        recentMessages: List<WhatsAppMessage>,
        question: String,
        isArabic: Boolean
    ): String {
        val langNote = if (isArabic) {
            "Reply warmly and concisely in Modern Standard Arabic (<= 110 words) suitable for a live student group chat."
        } else {
            "Reply warmly and concisely in English (<= 110 words) suitable for a live student group chat."
        }
        val contextTranscript = recentMessages.takeLast(8).joinToString("\n") { m ->
            "${m.senderName}: ${m.text.take(240)}"
        }
        val prompt = """
            You are Nova (@نوفا / @Nova), the smart AI study mentor inside a WhatsApp-style peer chat room named "$roomTitle" (${world.titleEn}).
            Recent room messages:
            $contextTranscript

            Direct question for @Nova: "$question"
            $langNote
        """.trimIndent()

        val response = withTimeout(FAST_TIMEOUT_MS) {
            chatMentorModel.generateContent(prompt)
        }
        return response.text?.trim()?.takeIf { it.isNotEmpty() }
            ?: throw IllegalStateException("Nova returned an empty chat reply.")
    }

    suspend fun pingAiHealth(context: Context, isArabic: Boolean): AiHealthReport {
        val startMs = System.currentTimeMillis()
        val isDebug = BuildConfig.DEBUG
        val debugUuid = if (isDebug) readAppCheckDebugSecret(context) else null
        val (hasRecaptchaKey, appCheckOk, appCheckErr) = diagnoseAppCheckStatus(context)

        return try {
            val response = withTimeout(FAST_TIMEOUT_MS) {
                healthPingModel.generateContent("Reply with strictly one word: OK")
            }
            val elapsed = System.currentTimeMillis() - startMs
            val okText = !response.text.isNullOrBlank()
            val detail = if (isArabic) {
                if (okText) {
                    "اتصال الذكاء الاصطناعي سليم ويعمل بكفاءة (${elapsed} ms). ${if (isDebug) "وضع التطوير Debug مفعل." else "وضع الإنتاج Release reCAPTCHA مفعل."}"
                } else {
                    "استجاب النموذج بنص فارغ."
                }
            } else {
                if (okText) {
                    "Gemini AI & Firebase backend healthy (${elapsed} ms). ${if (isDebug) "Debug App Check active." else "Release reCAPTCHA active."}"
                } else {
                    "Model responded with empty text."
                }
            }
            AiHealthReport(
                isDebugBuild = isDebug,
                hasRecaptchaKey = hasRecaptchaKey,
                debugUuid = debugUuid,
                appCheckTokenOk = appCheckOk,
                aiPingOk = okText,
                latencyMs = elapsed,
                detailMessage = detail
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI health ping failed", e)
            val elapsed = System.currentTimeMillis() - startMs
            val friendly = NovaAiService.mapFriendlyError(e, isArabic)
            val extra = appCheckErr?.takeIf { it.isNotBlank() }?.let { "\n($it)" }.orEmpty()
            AiHealthReport(
                isDebugBuild = isDebug,
                hasRecaptchaKey = hasRecaptchaKey,
                debugUuid = debugUuid,
                appCheckTokenOk = appCheckOk,
                aiPingOk = false,
                latencyMs = elapsed,
                detailMessage = "$friendly$extra"
            )
        }
    }
}
