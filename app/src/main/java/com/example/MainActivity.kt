package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import coil.compose.AsyncImage
import com.example.ai.FirebaseLiteraryAiRepository
import com.example.data.local.MidadDatabase
import com.example.data.local.MidadPreferences
import com.example.data.local.ThemeModePreference
import com.example.data.model.AppOverlayDestination
import com.example.data.model.MidadTab
import com.example.data.model.UiLanguage
import com.example.data.model.UiState
import com.example.data.remote.MidadRepository
import com.example.security.configureAppCheck
import com.example.ui.MidadViewModel
import com.example.ui.auth.AgeGatePromptDialog
import com.example.ui.auth.AgeVerificationSource
import com.example.ui.auth.AutoAgeResult
import com.example.ui.auth.OnboardingAuthScreen
import com.example.ui.auth.completeGoogleBirthdayConsent
import com.example.ui.auth.detectAgeAutomatically
import com.example.ui.auth.hasSignedInGoogleProvider
import com.example.ui.auth.signOut
import com.example.ui.components.MainNavEdgeDrawer
import com.example.ui.components.MatnBackgroundAudioBanner
import com.example.ui.components.MatnSignatureFooter
import com.example.ui.components.PullOutSideDrawerOverlay
import com.example.ui.screens.CommunitiesScreen
import com.example.ui.screens.AchievementsScreen
import com.example.ui.screens.EcosystemHubOverlay
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.LiveTunerScreen
import com.example.ui.screens.NotificationsOverlay
import com.example.ui.screens.ProfileSettingsOverlay
import com.example.ui.screens.ReadScreen
import com.example.ui.screens.WriteScreen
import com.example.ui.theme.LocalMatnStrings
import com.example.ui.theme.MatnArabicStrings
import com.example.ui.theme.MatnEnglishStrings
import com.example.ui.theme.MidadTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import java.util.Calendar

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            MatnRootApp()
        }
    }
}

