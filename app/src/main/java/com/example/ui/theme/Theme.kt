package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val MidadDarkColorScheme = darkColorScheme(
    primary = WarmGold,
    onPrimary = MidnightInk,
    primaryContainer = GoldContainerDark,
    onPrimaryContainer = SoftParchmentText,
    secondary = EmeraldMist,
    onSecondary = MidnightInk,
    secondaryContainer = EmeraldContainerDark,
    onSecondaryContainer = SoftParchmentText,
    tertiary = WarmGold,
    background = MidnightInk,
    onBackground = SoftParchmentText,
    surface = VelvetSlate,
    onSurface = SoftParchmentText,
    surfaceVariant = ElevatedSlate,
    onSurfaceVariant = MutedSlateText,
    outline = OutlineDark,
    error = CrimsonShield,
    onError = Color.White
)

private val MidadLightColorScheme = lightColorScheme(
    primary = InkNavy,
    onPrimary = ParchmentLight,
    primaryContainer = GoldContainerLight,
    onPrimaryContainer = InkNavy,
    secondary = EmeraldTeal,
    onSecondary = Color.White,
    secondaryContainer = EmeraldContainerLight,
    onSecondaryContainer = InkNavy,
    tertiary = BurnishedGold,
    background = ParchmentLight,
    onBackground = InkTextLight,
    surface = CreamSurface,
    onSurface = InkTextLight,
    surfaceVariant = WarmSand,
    onSurfaceVariant = MutedInkLight,
    outline = OutlineLight,
    error = CrimsonShield,
    onError = Color.White
)

// Architectural folio shapes — crisp, restrained radii avoiding bubbly template corners
val MidadShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(18.dp)
)

@Composable
fun MidadTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    layoutDirection: LayoutDirection = LayoutDirection.Rtl,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) MidadDarkColorScheme else MidadLightColorScheme

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MidadTypography,
            shapes = MidadShapes,
            content = content
        )
    }
}
