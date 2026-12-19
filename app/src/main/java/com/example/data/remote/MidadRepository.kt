package com.example.data.remote

import com.example.data.local.LocalBookShelfEntity
import com.example.data.local.LocalChapterEntity
import com.example.data.local.LocalCharacterNodeEntity
import com.example.data.local.LocalDownloadedWorkEntity
import com.example.data.local.LocalLiveReminderEntity
import com.example.data.local.LocalNotificationEntity
import com.example.data.local.LocalNovelEntity
import com.example.data.local.LocalReaderNoteEntity
import com.example.data.local.LocalReadingProgressEntity
import com.example.data.local.LocalWriterIdeaEntity
import com.example.data.local.MidadDao
import com.example.data.model.Chapter
import com.example.data.model.CharacterNode
import com.example.data.model.CommunityMessage
import com.example.data.model.DirectMessage
import com.example.data.model.DownloadedWorkState
import com.example.data.model.LeaderboardEntry
import com.example.data.model.LiveChatMessage
import com.example.data.model.LiveTunerSession
import com.example.data.model.NotificationItem
import com.example.data.model.Novel
import com.example.data.model.ReaderNote
import com.example.data.model.ShelfEntry
import com.example.data.model.UserProfile
import com.example.data.model.WorkReview
import com.example.data.model.WriterIdea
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class MidadRepository(
    private val db: FirebaseFirestore,
    private val dao: MidadDao,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("يرجى تسجيل الدخول للمزامنة السحابية.")
    }

    private fun newValidId(prefix: String): String {
        val raw = UUID.randomUUID().toString().replace("-", "").take(16)
        return "${prefix}_$raw"
    }

    private fun isGuestSession(userId: String? = null): Boolean {
        return auth.currentUser == null || userId == "guest_local"
    }

    suspend fun clearLegacySampleSeedData() {
        dao.purgeCuratedChapters()
        dao.purgeCuratedNovels()
    }

    // --- USER PROFILE & LEADERBOARD ---
    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        if (isGuestSession(userId)) {
            emit(null)
            return@flow
        }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        userId: String,
        preferredPenName: String,
        preferredBirthYear: Int = 0,
        preferredAgeSource: String = ""
    ): Result<Unit> = runCatchingMutation(OperationType.WRITE, "users/$userId") {
        if (isGuestSession(userId)) return@runCatchingMutation
        val uid = requireUserId()
        check(uid == userId) { "Mismatch in signed-in user ID." }
        val cleanName = preferredPenName.trim()
            .ifBlank { auth.currentUser?.displayName?.trim().orEmpty() }
            .ifBlank { "كاتب متن" }
            .take(40)
            .let { if (it.length < 2) "كاتب متن" else it }
        val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
        val validBirthYear = preferredBirthYear.takeIf { it in 1920..currentYear } ?: 0
        val derivedMinorSafety = validBirthYear > 0 && (currentYear - validBirthYear) < 18
        val safeSource = preferredAgeSource.takeIf { it in listOf("play_age_signals", "google_account", "manual") }.orEmpty()

        val userRef = db.collection("users").document(uid)
        val existingUser = userRef.get().await()
        if (!existingUser.exists()) {
            val profileMap = mapOf(
                "userId" to uid,
                "penName" to cleanName,
                "role" to "both",
                "darkMode" to false,
                "bio" to "",
                "specialties" to "القراءة والكتابة الإبداعية",
                "coverKey" to "desert_ink",
                "publicVisible" to true,
                "minorSafetyMode" to derivedMinorSafety,
                "birthYear" to validBirthYear.toLong(),
                "ageVerificationSource" to if (validBirthYear > 0 && safeSource.isNotEmpty()) safeSource else "",
                "wordsWritten" to 0L,
                "chaptersRead" to 0L,
                "points" to 0L,
                "reputation" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userRef.set(profileMap).await()
            val lbMap = mapOf(
                "userId" to uid,
                "penName" to cleanName,
                "role" to "both",
                "wordsWritten" to 0L,
                "chaptersRead" to 0L,
                "points" to 0L,
                "reputation" to 0L,
                "reviewsCount" to 0L,
                "publicVisible" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("leaderboard").document(uid).set(lbMap).await()
        } else {
            val updates = mutableMapOf<String, Any>()
            val currentName = existingUser.getString("penName").orEmpty()
            if (preferredPenName.trim().length >= 2 && currentName != cleanName) {
                updates["penName"] = cleanName
            }
            val existingBirth = existingUser.getLong("birthYear") ?: 0L
            if (validBirthYear > 0 && existingBirth == 0L) {
                updates["birthYear"] = validBirthYear.toLong()
                updates["minorSafetyMode"] = derivedMinorSafety
                if (safeSource.isNotEmpty()) {
                    updates["ageVerificationSource"] = safeSource
                }
            }
            if (updates.isNotEmpty()) {
                updates["updatedAt"] = FieldValue.serverTimestamp()
                userRef.update(updates).await()
                if (updates.containsKey("penName")) {
                    db.collection("leaderboard").document(uid).update(
                        mapOf("penName" to cleanName, "updatedAt" to FieldValue.serverTimestamp())
                    ).await()
                }
            }
        }
    }

    suspend fun updateUserBirthYear(userId: String, birthYear: Int): Result<Unit> =
        updateVerifiedUserAge(
            userId = userId,
            birthYear = birthYear,
            isMinor = (java.util.Calendar.getInstance().get(java.util.Calendar.YEAR) - birthYear) < 18,
            source = "manual"
        )

    suspend fun updateVerifiedUserAge(
        userId: String,
        birthYear: Int,
        isMinor: Boolean,
        source: String
    ): Result<Unit> = runCatchingMutation(OperationType.UPDATE, "users/$userId") {
        if (isGuestSession(userId)) return@runCatchingMutation
        val uid = requireUserId()
        check(uid == userId)
        val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
        val validYear = birthYear.coerceIn(1920, currentYear)
        val safeSource = if (source in listOf("play_age_signals", "google_account", "manual")) source else "manual"
        val effectiveMinor = isMinor || (currentYear - validYear) < 18
        db.collection("users").document(uid).update(
            mapOf(
                "birthYear" to validYear.toLong(),
                "minorSafetyMode" to effectiveMinor,
                "ageVerificationSource" to safeSource,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun updateProfileDetails(
        userId: String,
        penName: String,
        bio: String,
        specialties: String,
        role: String,
        publicVisible: Boolean,
        minorSafetyMode: Boolean,
        darkMode: Boolean,
        birthYear: Long = 0L
    ): Result<Unit> = runCatchingMutation(OperationType.UPDATE, "users/$userId") {
        if (isGuestSession(userId)) return@runCatchingMutation
        val uid = requireUserId()
        check(uid == userId)
        val cleanName = penName.trim().take(40)
        require(cleanName.length >= 2) { "يجب أن يكون الاسم حرفين على الأقل." }
        val safeRole = if (role in listOf("reader", "writer", "both")) role else "both"
        val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)

        val userRef = db.collection("users").document(uid)
        val existingSnap = userRef.get().await()
        val existingBirth = existingSnap.getLong("birthYear") ?: 0L
        val existingSource = existingSnap.getString("ageVerificationSource").orEmpty()
        val existingMinorSafety = existingSnap.getBoolean("minorSafetyMode") ?: false
        val isAutoVerified = existingSource in listOf("play_age_signals", "google_account")
        val wasRegisteredMinor = existingBirth in 1920L..currentYear.toLong() && (currentYear - existingBirth.toInt()) < 18

        // Prevent tampering: auto-verified ages and minor accounts cannot edit birthYear upward manually
        val effectiveBirthYear = if (isAutoVerified || wasRegisteredMinor) {
            existingBirth
        } else if (birthYear in 1920L..currentYear.toLong()) {
            birthYear
        } else {
            existingBirth
        }

        val isUnder18 = effectiveBirthYear in 1920L..currentYear.toLong() &&
            (currentYear - effectiveBirthYear.toInt()) < 18
        val effectiveMinorSafety = if (isUnder18 || (wasRegisteredMinor && existingMinorSafety)) true else minorSafetyMode

        val updates = mutableMapOf<String, Any>(
            "penName" to cleanName,
            "bio" to bio.trim().take(500),
            "specialties" to specialties.trim().take(160),
            "role" to safeRole,
            "publicVisible" to publicVisible,
            "minorSafetyMode" to effectiveMinorSafety,
            "darkMode" to darkMode,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!isAutoVerified && !wasRegisteredMinor && birthYear in 1920L..currentYear.toLong() && existingBirth == 0L) {
            updates["birthYear"] = birthYear
            updates["ageVerificationSource"] = "manual"
        }
        userRef.update(updates).await()

        db.collection("leaderboard").document(uid).update(
            mapOf(
                "penName" to cleanName,
                "role" to safeRole,
                "publicVisible" to publicVisible,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun awardProgressPoints(
        userId: String,
        wordsDelta: Long = 0L,
        chaptersDelta: Long = 0L,
        pointsDelta: Long = 0L,
        reputationDelta: Long = 0L,
        reviewsDelta: Long = 0L
    ): Result<Unit> = runCatchingMutation(OperationType.UPDATE, "users/$userId") {
        if (isGuestSession(userId)) return@runCatchingMutation
        val uid = requireUserId()
        check(uid == userId)
        val userUpdates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
        val lbUpdates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
        if (wordsDelta > 0L) {
            userUpdates["wordsWritten"] = FieldValue.increment(wordsDelta)
            lbUpdates["wordsWritten"] = FieldValue.increment(wordsDelta)
        }
        if (chaptersDelta > 0L) {
            userUpdates["chaptersRead"] = FieldValue.increment(chaptersDelta)
            lbUpdates["chaptersRead"] = FieldValue.increment(chaptersDelta)
        }
        if (pointsDelta > 0L) {
            userUpdates["points"] = FieldValue.increment(pointsDelta)
            lbUpdates["points"] = FieldValue.increment(pointsDelta)
        }
        if (reputationDelta > 0L) {
            userUpdates["reputation"] = FieldValue.increment(reputationDelta)
            lbUpdates["reputation"] = FieldValue.increment(reputationDelta)
        }
        if (reviewsDelta > 0L) {
            lbUpdates["reviewsCount"] = FieldValue.increment(reviewsDelta)
        }
        db.collection("users").document(uid).update(userUpdates).await()
        db.collection("leaderboard").document(uid).update(lbUpdates).await()
    }

    suspend fun exportUserDataJson(userId: String, profile: UserProfile?): String {
        val notes = dao.observeReaderNotes(userId).first()
        val ideas = dao.observeWriterIdeas(userId).first()
        val shelf = dao.observeBookShelf(userId).first()
        val progress = dao.observeReadingProgress(userId).first()

        return JSONObject().apply {
            put("app", "متن (Matn)")
            put("developer", "برمجة وتطوير: كرم محمد الشيخ")
            put("exportedAtMillis", System.currentTimeMillis())
            put("profile", JSONObject().apply {
                put("userId", userId)
                put("penName", profile?.penName ?: "")
                put("bio", profile?.bio ?: "")
                put("wordsWritten", profile?.wordsWritten ?: 0L)
                put("chaptersRead", profile?.chaptersRead ?: 0L)
                put("points", profile?.points ?: 0L)
                put("reputation", profile?.reputation ?: 0L)
            })
            put("readerNotes", JSONArray().apply {
                notes.forEach { n ->
                    put(JSONObject().apply {
                        put("novelTitle", n.novelTitle)
                        put("chapter", n.chapterNumber)
                        put("tag", n.tag)
                        put("content", n.content)
                    })
                }
            })
            put("writerIdeas", JSONArray().apply {
                ideas.forEach { idea ->
                    put(JSONObject().apply {
                        put("title", idea.title)
                        put("folder", idea.folder)
                        put("tags", idea.tags)
                        put("content", idea.content)
                    })
                }
            })
            put("shelfCount", shelf.size)
            put("readingProgressCount", progress.size)
        }.toString(2)
    }

    suspend fun deleteAccountData(userId: String): Result<Unit> =
        runCatchingMutation(OperationType.DELETE, "users/$userId") {
            if (isGuestSession(userId)) return@runCatchingMutation
            val uid = requireUserId()
            check(uid == userId)
            val notesSnap = db.collection("users").document(uid).collection("reader_notes").get().await()
            notesSnap.documents.forEach { it.reference.delete().await() }
            val ideasSnap = db.collection("users").document(uid).collection("writer_ideas").get().await()
            ideasSnap.documents.forEach { it.reference.delete().await() }
            db.collection("leaderboard").document(uid).delete().await()
            db.collection("users").document(uid).delete().await()
        }

    // --- LEADERBOARD ---
    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> = flow {
        if (isGuestSession()) {
            emit(emptyList())
            return@flow
        }
        val path = "leaderboard"
        emitAll(
            db.collection("leaderboard")
                .whereEqualTo("publicVisible", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LeaderboardEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.points }
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, auth.currentUser?.uid)
                    throw error
                }
        )
    }

    // --- READER NOTES (OFFLINE-FIRST + CLOUD SYNC) ---
    fun observeLocalReaderNotes(userId: String): Flow<List<ReaderNote>> =
        dao.observeReaderNotes(userId).map { entities ->
            entities.map {
                ReaderNote(
                    id = it.id,
                    userId = it.userId,
                    novelId = it.novelId,
                    novelTitle = it.novelTitle,
                    chapterNumber = it.chapterNumber,
                    tag = it.tag,
                    content = it.content,
                    synced = it.synced
                )
            }
        }

    fun observeCloudReaderNotes(userId: String): Flow<List<ReaderNote>> = flow {
        if (isGuestSession(userId)) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/reader_notes"
        emitAll(
            db.collection("users").document(userId).collection("reader_notes")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    val notes = snapshot.toObjects(
                        ReaderNote::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    dao.upsertReaderNotes(notes.map {
                        LocalReaderNoteEntity(
                            id = it.id,
                            userId = it.userId,
                            novelId = it.novelId,
                            novelTitle = it.novelTitle,
                            chapterNumber = it.chapterNumber,
                            tag = it.tag,
                            content = it.content,
                            synced = true,
                            updatedAtMillis = it.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                        )
                    })
                    notes
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun saveReaderNote(
        userId: String,
        novelId: String,
        novelTitle: String,
        chapterNumber: Long,
        tag: String,
        content: String
    ): Result<Unit> {
        val noteId = newValidId("note")
        val cleanContent = content.trim().take(4000)
        if (cleanContent.isBlank()) return Result.failure(IllegalArgumentException("اكتب نص الملاحظة أولاً"))
        val cleanTitle = novelTitle.trim().ifBlank { "قراءة عامة" }.take(120)
        val cleanNovelId = novelId.trim().ifBlank { "general" }.take(128)
        val cleanTag = tag.trim().ifBlank { "ملاحظة" }.take(30)
        val safeChapter = chapterNumber.coerceIn(1L, 10000L)

        dao.upsertReaderNote(
            LocalReaderNoteEntity(
                id = noteId,
                userId = userId,
                novelId = cleanNovelId,
                novelTitle = cleanTitle,
                chapterNumber = safeChapter,
                tag = cleanTag,
                content = cleanContent,
                synced = false
            )
        )

        if (isGuestSession(userId)) return Result.success(Unit)
        val path = "users/$userId/reader_notes/$noteId"
        return runCatchingMutation(OperationType.CREATE, path) {
            val uid = requireUserId()
            check(uid == userId)
            val payload = mapOf(
                "userId" to uid,
                "novelId" to cleanNovelId,
                "novelTitle" to cleanTitle,
                "chapterNumber" to safeChapter,
                "tag" to cleanTag,
                "content" to cleanContent,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("reader_notes").document(noteId)
                .set(payload).await()

            dao.upsertReaderNote(
                LocalReaderNoteEntity(
                    id = noteId,
                    userId = uid,
                    novelId = cleanNovelId,
                    novelTitle = cleanTitle,
                    chapterNumber = safeChapter,
                    tag = cleanTag,
                    content = cleanContent,
                    synced = true
                )
            )
        }
    }

    suspend fun deleteReaderNote(userId: String, noteId: String): Result<Unit> {
        dao.deleteReaderNote(userId, noteId)
        if (isGuestSession(userId)) return Result.success(Unit)
        return runCatchingMutation(OperationType.DELETE, "users/$userId/reader_notes/$noteId") {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid)
                .collection("reader_notes").document(noteId)
                .delete().await()
        }
    }

    // --- QUICK DRAFT / WRITER IDEAS ---
    fun observeLocalWriterIdeas(userId: String): Flow<List<WriterIdea>> =
        dao.observeWriterIdeas(userId).map { entities ->
            entities.map {
                WriterIdea(
                    id = it.id,
                    userId = it.userId,
                    title = it.title,
                    content = it.content,
                    novelId = it.novelId,
                    folder = it.folder,
                    tags = it.tags,
                    linkUrl = it.linkUrl,
                    imageUri = it.imageUri,
                    voicePath = it.voicePath,
                    converted = it.converted,
                    synced = it.synced
                )
            }
        }

    fun observeCloudWriterIdeas(userId: String): Flow<List<WriterIdea>> = flow {
        if (isGuestSession(userId)) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/writer_ideas"
        emitAll(
            db.collection("users").document(userId).collection("writer_ideas")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    val existingLocal = dao.observeWriterIdeas(userId).first().associateBy { it.id }
                    val ideas = snapshot.toObjects(
                        WriterIdea::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    dao.upsertWriterIdeas(ideas.map {
                        val localPrev = existingLocal[it.id]
                        LocalWriterIdeaEntity(
                            id = it.id,
                            userId = it.userId,
                            title = it.title,
                            content = it.content,
                            novelId = it.novelId,
                            folder = it.folder.ifBlank { "أفكار" },
                            tags = it.tags,
                            linkUrl = it.linkUrl,
                            imageUri = localPrev?.imageUri,
                            voicePath = localPrev?.voicePath,
                            converted = it.converted,
                            synced = true,
                            updatedAtMillis = it.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                        )
                    })
                    ideas
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun saveWriterIdea(
        userId: String,
        title: String,
        content: String,
        novelId: String? = null,
        folder: String = "أفكار",
        tags: String = "",
        linkUrl: String? = null,
        imageUri: String? = null,
        voicePath: String? = null
    ): Result<Unit> {
        val ideaId = newValidId("idea")
        val cleanTitle = title.trim().take(120)
        val cleanContent = content.trim().take(4000)
        if (cleanTitle.isBlank() || cleanContent.isBlank()) {
            return Result.failure(IllegalArgumentException("أدخل عنوان المسودة ومحتواها"))
        }
        val cleanNovelId = novelId?.trim()?.takeIf { it.isNotBlank() }?.take(128)
        val cleanFolder = folder.trim().ifBlank { "أفكار" }.take(40)
        val cleanTags = tags.trim().take(120)
        val cleanLink = linkUrl?.trim()?.takeIf { it.isNotBlank() }?.take(500)

        dao.upsertWriterIdea(
            LocalWriterIdeaEntity(
                id = ideaId,
                userId = userId,
                title = cleanTitle,
                content = cleanContent,
                novelId = cleanNovelId,
                folder = cleanFolder,
                tags = cleanTags,
                linkUrl = cleanLink,
                imageUri = imageUri,
                voicePath = voicePath,
                converted = false,
                synced = false
            )
        )

        if (isGuestSession(userId)) return Result.success(Unit)
        val path = "users/$userId/writer_ideas/$ideaId"
        return runCatchingMutation(OperationType.CREATE, path) {
            val uid = requireUserId()
            check(uid == userId)
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "content" to cleanContent,
                "novelId" to cleanNovelId,
                "folder" to cleanFolder,
                "tags" to cleanTags,
                "linkUrl" to cleanLink,
                "converted" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            db.collection("users").document(uid)
                .collection("writer_ideas").document(ideaId)
                .set(payload).await()

            dao.upsertWriterIdea(
                LocalWriterIdeaEntity(
                    id = ideaId,
                    userId = uid,
                    title = cleanTitle,
                    content = cleanContent,
                    novelId = cleanNovelId,
                    folder = cleanFolder,
                    tags = cleanTags,
                    linkUrl = cleanLink,
                    imageUri = imageUri,
                    voicePath = voicePath,
                    converted = false,
                    synced = true
                )
            )
        }
    }

    suspend fun deleteWriterIdea(userId: String, ideaId: String): Result<Unit> {
        dao.deleteWriterIdea(userId, ideaId)
        if (isGuestSession(userId)) return Result.success(Unit)
        return runCatchingMutation(OperationType.DELETE, "users/$userId/writer_ideas/$ideaId") {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid)
                .collection("writer_ideas").document(ideaId)
                .delete().await()
        }
    }

    suspend fun markIdeaConverted(userId: String, idea: WriterIdea, targetNovelId: String): Result<Unit> {
        dao.upsertWriterIdea(
            LocalWriterIdeaEntity(
                id = idea.id,
                userId = userId,
                title = idea.title,
                content = idea.content,
                novelId = targetNovelId,
                folder = idea.folder,
                tags = idea.tags,
                linkUrl = idea.linkUrl,
                imageUri = idea.imageUri,
                voicePath = idea.voicePath,
                converted = true,
                synced = false
            )
        )
        if (isGuestSession(userId)) return Result.success(Unit)
        return runCatchingMutation(OperationType.UPDATE, "users/$userId/writer_ideas/${idea.id}") {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid)
                .collection("writer_ideas").document(idea.id)
                .update(
                    mapOf(
                        "converted" to true,
                        "novelId" to targetNovelId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            dao.upsertWriterIdea(
                LocalWriterIdeaEntity(
                    id = idea.id,
                    userId = uid,
                    title = idea.title,
                    content = idea.content,
                    novelId = targetNovelId,
                    folder = idea.folder,
                    tags = idea.tags,
                    linkUrl = idea.linkUrl,
                    imageUri = idea.imageUri,
                    voicePath = idea.voicePath,
                    converted = true,
                    synced = true
                )
            )
        }
    }

    suspend fun syncPendingOfflineRecords(userId: String) {
        val uid = auth.currentUser?.uid ?: return
        if (uid != userId) return

        val unsyncedNotes = dao.getUnsyncedReaderNotes(uid)
        for (note in unsyncedNotes) {
            runCatching {
                db.collection("users").document(uid)
                    .collection("reader_notes").document(note.id)
                    .set(
                        mapOf(
                            "userId" to uid,
                            "novelId" to note.novelId,
                            "novelTitle" to note.novelTitle,
                            "chapterNumber" to note.chapterNumber,
                            "tag" to note.tag,
                            "content" to note.content,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                dao.upsertReaderNote(note.copy(synced = true))
            }
        }

        val unsyncedIdeas = dao.getUnsyncedWriterIdeas(uid)
        for (idea in unsyncedIdeas) {
            runCatching {
                val payload = mapOf(
                    "userId" to uid,
                    "title" to idea.title,
                    "content" to idea.content,
                    "novelId" to idea.novelId,
                    "folder" to idea.folder,
                    "tags" to idea.tags,
                    "linkUrl" to idea.linkUrl,
                    "converted" to idea.converted,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                db.collection("users").document(uid)
                    .collection("writer_ideas").document(idea.id)
                    .set(payload).await()
                dao.upsertWriterIdea(idea.copy(synced = true))
            }
        }
    }

    // --- NOVELS & CHAPTERS ---
    fun observeExploreNovels(): Flow<List<Novel>> {
        val localFlow = dao.observeExploreNovels().map { list ->
            list.map { it.toDomainNovel() }
        }
        if (isGuestSession()) return localFlow

        val cloudFlow = flow {
            val path = "novels"
            emitAll(
                db.collection("novels")
                    .whereEqualTo("published", true)
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            Novel::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                    .catch { error ->
                        unwrapAndLog(error, OperationType.LIST, path, auth.currentUser?.uid)
                        emit(emptyList())
                    }
            )
        }

        return combine(localFlow, cloudFlow) { local, cloud ->
            val byId = linkedMapOf<String, Novel>()
            val localMap = local.associateBy { it.id }
            cloud.forEach { remote ->
                val localCustomCover = localMap[remote.id]?.customCoverUri
                byId[remote.id] = if (localCustomCover != null) {
                    remote.copy(customCoverUri = localCustomCover)
                } else {
                    remote
                }
            }
            local.forEach { if (!byId.containsKey(it.id)) byId[it.id] = it }
            byId.values.toList()
        }
    }

    fun observeAuthorNovels(authorId: String): Flow<List<Novel>> {
        val localFlow = dao.observeAuthorNovels(authorId).map { list ->
            list.map { it.toDomainNovel() }
        }
        if (isGuestSession(authorId)) return localFlow
        val cloudFlow = flow {
            val path = "novels"
            emitAll(
                db.collection("novels")
                    .whereEqualTo("authorId", authorId)
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            Novel::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                    .catch { error ->
                        unwrapAndLog(error, OperationType.LIST, path, authorId)
                        throw error
                    }
            )
        }
        return combine(localFlow, cloudFlow) { local, cloud ->
            val byId = linkedMapOf<String, Novel>()
            val localMap = local.associateBy { it.id }
            cloud.forEach { remote ->
                val localCustomCover = localMap[remote.id]?.customCoverUri
                byId[remote.id] = if (localCustomCover != null) {
                    remote.copy(customCoverUri = localCustomCover)
                } else {
                    remote
                }
            }
            local.forEach { if (!byId.containsKey(it.id)) byId[it.id] = it }
            byId.values.toList()
        }
    }

    fun observeChaptersForNovel(novelId: String, isOwnNovel: Boolean, currentUserId: String): Flow<List<Chapter>> {
        val localFlow = dao.observeChapters(novelId).map { list ->
            list.map { it.toDomainChapter() }
        }
        if (isGuestSession(currentUserId)) return localFlow

        val cloudFlow = flow {
            val path = "novels/$novelId/chapters"
            val baseQuery = db.collection("novels").document(novelId).collection("chapters")
            val filteredQuery = if (isOwnNovel) {
                baseQuery.whereEqualTo("authorId", currentUserId)
            } else {
                baseQuery.whereEqualTo("published", true)
            }
            emitAll(
                filteredQuery.snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            Chapter::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).sortedBy { it.chapterNumber }
                    }
                    .catch { error ->
                        unwrapAndLog(error, OperationType.LIST, path, currentUserId)
                        emit(emptyList())
                    }
            )
        }

        return combine(localFlow, cloudFlow) { local, cloud ->
            val localById = local.associateBy { it.id }
            val byId = linkedMapOf<String, Chapter>()
            cloud.forEach { remote ->
                val localMatch = localById[remote.id]
                byId[remote.id] = if (localMatch?.localAudioPath != null) {
                    remote.copy(localAudioPath = localMatch.localAudioPath)
                } else {
                    remote
                }
            }
            local.forEach { if (!byId.containsKey(it.id)) byId[it.id] = it }
            byId.values.sortedBy { it.chapterNumber }
        }
    }

    suspend fun createNovel(
        authorId: String,
        authorName: String,
        title: String,
        synopsis: String,
        workType: String,
        genres: List<String>,
        customTags: String,
        ageRating: String,
        status: String,
        coverKey: String,
        customCoverUri: String?,
        copyrightNotice: String,
        downloadPolicy: String,
        expectedChapters: Long,
        published: Boolean,
        antiCopyProtected: Boolean
    ): Result<String> {
        val cleanTitle = title.trim().take(120)
        if (cleanTitle.length < 2) return Result.failure(IllegalArgumentException("عنوان العمل قصير جداً"))
        val cleanAuthorName = authorName.trim().ifBlank { "كاتب متن" }.take(40)
            .let { if (it.length < 2) "كاتب متن" else it }
        val cleanSynopsis = synopsis.trim().take(2000)
        val cleanType = workType.trim().ifBlank { "رواية" }.take(40)
        val cleanGenres = genres.map { it.trim().take(40) }.filter { it.isNotBlank() }.distinct().take(8)
            .ifEmpty { listOf("أدب") }
        val primaryGenre = cleanGenres.first()
        val cleanTags = customTags.trim().take(120)
        val safeAgeRating = if (ageRating in listOf("all", "teen", "mature")) ageRating else "all"
        val cleanStatus = status.trim().ifBlank { "مستمرة" }.take(30)
        val cleanDownloadPolicy = if (downloadPolicy in listOf("both", "text", "audio", "none")) downloadPolicy else "both"
        val cleanCopyright = copyrightNotice.trim().ifBlank { "جميع الحقوق محفوظة للمؤلف" }.take(160)
        val safeExpected = expectedChapters.coerceIn(1L, 10000L)
        val novelId = newValidId("novel")

        dao.upsertNovel(
            LocalNovelEntity(
                id = novelId,
                authorId = authorId,
                authorName = cleanAuthorName,
                title = cleanTitle,
                synopsis = cleanSynopsis,
                workType = cleanType,
                genre = primaryGenre,
                genresCsv = cleanGenres.joinToString(","),
                customTags = cleanTags,
                ageRating = safeAgeRating,
                status = cleanStatus,
                coverKey = coverKey,
                customCoverUri = customCoverUri,
                downloadPolicy = cleanDownloadPolicy,
                published = published,
                antiCopyProtected = antiCopyProtected,
                wordCount = 0L,
                chapterCount = 0L,
                likesCount = 0L,
                ratingSum = 0.0,
                ratingCount = 0L,
                hasAudioNarration = false,
                curatedLocal = false,
                synced = false
            )
        )

        if (isGuestSession(authorId)) return Result.success(novelId)

        val result = runCatchingMutation(OperationType.CREATE, "novels/$novelId") {
            val uid = requireUserId()
            check(uid == authorId)
            val payload = mapOf(
                "authorId" to uid,
                "authorName" to cleanAuthorName,
                "title" to cleanTitle,
                "synopsis" to cleanSynopsis,
                "workType" to cleanType,
                "genre" to primaryGenre,
                "genres" to cleanGenres,
                "customTags" to cleanTags,
                "ageRating" to safeAgeRating,
                "status" to cleanStatus,
                "coverKey" to coverKey,
                "copyrightNotice" to cleanCopyright,
                "downloadPolicy" to cleanDownloadPolicy,
                "expectedChapters" to safeExpected,
                "published" to published,
                "antiCopyProtected" to antiCopyProtected,
                "wordCount" to 0L,
                "chapterCount" to 0L,
                "likesCount" to 0L,
                "ratingSum" to 0.0,
                "ratingCount" to 0L,
                "hasAudioNarration" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("novels").document(novelId).set(payload).await()
        }
        return if (result.isSuccess) Result.success(novelId) else Result.failure(result.exceptionOrNull()!!)
    }

    suspend fun updateNovelMetadata(
        novel: Novel,
        coverKey: String = novel.coverKey,
        customCoverUri: String? = novel.customCoverUri,
        ageRating: String = novel.ageRating,
        status: String = novel.status,
        downloadPolicy: String = novel.downloadPolicy,
        published: Boolean = novel.published,
        antiCopyProtected: Boolean = novel.antiCopyProtected
    ): Result<Unit> = runCatchingMutation(OperationType.UPDATE, "novels/${novel.id}") {
        val safeDownload = if (downloadPolicy in listOf("both", "text", "audio", "none")) downloadPolicy else "both"
        val safeAge = if (ageRating in listOf("all", "teen", "mature")) ageRating else "all"

        dao.upsertNovel(
            LocalNovelEntity(
                id = novel.id,
                authorId = novel.authorId,
                authorName = novel.authorName,
                title = novel.title,
                synopsis = novel.synopsis,
                workType = novel.workType,
                genre = novel.genre,
                genresCsv = novel.allGenres.joinToString(","),
                customTags = novel.customTags,
                ageRating = safeAge,
                status = status,
                coverKey = coverKey,
                customCoverUri = customCoverUri,
                downloadPolicy = safeDownload,
                published = published,
                antiCopyProtected = antiCopyProtected,
                wordCount = novel.wordCount,
                chapterCount = novel.chapterCount,
                likesCount = novel.likesCount,
                ratingSum = novel.ratingSum,
                ratingCount = novel.ratingCount,
                hasAudioNarration = novel.hasAudioNarration,
                synced = !isGuestSession(novel.authorId)
            )
        )
        if (isGuestSession(novel.authorId)) return@runCatchingMutation

        val uid = requireUserId()
        check(uid == novel.authorId)
        db.collection("novels").document(novel.id).update(
            mapOf(
                "coverKey" to coverKey.take(40),
                "ageRating" to safeAge,
                "status" to status.take(30),
                "downloadPolicy" to safeDownload,
                "published" to published,
                "antiCopyProtected" to antiCopyProtected,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun saveChapter(
        novel: Novel,
        existingChapterId: String? = null,
        chapterNumber: Long,
        title: String,
        content: String,
        charsPerPage: Long,
        published: Boolean,
        localAudioPath: String? = null
    ): Result<Unit> {
        val cleanTitle = title.trim().take(120)
        val cleanContent = content.trim().take(50000)
        if (cleanTitle.isBlank() || cleanContent.isBlank()) {
            return Result.failure(IllegalArgumentException("أدخل عنوان الفصل ومحتواه"))
        }
        val words = cleanContent.split(Regex("\\s+")).count { it.isNotBlank() }.toLong()
        val safeCharsPerPage = charsPerPage.coerceIn(200L, 5000L)
        val chapterId = existingChapterId ?: newValidId("ch")
        val hasAudio = !localAudioPath.isNullOrBlank()

        dao.upsertChapter(
            LocalChapterEntity(
                id = chapterId,
                novelId = novel.id,
                authorId = novel.authorId,
                chapterNumber = chapterNumber,
                title = cleanTitle,
                content = cleanContent,
                published = published,
                antiCopyProtected = novel.antiCopyProtected,
                wordCount = words,
                charsPerPage = safeCharsPerPage,
                hasAudio = hasAudio,
                localAudioPath = localAudioPath,
                synced = false
            )
        )

        if (isGuestSession(novel.authorId)) {
            val allChapters = dao.getChaptersOnce(novel.id)
            dao.upsertNovel(
                LocalNovelEntity(
                    id = novel.id,
                    authorId = novel.authorId,
                    authorName = novel.authorName,
                    title = novel.title,
                    synopsis = novel.synopsis,
                    workType = novel.workType,
                    genre = novel.genre,
                    genresCsv = novel.allGenres.joinToString(","),
                    customTags = novel.customTags,
                    ageRating = novel.ageRating,
                    status = novel.status,
                    coverKey = novel.coverKey,
                    customCoverUri = novel.customCoverUri,
                    downloadPolicy = novel.downloadPolicy,
                    published = novel.published || published,
                    antiCopyProtected = novel.antiCopyProtected,
                    wordCount = allChapters.sumOf { it.wordCount },
                    chapterCount = allChapters.size.toLong(),
                    likesCount = novel.likesCount,
                    ratingSum = novel.ratingSum,
                    ratingCount = novel.ratingCount,
                    hasAudioNarration = novel.hasAudioNarration || allChapters.any { it.hasAudio },
                    synced = false
                )
            )
            return Result.success(Unit)
        }

        return runCatchingMutation(
            if (existingChapterId == null) OperationType.CREATE else OperationType.UPDATE,
            "novels/${novel.id}/chapters/$chapterId"
        ) {
            val uid = requireUserId()
            check(uid == novel.authorId)
            val chapterRef = db.collection("novels").document(novel.id)
                .collection("chapters").document(chapterId)

            if (existingChapterId == null) {
                val payload = mapOf(
                    "novelId" to novel.id,
                    "authorId" to uid,
                    "chapterNumber" to chapterNumber,
                    "title" to cleanTitle,
                    "content" to cleanContent,
                    "published" to published,
                    "antiCopyProtected" to novel.antiCopyProtected,
                    "wordCount" to words,
                    "charsPerPage" to safeCharsPerPage,
                    "hasAudio" to hasAudio,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                chapterRef.set(payload).await()
                db.collection("novels").document(novel.id).update(
                    mapOf(
                        "chapterCount" to FieldValue.increment(1L),
                        "wordCount" to FieldValue.increment(words),
                        "published" to (novel.published || published),
                        "hasAudioNarration" to (novel.hasAudioNarration || hasAudio),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                awardProgressPoints(uid, wordsDelta = words, pointsDelta = (words / 12L).coerceAtLeast(1L))
            } else {
                chapterRef.update(
                    mapOf(
                        "chapterNumber" to chapterNumber,
                        "title" to cleanTitle,
                        "content" to cleanContent,
                        "published" to published,
                        "antiCopyProtected" to novel.antiCopyProtected,
                        "wordCount" to words,
                        "charsPerPage" to safeCharsPerPage,
                        "hasAudio" to hasAudio,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                if (hasAudio && !novel.hasAudioNarration) {
                    db.collection("novels").document(novel.id).update(
                        mapOf(
                            "hasAudioNarration" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
        }
    }

    suspend fun deleteChapter(novel: Novel, chapter: Chapter): Result<Unit> {
        dao.deleteChapter(novel.authorId, chapter.id)
        if (isGuestSession(novel.authorId)) {
            val remaining = dao.getChaptersOnce(novel.id)
            dao.upsertNovel(
                LocalNovelEntity(
                    id = novel.id,
                    authorId = novel.authorId,
                    authorName = novel.authorName,
                    title = novel.title,
                    synopsis = novel.synopsis,
                    workType = novel.workType,
                    genre = novel.genre,
                    genresCsv = novel.allGenres.joinToString(","),
                    customTags = novel.customTags,
                    ageRating = novel.ageRating,
                    status = novel.status,
                    coverKey = novel.coverKey,
                    customCoverUri = novel.customCoverUri,
                    downloadPolicy = novel.downloadPolicy,
                    published = novel.published,
                    antiCopyProtected = novel.antiCopyProtected,
                    wordCount = remaining.sumOf { it.wordCount },
                    chapterCount = remaining.size.toLong(),
                    likesCount = novel.likesCount,
                    ratingSum = novel.ratingSum,
                    ratingCount = novel.ratingCount,
                    hasAudioNarration = remaining.any { it.hasAudio },
                    synced = false
                )
            )
            return Result.success(Unit)
        }
        return runCatchingMutation(OperationType.DELETE, "novels/${novel.id}/chapters/${chapter.id}") {
            val uid = requireUserId()
            check(uid == novel.authorId)
            db.collection("novels").document(novel.id)
                .collection("chapters").document(chapter.id)
                .delete().await()
            val nextCount = (novel.chapterCount - 1L).coerceAtLeast(0L)
            db.collection("novels").document(novel.id).update(
                mapOf(
                    "chapterCount" to nextCount,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun likeNovel(novel: Novel): Result<Unit> {
        return runCatchingMutation(OperationType.UPDATE, "novels/${novel.id}") {
            val uid = requireUserId()
            val novelRef = db.collection("novels").document(novel.id)
            val likeRef = novelRef.collection("likes").document(uid)

            db.runTransaction { transaction ->
                val novelSnapshot = transaction.get(novelRef)
                val existingLike = transaction.get(likeRef)

                check(novelSnapshot.exists() && novelSnapshot.getBoolean("published") == true) {
                    "هذا العمل غير متاح للإعجاب."
                }
                check(novelSnapshot.getString("authorId") != uid) {
                    "لا يمكنك الإعجاب بعملك."
                }

                // A repeated tap is idempotent: one user can contribute only one like.
                if (existingLike.exists()) {
                    return@runTransaction
                }

                transaction.set(
                    likeRef,
                    mapOf(
                        "userId" to uid,
                        "novelId" to novel.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.update(
                    novelRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
        }
    }

    // --- WORK REVIEWS & RATINGS ---
    fun observeWorkReviews(novelId: String): Flow<List<WorkReview>> = flow {
        if (isGuestSession()) {
            emit(emptyList())
            return@flow
        }
        val path = "novels/$novelId/reviews"
        emitAll(
            db.collection("novels").document(novelId)
                .collection("reviews")
                .whereEqualTo("novelId", novelId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WorkReview::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, auth.currentUser?.uid)
                    emit(emptyList())
                }
        )
    }

    suspend fun submitWorkReview(
        novel: Novel,
        reviewerName: String,
        stars: Int,
        reviewText: String
    ): Result<Unit> {
        val safeStars = stars.coerceIn(1, 5).toLong()
        val cleanText = reviewText.trim().take(1500)
        if (cleanText.isBlank()) return Result.failure(IllegalArgumentException("أدخل نص المراجعة"))

        return runCatchingMutation(OperationType.CREATE, "novels/${novel.id}/reviews") {
            val uid = requireUserId()
            check(novel.authorId != uid) { "لا يمكن للمؤلف تقييم عمله الخاص" }
            val cleanReviewer = reviewerName.trim().ifBlank { "قارئ متن" }.take(40)
                .let { if (it.length < 2) "قارئ متن" else it }

            val novelRef = db.collection("novels").document(novel.id)
            val reviewRef = novelRef.collection("reviews").document(uid)
            val createdNewReview = db.runTransaction { transaction ->
                val novelSnapshot = transaction.get(novelRef)
                val reviewSnapshot = transaction.get(reviewRef)
                check(novelSnapshot.exists() && novelSnapshot.getBoolean("published") == true) {
                    "هذا العمل غير متاح للتقييم."
                }
                check(novelSnapshot.getString("authorId") != uid) {
                    "لا يمكن للمؤلف تقييم عمله الخاص"
                }

                val currentRatingSum = (novelSnapshot.get("ratingSum") as? Number)?.toDouble() ?: 0.0
                if (reviewSnapshot.exists()) {
                    val oldStars = (reviewSnapshot.get("stars") as? Number)?.toLong() ?: safeStars
                    transaction.update(
                        reviewRef,
                        mapOf(
                            "stars" to safeStars,
                            "reviewText" to cleanText,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    val ratingDelta = safeStars - oldStars
                    if (ratingDelta != 0L) {
                        transaction.update(
                            novelRef,
                            mapOf(
                                "ratingSum" to currentRatingSum + ratingDelta.toDouble(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    false
                } else {
                    transaction.set(
                        reviewRef,
                        mapOf(
                            "novelId" to novel.id,
                            "reviewerId" to uid,
                            "reviewerName" to cleanReviewer,
                            "stars" to safeStars,
                            "reviewText" to cleanText,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    transaction.update(
                        novelRef,
                        mapOf(
                            "ratingSum" to currentRatingSum + safeStars.toDouble(),
                            "ratingCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    true
                }
            }.await()

            if (createdNewReview) {
                awardProgressPoints(uid, pointsDelta = 1L, reputationDelta = 1L, reviewsDelta = 1L)
            }
        }
    }

    suspend fun replyToWorkReview(novelId: String, reviewId: String, replyText: String): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "novels/$novelId/reviews/$reviewId") {
            requireUserId()
            db.collection("novels").document(novelId)
                .collection("reviews").document(reviewId)
                .update(
                    mapOf(
                        "authorReply" to replyText.trim().take(1000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }

    // --- READING PROGRESS, DOWNLOADS, SHELF, CHARACTERS, NOTIFICATIONS, REMINDERS ---
    fun observeReadingProgress(userId: String): Flow<Map<String, Long>> =
        dao.observeReadingProgress(userId).map { list ->
            list.associate { it.novelId to it.chapterNumber }
        }

    fun observeCloudReadingProgress(userId: String): Flow<Unit> = flow {
        if (isGuestSession(userId)) {
            emit(Unit)
            return@flow
        }
        val path = "users/$userId/reading_progress"
        emitAll(
            db.collection("users").document(userId).collection("reading_progress")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.forEach { doc ->
                        val novelId = doc.getString("novelId") ?: doc.id
                        val ch = doc.getLong("chapterNumber") ?: 1L
                        dao.upsertReadingProgress(
                            LocalReadingProgressEntity(
                                userId = userId,
                                novelId = novelId,
                                chapterNumber = ch
                            )
                        )
                    }
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, userId)
                }
        )
    }

    suspend fun saveReadingProgress(userId: String, novelId: String, chapterNumber: Long) {
        val safeCh = chapterNumber.coerceIn(1L, 10000L)
        dao.upsertReadingProgress(
            LocalReadingProgressEntity(
                userId = userId,
                novelId = novelId,
                chapterNumber = safeCh
            )
        )
        if (isGuestSession(userId)) return
        runCatchingMutation(OperationType.WRITE, "users/$userId/reading_progress/$novelId") {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid)
                .collection("reading_progress").document(novelId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "novelId" to novelId,
                        "chapterNumber" to safeCh,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }
    }

    fun observeDownloadedWorks(userId: String): Flow<Map<String, DownloadedWorkState>> =
        dao.observeDownloadedWorks(userId).map { rows ->
            rows.associate {
                it.novelId to DownloadedWorkState(
                    novelId = it.novelId,
                    textDownloaded = it.textDownloaded,
                    audioDownloaded = it.audioDownloaded,
                    localAudioFilePath = it.localAudioFilePath
                )
            }
        }

    suspend fun updateDownloadState(
        userId: String,
        novelId: String,
        textDownloaded: Boolean,
        audioDownloaded: Boolean,
        localAudioFilePath: String? = null
    ) {
        dao.upsertDownloadedWork(
            LocalDownloadedWorkEntity(
                userId = userId,
                novelId = novelId,
                textDownloaded = textDownloaded,
                audioDownloaded = audioDownloaded,
                localAudioFilePath = localAudioFilePath
            )
        )
    }

    fun observeBookShelf(userId: String): Flow<Map<String, ShelfEntry>> =
        dao.observeBookShelf(userId).map { rows ->
            rows.associate {
                it.novelId to ShelfEntry(
                    novelId = it.novelId,
                    shelfType = it.shelfType,
                    bookmarkChapter = it.bookmarkChapter,
                    highlightText = it.highlightText
                )
            }
        }

    suspend fun upsertBookShelf(
        userId: String,
        novelId: String,
        shelfType: String,
        bookmarkChapter: Long,
        highlightText: String
    ) {
        dao.upsertBookShelf(
            LocalBookShelfEntity(
                userId = userId,
                novelId = novelId,
                shelfType = shelfType,
                bookmarkChapter = bookmarkChapter,
                highlightText = highlightText.trim().take(600)
            )
        )
    }

    fun observeCharacterNodes(userId: String, novelId: String): Flow<List<CharacterNode>> =
        dao.observeCharacterNodes(userId, novelId).map { rows ->
            rows.map {
                CharacterNode(
                    id = it.id,
                    novelId = it.novelId,
                    name = it.name,
                    roleInStory = it.roleInStory,
                    relationships = it.relationships
                )
            }
        }

    suspend fun saveCharacterNode(
        userId: String,
        novelId: String,
        name: String,
        roleInStory: String,
        relationships: String
    ) {
        dao.upsertCharacterNode(
            LocalCharacterNodeEntity(
                id = newValidId("char"),
                userId = userId,
                novelId = novelId,
                name = name.trim().take(80),
                roleInStory = roleInStory.trim().take(80),
                relationships = relationships.trim().take(300)
            )
        )
    }

    suspend fun deleteCharacterNode(userId: String, id: String) {
        dao.deleteCharacterNode(userId, id)
    }

    fun observeNotifications(userId: String): Flow<List<NotificationItem>> =
        dao.observeNotifications(userId).map { rows ->
            rows.map {
                NotificationItem(
                    id = it.id,
                    category = it.category,
                    title = it.title,
                    body = it.body,
                    timestampMillis = it.timestampMillis,
                    read = it.read
                )
            }
        }

    suspend fun addLocalNotification(userId: String, category: String, title: String, body: String) {
        dao.upsertNotification(
            LocalNotificationEntity(
                id = newValidId("notif"),
                userId = userId,
                category = category,
                title = title,
                body = body
            )
        )
    }

    suspend fun markAllNotificationsRead(userId: String) {
        dao.markAllNotificationsRead(userId)
    }

    fun observeLiveReminders(userId: String): Flow<Set<String>> =
        dao.observeLiveReminders(userId).map { rows -> rows.map { it.sessionId }.toSet() }

    suspend fun toggleLiveReminder(userId: String, session: LiveTunerSession, currentlyScheduled: Boolean) {
        if (currentlyScheduled) {
            dao.deleteLiveReminder(userId, session.id)
        } else {
            dao.upsertLiveReminder(
                LocalLiveReminderEntity(
                    userId = userId,
                    sessionId = session.id,
                    title = session.novelTitle,
                    hostName = session.hostName,
                    scheduledAtMillis = session.scheduledAtMillis
                )
            )
            addLocalNotification(
                userId = userId,
                category = "live",
                title = "تذكير بث مباشر",
                body = "تمت إضافة «${session.novelTitle}» مع ${session.hostName} إلى تذكيراتك."
            )
        }
    }

    // --- COMMUNITIES & DIRECT MESSAGES & REPORTS ---
    fun observeCommunityMessages(communityId: String): Flow<List<CommunityMessage>> = flow {
        if (isGuestSession()) {
            emit(emptyList())
            return@flow
        }
        val path = "communities/$communityId/messages"
        emitAll(
            db.collection("communities").document(communityId)
                .collection("messages")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CommunityMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, auth.currentUser?.uid)
                    throw error
                }
        )
    }

    suspend fun sendCommunityMessage(
        communityId: String,
        senderName: String,
        body: String,
        channel: String = "عام",
        chapterNumber: Long = 0L,
        replyToSnippet: String? = null
    ): Result<Unit> {
        val cleanBody = body.trim().take(1000)
        if (cleanBody.isBlank()) return Result.failure(IllegalArgumentException("الرسالة فارغة"))
        val cleanSender = senderName.trim().ifBlank { "عضو متن" }.take(40)
            .let { if (it.length < 2) "عضو متن" else it }
        val msgId = newValidId("msg")

        return runCatchingMutation(OperationType.CREATE, "communities/$communityId/messages/$msgId") {
            val uid = requireUserId()
            val payload = mapOf(
                "communityId" to communityId,
                "senderId" to uid,
                "senderName" to cleanSender,
                "body" to cleanBody,
                "channel" to channel.trim().ifBlank { "عام" }.take(40),
                "chapterNumber" to chapterNumber.coerceIn(0L, 10000L),
                "replyToSnippet" to replyToSnippet?.trim()?.take(140),
                "pinned" to false,
                "visibility" to "public",
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            db.collection("communities").document(communityId)
                .collection("messages").document(msgId)
                .set(payload).await()
            awardProgressPoints(uid, pointsDelta = 1L)
        }
    }

    suspend fun togglePinCommunityMessage(communityId: String, message: CommunityMessage): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "communities/$communityId/messages/${message.id}") {
            requireUserId()
            db.collection("communities").document(communityId)
                .collection("messages").document(message.id)
                .update(mapOf("pinned" to !message.pinned))
                .await()
        }

    fun observeDirectMessages(threadId: String, currentUserId: String): Flow<List<DirectMessage>> = flow {
        if (isGuestSession(currentUserId)) {
            emit(emptyList())
            return@flow
        }
        val path = "dm_threads/$threadId/messages"
        emitAll(
            db.collection("dm_threads").document(threadId)
                .collection("messages")
                .whereArrayContains("participantIds", currentUserId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DirectMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, currentUserId)
                    emit(emptyList())
                }
        )
    }

    suspend fun sendDirectMessage(
        threadId: String,
        senderName: String,
        recipientId: String,
        body: String,
        sharedNovelTitle: String? = null
    ): Result<Unit> {
        val cleanBody = body.trim().take(1000)
        if (cleanBody.isBlank()) return Result.failure(IllegalArgumentException("الرسالة فارغة"))
        val cleanSender = senderName.trim().ifBlank { "عضو متن" }.take(40)
            .let { if (it.length < 2) "عضو متن" else it }
        val msgId = newValidId("dm")

        return runCatchingMutation(OperationType.CREATE, "dm_threads/$threadId/messages/$msgId") {
            val uid = requireUserId()
            val payload = mapOf(
                "threadId" to threadId,
                "participantIds" to listOf(uid, recipientId),
                "senderId" to uid,
                "senderName" to cleanSender,
                "recipientId" to recipientId,
                "body" to cleanBody,
                "sharedNovelTitle" to sharedNovelTitle?.trim()?.take(120),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            db.collection("dm_threads").document(threadId)
                .collection("messages").document(msgId)
                .set(payload).await()
        }
    }

    suspend fun submitContentReport(
        targetType: String,
        targetId: String,
        reason: String,
        details: String
    ): Result<Unit> {
        val reportId = newValidId("rep")
        val safeType = if (targetType in listOf("novel", "community_msg", "live_session", "user", "copyright")) targetType else "novel"
        return runCatchingMutation(OperationType.CREATE, "reports/$reportId") {
            val uid = requireUserId()
            val payload = mapOf(
                "reporterId" to uid,
                "targetType" to safeType,
                "targetId" to targetId.take(128),
                "reason" to reason.trim().ifBlank { "محتوى مخالف" }.take(80),
                "details" to details.trim().take(1000),
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("reports").document(reportId).set(payload).await()
        }
    }

    // --- LIVE BROADCASTS (AUDIO-ONLY) ---
    fun observeLiveTunerSessions(): Flow<List<LiveTunerSession>> = flow {
        if (isGuestSession()) {
            emit(emptyList())
            return@flow
        }
        val path = "live_tuner_sessions"
        emitAll(
            db.collection("live_tuner_sessions")
                .whereEqualTo("liveActive", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LiveTunerSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, auth.currentUser?.uid)
                    throw error
                }
        )
    }

    fun observeUpcomingLiveSessions(): Flow<List<LiveTunerSession>> = flow {
        if (isGuestSession()) {
            emit(emptyList())
            return@flow
        }
        val path = "live_tuner_sessions"
        emitAll(
            db.collection("live_tuner_sessions")
                .whereGreaterThan("scheduledAtMillis", 0L)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LiveTunerSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).filter { !it.liveActive }.sortedBy { it.scheduledAtMillis }
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, auth.currentUser?.uid)
                    emit(emptyList())
                }
        )
    }

    suspend fun startLiveTunerSession(
        hostName: String,
        novelTitle: String,
        readingExcerpt: String,
        streamCategory: String,
        frequencyLabel: String,
        ambientPresetKey: String,
        isRecorded: Boolean
    ): Result<String> {
        val sessionId = newValidId("live")
        val cleanHost = hostName.trim().ifBlank { "قارئ متن" }.take(40)
            .let { if (it.length < 2) "قارئ متن" else it }
        val cleanNovel = novelTitle.trim().ifBlank { "جلسة قراءة مفتوحة" }.take(120)

        val result = runCatchingMutation(OperationType.CREATE, "live_tuner_sessions/$sessionId") {
            val uid = requireUserId()
            val payload = mapOf(
                "hostId" to uid,
                "hostName" to cleanHost,
                "novelTitle" to cleanNovel,
                "readingExcerpt" to readingExcerpt.trim().take(2000),
                "streamCategory" to streamCategory.trim().ifBlank { "قراءة رواية" }.take(40),
                "frequencyLabel" to frequencyLabel.take(24),
                "ambientPreset" to ambientPresetKey.take(30),
                "listenersCount" to 1L,
                "liveActive" to true,
                "chatEnabled" to true,
                "scheduledAtMillis" to 0L,
                "isRecorded" to isRecorded,
                "raisedHandsCount" to 0L,
                "ratingSum" to 0.0,
                "ratingCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("live_tuner_sessions").document(sessionId).set(payload).await()
        }
        return if (result.isSuccess) Result.success(sessionId) else Result.failure(result.exceptionOrNull()!!)
    }

    suspend fun scheduleLiveSession(
        hostName: String,
        novelTitle: String,
        streamCategory: String,
        scheduledAtMillis: Long,
        isRecorded: Boolean
    ): Result<String> {
        val sessionId = newValidId("sched")
        val cleanHost = hostName.trim().ifBlank { "قارئ متن" }.take(40)
            .let { if (it.length < 2) "قارئ متن" else it }
        val cleanNovel = novelTitle.trim().ifBlank { "أمسية أدبية مجدولة" }.take(120)
        val result = runCatchingMutation(OperationType.CREATE, "live_tuner_sessions/$sessionId") {
            val uid = requireUserId()
            val payload = mapOf(
                "hostId" to uid,
                "hostName" to cleanHost,
                "novelTitle" to cleanNovel,
                "readingExcerpt" to "بث مجدول في متن — استمع إلى القراءة والنقاش الأدبي.",
                "streamCategory" to streamCategory.trim().ifBlank { "أمسية أدبية" }.take(40),
                "frequencyLabel" to "LIVE",
                "ambientPreset" to "rain",
                "listenersCount" to 0L,
                "liveActive" to false,
                "chatEnabled" to true,
                "scheduledAtMillis" to scheduledAtMillis.coerceAtLeast(1L),
                "isRecorded" to isRecorded,
                "raisedHandsCount" to 0L,
                "ratingSum" to 0.0,
                "ratingCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("live_tuner_sessions").document(sessionId).set(payload).await()
        }
        return if (result.isSuccess) Result.success(sessionId) else Result.failure(result.exceptionOrNull()!!)
    }

    suspend fun stopLiveTunerSession(sessionId: String): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "live_tuner_sessions/$sessionId") {
            requireUserId()
            db.collection("live_tuner_sessions").document(sessionId).update(
                mapOf(
                    "liveActive" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun toggleLiveChatEnabled(sessionId: String, enabled: Boolean): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "live_tuner_sessions/$sessionId") {
            requireUserId()
            db.collection("live_tuner_sessions").document(sessionId).update(
                mapOf(
                    "chatEnabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun tuneIntoSession(sessionId: String): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "live_tuner_sessions/$sessionId") {
            val uid = requireUserId()
            val sessionRef = db.collection("live_tuner_sessions").document(sessionId)
            val listenerRef = sessionRef.collection("listeners").document(uid)
            db.runTransaction { transaction ->
                val session = transaction.get(sessionRef)
                val listener = transaction.get(listenerRef)
                check(session.exists() && session.getBoolean("liveActive") == true) {
                    "هذه الجلسة ليست مباشرة حالياً."
                }
                if (!listener.exists()) {
                    transaction.set(
                        listenerRef,
                        mapOf("userId" to uid, "sessionId" to sessionId, "createdAt" to FieldValue.serverTimestamp())
                    )
                    transaction.update(
                        sessionRef,
                        mapOf(
                            "listenersCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
        }

    fun observeLiveChat(sessionId: String): Flow<List<LiveChatMessage>> = flow {
        if (isGuestSession()) {
            emit(emptyList())
            return@flow
        }
        val path = "live_tuner_sessions/$sessionId/chat"
        emitAll(
            db.collection("live_tuner_sessions").document(sessionId)
                .collection("chat")
                .whereEqualTo("sessionId", sessionId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LiveChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, auth.currentUser?.uid)
                    emit(emptyList())
                }
        )
    }

    suspend fun sendLiveChatOrRaiseHand(
        sessionId: String,
        senderName: String,
        body: String,
        raiseHandSignal: Boolean
    ): Result<Unit> {
        val msgId = newValidId("lc")
        val cleanBody = if (raiseHandSignal && body.isBlank()) "رفع اليد للإجابة على سؤال المضيف" else body.trim().take(500)
        if (cleanBody.isBlank()) return Result.failure(IllegalArgumentException("أدخل نص التعليق"))
        val cleanSender = senderName.trim().ifBlank { "مستمع متن" }.take(40)
            .let { if (it.length < 2) "مستمع متن" else it }

        return runCatchingMutation(OperationType.CREATE, "live_tuner_sessions/$sessionId/chat/$msgId") {
            val uid = requireUserId()
            val sessionRef = db.collection("live_tuner_sessions").document(sessionId)
            val chatRef = sessionRef.collection("chat").document(msgId)
            if (raiseHandSignal) {
                val handRef = sessionRef.collection("raised_hands").document(uid)
                db.runTransaction { transaction ->
                    val session = transaction.get(sessionRef)
                    val hand = transaction.get(handRef)
                    check(session.exists() && session.getBoolean("liveActive") == true) {
                        "هذه الجلسة ليست مباشرة حالياً."
                    }
                    transaction.set(
                        chatRef,
                        mapOf(
                            "sessionId" to sessionId,
                            "senderId" to uid,
                            "senderName" to cleanSender,
                            "body" to cleanBody,
                            "raiseHandSignal" to true,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    if (!hand.exists()) {
                        transaction.set(
                            handRef,
                            mapOf("userId" to uid, "sessionId" to sessionId, "createdAt" to FieldValue.serverTimestamp())
                        )
                        transaction.update(
                            sessionRef,
                            mapOf(
                                "raisedHandsCount" to FieldValue.increment(1L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }.await()
            } else {
                chatRef.set(
                    mapOf(
                        "sessionId" to sessionId,
                        "senderId" to uid,
                        "senderName" to cleanSender,
                        "body" to cleanBody,
                        "raiseHandSignal" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
    }

    suspend fun rateLiveSession(sessionId: String, stars: Int): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "live_tuner_sessions/$sessionId") {
            val uid = requireUserId()
            val safeStars = stars.coerceIn(1, 5)
            val sessionRef = db.collection("live_tuner_sessions").document(sessionId)
            val ratingRef = sessionRef.collection("ratings").document(uid)
            db.runTransaction { transaction ->
                val session = transaction.get(sessionRef)
                val rating = transaction.get(ratingRef)
                check(session.exists()) { "الجلسة غير موجودة." }
                if (!rating.exists()) {
                    val currentSum = (session.get("ratingSum") as? Number)?.toDouble() ?: 0.0
                    val currentCount = (session.get("ratingCount") as? Number)?.toLong() ?: 0L
                    transaction.set(
                        ratingRef,
                        mapOf(
                            "userId" to uid,
                            "sessionId" to sessionId,
                            "stars" to safeStars,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    transaction.update(
                        sessionRef,
                        mapOf(
                            "ratingSum" to currentSum + safeStars.toDouble(),
                            "ratingCount" to currentCount + 1L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
        }

    // --- HELPERS ---
    private suspend fun runCatchingMutation(
        operationType: OperationType,
        path: String,
        block: suspend () -> Unit
    ): Result<Unit> = try {
        block()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, operationType, path)
        Result.failure(e)
    }

    private fun unwrapAndLog(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String?
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}

private fun LocalNovelEntity.toDomainNovel(): Novel = Novel(
    id = id,
    authorId = authorId,
    authorName = authorName,
    title = title,
    synopsis = synopsis,
    workType = workType,
    genre = genre,
    genres = genresCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.ifEmpty { listOf(genre) },
    customTags = customTags,
    ageRating = ageRating,
    status = status,
    coverKey = coverKey,
    customCoverUri = customCoverUri,
    downloadPolicy = downloadPolicy,
    published = published,
    antiCopyProtected = antiCopyProtected,
    wordCount = wordCount,
    chapterCount = chapterCount,
    likesCount = likesCount,
    ratingSum = ratingSum,
    ratingCount = ratingCount,
    hasAudioNarration = hasAudioNarration,
    curatedLocal = curatedLocal
)

private fun LocalChapterEntity.toDomainChapter(): Chapter = Chapter(
    id = id,
    novelId = novelId,
    authorId = authorId,
    chapterNumber = chapterNumber,
    title = title,
    content = content,
    published = published,
    antiCopyProtected = antiCopyProtected,
    wordCount = wordCount,
    charsPerPage = charsPerPage,
    hasAudio = hasAudio,
    localAudioPath = localAudioPath
)