@Composable
fun MatnRootApp() {
    val context = LocalContext.current
    val preferences = remember { MidadPreferences(context.applicationContext) }
    val pendingPenName by preferences.pendingPenNameFlow.collectAsStateWithLifecycle(initialValue = "")
    val pendingBirthYear by preferences.pendingBirthYearFlow.collectAsStateWithLifecycle(initialValue = 0)
    val guestSessionActive by preferences.guestSessionActiveFlow.collectAsStateWithLifecycle(initialValue = false)
    val themeMode by preferences.themeModeFlow.collectAsStateWithLifecycle(initialValue = ThemeModePreference.SYSTEM)
    val uiLanguage by preferences.uiLanguageFlow.collectAsStateWithLifecycle(initialValue = UiLanguage.AR)
    val systemDark = isSystemInDarkTheme()
    val rootScope = rememberCoroutineScope()

    val isDark = when (themeMode) {
        ThemeModePreference.DARK -> true
        ThemeModePreference.LIGHT -> false
        ThemeModePreference.SYSTEM -> systemDark
    }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(currentUser) {
        if (currentUser != null && guestSessionActive) {
            preferences.setGuestSessionActive(false)
        }
    }

    val localizedStrings = if (uiLanguage == UiLanguage.EN) MatnEnglishStrings else MatnArabicStrings
    val layoutDir = if (uiLanguage == UiLanguage.EN) LayoutDirection.Ltr else LayoutDirection.Rtl

    CompositionLocalProvider(LocalMatnStrings provides localizedStrings) {
        MidadTheme(darkTheme = isDark, layoutDirection = layoutDir) {
            val user = currentUser
            if (user == null && !guestSessionActive) {
                OnboardingAuthScreen(
                    initialPenName = pendingPenName,
                    initialBirthYear = pendingBirthYear,
                    onSavePenName = { name -> preferences.savePendingPenName(name) },
                    onSaveBirthYear = { year -> preferences.savePendingBirthYear(year) },
                    onAuthSuccess = {
                        rootScope.launch { preferences.setGuestSessionActive(false) }
                        currentUser = Firebase.auth.currentUser
                    },
                    onEnterAsGuest = {
                        rootScope.launch { preferences.setGuestSessionActive(true) }
                    }
                )
            } else {
                val isGuestMode = user == null
                val uid = user?.uid ?: "guest_local"
                key(uid) {
                    MatnAuthenticatedShell(
                        currentUserId = uid,
                        isGuestMode = isGuestMode,
                        fallbackPenName = pendingPenName,
                        onExitGuest = {
                            rootScope.launch {
                                preferences.setGuestSessionActive(false)
                                preferences.clearPendingAgeData()
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun MatnAuthenticatedShell(
    currentUserId: String,
    isGuestMode: Boolean = false,
    fallbackPenName: String = "",
    onExitGuest: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: MidadViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val dao = MidadDatabase.getInstance(app).midadDao()
                val prefs = MidadPreferences(app)
                val repo = MidadRepository(db = db, dao = dao)
                val aiRepo = FirebaseLiteraryAiRepository()
                MidadViewModel(
                    appContext = app.applicationContext,
                    repository = repo,
                    aiRepository = aiRepo,
                    preferences = prefs,
                    currentUserId = currentUserId
                )
            }
        }
    )

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val activeOverlay by viewModel.activeOverlay.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val isMainMenuOpen by viewModel.isMainMenuOpen.collectAsStateWithLifecycle()
    val isDrawerOpen by viewModel.isDrawerOpen.collectAsStateWithLifecycle()
    val isDrawerWriterMode by viewModel.drawerModeWriter.collectAsStateWithLifecycle()
    val isEdgeHandlesReceded by viewModel.isEdgeHandlesReceded.collectAsStateWithLifecycle()
    val isReaderChromeVisible by viewModel.isReaderChromeVisible.collectAsStateWithLifecycle()

    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val uiLanguage by viewModel.uiLanguage.collectAsStateWithLifecycle()
    val customBgUri by viewModel.customBgUri.collectAsStateWithLifecycle()
    val readerSettings by viewModel.readerSettings.collectAsStateWithLifecycle()
    val notificationSettings by viewModel.notificationSettings.collectAsStateWithLifecycle()
    val backgroundAudioStatus by viewModel.backgroundAudioStatus.collectAsStateWithLifecycle()

    val activeNovel by viewModel.activeNovel.collectAsStateWithLifecycle()
    val activeChapterNumber by viewModel.activeChapterNumber.collectAsStateWithLifecycle()
    val activeChapters by viewModel.activeNovelChapters.collectAsStateWithLifecycle()
    val activeWorkReviews by viewModel.activeWorkReviews.collectAsStateWithLifecycle()
    val activeNovelCharacters by viewModel.activeNovelCharacters.collectAsStateWithLifecycle()
    val recapState by viewModel.recapState.collectAsStateWithLifecycle()
    val writerAiState by viewModel.writerAiState.collectAsStateWithLifecycle()
    val exportedJsonPreview by viewModel.exportedJsonPreview.collectAsStateWithLifecycle()

    val readerNotes by viewModel.readerNotes.collectAsStateWithLifecycle()
    val writerIdeas by viewModel.writerIdeas.collectAsStateWithLifecycle()
    val readingProgress by viewModel.readingProgress.collectAsStateWithLifecycle()
    val downloadedWorks by viewModel.downloadedWorks.collectAsStateWithLifecycle()
    val bookShelf by viewModel.bookShelf.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val liveReminders by viewModel.liveReminders.collectAsStateWithLifecycle()

    val exploreNovelsState by viewModel.exploreNovels.collectAsStateWithLifecycle()
    val authorNovelsState by viewModel.authorNovels.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboard.collectAsStateWithLifecycle()
    val activeCommunityId by viewModel.activeCommunityId.collectAsStateWithLifecycle()
    val activeDmPeerId by viewModel.activeDmPeerId.collectAsStateWithLifecycle()
    val communityMessagesState by viewModel.communityMessages.collectAsStateWithLifecycle()
    val directMessages by viewModel.directMessages.collectAsStateWithLifecycle()
    val liveTunerState by viewModel.liveTunerSessions.collectAsStateWithLifecycle()
    val upcomingLiveSessions by viewModel.upcomingLiveSessions.collectAsStateWithLifecycle()
    val activeLiveChat by viewModel.activeLiveChat.collectAsStateWithLifecycle()
    val tunedSessionId by viewModel.tunedSessionId.collectAsStateWithLifecycle()
    val hostedSessionId by viewModel.hostedLiveSessionId.collectAsStateWithLifecycle()
    val userProfileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val ambientPreset by viewModel.ambientPreset.collectAsStateWithLifecycle()
    val ambientPlaying by viewModel.ambientPlaying.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        val message = statusBanner
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearBanner()
        }
    }

    val profile = (userProfileState as? UiState.Success)?.data
    val displayPenName = profile?.penName?.takeIf { it.isNotBlank() }
        ?: fallbackPenName.takeIf { it.isNotBlank() }
        ?: Firebase.auth.currentUser?.displayName
        ?: if (isGuestMode) "ضيف متن" else "كاتب متن"
    val exploreNovelsList = (exploreNovelsState as? UiState.Success)?.data.orEmpty()
    val unreadNotifCount = remember(notifications) { notifications.count { !it.read } }

    // Priority 1 & 2: Automatic age detection (Google Play Age Signals -> Google Account Birthday).
    // Priority 3: Secondary manual Age Gate dialog only if automatic detection cannot verify age.
    var ageModalError by remember { mutableStateOf<String?>(null) }
    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    var autoAgeStage by remember(currentUserId) { mutableStateOf(AutoAgeStage.IDLE) }
    var autoAgeHint by remember(currentUserId) { mutableStateOf<String?>(null) }

    val birthdayConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
        scope.launch {
            when (val res = completeGoogleBirthdayConsent(context, activityResult.data)) {
                is AutoAgeResult.Verified -> {
                    viewModel.saveVerifiedAge(res.birthYear, res.isMinor, res.source)
                    autoAgeHint = null
                    autoAgeStage = AutoAgeStage.RESOLVED
                }
                is AutoAgeResult.Unavailable -> {
                    autoAgeHint = res.reason
                    if ((profile?.birthYear ?: 0L) > 0L) {
                        viewModel.showMessage(res.reason)
                        autoAgeStage = AutoAgeStage.RESOLVED
                    } else {
                        autoAgeStage = AutoAgeStage.FALLBACK_NEEDED
                    }
                }
                is AutoAgeResult.NeedsGoogleConsent -> {
                    autoAgeStage = AutoAgeStage.FALLBACK_NEEDED
                }
            }
        }
    }

    fun triggerAutoAgeDetection(forceReverify: Boolean = false) {
        scope.launch {
            autoAgeStage = AutoAgeStage.CHECKING
            autoAgeHint = null
            when (
                val res = detectAgeAutomatically(
                    context = context,
                    tryGoogleBirthday = !isGuestMode && hasSignedInGoogleProvider(),
                    allowInteractivePrompts = true
                )
            ) {
                is AutoAgeResult.Verified -> {
                    viewModel.saveVerifiedAge(res.birthYear, res.isMinor, res.source)
                    autoAgeStage = AutoAgeStage.RESOLVED
                }
                is AutoAgeResult.NeedsGoogleConsent -> {
                    birthdayConsentLauncher.launch(
                        IntentSenderRequest.Builder(res.intentSender).build()
                    )
                }
                is AutoAgeResult.Unavailable -> {
                    autoAgeHint = res.reason
                    if (forceReverify && (profile?.birthYear ?: 0L) > 0L) {
                        viewModel.showMessage(res.reason)
                        autoAgeStage = AutoAgeStage.RESOLVED
                    } else {
                        autoAgeStage = AutoAgeStage.FALLBACK_NEEDED
                    }
                }
            }
        }
    }

    LaunchedEffect(currentUserId, profile?.birthYear) {
        val currentProfile = profile ?: return@LaunchedEffect
        if (currentProfile.birthYear == 0L) {
            if (autoAgeStage == AutoAgeStage.IDLE) {
                triggerAutoAgeDetection(forceReverify = false)
            }
        } else if (autoAgeStage != AutoAgeStage.RESOLVED && autoAgeStage != AutoAgeStage.CHECKING) {
            autoAgeStage = AutoAgeStage.RESOLVED
        }
    }

    // Anti-lying background guard: if profile currently relies only on manual input,
    // silently promote to system/Google-verified age whenever signals are available.
    LaunchedEffect(currentUserId, profile?.ageVerificationSource) {
        val currentProfile = profile ?: return@LaunchedEffect
        if (currentProfile.birthYear > 0L &&
            currentProfile.ageVerificationSource == AgeVerificationSource.MANUAL.key
        ) {
            val silentRes = detectAgeAutomatically(
                context = context,
                tryGoogleBirthday = !isGuestMode && hasSignedInGoogleProvider(),
                allowInteractivePrompts = false
            )
            if (silentRes is AutoAgeResult.Verified) {
                viewModel.saveVerifiedAge(
                    birthYear = silentRes.birthYear,
                    isMinor = silentRes.isMinor,
                    source = silentRes.source,
                    announce = false
                )
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (!customBgUri.isNullOrBlank()) {
            AsyncImage(
                model = customBgUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.14f)
            )
        }

        // Pure borderless edge-to-edge layout: NO traditional TopAppBar, NavigationBar, or NavigationRail
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    AnimatedVisibility(
                        visible = !(selectedTab == MidadTab.READ && !isReaderChromeVisible),
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        MatnBackgroundAudioBanner(
                            status = backgroundAudioStatus,
                            onTogglePause = { viewModel.toggleBackgroundAudioPause() },
                            onStop = { viewModel.stopBackgroundAudio() }
                        )
                    }
                    MatnSignatureFooter()
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (activeOverlay) {
                    AppOverlayDestination.PROFILE_SETTINGS -> ProfileSettingsOverlay(
                        currentUserId = currentUserId,
                        isGuestMode = isGuestMode,
                        profile = profile,
                        themeMode = themeMode,
                        uiLanguage = uiLanguage,
                        customBgUri = customBgUri,
                        exportedJsonPreview = exportedJsonPreview,
                        onBack = { viewModel.openOverlay(AppOverlayDestination.NONE) },
                        onSetThemeMode = { viewModel.setThemeMode(it) },
                        onSetUiLanguage = { viewModel.setUiLanguage(it) },
                        onSetCustomBgUri = { viewModel.setCustomBackgroundUri(it) },
                        onSaveProfile = { name, bio, spec, role, pubVis, minor, dark, year ->
                            viewModel.updateProfileDetails(name, bio, spec, role, pubVis, minor, dark, year)
                        },
                        onExportData = { viewModel.exportUserData() },
                        onClearExportPreview = { viewModel.clearExportedPreview() },
                        onDeleteCloudData = {
                            viewModel.clearPendingAgeForSignOut()
                            viewModel.deleteAccountCloudData {
                                onExitGuest()
                                signOut(credentialManager, scope)
                            }
                        },
                        onSignOut = {
                            viewModel.clearPendingAgeForSignOut()
                            onExitGuest()
                            if (!isGuestMode) {
                                signOut(credentialManager, scope)
                            }
                        },
                        onReverifyAge = { triggerAutoAgeDetection(forceReverify = true) },
                        onOpenAchievements = { viewModel.openOverlay(AppOverlayDestination.ACHIEVEMENTS) }
                    )

                    AppOverlayDestination.ACHIEVEMENTS -> AchievementsScreen(
                        profile = profile,
                        isGuestMode = isGuestMode,
                        onBack = { viewModel.openOverlay(AppOverlayDestination.PROFILE_SETTINGS) }
                    )

                    AppOverlayDestination.NOTIFICATIONS -> NotificationsOverlay(
                        notifications = notifications,
                        settings = notificationSettings,
                        onBack = { viewModel.openOverlay(AppOverlayDestination.NONE) },
                        onUpdateSettings = { viewModel.updateNotificationPrefs(it) }
                    )

                    AppOverlayDestination.ECOSYSTEM_HUB -> EcosystemHubOverlay(
                        readerNotes = readerNotes,
                        onBack = { viewModel.openOverlay(AppOverlayDestination.NONE) }
                    )

                    AppOverlayDestination.NONE -> when (selectedTab) {
                        MidadTab.READ -> ReadScreen(
                            currentUserId = currentUserId,
                            activeNovel = activeNovel,
                            availableNovels = exploreNovelsList,
                            chapters = activeChapters,
                            activeChapterNumber = activeChapterNumber,
                            readerSettings = readerSettings,
                            downloadedState = activeNovel?.let { downloadedWorks[it.id] },
                            shelfEntry = activeNovel?.let { bookShelf[it.id] },
                            workReviews = activeWorkReviews,
                            recapState = recapState,
                            backgroundAudioStatus = backgroundAudioStatus,
                            ambientPreset = ambientPreset,
                            ambientPlaying = ambientPlaying,
                            readerChromeVisible = isReaderChromeVisible,
                            onSetReaderChromeVisible = { viewModel.setReaderChromeVisible(it) },
                            onToggleReaderChrome = { viewModel.toggleReaderChrome() },
                            onScrollStateChanged = { viewModel.reportScrollState(it) },
                            onSelectNovel = { n ->
                                viewModel.openNovelInReader(n, readingProgress[n.id] ?: 1L)
                            },
                            onSelectChapter = { viewModel.selectActiveChapter(it) },
                            onUpdateReaderSettings = { viewModel.updateReaderEngine(it) },
                            onToggleDownload = { n, dlText, dlAudio, audioPath ->
                                viewModel.toggleDownloadWork(n, dlText, dlAudio, audioPath)
                            },
                            onUpdateShelf = { nid, type, ch, hl ->
                                viewModel.updateBookShelf(nid, type, ch, hl)
                            },
                            onRequestRecap = { n, chs, curCh ->
                                viewModel.requestReturnRecap(n, chs, curCh)
                            },
                            onDismissRecap = { viewModel.dismissRecap() },
                            onStartChapterAudio = { n, ch, path ->
                                viewModel.startChapterAudioPlayback(n, ch, path)
                            },
                            onToggleBgAudioPause = { viewModel.toggleBackgroundAudioPause() },
                            onToggleAmbient = { viewModel.toggleAmbientPlay() },
                            onSelectAmbient = { viewModel.selectAmbientPreset(it) },
                            onOpenNoteDrawer = {
                                viewModel.setDrawerModeWriter(false)
                                viewModel.setDrawerOpen(true)
                            },
                            onSaveQuickQuote = { tag, txt -> viewModel.saveReaderNote(tag, txt) },
                            onLikeNovel = { viewModel.likeNovel(it) },
                            onSubmitReview = { n, stars, txt -> viewModel.submitWorkReview(n, stars, txt) },
                            onReplyReview = { nid, rid, reply -> viewModel.replyToWorkReview(nid, rid, reply) },
                            onSubmitReport = { t, id, r, d -> viewModel.submitReport(t, id, r, d) },
                            onGoExplore = { viewModel.selectTab(MidadTab.EXPLORE) }
                        )

                        MidadTab.WRITE -> WriteScreen(
                            authorNovelsState = authorNovelsState,
                            activeNovelCharacters = activeNovelCharacters,
                            writerAiState = writerAiState,
                            ambientPreset = ambientPreset,
                            ambientPlaying = ambientPlaying,
                            observeNovelChapters = { novel -> viewModel.observeChaptersDirect(novel) },
                            onToggleAmbient = { viewModel.toggleAmbientPlay() },
                            onSelectAmbient = { viewModel.selectAmbientPreset(it) },
                            onCreateNovel = { t, syn, wt, genres, tags, age, st, ck, curi, copy, dl, exp, pub, anti ->
                                viewModel.createNovel(t, syn, wt, genres, tags, age, st, ck, curi, copy, dl, exp, pub, anti)
                            },
                            onUpdateNovelMetadata = { n, ck, curi, age, st, dl, pub, anti ->
                                viewModel.updateNovelMetadata(n, ck, curi, age, st, dl, pub, anti)
                            },
                            onSaveChapter = { n, exId, chNum, title, content, cpp, pub, audioPath ->
                                viewModel.saveChapter(n, exId, chNum, title, content, cpp, pub, audioPath)
                            },
                            onDeleteChapter = { n, ch -> viewModel.deleteChapter(n, ch) },
                            onPreviewChapterAudio = { n, ch ->
                                viewModel.startChapterAudioPlayback(n, ch, ch.localAudioPath)
                            },
                            onSaveCharacterNode = { nid, name, role, rel ->
                                viewModel.saveCharacterNode(nid, name, role, rel)
                            },
                            onDeleteCharacterNode = { viewModel.deleteCharacterNode(it) },
                            onRequestWriterAssistant = { title, text ->
                                viewModel.requestWriterAssistant(title, text)
                            },
                            onDismissWriterAssistant = { viewModel.dismissWriterAssistant() },
                            onOpenIdeaBankDrawer = {
                                viewModel.setDrawerModeWriter(true)
                                viewModel.setDrawerOpen(true)
                            },
                            onTypingFocusChanged = { viewModel.setTypingFocus(it) },
                            onScrollStateChanged = { viewModel.reportScrollState(it) }
                        )

                        MidadTab.EXPLORE -> ExploreScreen(
                            novelsState = exploreNovelsState,
                            readingProgress = readingProgress,
                            onOpenNovel = { novel, chapterNum ->
                                viewModel.openNovelInReader(novel, chapterNum)
                            },
                            onMessageAuthor = { peerId ->
                                viewModel.openDmWithUser(peerId)
                            },
                            onScrollStateChanged = { viewModel.reportScrollState(it) }
                        )

                        MidadTab.COMMUNITIES -> CommunitiesScreen(
                            currentUserId = currentUserId,
                            activeCommunityId = activeCommunityId,
                            activeDmPeerId = activeDmPeerId,
                            availableNovels = exploreNovelsList,
                            readingProgress = readingProgress,
                            messagesState = communityMessagesState,
                            directMessages = directMessages,
                            onSelectCommunity = { viewModel.selectCommunity(it) },
                            onSendMessage = { cid, body, channel, chNum, reply ->
                                viewModel.sendCommunityMessage(cid, body, channel, chNum, reply)
                            },
                            onTogglePinMessage = { cid, msg -> viewModel.togglePinMessage(cid, msg) },
                            onOpenDmWithUser = { viewModel.openDmWithUser(it) },
                            onCloseDm = { viewModel.closeDm() },
                            onSendDirectMessage = { peer, body, workTitle ->
                                viewModel.sendDirectMessage(peer, body, workTitle)
                            },
                            onSubmitReport = { t, id, r, d -> viewModel.submitReport(t, id, r, d) },
                            onScrollStateChanged = { viewModel.reportScrollState(it) }
                        )

                        MidadTab.LEADERBOARD -> LeaderboardScreen(
                            currentUserId = currentUserId,
                            leaderboardState = leaderboardState,
                            onScrollStateChanged = { viewModel.reportScrollState(it) }
                        )

                        MidadTab.TUNER -> LiveTunerScreen(
                            sessionsState = liveTunerState,
                            upcomingSessions = upcomingLiveSessions,
                            liveChatMessages = activeLiveChat,
                            liveReminders = liveReminders,
                            tunedSessionId = tunedSessionId,
                            hostedSessionId = hostedSessionId,
                            onStartBroadcast = { title, excerpt, cat, freq, rec ->
                                viewModel.startLiveBroadcast(title, excerpt, cat, freq, rec)
                            },
                            onScheduleBroadcast = { title, cat, hrs, rec ->
                                viewModel.scheduleLiveBroadcast(title, cat, hrs, rec)
                            },
                            onStopBroadcast = { viewModel.stopLiveBroadcast() },
                            onToggleChatEnabled = { sid, en -> viewModel.toggleLiveChatEnabled(sid, en) },
                            onTuneIn = { session, join -> viewModel.tuneIntoSession(session, join) },
                            onSendLiveChat = { sid, body, raiseHand ->
                                viewModel.sendLiveChatMessage(sid, body, raiseHand)
                            },
                            onToggleReminder = { s, cur -> viewModel.toggleLiveReminder(s, cur) },
                            onRateSession = { sid, stars -> viewModel.rateLiveSession(sid, stars) },
                            onScrollStateChanged = { viewModel.reportScrollState(it) }
                        )
                    }
                }
            }
        }

        // Start-edge Main Navigation Drawer (taller handle at upper alignment)
        MainNavEdgeDrawer(
            isOpen = isMainMenuOpen,
            isReceded = isEdgeHandlesReceded,
            selectedTab = selectedTab,
            displayPenName = displayPenName,
            unreadNotificationsCount = unreadNotifCount,
            onToggleOpen = { viewModel.setMainMenuOpen(it) },
            onSelectTab = { viewModel.selectTab(it) },
            onOpenOverlay = { viewModel.openOverlay(it) }
        )

        // End-edge QuickDraft Pull-Out Drawer (compact handle at lower alignment)
        PullOutSideDrawerOverlay(
            isOpen = isDrawerOpen,
            isReceded = isEdgeHandlesReceded,
            isWriterMode = isDrawerWriterMode,
            activeNovel = activeNovel,
            activeChapterNumber = activeChapterNumber,
            readerNotes = readerNotes,
            writerIdeas = writerIdeas,
            authorNovels = (authorNovelsState as? UiState.Success)?.data.orEmpty(),
            onToggleOpen = { viewModel.setDrawerOpen(it) },
            onSwitchMode = { viewModel.setDrawerModeWriter(it) },
            onSaveReaderNote = { tag, content -> viewModel.saveReaderNote(tag, content) },
            onDeleteReaderNote = { viewModel.deleteReaderNote(it) },
            onSaveWriterIdea = { title, content, nid, folder, tags, link, img, voice ->
                viewModel.saveWriterIdea(title, content, nid, folder, tags, link, img, voice)
            },
            onDeleteWriterIdea = { viewModel.deleteWriterIdea(it) },
            onConvertIdeaToChapter = { idea, novel -> viewModel.convertIdeaToChapter(idea, novel) },
            onConvertIdeaToQuote = { idea -> viewModel.convertIdeaToQuote(idea) },
            onConvertIdeaToCommunityPost = { idea -> viewModel.convertIdeaToCommunityPost(idea) }
        )
    }

    if (profile != null && profile.birthYear == 0L) {
        when (autoAgeStage) {
            AutoAgeStage.CHECKING -> {
                AlertDialog(
                    onDismissRequest = {},
                    title = { Text("التحقق التلقائي من العمر") },
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                            Text(
                                text = "جاري التحقق من الفئة العمرية عبر النظام وحساب Google لحماية المحتوى...",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    },
                    confirmButton = {}
                )
            }
            AutoAgeStage.FALLBACK_NEEDED -> {
                AgeGatePromptDialog(
                    initialBirthYear = "",
                    errorText = ageModalError,
                    onDismissAllowed = false,
                    onDismiss = {},
                    fallbackHint = autoAgeHint,
                    canRetryAutoVerify = true,
                    onRetryAutoVerify = { triggerAutoAgeDetection(forceReverify = false) },
                    onConfirmYear = { yearStr ->
                        val yr = yearStr.trim().toIntOrNull()
                        if (yr == null || yr !in 1920..currentYear) {
                            ageModalError = "أدخل سنة ميلاد صحيحة بين 1920 و $currentYear"
                        } else {
                            ageModalError = null
                            viewModel.saveAgeGateBirthYear(yr)
                            autoAgeStage = AutoAgeStage.RESOLVED
                        }
                    }
                )
            }
            else -> Unit
        }
    }
}

private enum class AutoAgeStage {
    IDLE,
    CHECKING,
    RESOLVED,
    FALLBACK_NEEDED
}
