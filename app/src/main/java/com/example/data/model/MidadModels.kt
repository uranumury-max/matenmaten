package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class UiLanguage(val code: String, val labelAr: String, val labelEn: String) {
    AR("ar", "العربية", "Arabic"),
    EN("en", "الإنجليزية", "English")
}

enum class MidadTab(val route: String, val labelAr: String, val labelEn: String) {
    READ("read", "اقرأ", "Read"),
    WRITE("write", "اكتب", "Write"),
    EXPLORE("explore", "تصفّح", "Discover"),
    COMMUNITIES("communities", "الدردشات والمجتمعات", "Communities"),
    LEADERBOARD("leaderboard", "قائمة الصدارة", "Leaderboard"),
    TUNER("live", "البث المباشر LIVE", "LIVE")
}

enum class AppOverlayDestination {
    NONE,
    PROFILE_SETTINGS,
    ACHIEVEMENTS,
    NOTIFICATIONS,
    ECOSYSTEM_HUB
}

enum class AmbientPreset(val key: String, val labelAr: String, val labelEn: String, val subtitleAr: String) {
    SILENCE("silence", "صمت تام", "Silence", "بلا خلفية صوتية"),
    RAIN("rain", "مطر هادئ", "Gentle Rain", "زخات مطر ناعمة على زجاج المكتبة"),
    FIREPLACE("fireplace", "موقد الحبر", "Fireplace", "دفء الخشب المشتعل بهدوء"),
    DESERT_WIND("desert_wind", "نسيم الليل", "Night Breeze", "هواء ليلي لطيف يصفّي الذهن"),
    QUILL_WHISPER("quill_whisper", "همس الورق", "Paper Whisper", "إيقاع هادئ لاحتكاك القلم بالرقاع")
}

enum class WorkAgeRating(
    val key: String,
    val labelAr: String,
    val labelEn: String,
    val minAge: Int
) {
    ALL("all", "جميع الأعمار", "All Ages", 0),
    TEEN("teen", "+13 يافعين", "Teen 13+", 13),
    MATURE("mature", "+18 بالغين", "Mature 18+", 18)
}

object LiteraryCatalog {
    val workTypes = listOf(
        "رواية",
        "قصة قصيرة",
        "سلسلة قصصية",
        "شعر",
        "خواطر",
        "اقتباسات",
        "مقال",
        "مسرحية",
        "سيرة ذاتية",
        "كتاب فكري وثقافي",
        "أخرى"
    )

    val genres = listOf(
        "الكل",
        "رعب",
        "خيال علمي",
        "فانتازيا",
        "غموض وتحقيق",
        "دراما",
        "رومانسية",
        "فلسفي/فكري",
        "تاريخي",
        "واقعي",
        "كوميديا",
        "شعر/خواطر",
        "أدب"
    )

    val writableGenres = genres.filter { it != "الكل" }

