package com.example.ui.screens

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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.LeaderboardEntry
import com.example.data.model.UiState
import com.example.ui.components.MatnArabesqueRule
import com.example.ui.components.MatnEditorialEmptyState
import com.example.ui.components.MatnEditorialTabStrip
import com.example.ui.components.MatnIcons
import com.example.ui.theme.LocalMatnStrings

@Composable
fun LeaderboardScreen(
    currentUserId: String,
    leaderboardState: UiState<List<LeaderboardEntry>>,
    onScrollStateChanged: (Boolean) -> Unit = {}
) {
    val strings = LocalMatnStrings.current
    val haptic = LocalHapticFeedback.current
    val listState = rememberLazyListState()

    LaunchedEffect(listState.isScrollInProgress) {
        onScrollStateChanged(listState.isScrollInProgress)
    }
    DisposableEffect(Unit) {
        onDispose { onScrollStateChanged(false) }
    }

    var categoryTab by remember { mutableStateOf("أفضل المبدعين") }
    var seasonTab by remember { mutableStateOf("أسبوعي") }
    var expandedUserId by remember { mutableStateOf<String?>(null) }

    val categories = remember {
        listOf("أفضل المبدعين", "أفضل القرّاء", "أفضل الكتّاب", "أفضل النقّاد")
    }
    val seasons = remember { listOf("أسبوعي", "شهري", "سنوي") }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // Editorial Honor Masthead (no oversized Card wrapper)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = MatnIcons.MinaretCrown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "ديوان الصدارة والمواسم",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = strings.noNumericXpPolicyNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "مانع التحايل مفعّل: لا تُحتسب النقاط للفتح العشوائي أو التكرار المصطنع.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                if (currentUserId == "guest_local") {
                    Text(
                        text = "تتصفح كضيف حالياً — سجّل دخولك لحفظ تقدمك ومنافستك في المواسم السحابية.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.height(2.dp))
                MatnArabesqueRule()
            }
        }

        // Underlined Categories
        item {
            MatnEditorialTabStrip(
                items = categories,
                selectedItem = categoryTab,
                labelProvider = { it },
                onSelect = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    categoryTab = it
                },
                tagPrefix = "leaderboard_cat_",
                horizontalPadding = 16.dp
            )
        }

        // Compact Season Pills
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(seasons) { s ->
                    FilterChip(
                        selected = seasonTab == s,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            seasonTab = s
                        },
                        label = { Text("الموسم: $s") }
                    )
                }
            }
        }

        when (leaderboardState) {
            is UiState.Loading -> {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }

            is UiState.Error -> {
                item {
                    Text(leaderboardState.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
                }
            }

            is UiState.Success -> {
                val sorted = when (categoryTab) {
                    "أفضل القرّاء" -> leaderboardState.data.sortedByDescending { it.chaptersRead }
                    "أفضل الكتّاب" -> leaderboardState.data.sortedByDescending { it.wordsWritten }
                    "أفضل النقّاد" -> leaderboardState.data.sortedByDescending { it.reputation + it.reviewsCount * 10L }
                    else -> leaderboardState.data.sortedByDescending { it.points }
                }

                if (sorted.isEmpty()) {
                    item {
                        MatnEditorialEmptyState(
                            icon = MatnIcons.MinaretCrown,
                            title = "منصّة الصدارة بانتظار المبدعين",
                            subtitle = "لا توجد بيانات صدارة متاحة بعد في هذا الموسم — ابدأ بالقراءة الواعية أو التأليف والمراجعة."
                        )
                    }
                } else {
                    if (sorted.size >= 2) {
                        item {
                            val topThree = listOfNotNull(
                                sorted.getOrNull(1)?.let { 1 to it },
                                sorted.getOrNull(0)?.let { 0 to it },
                                sorted.getOrNull(2)?.let { 2 to it }
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                topThree.forEach { (rankIdx, entry) ->
                                    val isChampion = rankIdx == 0
                                    val isMe = entry.userId == currentUserId
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                                            .background(
                                                when {
                                                    isChampion -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                                                    isMe -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                                    else -> MaterialTheme.colorScheme.surface
                                                }
                                            )
                                            .border(
                                                width = if (isChampion) 1.dp else 0.6.dp,
                                                color = if (isChampion) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                                shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
                                            )
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                expandedUserId = if (expandedUserId == entry.userId) null else entry.userId
                                            }
                                            .padding(horizontal = 8.dp, vertical = if (isChampion) 16.dp else 11.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (isChampion) {
                                            Icon(
                                                imageVector = MatnIcons.MinaretCrown,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(if (isChampion) 34.dp else 28.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isChampion) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.tertiary
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "#${rankIdx + 1}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimary
                                            )
                                        }
                                        Text(
                                            text = entry.penName.ifBlank { "عضو متن" },
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = "${entry.points} XP",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(
                                thickness = 0.6.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }

                    // Tabular Hairline Ledger Rows (zero card stack)
                    itemsIndexed(sorted, key = { _, item -> item.userId }) { idx, entry ->
                        val isMe = entry.userId == currentUserId
                        val isExpanded = expandedUserId == entry.userId
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (isMe) Modifier.background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f))
                                    else Modifier
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    expandedUserId = if (isExpanded) null else entry.userId
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .testTag("leaderboard_row_${entry.userId}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "#${idx + 1}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (idx < 3) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(34.dp),
                                    textAlign = TextAlign.Center
                                )

                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = entry.penName.ifBlank { "عضو متن" },
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (isMe) {
                                            Spacer(Modifier.width(6.dp))
                                            Surface(
                                                color = MaterialTheme.colorScheme.primary,
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = "أنت",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "كلمات: ${entry.wordsWritten} • فصول: ${entry.chaptersRead} • سمعة: ${entry.reputation}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.Verified,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.width(3.dp))
                                        Text(
                                            text = "${entry.points} XP",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(
                                        text = seasonTab,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = isExpanded,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp)
                                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("المراجعات: ${entry.reviewsCount}", style = MaterialTheme.typography.labelSmall)
                                    Text("النقاط: ${entry.points}", style = MaterialTheme.typography.labelSmall)
                                    Text(categoryTab, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }
}
