package com.example.data

import android.util.Log
import com.example.model.ChallengeQuestion
import com.example.model.ConfusionHelp
import com.example.model.ExplainEvaluation
import com.example.model.LabType
import com.example.model.NovaChatMessage
import com.example.model.NovaRole
import com.example.model.NovaWorld
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "NovaAiService"
private const val AI_TIMEOUT_MS = 60_000L

class NovaAiService {

    private val chatModel by lazy {
        Firebase.ai.generativeModel(modelName = "gemini-3.8-flash")
    }

    private val explainSchema = Schema.obj(
        properties = mapOf(
            "masteryScore" to Schema.integer("Comprehension score from 0 to 100"),
            "strengths" to Schema.array(Schema.string(), "2-3 points the learner got right or key takeaways"),
            "clarifyPoints" to Schema.array(Schema.string(), "1-3 gentle corrections or nuances to strengthen"),
            "visualSteps" to Schema.array(Schema.string(), "3-4 concise sequential concept blocks for visual review"),
            "nextStep" to Schema.string("Actionable next learning or lab step")
        )
    )

    private val explainModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = explainSchema
            }
        )
    }

    private val confusionSchema = Schema.obj(
        properties = mapOf(
            "simpleAnalogy" to Schema.string("Crystal-clear everyday analogy explaining the core concept"),
            "keySteps" to Schema.array(Schema.string(), "3 short numbered building-block explanations"),
            "diagramTitle" to Schema.string("Short title for a visual concept diagram"),
            "diagramNodes" to Schema.array(Schema.string(), "3 to 4 short causal node labels for a diagram flow"),
            "recommendedLab" to Schema.enumeration(
                listOf("PROJECTILE_LAB", "COMPOUND_LAB", "ALGORITHM_LAB", "RESEARCH_SYNTHESIS"),
                "Most relevant hands-on lab type"
            ),
            "labTip" to Schema.string("What parameter or experiment to try inside the recommended lab")
        )
    )

    private val confusionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = confusionSchema
            }
        )
    }

    private val challengeSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string("Clear question stem"),
                        "options" to Schema.array(Schema.string(), "Exactly 4 answer choices"),
                        "correctIndex" to Schema.integer("0-based index of the correct option (0..3)"),
                        "explanation" to Schema.string("Concise educational explanation of the right answer")
                    )
                ),
                description = "4 progressive conceptual multiple-choice questions"
            )
        )
    )

    private val challengeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = challengeSchema
            }
        )
    }

    private fun buildSystemGuidance(
        role: NovaRole,
        world: NovaWorld,
        topic: String,
        profile: UserProfile?,
        isArabic: Boolean,
        novaLite: Boolean
    ): String {
        val langInstruction = if (isArabic) {
            "Respond in clear, natural, high-quality Modern Standard Arabic (with technical terms in English in parentheses where helpful)."
        } else {
            "Respond in clear, encouraging English."
        }
        val roleInstruction = when (role) {
            NovaRole.TEACHER -> "Act as Nova Teacher: give structured, intuitive step-by-step explanations with concrete examples."
            NovaRole.GUIDE -> "Act as Nova Guide: diagnose potential weak spots, connect concepts, and suggest practical exercises or Nova Lab experiments."
            NovaRole.PARTNER -> "Act as Nova Partner: think collaboratively using Socratic questions and brief prompts to co-solve with the learner."
        }
        val liteInstruction = if (novaLite) {
            "Nova Lite mode is ON: keep responses concise and compact (<= 120 words) to minimize bandwidth."
        } else {
            "Keep formatting clean, readable, and well-structured without noisy markdown clutter."
        }
        val goals = profile?.learningGoals?.takeIf { it.isNotEmpty() }?.joinToString(", ") ?: "General mastery"
        val interests = profile?.interests?.takeIf { it.isNotEmpty() }?.joinToString(", ") ?: "STEM & interdisciplinary learning"

        return """
            You are Nova (نوفا), the personalized AI learning mentor of NovaLearn AI ("Ignite Your Potential.").
            Educational World: ${world.titleEn} (${world.titleAr}).
            Current Focus Topic: $topic.
            Learner Goals: $goals. Interests: $interests.
            $roleInstruction
            $langInstruction
            $liteInstruction
        """.trimIndent()
    }

    fun streamNovaCompanion(
        userPrompt: String,
        history: List<NovaChatMessage>,
        role: NovaRole,
        world: NovaWorld,
        topic: String,
        profile: UserProfile?,
        isArabic: Boolean,
        novaLite: Boolean
    ): Flow<String> = flow {
        val systemInstruction = buildSystemGuidance(role, world, topic, profile, isArabic, novaLite)
        val chatHistory = mutableListOf<Content>(
            content("user") { text(systemInstruction) },
            content("model") {
                text(
                    if (isArabic) "أهلاً بك! أنا نوفا، رفيقك التعليمي في ${world.titleAr}. لنستكشف $topic معاً."
                    else "Hello! I'm Nova, your companion in ${world.titleEn}. Let's explore $topic together."
                )
            }
        )
        history.takeLast(6).forEach { msg ->
            if (msg.text.isNotBlank()) {
                chatHistory.add(content(if (msg.isUser) "user" else "model") { text(msg.text) })
            }
        }
        val chat = chatModel.startChat(history = chatHistory)
        val accumulated = StringBuilder()
        withTimeout(AI_TIMEOUT_MS) {
            chat.sendMessageStream(userPrompt).collect { chunk ->
                val part = chunk.text.orEmpty()
                if (part.isNotEmpty()) {
                    accumulated.append(part)
                    emit(accumulated.toString())
                }
            }
        }
        if (accumulated.isBlank()) {
            throw IllegalStateException("Nova returned an empty response.")
        }
    }

    suspend fun evaluateExplainItBack(
        topic: String,
        world: NovaWorld,
        learnerExplanation: String?,
        reexplainMode: Boolean,
        isArabic: Boolean
    ): ExplainEvaluation {
        val langNote = if (isArabic) "All JSON text fields MUST be in clear Arabic." else "All JSON text fields MUST be in clear English."
        val prompt = if (reexplainMode || learnerExplanation.isNullOrBlank()) {
            """
            The learner is studying "$topic" in ${world.titleEn} and wants you to RE-EXPLAIN it using a fresh, simpler mental model.
            $langNote
            Set masteryScore to 85 (fresh explanation boost), strengths to 2 key pillars of the concept, clarifyPoints to 2 common pitfalls to avoid, visualSteps to 4 crisp sequential building blocks, and nextStep to a concrete practice action.
            """.trimIndent()
        } else {
            """
            The learner is studying "$topic" in ${world.titleEn} and explained it back as:
            "$learnerExplanation"
            $langNote
            Evaluate their comprehension constructively: assign masteryScore (0-100), strengths (what they understood well), clarifyPoints (gentle corrections or missing nuances), visualSteps (3-4 structured steps summarizing the accurate model), and nextStep.
            """.trimIndent()
        }

        val response = withTimeout(AI_TIMEOUT_MS) {
            explainModel.generateContent(prompt)
        }
        val jsonString = response.text ?: throw IllegalStateException("Empty response from Nova.")
        val json = JSONObject(jsonString)
        val strengthsArr = json.optJSONArray("strengths")
        val clarifyArr = json.optJSONArray("clarifyPoints")
        val stepsArr = json.optJSONArray("visualSteps")

        return ExplainEvaluation(
            masteryScore = json.optInt("masteryScore", 80).coerceIn(0, 100),
            strengths = (0 until (strengthsArr?.length() ?: 0)).map { strengthsArr!!.getString(it) },
            clarifyPoints = (0 until (clarifyArr?.length() ?: 0)).map { clarifyArr!!.getString(it) },
            visualSteps = (0 until (stepsArr?.length() ?: 0)).map { stepsArr!!.getString(it) },
            nextStep = json.optString("nextStep", "")
        )
    }

    suspend fun explainConfusion(
        topic: String,
        world: NovaWorld,
        confusionNote: String,
        isArabic: Boolean
    ): ConfusionHelp {
        val langNote = if (isArabic) "All JSON text fields (except recommendedLab enum) MUST be in clear Arabic." else "All JSON text fields MUST be in English."
        val specific = confusionNote.trim().ifBlank { "I feel stuck on the core intuition of this topic." }
        val prompt = """
            The learner clicked the Nova Confusion Button while studying "$topic" in ${world.titleEn}.
            Learner's confusion note: "$specific"
            $langNote
            Provide an instant, reassuring simpleAnalogy, 3 keySteps, a visual diagramTitle and 4 short diagramNodes showing cause->effect flow, the best recommendedLab enum from [PROJECTILE_LAB, COMPOUND_LAB, ALGORITHM_LAB, RESEARCH_SYNTHESIS], and a specific labTip.
        """.trimIndent()

        val response = withTimeout(AI_TIMEOUT_MS) {
            confusionModel.generateContent(prompt)
        }
        val jsonString = response.text ?: throw IllegalStateException("Empty response from Nova.")
        val json = JSONObject(jsonString)
        val stepsArr = json.optJSONArray("keySteps")
        val nodesArr = json.optJSONArray("diagramNodes")

        return ConfusionHelp(
            simpleAnalogy = json.optString("simpleAnalogy", ""),
            keySteps = (0 until (stepsArr?.length() ?: 0)).map { stepsArr!!.getString(it) },
            diagramTitle = json.optString("diagramTitle", topic),
            diagramNodes = (0 until (nodesArr?.length() ?: 0)).map { nodesArr!!.getString(it) },
            recommendedLab = LabType.fromRaw(json.optString("recommendedLab")),
            labTip = json.optString("labTip", "")
        )
    }

    suspend fun generateAdaptiveChallenge(
        world: NovaWorld,
        topic: String,
        isArabic: Boolean
    ): List<ChallengeQuestion> {
        val langNote = if (isArabic) "Write all questions, options, and explanations in clear Arabic." else "Write all questions, options, and explanations in English."
        val prompt = """
            Generate a 4-question progressive conceptual challenge for ${world.titleEn} focused on "$topic".
            $langNote
            Ensure every question has exactly 4 options and correctIndex is 0, 1, 2, or 3.
        """.trimIndent()

        val response = withTimeout(AI_TIMEOUT_MS) {
            challengeModel.generateContent(prompt)
        }
        val jsonString = response.text ?: throw IllegalStateException("Empty response from Nova.")
        val json = JSONObject(jsonString)
        val arr = json.getJSONArray("questions")
        return (0 until arr.length()).map { idx ->
            val q = arr.getJSONObject(idx)
            val optsArr = q.getJSONArray("options")
            val opts = (0 until optsArr.length()).map { optsArr.getString(it) }
            ChallengeQuestion(
                question = q.getString("question"),
                options = opts,
                correctIndex = q.optInt("correctIndex", 0).coerceIn(0, (opts.size - 1).coerceAtLeast(0)),
                explanation = q.optString("explanation", "")
            )
        }
    }

    companion object {
        fun mapFriendlyError(e: Throwable, isArabic: Boolean): String {
            if (e is CancellationException && e !is TimeoutCancellationException) throw e
            Log.e(TAG, "Nova AI request failed", e)
            return when (e) {
                is TimeoutCancellationException ->
                    if (isArabic) "انتهت مهلة استجابة نوفا (60 ثانية). يرجى المحاولة مرة أخرى."
                    else "Nova timed out after 60 seconds. Please try again."
                else -> e.localizedMessage ?: (if (isArabic) "تعذر الاتصال بنوفا حالياً." else "Unable to reach Nova right now.")
            }
        }
    }
}
