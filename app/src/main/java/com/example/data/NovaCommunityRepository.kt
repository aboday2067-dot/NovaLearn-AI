package com.example.data

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.model.AppAnnouncement
import com.example.model.ChallengeParticipant
import com.example.model.ChallengeQuestion
import com.example.model.ChatMessageType
import com.example.model.CurriculumModule
import com.example.model.DirectChatThread
import com.example.model.LearnerDirectoryItem
import com.example.model.LiveCallRoom
import com.example.model.LiveChallengeRoom
import com.example.model.NovaWorld
import com.example.model.StarterCurricula
import com.example.model.StudyGroup
import com.example.model.UserProfile
import com.example.model.WhatsAppMessage
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class NovaCommunityRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun currentFirebaseUidOrNull(): String? = auth.currentUser?.uid

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Cloud community sync requires a linked Firebase session.")
    }

    private fun <T> Flow<T>.guardErrors(
        operationType: OperationType,
        path: String,
        expectedUid: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val ex = firestoreError ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(ex, operationType, path)
        }
        throw error
    }

    fun observeUserDirectory(expectedUid: String): Flow<List<LearnerDirectoryItem>> = flow {
        val uid = currentFirebaseUidOrNull()
        if (uid == null) {
            emit(emptyList())
            return@flow
        }
        check(uid == expectedUid)
        emitAll(
            db.collection("user_directory")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        LearnerDirectoryItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.xpPoints }
                }
                .guardErrors(OperationType.LIST, "user_directory", uid)
        )
    }

    fun observeStudyGroups(expectedUid: String): Flow<List<StudyGroup>> = flow {
        val uid = currentFirebaseUidOrNull()
        if (uid == null) {
            emit(emptyList())
            return@flow
        }
        check(uid == expectedUid)
        val publicFlow = db.collection("study_groups")
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snap ->
                snap.toObjects(StudyGroup::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
        val memberFlow = db.collection("study_groups")
            .whereArrayContains("memberIds", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(StudyGroup::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
        emitAll(
            combine(publicFlow, memberFlow) { pub, mem ->
                (pub + mem)
                    .distinctBy { it.id }
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }.guardErrors(OperationType.LIST, "study_groups", uid)
        )
    }

    fun observeDirectChats(expectedUid: String): Flow<List<DirectChatThread>> = flow {
        val uid = currentFirebaseUidOrNull()
        if (uid == null) {
            emit(emptyList())
            return@flow
        }
        check(uid == expectedUid)
        emitAll(
            db.collection("direct_chats")
                .whereArrayContains("participantIds", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DirectChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .guardErrors(OperationType.LIST, "direct_chats", uid)
        )
    }

    fun observeMessages(isGroup: Boolean, targetId: String, expectedUid: String): Flow<List<WhatsAppMessage>> = flow {
        val uid = currentFirebaseUidOrNull()
        if (uid == null) {
            emit(emptyList())
            return@flow
        }
        check(uid == expectedUid)
        val rootCol = if (isGroup) "study_groups" else "direct_chats"
        val path = "$rootCol/$targetId/messages"
        emitAll(
            db.collection(rootCol).document(targetId).collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WhatsAppMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .guardErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeLiveChallenges(expectedUid: String): Flow<List<LiveChallengeRoom>> = flow {
        val uid = currentFirebaseUidOrNull()
        if (uid == null) {
            emit(emptyList())
            return@flow
        }
        check(uid == expectedUid)
        emitAll(
            db.collection("live_challenges")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LiveChallengeRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .guardErrors(OperationType.LIST, "live_challenges", uid)
        )
    }

    fun observeChallengeParticipants(challengeId: String, expectedUid: String): Flow<List<ChallengeParticipant>> = flow {
        val uid = currentFirebaseUidOrNull()
        if (uid == null) {
            emit(emptyList())
            return@flow
        }
        check(uid == expectedUid)
        emitAll(
            db.collection("live_challenges").document(challengeId).collection("participants")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChallengeParticipant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.score }
                }
                .guardErrors(OperationType.LIST, "live_challenges/$challengeId/participants", uid)
        )
    }

    fun observeCallRooms(expectedUid: String): Flow<List<LiveCallRoom>> = flow {
        val uid = currentFirebaseUidOrNull()
        if (uid == null) {
            emit(emptyList())
            return@flow
        }
        check(uid == expectedUid)
        emitAll(
            db.collection("call_rooms")
                .whereArrayContains("memberIds", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LiveCallRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .guardErrors(OperationType.LIST, "call_rooms", uid)
        )
    }

    fun observeAnnouncement(expectedUid: String): Flow<AppAnnouncement?> = flow {
        val uid = currentFirebaseUidOrNull()
        if (uid == null) {
            emit(null)
            return@flow
        }
        check(uid == expectedUid)
        emitAll(
            db.collection("app_config").document("announcement")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(AppAnnouncement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fs = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fs == null && error is CancellationException) throw error
                    emit(null)
                }
        )
    }

    suspend fun createStudyGroup(
        name: String,
        description: String,
        world: NovaWorld,
        isPublic: Boolean,
        creatorName: String,
        initialMembers: List<String>
    ): Result<String> {
        var path = "study_groups"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("study_groups").document()
            path = docRef.path
            val members = (listOf(uid) + initialMembers).distinct().take(50)
            val payload = mapOf(
                "name" to name.trim().take(80).ifEmpty { "Study Group" },
                "description" to description.trim().take(300).ifEmpty { null },
                "world" to world.name,
                "visibility" to if (isPublic) "PUBLIC" else "PRIVATE",
                "createdBy" to uid,
                "memberIds" to members,
                "lastMessageText" to "Group created",
                "lastSenderName" to creatorName.trim().take(80).ifEmpty { "Nova Learner" },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinStudyGroup(group: StudyGroup): Result<Unit> {
        val path = "study_groups/${group.id}"
        return try {
            val uid = requireUserId()
            if (uid in group.memberIds) return Result.success(Unit)
            val updatedMembers = (group.memberIds + uid).distinct().take(50)
            db.collection("study_groups").document(group.id).update(
                mapOf(
                    "memberIds" to updatedMembers,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun openOrCreateDirectChat(
        myName: String,
        peer: LearnerDirectoryItem
    ): Result<DirectChatThread> {
        var path = "direct_chats"
        return try {
            val uid = requireUserId()
            val sorted = listOf(uid, peer.userId).sorted()
            val chatId = "${sorted[0]}_${sorted[1]}"
            val docRef = db.collection("direct_chats").document(chatId)
            path = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val namesMap = mapOf(
                    uid to myName.trim().take(80).ifEmpty { "Learner" },
                    peer.userId to peer.displayName.trim().take(80).ifEmpty { "Peer" }
                )
                docRef.set(
                    mapOf(
                        "participantIds" to sorted,
                        "participantNames" to namesMap,
                        "lastMessageText" to "",
                        "lastSenderId" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val fresh = docRef.get().await().toObject(DirectChatThread::class.java)
                ?: DirectChatThread(id = chatId, participantIds = sorted)
            Result.success(fresh)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        isGroup: Boolean,
        targetId: String,
        senderName: String,
        senderAvatar: String?,
        type: ChatMessageType,
        text: String,
        durationSec: Int = 0,
        audioBase64: String? = null,
        imageBase64: String? = null,
        replyToMessageId: String? = null,
        replyToSenderName: String? = null,
        replyToPreview: String? = null,
        aiMentorReply: Boolean = false,
        challengeId: String? = null
    ): Result<Unit> {
        val rootCol = if (isGroup) "study_groups" else "direct_chats"
        var path = "$rootCol/$targetId/messages"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(2000).ifEmpty {
                if (type == ChatMessageType.IMAGE) "Photo" else "Message"
            }
            val msgRef = db.collection(rootCol).document(targetId).collection("messages").document()
            path = msgRef.path
            val payload = mapOf(
                "senderId" to uid,
                "senderName" to senderName.trim().take(80).ifEmpty { "Learner" },
                "senderAvatar" to senderAvatar?.takeIf { it.length <= 140_000 },
                "messageType" to type.name,
                "text" to cleanText,
                "durationSec" to durationSec.coerceIn(0, 600).toLong(),
                "audioBase64" to audioBase64?.takeIf { it.length <= 350_000 },
                "imageBase64" to imageBase64?.takeIf { it.length <= 140_000 },
                "replyToMessageId" to replyToMessageId?.trim()?.takeIf { it.isNotEmpty() }?.take(128),
                "replyToSenderName" to replyToSenderName?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
                "replyToPreview" to replyToPreview?.trim()?.takeIf { it.isNotEmpty() }?.take(160),
                "aiMentorReply" to aiMentorReply,
                "challengeId" to challengeId?.take(128),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            msgRef.set(payload).await()

            val preview = cleanText.take(280)
            val parentUpdate = if (isGroup) {
                mapOf(
                    "lastMessageText" to preview,
                    "lastSenderName" to senderName.trim().take(80).ifEmpty { "Learner" },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "lastMessageText" to preview,
                    "lastSenderId" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            db.collection(rootCol).document(targetId).update(parentUpdate).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createLiveChallenge(
        title: String,
        topic: String,
        world: NovaWorld,
        hostName: String,
        questions: List<ChallengeQuestion>
    ): Result<String> {
        var path = "live_challenges"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("live_challenges").document()
            path = docRef.path
            val arr = JSONArray()
            questions.forEach { q ->
                arr.put(
                    JSONObject().apply {
                        put("question", q.question)
                        put("options", JSONArray(q.options))
                        put("correctIndex", q.correctIndex)
                        put("explanation", q.explanation)
                    }
                )
            }
            docRef.set(
                mapOf(
                    "title" to title.trim().take(140).ifEmpty { topic.take(140) },
                    "topic" to topic.trim().take(140).ifEmpty { "Live Challenge" },
                    "world" to world.name,
                    "hostId" to uid,
                    "hostName" to hostName.trim().take(80).ifEmpty { "Host" },
                    "status" to "LIVE",
                    "questionCount" to questions.size.coerceIn(1, 10).toLong(),
                    "questionsJson" to arr.toString().take(20000),
                    "visibility" to "PUBLIC",
                    "participantCount" to 1L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitChallengeScore(
        challengeId: String,
        displayName: String,
        scorePercent: Int,
        answeredCount: Int,
        finished: Boolean
    ): Result<Unit> {
        var path = "live_challenges/$challengeId/participants"
        return try {
            val uid = requireUserId()
            val partRef = db.collection("live_challenges").document(challengeId)
                .collection("participants").document(uid)
            path = partRef.path
            val existed = partRef.get().await().exists()
            partRef.set(
                mapOf(
                    "userId" to uid,
                    "displayName" to displayName.trim().take(80).ifEmpty { "Learner" },
                    "score" to scorePercent.coerceIn(0, 100).toLong(),
                    "answeredCount" to answeredCount.coerceIn(0, 10).toLong(),
                    "finished" to finished,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (!existed) {
                db.collection("live_challenges").document(challengeId).update(
                    mapOf(
                        "participantCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun startCallRoom(
        hostName: String,
        targetType: String,
        targetId: String,
        targetName: String,
        callType: String,
        memberIds: List<String>
    ): Result<String> {
        var path = "call_rooms"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("call_rooms").document()
            path = docRef.path
            val cleanMembers = (listOf(uid) + memberIds).distinct().take(50)
            docRef.set(
                mapOf(
                    "hostId" to uid,
                    "hostName" to hostName.trim().take(80).ifEmpty { "Host" },
                    "targetType" to if (targetType == "DIRECT") "DIRECT" else "GROUP",
                    "targetId" to targetId.take(128),
                    "targetName" to targetName.trim().take(100).ifEmpty { "Call" },
                    "callType" to if (callType == "AUDIO") "AUDIO" else "VIDEO",
                    "status" to "RINGING",
                    "memberIds" to cleanMembers,
                    "activeUids" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinCallRoom(room: LiveCallRoom): Result<Unit> {
        val path = "call_rooms/${room.id}"
        return try {
            val uid = requireUserId()
            val updated = (room.activeUids + uid).distinct().take(50)
            db.collection("call_rooms").document(room.id).update(
                mapOf(
                    "status" to "ACTIVE",
                    "activeUids" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveOrEndCallRoom(room: LiveCallRoom): Result<Unit> {
        val path = "call_rooms/${room.id}"
        return try {
            val uid = requireUserId()
            val remaining = room.activeUids.filterNot { it == uid }
            val nextStatus = if (remaining.isEmpty() || room.hostId == uid) "ENDED" else "ACTIVE"
            db.collection("call_rooms").document(room.id).update(
                mapOf(
                    "status" to nextStatus,
                    "activeUids" to remaining,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Admin-Only Endpoints (enforced server-side by firestore.rules via trusted claims) ---
    fun adminObserveAllUsers(expectedUid: String): Flow<List<UserProfile>> = flow {
        val uid = currentFirebaseUidOrNull()
        if (uid == null) {
            emit(emptyList())
            return@flow
        }
        check(uid == expectedUid)
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.xpPoints }
                }
                .guardErrors(OperationType.LIST, "users", uid)
        )
    }

    suspend fun adminAwardXpToUser(targetUserId: String, bonusXp: Long): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "xpPoints" to FieldValue.increment(bonusXp.coerceIn(1L, 5000L)),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminPublishAnnouncement(messageAr: String, messageEn: String, active: Boolean): Result<Unit> {
        val path = "app_config/announcement"
        return try {
            val uid = requireUserId()
            val actor = auth.currentUser?.email ?: uid
            db.collection("app_config").document("announcement").set(
                mapOf(
                    "messageAr" to messageAr.trim().take(300),
                    "messageEn" to messageEn.trim().take(300),
                    "active" to active,
                    "updatedBy" to actor,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteGroup(groupId: String): Result<Unit> = deleteDoc("study_groups", groupId)
    suspend fun adminDeleteChallenge(challengeId: String): Result<Unit> = deleteDoc("live_challenges", challengeId)
    suspend fun adminDeleteCurriculum(curriculumId: String): Result<Unit> = deleteDoc("curricula", curriculumId)

    suspend fun adminUpsertCurriculum(module: CurriculumModule): Result<String> {
        var path = "curricula"
        return try {
            val uid = requireUserId()
            val actor = auth.currentUser?.email ?: uid
            val col = db.collection("curricula")
            val isNew = module.id.isBlank()
            val docRef = if (isNew) col.document() else col.document(module.id)
            path = docRef.path
            val cleanWorld = NovaWorld.fromRaw(module.world).name
            val cleanYear = module.academicYear.trim().take(60).ifEmpty { "2025-2026" }
            val cleanGrade = module.gradeOrLevel.trim().take(100)
            val cleanSubject = module.subjectName.trim().take(100)
            val cleanBook = module.textbookTitle.trim().take(160)
            val cleanUnit = module.unitOrChapter.trim().take(160)
            val cleanSyllabus = module.syllabusContent.trim().take(6000)
            require(
                cleanGrade.isNotEmpty() &&
                    cleanSubject.isNotEmpty() &&
                    cleanBook.isNotEmpty() &&
                    cleanUnit.isNotEmpty() &&
                    cleanSyllabus.isNotEmpty()
            ) { "All curriculum fields (grade/semester, subject, textbook, unit, syllabus) are required." }

            if (isNew || !docRef.get().await().exists()) {
                docRef.set(
                    mapOf(
                        "world" to cleanWorld,
                        "academicYear" to cleanYear,
                        "gradeOrLevel" to cleanGrade,
                        "subjectName" to cleanSubject,
                        "textbookTitle" to cleanBook,
                        "unitOrChapter" to cleanUnit,
                        "syllabusContent" to cleanSyllabus,
                        "orderIndex" to module.orderIndex.coerceIn(1L, 200L),
                        "strictScope" to module.strictScope,
                        "visibility" to "PUBLIC",
                        "createdBy" to actor,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "world" to cleanWorld,
                        "academicYear" to cleanYear,
                        "gradeOrLevel" to cleanGrade,
                        "subjectName" to cleanSubject,
                        "textbookTitle" to cleanBook,
                        "unitOrChapter" to cleanUnit,
                        "syllabusContent" to cleanSyllabus,
                        "orderIndex" to module.orderIndex.coerceIn(1L, 200L),
                        "strictScope" to module.strictScope,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSeedStarterCurricula(): Result<Int> {
        return try {
            val uid = requireUserId()
            val actor = auth.currentUser?.email ?: uid
            val starters = StarterCurricula.sampleModules(actor)
            var count = 0
            starters.forEach { mod ->
                val res = adminUpsertCurriculum(mod)
                if (res.isSuccess) count++
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun deleteDoc(collection: String, id: String): Result<Unit> {
        val path = "$collection/$id"
        return try {
            requireUserId()
            db.collection(collection).document(id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
