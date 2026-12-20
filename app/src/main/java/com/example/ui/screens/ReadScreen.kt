package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiAssistantResult
import com.example.audio.BackgroundAudioStatus
import com.example.data.local.ReaderEngineSettings
import com.example.data.model.AmbientPreset
import com.example.data.model.Chapter
import com.example.data.model.DownloadedWorkState
import com.example.data.model.LiteraryCatalog
import com.example.data.model.Novel
import com.example.data.model.ShelfEntry
import com.example.data.model.UiState
import com.example.data.model.WorkReview
import com.example.security.AntiCopyWindowShield
import com.example.ui.components.AmbientSoundBar
import com.example.ui.components.MatnArabesqueRule
import com.example.ui.components.MatnEditorialEmptyState
import com.example.ui.components.MatnIcons
import com.example.ui.components.NovelCoverImage
import com.example.ui.components.WorkAgeRatingBadge
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.LocalMatnStrings
import com.example.ui.theme.NotoNaskhArabicFontFamily
import kotlin.math.ceil

@Composable
fun ReadScreen(
    currentUserId: String,
    activeNovel: Novel?,
    availableNovels: List<Novel>,
    chapters: List<Chapter>,
    activeChapterNumber: Long,
    readerSettings: ReaderEngineSettings,
    downloadedState: DownloadedWorkState?,
    shelfEntry: ShelfEntry?,
    workReviews: List<WorkReview>,
    recapState: UiState<AiAssistantResult>?,
    backgroundAudioStatus: BackgroundAudioStatus,
    ambientPreset: AmbientPreset,
    ambientPlaying: Boolean,
    readerChromeVisible: Boolean = true,
    onSetReaderChromeVisible: (Boolean) -> Unit = {},
    onToggleReaderChrome: () -> Unit = {},
    onScrollStateChanged: (Boolean) -> Unit = {},
    onSelectNovel: (Novel) -> Unit,
    onSelectChapter: (Long) -> Unit,
    onUpdateReaderSettings: ((ReaderEngineSettings) -> ReaderEngineSettings) -> Unit,
    onToggleDownload: (Novel, Boolean, Boolean, String?) -> Unit,
    onUpdateShelf: (String, String, Long, String) -> Unit,
    onRequestRecap: (Novel, List<Chapter>, Long) -> Unit,
    onDismissRecap: () -> Unit,
    onStartChapterAudio: (Novel, Chapter, String?) -> Unit,
    onToggleBgAudioPause: () -> Unit,
    onToggleAmbient: () -> Unit,
    onSelectAmbient: (AmbientPreset) -> Unit,
    onOpenNoteDrawer: () -> Unit,
    onSaveQuickQuote: (String, String) -> Unit,
    onLikeNovel: (Novel) -> Unit,
    onSubmitReview: (Novel, Int, String) -> Unit,
    onReplyReview: (String, String, String) -> Unit,
    onSubmitReport: (String, String, String, String) -> Unit,
    onGoExplore: () -> Unit
) {
    val strings = LocalMatnStrings.current
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    AntiCopyWindowShield(enabled = activeNovel?.antiCopyProtected == true)

    DisposableEffect(readerSettings.keepScreenAwake, view) {
        view.keepScreenOn = readerSettings.keepScreenAwake
        onDispose { view.keepScreenOn = false }
    }

    var showLibrarySearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedGenreFilter by remember { mutableStateOf("الكل") }
    var selectedStatusFilter by remember { mutableStateOf("الكل") }
    var selectedAgeFilter by remember { mutableStateOf("الكل") }
    var selectedLengthFilter by remember { mutableStateOf("الكل") }

    var showEnginePanel by remember { mutableStateOf(false) }
    var currentPageIndex by remember(activeChapterNumber, activeNovel?.id) { mutableIntStateOf(0) }
    var showQuoteDialog by remember { mutableStateOf(false) }
    var quoteDraft by remember { mutableStateOf("") }
    var showReportDialog by remember { mutableStateOf(false) }
    var reportReason by remember { mutableStateOf("انتهاك حقوق الملكية / محتوى مخالف") }
    var reportDetails by remember { mutableStateOf("") }

    var reviewStars by remember { mutableIntStateOf(5) }
    var reviewText by remember { mutableStateOf("") }
    var likedPulse by remember { mutableStateOf(false) }
    val likeScale by animateFloatAsState(
        targetValue = if (likedPulse) 1.28f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        finishedListener = { likedPulse = false },
        label = "likeScale"
    )

    val listState = rememberLazyListState()
    LaunchedEffect(listState) {
        snapshotFlow {
            Triple(
                listState.isScrollInProgress,
                listState.firstVisibleItemIndex,
                listState.firstVisibleItemScrollOffset
            )
        }.collect { (scrolling, firstIdx, offset) ->
            onScrollStateChanged(scrolling)
            if (scrolling && (firstIdx >= 2 || offset > 160) && !showLibrarySearch && !showEnginePanel) {
                onSetReaderChromeVisible(false)
            } else if (!scrolling && firstIdx == 0 && offset <= 20 && !readerChromeVisible) {
                onSetReaderChromeVisible(true)
            }
        }
    }

    val currentChapter = remember(chapters, activeChapterNumber) {
        chapters.firstOrNull { it.chapterNumber == activeChapterNumber } ?: chapters.firstOrNull()
    }

    val filteredLibrary = remember(
        availableNovels,
        searchQuery,
        selectedGenreFilter,
        selectedStatusFilter,
        selectedAgeFilter,
        selectedLengthFilter
    ) {
        availableNovels.filter { novel ->
            val q = searchQuery.trim()
            val matchesQ = q.isEmpty() ||
                novel.title.contains(q, ignoreCase = true) ||
                novel.authorName.contains(q, ignoreCase = true) ||
                novel.customTags.contains(q, ignoreCase = true)
            val matchesGenre = selectedGenreFilter == "الكل" ||
                novel.allGenres.any { it.equals(selectedGenreFilter, ignoreCase = true) }
            val matchesStatus = selectedStatusFilter == "الكل" || novel.status == selectedStatusFilter
            val matchesAge = selectedAgeFilter == "الكل" || novel.ageRating == selectedAgeFilter
            val matchesLength = when (selectedLengthFilter) {
                "قصير" -> novel.chapterCount <= 3L && novel.wordCount < 5000L
                "متوسط" -> novel.chapterCount in 4L..15L || novel.wordCount in 5000L..25000L
                "طويل" -> novel.chapterCount > 15L || novel.wordCount > 25000L
                else -> true
            }
            matchesQ && matchesGenre && matchesStatus && matchesAge && matchesLength
        }
    }

    val pageSurfaceBg = when (readerSettings.paperMode) {
        1 -> Color(0xFFF6ECD9)
        2 -> Color(0xFF12161E)
        else -> MaterialTheme.colorScheme.background
    }
    val pageTextColor = when (readerSettings.paperMode) {
        1 -> Color(0xFF2B2118)
        2 -> Color(0xFFE7DFD3)
        else -> MaterialTheme.colorScheme.onBackground
    }

    val readerFontFamily = when (readerSettings.fontFamilyKey) {
        "noto_naskh" -> NotoNaskhArabicFontFamily
        "cairo" -> CairoFontFamily
        else -> AmiriFontFamily
    }
    val readerTextAlign = when (readerSettings.alignmentKey) {
        "center" -> TextAlign.Center
        "justify" -> TextAlign.Justify
        else -> TextAlign.Start
    }

    val chapterPages = remember(currentChapter?.content, currentChapter?.charsPerPage, readerSettings.pagedMode) {
        val raw = currentChapter?.content.orEmpty()
        if (!readerSettings.pagedMode || raw.isBlank()) listOf(raw)
        else {
            val size = (currentChapter?.charsPerPage ?: 1200L).toInt().coerceIn(400, 2400)
            raw.chunked(size)
        }
    }
    val safePageIndex = currentPageIndex.coerceIn(0, (chapterPages.size - 1).coerceAtLeast(0))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (activeNovel != null && chapters.isNotEmpty()) {
            val totalCh = chapters.size.coerceAtLeast(1)
            val animFrac by animateFloatAsState(
                targetValue = (activeChapterNumber.toFloat() / totalCh.toFloat()).coerceIn(0f, 1f),
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "topReadingLine"
            )
            LinearProgressIndicator(
                progress = { animFrac },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = MaterialTheme.colorScheme.tertiary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
            )
        }

        // Minimal Editorial Reading Bar — auto-collapses during reading
        AnimatedVisibility(
            visible = readerChromeVisible || showLibrarySearch || showEnginePanel || activeNovel == null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = MatnIcons.ReadCodex,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeNovel?.title ?: "القارئ",
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = activeNovel?.let { "${it.authorName} • ${it.allGenres.joinToString("، ")}" }
                                    ?: "اختر عملاً من مكتبة متن",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (activeNovel != null && currentChapter != null) {
                            IconButton(
                                onClick = {
                                    if (backgroundAudioStatus.isActive && backgroundAudioStatus.title.contains(activeNovel.title)) {
                                        onToggleBgAudioPause()
                                    } else {
                                        onStartChapterAudio(activeNovel, currentChapter, downloadedState?.localAudioFilePath)
                                    }
                                },
                                modifier = Modifier.testTag("read_merged_audio_btn")
                            ) {
                                Icon(
                                    imageVector = if (backgroundAudioStatus.isActive && !backgroundAudioStatus.isPaused &&
                                        backgroundAudioStatus.title.contains(activeNovel.title)
                                    ) Icons.Rounded.Pause else Icons.Rounded.Headphones,
                                    contentDescription = "تشغيل/إيقاف الصوت المدمج مع القراءة",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        IconButton(
                            onClick = { showLibrarySearch = !showLibrarySearch },
                            modifier = Modifier.testTag("read_toggle_search_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "بحث وتصفية في اقرأ"
                            )
                        }

                        IconButton(
                            onClick = { showEnginePanel = !showEnginePanel },
                            modifier = Modifier.testTag("read_toggle_engine_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "إعدادات محرك القراءة"
                            )
                        }
                    }
                }

                if (activeNovel != null && currentChapter != null &&
                    (downloadedState?.audioDownloaded == true || currentChapter.hasAudio || activeNovel.hasAudioNarration)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (downloadedState?.audioDownloaded == true && downloadedState.textDownloaded) {
                                "النص والصوت مدمجان — استمع واقرأ معاً"
                            } else {
                                "يتوفر سرد صوتي لهذا الفصل"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        TextButton(
                            onClick = {
                                if (backgroundAudioStatus.isActive && backgroundAudioStatus.title.contains(activeNovel.title)) {
                                    onToggleBgAudioPause()
                                } else {
                                    onStartChapterAudio(activeNovel, currentChapter, downloadedState?.localAudioFilePath)
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(
                                imageVector = if (backgroundAudioStatus.isActive && !backgroundAudioStatus.isPaused) {
                                    Icons.Rounded.Pause
                                } else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (backgroundAudioStatus.isActive && !backgroundAudioStatus.isPaused) "إيقاف مؤقت" else "استمع")
                        }
                    }
                }

                AnimatedVisibility(visible = showLibrarySearch) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text("ابحث في قسم اقرأ بالعنوان أو الكاتب أو الوسم") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("read_search_input"),
                            shape = RoundedCornerShape(10.dp)
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(LiteraryCatalog.genres) { g ->
                                FilterChip(
                                    selected = selectedGenreFilter == g,
                                    onClick = { selectedGenreFilter = g },
                                    label = { Text(g) }
                                )
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("الكل", "مستمرة", "مكتملة")) { st ->
                                FilterChip(
                                    selected = selectedStatusFilter == st,
                                    onClick = { selectedStatusFilter = st },
                                    label = { Text("الحالة: $st") }
                                )
                            }
                            items(listOf("الكل" to "الكل", "all" to "جميع الأعمار", "teen" to "+13", "mature" to "+18")) { (key, lbl) ->
                                FilterChip(
                                    selected = selectedAgeFilter == key,
                                    onClick = { selectedAgeFilter = key },
                                    label = { Text("الفئة: $lbl") }
                                )
                            }
                            items(listOf("الكل", "قصير", "متوسط", "طويل")) { len ->
                                FilterChip(
                                    selected = selectedLengthFilter == len,
                                    onClick = { selectedLengthFilter = len },
                                    label = { Text("الطول: $len") }
                                )
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(filteredLibrary, key = { it.id }) { item ->
                                FilterChip(
                                    selected = activeNovel?.id == item.id,
                                    onClick = {
                                        onSelectNovel(item)
                                        showLibrarySearch = false
                                    },
                                    label = { Text("${item.title} (${item.chapterCount} ف)") }
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = showEnginePanel) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "إعدادات المخطوطة والخط",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(
                                listOf(
                                    "amiri" to "خط أميري",
                                    "noto_naskh" to "خط النسخ",
                                    "cairo" to "خط القاهرة"
                                )
                            ) { (key, lbl) ->
                                FilterChip(
                                    selected = readerSettings.fontFamilyKey == key,
                                    onClick = { onUpdateReaderSettings { it.copy(fontFamilyKey = key) } },
                                    label = { Text(lbl) }
                                )
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf(0 to "وضع الثيم", 1 to "وضع الورق", 2 to "الوضع الليلي")) { (mode, lbl) ->
                                FilterChip(
                                    selected = readerSettings.paperMode == mode,
                                    onClick = { onUpdateReaderSettings { it.copy(paperMode = mode) } },
                                    label = { Text(lbl) }
                                )
                            }
                            items(listOf("right" to "يمين", "justify" to "ضبط", "center" to "توسيط")) { (key, lbl) ->
                                FilterChip(
                                    selected = readerSettings.alignmentKey == key,
                                    onClick = { onUpdateReaderSettings { it.copy(alignmentKey = key) } },
                                    label = { Text(lbl) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("حجم الخط (${readerSettings.fontSizeSp.toInt()})", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(96.dp))
                            Slider(
                                value = readerSettings.fontSizeSp,
                                onValueChange = { sz -> onUpdateReaderSettings { it.copy(fontSizeSp = sz) } },
                                valueRange = 14f..30f,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("تباعد الأسطر (${String.format("%.1f", readerSettings.lineSpacing)})", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(96.dp))
                            Slider(
                                value = readerSettings.lineSpacing,
                                onValueChange = { ls -> onUpdateReaderSettings { it.copy(lineSpacing = ls) } },
                                valueRange = 1.25f..2.3f,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("تقليب الصفحات المرقّمة", style = MaterialTheme.typography.bodySmall)
                            Switch(
                                checked = readerSettings.pagedMode,
                                onCheckedChange = { v -> onUpdateReaderSettings { it.copy(pagedMode = v) } }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("إبقاء الشاشة مضيئة أثناء القراءة", style = MaterialTheme.typography.bodySmall)
                            Switch(
                                checked = readerSettings.keepScreenAwake,
                                onCheckedChange = { v -> onUpdateReaderSettings { it.copy(keepScreenAwake = v) } }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("وضع القراءة بيد واحدة (عمود مدمج)", style = MaterialTheme.typography.bodySmall)
                            Switch(
                                checked = readerSettings.oneHandedMode,
                                onCheckedChange = { v -> onUpdateReaderSettings { it.copy(oneHandedMode = v) } }
                            )
                        }
                    }
                }
                HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            }
        }

        if (activeNovel == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                MatnEditorialEmptyState(
                    icon = MatnIcons.ReadCodex,
                    title = "ابدأ رحلة القراءة في متن",
                    subtitle = "اختر عملاً أدبياً من ديوان التصفّح أو افتح البحث العلوي للوصول الفوري.",
                    actionLabel = "الانتقال إلى تصفّح",
                    onAction = onGoExplore
                )
            }
            return@Column
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                AnimatedVisibility(
                    visible = readerChromeVisible,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    AmbientSoundBar(
                        preset = ambientPreset,
                        isPlaying = ambientPlaying,
                        onTogglePlay = onToggleAmbient,
                        onSelectPreset = onSelectAmbient
                    )
                }
            }

            // Clean Editorial Colophon Header for Work (zero outer box/Card chrome)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        NovelCoverImage(
                            coverKey = activeNovel.coverKey,
                            customCoverUri = activeNovel.customCoverUri,
                            contentDescription = activeNovel.title,
                            modifier = Modifier.size(width = 64.dp, height = 92.dp)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = activeNovel.title,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "${activeNovel.workType} • بقلم ${activeNovel.authorName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                WorkAgeRatingBadge(ageRatingKey = activeNovel.ageRating)
                                Text(
                                    text = if (activeNovel.ratingCount > 0L) {
                                        "${activeNovel.status} • ★ ${String.format("%.1f", activeNovel.averageRating)}"
                                    } else {
                                        "${activeNovel.status} • لا تقييمات بعد"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    if (activeNovel.antiCopyProtected) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.error.copy(alpha = 0.08f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Security,
                                contentDescription = "حماية النسخ",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "حماية المؤلف مفعّلة (FLAG_SECURE) • ${activeNovel.copyrightNotice}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    val totalCh = chapters.size.coerceAtLeast(1)
                    val progressFrac by animateFloatAsState(
                        targetValue = (activeChapterNumber.toFloat() / totalCh.toFloat()).coerceIn(0f, 1f),
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "cardReadingProgress"
                    )
                    val estMinutes = remember(currentChapter?.wordCount) {
                        val words = currentChapter?.wordCount ?: 0L
                        ceil(words / 200.0).toInt().coerceAtLeast(1)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "التقدّم ${(progressFrac * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "الفصل $activeChapterNumber من $totalCh • ~${estMinutes} د قراءة",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progressFrac },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(50)),
                            color = MaterialTheme.colorScheme.tertiary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(
                            listOf(
                                "TBR" to "أرغب بقراءته",
                                "READING" to "أقرأه حالياً",
                                "READ" to "قرأته"
                            )
                        ) { (key, label) ->
                            FilterChip(
                                selected = shelfEntry?.shelfType == key,
                                onClick = { onUpdateShelf(activeNovel.id, key, activeChapterNumber, "") },
                                label = { Text(label) }
                            )
                        }

                        if (activeNovel.downloadPolicy != "none") {
                            item {
                                FilterChip(
                                    selected = downloadedState?.textDownloaded == true,
                                    onClick = {
                                        onToggleDownload(
                                            activeNovel,
                                            !(downloadedState?.textDownloaded ?: false),
                                            downloadedState?.audioDownloaded ?: false,
                                            downloadedState?.localAudioFilePath
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (downloadedState?.textDownloaded == true) Icons.Rounded.CloudDone else Icons.Rounded.Download,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text(if (downloadedState?.textDownloaded == true) "النص محفوظ" else "تنزيل النص") }
                                )
                            }
                            if (activeNovel.downloadPolicy in listOf("both", "audio")) {
                                item {
                                    FilterChip(
                                        selected = downloadedState?.audioDownloaded == true,
                                        onClick = {
                                            onToggleDownload(
                                                activeNovel,
                                                downloadedState?.textDownloaded ?: false,
                                                !(downloadedState?.audioDownloaded ?: false),
                                                currentChapter?.localAudioPath
                                            )
                                        },
                                        leadingIcon = { Icon(Icons.Rounded.Headphones, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        label = { Text(if (downloadedState?.audioDownloaded == true) "الصوت محفوظ" else "تنزيل الصوت") }
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { onRequestRecap(activeNovel, chapters, activeChapterNumber) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("read_recap_button"),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.aiRecapTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(
                            onClick = {
                                likedPulse = true
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onLikeNovel(activeNovel)
                            },
                            modifier = Modifier.testTag("read_like_button")
                        ) {
                            Icon(
                                Icons.Rounded.Favorite,
                                contentDescription = "إعجاب",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.graphicsLayer(scaleX = likeScale, scaleY = likeScale)
                            )
                        }
                        IconButton(
                            onClick = { showQuoteDialog = true },
                            modifier = Modifier.testTag("read_save_quote_button")
                        ) {
                            Icon(Icons.Rounded.FormatQuote, contentDescription = "حفظ اقتباس")
                        }
                        IconButton(
                            onClick = { showReportDialog = true },
                            modifier = Modifier.testTag("read_report_button")
                        ) {
                            Icon(Icons.Rounded.Flag, contentDescription = "إبلاغ عن مخالفة")
                        }
                    }
                }
            }

            // Underlined Chapter Index Tabs (replaces FilterChip row)
            if (chapters.isNotEmpty()) {
                item {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            items(chapters, key = { it.id }) { ch ->
                                val isSel = ch.chapterNumber == activeChapterNumber
                                Column(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clickable { onSelectChapter(ch.chapterNumber) }
                                        .testTag("read_chapter_chip_${ch.chapterNumber}")
                                        .padding(vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "الفصل ${ch.chapterNumber}: ${ch.title}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .width(if (isSel) 28.dp else 0.dp)
                                            .height(2.5.dp)
                                            .background(
                                                if (isSel) MaterialTheme.colorScheme.tertiary else Color.Transparent,
                                                RoundedCornerShape(50)
                                            )
                                    )
                                }
                            }
                        }
                        HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    }
                }
            }

            // Open Book Folio Reading Surface (edge-to-edge paper, zero rounded outer box)
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(pageSurfaceBg),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .then(
                                if (readerSettings.oneHandedMode) Modifier.widthIn(max = 360.dp)
                                else Modifier.fillMaxWidth()
                            )
                            .pointerInput(currentChapter?.id, readerSettings.pagedMode, safePageIndex, chapterPages.size, isRtl) {
                                detectTapGestures(
                                    onTap = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleReaderChrome()
                                    },
                                    onDoubleTap = { pos ->
                                        if (readerSettings.pagedMode && chapterPages.size > 1) {
                                            val tappedLeft = pos.x < size.width * 0.35f
                                            val tappedRight = pos.x > size.width * 0.65f
                                            val goNext = if (isRtl) tappedLeft else tappedRight
                                            val goPrev = if (isRtl) tappedRight else tappedLeft
                                            if (goNext && safePageIndex < chapterPages.lastIndex) {
                                                currentPageIndex = safePageIndex + 1
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            } else if (goPrev && safePageIndex > 0) {
                                                currentPageIndex = safePageIndex - 1
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        }
                                    }
                                )
                            }
                            .padding(horizontal = readerSettings.marginDp.dp, vertical = 18.dp)
                            .testTag("read_page_surface"),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (currentChapter != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "الفصل ${currentChapter.chapterNumber}: ${currentChapter.title}",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = pageTextColor,
                                    fontFamily = readerFontFamily,
                                    modifier = Modifier.weight(1f)
                                )
                                if (readerSettings.pagedMode) {
                                    Text(
                                        text = "ص ${safePageIndex + 1}/${chapterPages.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }
                            MatnArabesqueRule()

                            val bodyText = chapterPages.getOrElse(safePageIndex) { currentChapter.content }
                            val lineHeightSp = (readerSettings.fontSizeSp * readerSettings.lineSpacing).sp
                            Text(
                                text = bodyText,
                                fontFamily = readerFontFamily,
                                fontSize = readerSettings.fontSizeSp.sp,
                                lineHeight = lineHeightSp,
                                textAlign = readerTextAlign,
                                color = pageTextColor,
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (readerSettings.pagedMode && chapterPages.size > 1) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    OutlinedButton(
                                        onClick = { if (safePageIndex > 0) currentPageIndex = safePageIndex - 1 },
                                        enabled = safePageIndex > 0,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("الصفحة السابقة")
                                    }
                                    OutlinedButton(
                                        onClick = { if (safePageIndex < chapterPages.lastIndex) currentPageIndex = safePageIndex + 1 },
                                        enabled = safePageIndex < chapterPages.lastIndex,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("الصفحة التالية")
                                    }
                                }
                            }

                            HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TextButton(
                                    onClick = {
                                        onUpdateShelf(activeNovel.id, "READING", currentChapter.chapterNumber, bodyText.take(120))
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("إشارة مرجعية")
                                }
                                TextButton(
                                    onClick = onOpenNoteDrawer,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(MatnIcons.QuickParchment, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("دفتر القارئ")
                                }
                            }
                        } else {
                            Text(
                                text = "لا توجد فصول منشورة متاحة حالياً في هذا العمل.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = pageTextColor.copy(alpha = 0.72f)
                            )
                        }
                    }
                }
            }

            // Editorial Reviews Ledger (no outer Card frame)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MatnArabesqueRule()
                    Text(
                        text = "انطباعات القرّاء والنقّاد (${workReviews.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )

                    if (activeNovel.authorId != currentUserId) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            (1..5).forEach { star ->
                                val selectedStar = star <= reviewStars
                                val starScale by animateFloatAsState(
                                    targetValue = if (selectedStar) 1.15f else 0.95f,
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                    label = "starScale_$star"
                                )
                                IconButton(
                                    onClick = {
                                        reviewStars = star
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    },
                                    modifier = Modifier.testTag("read_star_$star")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = "تقييم $star نجوم",
                                        tint = if (selectedStar) MaterialTheme.colorScheme.tertiary
                                        else MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.graphicsLayer(scaleX = starScale, scaleY = starScale)
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = reviewText,
                            onValueChange = { reviewText = it },
                            label = { Text("شارك انطباعك النقدي باحترام") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )
                        Button(
                            onClick = {
                                onSubmitReview(activeNovel, reviewStars, reviewText)
                                reviewText = ""
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("read_submit_review_btn"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("نشر التقييم والمراجعة")
                        }
                    }

                    workReviews.forEach { review ->
                        var replyDraft by remember(review.id) { mutableStateOf("") }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(review.reviewerName, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Text("★ ${review.stars}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
                            }
                            if (review.reviewText.isNotBlank()) {
                                Text(review.reviewText, style = MaterialTheme.typography.bodySmall)
                            }
                            if (!review.authorReply.isNullOrBlank()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(2.5.dp)
                                            .height(24.dp)
                                            .background(MaterialTheme.colorScheme.secondary, RoundedCornerShape(50))
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "رد المؤلف: ${review.authorReply}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            } else if (activeNovel.authorId == currentUserId) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OutlinedTextField(
                                        value = replyDraft,
                                        onValueChange = { replyDraft = it },
                                        label = { Text("رد المؤلف") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    Button(
                                        onClick = {
                                            if (replyDraft.isNotBlank()) {
                                                onReplyReview(activeNovel.id, review.id, replyDraft)
                                                replyDraft = ""
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("رد")
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        }
                    }
                }
            }
        }
    }

    if (recapState != null) {
        AlertDialog(
            onDismissRequest = onDismissRecap,
            icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text(strings.aiRecapTitle) },
            text = {
                when (recapState) {
                    is UiState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            Text("جارٍ إعداد ملخص غير حارق للفصول التي قرأتها...")
                        }
                    }
                    is UiState.Error -> {
                        Text(recapState.message, color = MaterialTheme.colorScheme.error)
                    }
                    is UiState.Success -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(recapState.data.headlineAr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(recapState.data.bodyAr, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissRecap) { Text("إغلاق") }
            }
        )
    }

    if (showQuoteDialog) {
        AlertDialog(
            onDismissRequest = { showQuoteDialog = false },
            title = { Text("حفظ اقتباس في دفتر القارئ") },
            text = {
                OutlinedTextField(
                    value = quoteDraft,
                    onValueChange = { quoteDraft = it },
                    label = { Text("اكتب أو ألصق الاقتباس الذي أعجبك") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (quoteDraft.isNotBlank()) {
                            onSaveQuickQuote("اقتباس", quoteDraft)
                            quoteDraft = ""
                        }
                        showQuoteDialog = false
                    }
                ) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showQuoteDialog = false }) { Text("إلغاء") }
            }
        )
    }

    if (showReportDialog && activeNovel != null) {
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text("الإبلاغ عن مخالفة أو انتهاك ملكية") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = reportReason,
                        onValueChange = { reportReason = it },
                        label = { Text("السبب") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reportDetails,
                        onValueChange = { reportDetails = it },
                        label = { Text("تفاصيل البلاغ") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitReport("novel", activeNovel.id, reportReason, reportDetails)
                        reportDetails = ""
                        showReportDialog = false
                    }
                ) { Text("إرسال البلاغ") }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) { Text("إلغاء") }
            }
        )
    }
}
