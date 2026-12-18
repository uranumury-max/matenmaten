package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "local_reader_notes")
data class LocalReaderNoteEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val novelId: String,
    val novelTitle: String,
    val chapterNumber: Long,
    val tag: String,
    val content: String,
    val synced: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "local_writer_ideas")
data class LocalWriterIdeaEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val content: String,
    val novelId: String? = null,
    val folder: String = "أفكار",
    val tags: String = "",
    val linkUrl: String? = null,
    val imageUri: String? = null,
    val voicePath: String? = null,
    val converted: Boolean = false,
    val synced: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "local_novels")
data class LocalNovelEntity(
    @PrimaryKey val id: String,
    val authorId: String,
    val authorName: String,
    val title: String,
    val synopsis: String,
    val workType: String = "رواية",
    val genre: String,
    val genresCsv: String = "",
    val customTags: String = "",
    val ageRating: String = "all",
    val status: String = "مستمرة",
    val coverKey: String,
    val customCoverUri: String? = null,
    val downloadPolicy: String = "both",
    val published: Boolean,
    val antiCopyProtected: Boolean,
    val wordCount: Long,
    val chapterCount: Long,
    val likesCount: Long,
    val ratingSum: Double = 0.0,
    val ratingCount: Long = 0L,
    val hasAudioNarration: Boolean = false,
    val curatedLocal: Boolean = false,
    val synced: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "local_chapters")
data class LocalChapterEntity(
    @PrimaryKey val id: String,
    val novelId: String,
    val authorId: String,
    val chapterNumber: Long,
    val title: String,
    val content: String,
    val published: Boolean,
    val antiCopyProtected: Boolean,
    val wordCount: Long,
    val charsPerPage: Long = 1200L,
    val hasAudio: Boolean = false,
    val localAudioPath: String? = null,
    val synced: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "local_reading_progress", primaryKeys = ["userId", "novelId"])
data class LocalReadingProgressEntity(
    val userId: String,
    val novelId: String,
    val chapterNumber: Long,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "local_downloaded_works", primaryKeys = ["userId", "novelId"])
data class LocalDownloadedWorkEntity(
    val userId: String,
    val novelId: String,
    val textDownloaded: Boolean = false,
    val audioDownloaded: Boolean = false,
    val localAudioFilePath: String? = null,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "local_book_shelf", primaryKeys = ["userId", "novelId"])
data class LocalBookShelfEntity(
    val userId: String,
    val novelId: String,
    val shelfType: String, // TBR, READING, READ
    val bookmarkChapter: Long = 1L,
    val highlightText: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "local_character_nodes")
data class LocalCharacterNodeEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val novelId: String,
    val name: String,
    val roleInStory: String,
    val relationships: String,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "local_notifications")
data class LocalNotificationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val category: String,
    val title: String,
    val body: String,
    val read: Boolean = false,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "local_live_reminders", primaryKeys = ["userId", "sessionId"])
data class LocalLiveReminderEntity(
    val userId: String,
    val sessionId: String,
    val title: String,
    val hostName: String,
    val scheduledAtMillis: Long,
    val updatedAtMillis: Long = System.currentTimeMillis()
)
