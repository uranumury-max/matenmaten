package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiAssistantResult
import com.example.ai.LiteraryAiRepository
import com.example.audio.BackgroundAudioStatus
import com.example.audio.MatnAudioPlaybackService
import com.example.data.local.MidadPreferences
import com.example.data.local.NotificationSettings
import com.example.data.local.ReaderEngineSettings
import com.example.data.local.ThemeModePreference
import com.example.data.model.AmbientPreset
import com.example.data.model.AppOverlayDestination
import com.example.data.model.Chapter
import com.example.data.model.CharacterNode
import com.example.data.model.CommunityMessage
import com.example.data.model.DefaultCommunityRooms
import com.example.data.model.DirectMessage
import com.example.data.model.DownloadedWorkState
import com.example.data.model.LeaderboardEntry
import com.example.data.model.LiveChatMessage
import com.example.data.model.LiveTunerSession
import com.example.data.model.MidadTab
import com.example.data.model.NotificationItem
import com.example.data.model.Novel
import com.example.data.model.ReaderNote
import com.example.data.model.ShelfEntry
import com.example.data.model.UiLanguage
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WorkAgeRating
import com.example.data.model.WorkReview
import com.example.data.model.WriterIdea
import com.example.data.remote.MidadRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

@OptIn(ExperimentalCoroutinesApi::class)
class MidadViewModel(
    private val appContext: Context,
    private val repository: MidadRepository,
    private val aiRepository: LiteraryAiRepository,
    private val preferences: MidadPreferences,
    val currentUserId: String
) : ViewModel() {

    val isGuestMode: Boolean
        get() = currentUserId == "guest_local"

    private val _selectedTab = MutableStateFlow(MidadTab.EXPLORE)
    val selectedTab: StateFlow<MidadTab> = _selectedTab.asStateFlow()

    private val _activeOverlay = MutableStateFlow(AppOverlayDestination.NONE)
    val activeOverlay: StateFlow<AppOverlayDestination> = _activeOverlay.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isMainMenuOpen = MutableStateFlow(false)
    val isMainMenuOpen: StateFlow<Boolean> = _isMainMenuOpen.asStateFlow()

    private val _isDrawerOpen = MutableStateFlow(false)
    val isDrawerOpen: StateFlow<Boolean> = _isDrawerOpen.asStateFlow()

    private val _drawerModeWriter = MutableStateFlow(false)
    val drawerModeWriter: StateFlow<Boolean> = _drawerModeWriter.asStateFlow()

    private val _activeNovel = MutableStateFlow<Novel?>(null)
    val activeNovel: StateFlow<Novel?> = _activeNovel.asStateFlow()

    private val _activeChapterNumber = MutableStateFlow(1L)
    val activeChapterNumber: StateFlow<Long> = _activeChapterNumber.asStateFlow()

    private val _activeCommunityId = MutableStateFlow(DefaultCommunityRooms.first().id)
    val activeCommunityId: StateFlow<String> = _activeCommunityId.asStateFlow()

    private val _activeDmPeerId = MutableStateFlow<String?>(null)
    val activeDmPeerId: StateFlow<String?> = _activeDmPeerId.asStateFlow()

    private val _tunedSessionId = MutableStateFlow<String?>(null)
    val tunedSessionId: StateFlow<String?> = _tunedSessionId.asStateFlow()

    private val _hostedLiveSessionId = MutableStateFlow<String?>(null)
    val hostedLiveSessionId: StateFlow<String?> = _hostedLiveSessionId.asStateFlow()

    private val _recapState = MutableStateFlow<UiState<AiAssistantResult>?>(null)
    val recapState: StateFlow<UiState<AiAssistantResult>?> = _recapState.asStateFlow()

    private val _writerAiState = MutableStateFlow<UiState<AiAssistantResult>?>(null)
    val writerAiState: StateFlow<UiState<AiAssistantResult>?> = _writerAiState.asStateFlow()

    private val _exportedJsonPreview = MutableStateFlow<String?>(null)
    val exportedJsonPreview: StateFlow<String?> = _exportedJsonPreview.asStateFlow()

    // Context-aware UI breathing states
    private val _isScrollingActive = MutableStateFlow(false)
    private val _isTypingFocus = MutableStateFlow(false)
    private val _isReaderChromeVisible = MutableStateFlow(true)
    val isReaderChromeVisible: StateFlow<Boolean> = _isReaderChromeVisible.asStateFlow()

    private var scrollIdleJob: kotlinx.coroutines.Job? = null

    val isEdgeHandlesReceded: StateFlow<Boolean> = combine(
        _isScrollingActive,
        _isTypingFocus,
        _selectedTab,
        _isReaderChromeVisible
    ) { scrolling, typing, tab, readerChrome ->
        scrolling || typing || (tab == MidadTab.READ && !readerChrome)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    // Anti-cheat genuine reading guard
    private var chapterOpenTimeMillis: Long = 0L
    private val rewardedChapters = mutableSetOf<String>()

    val backgroundAudioStatus: StateFlow<BackgroundAudioStatus> = MatnAudioPlaybackService.status

    val themeMode: StateFlow<ThemeModePreference> = preferences.themeModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ThemeModePreference.SYSTEM)

    val uiLanguage: StateFlow<UiLanguage> = preferences.uiLanguageFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiLanguage.AR)

    val customBgUri: StateFlow<String?> = preferences.customBgUriFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val readerSettings: StateFlow<ReaderEngineSettings> = preferences.readerSettingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ReaderEngineSettings())

    val notificationSettings: StateFlow<NotificationSettings> = preferences.notificationSettingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), NotificationSettings())

    val ambientPreset: StateFlow<AmbientPreset> = preferences.ambientPresetFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AmbientPreset.RAIN)

    val ambientPlaying: StateFlow<Boolean> = preferences.ambientPlayingFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val userProfile: StateFlow<UiState<UserProfile?>> = combine(
        repository.observeUserProfile(currentUserId),
        preferences.pendingPenNameFlow,
        preferences.pendingBirthYearFlow,
        preferences.pendingAgeSourceFlow,
        preferences.themeModeFlow
    ) { cloudProfile, guestPenName, guestBirthYear, guestAgeSource, currentTheme ->
        if (isGuestMode) {
            val currentYear = Calendar.getInstance().get(Calendar.YEAR)
            val validYear = if (guestBirthYear in 1920..currentYear) guestBirthYear.toLong() else 0L
            val isMinor = validYear > 0L && (currentYear - validYear.toInt()) < 18
            UiState.Success(
                UserProfile(
                    id = "guest_local",
                    userId = "guest_local",
                    penName = guestPenName.trim().ifBlank { "ضيف متن" },
                    role = "both",
                    darkMode = currentTheme == ThemeModePreference.DARK,
                    minorSafetyMode = isMinor,
                    birthYear = validYear,
                    ageVerificationSource = guestAgeSource
                )
            )
        } else {
            UiState.Success(cloudProfile)
        }
    }
        .catchFirestore("تعذر تحميل الملف الشخصي")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    /**
     * Viewer max allowed age rating derived from birthYear & minorSafetyMode.
     */
    val viewerMaxAge: StateFlow<Int> = userProfile.map { state ->
        val profile = (state as? UiState.Success)?.data
        if (profile == null) 18
        else {
            val currentYear = Calendar.getInstance().get(Calendar.YEAR)
            val age = if (profile.birthYear in 1920L..currentYear.toLong()) {
                currentYear - profile.birthYear.toInt()
            } else 25
            when {
                age < 13 -> 0
                profile.minorSafetyMode || age < 18 -> 13
                else -> 18
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 18)

    val exploreNovels: StateFlow<UiState<List<Novel>>> = combine(
        repository.observeExploreNovels(),
        viewerMaxAge
    ) { list, maxAge ->
        val filtered = list.filter { novel ->
            val ratingMinAge = WorkAgeRating.entries.firstOrNull { it.key == novel.ageRating }?.minAge ?: 0
            novel.authorId == currentUserId || ratingMinAge <= maxAge
        }
        if (_activeNovel.value == null && filtered.isNotEmpty()) {
            _activeNovel.value = filtered.first()
            chapterOpenTimeMillis = System.currentTimeMillis()
        }
        UiState.Success(filtered) as UiState<List<Novel>>
    }
        .catchFirestore("تعذر تحميل المكتبة")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val authorNovels: StateFlow<UiState<List<Novel>>> = repository.observeAuthorNovels(currentUserId)
        .map<List<Novel>, UiState<List<Novel>>> { UiState.Success(it) }
        .catchFirestore("تعذر تحميل أعمالك")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val activeNovelChapters: StateFlow<List<Chapter>> = _activeNovel
        .flatMapLatest { novel ->
            if (novel == null) flowOf(emptyList())
            else repository.observeChaptersForNovel(
                novelId = novel.id,
                isOwnNovel = novel.authorId == currentUserId,
                currentUserId = currentUserId
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeWorkReviews: StateFlow<List<WorkReview>> = combine(_selectedTab, _activeNovel) { tab, novel ->
        if (novel != null && (tab == MidadTab.READ || tab == MidadTab.EXPLORE)) novel.id else null
    }.flatMapLatest { novelId ->
        if (novelId == null) flowOf(emptyList()) else repository.observeWorkReviews(novelId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(0L), emptyList())

    val activeNovelCharacters: StateFlow<List<CharacterNode>> = _activeNovel
        .flatMapLatest { novel ->
            if (novel == null) flowOf(emptyList())
            else repository.observeCharacterNodes(currentUserId, novel.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val readerNotes: StateFlow<List<ReaderNote>> = repository.observeLocalReaderNotes(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val writerIdeas: StateFlow<List<WriterIdea>> = repository.observeLocalWriterIdeas(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val readingProgress: StateFlow<Map<String, Long>> = repository.observeReadingProgress(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    val downloadedWorks: StateFlow<Map<String, DownloadedWorkState>> = repository.observeDownloadedWorks(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    val bookShelf: StateFlow<Map<String, ShelfEntry>> = repository.observeBookShelf(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    val notifications: StateFlow<List<NotificationItem>> = repository.observeNotifications(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val liveReminders: StateFlow<Set<String>> = repository.observeLiveReminders(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    // Lazy load per section: Leaderboard only loads when LEADERBOARD tab is active
    val leaderboard: StateFlow<UiState<List<LeaderboardEntry>>> = _selectedTab
        .flatMapLatest { tab ->
            if (tab != MidadTab.LEADERBOARD) {
                flowOf(UiState.Loading)
            } else {
                repository.observeLeaderboard()
                    .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
                    .catchFirestore("تعذر تحميل قائمة الصدارة")
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(0L), UiState.Loading)

    // Lazy load per section: Community messages only load when COMMUNITIES tab is active
    val communityMessages: StateFlow<UiState<List<CommunityMessage>>> = combine(
        _selectedTab,
        _activeCommunityId
    ) { tab, cid -> if (tab == MidadTab.COMMUNITIES) cid else null }
        .flatMapLatest { cid ->
            if (cid == null) flowOf(UiState.Loading)
            else repository.observeCommunityMessages(cid)
                .map<List<CommunityMessage>, UiState<List<CommunityMessage>>> { UiState.Success(it) }
                .catchFirestore("تعذر تحميل رسائل المجتمع")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(0L), UiState.Loading)

    val directMessages: StateFlow<List<DirectMessage>> = combine(
        _selectedTab,
        _activeDmPeerId
    ) { tab, peerId ->
        if (tab == MidadTab.COMMUNITIES && !peerId.isNullOrBlank()) {
            val ids = listOf(currentUserId, peerId).sorted()
            "${ids[0]}_${ids[1]}"
        } else null
    }.flatMapLatest { threadId ->
        if (threadId == null) flowOf(emptyList())
        else repository.observeDirectMessages(threadId, currentUserId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(0L), emptyList())

    // Lazy load per section: Live broadcasts load only when TUNER tab is active
    val liveTunerSessions: StateFlow<UiState<List<LiveTunerSession>>> = _selectedTab
        .flatMapLatest { tab ->
            if (tab != MidadTab.TUNER) flowOf(UiState.Loading)
            else repository.observeLiveTunerSessions()
                .map<List<LiveTunerSession>, UiState<List<LiveTunerSession>>> { UiState.Success(it) }
                .catchFirestore("تعذر تحميل البث المباشر")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(0L), UiState.Loading)

    val upcomingLiveSessions: StateFlow<List<LiveTunerSession>> = _selectedTab
        .flatMapLatest { tab ->
            if (tab != MidadTab.TUNER) flowOf(emptyList())
            else repository.observeUpcomingLiveSessions()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(0L), emptyList())

    val activeLiveChat: StateFlow<List<LiveChatMessage>> = combine(_selectedTab, _tunedSessionId) { tab, sid ->
        if (tab == MidadTab.TUNER && !sid.isNullOrBlank()) sid else null
    }.flatMapLatest { sid ->
        if (sid == null) flowOf(emptyList()) else repository.observeLiveChat(sid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(0L), emptyList())

    init {
        viewModelScope.launch {
            repository.clearLegacySampleSeedData()
            if (!isGuestMode) {
                val pendingName = preferences.pendingPenNameFlow.first()
                val pendingYear = preferences.pendingBirthYearFlow.first()
                val pendingSource = preferences.pendingAgeSourceFlow.first()
                val trustedPending = pendingSource in listOf("play_age_signals", "google_account")
                repository.ensureUserProfile(
                    userId = currentUserId,
                    preferredPenName = pendingName,
                    preferredBirthYear = if (trustedPending) pendingYear else 0,
                    preferredAgeSource = if (trustedPending) pendingSource else ""
                )
                repository.syncPendingOfflineRecords(currentUserId)
            }
        }
        if (!isGuestMode) {
            viewModelScope.launch {
                repository.observeCloudReaderNotes(currentUserId).catch { }.collect {}
            }
            viewModelScope.launch {
                repository.observeCloudWriterIdeas(currentUserId).catch { }.collect {}
            }
            viewModelScope.launch {
                repository.observeCloudReadingProgress(currentUserId).catch { }.collect {}
            }
        }
    }

    fun selectTab(tab: MidadTab) {
        _selectedTab.value = tab
        _activeOverlay.value = AppOverlayDestination.NONE
        _isTypingFocus.value = false
        _isScrollingActive.value = false
        _isReaderChromeVisible.value = true
        if (tab == MidadTab.WRITE) _drawerModeWriter.value = true
        else if (tab == MidadTab.READ) _drawerModeWriter.value = false
    }

    fun reportScrollState(isScrolling: Boolean) {
        if (isScrolling) {
            scrollIdleJob?.cancel()
            _isScrollingActive.value = true
        } else {
            scrollIdleJob?.cancel()
            scrollIdleJob = viewModelScope.launch {
                kotlinx.coroutines.delay(1300L)
                _isScrollingActive.value = false
            }
        }
    }

    fun setTypingFocus(isTyping: Boolean) {
        _isTypingFocus.value = isTyping
    }

    fun setReaderChromeVisible(visible: Boolean) {
        _isReaderChromeVisible.value = visible
    }

    fun toggleReaderChrome() {
        _isReaderChromeVisible.value = !_isReaderChromeVisible.value
    }

    fun openOverlay(destination: AppOverlayDestination) {
        _activeOverlay.value = destination
        if (destination == AppOverlayDestination.NOTIFICATIONS) {
            viewModelScope.launch { repository.markAllNotificationsRead(currentUserId) }
        }
    }

    fun setMainMenuOpen(open: Boolean) {
        _isMainMenuOpen.value = open
        if (open) {
            _isDrawerOpen.value = false
            _isScrollingActive.value = false
        }
    }

    fun setDrawerOpen(open: Boolean) {
        _isDrawerOpen.value = open
        if (open) {
            _isMainMenuOpen.value = false
            _isScrollingActive.value = false
        }
    }

    fun setDrawerModeWriter(isWriter: Boolean) {
        _drawerModeWriter.value = isWriter
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun showMessage(msg: String) {
        _statusBanner.value = msg
    }

    // --- THEME, LANGUAGE & CUSTOM BACKGROUND ---
    fun setThemeMode(mode: ThemeModePreference) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setUiLanguage(language: UiLanguage) {
        viewModelScope.launch { preferences.setUiLanguage(language) }
    }

    fun setCustomBackgroundUri(uri: String?) {
        viewModelScope.launch { preferences.setCustomBackgroundUri(uri) }
    }

    fun updateReaderEngine(transform: (ReaderEngineSettings) -> ReaderEngineSettings) {
        viewModelScope.launch { preferences.updateReaderSettings(transform) }
    }

    fun updateNotificationPrefs(transform: (NotificationSettings) -> NotificationSettings) {
        viewModelScope.launch { preferences.updateNotificationSettings(transform) }
    }

    fun saveAgeGateBirthYear(birthYear: Int) {
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val isMinor = (currentYear - birthYear) < 18
        saveVerifiedAge(
            birthYear = birthYear,
            isMinor = isMinor,
            source = com.example.ui.auth.AgeVerificationSource.MANUAL
        )
    }

    fun saveVerifiedAge(
        birthYear: Int,
        isMinor: Boolean,
        source: com.example.ui.auth.AgeVerificationSource,
        announce: Boolean = true
    ) {
        viewModelScope.launch {
            preferences.savePendingAgeData(birthYear, source.key)
            val res = repository.updateVerifiedUserAge(
                userId = currentUserId,
                birthYear = birthYear,
                isMinor = isMinor,
                source = source.key
            )
            if (announce && (isGuestMode || res.isSuccess)) {
                _statusBanner.value = when (source) {
                    com.example.ui.auth.AgeVerificationSource.PLAY_AGE_SIGNALS ->
                        "تم التحقق التلقائي من العمر عبر Google Play"
                    com.example.ui.auth.AgeVerificationSource.GOOGLE_ACCOUNT ->
                        "تم التحقق التلقائي من العمر عبر حساب Google"
                    else -> "تم حفظ بوابة العمر وإعدادات الأمان"
                }
            }
        }
    }

    fun clearPendingAgeForSignOut() {
        viewModelScope.launch {
            preferences.clearPendingAgeData()
        }
    }

    // --- PROFILE & DATA CONTROL ---
    fun updateProfileDetails(
        penName: String,
        bio: String,
        specialties: String,
        role: String,
        publicVisible: Boolean,
        minorSafetyMode: Boolean,
        darkMode: Boolean,
        birthYear: Long
    ) {
        viewModelScope.launch {
            if (isGuestMode) {
                val cleanName = penName.trim().take(40)
                if (cleanName.length < 2) {
                    _statusBanner.value = "يجب أن يكون الاسم حرفين على الأقل."
                    return@launch
                }
                preferences.savePendingPenName(cleanName)
                val currentYear = Calendar.getInstance().get(Calendar.YEAR)
                val existingYear = preferences.pendingBirthYearFlow.first()
                val existingSource = preferences.pendingAgeSourceFlow.first()
                val isAutoVerified = existingSource in listOf("play_age_signals", "google_account")
                val isExistingMinor = existingYear in 1920..currentYear && (currentYear - existingYear) < 18
                if (!isAutoVerified && !isExistingMinor && birthYear in 1920L..currentYear.toLong()) {
                    preferences.savePendingAgeData(birthYear.toInt(), "manual")
                }
                _statusBanner.value = "تم حفظ الاسم وإعدادات وضع الضيف محلياً"
                return@launch
            }
            val res = repository.updateProfileDetails(
                userId = currentUserId,
                penName = penName,
                bio = bio,
                specialties = specialties,
                role = role,
                publicVisible = publicVisible,
                minorSafetyMode = minorSafetyMode,
                darkMode = darkMode,
                birthYear = birthYear
            )
            _statusBanner.value = if (res.isSuccess) {
                "تم حفظ تحديثات الملف الشخصي"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "تعذر حفظ الملف الشخصي"
            }
        }
    }

    fun exportUserData() {
        viewModelScope.launch {
            val profile = (userProfile.value as? UiState.Success)?.data
            _exportedJsonPreview.value = repository.exportUserDataJson(currentUserId, profile)
        }
    }

    fun clearExportedPreview() {
        _exportedJsonPreview.value = null
    }

    fun deleteAccountCloudData(onDone: () -> Unit) {
        if (isGuestMode) {
            _statusBanner.value = "أنت في وضع الضيف — بياناتك محفوظة محلياً على الجهاز فقط."
            return
        }
        viewModelScope.launch {
            val res = repository.deleteAccountData(currentUserId)
            if (res.isSuccess) {
                _statusBanner.value = "تم مسح بيانات الحساب السحابية"
                onDone()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "تعذر حذف البيانات"
            }
        }
    }

    // --- AUDIO & AMBIENT PLAYBACK SERVICE ---
    fun toggleAmbientPlay() {
        viewModelScope.launch {
            val currentPreset = if (ambientPreset.value == AmbientPreset.SILENCE) AmbientPreset.RAIN else ambientPreset.value
            val nextPlaying = !ambientPlaying.value
            preferences.setAmbientState(currentPreset, nextPlaying)
            if (nextPlaying) {
                MatnAudioPlaybackService.startPlayback(
                    context = appContext,
                    title = "الأصوات الهادئة: ${currentPreset.labelAr}",
                    subtitle = _activeNovel.value?.title ?: "متن",
                    ambientPreset = currentPreset,
                    mode = "ambient"
                )
            } else {
                MatnAudioPlaybackService.stopPlayback(appContext)
            }
        }
    }

    fun selectAmbientPreset(preset: AmbientPreset) {
        viewModelScope.launch {
            val shouldPlay = preset != AmbientPreset.SILENCE
            preferences.setAmbientState(preset, shouldPlay)
            if (shouldPlay) {
                MatnAudioPlaybackService.startPlayback(
                    context = appContext,
                    title = "الأصوات الهادئة: ${preset.labelAr}",
                    subtitle = _activeNovel.value?.title ?: "متن",
                    ambientPreset = preset,
                    mode = "ambient"
                )
            } else {
                MatnAudioPlaybackService.stopPlayback(appContext)
            }
        }
    }

    fun startChapterAudioPlayback(novel: Novel, chapter: Chapter, localDownloadedPath: String? = null) {
        val chosenPath = chapter.localAudioPath ?: localDownloadedPath
        MatnAudioPlaybackService.startPlayback(
            context = appContext,
            title = "${novel.title} — ${chapter.title}",
            subtitle = if (chosenPath != null) "تسجيل صوتي للمؤلف" else "سرد صوتي للفصل",
            textToSpeak = chapter.content,
            filePath = chosenPath,
            ambientPreset = if (ambientPlaying.value) ambientPreset.value else AmbientPreset.SILENCE,
            mode = if (chosenPath != null) "file" else "narration"
        )
    }

    fun toggleBackgroundAudioPause() {
        MatnAudioPlaybackService.togglePause(appContext)
    }

    fun stopBackgroundAudio() {
        MatnAudioPlaybackService.stopPlayback(appContext)
        viewModelScope.launch { preferences.setAmbientState(ambientPreset.value, false) }
    }

    // --- READ ENGINE, DOWNLOADS, SHELF, AI RECAP ---
    fun openNovelInReader(novel: Novel, chapterNumber: Long = 1L) {
        _activeNovel.value = novel
        _activeChapterNumber.value = chapterNumber
        _selectedTab.value = MidadTab.READ
        _activeOverlay.value = AppOverlayDestination.NONE
        _drawerModeWriter.value = false
        _recapState.value = null
        chapterOpenTimeMillis = System.currentTimeMillis()
        viewModelScope.launch {
            repository.saveReadingProgress(currentUserId, novel.id, chapterNumber)
        }
    }

    fun selectActiveChapter(chapterNumber: Long) {
        val novel = _activeNovel.value ?: return
        val prevKey = "${novel.id}_${_activeChapterNumber.value}"
        val elapsedMs = System.currentTimeMillis() - chapterOpenTimeMillis
        val genuineRead = elapsedMs >= 5_000L && !rewardedChapters.contains(prevKey)

        _activeChapterNumber.value = chapterNumber
        chapterOpenTimeMillis = System.currentTimeMillis()

        viewModelScope.launch {
            repository.saveReadingProgress(currentUserId, novel.id, chapterNumber)
            if (genuineRead) {
                rewardedChapters.add(prevKey)
                repository.awardProgressPoints(currentUserId, chaptersDelta = 1L, pointsDelta = 10L)
            }
        }
    }

    fun toggleDownloadWork(novel: Novel, downloadText: Boolean, downloadAudio: Boolean, localAudioPath: String? = null) {
        if (novel.downloadPolicy == "none") {
            _statusBanner.value = "المؤلف لم يسمح بتنزيل هذا العمل."
            return
        }
        viewModelScope.launch {
            repository.updateDownloadState(
                userId = currentUserId,
                novelId = novel.id,
                textDownloaded = downloadText && novel.downloadPolicy in listOf("both", "text"),
                audioDownloaded = downloadAudio && novel.downloadPolicy in listOf("both", "audio"),
                localAudioFilePath = localAudioPath
            )
            _statusBanner.value = "تم تحديث حالة التنزيل للاستخدام دون إنترنت"
        }
    }

    fun updateBookShelf(novelId: String, shelfType: String, bookmarkChapter: Long, highlightText: String = "") {
        viewModelScope.launch {
            repository.upsertBookShelf(currentUserId, novelId, shelfType, bookmarkChapter, highlightText)
            _statusBanner.value = "تم تحديث قائمة القراءة ($shelfType)"
        }
    }

    fun requestReturnRecap(novel: Novel, chapters: List<Chapter>, currentChapterNumber: Long) {
        viewModelScope.launch {
            _recapState.value = UiState.Loading
            val result = aiRepository.generateReturnRecap(
                novelTitle = novel.title,
                readChapters = chapters,
                upToChapter = (currentChapterNumber - 1L).coerceAtLeast(1L)
            )
            _recapState.value = result
        }
    }

    fun dismissRecap() {
        _recapState.value = null
    }

    private fun requireSignedInForCloudAction(): Boolean {
        if (isGuestMode) {
            _statusBanner.value = "وضع الضيف يحفظ أعمالك وملاحظاتك على جهازك فقط — سجّل الدخول بحساب للمشاركة السحابية."
            return false
        }
        return true
    }

    fun likeNovel(novel: Novel) {
        if (!requireSignedInForCloudAction()) return
        viewModelScope.launch {
            repository.likeNovel(novel)
        }
    }

    fun submitWorkReview(novel: Novel, stars: Int, reviewText: String) {
        if (!requireSignedInForCloudAction()) return
        if (novel.authorId == currentUserId) {
            _statusBanner.value = "لا يمكن للمؤلف تقييم عمله الخاص."
            return
        }
        val reviewerName = (userProfile.value as? UiState.Success)?.data?.penName ?: "قارئ متن"
        viewModelScope.launch {
            val res = repository.submitWorkReview(novel, reviewerName, stars, reviewText)
            _statusBanner.value = if (res.isSuccess) {
                "تم نشر تقييمك ومراجعتك بنجاح"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "تعذر حفظ التقييم"
            }
        }
    }

    fun replyToWorkReview(novelId: String, reviewId: String, replyText: String) {
        if (!requireSignedInForCloudAction()) return
        viewModelScope.launch {
            val res = repository.replyToWorkReview(novelId, reviewId, replyText)
            _statusBanner.value = if (res.isSuccess) "تم نشر رد المؤلف" else res.exceptionOrNull()?.localizedMessage
        }
    }

    // --- QUICKDRAFT & READER NOTES ---
    fun saveReaderNote(tag: String, content: String) {
        val novel = _activeNovel.value
        val novelId = novel?.id ?: "general"
        val novelTitle = novel?.title ?: "مكتبة متن"
        val chapterNumber = _activeChapterNumber.value
        viewModelScope.launch {
            val result = repository.saveReaderNote(
                userId = currentUserId,
                novelId = novelId,
                novelTitle = novelTitle,
                chapterNumber = chapterNumber,
                tag = tag,
                content = content
            )
            _statusBanner.value = if (result.isSuccess) {
                "تم حفظ الملاحظة أوفلاين ومزامنتها سحابياً"
            } else {
                "حُفظت الملاحظة محلياً"
            }
        }
    }

    fun deleteReaderNote(noteId: String) {
        viewModelScope.launch { repository.deleteReaderNote(currentUserId, noteId) }
    }

    fun saveWriterIdea(
        title: String,
        content: String,
        novelId: String? = null,
        folder: String = "أفكار",
        tags: String = "",
        linkUrl: String? = null,
        imageUri: String? = null,
        voicePath: String? = null
    ) {
        viewModelScope.launch {
            val result = repository.saveWriterIdea(
                userId = currentUserId,
                title = title,
                content = content,
                novelId = novelId,
                folder = folder,
                tags = tags,
                linkUrl = linkUrl,
                imageUri = imageUri,
                voicePath = voicePath
            )
            _statusBanner.value = if (result.isSuccess) {
                "حُفظت المسودة محلياً؛ وتزامنت بياناتها النصية سحابياً"
            } else {
                "حُفظت المسودة محلياً أوفلاين"
            }
        }
    }

    fun deleteWriterIdea(ideaId: String) {
        viewModelScope.launch { repository.deleteWriterIdea(currentUserId, ideaId) }
    }

    fun convertIdeaToChapter(idea: WriterIdea, targetNovel: Novel?) {
        viewModelScope.launch {
            val novel = targetNovel ?: run {
                val authorName = (userProfile.value as? UiState.Success)?.data?.penName ?: "كاتب متن"
                val created = repository.createNovel(
                    authorId = currentUserId,
                    authorName = authorName,
                    title = idea.title,
                    synopsis = "عمل سردي انبثق من المسودة السريعة.",
                    workType = "رواية",
                    genres = listOf("أدب"),
                    customTags = idea.tags,
                    ageRating = "all",
                    status = "مستمرة",
                    coverKey = "desert_ink",
                    customCoverUri = null,
                    copyrightNotice = "جميع الحقوق محفوظة للمؤلف",
                    downloadPolicy = "both",
                    expectedChapters = 10L,
                    published = false,
                    antiCopyProtected = true
                )
                val newNovelId = created.getOrNull()
                if (newNovelId == null) {
                    _statusBanner.value = created.exceptionOrNull()?.localizedMessage ?: "تعذر إنشاء عمل للفكرة"
                    return@launch
                }
                Novel(
                    id = newNovelId,
                    authorId = currentUserId,
                    authorName = authorName,
                    title = idea.title,
                    synopsis = "عمل سردي انبثق من المسودة السريعة.",
                    genre = "أدب",
                    coverKey = "desert_ink",
                    published = false,
                    antiCopyProtected = true
                )
            }
            val nextChapterNumber = (novel.chapterCount + 1L).coerceAtLeast(1L)
            val saveRes = repository.saveChapter(
                novel = novel,
                chapterNumber = nextChapterNumber,
                title = idea.title,
                content = idea.content,
                charsPerPage = 1200L,
                published = novel.published
            )
            if (saveRes.isSuccess) {
                repository.markIdeaConverted(currentUserId, idea, novel.id)
                _selectedTab.value = MidadTab.WRITE
                _isDrawerOpen.value = false
                _statusBanner.value = "تم تحويل الفكرة إلى الفصل $nextChapterNumber في «${novel.title}»"
            } else {
                _statusBanner.value = saveRes.exceptionOrNull()?.localizedMessage ?: "تعذر تحويل الفكرة"
            }
        }
    }

    fun convertIdeaToQuote(idea: WriterIdea) {
        saveReaderNote("اقتباس", "${idea.title}: ${idea.content}")
    }

    fun convertIdeaToCommunityPost(idea: WriterIdea) {
        if (!requireSignedInForCloudAction()) return
        sendCommunityMessage(_activeCommunityId.value, "من مسوداتي — ${idea.title}: ${idea.content.take(300)}")
        _isDrawerOpen.value = false
        _selectedTab.value = MidadTab.COMMUNITIES
    }

    // --- WRITE STUDIO ---
    fun createNovel(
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
    ) {
        val penName = (userProfile.value as? UiState.Success)?.data?.penName ?: "كاتب متن"
        viewModelScope.launch {
            val result = repository.createNovel(
                authorId = currentUserId,
                authorName = penName,
                title = title,
                synopsis = synopsis,
                workType = workType,
                genres = genres,
                customTags = customTags,
                ageRating = ageRating,
                status = status,
                coverKey = coverKey,
                customCoverUri = customCoverUri,
                copyrightNotice = copyrightNotice,
                downloadPolicy = downloadPolicy,
                expectedChapters = expectedChapters,
                published = published,
                antiCopyProtected = antiCopyProtected
            )
            result.onSuccess {
                _statusBanner.value = "تم تأسيس العمل وحفظه بنجاح"
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "تعذر إنشاء العمل"
            }
        }
    }

    fun updateNovelMetadata(
        novel: Novel,
        coverKey: String,
        customCoverUri: String?,
        ageRating: String,
        status: String,
        downloadPolicy: String,
        published: Boolean,
        antiCopyProtected: Boolean
    ) {
        viewModelScope.launch {
            val res = repository.updateNovelMetadata(
                novel = novel,
                coverKey = coverKey,
                customCoverUri = customCoverUri,
                ageRating = ageRating,
                status = status,
                downloadPolicy = downloadPolicy,
                published = published,
                antiCopyProtected = antiCopyProtected
            )
            _statusBanner.value = if (res.isSuccess) {
                "تم تحديث إعدادات العمل"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "فشل تحديث العمل"
            }
        }
    }

    fun saveChapter(
        novel: Novel,
        existingChapterId: String?,
        chapterNumber: Long,
        title: String,
        content: String,
        charsPerPage: Long,
        published: Boolean,
        localAudioPath: String?
    ) {
        viewModelScope.launch {
            val res = repository.saveChapter(
                novel = novel,
                existingChapterId = existingChapterId,
                chapterNumber = chapterNumber,
                title = title,
                content = content,
                charsPerPage = charsPerPage,
                published = published,
                localAudioPath = localAudioPath
            )
            _statusBanner.value = if (res.isSuccess) {
                "تم حفظ الفصل وتحديث الترقيم"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "تعذر حفظ الفصل"
            }
        }
    }

    fun deleteChapter(novel: Novel, chapter: Chapter) {
        viewModelScope.launch {
            val res = repository.deleteChapter(novel, chapter)
            _statusBanner.value = if (res.isSuccess) "تم حذف الفصل" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun observeChaptersDirect(novel: Novel): Flow<List<Chapter>> =
        repository.observeChaptersForNovel(novel.id, novel.authorId == currentUserId, currentUserId)

    fun saveCharacterNode(novelId: String, name: String, role: String, relationships: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.saveCharacterNode(currentUserId, novelId, name, role, relationships)
            _statusBanner.value = "تمت إضافة الشخصية لخريطة العمل"
        }
    }

    fun deleteCharacterNode(id: String) {
        viewModelScope.launch { repository.deleteCharacterNode(currentUserId, id) }
    }

    fun requestWriterAssistant(draftTitle: String, draftText: String) {
        viewModelScope.launch {
            _writerAiState.value = UiState.Loading
            _writerAiState.value = aiRepository.analyzeDraftStyle(draftTitle, draftText)
        }
    }

    fun dismissWriterAssistant() {
        _writerAiState.value = null
    }

    // --- COMMUNITIES, DMs & REPORTS ---
    fun selectCommunity(communityId: String) {
        _activeCommunityId.value = communityId
    }

    fun openDmWithUser(peerId: String) {
        _activeDmPeerId.value = peerId
        _selectedTab.value = MidadTab.COMMUNITIES
    }

    fun closeDm() {
        _activeDmPeerId.value = null
    }

    fun sendCommunityMessage(
        communityId: String,
        body: String,
        channel: String = "عام",
        chapterNumber: Long = 0L,
        replyToSnippet: String? = null
    ) {
        if (!requireSignedInForCloudAction()) return
        val penName = (userProfile.value as? UiState.Success)?.data?.penName ?: "عضو متن"
        viewModelScope.launch {
            val res = repository.sendCommunityMessage(communityId, penName, body, channel, chapterNumber, replyToSnippet)
            if (res.isFailure) {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "تعذر إرسال الرسالة"
            }
        }
    }

    fun togglePinMessage(communityId: String, message: CommunityMessage) {
        if (!requireSignedInForCloudAction()) return
        viewModelScope.launch { repository.togglePinCommunityMessage(communityId, message) }
    }

    fun sendDirectMessage(recipientId: String, body: String, sharedNovelTitle: String? = null) {
        if (!requireSignedInForCloudAction()) return
        val penName = (userProfile.value as? UiState.Success)?.data?.penName ?: "عضو متن"
        val ids = listOf(currentUserId, recipientId).sorted()
        val threadId = "${ids[0]}_${ids[1]}"
        viewModelScope.launch {
            val res = repository.sendDirectMessage(threadId, penName, recipientId, body, sharedNovelTitle)
            if (res.isFailure) {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "تعذر إرسال الرسالة المباشرة"
            }
        }
    }

    fun submitReport(targetType: String, targetId: String, reason: String, details: String) {
        if (!requireSignedInForCloudAction()) return
        viewModelScope.launch {
            val res = repository.submitContentReport(targetType, targetId, reason, details)
            _statusBanner.value = if (res.isSuccess) {
                "تم استلام البلاغ وسيُراجع وفق سياسات الأمان وحقوق الملكية"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "تعذر إرسال البلاغ"
            }
        }
    }

    // --- LIVE AUDIO-ONLY BROADCASTS ---
    fun startLiveBroadcast(
        novelTitle: String,
        readingExcerpt: String,
        streamCategory: String,
        frequencyLabel: String,
        isRecorded: Boolean
    ) {
        if (!requireSignedInForCloudAction()) return
        val penName = (userProfile.value as? UiState.Success)?.data?.penName ?: "قارئ متن"
        viewModelScope.launch {
            val res = repository.startLiveTunerSession(
                hostName = penName,
                novelTitle = novelTitle,
                readingExcerpt = readingExcerpt,
                streamCategory = streamCategory,
                frequencyLabel = frequencyLabel,
                ambientPresetKey = ambientPreset.value.key,
                isRecorded = isRecorded
            )
            res.onSuccess { sessionId ->
                _hostedLiveSessionId.value = sessionId
                _tunedSessionId.value = sessionId
                _statusBanner.value = "بدأ البث الصوتي المباشر (صوت فقط)"
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "تعذر بدء البث"
            }
        }
    }

    fun scheduleLiveBroadcast(
        novelTitle: String,
        streamCategory: String,
        hoursFromNow: Long,
        isRecorded: Boolean
    ) {
        if (!requireSignedInForCloudAction()) return
        val penName = (userProfile.value as? UiState.Success)?.data?.penName ?: "قارئ متن"
        val targetMillis = System.currentTimeMillis() + hoursFromNow.coerceAtLeast(1L) * 3_600_000L
        viewModelScope.launch {
            val res = repository.scheduleLiveSession(penName, novelTitle, streamCategory, targetMillis, isRecorded)
            _statusBanner.value = if (res.isSuccess) {
                "تمت جدولة البث وإشعار المتابعين المهتمين"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "تعذر الجدولة"
            }
        }
    }

    fun stopLiveBroadcast() {
        val sessionId = _hostedLiveSessionId.value ?: return
        viewModelScope.launch {
            repository.stopLiveTunerSession(sessionId)
            _hostedLiveSessionId.value = null
            MatnAudioPlaybackService.stopPlayback(appContext)
            _statusBanner.value = "تم إيقاف البث المباشر"
        }
    }

    fun toggleLiveChatEnabled(sessionId: String, enabled: Boolean) {
        if (!requireSignedInForCloudAction()) return
        viewModelScope.launch { repository.toggleLiveChatEnabled(sessionId, enabled) }
    }

    fun tuneIntoSession(session: LiveTunerSession, joinCount: Boolean = true) {
        _tunedSessionId.value = session.id
        val preset = AmbientPreset.entries.firstOrNull { it.key == session.ambientPreset } ?: AmbientPreset.RAIN
        viewModelScope.launch {
            preferences.setAmbientState(preset, true)
            if (joinCount && !isGuestMode) repository.tuneIntoSession(session.id)
        }
        MatnAudioPlaybackService.startPlayback(
            context = appContext,
            title = "بث مباشر: ${session.novelTitle}",
            subtitle = "صوتي فقط • بصوت ${session.hostName}",
            textToSpeak = session.readingExcerpt.ifBlank { session.novelTitle },
            ambientPreset = preset,
            mode = "live"
        )
    }

    fun sendLiveChatMessage(sessionId: String, body: String, raiseHandSignal: Boolean) {
        if (!requireSignedInForCloudAction()) return
        val penName = (userProfile.value as? UiState.Success)?.data?.penName ?: "مستمع متن"
        viewModelScope.launch {
            val res = repository.sendLiveChatOrRaiseHand(sessionId, penName, body, raiseHandSignal)
            if (res.isSuccess && raiseHandSignal) {
                _statusBanner.value = "تم رفع اليد للمشاركة النصية (المايك الصوتي مغلق للمستمعين)"
            }
        }
    }

    fun toggleLiveReminder(session: LiveTunerSession, currentlyScheduled: Boolean) {
        viewModelScope.launch {
            repository.toggleLiveReminder(currentUserId, session, currentlyScheduled)
            _statusBanner.value = if (currentlyScheduled) {
                "تم إلغاء الحضور والتذكير"
            } else {
                "سأحضر! تمت إضافة التذكير قبل بدء البث وعند البدء"
            }
        }
    }

    fun rateLiveSession(sessionId: String, stars: Int) {
        if (!requireSignedInForCloudAction()) return
        viewModelScope.launch {
            val res = repository.rateLiveSession(sessionId, stars)
            _statusBanner.value = if (res.isSuccess) "شكراً لتقييم البث" else res.exceptionOrNull()?.localizedMessage
        }
    }

    private fun <T> Flow<UiState<T>>.catchFirestore(
        fallbackMsg: String
    ): Flow<UiState<T>> = this.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        emit(UiState.Error(rootError.localizedMessage ?: fallbackMsg))
    }
}