    val moods = listOf(
        "غموض وتحقيق",
        "فلسفي/فكري",
        "فانتازيا",
        "خيال علمي",
        "شعر/خواطر",
        "رومانسية",
        "دراما",
        "رعب"
    )
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val penName: String = "",
    val role: String = "both",
    val darkMode: Boolean = false,
    val bio: String = "",
    val specialties: String = "القراءة والكتابة الإبداعية",
    val avatarUri: String? = null,
    val coverKey: String = "desert_ink",
    val publicVisible: Boolean = true,
    val minorSafetyMode: Boolean = false,
    val birthYear: Long = 0L,
    val ageVerificationSource: String = "",
    val wordsWritten: Long = 0L,
    val chaptersRead: Long = 0L,
    val points: Long = 0L,
    val reputation: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val penName: String = "",
    val role: String = "both",
    val wordsWritten: Long = 0L,
    val chaptersRead: Long = 0L,
    val points: Long = 0L,
    val reputation: Long = 0L,
    val reviewsCount: Long = 0L,
    val publicVisible: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReaderNote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val novelId: String = "",
    val novelTitle: String = "",
    val chapterNumber: Long = 1L,
    val tag: String = "ملاحظة",
    val content: String = "",
    val synced: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WriterIdea(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val novelId: String? = null,
    val folder: String = "أفكار",
    val tags: String = "",
    val linkUrl: String? = null,
    val imageUri: String? = null,
    val voicePath: String? = null,
    val converted: Boolean = false,
    val synced: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Novel(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val title: String = "",
    val synopsis: String = "",
    val workType: String = "رواية",
    val genre: String = "أدب",
    val genres: List<String> = emptyList(),
    val customTags: String = "",
    val ageRating: String = "all", // all, teen, mature
    val status: String = "مستمرة",
    val language: String = "العربية",
    val coverKey: String = "desert_ink",
    val customCoverUri: String? = null,
    val copyrightNotice: String = "جميع الحقوق محفوظة للمؤلف",
    val downloadPolicy: String = "both", // both, text, audio, none
    val expectedChapters: Long = 10L,
    val published: Boolean = false,
    val antiCopyProtected: Boolean = false,
    val wordCount: Long = 0L,
    val chapterCount: Long = 0L,
    val likesCount: Long = 0L,
    val ratingSum: Double = 0.0,
    val ratingCount: Long = 0L,
    val hasAudioNarration: Boolean = false,
    @get:PropertyName("isCuratedLocal") @PropertyName("isCuratedLocal")
    val curatedLocal: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val averageRating: Double
        get() = if (ratingCount > 0L) ratingSum / ratingCount.toDouble() else 0.0

    val allGenres: List<String>
        get() = if (genres.isNotEmpty()) genres else listOf(genre)
}

@Keep
@IgnoreExtraProperties
data class Chapter(
    @DocumentId val id: String = "",
    val novelId: String = "",
    val authorId: String = "",
    val chapterNumber: Long = 1L,
    val title: String = "",
    val content: String = "",
    val published: Boolean = false,
    val antiCopyProtected: Boolean = false,
    val wordCount: Long = 0L,
    val charsPerPage: Long = 1200L,
    val hasAudio: Boolean = false,
    val localAudioPath: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorkReview(
    @DocumentId val id: String = "",
    val novelId: String = "",
    val reviewerId: String = "",
    val reviewerName: String = "",
    val stars: Long = 5L,
    val reviewText: String = "",
    val authorReply: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityMessage(
    @DocumentId val id: String = "",
    val communityId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val body: String = "",
    val channel: String = "عام",
    val chapterNumber: Long = 0L, // > 0 triggers Spoiler Guard in chapter rooms
    val replyToSnippet: String? = null,
    val pinned: Boolean = false,
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DirectMessage(
    @DocumentId val id: String = "",
    val threadId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val recipientId: String = "",
    val body: String = "",
    val sharedNovelTitle: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveTunerSession(
    @DocumentId val id: String = "",
    val hostId: String = "",
    val hostName: String = "",
    val novelTitle: String = "",
    val readingExcerpt: String = "",
    val streamCategory: String = "قراءة رواية",
    val frequencyLabel: String = "LIVE",
    val ambientPreset: String = AmbientPreset.RAIN.key,
    val listenersCount: Long = 1L,
    val liveActive: Boolean = true,
    val chatEnabled: Boolean = true,
    val scheduledAtMillis: Long = 0L,
    val isRecorded: Boolean = true,
    val raisedHandsCount: Long = 0L,
    val ratingSum: Double = 0.0,
    val ratingCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveChatMessage(
    @DocumentId val id: String = "",
    val sessionId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val body: String = "",
    val raiseHandSignal: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class CommunityRoom(
    val id: String,
    val name: String,
    val description: String,
    val category: String,
    val activeMembersLabel: String,
    val isTemporary: Boolean = false,
    val linkedNovelId: String? = null
)

data class DownloadedWorkState(
    val novelId: String,
    val textDownloaded: Boolean = false,
    val audioDownloaded: Boolean = false,
    val localAudioFilePath: String? = null
)

data class ShelfEntry(
    val novelId: String,
    val shelfType: String, // TBR, READING, READ
    val bookmarkChapter: Long = 1L,
    val highlightText: String = ""
)

data class CharacterNode(
    val id: String,
    val novelId: String,
    val name: String,
    val roleInStory: String,
    val relationships: String
)

data class NotificationItem(
    val id: String,
    val category: String,
    val title: String,
    val body: String,
    val timestampMillis: Long,
    val read: Boolean = false
)

data class AiSpellingSuggestion(
    val original: String,
    val suggestion: String,
    val reason: String
)

data class LiteraryContest(
    val id: String,
    val title: String,
    val category: String,
    val deadlineLabel: String,
    val rulesSummary: String,
    val juryLabel: String
)

val DefaultCommunityRooms = listOf(
    CommunityRoom(
        id = "club_arabic_novel",
        name = "نادي الرواية العربية",
        description = "مناقشات فصلية حول الحبكة وبناء الشخصيات واللغة السردية.",
        category = "روايات",
        activeMembersLabel = "نادي رئيسي"
    ),
    CommunityRoom(
        id = "ink_and_mystery",
        name = "محبرة الغموض والنظريات",
        description = "مساحة مفتوحة لتبادل نظرية الأسبوع وتحليل الرموز الخفية بين الفصول.",
        category = "نقد ونظريات",
        activeMembersLabel = "تحليلات"
    ),
    CommunityRoom(
        id = "writers_craft",
        name = "ورشة صنعة الكاتب",
        description = "مشاركة المسودات الأولى، معالجة قفلة الكاتب، وتجارب الأسلوب.",
        category = "كتابة",
        activeMembersLabel = "ورشة حية"
    ),
    CommunityRoom(
        id = "fusha_poetry",
        name = "مجلس الشعر والبيان",
        description = "قراءات شعرية وبلاغية ومقتطفات من الأدب الكلاسيكي والمعاصر.",
        category = "شعر",
        activeMembersLabel = "بيان"
    ),
    CommunityRoom(
        id = "philosophy_circle",
        name = "صالون الفكر والفلسفة",
        description = "مناقشة الكتب الفكرية والمقالات والأسئلة الوجودية في الأدب.",
        category = "فلسفة",
        activeMembersLabel = "حوار"
    )
)

val ActiveLiteraryContests: List<LiteraryContest> = emptyList()
