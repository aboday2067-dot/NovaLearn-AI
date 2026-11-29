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
    val passwordHash: String? = null,
    val passwordSalt: String? = null,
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
    val lessons: List<LessonCatalogItem> = listOf(
        LessonCatalogItem(
            id = "school_projectile_motion",
            world = NovaWorld.SCHOOL,
            subjectEn = "Physics",
            subjectAr = "الفيزياء",
            titleEn = "Projectile Motion & Optimal Launch",
            titleAr = "حركة المقذوفات وزاوية الإطلاق المثلى",
            summaryEn = "Discover how horizontal and vertical velocity components shape a parabolic arc.",
            summaryAr = "اكتشف كيف تشكل مركبتا السرعة الأفقية والرأسية المسار المكافئ.",
            bodyEn = "Every projectile moves along two independent axes at once: constant horizontal velocity (vx = v0 cos θ) and gravity-accelerated vertical velocity (vy = v0 sin θ − g·t). Because gravity acts only downward, an angle of 45° maximizes horizontal range on flat ground.",
            bodyAr = "يتحرك أي مقذوف على محورين مستقلين في آنٍ واحد: سرعة أفقية ثابتة (vx = v0 cos θ) وسرعة رأسية تتأثر بالجاذبية (vy = v0 sin θ − g·t). وبما أن الجاذبية تؤثر عمودياً فقط، فإن زاوية 45° تحقق أكبر مدى أفقي على سطح مستوٍ.",
            formulaOrKey = "R = (v₀² · sin 2θ) / g",
            durationMinutes = 12,
            recommendedLab = LabType.PROJECTILE_LAB
        ),
        LessonCatalogItem(
            id = "school_quadratic_roots",
            world = NovaWorld.SCHOOL,
            subjectEn = "Mathematics",
            subjectAr = "الرياضيات",
            titleEn = "Quadratic Functions & Discriminant Intuition",
            titleAr = "الدوال التربيعية وحدس المميز",
            summaryEn = "See geometrically why b² − 4ac determines zero, one, or two real intersections.",
            summaryAr = "افهم هندسياً كيف يحدد المميز b² − 4ac عدد التقاطعات الحقيقية.",
            bodyEn = "A parabola y = ax² + bx + c shifts vertically depending on its vertex. The discriminant Δ = b² − 4ac measures whether the vertex crosses the x-axis: Δ > 0 gives two roots, Δ = 0 touches at one tangent point, and Δ < 0 stays above or below.",
            bodyAr = "ينزاح القطع المكافئ y = ax² + bx + c رأسياً تبعاً لموضع رأسه. يقيس المميز Δ = b² − 4ac ما إذا كان المنحنى يقطع محور السينات: Δ > 0 يعطي جذرين، وΔ = 0 يمس المحور بنقطة واحدة، وΔ < 0 لا يقطعه.",
            formulaOrKey = "x = (-b ± √(b² - 4ac)) / 2a",
            durationMinutes = 10,
            recommendedLab = LabType.ALGORITHM_LAB
        ),
        LessonCatalogItem(
            id = "uni_binary_search",
            world = NovaWorld.UNIVERSITY,
            subjectEn = "Computer Science",
            subjectAr = "علوم الحاسب",
            titleEn = "Binary Search & Logarithmic Complexity",
            titleAr = "البحث الثنائي والتعقيد اللوغاريتمي",
            summaryEn = "Halve the search space at every step to achieve O(log n) worst-case lookup.",
            summaryAr = "قسّم نطاق البحث إلى النصف في كل خطوة للوصول إلى تعقيد O(log n).",
            bodyEn = "When data is sorted, checking the middle element eliminates half of the remaining candidates on each comparison. Searching 1,000,000 sorted records takes at most 20 comparisons, compared to up to 1,000,000 in linear scan.",
            bodyAr = "عندما تكون البيانات مرتبة، فإن فحص العنصر الأوسط يستبعد نصف الاحتمالات في كل مقارنة. البحث في مليون سجل مرتب لا يتجاوز 20 مقارنة فقط مقابل مليون مقارنة في البحث الخطي.",
            formulaOrKey = "T(n) = T(n/2) + O(1) ⇒ O(log₂ n)",
            durationMinutes = 15,
            recommendedLab = LabType.ALGORITHM_LAB
        ),
        LessonCatalogItem(
            id = "uni_linear_eigen",
            world = NovaWorld.UNIVERSITY,
            subjectEn = "Linear Algebra",
            subjectAr = "الجبر الخطي",
            titleEn = "Eigenvalues & Invariant Directions",
            titleAr = "القيم الذاتية والاتجاهات الثابتة",
            summaryEn = "Understand linear transformations as stretching specific invariant vectors.",
            summaryAr = "افهم التحويلات الخطية كتمدد أو انكماش لمتجهات ثابتة الاتجاه.",
            bodyEn = "Most vectors rotate when multiplied by a matrix A. Eigenvectors are special non-zero directions that stay on their original span and only scale by a scalar λ: Av = λv. They power PCA, PageRank, and quantum states.",
            bodyAr = "تدور معظم المتجهات عند ضربها بالمصفوفة A، أما المتجهات الذاتية فتبقى على نفس خط اتجاهها وتتغير بمقدار قياسي λ فقط: Av = λv. وهي أساس تحليل المكونات الرئيسية ومحركات التصنيف.",
            formulaOrKey = "A·v = λ·v   |   det(A - λI) = 0",
            durationMinutes = 18,
            recommendedLab = LabType.ALGORITHM_LAB
        ),
        LessonCatalogItem(
            id = "pro_compound_strategy",
            world = NovaWorld.PROFESSIONAL,
            subjectEn = "Finance & Strategy",
            subjectAr = "المالية والاستراتيجية",
            titleEn = "Compound Growth & Unit Economics",
            titleAr = "النمو المركب واقتصاديات الوحدة",
            summaryEn = "Model exponential compounding, retention curves, and sustainable LTV/CAC ratios.",
            summaryAr = "نمذج النمو الأسي ومنحنيات الاستبقاء ونسبة القيمة الدائمة إلى تكلفة الاستحواذ.",
            bodyEn = "Small consistent improvements compound dramatically over time: A = P(1 + r/n)^(nt). In product strategy, pairing a compounding retention rate with a healthy LTV:CAC > 3:1 builds durable long-term value.",
            bodyAr = "التحسن المستمر الصغير يتضاعف أسياً مع الزمن: A = P(1 + r/n)^(nt). وفي استراتيجية المنتجات، الجمع بين معدل استبقاء مرتفع ونسبة LTV:CAC أكبر من 3:1 يصنع قيمة مستدامة.",
            formulaOrKey = "A = P · (1 + r)^t",
            durationMinutes = 14,
            recommendedLab = LabType.COMPOUND_LAB
        ),
        LessonCatalogItem(
            id = "pro_system_design",
            world = NovaWorld.PROFESSIONAL,
            subjectEn = "Software Engineering",
            subjectAr = "هندسة البرمجيات",
            titleEn = "Resilient Offline-First & Low-Bandwidth Sync",
            titleAr = "تصميم الأنظمة المرنة وضعف الاتصال",
            summaryEn = "Architect local caches, idempotent writes, and conflict-safe synchronization.",
            summaryAr = "صمم الذاكرة المحلية والكتابة الآمنة ومزامنة البيانات عند عودة الاتصال.",
            bodyEn = "Learners in low-bandwidth regions need instant UI feedback from local persistence, compact payloads (Nova Lite), and server timestamps with idempotent operations when connectivity returns.",
            bodyAr = "يحتاج المتعلم في ظروف الشبكة الضعيفة إلى استجابة فورية من التخزين المحلي، وحمولات خفيفة (نوفا لايت)، ومزامنة آمنة تحفظ سلامة البيانات عند استقرار الاتصال.",
            formulaOrKey = "Local Cache + Idempotent Sync + Delta Payloads",
            durationMinutes = 16,
            recommendedLab = LabType.ALGORITHM_LAB
        ),
        LessonCatalogItem(
            id = "res_paper_synthesis",
            world = NovaWorld.RESEARCH,
            subjectEn = "Research Methodology",
            subjectAr = "مناهج البحث العلمي",
            titleEn = "Deconstructing Scientific Papers & Hypotheses",
            titleAr = "تفكيك الأوراق العلمية وصياغة الفرضيات",
            summaryEn = "Extract claims, variables, methodology, and falsifiable gaps in minutes.",
            summaryAr = "استخلص الفرضيات والمتغيرات والمنهجية والفجوات البحثية بفاعلية.",
            bodyEn = "Read every paper in three passes: (1) Abstract & Figures for the core claim, (2) Method & Controls to check validity, and (3) Limitations & Future Work to formulate a falsifiable next hypothesis.",
            bodyAr = "اقرأ الورقة العلمية على ثلاث مراحل: (1) الملخص والرسوم البيانية لفهم الادعاء الأساسي، (2) المنهجية والضوابط للتحقق من الصدق، (3) المحددات لبناء فرضية جديدة قابلة للاختبار.",
            formulaOrKey = "Claim → Independent/Dependent Variables → Falsifiable Test",
            durationMinutes = 20,
            recommendedLab = LabType.RESEARCH_SYNTHESIS
        ),
        LessonCatalogItem(
            id = "res_rag_grounding",
            world = NovaWorld.RESEARCH,
            subjectEn = "AI & Knowledge Systems",
            subjectAr = "الذكاء الاصطناعي والمعرفة",
            titleEn = "Retrieval-Augmented Generation & Citations",
            titleAr = "التوليد المعزز بالاسترجاع والتوثيق المرجعي",
            summaryEn = "Ground AI reasoning in verified knowledge bases to reduce hallucinations.",
            summaryAr = "اربط مخرجات الذكاء الاصطناعي بقاعدة معرفة موثوقة لتقليل الهلوسة.",
            bodyEn = "RAG pairs semantic retrieval over curated academic sources with synthesis. Checking source provenance, confidence calibration, and counter-evidence ensures trustworthy scholarly assistance.",
            bodyAr = "يجمع نظام RAG بين الاسترجاع الدلالي من المصادر الموثوقة والصياغة الذكية. التحقق من المرجع ومعايرة الثقة يضمنان دعماً بحثياً موثوقاً.",
            formulaOrKey = "Query → Grounded Retrieval → Cited Synthesis",
            durationMinutes = 18,
            recommendedLab = LabType.RESEARCH_SYNTHESIS
        )
    )
}
