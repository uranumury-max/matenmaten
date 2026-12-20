package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.audio.BackgroundAudioStatus
import com.example.audio.MatnVoiceRecorder
import com.example.audio.MatnAudioPlaybackService
import com.example.data.model.AmbientPreset
import com.example.data.model.AppOverlayDestination
import com.example.data.model.MidadTab
import com.example.data.model.Novel
import com.example.data.model.ReaderNote
import com.example.data.model.WriterIdea
import com.example.ui.theme.LocalMatnStrings
import com.example.ui.theme.localizedLabel
import kotlin.math.abs

@Composable
fun MatnSignatureFooter(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            MatnArabesqueRule(
                modifier = Modifier.padding(horizontal = 28.dp),
                color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f)
            )
            Text(
                text = stringResource(R.string.developer_signature),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 7.dp, start = 12.dp, end = 12.dp)
                    .testTag("developer_signature_footer")
            )
        }
    }
}

@Composable
fun MatnBackgroundAudioBanner(
    status: BackgroundAudioStatus,
    onTogglePause: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!status.isActive) return
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .testTag("background_audio_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(30.dp)
                        .background(MaterialTheme.colorScheme.tertiary, RoundedCornerShape(50))
                )
                Spacer(Modifier.width(10.dp))
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = status.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (status.isPaused) "متوقف مؤقتاً • ${status.subtitle}" else "يعمل بالخلفية • ${status.subtitle}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onTogglePause,
                    modifier = Modifier.testTag("bg_audio_pause_btn")
                ) {
                    Icon(
                        imageVector = if (status.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = if (status.isPaused) "تشغيل" else "إيقاف مؤقت",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onStop,
                    modifier = Modifier.testTag("bg_audio_stop_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Stop,
                        contentDescription = "إيقاف التشغيل",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
        HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    }
}

@Composable
fun AmbientSoundBar(
    preset: AmbientPreset,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onSelectPreset: (AmbientPreset) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .border(
                width = 0.75.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                shape = RoundedCornerShape(10.dp)
            )
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clickable { expanded = !expanded }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = "الأصوات الهادئة",
                        tint = if (isPlaying) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "الأصوات الهادئة: ${preset.labelAr}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isPlaying) "يعمل الآن • اضغط لتغيير الأجواء" else "متوقف • اضغط لاختيار خلفية صوتية",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier.testTag("ambient_play_toggle")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "إيقاف الصوت" else "تشغيل الصوت",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                LazyRow(
                    modifier = Modifier.padding(top = 4.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(AmbientPreset.entries) { item ->
                        FilterChip(
                            selected = preset == item && (isPlaying || item == AmbientPreset.SILENCE),
                            onClick = { onSelectPreset(item) },
                            label = { Text(item.labelAr) },
                            modifier = Modifier.testTag("ambient_chip_${item.key}")
                        )
                    }
                }
            }
        }
    }
}

/**
 * Printed Book Table of Contents ("فهرس الديوان") Drawer + Silk Bookmark Edge Tab on START edge.
 */
