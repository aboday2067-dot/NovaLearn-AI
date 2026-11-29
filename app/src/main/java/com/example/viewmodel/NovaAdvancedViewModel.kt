package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BitmapDownsampler
import com.example.data.NovaAdvancedAiService
import com.example.data.NovaFirestoreRepository
import com.example.data.NovaUniversalLabAiService
import com.example.model.CodeSandboxResult
import com.example.model.DebateMessage
import com.example.model.LabType
import com.example.model.NovaWorld
import com.example.model.ProgrammingLanguage
import com.example.model.TeachMessage
import com.example.model.UiState
import com.example.model.UniversalScienceResult
import com.example.model.VisualLensAnalysis
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class NovaAdvancedViewModel(
    private val repository: NovaFirestoreRepository,
    private val advancedAi: NovaAdvancedAiService,
    private val universalLabAi: NovaUniversalLabAiService = NovaUniversalLabAiService()
) : ViewModel() {

    private val _feedbackMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val feedbackMessage: SharedFlow<String> = _feedbackMessage.asSharedFlow()

    private val _speakRequests = MutableSharedFlow<SpeakRequest>(extraBufferCapacity = 6)
    val speakRequests: SharedFlow<SpeakRequest> = _speakRequests.asSharedFlow()

    // --- 1. Visual Problem Lens ---
    private val _lensBitmap = MutableStateFlow<Bitmap?>(null)
    val lensBitmap: StateFlow<Bitmap?> = _lensBitmap.asStateFlow()

    private val _lensState = MutableStateFlow<UiState<VisualLensAnalysis>>(UiState.Idle)
    val lensState: StateFlow<UiState<VisualLensAnalysis>> = _lensState.asStateFlow()

    fun setLensBitmap(bitmap: Bitmap?) {
        _lensBitmap.value = bitmap?.let { BitmapDownsampler.scaleBitmap(it, 1280) }
        _lensState.value = UiState.Idle
    }

    fun loadLensImageFromUri(context: Context, uri: Uri, isArabic: Boolean) {
        viewModelScope.launch {
            val bmp = BitmapDownsampler.decodeFromUri(context, uri, 1280)
            if (bmp != null) {
                _lensBitmap.value = bmp
                _lensState.value = UiState.Idle
            } else {
                _feedbackMessage.tryEmit(if (isArabic) "تعذر قراءة الصورة المختارة" else "Could not decode selected image")
            }
        }
    }

    fun announceVisualLensEntry(isArabic: Boolean, autoVoice: Boolean) {
        if (!autoVoice || _lensBitmap.value != null || _lensState.value !is UiState.Idle) return
        val prompt = if (isArabic) {
            "أهلاً بك في عدسة نوفا! صوّر أي مسألة أو صفحة كتاب، وسأقرؤها معك وأرشدك للحل خطوة بخطوة."
        } else {
            "Welcome to Nova Visual Lens! Snap a photo or pick an image of any problem and I'll guide you step by step."
        }
        _speakRequests.tryEmit(SpeakRequest(prompt, isArabic, "lens_intro_${System.currentTimeMillis()}"))
    }

    fun analyzeProblem(questionHint: String, world: NovaWorld, isArabic: Boolean, autoVoice: Boolean) {
        analyzeLensProblem(questionHint, world, isArabic, autoVoice)
    }

    fun analyzeLensProblem(questionHint: String, world: NovaWorld, isArabic: Boolean, autoVoice: Boolean) {
        val bmp = _lensBitmap.value ?: return
        _lensState.value = UiState.Loading
        viewModelScope.launch {
            try {
                val result = advancedAi.analyzeProblemImage(bmp, questionHint, world, isArabic)
                _lensState.value = UiState.Success(result)
                if (autoVoice) {
                    val hintsSummary = result.stepByStepHints.take(2).joinToString(". ")
                    val spoken = if (isArabic) {
                        "الموضوع هو ${result.detectedTopic}. ${result.whatYouDidRight}. نقطة تحتاج مراجعة: ${result.mistakeOrGap}. $hintsSummary. ${result.guidingQuestion}"
                    } else {
                        "Topic detected: ${result.detectedTopic}. ${result.whatYouDidRight}. Gap to fix: ${result.mistakeOrGap}. $hintsSummary. ${result.guidingQuestion}"
                    }
                    _speakRequests.tryEmit(SpeakRequest(spoken, isArabic, "lens_${System.currentTimeMillis()}"))
                }
            } catch (e: Exception) {
                _lensState.value = UiState.Error(NovaAdvancedAiService.mapFriendlyError(e, isArabic))
            }
        }
    }

    fun saveLensDiagnosis(world: NovaWorld, analysis: VisualLensAnalysis, isArabic: Boolean, autoVoice: Boolean) {
        viewModelScope.launch {
            val summary = "${analysis.whatYouDidRight} | Gap: ${analysis.mistakeOrGap}".take(1400)
            val res = repository.savePracticeRecord(
                world = world,
                labType = LabType.RESEARCH_SYNTHESIS.name,
                title = "Lens: ${analysis.detectedTopic}".take(150),
                summary = summary,
                score = analysis.masteryReadinessScore
            )
            _feedbackMessage.tryEmit(
                if (res.isSuccess) {
                    if (isArabic) "تم حفظ تشخيص العدسة في سجل الممارسة (+15 XP)" else "Lens diagnosis saved (+15 XP)"
                } else {
                    res.exceptionOrNull()?.localizedMessage ?: "Failed to save diagnosis"
                }
            )
            if (res.isSuccess && autoVoice) {
                val msg = if (isArabic) {
                    "تم حفظ تحليل عدسة نوفا في سجلك! أحسنت العمل."
                } else {
                    "Your Visual Lens diagnosis has been saved to your progress history!"
                }
                _speakRequests.tryEmit(SpeakRequest(msg, isArabic, "lens_saved_${System.currentTimeMillis()}"))
            }
        }
    }

    // --- 2. Teach-Nova Mode (Feynman Technique) ---
    private val _teachMessages = MutableStateFlow<List<TeachMessage>>(emptyList())
    val teachMessages: StateFlow<List<TeachMessage>> = _teachMessages.asStateFlow()

    private val _teachClarityScore = MutableStateFlow(0)
    val teachClarityScore: StateFlow<Int> = _teachClarityScore.asStateFlow()

    private val _teachConcepts = MutableStateFlow<List<String>>(emptyList())
    val teachConcepts: StateFlow<List<String>> = _teachConcepts.asStateFlow()

    private val _teachLoading = MutableStateFlow(false)
    val teachLoading: StateFlow<Boolean> = _teachLoading.asStateFlow()

    private val _teachError = MutableStateFlow<String?>(null)
    val teachError: StateFlow<String?> = _teachError.asStateFlow()

    fun announceTeachNovaEntry(topic: String, isArabic: Boolean, autoVoice: Boolean) {
        if (!autoVoice || _teachMessages.value.isNotEmpty()) return
        val prompt = if (isArabic) {
            "مرحباً أستاذي! أنا نوفا طالبتك اليوم. اشرح لي درس $topic بطريقتك البسيطة وسأسألك كلما احتجت توضيحاً!"
        } else {
            "Hi Teacher! I'm Nova, your student today. Explain $topic in your own simple words and I'll ask questions!"
        }
        _speakRequests.tryEmit(SpeakRequest(prompt, isArabic, "teach_intro_${System.currentTimeMillis()}"))
    }

    fun resetTeachSession() {
        _teachMessages.value = emptyList()
        _teachClarityScore.value = 0
        _teachConcepts.value = emptyList()
        _teachError.value = null
    }

    fun submitTeachExplanation(
        topic: String,
        world: NovaWorld,
        explanation: String,
        isArabic: Boolean,
        autoVoice: Boolean
    ) {
        val trimmed = explanation.trim()
        if (trimmed.isEmpty() || _teachLoading.value) return
        _teachError.value = null
        val prior = _teachMessages.value
        val learnerMsg = TeachMessage(
            id = "tl_${System.currentTimeMillis()}",
            isLearner = true,
            text = trimmed
        )
        _teachMessages.value = prior + learnerMsg
        _teachLoading.value = true
        viewModelScope.launch {
            try {
                val eval = advancedAi.evaluateTeachNovaTurn(topic, world, prior, trimmed, isArabic)
                val novaText = "${eval.studentReaction}\n\n${eval.studentQuestion}".trim()
                val novaMsg = TeachMessage(
                    id = "tn_${System.currentTimeMillis()}",
                    isLearner = false,
                    text = novaText,
                    misconceptionHint = eval.subtleMisconceptionToSpot,
                    clarityScore = eval.clarityScore
                )
                _teachMessages.value = _teachMessages.value + novaMsg
                _teachClarityScore.value = eval.clarityScore
                if (eval.conceptsCovered.isNotEmpty()) {
                    _teachConcepts.value = (_teachConcepts.value + eval.conceptsCovered).distinct().take(8)
                }
                repository.awardXp(8L)
                if (autoVoice) {
                    val voiceText = listOf(eval.studentReaction, eval.subtleMisconceptionToSpot, eval.studentQuestion)
                        .filter { it.isNotBlank() }
                        .joinToString(". ")
                    _speakRequests.tryEmit(SpeakRequest(voiceText, isArabic, novaMsg.id))
                }
            } catch (e: Exception) {
                _teachError.value = NovaAdvancedAiService.mapFriendlyError(e, isArabic)
            } finally {
                _teachLoading.value = false
            }
        }
    }

    fun saveTeachSession(world: NovaWorld, topic: String, isArabic: Boolean, autoVoice: Boolean) {
        viewModelScope.launch {
            val score = _teachClarityScore.value.coerceAtLeast(60)
            val concepts = _teachConcepts.value.joinToString(", ").ifBlank { topic }
            val res = repository.savePracticeRecord(
                world = world,
                labType = LabType.EXPLAIN_IT_BACK.name,
                title = "Teach Nova: $topic".take(150),
                summary = "Concepts taught: $concepts (Clarity: $score%)".take(1400),
                score = score
            )
            _feedbackMessage.tryEmit(
                if (res.isSuccess) {
                    if (isArabic) "تم حفظ جلسة علّم نوفا بنجاح (+15 XP)" else "Teaching mastery saved (+15 XP)"
                } else {
                    res.exceptionOrNull()?.localizedMessage ?: "Failed to save"
                }
            )
            if (res.isSuccess && autoVoice) {
                val msg = if (isArabic) {
                    "عمل رائع يا أستاذي! وصل استيعابي للشرح إلى $score بالمئة وتم حفظ الجلسة في سجلك."
                } else {
                    "Great teaching! My understanding reached $score percent and your mastery session is saved."
                }
                _speakRequests.tryEmit(SpeakRequest(msg, isArabic, "teach_saved_${System.currentTimeMillis()}"))
            }
        }
    }

    // --- 3. Spaced Mastery Radar Voice Briefing ---
    fun announceSpacedRadarBriefing(
        overallMastery: Int,
        topLessonTitle: String?,
        topReason: String?,
        dailyMinutes: Int,
        isArabic: Boolean,
        autoVoice: Boolean
    ) {
        if (!autoVoice) return
        val msg = if (isArabic) {
            if (topLessonTitle != null) {
                "رادار إتقانك العام الآن $overallMastery بالمئة. خطة مراجعتك اليوم تستغرق $dailyMinutes دقيقة، وأهم درس أنصحك به الآن هو: $topLessonTitle. ${topReason.orEmpty()}"
            } else {
                "رادار إتقانك العام هو $overallMastery بالمئة. كل دروسك محدثة وممتازة!"
            }
        } else {
            if (topLessonTitle != null) {
                "Your overall mastery radar is $overallMastery percent. Today's spaced review plan takes $dailyMinutes minutes, starting with $topLessonTitle. ${topReason.orEmpty()}"
            } else {
                "Your overall mastery radar is $overallMastery percent. All lessons look up to date!"
            }
        }
        _speakRequests.tryEmit(SpeakRequest(msg, isArabic, "radar_brief_${System.currentTimeMillis()}"))
    }

    // --- 4. Socratic Debate Arena ---
    private val _debateMessages = MutableStateFlow<List<DebateMessage>>(emptyList())
    val debateMessages: StateFlow<List<DebateMessage>> = _debateMessages.asStateFlow()

    private val _debateLogicScore = MutableStateFlow(0)
    val debateLogicScore: StateFlow<Int> = _debateLogicScore.asStateFlow()

    private val _debateLoading = MutableStateFlow(false)
    val debateLoading: StateFlow<Boolean> = _debateLoading.asStateFlow()

    private val _debateError = MutableStateFlow<String?>(null)
    val debateError: StateFlow<String?> = _debateError.asStateFlow()

    fun announceDebateEntry(thesis: String, isArabic: Boolean, autoVoice: Boolean) {
        if (!autoVoice || _debateMessages.value.isNotEmpty()) return
        val msg = if (isArabic) {
            "أهلاً بك في ساحة المناظرة العلمية! أطروحتنا الحالية هي: $thesis. قدّم حجتك الأولى بالأدلة وسأتحدى منطقك لنصل لأقوى برهان!"
        } else {
            "Welcome to the Socratic Debate Arena! Our current thesis is: $thesis. Present your opening argument with evidence!"
        }
        _speakRequests.tryEmit(SpeakRequest(msg, isArabic, "debate_intro_${System.currentTimeMillis()}"))
    }

    fun resetDebateSession() {
        _debateMessages.value = emptyList()
        _debateLogicScore.value = 0
        _debateError.value = null
    }

    fun submitDebateArgument(
        thesis: String,
        world: NovaWorld,
        argument: String,
        isArabic: Boolean,
        autoVoice: Boolean
    ) {
        val cleanThesis = thesis.trim()
        val cleanArg = argument.trim()
        if (cleanThesis.isEmpty() || cleanArg.isEmpty() || _debateLoading.value) return
        _debateError.value = null
        val prior = _debateMessages.value
        val learnerMsg = DebateMessage(
            id = "dl_${System.currentTimeMillis()}",
            isLearner = true,
            text = cleanArg
        )
        _debateMessages.value = prior + learnerMsg
        _debateLoading.value = true
        viewModelScope.launch {
            try {
                val res = advancedAi.evaluateDebateTurn(cleanThesis, world, prior, cleanArg, isArabic)
                val novaMsg = DebateMessage(
                    id = "dn_${System.currentTimeMillis()}",
                    isLearner = false,
                    text = res.counterArgument,
                    counterArgument = res.counterArgument,
                    evidenceChallenge = res.evidenceChallenge,
                    strengthFeedback = res.strengthFeedback,
                    synthesisTakeaway = res.synthesisTakeaway,
                    logicScore = res.logicScore
                )
                _debateMessages.value = _debateMessages.value + novaMsg
                _debateLogicScore.value = res.logicScore
                repository.awardXp(8L)
                if (autoVoice) {
                    val voiceText = listOf(res.strengthFeedback, res.counterArgument, res.evidenceChallenge)
                        .filter { it.isNotBlank() }
                        .joinToString(". ")
                    _speakRequests.tryEmit(SpeakRequest(voiceText, isArabic, novaMsg.id))
                }
            } catch (e: Exception) {
                _debateError.value = NovaAdvancedAiService.mapFriendlyError(e, isArabic)
            } finally {
                _debateLoading.value = false
            }
        }
    }

    fun saveDebateSynthesis(world: NovaWorld, thesis: String, isArabic: Boolean, autoVoice: Boolean) {
        viewModelScope.launch {
            val score = _debateLogicScore.value.coerceAtLeast(65)
            val lastSynthesis = _debateMessages.value.lastOrNull { !it.isLearner }?.synthesisTakeaway ?: thesis
            val res = repository.savePracticeRecord(
                world = world,
                labType = LabType.RESEARCH_SYNTHESIS.name,
                title = "Debate: ${thesis.take(120)}",
                summary = lastSynthesis.take(1400),
                score = score
            )
            _feedbackMessage.tryEmit(
                if (res.isSuccess) {
                    if (isArabic) "تم حفظ خلاصة المناظرة (+15 XP)" else "Debate synthesis saved (+15 XP)"
                } else {
                    res.exceptionOrNull()?.localizedMessage ?: "Failed to save"
                }
            )
            if (res.isSuccess && autoVoice) {
                val msg = if (isArabic) {
                    "مناظرة قوية! بلغ تقييم منطقك العلمي $score بالمئة وتم حفظ الخلاصة البحثية."
                } else {
                    "Sharp debate! Your logical rigor scored $score percent and the synthesis is saved."
                }
                _speakRequests.tryEmit(SpeakRequest(msg, isArabic, "debate_saved_${System.currentTimeMillis()}"))
            }
        }
    }

    // --- 5. Universal Realistic Programming & Science Lab ---
    private val _codeSandboxState = MutableStateFlow<UiState<CodeSandboxResult>>(UiState.Idle)
    val codeSandboxState: StateFlow<UiState<CodeSandboxResult>> = _codeSandboxState.asStateFlow()

    private val _scienceSimState = MutableStateFlow<UiState<UniversalScienceResult>>(UiState.Idle)
    val scienceSimState: StateFlow<UiState<UniversalScienceResult>> = _scienceSimState.asStateFlow()

    fun runCodeSandbox(
        language: ProgrammingLanguage,
        sourceCode: String,
        customInput: String,
        isArabic: Boolean,
        autoVoice: Boolean
    ) {
        if (sourceCode.isBlank()) return
        _codeSandboxState.value = UiState.Loading
        viewModelScope.launch {
            try {
                val result = universalLabAi.runCodeSandbox(language, sourceCode, customInput, isArabic)
                _codeSandboxState.value = UiState.Success(result)
                repository.awardXp(10L)
                if (autoVoice) {
                    val spoken = if (isArabic) {
                        "نتيجة تنفيذ كود ${result.language}: ${result.simulatedOutput.take(180)}. التعقيد الزمني ${result.timeComplexity}. ${result.bugsOrImprovements}"
                    } else {
                        "${result.language} execution complete. Output: ${result.simulatedOutput.take(180)}. Complexity ${result.timeComplexity}. ${result.bugsOrImprovements}"
                    }
                    _speakRequests.tryEmit(SpeakRequest(spoken, isArabic, "code_run_${System.currentTimeMillis()}"))
                }
            } catch (e: Exception) {
                _codeSandboxState.value = UiState.Error(NovaAdvancedAiService.mapFriendlyError(e, isArabic))
            }
        }
    }

    fun runUniversalScience(
        discipline: String,
        experimentIdea: String,
        parameters: String,
        isArabic: Boolean,
        autoVoice: Boolean
    ) {
        if (experimentIdea.isBlank()) return
        _scienceSimState.value = UiState.Loading
        viewModelScope.launch {
            try {
                val result = universalLabAi.runUniversalScienceExperiment(discipline, experimentIdea, parameters, isArabic)
                _scienceSimState.value = UiState.Success(result)
                repository.awardXp(10L)
                if (autoVoice) {
                    val spoken = if (isArabic) {
                        "تجربة ${result.experimentTitle} في ${result.discipline}: النتيجة المحسوبة هي ${result.calculatedOutcome}. ${result.realWorldInsight}"
                    } else {
                        "Simulation for ${result.experimentTitle} in ${result.discipline}: outcome is ${result.calculatedOutcome}. ${result.realWorldInsight}"
                    }
                    _speakRequests.tryEmit(SpeakRequest(spoken, isArabic, "sci_run_${System.currentTimeMillis()}"))
                }
            } catch (e: Exception) {
                _scienceSimState.value = UiState.Error(NovaAdvancedAiService.mapFriendlyError(e, isArabic))
            }
        }
    }
}
