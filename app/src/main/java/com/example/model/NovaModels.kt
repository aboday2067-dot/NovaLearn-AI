package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class NovaWorld(
    val titleEn: String,
    val titleAr: String,
    val subtitleEn: String,
    val subtitleAr: String
) {
    SCHOOL(
        titleEn = "Nova School",
        titleAr = "مدرسة نوفا",
        subtitleEn = "Foundations, STEM & guided practice",
        subtitleAr = "الأساسيات والمواد الدراسية والتدريب"
    ),
    UNIVERSITY(
        titleEn = "Nova University",
        titleAr = "جامعة نوفا",
        subtitleEn = "Academic depth, majors & mastery",
        subtitleAr = "المقررات الجامعية والمفاهيم المتقدمة"
    ),
    PROFESSIONAL(
        titleEn = "Nova Professional",
        titleAr = "نوفا المهني",
        subtitleEn = "Career tracks, projects & applied skills",
        subtitleAr = "المسارات المهنية والمشاريع العملية"
    ),
    RESEARCH(
        titleEn = "Nova Research",
        titleAr = "نوفا للأبحاث",
        subtitleEn = "Papers, synthesis & academic writing",
        subtitleAr = "تحليل الأوراق العلمية والكتابة الأكاديمية"
    );

    companion object {
        fun fromRaw(raw: String?): NovaWorld =
            entries.firstOrNull { it.name == raw } ?: SCHOOL
    }
}

enum class NovaRole(
    val titleEn: String,
    val titleAr: String,
    val descEn: String,
    val descAr: String
) {
    TEACHER(
        titleEn = "Teacher",
        titleAr = "المعلم",
        descEn = "Step-by-step clarity & examples",
        descAr = "شرح متدرج وأمثلة واضحة"
    ),
    GUIDE(
        titleEn = "Guide",
        titleAr = "المرشد",
        descEn = "Finds gaps & recommends labs",
        descAr = "يكتشف الفجوات ويوجه للمختبر"
    ),
    PARTNER(
        titleEn = "Partner",
        titleAr = "الشريك",
        descEn = "Socratic brainstorming & practice",
        descAr = "حوار تفاعلي وتفكير مشترك"
    );

    companion object {
        fun fromRaw(raw: String?): NovaRole =
            entries.firstOrNull { it.name == raw } ?: TEACHER
    }
}

