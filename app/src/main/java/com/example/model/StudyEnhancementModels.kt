package com.example.model

data class FlashcardItem(
    val front: String,
    val back: String,
    val hint: String
)

data class TimedExamPack(
    val title: String,
    val durationMinutes: Int,
    val flashcards: List<FlashcardItem>,
    val questions: List<ChallengeQuestion>
)

data class ExamResultSummary(
    val title: String,
    val scorePercent: Int,
    val correctCount: Int,
    val totalCount: Int,
    val elapsedSeconds: Int,
    val weakTopics: List<String>
)

data class MindMapBranch(
    val title: String,
    val detail: String,
    val subNodes: List<String>
)

data class MindMapGraph(
    val centerTopic: String,
    val summary: String,
    val branches: List<MindMapBranch>
)

data class StudyPlanTask(
    val id: String,
    val title: String,
    val subject: String,
    val minutes: Int,
    val dayIndex: Int,
    val completed: Boolean = false,
    val sourceLessonId: String? = null
)

data class LearnerBadge(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val descAr: String,
    val descEn: String,
    val progressText: String,
    val unlocked: Boolean
)

data class AiHealthReport(
    val isDebugBuild: Boolean,
    val hasRecaptchaKey: Boolean,
    val debugUuid: String?,
    val appCheckTokenOk: Boolean,
    val aiPingOk: Boolean,
    val latencyMs: Long,
    val detailMessage: String
)