@Composable
fun MainNavEdgeDrawer(
    isOpen: Boolean,
    isReceded: Boolean,
    selectedTab: MidadTab,
    displayPenName: String,
    unreadNotificationsCount: Int,
    onToggleOpen: (Boolean) -> Unit,
    onSelectTab: (MidadTab) -> Unit,
    onOpenOverlay: (AppOverlayDestination) -> Unit
) {
    val strings = LocalMatnStrings.current
    val haptic = LocalHapticFeedback.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val tabIcons = remember {
        mapOf(
            MidadTab.READ to MatnIcons.ReadCodex,
            MidadTab.WRITE to MatnIcons.ReedNib,
            MidadTab.EXPLORE to MatnIcons.OctagramStar,
            MidadTab.COMMUNITIES to MatnIcons.MajlisArch,
            MidadTab.LEADERBOARD to MatnIcons.MinaretCrown,
            MidadTab.TUNER to MatnIcons.SalonSoundwave
        )
    }
    val arabicOrdinals = remember { listOf("٠١", "٠٢", "٠٣", "٠٤", "٠٥", "٠٦") }

    BackHandler(enabled = isOpen) {
        onToggleOpen(false)
    }

    var dragPullPx by remember { mutableFloatStateOf(0f) }
    val handleWidth by animateDpAsState(
        targetValue = (if (isReceded) 14.dp else 40.dp) + (dragPullPx.coerceIn(0f, 60f) / 2.8f).dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "navHandleWidth"
    )
    // Intentionally taller than QuickDraft handle (108.dp vs 72.dp) at -0.18f vertical alignment
    val handleHeight by animateDpAsState(
        targetValue = if (isReceded) 76.dp else 108.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "navHandleHeight"
    )
    val handleAlpha by animateFloatAsState(
        targetValue = if (isReceded && dragPullPx <= 1f) 0.56f else 0.98f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "navHandleAlpha"
    )

    val silkBookmarkShape = RoundedCornerShape(topEnd = 8.dp, bottomEnd = 16.dp)

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = isOpen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.48f))
                    .clickable { onToggleOpen(false) }
            )
        }

        if (!isOpen) {
            Box(
                modifier = Modifier
                    .align(BiasAlignment(horizontalBias = -1f, verticalBias = -0.18f))
                    .width(60.dp)
                    .height(148.dp)
                    .pointerInput(isRtl) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var triggered = false
                            var totalInward = 0f
                            val drag = awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
                                val inward = if (isRtl) -over else over
                                if (inward > 0f || abs(over) > 2f) {
                                    change.consume()
                                    totalInward += abs(over)
                                    dragPullPx = totalInward
                                }
                            }
                            if (drag != null) {
                                horizontalDrag(drag.id) { change ->
                                    val dx = change.positionChange().x
                                    val inwardDx = if (isRtl) -dx else dx
                                    if (inwardDx > 0f) {
                                        totalInward += inwardDx
                                        dragPullPx = totalInward
                                        change.consume()
                                        if (totalInward >= 32f && !triggered) {
                                            triggered = true
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            dragPullPx = 0f
                                            onToggleOpen(true)
                                        }
                                    }
                                }
                            }
                            if (!triggered && totalInward >= 22f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleOpen(true)
                            }
                            dragPullPx = 0f
                        }
                    },
                contentAlignment = Alignment.CenterStart
            ) {
                Surface(
                    modifier = Modifier
                        .widthIn(min = 48.dp)
                        .height(handleHeight)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleOpen(true)
                        }
                        .alpha(handleAlpha)
                        .testTag("main_nav_edge_handle"),
                    shape = silkBookmarkShape,
                    color = Color.Transparent
                ) {
                    Box(contentAlignment = Alignment.CenterStart) {
                        Surface(
                            modifier = Modifier
                                .width(handleWidth)
                                .height(handleHeight)
                                .border(
                                    width = 0.85.dp,
                                    color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f),
                                    shape = silkBookmarkShape
                                ),
                            shape = silkBookmarkShape,
                            color = MaterialTheme.colorScheme.secondary,
                            shadowElevation = 6.dp
                        ) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                // Vertical brass stitch inside bookmark ribbon
                                Box(
                                    modifier = Modifier
                                        .width(2.5.dp)
                                        .fillMaxHeight()
                                        .padding(vertical = 8.dp)
                                        .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.7f))
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .padding(vertical = 10.dp, horizontal = 3.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    if (!isReceded || dragPullPx > 8f) {
                                        Icon(
                                            imageVector = MatnIcons.FolioMenuSeal,
                                            contentDescription = strings.openMenuDesc,
                                            tint = MaterialTheme.colorScheme.onSecondary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = if (strings.language.code == "en") "Index" else "متن",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondary
                                        )
                                        if (unreadNotificationsCount > 0) {
                                            Spacer(Modifier.height(4.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.tertiary)
                                            )
                                        }
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .width(3.dp)
                                                .height(34.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.9f))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = isOpen,
            modifier = Modifier.align(Alignment.CenterStart),
            enter = slideInHorizontally(
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                initialOffsetX = { -it }
            ),
            exit = slideOutHorizontally(
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                targetOffsetX = { -it }
            )
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.84f)
                    .widthIn(max = 350.dp)
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { _, dragAmount ->
                            if (dragAmount < -28f) {
                                onToggleOpen(false)
                            }
                        }
                    }
                    .testTag("main_nav_drawer_panel"),
                shape = RoundedCornerShape(topEnd = 18.dp, bottomEnd = 18.dp),
                color = MaterialTheme.colorScheme.background,
                tonalElevation = 6.dp,
                shadowElevation = 14.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                ) {
                    // Clean Book Colophon Header (no bulky nested container)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_app_icon_matn),
                                contentDescription = strings.appName,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .border(1.25.dp, MaterialTheme.colorScheme.tertiary, CircleShape)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = if (strings.language.code == "en") "Matn Index" else "فهرس ${strings.appName}",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = displayPenName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        IconButton(
                            onClick = { onToggleOpen(false) },
                            modifier = Modifier.testTag("main_nav_close_btn")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.closeDrawerDesc)
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    MatnArabesqueRule()

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 8.dp)
                    ) {
                        Text(
                            text = strings.mainSectionsHeader,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                        )

                        // Book Table-of-Contents rows with classic Arabic numbering (٠١..٠٦)
                        MidadTab.entries.forEachIndexed { index, tab ->
                            val isSelected = selectedTab == tab
                            val icon = tabIcons[tab] ?: MatnIcons.ReadCodex
                            val ordinal = arabicOrdinals.getOrElse(index) { "${index + 1}" }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                                        else Color.Transparent
                                    )
                                    .clickable {
                                        onSelectTab(tab)
                                        onToggleOpen(false)
                                    }
                                    .testTag("nav_drawer_${tab.route}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .padding(horizontal = 8.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.dp)
                                            .height(22.dp)
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.tertiary else Color.Transparent,
                                                RoundedCornerShape(50)
                                            )
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = ordinal,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) MaterialTheme.colorScheme.tertiary
                                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = tab.localizedLabel(strings.language),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (index < MidadTab.entries.lastIndex) {
                                    HorizontalDivider(
                                        thickness = 0.5.dp,
                                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        MatnArabesqueRule()
                        Spacer(Modifier.height(8.dp))

                        Text(
                            text = strings.extraEcosystemHeader,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onToggleOpen(false)
                                    onOpenOverlay(AppOverlayDestination.NOTIFICATIONS)
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                                .testTag("nav_drawer_notifications"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadNotificationsCount > 0) {
                                        Badge { Text("$unreadNotificationsCount") }
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(strings.notificationsTitle, style = MaterialTheme.typography.titleSmall)
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onToggleOpen(false)
                                    onOpenOverlay(AppOverlayDestination.ECOSYSTEM_HUB)
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                                .testTag("nav_drawer_ecosystem"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.LibraryBooks, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(strings.ecosystemHubTitle, style = MaterialTheme.typography.titleSmall)
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onToggleOpen(false)
                                    onOpenOverlay(AppOverlayDestination.PROFILE_SETTINGS)
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                                .testTag("nav_drawer_profile"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(strings.profileSettings, style = MaterialTheme.typography.titleSmall)
                        }
                    }

                    HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = strings.developerCredit,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "حقوق الملكية الفكرية للأعمال محفوظة بالكامل لمؤلفيها.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Global Pull-Out QuickDraft / Reader Notebook Drawer on the END edge with silk bookmark handle.
 */
@Composable
fun PullOutSideDrawerOverlay(
    isOpen: Boolean,
    isReceded: Boolean,
    isWriterMode: Boolean,
    activeNovel: Novel?,
    activeChapterNumber: Long,
    readerNotes: List<ReaderNote>,
    writerIdeas: List<WriterIdea>,
    authorNovels: List<Novel>,
    onToggleOpen: (Boolean) -> Unit,
    onSwitchMode: (Boolean) -> Unit,
    onSaveReaderNote: (tag: String, content: String) -> Unit,
    onDeleteReaderNote: (noteId: String) -> Unit,
    onSaveWriterIdea: (
        title: String,
        content: String,
        novelId: String?,
        folder: String,
        tags: String,
        linkUrl: String?,
        imageUri: String?,
        voicePath: String?
    ) -> Unit,
    onDeleteWriterIdea: (ideaId: String) -> Unit,
    onConvertIdeaToChapter: (WriterIdea, Novel?) -> Unit,
    onConvertIdeaToQuote: (WriterIdea) -> Unit,
    onConvertIdeaToCommunityPost: (WriterIdea) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalMatnStrings.current
    val haptic = LocalHapticFeedback.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val voiceRecorder = remember(context) { MatnVoiceRecorder(context) }

    DisposableEffect(Unit) {
        onDispose { voiceRecorder.stopRecording() }
    }

    val activeTagOptions = remember { listOf("نظرية", "اقتباس", "شخصية", "ملاحظة") }
    val folderOptions = remember { listOf("الكل", "أفكار", "شخصيات", "حوارات", "مقتطفات") }

    var selectedTag by remember { mutableStateOf("نظرية") }
    var noteContent by remember { mutableStateOf("") }

    var ideaTitle by remember { mutableStateOf("") }
    var ideaContent by remember { mutableStateOf("") }
    var ideaFolder by remember { mutableStateOf("أفكار") }
    var ideaTags by remember { mutableStateOf("") }
    var ideaLink by remember { mutableStateOf("") }
    var ideaImageUri by remember { mutableStateOf<String?>(null) }
    var ideaVoicePath by remember { mutableStateOf<String?>(null) }
    var isRecordingVoice by remember { mutableStateOf(false) }

    fun closeDraftDrawer() {
        if (isRecordingVoice) {
            ideaVoicePath = voiceRecorder.stopRecording()
            isRecordingVoice = false
        }
        onToggleOpen(false)
    }
    var activeFilterFolder by remember { mutableStateOf("الكل") }
    var selectedTargetNovel by remember(authorNovels) { mutableStateOf(authorNovels.firstOrNull()) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) ideaImageUri = uri.toString()
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val res = voiceRecorder.startRecording("quick_voice")
            isRecordingVoice = res.isSuccess
        }
    }

    BackHandler(enabled = isOpen) {
        closeDraftDrawer()
    }

    var dragPullPx by remember { mutableFloatStateOf(0f) }
    val draftHandleWidth by animateDpAsState(
        targetValue = (if (isReceded) 14.dp else 40.dp) + (dragPullPx.coerceIn(0f, 60f) / 2.8f).dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "draftHandleWidth"
    )
    // Shorter than Nav handle (72.dp vs 108.dp) at +0.18f vertical alignment
    val draftHandleHeight by animateDpAsState(
        targetValue = if (isReceded) 50.dp else 72.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "draftHandleHeight"
    )
    val draftHandleAlpha by animateFloatAsState(
        targetValue = if (isReceded && dragPullPx <= 1f) 0.54f else 0.98f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "draftHandleAlpha"
    )

    val draftTabShape = RoundedCornerShape(topStart = 8.dp, bottomStart = 16.dp)

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = isOpen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.48f))
                    .clickable { closeDraftDrawer() }
            )
        }

        if (!isOpen) {
            Box(
                modifier = Modifier
                    .align(BiasAlignment(horizontalBias = 1f, verticalBias = 0.18f))
                    .width(60.dp)
                    .height(120.dp)
                    .pointerInput(isRtl) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var triggered = false
                            var totalInward = 0f
                            val drag = awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
                                val inward = if (isRtl) over else -over
                                if (inward > 0f || abs(over) > 2f) {
                                    change.consume()
                                    totalInward += abs(over)
                                    dragPullPx = totalInward
                                }
                            }
                            if (drag != null) {
                                horizontalDrag(drag.id) { change ->
                                    val dx = change.positionChange().x
                                    val inwardDx = if (isRtl) dx else -dx
                                    if (inwardDx > 0f) {
                                        totalInward += inwardDx
                                        dragPullPx = totalInward
                                        change.consume()
                                        if (totalInward >= 32f && !triggered) {
                                            triggered = true
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            dragPullPx = 0f
                                            onToggleOpen(true)
                                        }
                                    }
                                }
                            }
                            if (!triggered && totalInward >= 22f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleOpen(true)
                            }
                            dragPullPx = 0f
                        }
                    },
                contentAlignment = Alignment.CenterEnd
            ) {
                Surface(
                    modifier = Modifier
                        .widthIn(min = 48.dp)
                        .height(draftHandleHeight)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleOpen(true)
                        }
                        .alpha(draftHandleAlpha)
                        .testTag("side_drawer_handle_open"),
                    shape = draftTabShape,
                    color = Color.Transparent
                ) {
                    Box(contentAlignment = Alignment.CenterEnd) {
                        Surface(
                            modifier = Modifier
                                .width(draftHandleWidth)
                                .height(draftHandleHeight)
                                .border(
                                    width = 0.85.dp,
                                    color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f),
                                    shape = draftTabShape
                                ),
                            shape = draftTabShape,
                            color = MaterialTheme.colorScheme.primary,
                            shadowElevation = 6.dp
                        ) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .padding(horizontal = 3.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    if (!isReceded || dragPullPx > 8f) {
                                        Icon(
                                            imageVector = MatnIcons.QuickParchment,
                                            contentDescription = "فتح المسودة",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            text = "مسودة",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .width(3.dp)
                                                .height(24.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f))
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .width(2.5.dp)
                                        .fillMaxHeight()
                                        .padding(vertical = 8.dp)
                                        .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.7f))
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = isOpen,
            modifier = Modifier.align(Alignment.CenterEnd),
            enter = slideInHorizontally(
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                initialOffsetX = { it }
            ),
            exit = slideOutHorizontally(
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                targetOffsetX = { it }
            )
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.90f)
                    .widthIn(max = 420.dp)
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { _, dragAmount ->
                            if (dragAmount > 28f) {
                                closeDraftDrawer()
                            }
                        }
                    }
                    .testTag("side_drawer_panel"),
                shape = RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp),
                color = MaterialTheme.colorScheme.background,
                tonalElevation = 6.dp,
                shadowElevation = 12.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            IconButton(
                                onClick = { closeDraftDrawer() },
                                modifier = Modifier.testTag("side_drawer_handle_close")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = strings.closeDrawerDesc,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column {
                                Text(
                                    text = strings.quickDraftTitle,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = strings.quickDraftSubtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        IconButton(onClick = { closeDraftDrawer() }) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.closeDrawerDesc)
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = !isWriterMode,
                            onClick = { onSwitchMode(false) },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            icon = { Icon(MatnIcons.ReadCodex, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.testTag("drawer_mode_reader")
                        ) {
                            Text(strings.readerNotebookMode)
                        }
                        SegmentedButton(
                            selected = isWriterMode,
                            onClick = { onSwitchMode(true) },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            icon = { Icon(MatnIcons.ReedNib, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.testTag("drawer_mode_writer")
                        ) {
                            Text(strings.writerIdeaBankMode)
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    if (!isWriterMode) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.BookmarkAdded, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeNovel?.title ?: "مكتبة متن",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "الفصل رقم $activeChapterNumber",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }

                        HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        Spacer(Modifier.height(6.dp))

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(activeTagOptions) { tag ->
                                FilterChip(
                                    selected = selectedTag == tag,
                                    onClick = { selectedTag = tag },
                                    label = { Text(tag) }
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = noteContent,
                            onValueChange = { noteContent = it },
                            label = { Text("دوّن نظريتك أو اقتباسك السريع") },
                            minLines = 3,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("drawer_note_input"),
                            shape = RoundedCornerShape(10.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                if (noteContent.isNotBlank()) {
                                    onSaveReaderNote(selectedTag, noteContent)
                                    noteContent = ""
                                }
                            },
                            enabled = noteContent.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("drawer_save_note_button"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("حفظ في دفتر القارئ")
                        }

                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "ملاحظاتك المحفوظة (${readerNotes.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(6.dp))

                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(bottom = 16.dp)
                        ) {
                            items(readerNotes, key = { it.id }) { note ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${note.tag} • ${note.novelTitle} (ف ${note.chapterNumber})",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = if (note.synced) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                                contentDescription = if (note.synced) "متزامن" else "أوفلاين",
                                                tint = if (note.synced) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            IconButton(onClick = { onDeleteReaderNote(note.id) }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "حذف الملاحظة",
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = note.content,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(bottom = 16.dp)
                        ) {
                            item {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(folderOptions.filter { it != "الكل" }) { folder ->
                                        FilterChip(
                                            selected = ideaFolder == folder,
                                            onClick = { ideaFolder = folder },
                                            label = { Text(folder) }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = ideaTitle,
                                    onValueChange = { ideaTitle = it },
                                    label = { Text("عنوان المسودة السريعة") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("drawer_idea_title_input"),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                Spacer(Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = ideaContent,
                                    onValueChange = { ideaContent = it },
                                    label = { Text("محتوى الفكرة أو المشهد") },
                                    minLines = 3,
                                    maxLines = 5,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("drawer_idea_content_input"),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = ideaTags,
                                        onValueChange = { ideaTags = it },
                                        label = { Text("وسوم") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    OutlinedTextField(
                                        value = ideaLink,
                                        onValueChange = { ideaLink = it },
                                        label = { Text("رابط مرجعي") },
                                        leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null) },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                }
                                Spacer(Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (ideaImageUri != null) "أُرفقت صورة" else "صورة", maxLines = 1)
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            if (isRecordingVoice) {
                                                ideaVoicePath = voiceRecorder.stopRecording()
                                                isRecordingVoice = false
                                            } else {
                                                val granted = ContextCompat.checkSelfPermission(
                                                    context,
                                                    Manifest.permission.RECORD_AUDIO
                                                ) == PackageManager.PERMISSION_GRANTED
                                                if (granted) {
                                                    isRecordingVoice = voiceRecorder.startRecording("quick_voice").isSuccess
                                                } else {
                                                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isRecordingVoice) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                            contentDescription = null,
                                            tint = if (isRecordingVoice) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = when {
                                                isRecordingVoice -> "إيقاف"
                                                ideaVoicePath != null -> "سُجّل صوت"
                                                else -> "صوت"
                                            },
                                            maxLines = 1
                                        )
                                    }
                                }

                                Spacer(Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        if (ideaTitle.isNotBlank() && ideaContent.isNotBlank()) {
                                            val finalVoicePath = if (isRecordingVoice) {
                                                voiceRecorder.stopRecording().also { isRecordingVoice = false }
                                            } else {
                                                ideaVoicePath
                                            }
                                            onSaveWriterIdea(
                                                ideaTitle,
                                                ideaContent,
                                                selectedTargetNovel?.id,
                                                ideaFolder,
                                                ideaTags,
                                                ideaLink.takeIf { it.isNotBlank() },
                                                ideaImageUri,
                                                finalVoicePath
                                            )
                                            ideaTitle = ""
                                            ideaContent = ""
                                            ideaTags = ""
                                            ideaLink = ""
                                            ideaImageUri = null
                                            ideaVoicePath = null
                                        }
                                    },
                                    enabled = ideaTitle.isNotBlank() && ideaContent.isNotBlank(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("drawer_save_idea_button"),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("حفظ في المسودات السريعة")
                                }

                                if (authorNovels.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text("تحويل لفصل داخل عمل:", style = MaterialTheme.typography.labelMedium)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(authorNovels, key = { it.id }) { novel ->
                                            FilterChip(
                                                selected = selectedTargetNovel?.id == novel.id,
                                                onClick = { selectedTargetNovel = novel },
                                                label = { Text(novel.title, maxLines = 1) }
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(8.dp))
                                MatnEditorialTabStrip(
                                    items = folderOptions,
                                    selectedItem = activeFilterFolder,
                                    labelProvider = { it },
                                    onSelect = { activeFilterFolder = it },
                                    horizontalPadding = 0.dp
                                )
                            }

                            val displayedIdeas = if (activeFilterFolder == "الكل") {
                                writerIdeas
                            } else {
                                writerIdeas.filter { it.folder == activeFilterFolder }
                            }

                            items(displayedIdeas, key = { it.id }) { idea ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${idea.folder} • ${idea.title}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (idea.tags.isNotBlank()) {
                                                Text(
                                                    text = "#${idea.tags}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.secondary
                                                )
                                            }
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = if (idea.synced) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                                contentDescription = null,
                                                tint = if (idea.synced) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            IconButton(onClick = { onDeleteWriterIdea(idea.id) }) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف المسودة", modifier = Modifier.size(20.dp))
                                            }
                                        }
                                    }

                                    if (!idea.imageUri.isNullOrBlank()) {
                                        AsyncImage(
                                            model = idea.imageUri,
                                            contentDescription = idea.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(100.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                    }
                                    Text(
                                        text = idea.content,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!idea.voicePath.isNullOrBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.GraphicEq,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "تسجيل صوتي مرفق",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                onClick = {
                                                    MatnAudioPlaybackService.startPlayback(
                                                        context = context,
                                                        title = idea.title.ifBlank { "تسجيل من المسودة" },
                                                        subtitle = "مسودة صوتية — متن",
                                                        filePath = idea.voicePath
                                                    )
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PlayArrow,
                                                    contentDescription = "تشغيل التسجيل الصوتي",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                    if (!idea.linkUrl.isNullOrBlank()) {
                                        Text(
                                            text = idea.linkUrl,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(
                                            onClick = { onConvertIdeaToChapter(idea, selectedTargetNovel) },
                                            enabled = !idea.converted,
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("convert_idea_${idea.id}")
                                        ) {
                                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (idea.converted) "حُوّلت لفصل" else "لفصل", maxLines = 1)
                                        }
                                        TextButton(
                                            onClick = { onConvertIdeaToQuote(idea) },
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.FormatQuote, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Text("اقتباس", maxLines = 1)
                                        }
                                        TextButton(
                                            onClick = { onConvertIdeaToCommunityPost(idea) },
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Text("للمجتمع", maxLines = 1)
                                        }
                                    }
                                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}