package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CommunityMessage
import com.example.data.model.CommunityRoom
import com.example.data.model.DefaultCommunityRooms
import com.example.data.model.DirectMessage
import com.example.data.model.Novel
import com.example.data.model.UiState
import com.example.ui.components.MatnEditorialEmptyState
import com.example.ui.components.MatnEditorialTabStrip
import com.example.ui.components.MatnIcons
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun CommunitiesScreen(
    currentUserId: String,
    activeCommunityId: String,
    activeDmPeerId: String?,
    availableNovels: List<Novel>,
    readingProgress: Map<String, Long>,
    messagesState: UiState<List<CommunityMessage>>,
    directMessages: List<DirectMessage>,
    onSelectCommunity: (String) -> Unit,
    onSendMessage: (communityId: String, body: String, channel: String, chapterNumber: Long, replyToSnippet: String?) -> Unit,
    onTogglePinMessage: (String, CommunityMessage) -> Unit,
    onOpenDmWithUser: (String) -> Unit,
    onCloseDm: () -> Unit,
    onSendDirectMessage: (recipientId: String, body: String, sharedNovelTitle: String?) -> Unit,
    onSubmitReport: (String, String, String, String) -> Unit,
    onScrollStateChanged: (Boolean) -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val autoNovelRooms = remember(availableNovels) {
        availableNovels.map { novel ->
            CommunityRoom(
                id = "novel_comm_${novel.id}",
                name = "مجتمع: ${novel.title}",
                description = "مجتمع تلقائي لعمل «${novel.title}» — نقاشات، فصول، نظريات، ولقاء الكاتب.",
                category = novel.workType,
                activeMembersLabel = "${novel.chapterCount} فصول",
                linkedNovelId = novel.id
            )
        }
    }
    val allRooms = remember(autoNovelRooms) { DefaultCommunityRooms + autoNovelRooms }
    val selectedRoom = allRooms.firstOrNull { it.id == activeCommunityId } ?: allRooms.first()

    var subTabDm by remember(activeDmPeerId) { mutableStateOf(activeDmPeerId != null) }
    var activeChannel by remember { mutableStateOf("عام") }
    var chatSearch by remember { mutableStateOf("") }
    var messageDraft by remember { mutableStateOf("") }
    var replySnippet by remember { mutableStateOf<String?>(null) }
    var selectedChapterTag by remember { mutableLongStateOf(1L) }
    var mutedRoom by remember { mutableStateOf(false) }
    val revealedSpoilerIds = remember { mutableStateListOf<String>() }

    var expandedMsgId by remember { mutableStateOf<String?>(null) }
    var isComposerFocused by remember { mutableStateOf(false) }
    var isDmComposerFocused by remember { mutableStateOf(false) }

    var dmPeerInput by remember(activeDmPeerId) { mutableStateOf(activeDmPeerId.orEmpty()) }
    var dmDraft by remember { mutableStateOf("") }
    var shareWorkTitle by remember { mutableStateOf<String?>(null) }

    val messageListState = rememberLazyListState()
    val dmListState = rememberLazyListState()

    val atBottom by remember { derivedStateOf { !messageListState.canScrollForward } }
    val dmAtBottom by remember { derivedStateOf { !dmListState.canScrollForward } }

    LaunchedEffect(messageListState.isScrollInProgress, dmListState.isScrollInProgress) {
        onScrollStateChanged(messageListState.isScrollInProgress || dmListState.isScrollInProgress)
    }
    DisposableEffect(Unit) {
        onDispose { onScrollStateChanged(false) }
    }

    val linkedNovelProgress = selectedRoom.linkedNovelId?.let { readingProgress[it] ?: 1L } ?: 1L
    val channels = remember { listOf("عام", "غرف الفصول", "نظرية الأسبوع", "لقاء الكاتب Q&A") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(top = 10.dp, bottom = 10.dp)
    ) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            SegmentedButton(
                selected = !subTabDm,
                onClick = {
                    subTabDm = false
                    onCloseDm()
                },
                shape = SegmentedButtonDefaults.itemShape(0, 2)
            ) {
                Text("المجالس والنقاشات", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            SegmentedButton(
                selected = subTabDm,
                onClick = { subTabDm = true },
                shape = SegmentedButtonDefaults.itemShape(1, 2)
            ) {
                Text("الرسائل المباشرة", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        Spacer(Modifier.height(6.dp))

        if (!subTabDm) {
            // Rooms horizontal underlined selector
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(allRooms, key = { it.id }) { room ->
                    val isSel = room.id == activeCommunityId
                    Column(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable { onSelectCommunity(room.id) }
                            .testTag("community_chip_${room.id}")
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = room.name,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .width(if (isSel) 24.dp else 0.dp)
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

            // Quiet Editorial Room Masthead (no card box)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.55f))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = MatnIcons.MajlisArch,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedRoom.name,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = selectedRoom.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = { mutedRoom = !mutedRoom }) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsOff,
                        contentDescription = "كتم إشعارات المجتمع",
                        tint = if (mutedRoom) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            MatnEditorialTabStrip(
                items = channels,
                selectedItem = activeChannel,
                labelProvider = { it },
                onSelect = { activeChannel = it },
                tagPrefix = "community_channel_",
                horizontalPadding = 16.dp
            )

            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = chatSearch,
                onValueChange = { chatSearch = it },
                label = { Text("بحث داخل رسائل المجتمع") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(10.dp)
            )
            Spacer(Modifier.height(6.dp))

            val filteredMessages = remember(messagesState, activeChannel, chatSearch) {
                (messagesState as? UiState.Success)?.data.orEmpty().filter { msg ->
                    val matchesCh = activeChannel == "عام" || msg.channel == activeChannel
                    val matchesSearch = chatSearch.isBlank() ||
                        msg.body.contains(chatSearch, ignoreCase = true) ||
                        msg.senderName.contains(chatSearch, ignoreCase = true)
                    matchesCh && matchesSearch
                }.sortedByDescending { it.pinned }
            }

            Box(modifier = Modifier.weight(1f)) {
                LazyColumn(
                    state = messageListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    when (messagesState) {
                        is UiState.Loading -> item {
                            Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }

                        is UiState.Error -> item {
                            Text(messagesState.message, color = MaterialTheme.colorScheme.error)
                        }

                        is UiState.Success -> {
                            if (filteredMessages.isEmpty()) {
                                item {
                                    MatnEditorialEmptyState(
                                        icon = MatnIcons.MajlisArch,
                                        title = "المجلس بانتظار أول مشاركة",
                                        subtitle = "لا توجد رسائل مطابقة في هذا المسار بعد — شارك رأيك أو سؤالك أدناه."
                                    )
                                }
                            } else {
                                items(filteredMessages, key = { it.id }) { msg ->
                                    val isSpoiler = msg.chapterNumber > linkedNovelProgress &&
                                        msg.senderId != currentUserId &&
                                        !revealedSpoilerIds.contains(msg.id)
                                    val isExpanded = expandedMsgId == msg.id

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .pointerInput(msg.id) {
                                                awaitEachGesture {
                                                    val down = awaitFirstDown(requireUnconsumed = false)
                                                    var swiped = false
                                                    awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
                                                        if (abs(over) > 6f && !swiped) {
                                                            swiped = true
                                                            change.consume()
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            replySnippet = "${msg.senderName}: ${msg.body.take(40)}"
                                                        }
                                                    }
                                                }
                                            }
                                            .clickable {
                                                expandedMsgId = if (isExpanded) null else msg.id
                                            }
                                            .padding(vertical = 8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(IntrinsicSize.Min),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(if (msg.pinned) 3.dp else 1.5.dp)
                                                    .fillMaxHeight()
                                                    .background(
                                                        if (msg.pinned) MaterialTheme.colorScheme.tertiary
                                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                                        RoundedCornerShape(50)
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
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Text(
                                                            text = msg.senderName,
                                                            style = MaterialTheme.typography.labelLarge,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(
                                                            text = if (msg.chapterNumber > 0L) "${msg.channel} • ف ${msg.chapterNumber}" else msg.channel,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.secondary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        if (msg.pinned) {
                                                            Spacer(Modifier.width(6.dp))
                                                            Icon(
                                                                imageVector = Icons.Rounded.PushPin,
                                                                contentDescription = "مثبتة",
                                                                tint = MaterialTheme.colorScheme.tertiary,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                        }
                                                    }

                                                    IconButton(onClick = { expandedMsgId = if (isExpanded) null else msg.id }) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.MoreHoriz,
                                                            contentDescription = "خيارات الرسالة",
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }

                                                if (!msg.replyToSnippet.isNullOrBlank()) {
                                                    Text(
                                                        text = "رداً على: ${msg.replyToSnippet}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.secondary,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(6.dp))
                                                            .padding(horizontal = 8.dp, vertical = 5.dp)
                                                    )
                                                }

                                                if (isSpoiler) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .background(MaterialTheme.colorScheme.error.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                                            Spacer(Modifier.width(6.dp))
                                                            Text(
                                                                text = "حماية الحرق: الفصل ${msg.chapterNumber} (أنت عند ف $linkedNovelProgress)",
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.error
                                                            )
                                                        }
                                                        TextButton(
                                                            onClick = { revealedSpoilerIds.add(msg.id) },
                                                            modifier = Modifier.heightIn(min = 48.dp)
                                                        ) {
                                                            Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                                            Spacer(Modifier.width(4.dp))
                                                            Text("عرض")
                                                        }
                                                    }
                                                } else {
                                                    Text(msg.body, style = MaterialTheme.typography.bodyMedium)
                                                }

                                                AnimatedVisibility(
                                                    visible = isExpanded,
                                                    enter = expandVertically() + fadeIn(),
                                                    exit = shrinkVertically() + fadeOut()
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceEvenly
                                                    ) {
                                                        IconButton(onClick = {
                                                            replySnippet = "${msg.senderName}: ${msg.body.take(40)}"
                                                            expandedMsgId = null
                                                        }) {
                                                            Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = "رد", modifier = Modifier.size(18.dp))
                                                        }
                                                        IconButton(onClick = {
                                                            messageDraft = "@${msg.senderName} $messageDraft"
                                                            expandedMsgId = null
                                                        }) {
                                                            Icon(Icons.Rounded.AlternateEmail, contentDescription = "منشن", modifier = Modifier.size(18.dp))
                                                        }
                                                        IconButton(onClick = {
                                                            onTogglePinMessage(activeCommunityId, msg)
                                                            expandedMsgId = null
                                                        }) {
                                                            Icon(
                                                                Icons.Rounded.PushPin,
                                                                contentDescription = "تثبيت",
                                                                tint = if (msg.pinned) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                        IconButton(onClick = {
                                                            onSubmitReport("community_message", msg.id, "مخالفة مجتمع", msg.body.take(80))
                                                            expandedMsgId = null
                                                        }) {
                                                            Icon(Icons.Rounded.Flag, contentDescription = "إبلاغ", modifier = Modifier.size(18.dp))
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                                    }
                                }
                            }
                        }
                    }
                }

                this@Column.AnimatedVisibility(
                    visible = !atBottom && filteredMessages.isNotEmpty(),
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp)
                ) {
                    Surface(
                        onClick = {
                            scope.launch {
                                messageListState.animateScrollToItem((filteredMessages.size - 1).coerceAtLeast(0))
                            }
                        },
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary,
                        shadowElevation = 4.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                            Text("أحدث الرسائل", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (replySnippet != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("رد على: $replySnippet", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        TextButton(onClick = { replySnippet = null }, modifier = Modifier.heightIn(min = 48.dp)) { Text("إلغاء") }
                    }
                }

                val showComposerExtras = atBottom || isComposerFocused || messageDraft.isNotBlank() || replySnippet != null
                AnimatedVisibility(
                    visible = activeChannel == "غرف الفصول" && showComposerExtras,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf(1L, 2L, 3L, 4L, 5L)) { chNum ->
                            FilterChip(
                                selected = selectedChapterTag == chNum,
                                onClick = { selectedChapterTag = chNum },
                                label = { Text("الفصل $chNum") }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = messageDraft,
                        onValueChange = { messageDraft = it },
                        label = { Text("اكتب مشاركتك في $activeChannel") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .onFocusChanged { isComposerFocused = it.isFocused }
                            .testTag("community_message_input"),
                        shape = RoundedCornerShape(10.dp)
                    )
                    Button(
                        onClick = {
                            if (messageDraft.isNotBlank()) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSendMessage(
                                    activeCommunityId,
                                    messageDraft,
                                    activeChannel,
                                    if (activeChannel == "غرف الفصول") selectedChapterTag else 0L,
                                    replySnippet
                                )
                                messageDraft = ""
                                replySnippet = null
                            }
                        },
                        enabled = messageDraft.isNotBlank(),
                        modifier = Modifier.height(52.dp).testTag("community_send_btn"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "إرسال")
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = dmPeerInput,
                        onValueChange = { dmPeerInput = it },
                        label = { Text("معرّف الكاتب أو القارئ للمراسلة") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    )
                    OutlinedButton(
                        onClick = { if (dmPeerInput.isNotBlank()) onOpenDmWithUser(dmPeerInput.trim()) },
                        modifier = Modifier.height(52.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("فتح")
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(availableNovels.filter { it.authorId != currentUserId && it.authorId.isNotBlank() }.distinctBy { it.authorId }) { novel ->
                        FilterChip(
                            selected = activeDmPeerId == novel.authorId,
                            onClick = {
                                dmPeerInput = novel.authorId
                                onOpenDmWithUser(novel.authorId)
                            },
                            label = { Text("مراسلة: ${novel.authorName}") }
                        )
                    }
                }

                LazyColumn(
                    state = dmListState,
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(directMessages, key = { it.id }) { dm ->
                        val isMine = dm.senderId == currentUserId
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isMine) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    else MaterialTheme.colorScheme.surface,
                                    RoundedCornerShape(10.dp)
                                )
                                .border(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                                .padding(12.dp)
                        ) {
                            Text(dm.senderName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Text(dm.body, style = MaterialTheme.typography.bodyMedium)
                            if (!dm.sharedNovelTitle.isNullOrBlank()) {
                                Text("رابط عمل: ${dm.sharedNovelTitle}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = availableNovels.isNotEmpty() && (dmAtBottom || isDmComposerFocused || dmDraft.isNotBlank() || shareWorkTitle != null),
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(availableNovels.take(5)) { n ->
                            FilterChip(
                                selected = shareWorkTitle == n.title,
                                onClick = { shareWorkTitle = if (shareWorkTitle == n.title) null else n.title },
                                label = { Text("إرفاق: ${n.title}") }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = dmDraft,
                        onValueChange = { dmDraft = it },
                        label = { Text("رسالة خاصة محمية") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .onFocusChanged { isDmComposerFocused = it.isFocused },
                        shape = RoundedCornerShape(10.dp)
                    )
                    Button(
                        onClick = {
                            val target = activeDmPeerId ?: dmPeerInput.trim()
                            if (target.isNotBlank() && dmDraft.isNotBlank()) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSendDirectMessage(target, dmDraft, shareWorkTitle)
                                dmDraft = ""
                                shareWorkTitle = null
                            }
                        },
                        enabled = (activeDmPeerId != null || dmPeerInput.isNotBlank()) && dmDraft.isNotBlank(),
                        modifier = Modifier.height(52.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "إرسال رسالة مباشرة")
                    }
                }
            }
        }
    }
}
