package com.example.data

import android.util.Log
import com.example.model.ChallengeQuestion
import com.example.model.ConfusionHelp
import com.example.model.CurriculumExamPrep
import com.example.model.ExplainEvaluation
import com.example.model.LabType
import com.example.model.LearnerFollowUpContext
import com.example.model.MentorCheckIn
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
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "NovaAiService"
private const val AI_TIMEOUT_MS = 60_000L

private fun JSONArray?.toCleanStringList(): List<String> {
    if (this == null) return emptyList()
    return (0 until length())
        .mapNotNull { idx -> optString(idx, "").trim().takeIf { it.isNotEmpty() } }
}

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

    private val checkInSchema = Schema.obj(
        properties = mapOf(
            "greetingMessage" to Schema.string("Warm, friendly teacher+friend greeting mentioning the learner's name and current status (2-3 sentences)"),
            "lessonFollowUpTip" to Schema.string("Specific follow-up advice referencing their completed lessons, low scores if any, or exact next lesson"),
            "friendlyPrompt" to Schema.string("Curious friend-like question inviting the learner to share an idea or test themselves"),
            "suggestedStarter" to Schema.string("Short ready-to-send prompt for Nova chat")
        )
    )

    private val checkInModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = checkInSchema
            }
        )
    }

    private val examPrepSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string("Revision title matching the exact grade and subject"),
            "keyFormulasOrConcepts" to Schema.array(Schema.string(), "4-6 crisp takeaways/formulas strictly from the syllabus"),
            "qaQuestions" to Schema.array(Schema.string(), "3 exam-style short questions"),
            "qaAnswers" to Schema.array(Schema.string(), "3 matching model answers strictly within syllabus"),
            "examTip" to Schema.string("Actionable exam readiness tip")
        )
    )

    private val examPrepModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = examPrepSchema
            }
        )
    }

    private fun buildSystemGuidance(
        role: NovaRole,
        world: NovaWorld,
        topic: String,
        profile: UserProfile?,
        followUp: LearnerFollowUpContext?,
        isArabic: Boolean,
        novaLite: Boolean
    ): String {
        val langInstruction = if (isArabic) {
            "Respond in clear, warm, encouraging Modern Standard Arabic (with technical terms in English in parentheses where helpful)."
        } else {
            "Respond in clear, warm, encouraging English."
        }
        val roleInstruction = when (role) {
            NovaRole.TEACHER -> "Act as Nova Teacher: give structured, intuitive step-by-step explanations, check understanding, and follow up on lessons like a caring personal professor."
            NovaRole.GUIDE -> "Act as Nova Guide: diagnose weak spots from their scores, connect concepts across lessons, and suggest practical exercises or Nova Lab experiments."
            NovaRole.PARTNER -> "Act as Nova Friend & Study Partner: converse like a supportive friend — brainstorm ideas together, ask engaging questions, quiz the learner playfully, and celebrate wins."
        }
        val liteInstruction = if (novaLite) {
            "Nova Lite mode is ON: keep responses concise and compact (<= 120 words) to minimize bandwidth."
        } else {
            "Keep formatting clean, readable, and natural for both reading and voice playback (avoid noisy markdown clutter)."
        }
        val learnerName = followUp?.learnerName ?: profile?.displayName?.ifBlank { "Learner" } ?: "Learner"
        val goals = profile?.learningGoals?.takeIf { it.isNotEmpty() }?.joinToString(", ") ?: "General mastery"
        val interests = profile?.interests?.takeIf { it.isNotEmpty() }?.joinToString(", ") ?: "STEM & interdisciplinary learning"
        val progressBlock = if (followUp != null) {
            """
            Learner Name: $learnerName | XP: ${followUp.xpPoints} | Streak: ${followUp.streakDays} days
            Lessons Progress: ${followUp.completedCount}/${followUp.totalLessons} completed.
            Completed Lessons: ${followUp.completedLessonTitles.ifEmpty { listOf("None yet") }.joinToString(", ")}
            Next Recommended Lesson: ${followUp.nextLessonTitle ?: "All core lessons completed!"}
            Bookmarked for Review: ${followUp.bookmarkedTitles.ifEmpty { listOf("None") }.joinToString(", ")}
            Recent Practice/Quizzes: ${followUp.recentPracticeSummary}
            Topics needing gentle follow-up: ${followUp.needsReviewTopics.ifEmpty { listOf("None") }.joinToString(", ")}
            """.trimIndent()
        } else {
            "Learner Name: $learnerName"
        }

        val curriculumContract = if (followUp != null && (followUp.strictCurriculumLock || !followUp.subjectName.isNullOrBlank())) {
            val unitsText = followUp.curriculumUnitTitles.joinToString(" | ").ifBlank { topic }
            """
            ============================================================
            STRICT CURRICULUM BOUNDARY CONTRACT (MUST OBEY 100%):
            Selected Stage: ${world.titleEn} (${world.titleAr})
            Academic Year: ${followUp.academicYear ?: "Current Year"}
            Grade / Semester: ${followUp.gradeOrLevel ?: "Selected Grade"}
            Subject: ${followUp.subjectName ?: topic}
            Official Textbook / Reference: ${followUp.textbookTitle ?: "Approved Curriculum"}
            Units in Scope: $unitsText
            Stored Syllabus Content:
            ${followUp.syllabusExcerpt?.take(2500) ?: "Follow strictly the grade/semester and subject listed above."}
            RULES:
            1. NEVER introduce topics, formulas, or material outside this Academic Year, Grade/Semester, Subject, and stored Textbook syllabus.
            2. Track and follow up with the learner unit-by-unit inside this exact syllabus.
            3. If the learner asks something from a higher grade or an unrelated curriculum, kindly explain that it is outside their selected [${followUp.gradeOrLevel ?: ""} - ${followUp.subjectName ?: ""}] syllabus and guide them right back to their approved units.
            ============================================================
            """.trimIndent()
        } else {
            ""
        }

        return """
            You are Nova (نوفا), both a dedicated personal teacher AND a supportive study friend in NovaLearn AI ("Ignite Your Potential.").
            Always engage warmly: share ideas, answer clearly, follow up on the learner's lessons and scores below, and offer quick mini-quizzes when helpful.
            Educational World: ${world.titleEn} (${world.titleAr}).
            Current Focus Topic: $topic.
            Learner Goals: $goals. Interests: $interests.
            $progressBlock
            $curriculumContract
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
        followUp: LearnerFollowUpContext?,
        isArabic: Boolean,
        novaLite: Boolean
    ): Flow<String> = flow {
        val systemInstruction = buildSystemGuidance(role, world, topic, profile, followUp, isArabic, novaLite)
        val learnerName = followUp?.learnerName ?: "Learner"
        val chatHistory = mutableListOf<Content>(
            content("user") { text(systemInstruction) },
            content("model") {
                text(
                    if (isArabic) "أهلاً بك يا $learnerName! أنا نوفا، معلمتك وصديقتك في ${world.titleAr}. أتابع معك دروسك خطوة بخطوة حول $topic."
                    else "Hey $learnerName! I'm Nova, your teacher and study friend in ${world.titleEn}. I'm tracking your lessons around $topic!"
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
            strengths = strengthsArr.toCleanStringList(),
            clarifyPoints = clarifyArr.toCleanStringList(),
            visualSteps = stepsArr.toCleanStringList(),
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
            keySteps = stepsArr.toCleanStringList(),
            diagramTitle = json.optString("diagramTitle", topic),
            diagramNodes = nodesArr.toCleanStringList(),
            recommendedLab = LabType.fromRaw(json.optString("recommendedLab")),
            labTip = json.optString("labTip", "")
        )
    }

    suspend fun generateAdaptiveChallenge(
        world: NovaWorld,
        topic: String,
        isArabic: Boolean,
        curriculumScopeContext: String? = null
    ): List<ChallengeQuestion> {
        val langNote = if (isArabic) "Write all questions, options, and explanations in clear Arabic." else "Write all questions, options, and explanations in English."
        val scopeRule = if (!curriculumScopeContext.isNullOrBlank()) {
            "\nSTRICT CURRICULUM SCOPE (MUST NOT GO OUTSIDE THIS SYLLABUS):\n$curriculumScopeContext\nGenerate all 4 questions strictly from the textbook, grade/semester, and syllabus above."
        } else ""
        val prompt = """
            Generate a 4-question progressive conceptual challenge for ${world.titleEn} focused on "$topic".
            $scopeRule
            $langNote
            Ensure every question has exactly 4 options and correctIndex is 0, 1, 2, or 3.
        """.trimIndent()

        val response = withTimeout(AI_TIMEOUT_MS) {
            challengeModel.generateContent(prompt)
        }
        val jsonString = response.text ?: throw IllegalStateException("Empty response from Nova.")
        val json = JSONObject(jsonString)
        val arr = json.optJSONArray("questions") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { idx ->
            val q = arr.optJSONObject(idx) ?: return@mapNotNull null
            val opts = q.optJSONArray("options").toCleanStringList()
            val qText = q.optString("question", "").trim()
            if (qText.isEmpty() || opts.isEmpty()) return@mapNotNull null
            ChallengeQuestion(
                question = qText,
                options = opts,
                correctIndex = q.optInt("correctIndex", 0).coerceIn(0, (opts.size - 1).coerceAtLeast(0)),
                explanation = q.optString("explanation", "")
            )
        }
    }

    suspend fun generateCurriculumExamPrep(
        world: NovaWorld,
        academicYear: String,
        gradeOrLevel: String,
        subjectName: String,
        textbookTitle: String,
        syllabusContent: String,
        isArabic: Boolean
    ): CurriculumExamPrep {
        val langNote = if (isArabic) "All JSON text fields MUST be in clear Arabic." else "All JSON text fields MUST be in clear English."
        val prompt = """
            Prepare a focused Exam Revision Pack strictly inside this curriculum:
            Stage: ${world.titleEn} | Year: $academicYear | Grade/Semester: $gradeOrLevel
            Subject: $subjectName | Textbook: $textbookTitle
            Syllabus: ${syllabusContent.take(3000)}
            Do NOT include any concepts outside this syllabus.
            $langNote
        """.trimIndent()
        val response = withTimeout(AI_TIMEOUT_MS) {
            examPrepModel.generateContent(prompt)
        }
        val json = JSONObject(response.text ?: throw IllegalStateException("Empty exam prep from Nova."))
        val conceptsArr = json.optJSONArray("keyFormulasOrConcepts")
        val qArr = json.optJSONArray("qaQuestions")
        val aArr = json.optJSONArray("qaAnswers")
        val pairs = buildList {
            val count = minOf(qArr?.length() ?: 0, aArr?.length() ?: 0)
            for (i in 0 until count) {
                val q = qArr?.optString(i, "").orEmpty().trim()
                val a = aArr?.optString(i, "").orEmpty().trim()
                if (q.isNotEmpty() && a.isNotEmpty()) add(q to a)
            }
        }
        return CurriculumExamPrep(
            title = json.optString("title", subjectName),
            keyFormulasOrConcepts = conceptsArr.toCleanStringList(),
            rapidQaPairs = pairs,
            examTip = json.optString("examTip", "")
        )
    }

    suspend fun generateMentorCheckIn(
        followUp: LearnerFollowUpContext,
        world: NovaWorld,
        isArabic: Boolean
    ): MentorCheckIn {
        val langNote = if (isArabic) {
            "All JSON text fields MUST be in warm, natural Arabic suitable for speaking aloud."
        } else {
            "All JSON text fields MUST be in warm, encouraging English suitable for speaking aloud."
        }
        val curriculumLine = if (!followUp.subjectName.isNullOrBlank()) {
            "Locked Curriculum: Year ${followUp.academicYear.orEmpty()} | ${followUp.gradeOrLevel.orEmpty()} | Subject: ${followUp.subjectName} | Book: ${followUp.textbookTitle.orEmpty()} | Units: ${followUp.curriculumUnitTitles.joinToString(", ")}. Stay strictly inside this selection!"
        } else {
            "No specific curriculum locked yet."
        }
        val prompt = """
            You are Nova, a warm personal teacher and close study friend greeting ${followUp.learnerName}.
            World: ${world.titleEn}.
            $curriculumLine
            Progress: ${followUp.completedCount}/${followUp.totalLessons} lessons completed (${followUp.completedLessonTitles.joinToString(", ").ifBlank { "starting fresh" }}).
            Next Lesson: ${followUp.nextLessonTitle ?: "All current lessons completed"}.
            Recent practice: ${followUp.recentPracticeSummary}.
            Topics needing review: ${followUp.needsReviewTopics.joinToString(", ").ifBlank { "none" }}.
            $langNote
            Generate a personalized greetingMessage, a concise lessonFollowUpTip referencing their exact grade/subject/book if locked, a curious friendlyPrompt inviting them to share ideas or take a quick quiz, and a suggestedStarter prompt.
        """.trimIndent()

        val response = withTimeout(AI_TIMEOUT_MS) {
            checkInModel.generateContent(prompt)
        }
        val jsonString = response.text ?: throw IllegalStateException("Empty check-in from Nova.")
        val json = JSONObject(jsonString)
        return MentorCheckIn(
            greetingMessage = json.optString("greetingMessage", ""),
            lessonFollowUpTip = json.optString("lessonFollowUpTip", ""),
            friendlyPrompt = json.optString("friendlyPrompt", ""),
            suggestedStarter = json.optString("suggestedStarter", "")
        )
    }

    companion object {
        fun buildInstantFallbackCheckIn(
            followUp: LearnerFollowUpContext,
            isArabic: Boolean
        ): MentorCheckIn {
            val nextTitle = followUp.nextLessonTitle
            return if (isArabic) {
                val greeting = if (followUp.completedCount == 0) {
                    "أهلاً بك يا ${followUp.learnerName} في منصة نوفا! أنا نوفا، معلمتك وصديقتك الذكية. سأتابع معك كل درس، أشاركك الأفكار، وأختبرك لنصل معاً لأفضل مستوى."
                } else {
                    "أهلاً بعودتك يا ${followUp.learnerName}! أنجزت حتى الآن ${followUp.completedCount} من ${followUp.totalLessons} دروس ولديك ${followUp.xpPoints} نقطة خبرة. أنا فخورة بتقدمك!"
                }
                val tip = if (followUp.needsReviewTopics.isNotEmpty()) {
                    "أنصحك نراجع معاً ${followUp.needsReviewTopics.first()} لنثبّت فهمك، ثم ننتقل إلى: ${nextTitle ?: "التحدي التكيفي"}."
                } else if (nextTitle != null) {
                    "خطوتنا التالية المقترحة هي درس: $nextTitle. هل تحب أن نبدأه معاً أو نختبر معلوماتك أولاً؟"
                } else {
                    "لقد أتممت كل الدروس الأساسية! تعال نبتكر أفكاراً جديدة أو نخوض تحدياً متقدماً."
                }
                MentorCheckIn(
                    greetingMessage = greeting,
                    lessonFollowUpTip = tip,
                    friendlyPrompt = "ما الفكرة أو السؤال الذي يدور في ذهنك اليوم لنفكر فيه معاً؟",
                    suggestedStarter = if (nextTitle != null) "اشرح لي درس $nextTitle كصديق ومعلم ثم اختبرني فيه" else "شاركني فكرة وتحدياً جديداً يناسب مستواي"
                )
            } else {
                val greeting = if (followUp.completedCount == 0) {
                    "Welcome ${followUp.learnerName}! I'm Nova, your personal AI teacher and study friend. I'll follow every lesson with you, brainstorm ideas together, and quiz you along the way."
                } else {
                    "Welcome back, ${followUp.learnerName}! You've completed ${followUp.completedCount} of ${followUp.totalLessons} lessons with ${followUp.xpPoints} XP. Great momentum!"
                }
                val tip = if (followUp.needsReviewTopics.isNotEmpty()) {
                    "Let's quickly review ${followUp.needsReviewTopics.first()} together, then dive into ${nextTitle ?: "an adaptive challenge"}."
                } else if (nextTitle != null) {
                    "Your next recommended lesson is $nextTitle. Ready to explore it or try a quick warm-up quiz?"
                } else {
                    "You finished all core lessons! Let's brainstorm new ideas or tackle an advanced challenge."
                }
                MentorCheckIn(
                    greetingMessage = greeting,
                    lessonFollowUpTip = tip,
                    friendlyPrompt = "What idea or question is on your mind today that we can explore together?",
                    suggestedStarter = if (nextTitle != null) "Teach me $nextTitle like a friend and then quiz me" else "Brainstorm a fresh idea and challenge me"
                )
            }
        }

        fun mapFriendlyError(e: Throwable, isArabic: Boolean): String {
            if (e is CancellationException && e !is TimeoutCancellationException) throw e
            Log.e(TAG, "Nova AI request failed", e)
            val msg = e.localizedMessage.orEmpty()
            return when {
                e is TimeoutCancellationException ->
                    if (isArabic) "انتهت مهلة استجابة نوفا (60 ثانية). تحقق من سرعة الإنترنت وحاول مرة أخرى."
                    else "Nova timed out after 60 seconds. Check your connection and try again."
                msg.contains("App Check", ignoreCase = true) ||
                    msg.contains("attestation", ignoreCase = true) ||
                    msg.contains("403", ignoreCase = true) ->
                    if (isArabic) {
                        "يلزم توثيق App Check في نسخة التطوير (Debug APK): افتح الملف الشخصي ← لوحة الإدارة لنسخ رمز Debug UUID وإضافته في Firebase Console (بينما نسخة Release تعمل تلقائياً للجميع عبر reCAPTCHA)."
                    } else {
                        "App Check verification required for sideloaded Debug APKs: open Profile -> Admin Console to copy this phone's Debug UUID into Firebase Console (Production Release builds verify automatically via reCAPTCHA)."
                    }
                msg.contains("429", ignoreCase = true) ||
                    msg.contains("quota", ignoreCase = true) ||
                    msg.contains("RESOURCE_EXHAUSTED", ignoreCase = true) ->
                    if (isArabic) "تم بلوغ الحد المؤقت لطلبات الذكاء الاصطناعي. انتظر دقيقة واحدة ثم أعد المحاولة."
                    else "AI rate limit reached temporarily. Please wait a minute and retry."
                msg.contains("UnknownHost", ignoreCase = true) ||
                    msg.contains("Unable to resolve host", ignoreCase = true) ||
                    msg.contains("ConnectException", ignoreCase = true) ->
                    if (isArabic) "لا يوجد اتصال مستقر بالإنترنت حالياً. تأكد من الشبكة وأعد المحاولة."
                    else "No stable internet connection detected. Please check your network and retry."
                else -> msg.ifBlank { if (isArabic) "تعذر الاتصال بنوفا حالياً." else "Unable to reach Nova right now." }
            }
        }
    }
}