enum class LabType(
    val titleEn: String,
    val titleAr: String
) {
    UNIVERSAL_SCIENCE_LAB("Any Science Simulator", "مختبر كل العلوم"),
    CODING_LAB("Programming & Code Lab", "مختبر البرمجة والأكواد"),
    PROJECTILE_LAB("Physics & Planets Lab", "مختبر الفيزياء والكواكب"),
    CHEMISTRY_LAB("Chemistry & pH Lab", "مختبر الكيمياء والتفاعلات"),
    BIOLOGY_LAB("Biology & Medicine Lab", "مختبر الأحياء والطب"),
    MATH_LAB("Math & Calculus Lab", "مختبر الرياضيات والتفاضل"),
    ASTRONOMY_LAB("Astronomy & Orbits Lab", "مختبر الفلك والمدارات"),
    CIRCUIT_LAB("Circuits & Engineering Lab", "مختبر الدوائر الكهربائية"),
    COMPOUND_LAB("Economics & Growth Lab", "مختبر الاقتصاد والنمو"),
    ALGORITHM_LAB("Binary Search & Logic Lab", "مختبر الخوارزميات والمنطق"),
    RESEARCH_SYNTHESIS("Research Hypothesis Lab", "مختبر صياغة الفرضيات"),
    EXPLAIN_IT_BACK("Explain It Back", "اشرحها بطريقتك"),
    CHALLENGE_QUIZ("Adaptive Challenge", "التحدي التكيفي");

    companion object {
        fun fromRaw(raw: String?): LabType =
            entries.firstOrNull { it.name == raw } ?: UNIVERSAL_SCIENCE_LAB
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val avatarBase64: String? = null,
    val bio: String? = null,
    val birthDate: String? = null,
    val country: String? = null,
    val city: String? = null,
    val educationLevel: String = NovaWorld.UNIVERSITY.name,
    val institution: String? = null,
    val department: String? = null,
    val interests: List<String> = emptyList(),
    val learningGoals: List<String> = emptyList(),
    val preferredSubjects: List<String> = emptyList(),
    val preferredWorld: String = NovaWorld.SCHOOL.name,
    val preferredLanguage: String = "en",
    val themeMode: String = "system",
    val novaLiteMode: Boolean = false,
    val selectedAcademicYear: String? = null,
    val selectedGradeOrLevel: String? = null,
    val selectedSubject: String? = null,
    val accountEmail: String? = null,
    val xpPoints: Long = 0L,
    val streakDays: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LessonProgress(
    @DocumentId val id: String = "",
    val lessonId: String = "",
    val world: String = NovaWorld.SCHOOL.name,
    val title: String = "",
    val completed: Boolean = false,
    val bookmarked: Boolean = false,
    val masteryScore: Long = 0L,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PracticeRecord(
    @DocumentId val id: String = "",
    val world: String = NovaWorld.SCHOOL.name,
    val labType: String = LabType.PROJECTILE_LAB.name,
    val title: String = "",
    val summary: String = "",
    val score: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NovaNote(
    @DocumentId val id: String = "",
    val role: String = NovaRole.TEACHER.name,
    val world: String = NovaWorld.SCHOOL.name,
    val topic: String = "",
    val content: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val world: String = NovaWorld.UNIVERSITY.name,
    val title: String = "",
    val body: String = "",
    val visibility: String = "PUBLIC",
    val likesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class LessonCatalogItem(
    val id: String,
    val world: NovaWorld,
    val subjectEn: String,
    val subjectAr: String,
    val titleEn: String,
    val titleAr: String,
    val summaryEn: String,
    val summaryAr: String,
    val bodyEn: String,
    val bodyAr: String,
    val formulaOrKey: String,
    val durationMinutes: Int,
    val recommendedLab: LabType
)

data class NovaChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val role: NovaRole = NovaRole.TEACHER,
    val isStreaming: Boolean = false
)

data class ExplainEvaluation(
    val masteryScore: Int,
    val strengths: List<String>,
    val clarifyPoints: List<String>,
    val visualSteps: List<String>,
    val nextStep: String
)

data class ConfusionHelp(
    val simpleAnalogy: String,
    val keySteps: List<String>,
    val diagramTitle: String,
    val diagramNodes: List<String>,
    val recommendedLab: LabType,
    val labTip: String
)

data class ChallengeQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class LearnerFollowUpContext(
    val learnerName: String,
    val xpPoints: Long,
    val streakDays: Long,
    val completedCount: Int,
    val totalLessons: Int,
    val completedLessonTitles: List<String>,
    val remainingLessonTitles: List<String>,
    val nextLessonId: String?,
    val nextLessonTitle: String?,
    val bookmarkedTitles: List<String>,
    val recentPracticeSummary: String,
    val needsReviewTopics: List<String>,
    val academicYear: String? = null,
    val gradeOrLevel: String? = null,
    val subjectName: String? = null,
    val textbookTitle: String? = null,
    val syllabusExcerpt: String? = null,
    val curriculumUnitTitles: List<String> = emptyList(),
    val strictCurriculumLock: Boolean = false
)

data class CurriculumExamPrep(
    val title: String,
    val keyFormulasOrConcepts: List<String>,
    val rapidQaPairs: List<Pair<String, String>>,
    val examTip: String
)

data class MentorCheckIn(
    val greetingMessage: String,
    val lessonFollowUpTip: String,
    val friendlyPrompt: String,
    val suggestedStarter: String
)

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Streaming(val text: String) : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

object NovaCatalog {
    val lessons: List<LessonCatalogItem> = emptyList()
}
