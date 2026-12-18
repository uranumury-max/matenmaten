package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FrontHand
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.LiveChatMessage
import com.example.data.model.LiveTunerSession
import com.example.data.model.UiState
import com.example.ui.components.MatnArabesqueRule
import com.example.ui.components.MatnAtelierLattice
import com.example.ui.components.MatnEditorialEmptyState
import com.example.ui.components.MatnIcons
import kotlin.math.sin

@Composable
fun LiveTunerScreen(
    sessionsState: UiState<List<LiveTunerSession>>,
    upcomingSessions: List<LiveTunerSession>,
    liveChatMessages: List<LiveChatMessage>,
    liveReminders: Set<String>,
    tunedSessionId: String?,
    hostedSessionId: String?,
    onStartBroadcast: (novelTitle: String, readingExcerpt: String, category: String, freq: String, isRecorded: Boolean) -> Unit,
    onScheduleBroadcast: (novelTitle: String, category: String, hoursFromNow: Long, isRecorded: Boolean) -> Unit,
    onStopBroadcast: () -> Unit,
    onToggleChatEnabled: (String, Boolean) -> Unit,
    onTuneIn: (LiveTunerSession, Boolean) -> Unit,
    onSendLiveChat: (String, String, Boolean) -> Unit,
    onToggleReminder: (LiveTunerSession, Boolean) -> Unit,
    onRateSession: (String, Int) -> Unit,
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

    val sessions = (sessionsState as? UiState.Success)?.data.orEmpty()
    var browserIndex by remember(sessions.size) { mutableIntStateOf(0) }
    val safeIndex = browserIndex.coerceIn(0, (sessions.size - 1).coerceAtLeast(0))
    val currentStageSession = sessions.firstOrNull { it.id == tunedSessionId } ?: sessions.getOrNull(safeIndex)

    var hostTitle by remember { mutableStateOf("") }
    var hostExcerpt by remember { mutableStateOf("") }
    var hostCategory by remember { mutableStateOf("قراءة رواية") }
    var hostFreq by remember { mutableStateOf("LIVE") }
    var isRecorded by remember { mutableStateOf(true) }
    var scheduleHours by remember { mutableStateOf("3") }
    var listenerChatInput by remember { mutableStateOf("") }

    var showHostPanel by remember(currentStageSession != null, hostedSessionId != null) {
        mutableStateOf(currentStageSession == null || hostedSessionId != null)
    }
    var showAllChat by remember { mutableStateOf(false) }
    var isLiveChatFocused by remember { mutableStateOf(false) }
    var localHandRaised by remember(currentStageSession?.id) { mutableStateOf(false) }
    var selectedStar by remember(currentStageSession?.id) { mutableIntStateOf(0) }

    val raiseHandScale by animateFloatAsState(
        targetValue = if (localHandRaised) 1.04f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "raiseHandScale"
    )

    val pulse = rememberInfiniteTransition(label = "liveWave")
    val wavePhase by pulse.animateFloat(
        initialValue = 0f,
        targetValue = 6.28f,
        animationSpec = infiniteRepeatable(animation = tween(1800), repeatMode = RepeatMode.Restart),
        label = "wavePhase"
    )

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Editorial Acoustic Salon Masthead (zero boxed banner card)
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
                        imageVector = MatnIcons.SalonSoundwave,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "صالون البث الصوتي LIVE",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = "أمسيات قراءة وشعر ونقاش — صوت فقط مع المقطع المقروء والدردشة النصية ورفع اليد.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(2.dp))
                MatnArabesqueRule()
            }
        }

        // Single Intimate Focal Stage for Active Live Stream
        item {
            when (sessionsState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Text(sessionsState.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
                }
                is UiState.Success -> {
                    if (currentStageSession == null) {
                        MatnEditorialEmptyState(
                            icon = MatnIcons.SalonSoundwave,
                            title = "الصالون الصوتي هادئ الآن",
                            subtitle = "لا يوجد بث مباشر نشط في هذه اللحظة — افتتح أمسيتك الصوتية أو جدول موعداً أدناه."
                        )
                    } else {
                        val isJoined = tunedSessionId == currentStageSession.id
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(
                                    width = 0.85.dp,
                                    color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.42f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                        ) {
                            MatnAtelierLattice(modifier = Modifier.matchParentSize())
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { if (sessions.isNotEmpty()) browserIndex = (safeIndex - 1 + sessions.size) % sessions.size },
                                        enabled = sessions.size > 1,
                                        modifier = Modifier.testTag("live_prev_stream_btn")
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "البث السابق")
                                    }

                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "${currentStageSession.frequencyLabel} • ${currentStageSession.streamCategory}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.tertiary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = currentStageSession.novelTitle,
                                            style = MaterialTheme.typography.headlineSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${currentStageSession.hostName} • مستمعون: ${currentStageSession.listenersCount} • رفع يد: ${currentStageSession.raisedHandsCount}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    IconButton(
                                        onClick = { if (sessions.isNotEmpty()) browserIndex = (safeIndex + 1) % sessions.size },
                                        enabled = sessions.size > 1,
                                        modifier = Modifier.testTag("live_next_stream_btn")
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "البث التالي")
                                    }
                                }

                                val waveColor = MaterialTheme.colorScheme.primary
                                val waveAccent = MaterialTheme.colorScheme.tertiary
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    val barCount = 30
                                    val step = size.width / barCount
                                    for (i in 0 until barCount) {
                                        val amp = ((sin(wavePhase + i * 0.45f) + 1f) * 0.5f).coerceIn(0.18f, 1f)
                                        val barH = size.height * amp
                                        val x = i * step + step * 0.5f
                                        drawLine(
                                            color = if (i % 5 == 0) waveAccent else waveColor,
                                            start = Offset(x, (size.height - barH) / 2f),
                                            end = Offset(x, (size.height + barH) / 2f),
                                            strokeWidth = 5f,
                                            cap = StrokeCap.Round
                                        )
                                    }
                                }

                                if (currentStageSession.readingExcerpt.isNotBlank()) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        MatnArabesqueRule(modifier = Modifier.width(120.dp))
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "«${currentStageSession.readingExcerpt}»",
                                            style = MaterialTheme.typography.bodyLarge,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        MatnArabesqueRule(modifier = Modifier.width(120.dp))
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onTuneIn(currentStageSession, false)
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("معاينة")
                                    }
                                    Button(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onTuneIn(currentStageSession, true)
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("live_join_btn")
                                    ) {
                                        Text(if (isJoined) "منضم الآن" else "انضمام للبث")
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            if (localHandRaised) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                            else MaterialTheme.colorScheme.background.copy(alpha = 0.7f),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.MicOff, contentDescription = "المايك مغلق للمستمعين", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (!currentStageSession.chatEnabled) "الدردشة مغلقة حالياً"
                                            else if (localHandRaised) "يدك مرفوعة للمداخلة الكتابية"
                                            else "مشاركة كتابية ورفع يد",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            localHandRaised = true
                                            onSendLiveChat(
                                                currentStageSession.id,
                                                "رفع يده لطلب مداخلة نصية أو سؤال",
                                                true
                                            )
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .graphicsLayer {
                                                scaleX = raiseHandScale
                                                scaleY = raiseHandScale
                                            }
                                            .testTag("live_raise_hand_btn")
                                    ) {
                                        Icon(Icons.Rounded.FrontHand, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (localHandRaised) "مرفوعة" else "رفع اليد")
                                    }
                                }

                                if (hostedSessionId == currentStageSession.id) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("تفعيل دردشة المستمعين", style = MaterialTheme.typography.bodySmall)
                                        Switch(
                                            checked = currentStageSession.chatEnabled,
                                            onCheckedChange = { onToggleChatEnabled(currentStageSession.id, it) }
                                        )
                                    }
                                }

                                if (currentStageSession.chatEnabled) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (liveChatMessages.size > 2) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "دردشة المستمعين (${liveChatMessages.size})",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.secondary
                                                )
                                                TextButton(
                                                    onClick = { showAllChat = !showAllChat },
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                ) {
                                                    Text(if (showAllChat) "طي المحادثة" else "عرض الكل")
                                                }
                                            }
                                        }

                                        val visibleCount = if (showAllChat || isLiveChatFocused) 6 else 2
                                        liveChatMessages.takeLast(visibleCount).forEach { msg ->
                                            Text(
                                                text = "${msg.senderName}: ${msg.body}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (msg.raiseHandSignal) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(
                                                        if (msg.raiseHandSignal) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                                        else MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
                                                        RoundedCornerShape(6.dp)
                                                    )
                                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            OutlinedTextField(
                                                value = listenerChatInput,
                                                onValueChange = { listenerChatInput = it },
                                                label = { Text("تعليق أو سؤال أثناء البث") },
                                                singleLine = true,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .onFocusChanged { isLiveChatFocused = it.isFocused },
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            Button(
                                                onClick = {
                                                    if (listenerChatInput.isNotBlank()) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onSendLiveChat(currentStageSession.id, listenerChatInput, false)
                                                        listenerChatInput = ""
                                                    }
                                                },
                                                enabled = listenerChatInput.isNotBlank(),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.height(50.dp)
                                            ) {
                                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "إرسال")
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("تقييم البث:", style = MaterialTheme.typography.labelMedium)
                                    Row {
                                        (1..5).forEach { st ->
                                            val starScale by animateFloatAsState(
                                                targetValue = if (st <= selectedStar) 1.15f else 1f,
                                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                                label = "liveStar_$st"
                                            )
                                            IconButton(
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    selectedStar = st
                                                    onRateSession(currentStageSession.id, st)
                                                }
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Star,
                                                    contentDescription = "تقييم $st",
                                                    tint = if (st <= selectedStar || selectedStar == 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline,
                                                    modifier = Modifier.graphicsLayer {
                                                        scaleX = starScale
                                                        scaleY = starScale
                                                    }
                                                )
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

        // Collapsible Host & Schedule Section (flat hairline delimited)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { showHostPanel = !showHostPanel },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (hostedSessionId != null) "بثك المباشر نشط الآن" else "تقديم أمسية صوتية أو جدولتها",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = if (showHostPanel) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (showHostPanel) "طي لوحة البث" else "فتح لوحة البث"
                    )
                }

                AnimatedVisibility(
                    visible = showHostPanel,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = hostTitle,
                            onValueChange = { hostTitle = it },
                            label = { Text("عنوان الأمسية أو الرواية المقروءة") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("live_host_title_input"),
                            shape = RoundedCornerShape(10.dp)
                        )
                        OutlinedTextField(
                            value = hostExcerpt,
                            onValueChange = { hostExcerpt = it },
                            label = { Text("نص المقطع الظاهر للمستمعين (اختياري)") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("قراءة رواية", "أمسية شعرية", "جلسة نقدية", "سؤال وجواب")) { cat ->
                                FilterChip(selected = hostCategory == cat, onClick = { hostCategory = cat }, label = { Text(cat) })
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("إتاحة إعادة الاستماع مسجلة بعد البث", style = MaterialTheme.typography.bodySmall)
                            Switch(checked = isRecorded, onCheckedChange = { isRecorded = it })
                        }

                        if (hostedSessionId == null) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onStartBroadcast(hostTitle, hostExcerpt, hostCategory, hostFreq, isRecorded)
                                    },
                                    enabled = hostTitle.isNotBlank(),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("live_start_btn")
                                ) {
                                    Text("بدء البث المباشر", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = {
                                        onScheduleBroadcast(hostTitle, hostCategory, scheduleHours.toLongOrNull() ?: 3L, isRecorded)
                                    },
                                    enabled = hostTitle.isNotBlank(),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("جدولة (${scheduleHours}س)", maxLines = 1)
                                }
                            }
                        } else {
                            Button(
                                onClick = onStopBroadcast,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("live_stop_btn")
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("إنهاء البث المباشر")
                            }
                        }
                    }
                }
            }
        }

        if (upcomingSessions.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    Spacer(Modifier.height(10.dp))
                    Text("بثوث مجدولة قادمة", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                }
            }
            items(upcomingSessions, key = { it.id }) { up ->
                val isScheduled = liveReminders.contains(up.id)
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(up.novelTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${up.hostName} • ${up.streamCategory}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        FilterChip(
                            selected = isScheduled,
                            onClick = { onToggleReminder(up, isScheduled) },
                            leadingIcon = { Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(if (isScheduled) "مضاف للتذكير" else "سأحضر") }
                        )
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                }
            }
        }
    }
}
