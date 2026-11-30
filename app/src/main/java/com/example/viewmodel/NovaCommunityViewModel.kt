package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AvatarImageProcessor
import com.example.core.AvatarProcessResult
import com.example.core.DocumentExtractorHelper
import com.example.data.NovaAiService
import com.example.data.NovaCommunityRepository
import com.example.data.NovaFirestoreRepository
import com.example.data.NovaStudyAiService
import com.example.model.AiHealthReport
import com.example.model.AppAnnouncement
import com.example.model.ChallengeParticipant
import com.example.model.ChatMessageType
import com.example.model.CurriculumModule
import com.example.model.DirectChatThread
import com.example.model.LearnerDirectoryItem
import com.example.model.LiveCallRoom
import com.example.model.LiveChallengeRoom
import com.example.model.NovaWorld
import com.example.model.StudyGroup
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.WhatsAppMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "NovaCommunityVM"
private const val STOP_TIMEOUT_MS = 5000L

class NovaCommunityViewModel(
    private val communityRepo: NovaCommunityRepository,
    private val firestoreRepo: NovaFirestoreRepository,
    private val aiService: NovaAiService,
    private val studyAiService: NovaStudyAiService,
    private val currentUserId: String,
    private val isAdmin: Boolean
) : ViewModel() {

    private fun <T> Flow<T>.toUiState(): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fs = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fs == null && error is CancellationException) throw error
                val root = fs ?: error
                Log.w(TAG, "Community stream error", root)
                emit(UiState.Error(root.message ?: "Sync error"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    private val _feedbackMessage = MutableSharedFlow<String>(extraBufferCapacity = 6)
    val feedbackMessage: SharedFlow<String> = _feedbackMessage.asSharedFlow()

    private val _speakRequests = MutableSharedFlow<SpeakRequest>(extraBufferCapacity = 6)
    val speakRequests: SharedFlow<SpeakRequest> = _speakRequests.asSharedFlow()

    val userDirectoryState: StateFlow<UiState<List<LearnerDirectoryItem>>> =
        communityRepo.observeUserDirectory(currentUserId).toUiState()

    val studyGroupsState: StateFlow<UiState<List<StudyGroup>>> =
        communityRepo.observeStudyGroups(currentUserId).toUiState()

    val directChatsState: StateFlow<UiState<List<DirectChatThread>>> =
        communityRepo.observeDirectChats(currentUserId).toUiState()

    val liveChallengesState: StateFlow<UiState<List<LiveChallengeRoom>>> =
        communityRepo.observeLiveChallenges(currentUserId).toUiState()

    val callRoomsState: StateFlow<UiState<List<LiveCallRoom>>> =
        communityRepo.observeCallRooms(currentUserId).toUiState()

    val announcementState: StateFlow<AppAnnouncement?> =
        communityRepo.observeAnnouncement(currentUserId)
            .catch { emit(null) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = null
            )

    val adminUsersState: StateFlow<UiState<List<UserProfile>>> = if (isAdmin) {
        communityRepo.adminObserveAllUsers(currentUserId).toUiState()
    } else {
        MutableStateFlow<UiState<List<UserProfile>>>(UiState.Success(emptyList())).asStateFlow()
    }

    private val _activeMessagesState = MutableStateFlow<UiState<List<WhatsAppMessage>>>(UiState.Loading)
    val activeMessagesState: StateFlow<UiState<List<WhatsAppMessage>>> = _activeMessagesState.asStateFlow()
    private var messagesJob: Job? = null

    fun observeChatMessages(isGroup: Boolean, targetId: String) {
        messagesJob?.cancel()
        _activeMessagesState.value = UiState.Loading
        messagesJob = viewModelScope.launch {
            communityRepo.observeMessages(isGroup, targetId, currentUserId)
                .catch { error ->
                    val fs = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fs == null && error is CancellationException) throw error
                    _activeMessagesState.value = UiState.Error(error.message ?: "Failed to load messages")
                }
                .collect { msgs ->
                    _activeMessagesState.value = UiState.Success(msgs)
                }
        }
    }

    private val _activeChallengeParticipants = MutableStateFlow<UiState<List<ChallengeParticipant>>>(UiState.Loading)
    val activeChallengeParticipants: StateFlow<UiState<List<ChallengeParticipant>>> = _activeChallengeParticipants.asStateFlow()
    private var challengePartJob: Job? = null

    fun observeChallengeParticipants(challengeId: String) {
        challengePartJob?.cancel()
        _activeChallengeParticipants.value = UiState.Loading
        challengePartJob = viewModelScope.launch {
            communityRepo.observeChallengeParticipants(challengeId, currentUserId)
                .catch { error ->
                    val fs = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fs == null && error is CancellationException) throw error
                    _activeChallengeParticipants.value = UiState.Error(error.message ?: "Failed to sync leaderboard")
                }
                .collect { list ->
                    _activeChallengeParticipants.value = UiState.Success(list)
                }
        }
    }

    private val _isCreatingChallenge = MutableStateFlow(false)
    val isCreatingChallenge: StateFlow<Boolean> = _isCreatingChallenge.asStateFlow()

    private val _isNovaReplyingInChat = MutableStateFlow(false)
    val isNovaReplyingInChat: StateFlow<Boolean> = _isNovaReplyingInChat.asStateFlow()

    private val _aiHealthState = MutableStateFlow<UiState<AiHealthReport>>(UiState.Idle)
    val aiHealthState: StateFlow<UiState<AiHealthReport>> = _aiHealthState.asStateFlow()

    private val _isImportingBook = MutableStateFlow(false)
    val isImportingBook: StateFlow<Boolean> = _isImportingBook.asStateFlow()

    fun createGroup(
        name: String,
        description: String,
        world: NovaWorld,
        isPublic: Boolean,
        creatorName: String,
        initialMembers: List<String>,
        isArabic: Boolean,
        onCreated: (groupId: String, title: String) -> Unit
    ) {
        viewModelScope.launch {
            val res = communityRepo.createStudyGroup(name, description, world, isPublic, creatorName, initialMembers)
            if (res.isSuccess) {
                val id = res.getOrThrow()
                _feedbackMessage.tryEmit(if (isArabic) "تم إنشاء المجموعة بنجاح" else "Study group created!")
                onCreated(id, name.trim().ifBlank { "Group" })
            } else {
                _feedbackMessage.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Failed to create group")
            }
        }
    }

    fun joinGroup(group: StudyGroup, isArabic: Boolean, onJoined: () -> Unit) {
        viewModelScope.launch {
            val res = communityRepo.joinStudyGroup(group)
            if (res.isSuccess) {
                onJoined()
            } else {
                _feedbackMessage.tryEmit(
                    res.exceptionOrNull()?.localizedMessage
                        ?: if (isArabic) "تعذر الانضمام للمجموعة" else "Could not join group"
                )
            }
        }
    }

    fun openDirectChat(
        myName: String,
        peer: LearnerDirectoryItem,
        isArabic: Boolean,
        onReady: (chatId: String, peerTitle: String) -> Unit
    ) {
        viewModelScope.launch {
            val res = communityRepo.openOrCreateDirectChat(myName, peer)
            if (res.isSuccess) {
                val thread = res.getOrThrow()
                onReady(thread.id, peer.displayName.ifBlank { if (isArabic) "زميل" else "Peer" })
            } else {
                _feedbackMessage.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Failed to open chat")
            }
        }
    }

    fun sendTextMessage(
        isGroup: Boolean,
        targetId: String,
        roomTitle: String,
        world: NovaWorld,
        senderName: String,
        senderAvatar: String?,
        text: String,
        replyTo: WhatsAppMessage? = null,
        isArabic: Boolean
    ) {
        if (text.isBlank()) return
        viewModelScope.launch {
            val res = communityRepo.sendMessage(
                isGroup = isGroup,
                targetId = targetId,
                senderName = senderName,
                senderAvatar = senderAvatar,
                type = ChatMessageType.TEXT,
                text = text,
                replyToMessageId = replyTo?.id,
                replyToSenderName = replyTo?.senderName,
                replyToPreview = replyTo?.text?.take(150)
            )
            if (res.isFailure) {
                _feedbackMessage.tryEmit(
                    res.exceptionOrNull()?.localizedMessage
                        ?: if (isArabic) "فشل إرسال الرسالة" else "Failed to send message"
                )
            } else {
                val mentionsNova = text.contains("@نوفا", ignoreCase = true) ||
                    text.contains("@nova", ignoreCase = true)
                if (mentionsNova) {
                    triggerNovaChatReply(
                        isGroup = isGroup,
                        targetId = targetId,
                        roomTitle = roomTitle,
                        world = world,
                        question = text,
                        replyToSender = senderName,
                        replyToMsgId = null,
                        isArabic = isArabic
                    )
                }
            }
        }
    }

    fun sendImageMessage(
        context: Context,
        uri: Uri,
        isGroup: Boolean,
        targetId: String,
        senderName: String,
        senderAvatar: String?,
        caption: String,
        replyTo: WhatsAppMessage? = null,
        isArabic: Boolean
    ) {
        viewModelScope.launch {
            val processed = withContext(Dispatchers.IO) {
                AvatarImageProcessor.processChatPhoto(context, uri)
            }
            when (processed) {
                is AvatarProcessResult.Error -> {
                    _feedbackMessage.tryEmit(if (isArabic) processed.messageAr else processed.messageEn)
                }
                is AvatarProcessResult.Success -> {
                    val label = caption.trim().ifBlank { if (isArabic) "صورة مسألة / ملاحظة" else "Shared study photo" }
                    val res = communityRepo.sendMessage(
                        isGroup = isGroup,
                        targetId = targetId,
                        senderName = senderName,
                        senderAvatar = senderAvatar,
                        type = ChatMessageType.IMAGE,
                        text = label,
                        imageBase64 = processed.dataUri,
                        replyToMessageId = replyTo?.id,
                        replyToSenderName = replyTo?.senderName,
                        replyToPreview = replyTo?.text?.take(150)
                    )
                    if (res.isFailure) {
                        _feedbackMessage.tryEmit(
                            res.exceptionOrNull()?.localizedMessage
                                ?: if (isArabic) "تعذر إرسال الصورة" else "Failed to send photo"
                        )
                    }
                }
            }
        }
    }

    fun askNovaInChat(
        isGroup: Boolean,
        targetId: String,
        roomTitle: String,
        world: NovaWorld,
        senderName: String,
        senderAvatar: String?,
        question: String,
        isArabic: Boolean
    ) {
        val cleanQ = question.trim().ifBlank {
            if (isArabic) "@نوفا اشرحي لنا آخر فكرة أو سؤال في هذه الدردشة باختصار"
            else "@Nova summarize or answer the latest question in this study chat"
        }
        viewModelScope.launch {
            communityRepo.sendMessage(
                isGroup = isGroup,
                targetId = targetId,
                senderName = senderName,
                senderAvatar = senderAvatar,
                type = ChatMessageType.TEXT,
                text = cleanQ
            )
            triggerNovaChatReply(
                isGroup = isGroup,
                targetId = targetId,
                roomTitle = roomTitle,
                world = world,
                question = cleanQ,
                replyToSender = senderName,
                replyToMsgId = null,
                isArabic = isArabic
            )
        }
    }

    private fun triggerNovaChatReply(
        isGroup: Boolean,
        targetId: String,
        roomTitle: String,
        world: NovaWorld,
        question: String,
        replyToSender: String,
        replyToMsgId: String?,
        isArabic: Boolean
    ) {
        if (_isNovaReplyingInChat.value) return
        _isNovaReplyingInChat.value = true
        viewModelScope.launch {
            try {
                val recent = (_activeMessagesState.value as? UiState.Success)?.data.orEmpty()
                val answer = studyAiService.replyInStudyChat(roomTitle, world, recent, question, isArabic)
                communityRepo.sendMessage(
                    isGroup = isGroup,
                    targetId = targetId,
                    senderName = if (isArabic) "نوفا (المساعد الذكي)" else "Nova (AI Mentor)",
                    senderAvatar = null,
                    type = ChatMessageType.TEXT,
                    text = answer,
                    replyToMessageId = replyToMsgId,
                    replyToSenderName = replyToSender,
                    replyToPreview = question.take(150),
                    aiMentorReply = true
                )
            } catch (e: Exception) {
                _feedbackMessage.tryEmit(NovaAiService.mapFriendlyError(e, isArabic))
            } finally {
                _isNovaReplyingInChat.value = false
            }
        }
    }

    fun sendVoiceNoteMessage(
        isGroup: Boolean,
        targetId: String,
        senderName: String,
        senderAvatar: String?,
        durationSec: Int,
        audioBase64: String,
        isArabic: Boolean
    ) {
        viewModelScope.launch {
            val label = if (isArabic) "رسالة صوتية (${durationSec} ث)" else "Voice note (${durationSec}s)"
            val res = communityRepo.sendMessage(
                isGroup = isGroup,
                targetId = targetId,
                senderName = senderName,
                senderAvatar = senderAvatar,
                type = ChatMessageType.VOICE_NOTE,
                text = label,
                durationSec = durationSec,
                audioBase64 = audioBase64
            )
            if (res.isFailure) {
                _feedbackMessage.tryEmit(
                    res.exceptionOrNull()?.localizedMessage
                        ?: if (isArabic) "فشل إرسال الرسالة الصوتية" else "Failed to send voice note"
                )
            }
        }
    }

    fun createLiveChallenge(
        title: String,
        topic: String,
        world: NovaWorld,
        hostName: String,
        isArabic: Boolean,
        autoVoice: Boolean,
        shareToGroupId: String? = null,
        senderAvatar: String? = null,
        onCreated: (challengeId: String) -> Unit
    ) {
        if (_isCreatingChallenge.value) return
        _isCreatingChallenge.value = true
        viewModelScope.launch {
            try {
                val questions = aiService.generateAdaptiveChallenge(world, topic, isArabic)
                val res = communityRepo.createLiveChallenge(title, topic, world, hostName, questions)
                if (res.isSuccess) {
                    val id = res.getOrThrow()
                    if (!shareToGroupId.isNullOrBlank()) {
                        communityRepo.sendMessage(
                            isGroup = true,
                            targetId = shareToGroupId,
                            senderName = hostName,
                            senderAvatar = senderAvatar,
                            type = ChatMessageType.CHALLENGE_INVITE,
                            text = if (isArabic) "تحدي مباشر جديد: $title ($topic)" else "New Live Challenge: $title ($topic)",
                            challengeId = id
                        )
                    }
                    firestoreRepo.awardXp(10L)
                    if (autoVoice) {
                        val spoken = if (isArabic) {
                            "تم إطلاق تحدي مباشر جديد بعنوان $title حول $topic! هيا ابدأ المنافسة."
                        } else {
                            "Live challenge $title on $topic is now open! Ready to compete."
                        }
                        _speakRequests.tryEmit(SpeakRequest(spoken, isArabic, "live_chal_new_$id"))
                    }
                    onCreated(id)
                } else {
                    _feedbackMessage.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Failed to create challenge")
                }
            } catch (e: Exception) {
                _feedbackMessage.tryEmit(NovaAiService.mapFriendlyError(e, isArabic))
            } finally {
                _isCreatingChallenge.value = false
            }
        }
    }

    fun submitChallengeScore(
        challengeId: String,
        displayName: String,
        scorePercent: Int,
        answeredCount: Int,
        finished: Boolean,
        isArabic: Boolean,
        autoVoice: Boolean
    ) {
        viewModelScope.launch {
            val res = communityRepo.submitChallengeScore(challengeId, displayName, scorePercent, answeredCount, finished)
            if (res.isSuccess && finished) {
                firestoreRepo.awardXp((scorePercent / 4).coerceAtLeast(10).toLong())
                if (autoVoice) {
                    val spoken = if (isArabic) {
                        "أنهيت التحدي المباشر بنتيجة $scorePercent بالمئة! تابع الترتيب المباشر مع زملائك."
                    } else {
                        "You finished the live challenge with $scorePercent percent! Check the live leaderboard."
                    }
                    _speakRequests.tryEmit(SpeakRequest(spoken, isArabic, "live_chal_done_$challengeId"))
                }
            }
        }
    }

    fun startCall(
        hostName: String,
        senderAvatar: String?,
        isGroup: Boolean,
        targetId: String,
        targetName: String,
        callType: String,
        memberIds: List<String>,
        isArabic: Boolean,
        autoVoice: Boolean,
        onRoomCreated: (roomId: String) -> Unit
    ) {
        viewModelScope.launch {
            val targetType = if (isGroup) "GROUP" else "DIRECT"
            val res = communityRepo.startCallRoom(hostName, targetType, targetId, targetName, callType, memberIds)
            if (res.isSuccess) {
                val roomId = res.getOrThrow()
                val eventText = if (isArabic) {
                    if (callType == "VIDEO") "بدأ مكالمة مرئية مباشرة" else "بدأ مكالمة صوتية مباشرة"
                } else {
                    if (callType == "VIDEO") "Started a live video call" else "Started a live voice call"
                }
                communityRepo.sendMessage(
                    isGroup = isGroup,
                    targetId = targetId,
                    senderName = hostName,
                    senderAvatar = senderAvatar,
                    type = ChatMessageType.CALL_EVENT,
                    text = eventText
                )
                if (autoVoice) {
                    val spoken = if (isArabic) {
                        if (callType == "VIDEO") "جاري بدء مكالمة الفيديو مع $targetName." else "جاري بدء المكالمة الصوتية مع $targetName."
                    } else {
                        if (callType == "VIDEO") "Starting video call with $targetName." else "Starting voice call with $targetName."
                    }
                    _speakRequests.tryEmit(SpeakRequest(spoken, isArabic, "call_start_$roomId"))
                }
                onRoomCreated(roomId)
            } else {
                _feedbackMessage.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Failed to start call")
            }
        }
    }

    fun joinCall(room: LiveCallRoom) {
        viewModelScope.launch {
            communityRepo.joinCallRoom(room)
        }
    }

    fun leaveOrEndCall(room: LiveCallRoom) {
        viewModelScope.launch {
            communityRepo.leaveOrEndCallRoom(room)
        }
    }

    // --- Admin Actions ---
    fun adminAwardXp(targetUserId: String, bonusXp: Long, isArabic: Boolean) {
        if (!isAdmin) return
        viewModelScope.launch {
            val res = communityRepo.adminAwardXpToUser(targetUserId, bonusXp)
            _feedbackMessage.tryEmit(
                if (res.isSuccess) {
                    if (isArabic) "تم منح +$bonusXp XP بنجاح" else "Awarded +$bonusXp XP"
                } else {
                    res.exceptionOrNull()?.localizedMessage ?: "Failed to award XP"
                }
            )
        }
    }

    fun adminSaveAnnouncement(messageAr: String, messageEn: String, active: Boolean, isArabic: Boolean) {
        if (!isAdmin) return
        viewModelScope.launch {
            val res = communityRepo.adminPublishAnnouncement(messageAr, messageEn, active)
            _feedbackMessage.tryEmit(
                if (res.isSuccess) {
                    if (isArabic) "تم تحديث إعلان المنصة لجميع المتعلمين" else "Platform announcement updated!"
                } else {
                    res.exceptionOrNull()?.localizedMessage ?: "Failed to update announcement"
                }
            )
        }
    }

    fun adminDeletePost(postId: String, isArabic: Boolean) {
        if (!isAdmin) return
        viewModelScope.launch {
            val res = firestoreRepo.deleteCommunityPost(postId)
            _feedbackMessage.tryEmit(
                if (res.isSuccess) (if (isArabic) "تم حذف المنشور" else "Post deleted")
                else res.exceptionOrNull()?.localizedMessage ?: "Delete failed"
            )
        }
    }

    fun adminDeleteGroup(groupId: String, isArabic: Boolean) {
        if (!isAdmin) return
        viewModelScope.launch {
            val res = communityRepo.adminDeleteGroup(groupId)
            _feedbackMessage.tryEmit(
                if (res.isSuccess) (if (isArabic) "تم حذف المجموعة" else "Group deleted")
                else res.exceptionOrNull()?.localizedMessage ?: "Delete failed"
            )
        }
    }

    fun adminDeleteChallenge(challengeId: String, isArabic: Boolean) {
        if (!isAdmin) return
        viewModelScope.launch {
            val res = communityRepo.adminDeleteChallenge(challengeId)
            _feedbackMessage.tryEmit(
                if (res.isSuccess) (if (isArabic) "تم حذف التحدي المباشر" else "Challenge deleted")
                else res.exceptionOrNull()?.localizedMessage ?: "Delete failed"
            )
        }
    }

    fun adminUpsertCurriculum(
        module: CurriculumModule,
        isArabic: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        if (!isAdmin) return
        viewModelScope.launch {
            val res = communityRepo.adminUpsertCurriculum(module)
            if (res.isSuccess) {
                _feedbackMessage.tryEmit(
                    if (isArabic) "تم حفظ المنهج والكتاب الدراسي بنجاح" else "Curriculum module saved!"
                )
                onSuccess()
            } else {
                _feedbackMessage.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Failed to save curriculum")
            }
        }
    }

    fun adminDeleteCurriculum(curriculumId: String, isArabic: Boolean) {
        if (!isAdmin) return
        viewModelScope.launch {
            val res = communityRepo.adminDeleteCurriculum(curriculumId)
            _feedbackMessage.tryEmit(
                if (res.isSuccess) (if (isArabic) "تم حذف وحدة المنهج" else "Curriculum removed")
                else res.exceptionOrNull()?.localizedMessage ?: "Delete failed"
            )
        }
    }

    fun adminSeedStarterCurricula(isArabic: Boolean) {
        if (!isAdmin) return
        viewModelScope.launch {
            val res = communityRepo.adminSeedStarterCurricula()
            _feedbackMessage.tryEmit(
                if (res.isSuccess) {
                    val count = res.getOrDefault(0)
                    if (isArabic) "تمت إضافة $count مناهج جاهزة للمدارس والجامعات!" else "Seeded $count School & University curricula!"
                } else {
                    res.exceptionOrNull()?.localizedMessage ?: "Seed failed"
                }
            )
        }
    }

    fun adminRunAiHealthCheck(context: Context, isArabic: Boolean) {
        if (!isAdmin) return
        _aiHealthState.value = UiState.Loading
        viewModelScope.launch {
            val report = studyAiService.pingAiHealth(context.applicationContext, isArabic)
            _aiHealthState.value = UiState.Success(report)
        }
    }

    fun adminImportCurriculumDocument(
        context: Context,
        uri: Uri,
        world: NovaWorld,
        subjectHint: String,
        isArabic: Boolean,
        onExtracted: (suggestedUnit: String, syllabusText: String) -> Unit
    ) {
        if (!isAdmin || _isImportingBook.value) return
        _isImportingBook.value = true
        viewModelScope.launch {
            try {
                val doc = DocumentExtractorHelper.extractFromUri(context.applicationContext, uri)
                val (unitTitle, syllabus) = studyAiService.parseImportedBookText(
                    rawText = doc.rawText,
                    pageBitmaps = doc.pageBitmaps,
                    world = world,
                    subjectHint = subjectHint.ifBlank { doc.fileName },
                    isArabic = isArabic
                )
                doc.pageBitmaps.forEach { if (!it.isRecycled) it.recycle() }
                onExtracted(unitTitle, syllabus)
                _feedbackMessage.tryEmit(
                    if (isArabic) "تم استخراج المنهج من ${doc.fileName} بنجاح!"
                    else "Extracted syllabus from ${doc.fileName}!"
                )
            } catch (e: Exception) {
                _feedbackMessage.tryEmit(NovaAiService.mapFriendlyError(e, isArabic))
            } finally {
                _isImportingBook.value = false
            }
        }
    }
}
