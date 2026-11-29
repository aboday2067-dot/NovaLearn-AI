package com.example.model

data class VisualLensAnalysis(
    val detectedTopic: String,
    val whatYouDidRight: String,
    val mistakeOrGap: String,
    val stepByStepHints: List<String>,
    val guidingQuestion: String,
    val masteryReadinessScore: Int
)

data class TeachMessage(
    val id: String,
    val isLearner: Boolean,
    val text: String,
    val misconceptionHint: String = "",
    val clarityScore: Int? = null
)

data class TeachNovaTurnResult(
    val studentReaction: String,
    val studentQuestion: String,
    val subtleMisconceptionToSpot: String,
    val clarityScore: Int,
    val conceptsCovered: List<String>,
    val mastered: Boolean
)

enum class ReviewUrgency {
    NEEDS_REINFORCEMENT,
    DUE_REVIEW,
    NOT_STARTED,
    MASTERED
}

data class SpacedReviewItem(
    val lesson: LessonCatalogItem,
    val masteryPercent: Int,
    val urgency: ReviewUrgency,
    val reasonEn: String,
    val reasonAr: String,
    val urgencyScore: Int,
    val recommendedMinutes: Int
)

data class WorldMasteryPoint(
    val world: NovaWorld,
    val masteryPercent: Int,
    val completedCount: Int,
    val totalCount: Int
)

data class DebateMessage(
    val id: String,
    val isLearner: Boolean,
    val text: String,
    val counterArgument: String = "",
    val evidenceChallenge: String = "",
    val strengthFeedback: String = "",
    val synthesisTakeaway: String = "",
    val logicScore: Int? = null
)

data class SocraticDebateTurnResult(
    val counterArgument: String,
    val evidenceChallenge: String,
    val logicScore: Int,
    val strengthFeedback: String,
    val synthesisTakeaway: String
)
