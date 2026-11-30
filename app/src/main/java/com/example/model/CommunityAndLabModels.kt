package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

object NovaPlatformRoles {
    val ADMIN_ROLES = setOf("administrative_staff", "senior_administration")

    fun hasAdminRole(roles: Collection<String>): Boolean {
        return roles.any { it.trim().lowercase() in ADMIN_ROLES }
    }
}

enum class ProgrammingLanguage(val label: String, val starterCode: String) {
    PYTHON(
        "Python",
        """
        def fibonacci(n):
            a, b = 0, 1
            seq = []
            for _ in range(n):
                seq.append(a)
                a, b = b, a + b
            return seq

        print("Fibonacci(7):", fibonacci(7))
        """.trimIndent()
    ),
    KOTLIN(
        "Kotlin",
        """
        fun isPrime(n: Int): Boolean {
            if (n < 2) return false
            for (i in 2..kotlin.math.sqrt(n.toDouble()).toInt()) {
                if (n % i == 0) return false
            }
            return true
        }
        fun main() {
            println((1..20).filter { isPrime(it) })
        }
        """.trimIndent()
    ),
    JAVASCRIPT(
        "JavaScript",
        """
        const scores = [82, 91, 76, 95, 88];
        const avg = scores.reduce((a, b) => a + b, 0) / scores.length;
        console.log("Average:", avg.toFixed(2));
        """.trimIndent()
    ),
    CPP(
        "C++",
        """
        #include <iostream>
        using namespace std;
        int main() {
            int sum = 0;
            for (int i = 1; i <= 10; i++) sum += i * i;
            cout << "Sum of squares = " << sum << endl;
            return 0;
        }
        """.trimIndent()
    ),
    SQL(
        "SQL",
        """
        SELECT world, COUNT(*) AS learners, AVG(xpPoints) AS avg_xp
        FROM learners
        GROUP BY world
        ORDER BY avg_xp DESC;
        """.trimIndent()
    )
}

data class CodeSandboxResult(
    val language: String,
    val simulatedOutput: String,
    val stepByStepTrace: List<String>,
    val timeComplexity: String,
    val spaceComplexity: String,
    val bugsOrImprovements: String,
    val masteryScore: Int
)

data class UniversalScienceResult(
    val discipline: String,
    val experimentTitle: String,
    val governingEquations: String,
    val calculatedOutcome: String,
    val mechanismSteps: List<String>,
    val realWorldInsight: String,
    val nextExperimentTip: String,
    val precisionScore: Int
)

