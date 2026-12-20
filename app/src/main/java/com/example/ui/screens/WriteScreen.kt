package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.AiAssistantResult
import com.example.audio.MatnVoiceRecorder
import com.example.data.model.AmbientPreset
import com.example.data.model.Chapter
import com.example.data.model.CharacterNode
import com.example.data.model.LiteraryCatalog
import com.example.data.model.Novel
import com.example.data.model.UiState
import com.example.data.model.WorkAgeRating
import com.example.ui.components.AmbientSoundBar
import com.example.ui.components.MatnArabesqueRule
import com.example.ui.components.MatnIcons
import com.example.ui.components.NovelCoverImage
import com.example.ui.components.WorkAgeRatingBadge
import com.example.ui.theme.LocalMatnStrings
import kotlinx.coroutines.flow.Flow
import kotlin.math.ceil

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WriteScreen(
    authorNovelsState: UiState<List<Novel>>,
    activeNovelCharacters: List<CharacterNode>,
    writerAiState: UiState<AiAssistantResult>?,
    ambientPreset: AmbientPreset,
    ambientPlaying: Boolean,
    observeNovelChapters: (Novel) -> Flow<List<Chapter>>,
    onToggleAmbient: () -> Unit,
    onSelectAmbient: (AmbientPreset) -> Unit,
    onCreateNovel: (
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
    ) -> Unit,
    onUpdateNovelMetadata: (
        novel: Novel,
        coverKey: String,
        customCoverUri: String?,
        ageRating: String,
        status: String,
        downloadPolicy: String,
        published: Boolean,
        antiCopyProtected: Boolean
    ) -> Unit,
    onSaveChapter: (
        novel: Novel,
        existingChapterId: String?,
        chapterNumber: Long,
        title: String,
        content: String,
        charsPerPage: Long,
        published: Boolean,
        localAudioPath: String?
    ) -> Unit,
    onDeleteChapter: (Novel, Chapter) -> Unit,
    onPreviewChapterAudio: (Novel, Chapter) -> Unit,
    onSaveCharacterNode: (String, String, String, String) -> Unit,
    onDeleteCharacterNode: (String) -> Unit,
    onRequestWriterAssistant: (String, String) -> Unit,
    onDismissWriterAssistant: () -> Unit,
    onOpenIdeaBankDrawer: () -> Unit,
    onTypingFocusChanged: (Boolean) -> Unit = {},
    onScrollStateChanged: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val strings = LocalMatnStrings.current
    val haptic = LocalHapticFeedback.current
    val voiceRecorder = remember(context) { MatnVoiceRecorder(context) }

    DisposableEffect(Unit) {
        onDispose {
            voiceRecorder.stopRecording()
            onTypingFocusChanged(false)
        }
    }

    val authorNovels = (authorNovelsState as? UiState.Success)?.data.orEmpty()
    var selectedNovelId by remember(authorNovels) { mutableStateOf(authorNovels.firstOrNull()?.id) }
    val selectedNovel = authorNovels.firstOrNull { it.id == selectedNovelId } ?: authorNovels.firstOrNull()

    val chaptersFlow = remember(selectedNovel?.id) {
        if (selectedNovel != null) observeNovelChapters(selectedNovel) else null
    }
    val novelChapters by (chaptersFlow?.collectAsStateWithLifecycle(initialValue = emptyList())
        ?: remember { mutableStateOf(emptyList()) })

    var showCreateWorkForm by remember { mutableStateOf(authorNovels.isEmpty()) }
    var focusMode by remember { mutableStateOf(false) }
    var showAudioStudio by remember { mutableStateOf(false) }
    var showCharacters by remember { mutableStateOf(false) }

    BackHandler(enabled = focusMode) { focusMode = false }

    // New Work Setup States
    var newTitle by remember { mutableStateOf("") }
    var newSynopsis by remember { mutableStateOf("") }
    var newWorkType by remember { mutableStateOf(LiteraryCatalog.workTypes.first()) }
    val newGenres = remember { mutableStateListOf("أدب") }
    var newCustomTags by remember { mutableStateOf("") }
    var newAgeRating by remember { mutableStateOf(WorkAgeRating.ALL.key) }
    var newStatus by remember { mutableStateOf("مستمرة") }
    var newCoverKey by remember { mutableStateOf("desert_ink") }
    var newCustomCoverUri by remember { mutableStateOf<String?>(null) }
    var newCopyrightNotice by remember { mutableStateOf("جميع الحقوق محفوظة للمؤلف") }
    var newDownloadPolicy by remember { mutableStateOf("both") }
    var newExpectedChapters by remember { mutableStateOf("10") }
    var newPublished by remember { mutableStateOf(true) }
    var newAntiCopy by remember { mutableStateOf(true) }

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) newCustomCoverUri = uri.toString()
    }

    // Chapter Editor States
    var editingChapterId by remember(selectedNovel?.id) { mutableStateOf<String?>(null) }
    var chapterNumberInput by remember(selectedNovel?.id, novelChapters.size) {
        mutableStateOf(((novelChapters.maxOfOrNull { it.chapterNumber } ?: 0L) + 1L).toString())
    }
    var chapterTitle by remember(selectedNovel?.id) { mutableStateOf("") }
    var chapterContentField by remember(selectedNovel?.id) { mutableStateOf(TextFieldValue("")) }
    val chapterContentFocusRequester = remember { FocusRequester() }
    val chapterContent = chapterContentField.text
    var charsPerPage by remember { mutableLongStateOf(1200L) }
    var chapterPublished by remember { mutableStateOf(true) }
    var chapterAudioPath by remember(selectedNovel?.id) { mutableStateOf<String?>(null) }
    var isRecordingAudio by remember { mutableStateOf(false) }

    var isActivelyTyping by remember { mutableStateOf(false) }
    var typingPulse by remember { mutableIntStateOf(0) }
    var sessionBaselineWords by remember(selectedNovel?.id, editingChapterId) { mutableIntStateOf(0) }

    val hasSelection = !chapterContentField.selection.collapsed
    LaunchedEffect(typingPulse) {
        if (typingPulse > 0) {
            isActivelyTyping = true
            kotlinx.coroutines.delay(1350L)
            isActivelyTyping = false
        }
    }
    LaunchedEffect(isActivelyTyping, focusMode, hasSelection) {
        onTypingFocusChanged((isActivelyTyping && !hasSelection) || focusMode)
    }

    val listState = rememberLazyListState()
    LaunchedEffect(listState.isScrollInProgress) {
        onScrollStateChanged(listState.isScrollInProgress)
    }

    val undoHistory = remember { mutableStateListOf<String>() }
    val redoHistory = remember { mutableStateListOf<String>() }

    fun setContentProgrammatic(newText: String, cursorEnd: Int = newText.length) {
        chapterContentField = TextFieldValue(
            text = newText,
            selection = TextRange(cursorEnd.coerceIn(0, newText.length))
        )
    }

    fun pushContentEdit(nextField: TextFieldValue, fromTyping: Boolean = true) {
        if (nextField.text != chapterContentField.text) {
            undoHistory.add(chapterContentField.text)
            if (undoHistory.size > 30) undoHistory.removeAt(0)
            redoHistory.clear()
            if (fromTyping) typingPulse++
        }
        chapterContentField = nextField
    }

    fun applyFormatting(prefix: String, suffix: String = prefix) {
        val text = chapterContentField.text
        val start = chapterContentField.selection.min.coerceIn(0, text.length)
        val end = chapterContentField.selection.max.coerceIn(start, text.length)
        val selected = text.substring(start, end)
        val replacement = if (selected.isNotEmpty()) "$prefix$selected$suffix" else "$prefix$suffix"
        val nextText = text.substring(0, start) + replacement + text.substring(end)
        val nextCursor = if (selected.isNotEmpty()) start + replacement.length else start + prefix.length
        pushContentEdit(TextFieldValue(nextText, TextRange(nextCursor)), fromTyping = false)
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    val spellingAlert = remember(chapterContent, chapterContentField.selection) {
        inspectActiveLineSpelling(chapterContent, chapterContentField.selection.start)
    }

    val recordAudioPermission = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val res = voiceRecorder.startRecording("chapter_${selectedNovel?.id ?: "draft"}")
            isRecordingAudio = res.isSuccess
        }
    }

    var charName by remember { mutableStateOf("") }
    var charRole by remember { mutableStateOf("") }
    var charRel by remember { mutableStateOf("") }

    val hideSurroundings = focusMode || (isActivelyTyping && !hasSelection)

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            AnimatedVisibility(
                visible = !hideSurroundings,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AmbientSoundBar(
                        preset = ambientPreset,
                        isPlaying = ambientPlaying,
                        onTogglePlay = onToggleAmbient,
                        onSelectPreset = onSelectAmbient
                    )

                    // Crisp Editorial Desk Header (no nested box/card)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = MatnIcons.ReedNib,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                            Column {
                                Text(
                                    text = "مساحة الكتابة",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "اكتب فصلك، ثم نسّق النص كما تريد.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onOpenIdeaBankDrawer) {
                                Icon(MatnIcons.QuickParchment, contentDescription = "بنك أفكار الكاتب")
                            }
                            FilterChip(
                                selected = showCreateWorkForm,
                                onClick = { showCreateWorkForm = !showCreateWorkForm },
                                leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text("عمل جديد") },
                                modifier = Modifier.testTag("write_toggle_create_work")
                            )
                        }
                    }
                    MatnArabesqueRule(modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
        }

        if (!hideSurroundings) {
            if (showCreateWorkForm) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("تأسيس عمل أدبي جديد", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)

                        OutlinedTextField(
                            value = newTitle,
                            onValueChange = { newTitle = it },
                            label = { Text("عنوان العمل") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("write_new_title"),
                            shape = RoundedCornerShape(10.dp)
                        )
                        OutlinedTextField(
                            value = newSynopsis,
                            onValueChange = { newSynopsis = it },
                            label = { Text("نبذة تشويقية للقراء") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )

                        Text("نوع العمل الأدبي", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(LiteraryCatalog.workTypes) { wt ->
                                FilterChip(
                                    selected = newWorkType == wt,
                                    onClick = { newWorkType = wt },
                                    label = { Text(wt) }
                                )
                            }
                        }

                        Text("التصنيفات الأدبية (اختر تصنيفاً أو أكثر)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            LiteraryCatalog.writableGenres.forEach { g ->
                                val checked = newGenres.contains(g)
                                FilterChip(
                                    selected = checked,
                                    onClick = {
                                        if (checked && newGenres.size > 1) newGenres.remove(g)
                                        else if (!checked) newGenres.add(g)
                                    },
                                    label = { Text(g) },
                                    modifier = Modifier.testTag("write_genre_chip_$g")
                                )
                            }
                        }

                        OutlinedTextField(
                            value = newCustomTags,
                            onValueChange = { newCustomTags = it },
                            label = { Text("وسوم إضافية (اختياري، مفصولة بفاصلة)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )

                        Text("التصنيف العمري المستهدف (إلزامي لحماية القراء)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(WorkAgeRating.entries) { rating ->
                                FilterChip(
                                    selected = newAgeRating == rating.key,
                                    onClick = { newAgeRating = rating.key },
                                    label = { Text(rating.labelAr) },
                                    modifier = Modifier.testTag("write_age_rating_${rating.key}")
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            NovelCoverImage(
                                coverKey = newCoverKey,
                                customCoverUri = newCustomCoverUri,
                                contentDescription = "معاينة الغلاف",
                                modifier = Modifier.size(width = 58.dp, height = 84.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(
                                        listOf(
                                            "desert_ink" to "حبر الصحراء",
                                            "andalus_night" to "ليل أندلسي",
                                            "hero_desk" to "طاولة الكاتب"
                                        )
                                    ) { (key, lbl) ->
                                        FilterChip(
                                            selected = newCoverKey == key && newCustomCoverUri == null,
                                            onClick = {
                                                newCoverKey = key
                                                newCustomCoverUri = null
                                            },
                                            label = { Text(lbl) }
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("صورة غلاف من الجهاز")
                                }
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("مستمرة", "مكتملة")) { st ->
                                FilterChip(selected = newStatus == st, onClick = { newStatus = st }, label = { Text(st) })
                            }
                            items(
                                listOf(
                                    "both" to "تنزيل نص+صوت",
                                    "text" to "تنزيل نص فقط",
                                    "none" to "منع التنزيل"
                                )
                            ) { (pol, lbl) ->
                                FilterChip(selected = newDownloadPolicy == pol, onClick = { newDownloadPolicy = pol }, label = { Text(lbl) })
                            }
                        }

                        OutlinedTextField(
                            value = newCopyrightNotice,
                            onValueChange = { newCopyrightNotice = it },
                            label = { Text("بيان حقوق الملكية والاستخدام") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("نشر للقرّاء فوراً", style = MaterialTheme.typography.bodySmall)
                            Switch(checked = newPublished, onCheckedChange = { newPublished = it })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("حماية ضد النسخ ولقطات الشاشة", style = MaterialTheme.typography.bodySmall)
                            Switch(checked = newAntiCopy, onCheckedChange = { newAntiCopy = it })
                        }

                        Button(
                            onClick = {
                                onCreateNovel(
                                    newTitle,
                                    newSynopsis,
                                    newWorkType,
                                    newGenres.toList(),
                                    newCustomTags,
                                    newAgeRating,
                                    newStatus,
                                    newCoverKey,
                                    newCustomCoverUri,
                                    newCopyrightNotice,
                                    newDownloadPolicy,
                                    newExpectedChapters.toLongOrNull() ?: 10L,
                                    newPublished,
                                    newAntiCopy
                                )
                                newTitle = ""
                                newSynopsis = ""
                                showCreateWorkForm = false
                            },
                            enabled = newTitle.trim().length >= 2 && newGenres.isNotEmpty(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("write_create_novel_btn"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("تأسيس وحفظ العمل")
                        }
                        HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    }
                }
            }

            // Underlined Author Works Index
            if (authorNovels.isNotEmpty()) {
                item {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            items(authorNovels, key = { it.id }) { work ->
                                val isSel = selectedNovel?.id == work.id
                                Column(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clickable { selectedNovelId = work.id }
                                        .testTag("write_select_novel_${work.id}")
                                        .padding(vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "${work.title} (${work.chapterCount} ف)",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .width(if (isSel) 26.dp else 0.dp)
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
        }

        // Open Manuscript Workspace Sheet (zero outer Card enclosure)
        if (selectedNovel != null) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(selectedNovel.title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                WorkAgeRatingBadge(ageRatingKey = selectedNovel.ageRating)
                                Text(
                                    text = selectedNovel.allGenres.joinToString("، "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        FilterChip(
                            selected = focusMode,
                            onClick = { focusMode = !focusMode },
                            leadingIcon = { Icon(Icons.Rounded.CenterFocusStrong, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(if (focusMode) "إنهاء التركيز" else "تركيز") },
                            modifier = Modifier.testTag("write_focus_mode_btn")
                        )
                    }

                    AnimatedVisibility(visible = !hideSurroundings && novelChapters.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(
                                    selected = editingChapterId == null,
                                    onClick = {
                                        editingChapterId = null
                                        chapterNumberInput = ((novelChapters.maxOfOrNull { it.chapterNumber } ?: 0L) + 1L).toString()
                                        chapterTitle = ""
                                        setContentProgrammatic("")
                                        sessionBaselineWords = 0
                                        chapterAudioPath = null
                                    },
                                    label = { Text("+ فصل جديد") }
                                )
                            }
                            items(novelChapters, key = { it.id }) { ch ->
                                FilterChip(
                                    selected = editingChapterId == ch.id,
                                    onClick = {
                                        editingChapterId = ch.id
                                        chapterNumberInput = ch.chapterNumber.toString()
                                        chapterTitle = ch.title
                                        setContentProgrammatic(ch.content)
                                        sessionBaselineWords = ch.content.trim().split(Regex("\\s+")).count { it.isNotBlank() }
                                        charsPerPage = ch.charsPerPage.coerceIn(400L, 2500L)
                                        chapterPublished = ch.published
                                        chapterAudioPath = ch.localAudioPath
                                    },
                                    label = { Text("ف ${ch.chapterNumber}: ${ch.title}") }
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = chapterNumberInput,
                            onValueChange = { chapterNumberInput = it.filter { c -> c.isDigit() } },
                            label = { Text("رقم") },
                            singleLine = true,
                            modifier = Modifier.width(86.dp),
                            shape = RoundedCornerShape(10.dp)
                        )
                        OutlinedTextField(
                            value = chapterTitle,
                            onValueChange = { chapterTitle = it },
                            label = { Text("عنوان الفصل") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("write_chapter_title_input"),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }

                    // Context-aware minimal formatting ribbon
                    AnimatedVisibility(
                        visible = !isActivelyTyping || hasSelection,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            item {
                                IconButton(
                                    onClick = {
                                        setContentProgrammatic(chapterContent)
                                        chapterContentFocusRequester.requestFocus()
                                    },
                                    modifier = Modifier.testTag("write_return_to_last_line")
                                ) {
                                    Icon(
                                        Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "العودة إلى آخر سطر"
                                    )
                                }
                            }
                            item {
                                IconButton(
                                    onClick = {
                                        if (undoHistory.isNotEmpty()) {
                                            redoHistory.add(chapterContent)
                                            setContentProgrammatic(undoHistory.removeAt(undoHistory.lastIndex))
                                        }
                                    },
                                    enabled = undoHistory.isNotEmpty()
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "تراجع")
                                }
                            }
                            item {
                                IconButton(
                                    onClick = {
                                        if (redoHistory.isNotEmpty()) {
                                            undoHistory.add(chapterContent)
                                            setContentProgrammatic(redoHistory.removeAt(redoHistory.lastIndex))
                                        }
                                    },
                                    enabled = redoHistory.isNotEmpty()
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "إعادة")
                                }
                            }
                            items(
                                listOf(
                                    Triple("**", "**", "B"),
                                    Triple("*", "*", "I"),
                                    Triple("__", "__", "U"),
                                    Triple("\n# ", "\n", "H1"),
                                    Triple("«", "»", "«اقتباس»")
                                )
                            ) { (pre, suf, lbl) ->
                                FilterChip(
                                    selected = hasSelection,
                                    onClick = { applyFormatting(pre, suf) },
                                    label = { Text(lbl, fontWeight = FontWeight.Bold) }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = chapterContentField,
                        onValueChange = { pushContentEdit(it, fromTyping = true) },
                        label = { Text("متن الفصل") },
                        minLines = if (hideSurroundings) 13 else 8,
                        modifier = Modifier
                            .focusRequester(chapterContentFocusRequester)
                            .fillMaxWidth()
                            .testTag("write_chapter_content_input"),
                        shape = RoundedCornerShape(10.dp)
                    )

                    AnimatedVisibility(
                        visible = spellingAlert != null && (!isActivelyTyping || hasSelection),
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        if (spellingAlert != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = spellingAlert.hintMessage,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = {
                                        val fixed = applyQuickSpellingCleanup(chapterContent)
                                        pushContentEdit(
                                            TextFieldValue(fixed, TextRange(fixed.length)),
                                            fromTyping = false
                                        )
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("تصحيح سريع")
                                }
                            }
                        }
                    }

                    val charCount = chapterContent.length
                    val wordCount = chapterContent.trim().split(Regex("\\s+")).count { it.isNotBlank() }
                    val sessionDelta = (wordCount - sessionBaselineWords).coerceAtLeast(0)
                    val totalPages = ceil(charCount.coerceAtLeast(1) / charsPerPage.toDouble()).toInt().coerceAtLeast(1)

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (isActivelyTyping) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.tertiary)
                                    )
                                }
                                Text(
                                    text = "$wordCount كلمة • $charCount حرف",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "صفحة $totalPages",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        AnimatedVisibility(visible = !hideSurroundings) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("أحرف/صفحة ($charsPerPage)", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(110.dp))
                                    Slider(
                                        value = charsPerPage.toFloat(),
                                        onValueChange = { charsPerPage = it.toLong() },
                                        valueRange = 400f..2500f,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("نشر هذا الفصل للقرّاء", style = MaterialTheme.typography.bodySmall)
                                    Switch(checked = chapterPublished, onCheckedChange = { chapterPublished = it })
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val finalChapterAudioPath = if (isRecordingAudio) {
                                    voiceRecorder.stopRecording().also { isRecordingAudio = false }
                                } else {
                                    chapterAudioPath
                                }
                                chapterAudioPath = finalChapterAudioPath
                                onSaveChapter(
                                    selectedNovel,
                                    editingChapterId,
                                    chapterNumberInput.toLongOrNull() ?: 1L,
                                    chapterTitle,
                                    chapterContent,
                                    charsPerPage,
                                    chapterPublished,
                                    finalChapterAudioPath
                                )
                            },
                            enabled = chapterTitle.isNotBlank() && chapterContent.isNotBlank(),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("write_save_chapter_btn"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("حفظ الفصل")
                        }

                        OutlinedButton(
                            onClick = { onRequestWriterAssistant(chapterTitle, chapterContent) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("write_ai_assistant_btn"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = "المدقق الأدبي", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تدقيق")
                        }
                    }

                    AnimatedVisibility(visible = !hideSurroundings) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    FilterChip(
                                        selected = showAudioStudio,
                                        onClick = { showAudioStudio = !showAudioStudio },
                                        leadingIcon = { Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        label = { Text("استوديو الصوت") },
                                        modifier = Modifier.testTag("write_audio_studio_chip")
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = showCharacters,
                                        onClick = { showCharacters = !showCharacters },
                                        leadingIcon = { Icon(Icons.Rounded.GroupAdd, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        label = { Text("الشخصيات (${activeNovelCharacters.size})") }
                                    )
                                }
                                val existingEditing = novelChapters.firstOrNull { it.id == editingChapterId }
                                if (existingEditing != null) {
                                    item {
                                        FilterChip(
                                            selected = false,
                                            onClick = {
                                                onDeleteChapter(selectedNovel, existingEditing)
                                                editingChapterId = null
                                                chapterTitle = ""
                                                setContentProgrammatic("")
                                                sessionBaselineWords = 0
                                            },
                                            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                            label = { Text("حذف الفصل") }
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(visible = showAudioStudio) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(10.dp))
                                        .border(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "استوديو الصوت للمؤلف — سجّل سرد الفصل بصوتك ليُدمج مع النص في القارئ",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                if (isRecordingAudio) {
                                                    chapterAudioPath = voiceRecorder.stopRecording()
                                                    isRecordingAudio = false
                                                } else {
                                                    val granted = ContextCompat.checkSelfPermission(
                                                        context,
                                                        Manifest.permission.RECORD_AUDIO
                                                    ) == PackageManager.PERMISSION_GRANTED
                                                    if (granted) {
                                                        val res = voiceRecorder.startRecording("chapter_${selectedNovel.id}")
                                                        isRecordingAudio = res.isSuccess
                                                    } else {
                                                        recordAudioPermission.launch(Manifest.permission.RECORD_AUDIO)
                                                    }
                                                }
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Icon(if (isRecordingAudio) Icons.Rounded.Stop else Icons.Rounded.Mic, contentDescription = null)
                                            Spacer(Modifier.width(6.dp))
                                            Text(if (isRecordingAudio) "إيقاف وحفظ" else "بدء التسجيل")
                                        }
                                        val editingCh = novelChapters.firstOrNull { it.id == editingChapterId }
                                        if (editingCh != null && (editingCh.hasAudio || chapterAudioPath != null)) {
                                            OutlinedButton(
                                                onClick = { onPreviewChapterAudio(selectedNovel, editingCh.copy(localAudioPath = chapterAudioPath ?: editingCh.localAudioPath)) },
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.height(48.dp)
                                            ) {
                                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                                Spacer(Modifier.width(4.dp))
                                                Text("استماع")
                                            }
                                        }
                                    }
                                    if (chapterAudioPath != null) {
                                        Text("ملف التسجيل مرفق وجاهز عند حفظ الفصل.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                    }
                                }
                            }

                            AnimatedVisibility(visible = showCharacters) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = charName, onValueChange = { charName = it }, label = { Text("اسم الشخصية") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp))
                                    OutlinedTextField(value = charRole, onValueChange = { charRole = it }, label = { Text("الدور في العمل") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp))
                                    OutlinedTextField(value = charRel, onValueChange = { charRel = it }, label = { Text("العلاقات والسمات") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp))
                                    Button(
                                        onClick = {
                                            onSaveCharacterNode(selectedNovel.id, charName, charRole, charRel)
                                            charName = ""
                                            charRole = ""
                                            charRel = ""
                                        },
                                        enabled = charName.isNotBlank(),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth().height(48.dp)
                                    ) {
                                        Text("إضافة شخصية")
                                    }
                                    activeNovelCharacters.forEach { node ->
                                        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text("${node.name} (${node.roleInStory})", style = MaterialTheme.typography.labelLarge)
                                                    Text(node.relationships, style = MaterialTheme.typography.bodySmall)
                                                }
                                                IconButton(onClick = { onDeleteCharacterNode(node.id) }) {
                                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف الشخصية")
                                                }
                                            }
                                            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (writerAiState != null) {
        AlertDialog(
            onDismissRequest = onDismissWriterAssistant,
            icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text(strings.aiAssistantTitle) },
            text = {
                when (writerAiState) {
                    is UiState.Loading -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp))
                            Text("جارٍ التدقيق اللغوي اللطيف دون المساس بأسلوبك...")
                        }
                    }
                    is UiState.Error -> Text(writerAiState.message, color = MaterialTheme.colorScheme.error)
                    is UiState.Success -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(writerAiState.data.headlineAr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(writerAiState.data.bodyAr, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissWriterAssistant) { Text("إغلاق") }
            }
        )
    }
}

private data class ActiveLineSpellingInsight(
    val hintMessage: String
)

private fun inspectActiveLineSpelling(text: String, cursorIndex: Int): ActiveLineSpellingInsight? {
    if (text.isBlank()) return null
    val safeCursor = cursorIndex.coerceIn(0, text.length)
    val lineStart = text.lastIndexOf('\n', startIndex = (safeCursor - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
    val lineEnd = text.indexOf('\n', startIndex = safeCursor).let { if (it < 0) text.length else it }
    val activeLine = text.substring(lineStart, lineEnd)
    if (activeLine.isBlank()) return null

    val hasRepeatedWord = Regex("""\b([\p{L}]{2,})\s+\1\b""").containsMatchIn(activeLine)
    val hasSpaceBeforePunct = Regex("""\s+[،.؟!:]""").containsMatchIn(activeLine)
    val hasDoubleSpace = activeLine.contains("  ")
    val missingSpaceAfterComma = Regex("""[،؟][^\s\n"«»)]""").containsMatchIn(activeLine)

    val issues = buildList {
        if (hasRepeatedWord) add("تكرار كلمة متتالية")
        if (hasSpaceBeforePunct) add("فراغ قبل علامة الترقيم")
        if (hasDoubleSpace) add("مسافات مزدوجة")
        if (missingSpaceAfterComma) add("مسافة مفقودة بعد علامة الترقيم")
    }
    if (issues.isEmpty()) return null
    return ActiveLineSpellingInsight(
        hintMessage = "تنبيه لغوي لطيف قرب السطر النشط: ${issues.joinToString(" • ")}"
    )
}

private fun applyQuickSpellingCleanup(text: String): String {
    var result = text
        .replace(Regex("""[ \t]{2,}"""), " ")
        .replace(Regex("""\s+([،.؟!:])"""), "$1")
        .replace(Regex("""([،؟])([^\s\n"«»)])"""), "$1 $2")
    result = result.replace(Regex("""\b([\p{L}]{2,})\s+\1\b"""), "$1")
    return result
}
