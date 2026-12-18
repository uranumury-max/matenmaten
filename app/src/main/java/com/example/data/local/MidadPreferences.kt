package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AmbientPreset
import com.example.data.model.UiLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.matnDataStore by preferencesDataStore(name = "matn_prefs")

enum class ThemeModePreference(val key: String, val labelAr: String, val labelEn: String) {
    SYSTEM("system", "تلقائي", "System"),
    LIGHT("light", "نهاري", "Light"),
    DARK("dark", "ليلي", "Dark")
}

data class ReaderEngineSettings(
    val fontFamilyKey: String = "amiri", // amiri, noto_naskh, cairo
    val fontSizeSp: Float = 20f,
    val lineSpacing: Float = 1.72f,
    val marginDp: Float = 20f,
    val alignmentKey: String = "right", // right, justify, center
    val paperMode: Int = 0, // 0 = theme, 1 = paper sepia, 2 = night
    val pagedMode: Boolean = false,
    val keepScreenAwake: Boolean = false,
    val oneHandedMode: Boolean = false
)

data class NotificationSettings(
    val quietHoursEnabled: Boolean = false,
    val batchSimilar: Boolean = true,
    val liveReminders: Boolean = true,
    val chaptersAndWorks: Boolean = true,
    val communityAndReplies: Boolean = true
)

class MidadPreferences(private val context: Context) {
    private object Keys {
        val PENDING_PEN_NAME = stringPreferencesKey("pending_pen_name")
        val PENDING_BIRTH_YEAR = intPreferencesKey("pending_birth_year")
        val PENDING_AGE_SOURCE = stringPreferencesKey("pending_age_source")
        val GUEST_SESSION_ACTIVE = booleanPreferencesKey("guest_session_active")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val UI_LANGUAGE = stringPreferencesKey("ui_language")
        val CUSTOM_BG_URI = stringPreferencesKey("custom_bg_uri")
        val AMBIENT_PRESET = stringPreferencesKey("ambient_preset")
        val AMBIENT_PLAYING = booleanPreferencesKey("ambient_playing")

        // Reader engine
        val READER_FONT_FAMILY = stringPreferencesKey("reader_font_family")
        val READER_FONT_SIZE = floatPreferencesKey("reader_font_size")
        val READER_LINE_SPACING = floatPreferencesKey("reader_line_spacing")
        val READER_MARGIN_DP = floatPreferencesKey("reader_margin_dp")
        val READER_ALIGNMENT = stringPreferencesKey("reader_alignment")
        val READER_PAPER_MODE = intPreferencesKey("reader_paper_mode")
        val READER_PAGED_MODE = booleanPreferencesKey("reader_paged_mode")
        val READER_KEEP_AWAKE = booleanPreferencesKey("reader_keep_awake")
        val READER_ONE_HANDED = booleanPreferencesKey("reader_one_handed")

        // Notifications
        val NOTIF_QUIET_HOURS = booleanPreferencesKey("notif_quiet_hours")
        val NOTIF_BATCH = booleanPreferencesKey("notif_batch")
        val NOTIF_LIVE = booleanPreferencesKey("notif_live")
        val NOTIF_CHAPTERS = booleanPreferencesKey("notif_chapters")
        val NOTIF_COMMUNITY = booleanPreferencesKey("notif_community")
    }

    val pendingPenNameFlow: Flow<String> = context.matnDataStore.data.map { prefs ->
        prefs[Keys.PENDING_PEN_NAME].orEmpty()
    }

    val pendingBirthYearFlow: Flow<Int> = context.matnDataStore.data.map { prefs ->
        prefs[Keys.PENDING_BIRTH_YEAR] ?: 0
    }

    val pendingAgeSourceFlow: Flow<String> = context.matnDataStore.data.map { prefs ->
        prefs[Keys.PENDING_AGE_SOURCE].orEmpty()
    }

    val guestSessionActiveFlow: Flow<Boolean> = context.matnDataStore.data.map { prefs ->
        prefs[Keys.GUEST_SESSION_ACTIVE] ?: false
    }

