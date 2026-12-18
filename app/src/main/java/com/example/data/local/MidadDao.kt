package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MidadDao {
    // --- Reader Notes ---
    @Query("SELECT * FROM local_reader_notes WHERE userId = :userId ORDER BY updatedAtMillis DESC")
    fun observeReaderNotes(userId: String): Flow<List<LocalReaderNoteEntity>>

    @Query("SELECT * FROM local_reader_notes WHERE userId = :userId AND synced = 0")
    suspend fun getUnsyncedReaderNotes(userId: String): List<LocalReaderNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReaderNote(note: LocalReaderNoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReaderNotes(notes: List<LocalReaderNoteEntity>)

    @Query("DELETE FROM local_reader_notes WHERE id = :noteId AND userId = :userId")
    suspend fun deleteReaderNote(userId: String, noteId: String)

    // --- Writer Ideas / Quick Drafts ---
    @Query("SELECT * FROM local_writer_ideas WHERE userId = :userId ORDER BY updatedAtMillis DESC")
    fun observeWriterIdeas(userId: String): Flow<List<LocalWriterIdeaEntity>>

    @Query("SELECT * FROM local_writer_ideas WHERE userId = :userId AND synced = 0")
    suspend fun getUnsyncedWriterIdeas(userId: String): List<LocalWriterIdeaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWriterIdea(idea: LocalWriterIdeaEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWriterIdeas(ideas: List<LocalWriterIdeaEntity>)

    @Query("DELETE FROM local_writer_ideas WHERE id = :ideaId AND userId = :userId")
    suspend fun deleteWriterIdea(userId: String, ideaId: String)

    // --- Novels & Chapters ---
    @Query("SELECT * FROM local_novels WHERE published = 1 ORDER BY updatedAtMillis DESC")
    fun observeExploreNovels(): Flow<List<LocalNovelEntity>>

    @Query("SELECT * FROM local_novels WHERE authorId = :authorId ORDER BY updatedAtMillis DESC")
    fun observeAuthorNovels(authorId: String): Flow<List<LocalNovelEntity>>

    @Query("DELETE FROM local_novels WHERE curatedLocal = 1")
    suspend fun purgeCuratedNovels()

    @Query("DELETE FROM local_chapters WHERE novelId LIKE 'curated_%'")
    suspend fun purgeCuratedChapters()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNovel(novel: LocalNovelEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNovels(novels: List<LocalNovelEntity>)

    @Query("SELECT * FROM local_chapters WHERE novelId = :novelId ORDER BY chapterNumber ASC")
    fun observeChapters(novelId: String): Flow<List<LocalChapterEntity>>

    @Query("SELECT * FROM local_chapters WHERE novelId = :novelId ORDER BY chapterNumber ASC")
    suspend fun getChaptersOnce(novelId: String): List<LocalChapterEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChapter(chapter: LocalChapterEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChapters(chapters: List<LocalChapterEntity>)

    @Query("DELETE FROM local_chapters WHERE id = :chapterId AND authorId = :authorId")
    suspend fun deleteChapter(authorId: String, chapterId: String)

    // --- Reading Progress ---
    @Query("SELECT * FROM local_reading_progress WHERE userId = :userId ORDER BY updatedAtMillis DESC")
    fun observeReadingProgress(userId: String): Flow<List<LocalReadingProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReadingProgress(progress: LocalReadingProgressEntity)

    // --- Downloads (Text / Audio / Merged) ---
    @Query("SELECT * FROM local_downloaded_works WHERE userId = :userId")
    fun observeDownloadedWorks(userId: String): Flow<List<LocalDownloadedWorkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownloadedWork(entry: LocalDownloadedWorkEntity)

    // --- Reader Shelf (TBR, Reading, Read, Highlights, Bookmarks) ---
    @Query("SELECT * FROM local_book_shelf WHERE userId = :userId ORDER BY updatedAtMillis DESC")
    fun observeBookShelf(userId: String): Flow<List<LocalBookShelfEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookShelf(entry: LocalBookShelfEntity)

    // --- Character Map ---
    @Query("SELECT * FROM local_character_nodes WHERE userId = :userId AND novelId = :novelId ORDER BY updatedAtMillis DESC")
    fun observeCharacterNodes(userId: String, novelId: String): Flow<List<LocalCharacterNodeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCharacterNode(node: LocalCharacterNodeEntity)

    @Query("DELETE FROM local_character_nodes WHERE id = :id AND userId = :userId")
    suspend fun deleteCharacterNode(userId: String, id: String)

    // --- Notifications ---
    @Query("SELECT * FROM local_notifications WHERE userId = :userId ORDER BY timestampMillis DESC")
    fun observeNotifications(userId: String): Flow<List<LocalNotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotification(notification: LocalNotificationEntity)

    @Query("UPDATE local_notifications SET read = 1 WHERE userId = :userId")
    suspend fun markAllNotificationsRead(userId: String)

    // --- Live Reminders ---
    @Query("SELECT * FROM local_live_reminders WHERE userId = :userId ORDER BY scheduledAtMillis ASC")
    fun observeLiveReminders(userId: String): Flow<List<LocalLiveReminderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLiveReminder(reminder: LocalLiveReminderEntity)

    @Query("DELETE FROM local_live_reminders WHERE userId = :userId AND sessionId = :sessionId")
    suspend fun deleteLiveReminder(userId: String, sessionId: String)
}
