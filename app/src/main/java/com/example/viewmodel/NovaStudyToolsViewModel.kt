package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.PreferencesManager
import com.example.core.StudyReminderScheduler
import com.example.data.NovaAiService
import com.example.data.NovaFirestoreRepository
import com.example.data.NovaStudyAiService
import com.example.model.ExamResultSummary
import com.example.model.LabType
import com.example.model.LearnerBadge
import com.example.model.LessonProgress
import com.example.model.MindMapGraph
import com.example.model.NovaCatalog
import com.example.model.NovaWorld
import com.example.model.PracticeRecord
import com.example.model.StudyPlanTask
import com.example.model.TimedExamPack
import com.example.model.UiState
import com.example.model.UserProfile
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class NovaStudyToolsViewModel(
    private val firestoreRepo: NovaFirestoreRepository,
    private val studyAiService: NovaStudyAiService,
    private val prefsManager: PreferencesManager
) : ViewModel() {

    private val _feedbackMessage = MutableSharedFlow<String>(extraBufferCapacity = 6)
    val feedbackMessage: SharedFlow<String> = _feedbackMessage.asSharedFlow()

    private val _speakRequests = MutableSharedFlow<SpeakRequest>(extraBufferCapacity = 6)
    val speakRequests: SharedFlow<SpeakRequest> = _speakRequests.asSharedFlow()

    private val _examPackState = MutableStateFlow<UiState<TimedExamPack>>(UiState.Idle)
    val examPackState: StateFlow<UiState<TimedExamPack>> = _examPackState.asStateFlow()

    private val _lastExamSummary = MutableStateFlow<ExamResultSummary?>(null)
    val lastExamSummary: StateFlow<ExamResultSummary?> = _lastExamSummary.asStateFlow()

    private val _mindMapState = MutableStateFlow<UiState<MindMapGraph>>(UiState.Idle)
    val mindMapState: StateFlow<UiState<MindMapGraph>> = _mindMapState.asStateFlow()

    private val _studyPlanTasks = MutableStateFlow<List<StudyPlanTask>>(emptyList())
    val studyPlanTasks: StateFlow<List<StudyPlanTask>> = _studyPlanTasks.asStateFlow()

    init {
        viewModelScope.launch {
            val prefs = prefsManager.preferencesFlow.first()
            _studyPlanTasks.value = parsePlanJson(prefs.studyPlanJson)
        }
    }

    fun loadFlashcardsAndExam(
        world: NovaWorld,
        topic: String,
        isArabic: Boolean,
        scopeContext: String? = null
    ) {
        _lastExamSummary.value = null
        _examPackState.value = UiState.Loading
        viewModelScope.launch {
            try {
                val pack = studyAiService.generateFlashcardsAndTimedExam(world, topic, isArabic, scopeContext)
                _examPackState.value = UiState.Success(pack)
            } catch (e: Exception) {
                _examPackState.value = UiState.Error(NovaAiService.mapFriendlyError(e, isArabic))
            }
        }
    }

    fun submitTimedExamResult(
        world: NovaWorld,
        title: String,
        correctCount: Int,
        totalCount: Int,
        elapsedSeconds: Int,
        weakTopics: List<String>,
        isArabic: Boolean,
        autoVoice: Boolean
    ) {
        val pct = if (totalCount > 0) ((correctCount * 100) / totalCount).coerceIn(0, 100) else 0
        _lastExamSummary.value = ExamResultSummary(
            title = title,
            scorePercent = pct,
            correctCount = correctCount,
            totalCount = totalCount,
            elapsedSeconds = elapsedSeconds,
            weakTopics = weakTopics
        )
        viewModelScope.launch {
            firestoreRepo.savePracticeRecord(
                world = world,
                labType = LabType.CHALLENGE_QUIZ.name,
                title = if (isArabic) "امتحان مؤقت: $title" else "Timed Exam: $title",
                summary = if (isArabic) "$correctCount من $totalCount خلال ${elapsedSeconds}ث" else "$correctCount/$totalCount in ${elapsedSeconds}s",
                score = pct
            )
            _feedbackMessage.tryEmit(
                if (isArabic) "تم حفظ نتيجة الامتحان المؤقت: $pct% (+15 XP)"
                else "Timed exam score saved: $pct% (+15 XP)"
            )
            if (autoVoice) {
                val msg = if (isArabic) {
                    "أنهيت الامتحان المؤقت بنتيجة $pct بالمئة، أجبت على $correctCount من $totalCount في $elapsedSeconds ثانية."
                } else {
                    "You finished the timed exam with $pct percent, scoring $correctCount out of $totalCount in $elapsedSeconds seconds."
                }
                _speakRequests.tryEmit(SpeakRequest(msg, isArabic, "timed_exam_${System.currentTimeMillis()}"))
            }
        }
    }

    fun generateMindMap(
        world: NovaWorld,
        topic: String,
        isArabic: Boolean,
        scopeContext: String? = null
    ) {
        _mindMapState.value = UiState.Loading
        viewModelScope.launch {
            try {
                val graph = studyAiService.generateMindMap(world, topic, isArabic, scopeContext)
                _mindMapState.value = UiState.Success(graph)
            } catch (e: Exception) {
                _mindMapState.value = UiState.Error(NovaAiService.mapFriendlyError(e, isArabic))
            }
        }
    }

    fun resetMindMap() {
        _mindMapState.value = UiState.Idle
    }

    fun buildSmartWeeklyPlan(
        world: NovaWorld,
        progressList: List<LessonProgress>,
        records: List<PracticeRecord>,
        isArabic: Boolean
    ) {
        val completedIds = progressList.filter { it.completed }.map { it.lessonId }.toSet()
        val worldLessons = NovaCatalog.lessons.filter { it.world == world }
        val otherLessons = NovaCatalog.lessons.filter { it.world != world }
        val prioritized = (worldLessons.filter { it.id !in completedIds } +
            worldLessons.filter { it.id in completedIds } +
            otherLessons.filter { it.id !in completedIds }).distinctBy { it.id }

        val weakTasks = records.filter { it.score < 75L }.distinctBy { it.title }.take(2).mapIndexed { idx, rec ->
            StudyPlanTask(
                id = "weak_${System.currentTimeMillis()}_$idx",
                title = if (isArabic) "تقوية: ${rec.title}" else "Reinforce: ${rec.title}",
                subject = world.name,
                minutes = 15,
                dayIndex = idx % 7,
                completed = false
            )
        }
        val lessonTasks = prioritized.take(7 - weakTasks.size).mapIndexed { idx, lesson ->
            StudyPlanTask(
                id = "plan_${lesson.id}_${System.currentTimeMillis()}",
                title = if (isArabic) lesson.titleAr else lesson.titleEn,
                subject = if (isArabic) lesson.subjectAr else lesson.subjectEn,
                minutes = lesson.durationMinutes.coerceIn(10, 45),
                dayIndex = (idx + weakTasks.size) % 7,
                completed = false,
                sourceLessonId = lesson.id
            )
        }
        val combined = weakTasks + lessonTasks
        if (combined.isEmpty()) {
            _feedbackMessage.tryEmit(
                if (isArabic) "لا توجد دروس أو مهام تدريب متاحة لإنشاء خطة حالياً. يمكنك إضافة مهمة يدوياً."
                else "No lessons or practice tasks are available for a plan right now. You can add a task manually."
            )
            return
        }
        persistStudyPlan(combined)
        _feedbackMessage.tryEmit(
            if (isArabic) "تم توليد خطة ذكية لـ 7 أيام حسب تقدمك!"
            else "Generated smart 7-day plan from your progress!"
        )
    }

    fun addCustomPlanTask(title: String, subject: String, minutes: Int, dayIndex: Int) {
        if (title.isBlank()) return
        val newTask = StudyPlanTask(
            id = "custom_${System.currentTimeMillis()}",
            title = title.trim().take(120),
            subject = subject.trim().ifBlank { "Study" }.take(60),
            minutes = minutes.coerceIn(5, 180),
            dayIndex = dayIndex.coerceIn(0, 6),
            completed = false
        )
        persistStudyPlan(listOf(newTask) + _studyPlanTasks.value)
    }

    fun togglePlanTaskCompleted(taskId: String, isArabic: Boolean) {
        var awarded = false
        val updated = _studyPlanTasks.value.map { task ->
            if (task.id == taskId) {
                val nextDone = !task.completed
                if (nextDone) awarded = true
                task.copy(completed = nextDone)
            } else task
        }
        persistStudyPlan(updated)
        if (awarded) {
            viewModelScope.launch {
                firestoreRepo.awardXp(10L)
                _feedbackMessage.tryEmit(
                    if (isArabic) "تم إنجاز مهمة دراسية (+10 XP)" else "Study task completed (+10 XP)"
                )
            }
        }
    }

    fun deletePlanTask(taskId: String) {
        persistStudyPlan(_studyPlanTasks.value.filterNot { it.id == taskId })
    }

    fun setStudyRemindersEnabled(context: Context, enabled: Boolean, isArabic: Boolean) {
        viewModelScope.launch {
            prefsManager.setStudyReminderEnabled(enabled)
            if (enabled) {
                StudyReminderScheduler.scheduleDailyReminder(context.applicationContext, isArabic)
                _feedbackMessage.tryEmit(
                    if (isArabic) "تم تفعيل التذكير الدراسي اليومي (6:30 مساءً)"
                    else "Daily study reminder scheduled (6:30 PM)"
                )
            } else {
                StudyReminderScheduler.cancelDailyReminder(context.applicationContext)
                _feedbackMessage.tryEmit(
                    if (isArabic) "تم إيقاف التذكير اليومي" else "Daily reminder disabled"
                )
            }
        }
    }

    private fun persistStudyPlan(tasks: List<StudyPlanTask>) {
        _studyPlanTasks.value = tasks
        val arr = JSONArray()
        tasks.forEach { t ->
            arr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("subject", t.subject)
                    put("minutes", t.minutes)
                    put("dayIndex", t.dayIndex)
                    put("completed", t.completed)
                    if (t.sourceLessonId != null) put("sourceLessonId", t.sourceLessonId)
                }
            )
        }
        viewModelScope.launch {
            prefsManager.setStudyPlanJson(arr.toString())
        }
    }

    private fun parsePlanJson(raw: String): List<StudyPlanTask> {
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                val id = obj.optString("id", "").ifBlank { "t_$idx" }
                val title = obj.optString("title", "").trim()
                if (title.isEmpty()) return@mapNotNull null
                StudyPlanTask(
                    id = id,
                    title = title,
                    subject = obj.optString("subject", "Study"),
                    minutes = obj.optInt("minutes", 15).coerceIn(5, 180),
                    dayIndex = obj.optInt("dayIndex", 0).coerceIn(0, 6),
                    completed = obj.optBoolean("completed", false),
                    sourceLessonId = obj.optString("sourceLessonId", "").takeIf { it.isNotBlank() }
                )
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        fun computeBadges(
            profile: UserProfile?,
            progressList: List<LessonProgress>,
            records: List<PracticeRecord>,
            postsCount: Int
        ): List<LearnerBadge> {
            val xp = profile?.xpPoints ?: 0L
            val streak = profile?.streakDays ?: 0L
            val completedLessons = progressList.count { it.completed }
            val highScores = records.count { it.score >= 85L }

            return listOf(
                LearnerBadge(
                    id = "first_lesson",
                    titleAr = "بداية الإتقان",
                    titleEn = "First Milestone",
                    descAr = "أتمم أول درس لك في المنصة",
                    descEn = "Complete your first lesson",
                    progressText = "${minOf(completedLessons, 1)} / 1",
                    unlocked = completedLessons >= 1
                ),
                LearnerBadge(
                    id = "scholar_5",
                    titleAr = "باحث مثابر",
                    titleEn = "Dedicated Scholar",
                    descAr = "أتمم 5 دروس أو أكثر",
                    descEn = "Complete 5+ lessons",
                    progressText = "${minOf(completedLessons, 5)} / 5",
                    unlocked = completedLessons >= 5
                ),
                LearnerBadge(
                    id = "ace_exam",
                    titleAr = "متفوق الاختبارات",
                    titleEn = "Exam Ace",
                    descAr = "احصل على 85%+ في 3 تحديات أو تجارب",
                    descEn = "Score 85%+ in 3 labs or exams",
                    progressText = "${minOf(highScores, 3)} / 3",
                    unlocked = highScores >= 3
                ),
                LearnerBadge(
                    id = "xp_250",
                    titleAr = "نجم نوفا (250 XP)",
                    titleEn = "Nova Star (250 XP)",
                    descAr = "اجمع 250 نقطة خبرة",
                    descEn = "Earn 250 total XP",
                    progressText = "${minOf(xp, 250L)} / 250",
                    unlocked = xp >= 250L
                ),
                LearnerBadge(
                    id = "streak_3",
                    titleAr = "الالتزام المستمر",
                    titleEn = "Streak Keeper",
                    descAr = "حافظ على سلسلة تعلم لمدة 3 أيام",
                    descEn = "Reach a 3-day study streak",
                    progressText = "${minOf(streak, 3L)} / 3",
                    unlocked = streak >= 3L
                ),
                LearnerBadge(
                    id = "community_voice",
                    titleAr = "صانع الأثر",
                    titleEn = "Community Contributor",
                    descAr = "شارك فائدة أو سؤالاً في المجتمع",
                    descEn = "Publish a learning post",
                    progressText = "${minOf(postsCount, 1)} / 1",
                    unlocked = postsCount >= 1
                )
            )
        }
    }
}