    val themeModeFlow: Flow<ThemeModePreference> = context.matnDataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE] ?: ThemeModePreference.SYSTEM.key
        ThemeModePreference.entries.firstOrNull { it.key == raw } ?: ThemeModePreference.SYSTEM
    }

    val uiLanguageFlow: Flow<UiLanguage> = context.matnDataStore.data.map { prefs ->
        val raw = prefs[Keys.UI_LANGUAGE] ?: UiLanguage.AR.code
        UiLanguage.entries.firstOrNull { it.code == raw } ?: UiLanguage.AR
    }

    val customBgUriFlow: Flow<String?> = context.matnDataStore.data.map { prefs ->
        prefs[Keys.CUSTOM_BG_URI]?.takeIf { it.isNotBlank() }
    }

    val ambientPresetFlow: Flow<AmbientPreset> = context.matnDataStore.data.map { prefs ->
        val raw = prefs[Keys.AMBIENT_PRESET] ?: AmbientPreset.RAIN.key
        AmbientPreset.entries.firstOrNull { it.key == raw } ?: AmbientPreset.RAIN
    }

    val ambientPlayingFlow: Flow<Boolean> = context.matnDataStore.data.map { prefs ->
        prefs[Keys.AMBIENT_PLAYING] ?: false
    }

    val readerSettingsFlow: Flow<ReaderEngineSettings> = context.matnDataStore.data.map { prefs ->
        ReaderEngineSettings(
            fontFamilyKey = prefs[Keys.READER_FONT_FAMILY] ?: "amiri",
            fontSizeSp = (prefs[Keys.READER_FONT_SIZE] ?: 20f).coerceIn(14f, 30f),
            lineSpacing = (prefs[Keys.READER_LINE_SPACING] ?: 1.72f).coerceIn(1.25f, 2.3f),
            marginDp = (prefs[Keys.READER_MARGIN_DP] ?: 20f).coerceIn(8f, 36f),
            alignmentKey = prefs[Keys.READER_ALIGNMENT] ?: "right",
            paperMode = prefs[Keys.READER_PAPER_MODE] ?: 0,
            pagedMode = prefs[Keys.READER_PAGED_MODE] ?: false,
            keepScreenAwake = prefs[Keys.READER_KEEP_AWAKE] ?: false,
            oneHandedMode = prefs[Keys.READER_ONE_HANDED] ?: false
        )
    }

    val notificationSettingsFlow: Flow<NotificationSettings> = context.matnDataStore.data.map { prefs ->
        NotificationSettings(
            quietHoursEnabled = prefs[Keys.NOTIF_QUIET_HOURS] ?: false,
            batchSimilar = prefs[Keys.NOTIF_BATCH] ?: true,
            liveReminders = prefs[Keys.NOTIF_LIVE] ?: true,
            chaptersAndWorks = prefs[Keys.NOTIF_CHAPTERS] ?: true,
            communityAndReplies = prefs[Keys.NOTIF_COMMUNITY] ?: true
        )
    }

    suspend fun savePendingPenName(penName: String) {
        context.matnDataStore.edit { prefs ->
            prefs[Keys.PENDING_PEN_NAME] = penName.trim()
        }
    }

    suspend fun savePendingBirthYear(birthYear: Int) {
        context.matnDataStore.edit { prefs ->
            prefs[Keys.PENDING_BIRTH_YEAR] = birthYear
        }
    }

    suspend fun savePendingAgeData(birthYear: Int, source: String) {
        context.matnDataStore.edit { prefs ->
            prefs[Keys.PENDING_BIRTH_YEAR] = birthYear
            prefs[Keys.PENDING_AGE_SOURCE] = source
        }
    }

    suspend fun clearPendingAgeData() {
        context.matnDataStore.edit { prefs ->
            prefs[Keys.PENDING_BIRTH_YEAR] = 0
            prefs[Keys.PENDING_AGE_SOURCE] = ""
        }
    }

    suspend fun setGuestSessionActive(active: Boolean) {
        context.matnDataStore.edit { prefs ->
            prefs[Keys.GUEST_SESSION_ACTIVE] = active
        }
    }

    suspend fun setThemeMode(mode: ThemeModePreference) {
        context.matnDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.key
        }
    }

    suspend fun setUiLanguage(language: UiLanguage) {
        context.matnDataStore.edit { prefs ->
            prefs[Keys.UI_LANGUAGE] = language.code
        }
    }

    suspend fun setCustomBackgroundUri(uri: String?) {
        context.matnDataStore.edit { prefs ->
            if (uri.isNullOrBlank()) prefs.remove(Keys.CUSTOM_BG_URI)
            else prefs[Keys.CUSTOM_BG_URI] = uri
        }
    }

    suspend fun setAmbientState(preset: AmbientPreset, playing: Boolean) {
        context.matnDataStore.edit { prefs ->
            prefs[Keys.AMBIENT_PRESET] = preset.key
            prefs[Keys.AMBIENT_PLAYING] = playing
        }
    }

    suspend fun updateReaderSettings(transform: (ReaderEngineSettings) -> ReaderEngineSettings) {
        context.matnDataStore.edit { prefs ->
            val current = ReaderEngineSettings(
                fontFamilyKey = prefs[Keys.READER_FONT_FAMILY] ?: "amiri",
                fontSizeSp = prefs[Keys.READER_FONT_SIZE] ?: 20f,
                lineSpacing = prefs[Keys.READER_LINE_SPACING] ?: 1.72f,
                marginDp = prefs[Keys.READER_MARGIN_DP] ?: 20f,
                alignmentKey = prefs[Keys.READER_ALIGNMENT] ?: "right",
                paperMode = prefs[Keys.READER_PAPER_MODE] ?: 0,
                pagedMode = prefs[Keys.READER_PAGED_MODE] ?: false,
                keepScreenAwake = prefs[Keys.READER_KEEP_AWAKE] ?: false,
                oneHandedMode = prefs[Keys.READER_ONE_HANDED] ?: false
            )
            val next = transform(current)
            prefs[Keys.READER_FONT_FAMILY] = next.fontFamilyKey
            prefs[Keys.READER_FONT_SIZE] = next.fontSizeSp
            prefs[Keys.READER_LINE_SPACING] = next.lineSpacing
            prefs[Keys.READER_MARGIN_DP] = next.marginDp
            prefs[Keys.READER_ALIGNMENT] = next.alignmentKey
            prefs[Keys.READER_PAPER_MODE] = next.paperMode
            prefs[Keys.READER_PAGED_MODE] = next.pagedMode
            prefs[Keys.READER_KEEP_AWAKE] = next.keepScreenAwake
            prefs[Keys.READER_ONE_HANDED] = next.oneHandedMode
        }
    }

    suspend fun updateNotificationSettings(transform: (NotificationSettings) -> NotificationSettings) {
        context.matnDataStore.edit { prefs ->
            val current = NotificationSettings(
                quietHoursEnabled = prefs[Keys.NOTIF_QUIET_HOURS] ?: false,
                batchSimilar = prefs[Keys.NOTIF_BATCH] ?: true,
                liveReminders = prefs[Keys.NOTIF_LIVE] ?: true,
                chaptersAndWorks = prefs[Keys.NOTIF_CHAPTERS] ?: true,
                communityAndReplies = prefs[Keys.NOTIF_COMMUNITY] ?: true
            )
            val next = transform(current)
            prefs[Keys.NOTIF_QUIET_HOURS] = next.quietHoursEnabled
            prefs[Keys.NOTIF_BATCH] = next.batchSimilar
            prefs[Keys.NOTIF_LIVE] = next.liveReminders
            prefs[Keys.NOTIF_CHAPTERS] = next.chaptersAndWorks
            prefs[Keys.NOTIF_COMMUNITY] = next.communityAndReplies
        }
    }
}
