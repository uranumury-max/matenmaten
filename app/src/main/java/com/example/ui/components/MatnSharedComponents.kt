package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.WorkAgeRating

/**
 * Asymmetric book-cover image with crisp binding-edge spine sheen.
 */
@Composable
fun NovelCoverImage(
    coverKey: String,
    customCoverUri: String?,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val coverShape = RoundedCornerShape(
        topStart = 2.dp,
        bottomStart = 2.dp,
        topEnd = 10.dp,
        bottomEnd = 10.dp
    )
    Box(
        modifier = modifier
            .clip(coverShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(
                width = 0.75.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                shape = coverShape
            )
    ) {
        if (!customCoverUri.isNullOrBlank()) {
            AsyncImage(
                model = customCoverUri,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val drawableId = when (coverKey) {
                "andalus_night" -> R.drawable.img_cover_andalus_night
                "hero_desk" -> R.drawable.img_midad_hero
                else -> R.drawable.img_cover_desert_ink
            }
            Image(
                painter = painterResource(id = drawableId),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Tactile book-spine crease shadow on the binding edge
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(7.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.34f),
                            Color.White.copy(alpha = 0.16f),
                            Color.Transparent
                        )
                    )
                )
        )
    }
}

@Composable
fun WorkAgeRatingBadge(
    ageRatingKey: String,
    modifier: Modifier = Modifier
) {
    val rating = WorkAgeRating.entries.firstOrNull { it.key == ageRatingKey } ?: WorkAgeRating.ALL
    val accentColor = when (rating) {
        WorkAgeRating.MATURE -> MaterialTheme.colorScheme.error
        WorkAgeRating.TEEN -> MaterialTheme.colorScheme.secondary
        WorkAgeRating.ALL -> MaterialTheme.colorScheme.primary
    }
    Surface(
        color = accentColor.copy(alpha = 0.09f),
        shape = RoundedCornerShape(4.dp),
        modifier = modifier.border(
            width = 0.75.dp,
            color = accentColor.copy(alpha = 0.32f),
            shape = RoundedCornerShape(4.dp)
        )
    ) {
        Text(
            text = rating.labelAr,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = accentColor,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

/**
 * Hairline manuscript divider with a centered editorial diamond ("✦").
 */
@Composable
fun MatnArabesqueRule(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.tertiary
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
    ) {
        val midY = size.height / 2f
        val midX = size.width / 2f
        val diamondR = 3.2.dp.toPx()
        val gap = 9.dp.toPx()

        if (midX - gap > 0f) {
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, color.copy(alpha = 0.45f)),
                    startX = 0f,
                    endX = midX - gap
                ),
                start = Offset(0f, midY),
                end = Offset(midX - gap, midY),
                strokeWidth = 0.85.dp.toPx()
            )
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(color.copy(alpha = 0.45f), Color.Transparent),
                    startX = midX + gap,
                    endX = size.width
                ),
                start = Offset(midX + gap, midY),
                end = Offset(size.width, midY),
                strokeWidth = 0.85.dp.toPx()
            )
        }
        val diamond = Path().apply {
            moveTo(midX, midY - diamondR)
            lineTo(midX + diamondR, midY)
            lineTo(midX, midY + diamondR)
            lineTo(midX - diamondR, midY)
            close()
        }
        drawPath(path = diamond, color = color.copy(alpha = 0.82f))
    }
}

/**
 * Subtle whisper watermark geometry for focal live/quote surfaces only (kept restrained).
 */
@Composable
fun MatnAtelierLattice(
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.tertiary
) {
    Canvas(modifier = modifier) {
        val r = size.minDimension * 0.44f
        val cx = size.width * 0.90f
        val cy = size.height * 0.30f
        val stroke = Stroke(width = 0.85.dp.toPx())

        drawCircle(
            color = tint.copy(alpha = 0.08f),
            radius = r,
            center = Offset(cx, cy),
            style = stroke
        )
        val half = r * 0.58f
        val diamond = Path().apply {
            moveTo(cx, cy - half * 1.41f)
            lineTo(cx + half * 1.41f, cy)
            lineTo(cx, cy + half * 1.41f)
            lineTo(cx - half * 1.41f, cy)
            close()
        }
        drawPath(path = diamond, color = tint.copy(alpha = 0.09f), style = stroke)
    }
}

/**
 * Minimal architectural icon stamp (square-folio silhouette rather than rounded bubble).
 */
@Composable
fun MatnMedallionIcon(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    containerSize: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    containerColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
    tint: Color = MaterialTheme.colorScheme.primary,
    borderColor: Color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.38f)
) {
    val stampShape = RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .size(containerSize)
            .clip(stampShape)
            .background(containerColor)
            .border(0.75.dp, borderColor, stampShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Editorial underlined tab strip replacing generic FilterChip strips for primary screen navigation.
 */
@Composable
fun <T> MatnEditorialTabStrip(
    items: List<T>,
    selectedItem: T,
    labelProvider: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    tagPrefix: String? = null,
    horizontalPadding: Dp = 14.dp
) {
    Column(modifier = modifier.fillMaxWidth()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = horizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(items) { item ->
                val label = labelProvider(item)
                val isSelected = item == selectedItem
                Column(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable { onSelect(item) }
                        .then(
                            if (tagPrefix != null) Modifier.testTag("${tagPrefix}$label") else Modifier
                        )
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(5.dp))
                    Box(
                        modifier = Modifier
                            .width(if (isSelected) 24.dp else 0.dp)
                            .height(2.5.dp)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.tertiary else Color.Transparent,
                                RoundedCornerShape(50)
                            )
                    )
                }
            }
        }
        HorizontalDivider(
            thickness = 0.6.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        )
    }
}

/**
 * Clean, open editorial empty state (no boxy frame-in-frame container).
 */
@Composable
fun MatnEditorialEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(34.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground
        )
        MatnArabesqueRule(modifier = Modifier.width(120.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(actionLabel)
                }
            }
        }
    }
}
