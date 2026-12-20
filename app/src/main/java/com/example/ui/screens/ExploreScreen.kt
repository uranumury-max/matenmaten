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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.LiteraryCatalog
import com.example.data.model.Novel
import com.example.data.model.UiState
import com.example.ui.components.MatnArabesqueRule
import com.example.ui.components.MatnEditorialEmptyState
import com.example.ui.components.MatnEditorialTabStrip
import com.example.ui.components.MatnIcons
import com.example.ui.components.NovelCoverImage
import com.example.ui.components.WorkAgeRatingBadge

@Composable
fun ExploreScreen(
    novelsState: UiState<List<Novel>>,
    readingProgress: Map<String, Long>,
    onOpenNovel: (Novel, Long) -> Unit,
    onMessageAuthor: (String) -> Unit,
    onScrollStateChanged: (Boolean) -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    val listState = rememberLazyListState()

    LaunchedEffect(listState.isScrollInProgress) {
        onScrollStateChanged(listState.isScrollInProgress)
    }
    DisposableEffect(Unit) {
        onDispose { onScrollStateChanged(false) }
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedGenre by remember { mutableStateOf("الكل") }
    var selectedWorkType by remember { mutableStateOf("الكل") }
    var selectedStatus by remember { mutableStateOf("الكل") }
    var selectedAgeFilter by remember { mutableStateOf("الكل") }
    var selectedLength by remember { mutableStateOf("الكل") }
    var selectedFeedTab by remember { mutableStateOf("الكل") }
    var onlyWithAudio by remember { mutableStateOf(false) }
    var showAdvancedFilters by remember { mutableStateOf(false) }

    val activeFilterCount = listOf(
        selectedGenre != "الكل",
        selectedWorkType != "الكل",
        selectedStatus != "الكل",
        selectedAgeFilter != "الكل",
        selectedLength != "الكل",
        onlyWithAudio
    ).count { it }

    val hasActiveFilters = searchQuery.isNotBlank() ||
        selectedFeedTab != "الكل" ||
        activeFilterCount > 0

    val feedTabs = remember {
        listOf("الكل", "الأكثر قراءة", "أعمال جديدة", "كتّاب جدد", "تحتوي صوت", "مكتملة")
    }
    val totalCatalogCount = (novelsState as? UiState.Success)?.data?.size ?: 0

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // Editorial Masthead (no oversized template hero banner)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = MatnIcons.OctagramStar,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "ديوان متن",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (totalCatalogCount > 0) {
                        Text(
                            text = "$totalCatalogCount عمل",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Text(
                    text = "أعمال منشورة للقراءة، مع بحث حسب العنوان أو اسم الكاتب.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                MatnArabesqueRule()
            }
        }

        // Sleek Search & Compact Filter Trigger
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("ابحث بالعنوان أو الكاتب أو الوسوم") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("explore_search_input"),
                    shape = RoundedCornerShape(10.dp)
                )
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showAdvancedFilters = !showAdvancedFilters
                    },
                    color = if (showAdvancedFilters || activeFilterCount > 0) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(52.dp)
                        .border(
                            width = 0.75.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(10.dp)
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.FilterList,
                            contentDescription = "تصفيات متقدمة",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        if (activeFilterCount > 0) {
                            Text(
                                text = "$activeFilterCount",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // Underlined Discovery Feed Tabs
        item {
            Spacer(Modifier.height(4.dp))
            MatnEditorialTabStrip(
                items = feedTabs,
                selectedItem = selectedFeedTab,
                labelProvider = { it },
                onSelect = { selectedFeedTab = it },
                tagPrefix = "explore_feed_tab_",
                horizontalPadding = 16.dp
            )
        }

        // Compact Literary Genre Strip
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(LiteraryCatalog.genres) { g ->
                    val isSelected = selectedGenre == g
                    Surface(
                        onClick = { selectedGenre = g },
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .border(
                                width = 0.75.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(6.dp)
                            )
                            .testTag("explore_genre_chip_$g")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = g,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Collapsible Detailed Filters
        item {
            AnimatedVisibility(
                visible = showAdvancedFilters,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f))
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = onlyWithAudio,
                                onClick = { onlyWithAudio = !onlyWithAudio },
                                leadingIcon = { Icon(Icons.Rounded.Headphones, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text("بصوت المؤلف") }
                            )
                        }
                        items(listOf("الكل", "مستمرة", "مكتملة")) { st ->
                            FilterChip(
                                selected = selectedStatus == st,
                                onClick = { selectedStatus = st },
                                label = { Text("الحالة: $st") }
                            )
                        }
                        items(listOf("الكل" to "الكل", "all" to "جميع الأعمار", "teen" to "+13", "mature" to "+18")) { (key, lbl) ->
                            FilterChip(
                                selected = selectedAgeFilter == key,
                                onClick = { selectedAgeFilter = key },
                                label = { Text("الفئة: $lbl") },
                                modifier = Modifier.testTag("explore_age_chip_$key")
                            )
                        }
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(listOf("الكل", "قصير", "متوسط", "طويل")) { len ->
                            FilterChip(
                                selected = selectedLength == len,
                                onClick = { selectedLength = len },
                                label = { Text("الطول: $len") }
                            )
                        }
                        items(listOf("الكل") + LiteraryCatalog.workTypes) { wt ->
                            FilterChip(
                                selected = selectedWorkType == wt,
                                onClick = { selectedWorkType = wt },
                                label = { Text(wt) }
                            )
                        }
                    }
                    HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                }
            }
        }

        when (novelsState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            is UiState.Error -> {
                item {
                    Text(
                        text = novelsState.message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            is UiState.Success -> {
                val filtered = novelsState.data
                    .filter { novel ->
                        val q = searchQuery.trim()
                        val matchesQ = q.isEmpty() ||
                            novel.title.contains(q, ignoreCase = true) ||
                            novel.authorName.contains(q, ignoreCase = true) ||
                            novel.customTags.contains(q, ignoreCase = true)
                        val matchesGenre = selectedGenre == "الكل" ||
                            novel.allGenres.any { it.equals(selectedGenre, ignoreCase = true) }
                        val matchesType = selectedWorkType == "الكل" || novel.workType == selectedWorkType
                        val matchesStatus = selectedStatus == "الكل" || novel.status == selectedStatus
                        val matchesAge = selectedAgeFilter == "الكل" || novel.ageRating == selectedAgeFilter
                        val matchesLength = when (selectedLength) {
                            "قصير" -> novel.chapterCount <= 3L && novel.wordCount < 5000L
                            "متوسط" -> novel.chapterCount in 4L..15L || novel.wordCount in 5000L..25000L
                            "طويل" -> novel.chapterCount > 15L || novel.wordCount > 25000L
                            else -> true
                        }
                        val matchesAudio = !onlyWithAudio || novel.hasAudioNarration
                        val matchesFeedTab = when (selectedFeedTab) {
                            "تحتوي صوت" -> novel.hasAudioNarration
                            "مكتملة" -> novel.status == "مكتملة"
                            "كتّاب جدد" -> novel.likesCount < 25L
                            else -> true
                        }
                        matchesQ && matchesGenre && matchesType && matchesStatus && matchesAge && matchesLength && matchesAudio && matchesFeedTab
                    }
                    .let { list ->
                        when (selectedFeedTab) {
                            "الأكثر قراءة" -> list.sortedByDescending { it.likesCount + it.ratingCount * 5L }
                            "أعمال جديدة" -> list.sortedByDescending { it.createdAt?.seconds ?: 0L }
                            "كتّاب جدد" -> list.sortedBy { it.likesCount }
                            else -> list
                        }
                    }

                item {
                    AnimatedVisibility(
                        visible = hasActiveFilters,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "النتائج: ${filtered.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            TextButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    searchQuery = ""
                                    selectedGenre = "الكل"
                                    selectedWorkType = "الكل"
                                    selectedStatus = "الكل"
                                    selectedAgeFilter = "الكل"
                                    selectedLength = "الكل"
                                    selectedFeedTab = "الكل"
                                    onlyWithAudio = false
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("مسح المرشحات")
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        MatnEditorialEmptyState(
                            icon = MatnIcons.OctagramStar,
                            title = if (novelsState.data.isEmpty()) "ديوان متن ينتظر أولى حكاياته" else "لا توجد أعمال مطابقة",
                            subtitle = if (novelsState.data.isEmpty()) {
                                "لا توجد أعمال منشورة بعد — يمكنك البدء بإنشاء ونشر عملك الأول من قسم «اكتب»."
                            } else {
                                "جرّب تخفيف مرشحات البحث أو مراجعة التصنيف العمري في إعدادات ملفك."
                            }
                        )
                    }
                } else {
                    itemsIndexed(filtered, key = { _, it -> it.id }) { idx, novel ->
                        val isSpotlight = idx == 0 && !hasActiveFilters && filtered.size > 1
                        val lastCh = readingProgress[novel.id] ?: 1L
                        val interactionSource = remember { MutableInteractionSource() }
                        val isPressed by interactionSource.collectIsPressedAsState()
                        val pressScale by animateFloatAsState(
                            targetValue = if (isPressed) 0.985f else 1f,
                            animationSpec = spring(stiffness = Spring.StiffnessMedium),
                            label = "novelRowPress"
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    scaleX = pressScale
                                    scaleY = pressScale
                                }
                                .then(
                                    if (isSpotlight) Modifier.background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f))
                                    else Modifier
                                )
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null
                                ) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenNovel(novel, lastCh)
                                }
                                .padding(horizontal = 16.dp, vertical = if (isSpotlight) 16.dp else 13.dp)
                                .testTag("explore_novel_card_${novel.id}")
                        ) {
                            if (isSpotlight) {
                                Text(
                                    text = "✦ مختارات الديوان",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(8.dp))
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                NovelCoverImage(
                                    coverKey = novel.coverKey,
                                    customCoverUri = novel.customCoverUri,
                                    contentDescription = novel.title,
                                    modifier = Modifier.size(
                                        width = if (isSpotlight) 94.dp else 74.dp,
                                        height = if (isSpotlight) 136.dp else 108.dp
                                    )
                                )

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = novel.title,
                                            style = if (isSpotlight) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleLarge,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        WorkAgeRatingBadge(ageRatingKey = novel.ageRating)
                                    }

                                    Text(
                                        text = "${novel.workType} • ${novel.authorName} • ${novel.status}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    if (novel.synopsis.isNotBlank()) {
                                        Text(
                                            text = novel.synopsis,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = if (isSpotlight) 3 else 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    val inlineTags = buildList {
                                        addAll(novel.allGenres.take(3))
                                        if (novel.hasAudioNarration) add("صوتي + نصي")
                                    }.joinToString(" · ")
                                    if (inlineTags.isNotBlank()) {
                                        Text(
                                            text = inlineTags,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.tertiary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Spacer(Modifier.height(2.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val chapterLabel = when (novel.chapterCount) {
                                            0L -> "لا توجد فصول"
                                            1L -> "فصل واحد"
                                            2L -> "فصلان"
                                            in 3L..10L -> "${novel.chapterCount} فصول"
                                            else -> "${novel.chapterCount} فصلًا"
                                        }
                                        val ratingLabel = if (novel.ratingCount > 0L) {
                                            "★ ${String.format("%.1f", novel.averageRating)} · ${novel.ratingCount} تقييم"
                                        } else {
                                            "لا توجد تقييمات"
                                        }
                                        Text(
                                            text = "$chapterLabel · $ratingLabel",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )

                                        Spacer(Modifier.width(6.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (novel.authorId.isNotBlank()) {
                                                IconButton(
                                                    onClick = { onMessageAuthor(novel.authorId) },
                                                    modifier = Modifier
                                                        .border(
                                                            0.75.dp,
                                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                                            RoundedCornerShape(8.dp)
                                                        )
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.ChatBubbleOutline,
                                                        contentDescription = "مراسلة المؤلف",
                                                        modifier = Modifier.size(17.dp)
                                                    )
                                                }
                                            }
                                            Button(
                                                onClick = { onOpenNovel(novel, lastCh) },
                                                modifier = Modifier.height(48.dp),
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp)
                                            ) {
                                                Icon(MatnIcons.ReadCodex, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = if (readingProgress.containsKey(novel.id)) "متابعة ($lastCh)" else "اقرأ",
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (isSpotlight) {
                            MatnArabesqueRule(modifier = Modifier.padding(horizontal = 16.dp))
                        } else {
                            HorizontalDivider(
                                thickness = 0.6.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
