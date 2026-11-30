package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.PasswordCryptoHelper
import com.example.core.PreferencesManager
import com.example.data.NovaAiService
import com.example.data.NovaFirestoreRepository
import com.example.model.ChallengeQuestion
import com.example.model.CommunityPost
import com.example.model.ConfusionHelp
import com.example.model.CurriculumExamPrep
import com.example.model.CurriculumModule
import com.example.model.ExplainEvaluation
import com.example.model.LabType
import com.example.model.LearnerFollowUpContext
import com.example.model.LessonCatalogItem
import com.example.model.LessonProgress
import com.example.model.MentorCheckIn
import com.example.model.NovaCatalog
import com.example.model.NovaChatMessage
import com.example.model.NovaNote
import com.example.model.NovaRole
import com.example.model.NovaWorld
import com.example.model.PracticeRecord
import com.example.model.UiState
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "NovaViewModel"
private const val STOP_TIMEOUT_MS = 5000L

data class SpeakRequest(
    val text: String,
    val isArabic: Boolean,
    val utteranceId: String
)

class NovaViewModel(
    private val repository: NovaFirestoreRepository,
    private val aiService: NovaAiService,
    private val prefsManager: PreferencesManager,
    private val currentUserId: String,
    private val defaultDisplayName: String
) : ViewModel() {

    private fun <T> Flow<T>.toUiStateFlow(): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Stream error", rootError)
                emit(UiState.Error(rootError.message ?: "Unable to sync data"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiStateFlow()

    val lessonProgressState: StateFlow<UiState<List<LessonProgress>>> =
        repository.observeLessonProgress(currentUserId).toUiStateFlow()

    val practiceRecordsState: StateFlow<UiState<List<PracticeRecord>>> =
        repository.observePracticeRecords(currentUserId).toUiStateFlow()

    val novaNotesState: StateFlow<UiState<List<NovaNote>>> =
        repository.observeNovaNotes(currentUserId).toUiStateFlow()

    val communityPostsState: StateFlow<UiState<List<CommunityPost>>> =
        repository.observeCommunityPosts(currentUserId).toUiStateFlow()

    val curriculaState: StateFlow<UiState<List<CurriculumModule>>> =
        repository.observeCurricula(currentUserId).toUiStateFlow()

    private val _selectedWorld = MutableStateFlow(NovaWorld.SCHOOL)
    val selectedWorld: StateFlow<NovaWorld> = _selectedWorld.asStateFlow()

    private val _selectedAcademicYear = MutableStateFlow<String?>(null)
    val selectedAcademicYear: StateFlow<String?> = _selectedAcademicYear.asStateFlow()

    private val _selectedGradeOrLevel = MutableStateFlow<String?>(null)
    val selectedGradeOrLevel: StateFlow<String?> = _selectedGradeOrLevel.asStateFlow()

    private val _selectedSubject = MutableStateFlow<String?>(null)
    val selectedSubject: StateFlow<String?> = _selectedSubject.asStateFlow()

    private var hasLocalAcademicOverride = false

    private val _activeTopic = MutableStateFlow("Projectile Motion & Optimal Launch")
    val activeTopic: StateFlow<String> = _activeTopic.asStateFlow()

    private val _selectedRole = MutableStateFlow(NovaRole.TEACHER)
    val selectedRole: StateFlow<NovaRole> = _selectedRole.asStateFlow()

    private val _selectedLab = MutableStateFlow(LabType.PROJECTILE_LAB)
    val selectedLab: StateFlow<LabType> = _selectedLab.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<NovaChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<NovaChatMessage>> = _chatMessages.asStateFlow()

    private val _isChatStreaming = MutableStateFlow(false)
    val isChatStreaming: StateFlow<Boolean> = _isChatStreaming.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val _explainState = MutableStateFlow<UiState<ExplainEvaluation>>(UiState.Idle)
    val explainState: StateFlow<UiState<ExplainEvaluation>> = _explainState.asStateFlow()

    private val _confusionState = MutableStateFlow<UiState<ConfusionHelp>>(UiState.Idle)
    val confusionState: StateFlow<UiState<ConfusionHelp>> = _confusionState.asStateFlow()

    private val _challengeState = MutableStateFlow<UiState<List<ChallengeQuestion>>>(UiState.Idle)
    val challengeState: StateFlow<UiState<List<ChallengeQuestion>>> = _challengeState.asStateFlow()

    private val _examPrepState = MutableStateFlow<UiState<CurriculumExamPrep>>(UiState.Idle)
    val examPrepState: StateFlow<UiState<CurriculumExamPrep>> = _examPrepState.asStateFlow()

    private val _isSavingProfile = MutableStateFlow(false)
    val isSavingProfile: StateFlow<Boolean> = _isSavingProfile.asStateFlow()

    private val _feedbackMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val feedbackMessage: SharedFlow<String> = _feedbackMessage.asSharedFlow()

    private val _speakRequests = MutableSharedFlow<SpeakRequest>(extraBufferCapacity = 8)
    val speakRequests: SharedFlow<SpeakRequest> = _speakRequests.asSharedFlow()

    private val _showWelcomeDialog = MutableStateFlow(false)
    val showWelcomeDialog: StateFlow<Boolean> = _showWelcomeDialog.asStateFlow()

    private val _mentorCheckIn = MutableStateFlow<MentorCheckIn?>(null)
    val mentorCheckIn: StateFlow<MentorCheckIn?> = _mentorCheckIn.asStateFlow()

    private val _isRefreshingCheckIn = MutableStateFlow(false)
    val isRefreshingCheckIn: StateFlow<Boolean> = _isRefreshingCheckIn.asStateFlow()

    init {
        viewModelScope.launch {
            val local = prefsManager.preferencesFlow.first()
            val pendingReg = prefsManager.consumePendingRegistration()
            val pendingReset = prefsManager.consumePendingPasswordReset()
            if (pendingReg != null) {
                _selectedWorld.value = pendingReg.educationLevel
            }
            repository.ensureUserProfile(
                defaultDisplayName = defaultDisplayName,
                preferredLanguage = local.language,
                themeMode = local.themeMode,
                novaLiteMode = local.novaLiteMode,
                registration = pendingReg
            )
            if (pendingReset != null) {
                repository.updatePasswordCredentials(
                    accountEmail = pendingReset.email,
                    passwordSalt = pendingReset.passwordSalt,
                    passwordHash = pendingReset.passwordHash
                )
            }

            val isArabic = local.language == "ar"
            val initialContext = buildFollowUpContext(isArabic)
            val fallbackCheckIn = NovaAiService.buildInstantFallbackCheckIn(initialContext, isArabic)
            _mentorCheckIn.value = fallbackCheckIn

            if (!local.welcomedUids.contains(currentUserId)) {
                prefsManager.markUserWelcomed(currentUserId)
                _showWelcomeDialog.value = true
                _selectedRole.value = NovaRole.PARTNER
                val openingMsg = "${fallbackCheckIn.greetingMessage}\n\n${fallbackCheckIn.lessonFollowUpTip}\n\n${fallbackCheckIn.friendlyPrompt}"
                _chatMessages.value = listOf(
                    NovaChatMessage(
                        id = "welcome_${System.currentTimeMillis()}",
                        isUser = false,
                        text = openingMsg,
                        role = NovaRole.PARTNER
                    )
                )
                if (local.novaAutoVoice) {
                    _speakRequests.tryEmit(
                        SpeakRequest(
                            text = "${fallbackCheckIn.greetingMessage} ${fallbackCheckIn.friendlyPrompt}",
                            isArabic = isArabic,
                            utteranceId = "nova_welcome"
                        )
                    )
                }
            }
            refreshMentorCheckIn(isArabic)
        }
        // Keep local DataStore synced with Firestore profile settings when profile loads
        viewModelScope.launch {
            profileState.collect { state ->
                if (state is UiState.Success && state.data != null) {
                    val p = state.data
                    prefsManager.setLanguage(p.preferredLanguage)
                    prefsManager.setThemeMode(p.themeMode)
                    prefsManager.setNovaLiteMode(p.novaLiteMode)
                    val emailForCache = p.accountEmail?.takeIf { it.isNotBlank() }
                    val saltForCache = p.passwordSalt
                    val hashForCache = p.passwordHash
                    if (!emailForCache.isNullOrBlank() && !saltForCache.isNullOrBlank() && !hashForCache.isNullOrBlank()) {
                        prefsManager.saveKnownAccountCredential(
                            email = emailForCache,
                            displayName = p.displayName.ifBlank { defaultDisplayName },
                            educationLevel = NovaWorld.fromRaw(p.educationLevel),
                            passwordSalt = saltForCache,
                            passwordHash = hashForCache
                        )
                    }
                    if (!hasLocalAcademicOverride) {
                        _selectedWorld.value = NovaWorld.fromRaw(p.preferredWorld)
                        _selectedAcademicYear.value = p.selectedAcademicYear
                        _selectedGradeOrLevel.value = p.selectedGradeOrLevel
                        _selectedSubject.value = p.selectedSubject
                        if (!p.selectedSubject.isNullOrBlank()) {
                            _activeTopic.value = p.selectedSubject
                        }
                    }
                    if (_mentorCheckIn.value == null) {
                        _mentorCheckIn.value = NovaAiService.buildInstantFallbackCheckIn(
                            buildFollowUpContext(p.preferredLanguage == "ar"),
                            p.preferredLanguage == "ar"
                        )
                    }
                }
            }
        }
    }

    private fun matchingCurricula(
        world: NovaWorld = _selectedWorld.value,
        year: String? = _selectedAcademicYear.value,
        grade: String? = _selectedGradeOrLevel.value,
        subject: String? = _selectedSubject.value
    ): List<CurriculumModule> {
        val all = (curriculaState.value as? UiState.Success)?.data.orEmpty()
        return all.filter { mod ->
            mod.world == world.name &&
                (year.isNullOrBlank() || mod.academicYear == year) &&
                (grade.isNullOrBlank() || mod.gradeOrLevel == grade) &&
                (subject.isNullOrBlank() || mod.subjectName == subject)
        }
    }

    fun buildFollowUpContext(isArabic: Boolean): LearnerFollowUpContext {
        val profile = (profileState.value as? UiState.Success)?.data
        val progressList = (lessonProgressState.value as? UiState.Success)?.data.orEmpty()
        val records = (practiceRecordsState.value as? UiState.Success)?.data.orEmpty()
        val progressMap = progressList.associateBy { it.lessonId }

        val completedLessons = NovaCatalog.lessons.filter { progressMap[it.id]?.completed == true }
        val remainingLessons = NovaCatalog.lessons.filter { progressMap[it.id]?.completed != true }
        val nextLesson = remainingLessons.firstOrNull { it.world == _selectedWorld.value }
            ?: remainingLessons.firstOrNull()
        val bookmarked = NovaCatalog.lessons.filter { progressMap[it.id]?.bookmarked == true }
        val lowScoreTopics = records
            .filter { it.score < 75L }
            .map { it.title }
            .distinct()
            .take(3)
        val recentSummary = if (records.isEmpty()) {
            if (isArabic) "لا توجد اختبارات أو تجارب مسجلة بعد" else "No quizzes or lab records yet"
        } else {
            records.take(3).joinToString(" | ") { "${it.title}: ${it.score}%" }
        }
        val learnerName = profile?.displayName?.ifBlank { defaultDisplayName } ?: defaultDisplayName

        val scopedModules = if (!_selectedSubject.value.isNullOrBlank()) {
            matchingCurricula()
        } else {
            emptyList()
        }
        val bookTitle = scopedModules.map { it.textbookTitle }.distinct().joinToString(" / ").ifBlank { null }
        val syllabusExcerpt = scopedModules.joinToString("\n") {
            "[${it.unitOrChapter}] ${it.syllabusContent}"
        }.take(2500).ifBlank { null }
        val unitTitles = scopedModules.map { it.unitOrChapter }.distinct()
        val hasLock = (!_selectedSubject.value.isNullOrBlank() &&
            (_selectedWorld.value == NovaWorld.SCHOOL || _selectedWorld.value == NovaWorld.UNIVERSITY)) ||
            scopedModules.any { it.strictScope }

        return LearnerFollowUpContext(
            learnerName = learnerName,
            xpPoints = profile?.xpPoints ?: 25L,
            streakDays = profile?.streakDays ?: 1L,
            completedCount = completedLessons.size,
            totalLessons = NovaCatalog.lessons.size,
            completedLessonTitles = completedLessons.map { if (isArabic) it.titleAr else it.titleEn },
            remainingLessonTitles = remainingLessons.map { if (isArabic) it.titleAr else it.titleEn },
            nextLessonId = nextLesson?.id,
            nextLessonTitle = nextLesson?.let { if (isArabic) it.titleAr else it.titleEn },
            bookmarkedTitles = bookmarked.map { if (isArabic) it.titleAr else it.titleEn },
            recentPracticeSummary = recentSummary,
            needsReviewTopics = lowScoreTopics,
            academicYear = _selectedAcademicYear.value,
            gradeOrLevel = _selectedGradeOrLevel.value,
            subjectName = _selectedSubject.value,
            textbookTitle = bookTitle,
            syllabusExcerpt = syllabusExcerpt,
            curriculumUnitTitles = unitTitles,
            strictCurriculumLock = hasLock
        )
    }

    fun refreshMentorCheckIn(isArabic: Boolean) {
        val ctx = buildFollowUpContext(isArabic)
        if (_mentorCheckIn.value == null) {
            _mentorCheckIn.value = NovaAiService.buildInstantFallbackCheckIn(ctx, isArabic)
        }
        if (_isRefreshingCheckIn.value) return
        viewModelScope.launch {
            _isRefreshingCheckIn.value = true
            try {
                val aiCheckIn = aiService.generateMentorCheckIn(ctx, _selectedWorld.value, isArabic)
                if (aiCheckIn.greetingMessage.isNotBlank()) {
                    _mentorCheckIn.value = aiCheckIn
                }
            } catch (_: Exception) {
                _mentorCheckIn.value = NovaAiService.buildInstantFallbackCheckIn(ctx, isArabic)
            } finally {
                _isRefreshingCheckIn.value = false
            }
        }
    }

    fun dismissWelcomeDialog() {
        _showWelcomeDialog.value = false
    }

    fun openWelcomeDialogAndSpeak(isArabic: Boolean) {
        val ctx = buildFollowUpContext(isArabic)
        val checkIn = _mentorCheckIn.value ?: NovaAiService.buildInstantFallbackCheckIn(ctx, isArabic)
        _mentorCheckIn.value = checkIn
        _showWelcomeDialog.value = true
        _speakRequests.tryEmit(
            SpeakRequest(
                text = "${checkIn.greetingMessage} ${checkIn.lessonFollowUpTip} ${checkIn.friendlyPrompt}",
                isArabic = isArabic,
                utteranceId = "nova_welcome_replay"
            )
        )
    }

    fun toggleAutoVoice(enabled: Boolean) {
        viewModelScope.launch {
            prefsManager.setNovaAutoVoice(enabled)
        }
    }

    fun toggleVoiceAutoSend(enabled: Boolean) {
        viewModelScope.launch {
            prefsManager.setVoiceAutoSend(enabled)
        }
    }

    fun selectWorld(world: NovaWorld) {
        val worldChanged = _selectedWorld.value != world
        _selectedWorld.value = world
        val firstLesson = NovaCatalog.lessons.firstOrNull { it.world == world }
        if (firstLesson != null) {
            _activeTopic.value = firstLesson.titleEn
            _selectedLab.value = firstLesson.recommendedLab
        }
        if (worldChanged) {
            hasLocalAcademicOverride = true
            _selectedAcademicYear.value = null
            _selectedGradeOrLevel.value = null
            _selectedSubject.value = null
            viewModelScope.launch {
                repository.updateAcademicSelection(world, null, null, null)
            }
        }
    }

    fun selectAcademicScope(
        academicYear: String?,
        gradeOrLevel: String?,
        subjectName: String?,
        isArabic: Boolean
    ) {
        hasLocalAcademicOverride = true
        _selectedAcademicYear.value = academicYear
        _selectedGradeOrLevel.value = gradeOrLevel
        _selectedSubject.value = subjectName
        _examPrepState.value = UiState.Idle
        if (!subjectName.isNullOrBlank()) {
            _activeTopic.value = subjectName
        }
        val world = _selectedWorld.value
        viewModelScope.launch {
            repository.updateAcademicSelection(world, academicYear, gradeOrLevel, subjectName)
            if (!subjectName.isNullOrBlank()) {
                val autoVoice = prefsManager.preferencesFlow.first().novaAutoVoice
                if (autoVoice) {
                    val unitCount = matchingCurricula(world, academicYear, gradeOrLevel, subjectName).size
                    val spoken = if (isArabic) {
                        "تم قفل المنهج بدقة على: ${gradeOrLevel.orEmpty()}، مادة $subjectName للسنة الدراسية ${academicYear.orEmpty()}. يوجد $unitCount وحدات مخزنة، ولن أتجاوز هذا المنهج إطلاقاً."
                    } else {
                        "Curriculum locked strictly to ${gradeOrLevel.orEmpty()}, $subjectName for ${academicYear.orEmpty()} with $unitCount stored units. I will stay strictly inside your chosen syllabus."
                    }
                    _speakRequests.tryEmit(SpeakRequest(spoken, isArabic, "scope_lock_${System.currentTimeMillis()}"))
                }
            }
        }
        refreshMentorCheckIn(isArabic)
    }

    fun selectCurriculumUnitForStudy(module: CurriculumModule, isArabic: Boolean) {
        hasLocalAcademicOverride = true
        val targetWorld = NovaWorld.fromRaw(module.world)
        _selectedWorld.value = targetWorld
        _selectedAcademicYear.value = module.academicYear
        _selectedGradeOrLevel.value = module.gradeOrLevel
        _selectedSubject.value = module.subjectName
        _activeTopic.value = "${module.subjectName} — ${module.unitOrChapter}"
        _selectedRole.value = NovaRole.TEACHER

        val opener = if (isArabic) {
            "تم فتح المنهج المعتمد بدقة:\n• المرحلة/الصف: ${module.gradeOrLevel} (${module.academicYear})\n• المادة: ${module.subjectName}\n• الكتاب: ${module.textbookTitle}\n• الوحدة: ${module.unitOrChapter}\n\nملخص المنهج المخزن:\n${module.syllabusContent}\n\nأنا جاهز لشرح أي جزئية أو اختبارك داخل حدود هذه الوحدة فقط!"
        } else {
            "Opened your approved syllabus strictly:\n• Grade/Level: ${module.gradeOrLevel} (${module.academicYear})\n• Subject: ${module.subjectName}\n• Textbook: ${module.textbookTitle}\n• Unit: ${module.unitOrChapter}\n\nStored syllabus:\n${module.syllabusContent}\n\nAsk anything or request a quiz — I will stay strictly within this unit!"
        }
        _chatMessages.value = _chatMessages.value + NovaChatMessage(
            id = "curr_${System.currentTimeMillis()}",
            isUser = false,
            text = opener,
            role = NovaRole.TEACHER
        )

        viewModelScope.launch {
            repository.updateAcademicSelection(
                preferredWorld = targetWorld,
                academicYear = module.academicYear,
                gradeOrLevel = module.gradeOrLevel,
                subjectName = module.subjectName
            )
            val autoVoice = prefsManager.preferencesFlow.first().novaAutoVoice
            if (autoVoice) {
                val spoken = if (isArabic) {
                    "أهلاً بك في ${module.unitOrChapter} من كتاب ${module.textbookTitle} لمادة ${module.subjectName}. أنا معك خطوة بخطوة داخل هذا المنهج المحدد فقط."
                } else {
                    "Welcome to ${module.unitOrChapter} from ${module.textbookTitle} for ${module.subjectName}. I will guide you step by step strictly inside this syllabus."
                }
                _speakRequests.tryEmit(SpeakRequest(spoken, isArabic, "unit_study_${module.id}"))
            }
        }
        refreshMentorCheckIn(isArabic)
    }

    fun generateCurriculumExamPrep(
        world: NovaWorld,
        academicYear: String,
        gradeOrLevel: String,
        subjectName: String,
        textbookTitle: String,
        syllabusContent: String,
        isArabic: Boolean
    ) {
        _examPrepState.value = UiState.Loading
        viewModelScope.launch {
            try {
                val prep = aiService.generateCurriculumExamPrep(
                    world = world,
                    academicYear = academicYear,
                    gradeOrLevel = gradeOrLevel,
                    subjectName = subjectName,
                    textbookTitle = textbookTitle,
                    syllabusContent = syllabusContent,
                    isArabic = isArabic
                )
                _examPrepState.value = UiState.Success(prep)
                repository.awardXp(10L)
                val autoVoice = prefsManager.preferencesFlow.first().novaAutoVoice
                if (autoVoice) {
                    val spoken = if (isArabic) {
                        "ملخص الامتحان الذكي جاهز لمادة $subjectName: ${prep.keyFormulasOrConcepts.take(2).joinToString("، ")}. ${prep.examTip}"
                    } else {
                        "Your AI exam revision pack for $subjectName is ready: ${prep.keyFormulasOrConcepts.take(2).joinToString(", ")}. ${prep.examTip}"
                    }
                    _speakRequests.tryEmit(SpeakRequest(spoken, isArabic, "exam_prep_${System.currentTimeMillis()}"))
                }
            } catch (e: Exception) {
                _examPrepState.value = UiState.Error(NovaAiService.mapFriendlyError(e, isArabic))
            }
        }
    }

    fun resetExamPrepState() {
        _examPrepState.value = UiState.Idle
    }

    fun setActiveContext(world: NovaWorld, topic: String, labType: LabType? = null) {
        _selectedWorld.value = world
        _activeTopic.value = topic
        if (labType != null) _selectedLab.value = labType
    }

    fun selectRole(role: NovaRole) {
        _selectedRole.value = role
    }

    fun selectLab(labType: LabType) {
        _selectedLab.value = labType
    }

    fun toggleLanguage(currentLang: String) {
        val next = if (currentLang == "ar") "en" else "ar"
        val nextArabic = next == "ar"
        _mentorCheckIn.value = NovaAiService.buildInstantFallbackCheckIn(
            buildFollowUpContext(nextArabic),
            nextArabic
        )
        viewModelScope.launch {
            prefsManager.setLanguage(next)
            repository.updatePreferencesOnly(preferredLanguage = next)
        }
        refreshMentorCheckIn(nextArabic)
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            prefsManager.setThemeMode(mode)
            repository.updatePreferencesOnly(themeMode = mode)
        }
    }

    fun toggleNovaLite(enabled: Boolean) {
        viewModelScope.launch {
            prefsManager.setNovaLiteMode(enabled)
            repository.updatePreferencesOnly(novaLiteMode = enabled)
        }
    }

    fun sendNovaMessage(prompt: String, isArabic: Boolean, novaLite: Boolean) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty() || _isChatStreaming.value) return
        _chatError.value = null
        val userMsg = NovaChatMessage(
            id = "u_${System.currentTimeMillis()}",
            isUser = true,
            text = trimmed,
            role = _selectedRole.value
        )
        val assistantId = "m_${System.currentTimeMillis() + 1}"
        val priorHistory = _chatMessages.value
        _chatMessages.value = priorHistory + userMsg + NovaChatMessage(
            id = assistantId,
            isUser = false,
            text = "",
            role = _selectedRole.value,
            isStreaming = true
        )
        _isChatStreaming.value = true

        val currentProfile = (profileState.value as? UiState.Success)?.data
        val followUp = buildFollowUpContext(isArabic)
        viewModelScope.launch {
            var finalReplyText = ""
            try {
                aiService.streamNovaCompanion(
                    userPrompt = trimmed,
                    history = priorHistory,
                    role = _selectedRole.value,
                    world = _selectedWorld.value,
                    topic = _activeTopic.value,
                    profile = currentProfile,
                    followUp = followUp,
                    isArabic = isArabic,
                    novaLite = novaLite
                ).collect { fullText ->
                    finalReplyText = fullText
                    _chatMessages.value = _chatMessages.value.map { msg ->
                        if (msg.id == assistantId) msg.copy(text = fullText, isStreaming = true) else msg
                    }
                }
                _chatMessages.value = _chatMessages.value.map { msg ->
                    if (msg.id == assistantId) msg.copy(isStreaming = false) else msg
                }
                repository.awardXp(5L)
                val autoVoice = prefsManager.preferencesFlow.first().novaAutoVoice
                if (autoVoice && finalReplyText.isNotBlank()) {
                    _speakRequests.tryEmit(SpeakRequest(finalReplyText, isArabic, assistantId))
                }
            } catch (e: Exception) {
                val friendly = NovaAiService.mapFriendlyError(e, isArabic)
                _chatError.value = friendly
                _chatMessages.value = _chatMessages.value.filterNot { it.id == assistantId && it.text.isBlank() }
            } finally {
                _isChatStreaming.value = false
            }
        }
    }

    fun saveNovaNote(topic: String, content: String, isArabic: Boolean) {
        viewModelScope.launch {
            val result = repository.saveNovaNote(_selectedRole.value, _selectedWorld.value, topic, content)
            if (result.isSuccess) {
                _feedbackMessage.tryEmit(if (isArabic) "تم حفظ الشرح في ملاحظات نوفا" else "Saved to Nova Notes")
            } else {
                _feedbackMessage.tryEmit(result.exceptionOrNull()?.localizedMessage ?: "Failed to save note")
            }
        }
    }

    fun deleteNovaNote(noteId: String) {
        viewModelScope.launch {
            repository.deleteNovaNote(noteId)
        }
    }

    fun runExplainItBack(
        topic: String,
        learnerExplanation: String?,
        reexplainMode: Boolean,
        isArabic: Boolean
    ) {
        _explainState.value = UiState.Loading
        viewModelScope.launch {
            try {
                val eval = aiService.evaluateExplainItBack(
                    topic = topic,
                    world = _selectedWorld.value,
                    learnerExplanation = learnerExplanation,
                    reexplainMode = reexplainMode,
                    isArabic = isArabic
                )
                _explainState.value = UiState.Success(eval)
                repository.savePracticeRecord(
                    world = _selectedWorld.value,
                    labType = LabType.EXPLAIN_IT_BACK.name,
                    title = topic,
                    summary = eval.nextStep.ifBlank { eval.strengths.firstOrNull() ?: "Explain It Back completed" },
                    score = eval.masteryScore
                )
                val autoVoice = prefsManager.preferencesFlow.first().novaAutoVoice
                if (autoVoice) {
                    val spoken = if (isArabic) {
                        buildString {
                            append("تقييم فهمك لموضوع $topic هو ${eval.masteryScore} بالمئة. ")
                            eval.strengths.firstOrNull()?.let { append("نقطة القوة: $it. ") }
                            eval.clarifyPoints.firstOrNull()?.let { append("لتثبيت الفهم: $it. ") }
                            if (eval.nextStep.isNotBlank()) append("الخطوة التالية: ${eval.nextStep}")
                        }
                    } else {
                        buildString {
                            append("Your comprehension score on $topic is ${eval.masteryScore} percent. ")
                            eval.strengths.firstOrNull()?.let { append("Strength: $it. ") }
                            eval.clarifyPoints.firstOrNull()?.let { append("To sharpen it: $it. ") }
                            if (eval.nextStep.isNotBlank()) append("Next step: ${eval.nextStep}")
                        }
                    }
                    _speakRequests.tryEmit(SpeakRequest(spoken, isArabic, "explain_${System.currentTimeMillis()}"))
                }
            } catch (e: Exception) {
                _explainState.value = UiState.Error(NovaAiService.mapFriendlyError(e, isArabic))
            }
        }
    }

    fun resetExplainState() {
        _explainState.value = UiState.Idle
    }

    fun runConfusionButton(topic: String, confusionNote: String, isArabic: Boolean) {
        _confusionState.value = UiState.Loading
        viewModelScope.launch {
            try {
                val help = aiService.explainConfusion(
                    topic = topic,
                    world = _selectedWorld.value,
                    confusionNote = confusionNote,
                    isArabic = isArabic
                )
                _confusionState.value = UiState.Success(help)
                val autoVoice = prefsManager.preferencesFlow.first().novaAutoVoice
                if (autoVoice) {
                    val spoken = if (isArabic) {
                        "لا تقلق، إليك التوضيح البسيط: ${help.simpleAnalogy}. ${help.labTip}"
                    } else {
                        "Don't worry, here is a simple analogy: ${help.simpleAnalogy}. ${help.labTip}"
                    }
                    _speakRequests.tryEmit(SpeakRequest(spoken, isArabic, "confusion_${System.currentTimeMillis()}"))
                }
            } catch (e: Exception) {
                _confusionState.value = UiState.Error(NovaAiService.mapFriendlyError(e, isArabic))
            }
        }
    }

    fun resetConfusionState() {
        _confusionState.value = UiState.Idle
    }

    fun startAdaptiveChallenge(
        world: NovaWorld,
        topic: String,
        isArabic: Boolean,
        explicitScopeContext: String? = null
    ) {
        _challengeState.value = UiState.Loading
        viewModelScope.launch {
            try {
                val scopeContext = explicitScopeContext ?: run {
                    val subject = _selectedSubject.value
                    val mods = if (!subject.isNullOrBlank()) {
                        matchingCurricula(world = world, subject = subject)
                    } else {
                        emptyList()
                    }
                    if (mods.isNotEmpty()) {
                        buildString {
                            appendLine("Year: ${_selectedAcademicYear.value.orEmpty()} | Grade/Level: ${_selectedGradeOrLevel.value.orEmpty()} | Subject: $subject")
                            mods.forEach { m ->
                                appendLine("Book: ${m.textbookTitle} | Unit: ${m.unitOrChapter}")
                                appendLine("Syllabus: ${m.syllabusContent}")
                            }
                        }.take(3000)
                    } else {
                        null
                    }
                }
                val questions = aiService.generateAdaptiveChallenge(
                    world = world,
                    topic = topic,
                    isArabic = isArabic,
                    curriculumScopeContext = scopeContext
                )
                _challengeState.value = UiState.Success(questions)
            } catch (e: Exception) {
                _challengeState.value = UiState.Error(NovaAiService.mapFriendlyError(e, isArabic))
            }
        }
    }

    fun recordChallengeResult(world: NovaWorld, topic: String, scorePercent: Int, isArabic: Boolean) {
        viewModelScope.launch {
            val res = repository.savePracticeRecord(
                world = world,
                labType = LabType.CHALLENGE_QUIZ.name,
                title = topic,
                summary = if (isArabic) "نتيجة التحدي التكيفي: $scorePercent%" else "Adaptive Challenge score: $scorePercent%",
                score = scorePercent
            )
            if (res.isSuccess) {
                _feedbackMessage.tryEmit(if (isArabic) "تم تسجيل النتيجة (+15 XP)" else "Challenge score saved (+15 XP)")
                val autoVoice = prefsManager.preferencesFlow.first().novaAutoVoice
                if (autoVoice) {
                    val followUp = if (isArabic) {
                        if (scorePercent >= 75) {
                            "نتيجة رائعة في تحدي $topic: $scorePercent بالمئة! مستواك يتقدم بسرعة، هل نجرب تحدياً أعلى أم ننتقل للدرس التالي؟"
                        } else {
                            "أحسنت المحاولة في تحدي $topic بنتيجة $scorePercent بالمئة! أنصحك بمراجعة سريعة أو سؤالي عن النقاط الصعبة لنصل معاً للإتقان الكامل."
                        }
                    } else {
                        if (scorePercent >= 75) {
                            "Great job on the $topic challenge with $scorePercent percent! Ready for the next lesson or a deeper topic?"
                        } else {
                            "Nice effort on $topic with $scorePercent percent! Let's review the tricky parts together so you nail it next round."
                        }
                    }
                    _speakRequests.tryEmit(SpeakRequest(followUp, isArabic, "challenge_done_${System.currentTimeMillis()}"))
                }
                refreshMentorCheckIn(isArabic)
            }
        }
    }

    fun resetChallengeState() {
        _challengeState.value = UiState.Idle
    }

    fun toggleLessonCompleted(lesson: LessonCatalogItem, existing: LessonProgress?, isArabic: Boolean) {
        val nextCompleted = !(existing?.completed ?: false)
        val lessonTitle = if (isArabic) lesson.titleAr else lesson.titleEn
        viewModelScope.launch {
            val res = repository.upsertLessonProgress(
                lessonId = lesson.id,
                world = lesson.world,
                title = lessonTitle,
                completed = nextCompleted,
                bookmarked = existing?.bookmarked ?: false,
                masteryScore = if (nextCompleted) maxOf(existing?.masteryScore?.toInt() ?: 0, 85) else (existing?.masteryScore?.toInt() ?: 0),
                notes = existing?.notes
            )
            if (res.isSuccess && nextCompleted) {
                repository.awardXp(20L)
                _feedbackMessage.tryEmit(if (isArabic) "أحسنت! تم إتمام الدرس (+20 XP)" else "Lesson completed! (+20 XP)")
                val autoVoice = prefsManager.preferencesFlow.first().novaAutoVoice
                if (autoVoice) {
                    val praise = if (isArabic) {
                        "أحسنت يا بطل! أتممت درس $lessonTitle بنجاح. أنا فخورة بك! هل تحب أن أختبرك فيه أو ننتقل للدرس التالي؟"
                    } else {
                        "Awesome job! You completed $lessonTitle! Want me to quiz you on it or move to the next lesson?"
                    }
                    _speakRequests.tryEmit(SpeakRequest(praise, isArabic, "lesson_done_${lesson.id}"))
                }
                refreshMentorCheckIn(isArabic)
            }
        }
    }

    fun toggleLessonBookmark(lesson: LessonCatalogItem, existing: LessonProgress?, isArabic: Boolean) {
        val nextBookmarked = !(existing?.bookmarked ?: false)
        viewModelScope.launch {
            val res = repository.upsertLessonProgress(
                lessonId = lesson.id,
                world = lesson.world,
                title = if (isArabic) lesson.titleAr else lesson.titleEn,
                completed = existing?.completed ?: false,
                bookmarked = nextBookmarked,
                masteryScore = existing?.masteryScore?.toInt() ?: 0,
                notes = existing?.notes
            )
            if (res.isSuccess) {
                _feedbackMessage.tryEmit(
                    if (nextBookmarked) {
                        if (isArabic) "تم الحفظ للقراءة دون اتصال" else "Saved for Nova Lite offline reading"
                    } else {
                        if (isArabic) "تمت إزالة الحفظ" else "Removed from saved lessons"
                    }
                )
            }
        }
    }

    fun saveLessonNotes(lesson: LessonCatalogItem, existing: LessonProgress?, notes: String, isArabic: Boolean) {
        viewModelScope.launch {
            val res = repository.upsertLessonProgress(
                lessonId = lesson.id,
                world = lesson.world,
                title = if (isArabic) lesson.titleAr else lesson.titleEn,
                completed = existing?.completed ?: false,
                bookmarked = existing?.bookmarked ?: true,
                masteryScore = existing?.masteryScore?.toInt() ?: 50,
                notes = notes
            )
            if (res.isSuccess) {
                _feedbackMessage.tryEmit(if (isArabic) "تم حفظ ملاحظاتك" else "Study notes saved")
            } else {
                _feedbackMessage.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Failed to save notes")
            }
        }
    }

    fun announceLessonEntry(lesson: LessonCatalogItem, isCompleted: Boolean, isArabic: Boolean) {
        viewModelScope.launch {
            val autoVoice = prefsManager.preferencesFlow.first().novaAutoVoice
            if (!autoVoice) return@launch
            val title = if (isArabic) lesson.titleAr else lesson.titleEn
            val summary = if (isArabic) lesson.summaryAr else lesson.summaryEn
            val msg = if (isArabic) {
                if (isCompleted) {
                    "أنت تراجع درس $title. سبق وأتممته بنجاح، هل تحب أن نختبر تثبيتك له؟"
                } else {
                    "أهلاً بك في درس $title. $summary. أنا معك إن احتجت أي توضيح في أي خطوة!"
                }
            } else {
                if (isCompleted) {
                    "Reviewing $title! You already completed this lesson — want a quick refresher or quiz?"
                } else {
                    "Welcome to $title. $summary I'm right here if anything feels unclear!"
                }
            }
            _speakRequests.tryEmit(SpeakRequest(msg, isArabic, "lesson_intro_${lesson.id}"))
        }
    }

    fun saveLabExperiment(
        world: NovaWorld,
        labType: LabType,
        title: String,
        summary: String,
        score: Int,
        isArabic: Boolean
    ) {
        viewModelScope.launch {
            val res = repository.savePracticeRecord(world, labType.name, title, summary, score)
            if (res.isSuccess) {
                _feedbackMessage.tryEmit(if (isArabic) "تم حفظ التجربة في سجل الممارسة (+15 XP)" else "Practice record saved (+15 XP)")
                val autoVoice = prefsManager.preferencesFlow.first().novaAutoVoice
                if (autoVoice) {
                    val msg = if (isArabic) {
                        "تجربة موفقة في $title بنتيجة $score بالمئة! أحب طريقتك في الاستكشاف العملي."
                    } else {
                        "Awesome experiment in $title with a score of $score percent! Keep exploring hands-on."
                    }
                    _speakRequests.tryEmit(SpeakRequest(msg, isArabic, "lab_saved_${System.currentTimeMillis()}"))
                }
            } else {
                _feedbackMessage.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Failed to save record")
            }
        }
    }

    fun publishCommunityPost(world: NovaWorld, title: String, body: String, isArabic: Boolean) {
        val currentProfile = (profileState.value as? UiState.Success)?.data
        val authorName = currentProfile?.displayName?.ifBlank { defaultDisplayName } ?: defaultDisplayName
        viewModelScope.launch {
            val res = repository.createCommunityPost(authorName, world, title, body)
            if (res.isSuccess) {
                _feedbackMessage.tryEmit(if (isArabic) "تم نشر مشاركتك (+10 XP)" else "Insight published (+10 XP)")
            } else {
                _feedbackMessage.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Failed to publish post")
            }
        }
    }

    fun likeCommunityPost(post: CommunityPost) {
        viewModelScope.launch {
            repository.likeCommunityPost(post.id, post.likesCount)
        }
    }

    fun deleteCommunityPost(postId: String) {
        viewModelScope.launch {
            repository.deleteCommunityPost(postId)
        }
    }

    fun updateAvatarPhoto(avatarBase64: String?, isArabic: Boolean) {
        viewModelScope.launch {
            _isSavingProfile.value = true
            val res = repository.updateAvatarOnly(avatarBase64)
            _isSavingProfile.value = false
            if (res.isSuccess) {
                _feedbackMessage.tryEmit(
                    if (avatarBase64 == null) {
                        if (isArabic) "تم حذف الصورة الشخصية" else "Profile photo removed"
                    } else {
                        if (isArabic) "تم حفظ الصورة الشخصية في السحابة بنجاح" else "Profile photo saved permanently!"
                    }
                )
            } else {
                _feedbackMessage.tryEmit(
                    res.exceptionOrNull()?.localizedMessage
                        ?: if (isArabic) "فشل حفظ الصورة الشخصية" else "Failed to save profile photo"
                )
            }
        }
    }

    fun saveFullProfile(
        displayName: String,
        avatarBase64: String?,
        bio: String?,
        birthDate: String?,
        country: String?,
        city: String?,
        educationLevel: NovaWorld,
        institution: String?,
        department: String?,
        interests: List<String>,
        learningGoals: List<String>,
        preferredSubjects: List<String>,
        preferredWorld: NovaWorld,
        preferredLanguage: String,
        themeMode: String,
        novaLiteMode: Boolean,
        isArabic: Boolean
    ) {
        viewModelScope.launch {
            _isSavingProfile.value = true
            prefsManager.setLanguage(preferredLanguage)
            prefsManager.setThemeMode(themeMode)
            prefsManager.setNovaLiteMode(novaLiteMode)
            val res = repository.updateUserProfile(
                displayName = displayName,
                avatarBase64 = avatarBase64,
                bio = bio,
                birthDate = birthDate,
                country = country,
                city = city,
                educationLevel = educationLevel,
                institution = institution,
                department = department,
                interests = interests,
                learningGoals = learningGoals,
                preferredSubjects = preferredSubjects,
                preferredWorld = preferredWorld,
                preferredLanguage = preferredLanguage,
                themeMode = themeMode,
                novaLiteMode = novaLiteMode
            )
            _isSavingProfile.value = false
            if (res.isSuccess) {
                _feedbackMessage.tryEmit(
                    if (isArabic) "تم حفظ الملف الشخصي والتفضيلات بنجاح" else "Profile & preferences saved!"
                )
            } else {
                _feedbackMessage.tryEmit(
                    res.exceptionOrNull()?.localizedMessage
                        ?: if (isArabic) "تعذر حفظ الملف الشخصي" else "Failed to save profile"
                )
            }
        }
    }

    fun changePassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String,
        fallbackEmail: String?,
        isArabic: Boolean,
        onSuccessClearFields: () -> Unit
    ) {
        val currentProfile = (profileState.value as? UiState.Success)?.data
        val hasExistingPassword = !currentProfile?.passwordHash.isNullOrBlank() &&
            !currentProfile?.passwordSalt.isNullOrBlank()

        if (hasExistingPassword) {
            val verified = PasswordCryptoHelper.verifyPassword(
                rawPassword = currentPassword,
                saltHex = currentProfile?.passwordSalt,
                expectedHashHex = currentProfile?.passwordHash
            )
            if (!verified) {
                _feedbackMessage.tryEmit(
                    if (isArabic) "كلمة المرور الحالية غير صحيحة." else "Current password is incorrect."
                )
                return
            }
        }

        if (newPassword.length < 6) {
            _feedbackMessage.tryEmit(
                if (isArabic) "كلمة المرور الجديدة يجب أن لا تقل عن 6 أحرف." else "New password must be at least 6 characters."
            )
            return
        }
        if (newPassword != confirmPassword) {
            _feedbackMessage.tryEmit(
                if (isArabic) "كلمتا المرور غير متطابقتين." else "Passwords do not match."
            )
            return
        }

        viewModelScope.launch {
            _isSavingProfile.value = true
            val (newSalt, newHash) = PasswordCryptoHelper.hashPassword(newPassword)
            val resolvedEmail = currentProfile?.accountEmail?.takeIf { it.isNotBlank() }
                ?: fallbackEmail?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
            val res = repository.updatePasswordCredentials(
                accountEmail = resolvedEmail,
                passwordSalt = newSalt,
                passwordHash = newHash
            )
            if (res.isSuccess && !resolvedEmail.isNullOrBlank()) {
                prefsManager.updateKnownAccountPassword(
                    email = resolvedEmail,
                    passwordSalt = newSalt,
                    passwordHash = newHash,
                    displayNameFallback = currentProfile?.displayName ?: defaultDisplayName,
                    worldFallback = NovaWorld.fromRaw(currentProfile?.educationLevel)
                )
            }
            _isSavingProfile.value = false
            if (res.isSuccess) {
                onSuccessClearFields()
                _feedbackMessage.tryEmit(
                    if (isArabic) "تم تحديث كلمة المرور وحفظها بأمان" else "Password updated securely!"
                )
            } else {
                _feedbackMessage.tryEmit(
                    res.exceptionOrNull()?.localizedMessage
                        ?: if (isArabic) "تعذر تحديث كلمة المرور" else "Failed to update password"
                )
            }
        }
    }
}
