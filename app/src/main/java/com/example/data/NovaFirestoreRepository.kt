package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.PendingRegistrationData
import com.example.core.handleFirestoreError
import com.example.model.AppAnnouncement
import com.example.model.CommunityPost
import com.example.model.CurriculumModule
import com.example.model.LessonProgress
import com.example.model.NovaNote
import com.example.model.NovaRole
import com.example.model.NovaWorld
import com.example.model.PracticeRecord
import com.example.model.UserProfile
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
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class NovaFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T> Flow<T>.guardFirestoreErrors(
        operationType: OperationType,
        path: String,
        expectedUid: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user profile observation." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .guardFirestoreErrors(OperationType.GET, path, uid)
        )
    }

    fun observeLessonProgress(userId: String): Flow<List<LessonProgress>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user progress observation." }
        val path = "users/$uid/lesson_progress"
        emitAll(
            db.collection("users").document(uid).collection("lesson_progress")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        LessonProgress::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .guardFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observePracticeRecords(userId: String): Flow<List<PracticeRecord>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user practice observation." }
        val path = "users/$uid/practice_records"
        emitAll(
            db.collection("users").document(uid).collection("practice_records")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        PracticeRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .guardFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeNovaNotes(userId: String): Flow<List<NovaNote>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user notes observation." }
        val path = "users/$uid/nova_notes"
        emitAll(
            db.collection("users").document(uid).collection("nova_notes")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        NovaNote::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .guardFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeCommunityPosts(expectedUid: String): Flow<List<CommunityPost>> = flow {
        val uid = requireUserId()
        check(uid == expectedUid) { "Session UID mismatch." }
        val path = "community_posts"
        emitAll(
            db.collection("community_posts")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CommunityPost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .guardFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeCurricula(expectedUid: String): Flow<List<CurriculumModule>> = flow {
        val uid = requireUserId()
        check(uid == expectedUid) { "Session UID mismatch." }
        val path = "curricula"
        emitAll(
            db.collection("curricula")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CurriculumModule::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<CurriculumModule> { it.world }
                            .thenBy { it.academicYear }
                            .thenBy { it.gradeOrLevel }
                            .thenBy { it.subjectName }
                            .thenBy { it.orderIndex }
                    )
                }
                .guardFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    suspend fun ensureUserProfile(
        defaultDisplayName: String,
        preferredLanguage: String,
        themeMode: String,
        novaLiteMode: Boolean,
        registration: PendingRegistrationData? = null
    ): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val snap = docRef.get().await()
            val chosenName = registration?.displayName?.trim()?.takeIf { it.isNotEmpty() }
                ?: defaultDisplayName.trim().ifBlank { "Nova Learner" }
            val cleanName = chosenName.take(80)
            val chosenWorld = registration?.educationLevel ?: NovaWorld.SCHOOL
            val resolvedEmail = registration?.email?.trim()?.lowercase()?.take(160)
                ?: auth.currentUser?.email?.trim()?.lowercase()?.take(160)

            if (!snap.exists()) {
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "educationLevel" to chosenWorld.name,
                    "preferredWorld" to chosenWorld.name,
                    "preferredLanguage" to if (preferredLanguage == "ar") "ar" else "en",
                    "themeMode" to if (themeMode in listOf("light", "dark")) themeMode else "system",
                    "novaLiteMode" to novaLiteMode,
                    "accountEmail" to resolvedEmail,
                    "passwordSalt" to registration?.passwordSalt?.take(64),
                    "passwordHash" to registration?.passwordHash?.take(128),
                    "xpPoints" to 25L,
                    "streakDays" to 1L,
                    "interests" to emptyList<String>(),
                    "learningGoals" to emptyList<String>(),
                    "preferredSubjects" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
                syncDirectorySnapshot(
                    uid = uid,
                    displayName = cleanName,
                    avatarBase64 = null,
                    preferredWorld = chosenWorld.name,
                    xpPoints = 25L
                )
            } else {
                val existing = snap.toObject(UserProfile::class.java)
                if (registration != null) {
                    val regUpdates = mutableMapOf<String, Any?>(
                        "displayName" to cleanName,
                        "educationLevel" to chosenWorld.name,
                        "preferredWorld" to chosenWorld.name,
                        "accountEmail" to resolvedEmail,
                        "passwordSalt" to registration.passwordSalt.take(64),
                        "passwordHash" to registration.passwordHash.take(128),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                    docRef.update(regUpdates).await()
                    syncDirectorySnapshot(
                        uid = uid,
                        displayName = cleanName,
                        avatarBase64 = existing?.avatarBase64,
                        preferredWorld = chosenWorld.name,
                        xpPoints = existing?.xpPoints?.coerceAtLeast(0L) ?: 25L
                    )
                } else if (existing != null) {
                    if (existing.accountEmail.isNullOrBlank() && !resolvedEmail.isNullOrBlank()) {
                        docRef.update(
                            mapOf(
                                "accountEmail" to resolvedEmail,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                    syncDirectorySnapshot(
                        uid = uid,
                        displayName = existing.displayName.ifBlank { defaultDisplayName }.take(80),
                        avatarBase64 = existing.avatarBase64,
                        preferredWorld = NovaWorld.fromRaw(existing.preferredWorld).name,
                        xpPoints = existing.xpPoints.coerceAtLeast(0L)
                    )
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePasswordCredentials(
        accountEmail: String?,
        passwordSalt: String,
        passwordHash: String
    ): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            require(passwordSalt.isNotBlank() && passwordHash.isNotBlank()) { "Invalid password digest." }
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val updates = mutableMapOf<String, Any>(
                "passwordSalt" to passwordSalt.take(64),
                "passwordHash" to passwordHash.take(128),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!accountEmail.isNullOrBlank()) {
                updates["accountEmail"] = accountEmail.trim().lowercase().take(160)
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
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
        novaLiteMode: Boolean
    ): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(80)
            require(cleanName.isNotEmpty()) { "Display name cannot be empty." }
            if (avatarBase64 != null) {
                require(avatarBase64.length <= 140_000) { "Avatar payload exceeds safe cloud size." }
            }
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val payload = mutableMapOf<String, Any?>(
                "displayName" to cleanName,
                "avatarBase64" to avatarBase64,
                "bio" to bio?.trim()?.take(400)?.ifEmpty { null },
                "birthDate" to birthDate?.trim()?.take(20)?.ifEmpty { null },
                "country" to country?.trim()?.take(80)?.ifEmpty { null },
                "city" to city?.trim()?.take(80)?.ifEmpty { null },
                "educationLevel" to educationLevel.name,
                "institution" to institution?.trim()?.take(120)?.ifEmpty { null },
                "department" to department?.trim()?.take(120)?.ifEmpty { null },
                "interests" to interests.map { it.trim().take(40) }.filter { it.isNotEmpty() }.take(10),
                "learningGoals" to learningGoals.map { it.trim().take(80) }.filter { it.isNotEmpty() }.take(10),
                "preferredSubjects" to preferredSubjects.map { it.trim().take(40) }.filter { it.isNotEmpty() }.take(10),
                "preferredWorld" to preferredWorld.name,
                "preferredLanguage" to if (preferredLanguage == "ar") "ar" else "en",
                "themeMode" to if (themeMode in listOf("light", "dark")) themeMode else "system",
                "novaLiteMode" to novaLiteMode,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            // Keep null avatarBase64 explicit only if clearing existing avatar; rules allow null!
            docRef.update(payload).await()
            val latest = docRef.get().await().toObject(UserProfile::class.java)
            syncDirectorySnapshot(
                uid = uid,
                displayName = cleanName,
                avatarBase64 = avatarBase64,
                preferredWorld = preferredWorld.name,
                xpPoints = latest?.xpPoints?.coerceAtLeast(0L) ?: 0L
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateAvatarOnly(avatarBase64: String?): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            if (avatarBase64 != null) {
                require(avatarBase64.length <= 140_000) { "Avatar payload exceeds 140KB limit." }
            }
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "avatarBase64" to avatarBase64,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val latest = docRef.get().await().toObject(UserProfile::class.java)
            if (latest != null) {
                syncDirectorySnapshot(
                    uid = uid,
                    displayName = latest.displayName.ifBlank { "Nova Learner" }.take(80),
                    avatarBase64 = avatarBase64,
                    preferredWorld = NovaWorld.fromRaw(latest.preferredWorld).name,
                    xpPoints = latest.xpPoints.coerceAtLeast(0L)
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePreferencesOnly(
        preferredLanguage: String? = null,
        themeMode: String? = null,
        novaLiteMode: Boolean? = null,
        preferredWorld: NovaWorld? = null
    ): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            if (preferredLanguage != null) updates["preferredLanguage"] = if (preferredLanguage == "ar") "ar" else "en"
            if (themeMode != null) updates["themeMode"] = if (themeMode in listOf("light", "dark")) themeMode else "system"
            if (novaLiteMode != null) updates["novaLiteMode"] = novaLiteMode
            if (preferredWorld != null) updates["preferredWorld"] = preferredWorld.name
            docRef.update(updates).await()
            if (preferredWorld != null) {
                val latest = docRef.get().await().toObject(UserProfile::class.java)
                if (latest != null) {
                    syncDirectorySnapshot(
                        uid = uid,
                        displayName = latest.displayName.ifBlank { "Nova Learner" }.take(80),
                        avatarBase64 = latest.avatarBase64,
                        preferredWorld = preferredWorld.name,
                        xpPoints = latest.xpPoints.coerceAtLeast(0L)
                    )
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateAcademicSelection(
        preferredWorld: NovaWorld,
        academicYear: String?,
        gradeOrLevel: String?,
        subjectName: String?
    ): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val updates = mutableMapOf<String, Any?>(
                "preferredWorld" to preferredWorld.name,
                "selectedAcademicYear" to academicYear?.trim()?.take(60)?.ifEmpty { null },
                "selectedGradeOrLevel" to gradeOrLevel?.trim()?.take(100)?.ifEmpty { null },
                "selectedSubject" to subjectName?.trim()?.take(100)?.ifEmpty { null },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            val latest = docRef.get().await().toObject(UserProfile::class.java)
            if (latest != null) {
                syncDirectorySnapshot(
                    uid = uid,
                    displayName = latest.displayName.ifBlank { "Nova Learner" }.take(80),
                    avatarBase64 = latest.avatarBase64,
                    preferredWorld = preferredWorld.name,
                    xpPoints = latest.xpPoints.coerceAtLeast(0L)
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertLessonProgress(
        lessonId: String,
        world: NovaWorld,
        title: String,
        completed: Boolean,
        bookmarked: Boolean,
        masteryScore: Int,
        notes: String?
    ): Result<Unit> {
        var docPath = "users/unknown/lesson_progress/$lessonId"
        return try {
            val uid = requireUserId()
            require(lessonId.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) { "Invalid lessonId." }
            val docRef = db.collection("users").document(uid)
                .collection("lesson_progress").document(lessonId)
            docPath = docRef.path
            val snap = docRef.get().await()
            val boundedScore = masteryScore.coerceIn(0, 100).toLong()
            val cleanTitle = title.trim().take(160).ifEmpty { "Lesson" }
            val cleanNotes = notes?.trim()?.take(1000)?.ifEmpty { null }
            if (!snap.exists()) {
                val payload = mapOf(
                    "lessonId" to lessonId,
                    "world" to world.name,
                    "title" to cleanTitle,
                    "completed" to completed,
                    "bookmarked" to bookmarked,
                    "masteryScore" to boundedScore,
                    "notes" to cleanNotes,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val payload = mutableMapOf<String, Any?>(
                    "world" to world.name,
                    "title" to cleanTitle,
                    "completed" to completed,
                    "bookmarked" to bookmarked,
                    "masteryScore" to boundedScore,
                    "notes" to cleanNotes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun savePracticeRecord(
        world: NovaWorld,
        labType: String,
        title: String,
        summary: String,
        score: Int
    ): Result<Unit> {
        var docPath = "users/unknown/practice_records"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("practice_records").document()
            docPath = docRef.path
            val payload = mapOf(
                "world" to world.name,
                "labType" to labType,
                "title" to title.trim().take(160).ifEmpty { "Practice Record" },
                "summary" to summary.trim().take(1500).ifEmpty { "Completed practice session." },
                "score" to score.coerceIn(0, 100).toLong(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            awardXp(15L)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveNovaNote(
        role: NovaRole,
        world: NovaWorld,
        topic: String,
        content: String
    ): Result<Unit> {
        var docPath = "users/unknown/nova_notes"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("nova_notes").document()
            docPath = docRef.path
            val payload = mapOf(
                "role" to role.name,
                "world" to world.name,
                "topic" to topic.trim().take(160).ifEmpty { "Nova Explanation" },
                "content" to content.trim().take(4000).ifEmpty { "Saved insight." },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteNovaNote(noteId: String): Result<Unit> {
        var docPath = "users/unknown/nova_notes/$noteId"
        return try {
            val uid = requireUserId()
            require(noteId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("nova_notes").document(noteId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createCommunityPost(
        authorName: String,
        world: NovaWorld,
        title: String,
        body: String
    ): Result<Unit> {
        var docPath = "community_posts"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(140)
            val cleanBody = body.trim().take(1500)
            require(cleanTitle.isNotEmpty() && cleanBody.isNotEmpty()) { "Title and content are required." }
            val docRef = db.collection("community_posts").document()
            docPath = docRef.path
            val payload = mapOf(
                "authorId" to uid,
                "authorName" to authorName.trim().take(80).ifEmpty { "Nova Learner" },
                "world" to world.name,
                "title" to cleanTitle,
                "body" to cleanBody,
                "visibility" to "PUBLIC",
                "likesCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            awardXp(10L)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun likeCommunityPost(postId: String, currentLikes: Long): Result<Unit> {
        var docPath = "community_posts/$postId"
        return try {
            requireUserId()
            require(postId.isNotBlank())
            val docRef = db.collection("community_posts").document(postId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "likesCount" to (currentLikes + 1L).coerceAtMost(1_000_000L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCommunityPost(postId: String): Result<Unit> {
        var docPath = "community_posts/$postId"
        return try {
            requireUserId()
            require(postId.isNotBlank())
            val docRef = db.collection("community_posts").document(postId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun awardXp(points: Long): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "xpPoints" to FieldValue.increment(points.coerceIn(1L, 500L)),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val latest = docRef.get().await().toObject(UserProfile::class.java)
            if (latest != null) {
                syncDirectorySnapshot(
                    uid = uid,
                    displayName = latest.displayName.ifBlank { "Nova Learner" }.take(80),
                    avatarBase64 = latest.avatarBase64,
                    preferredWorld = NovaWorld.fromRaw(latest.preferredWorld).name,
                    xpPoints = latest.xpPoints.coerceAtLeast(0L)
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun syncDirectorySnapshot(
        uid: String,
        displayName: String,
        avatarBase64: String?,
        preferredWorld: String,
        xpPoints: Long
    ) {
        try {
            val dirPayload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "displayName" to displayName.trim().ifBlank { "Nova Learner" }.take(80),
                "avatarBase64" to avatarBase64?.takeIf { it.length <= 140_000 },
                "preferredWorld" to preferredWorld,
                "xpPoints" to xpPoints.coerceIn(0L, 10_000_000L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("user_directory").document(uid).set(dirPayload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-blocking peer directory sync
        }
    }
}