@Keep
@IgnoreExtraProperties
data class LearnerDirectoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val avatarBase64: String? = null,
    val preferredWorld: String = NovaWorld.SCHOOL.name,
    val xpPoints: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyGroup(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String? = null,
    val world: String = NovaWorld.UNIVERSITY.name,
    val visibility: String = "PUBLIC",
    val createdBy: String = "",
    val memberIds: List<String> = emptyList(),
    val lastMessageText: String? = null,
    val lastSenderName: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DirectChatThread(
    @DocumentId val id: String = "",
    val participantIds: List<String> = emptyList(),
    val participantNames: Map<String, String> = emptyMap(),
    val lastMessageText: String? = null,
    val lastSenderId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class ChatMessageType {
    TEXT,
    VOICE_NOTE,
    IMAGE,
    CHALLENGE_INVITE,
    CALL_EVENT;

    companion object {
        fun fromRaw(raw: String?): ChatMessageType =
            entries.firstOrNull { it.name == raw } ?: TEXT
    }
}

@Keep
@IgnoreExtraProperties
data class WhatsAppMessage(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderAvatar: String? = null,
    val messageType: String = ChatMessageType.TEXT.name,
    val text: String = "",
    val durationSec: Long = 0L,
    val audioBase64: String? = null,
    val imageBase64: String? = null,
    val replyToMessageId: String? = null,
    val replyToSenderName: String? = null,
    val replyToPreview: String? = null,
    val aiMentorReply: Boolean = false,
    val challengeId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveChallengeRoom(
    @DocumentId val id: String = "",
    val title: String = "",
    val topic: String = "",
    val world: String = NovaWorld.UNIVERSITY.name,
    val hostId: String = "",
    val hostName: String = "",
    val status: String = "LIVE",
    val questionCount: Long = 4L,
    val questionsJson: String = "[]",
    val visibility: String = "PUBLIC",
    val participantCount: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChallengeParticipant(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val score: Long = 0L,
    val answeredCount: Long = 0L,
    val finished: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveCallRoom(
    @DocumentId val id: String = "",
    val hostId: String = "",
    val hostName: String = "",
    val targetType: String = "GROUP",
    val targetId: String = "",
    val targetName: String = "",
    val callType: String = "VIDEO",
    val status: String = "RINGING",
    val memberIds: List<String> = emptyList(),
    val activeUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppAnnouncement(
    @DocumentId val id: String = "",
    val messageAr: String = "",
    val messageEn: String = "",
    val active: Boolean = false,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class ChatDestination(
    val isGroup: Boolean,
    val targetId: String,
    val title: String,
    val memberIds: List<String>
)

@Keep
@IgnoreExtraProperties
data class CurriculumModule(
    @DocumentId val id: String = "",
    val world: String = NovaWorld.SCHOOL.name,
    val academicYear: String = "",
    val gradeOrLevel: String = "",
    val subjectName: String = "",
    val textbookTitle: String = "",
    val unitOrChapter: String = "",
    val syllabusContent: String = "",
    val orderIndex: Long = 1L,
    val strictScope: Boolean = true,
    val visibility: String = "PUBLIC",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object StarterCurricula {
    fun sampleModules(adminEmail: String): List<CurriculumModule> = listOf(
        CurriculumModule(
            id = "sch_2026_g10_phys_u1",
            world = NovaWorld.SCHOOL.name,
            academicYear = "2025-2026",
            gradeOrLevel = "الصف الأول الثانوي (Grade 10)",
            subjectName = "الفيزياء (Physics)",
            textbookTitle = "كتاب الفيزياء المدرسي - الجزء الأول",
            unitOrChapter = "الوحدة 1: الحركة في بعد واحد والمقذوفات",
            syllabusContent = "المفاهيم المقررة فقط: الإزاحة والسرعة القياسية والمتجهة، التسارع المنتظم، معادلات الحركة الثلاث، السقوط الحر بعجلة الجاذبية g = 9.8 m/s²، وحركة المقذوفات بزاوية إطلاق.",
            orderIndex = 1L,
            strictScope = true,
            visibility = "PUBLIC",
            createdBy = adminEmail
        ),
        CurriculumModule(
            id = "sch_2026_g10_math_u1",
            world = NovaWorld.SCHOOL.name,
            academicYear = "2025-2026",
            gradeOrLevel = "الصف الأول الثانوي (Grade 10)",
            subjectName = "الرياضيات (Mathematics)",
            textbookTitle = "كتاب الجبر والهندسة التحليلية",
            unitOrChapter = "الوحدة 1: الدوال التربيعية والمعادلات",
            syllabusContent = "المفاهيم المقررة فقط: تحليل المعادلة التربيعية، المميز b² - 4ac، إيجاد الرأس ومحور التماثل، حل المتباينات التربيعية، وتمثيل الدوال بيانياً.",
            orderIndex = 1L,
            strictScope = true,
            visibility = "PUBLIC",
            createdBy = adminEmail
        ),
        CurriculumModule(
            id = "sch_2026_g12_chem_u1",
            world = NovaWorld.SCHOOL.name,
            academicYear = "2025-2026",
            gradeOrLevel = "الصف الثالث الثانوي (Grade 12)",
            subjectName = "الكيمياء (Chemistry)",
            textbookTitle = "كتاب الكيمياء للشهادة الثانوية",
            unitOrChapter = "الوحدة 1: الاتزان الكيميائي والأحماض والقواعد",
            syllabusContent = "المفاهيم المقررة فقط: قانون فعل الكتلة وثابت الاتزان Kc و Kp، قاعدة لوشاتلييه، حساب الأس الهيدروجيني pH ومعايرة حمض قوي بقاعدة قوية.",
            orderIndex = 1L,
            strictScope = true,
            visibility = "PUBLIC",
            createdBy = adminEmail
        ),
        CurriculumModule(
            id = "uni_2026_s1_cs_u1",
            world = NovaWorld.UNIVERSITY.name,
            academicYear = "2025-2026",
            gradeOrLevel = "المستوى الأول - الفصل الأول (Year 1 Sem 1)",
            subjectName = "هياكل البيانات والخوارزميات (Data Structures)",
            textbookTitle = "مرجع خوارزميات وهياكل البيانات الجامعي",
            unitOrChapter = "الفصل 1: تحليل التعقيد Big-O والبحث الثنائي",
            syllabusContent = "المحتوى المقرر: التدوين التقاربي O(1), O(log n), O(n), O(n log n)، القوائم المترابطة Linked Lists، المكدسات والطوابير، وخوارزمية Binary Search.",
            orderIndex = 1L,
            strictScope = true,
            visibility = "PUBLIC",
            createdBy = adminEmail
        ),
        CurriculumModule(
            id = "uni_2026_s2_calc_u1",
            world = NovaWorld.UNIVERSITY.name,
            academicYear = "2025-2026",
            gradeOrLevel = "المستوى الأول - الفصل الثاني (Year 1 Sem 2)",
            subjectName = "التفاضل والتكامل المتقدم (Calculus II)",
            textbookTitle = "مقرر التفاضل والتكامل الجامعي",
            unitOrChapter = "الفصل 1: المشتقات وتطبيقات القيم العظمى والصغرى",
            syllabusContent = "المحتوى المقرر: قواعد الاشتقاق، قاعدة السلسلة، المعدلات المرتبطة بالزمن، القيم الحرجة ونقاط الانقلاب، ومدخل إلى التكامل المحدود.",
            orderIndex = 1L,
            strictScope = true,
            visibility = "PUBLIC",
            createdBy = adminEmail
        )
    )
}

