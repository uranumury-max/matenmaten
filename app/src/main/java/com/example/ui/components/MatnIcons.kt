package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Handcrafted literary & architectural iconography for "متن", replacing overused
 * generic icons (pen, compass, radio tower, trophy, etc.).
 */
object MatnIcons {

    /**
     * Open manuscript codex with calligraphic bookmark ribbon ("اقرأ").
     */
    val ReadCodex: ImageVector by lazy {
        ImageVector.Builder(
            name = "MatnReadCodex",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Outer codex pages silhouette (stroke)
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.2f, 6.2f)
                quadTo(7.8f, 4.6f, 12f, 7.0f)
                quadTo(16.2f, 4.6f, 20.8f, 6.2f)
                lineTo(20.8f, 18.0f)
                quadTo(16.2f, 16.4f, 12f, 18.8f)
                quadTo(7.8f, 16.4f, 3.2f, 18.0f)
                close()
                // Central binding spine
                moveTo(12f, 7.0f)
                lineTo(12f, 18.8f)
                // Left page lines
                moveTo(5.8f, 9.5f)
                lineTo(9.8f, 9.9f)
                moveTo(5.8f, 12.6f)
                lineTo(9.8f, 13.0f)
                // Right page line
                moveTo(14.2f, 13.6f)
                lineTo(18.2f, 13.2f)
            }
            // Filled bookmark ribbon on right folio
            path(
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.NonZero
            ) {
                moveTo(14.8f, 5.7f)
                lineTo(17.7f, 5.5f)
                lineTo(17.7f, 11.4f)
                lineTo(16.25f, 10.1f)
                lineTo(14.8f, 11.4f)
                close()
            }
            // Lower spine finial diamond
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 19.8f)
                lineTo(13.2f, 21.0f)
                lineTo(12f, 22.2f)
                lineTo(10.8f, 21.0f)
                close()
            }
        }.build()
    }

    /**
     * Classical bamboo reed nib ("قلم القصب") with ink breather & calligraphic stroke ("اكتب").
     */
    val ReedNib: ImageVector by lazy {
        ImageVector.Builder(
            name = "MatnReedNib",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Slanted calligraphy nib body
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Nib shoulders & sharp tip at bottom-left
                moveTo(4.2f, 19.2f)
                lineTo(7.4f, 10.0f)
                lineTo(13.6f, 6.2f)
                lineTo(17.8f, 10.4f)
                lineTo(14.0f, 16.6f)
                close()
                // Brass collar & handle tail
                moveTo(14.2f, 5.6f)
                lineTo(18.6f, 3.2f)
                lineTo(20.8f, 5.4f)
                lineTo(18.4f, 9.8f)
                // Nib central slit from tip to breather dot
                moveTo(4.2f, 19.2f)
                lineTo(10.7f, 12.7f)
                // Ground calligraphy baseline flourish
                moveTo(8.5f, 20.8f)
                quadTo(14.5f, 20.8f, 20.2f, 19.0f)
            }
            // Ink breather jewel in center of nib
            path(fill = SolidColor(Color.Black)) {
                moveTo(11.3f, 11.1f)
                lineTo(12.7f, 12.5f)
                lineTo(11.3f, 13.9f)
                lineTo(9.9f, 12.5f)
                close()
            }
        }.build()
    }

    /**
     * Andalusian 8-pointed star rosette ("النجمة الثمانية") framing a jewel aperture ("تصفّح / اكتشف").
     */
    val OctagramStar: ImageVector by lazy {
        ImageVector.Builder(
            name = "MatnOctagramStar",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Upright square
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.65f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.6f, 5.6f)
                lineTo(18.4f, 5.6f)
                lineTo(18.4f, 18.4f)
                lineTo(5.6f, 18.4f)
                close()
            }
            // Rotated 45° diamond square
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.65f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2.8f)
                lineTo(21.2f, 12f)
                lineTo(12f, 21.2f)
                lineTo(2.8f, 12f)
                close()
            }
            // Inner luminous 4-point star spark
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 8.6f)
                quadTo(12.3f, 11.7f, 15.4f, 12f)
                quadTo(12.3f, 12.3f, 12f, 15.4f)
                quadTo(11.7f, 12.3f, 8.6f, 12f)
                quadTo(11.7f, 11.7f, 12f, 8.6f)
                close()
            }
        }.build()
    }

    /**
     * Literary Salon pointed arch ("قوس المجلس") with twin dialogue sparks ("الدردشات والمجتمعات").
     */
    val MajlisArch: ImageVector by lazy {
        ImageVector.Builder(
            name = "MatnMajlisArch",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Pointed arch outline + base sill
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.2f, 20.2f)
                lineTo(4.2f, 11.2f)
                quadTo(4.5f, 6.2f, 12f, 3.0f)
                quadTo(19.5f, 6.2f, 19.8f, 11.2f)
                lineTo(19.8f, 20.2f)
                moveTo(2.8f, 20.2f)
                lineTo(21.2f, 20.2f)
                // Inner lantern chain
                moveTo(12f, 3.4f)
                lineTo(12f, 7.0f)
                // Conversational arc
                moveTo(8.5f, 15.8f)
                quadTo(12f, 18.0f, 15.5f, 15.8f)
            }
            // Hanging lantern diamond + two Majlis speaker dots
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 6.8f)
                lineTo(13.6f, 8.8f)
                lineTo(12f, 10.8f)
                lineTo(10.4f, 8.8f)
                close()
                // Left participant node
                moveTo(8.4f, 11.8f)
                arcTo(1.5f, 1.5f, 0f, true, true, 8.39f, 11.8f)
                // Right participant node
                moveTo(15.6f, 11.8f)
                arcTo(1.5f, 1.5f, 0f, true, true, 15.59f, 11.8f)
            }
        }.build()
    }

    /**
     * Literary Honor Crown / Obelisk Crest with apex star ("منارة الصدارة").
     */
    val MinaretCrown: ImageVector by lazy {
        ImageVector.Builder(
            name = "MatnMinaretCrown",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Triple literary spire crown
                moveTo(4.0f, 16.4f)
                lineTo(5.6f, 8.8f)
                lineTo(9.2f, 12.2f)
                lineTo(12.0f, 5.4f)
                lineTo(14.8f, 12.2f)
                lineTo(18.4f, 8.8f)
                lineTo(20.0f, 16.4f)
                close()
                // Pedestal bar
                moveTo(5.6f, 19.6f)
                lineTo(18.4f, 19.6f)
            }
            // Apex jewel above central spire
            path(fill = SolidColor(Color.Black)) {
                moveTo(12.0f, 1.8f)
                lineTo(13.2f, 3.3f)
                lineTo(12.0f, 4.8f)
                lineTo(10.8f, 3.3f)
                close()
                // Center jewel inside crown
                moveTo(12.0f, 11.5f)
                lineTo(13.2f, 13.0f)
                lineTo(12.0f, 14.5f)
                lineTo(10.8f, 13.0f)
                close()
            }
        }.build()
    }

    /**
     * Warm Acoustic Salon Halo ("البث المباشر — صوت فقط") replacing cliché radio towers.
     */
    val SalonSoundwave: ImageVector by lazy {
        ImageVector.Builder(
            name = "MatnSalonSoundwave",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Acoustic center capsule & base stand
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 7.2f)
                arcTo(2.4f, 2.4f, 0f, false, true, 14.4f, 9.6f)
                lineTo(14.4f, 13.2f)
                arcTo(2.4f, 2.4f, 0f, false, true, 9.6f, 13.2f)
                lineTo(9.6f, 9.6f)
                arcTo(2.4f, 2.4f, 0f, false, true, 12f, 7.2f)
                close()
            }
            // Concentric warm crescent resonance ripples (left & right) + base arc
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round
            ) {
                // Inner wave arcs
                moveTo(7.1f, 8.2f)
                quadTo(5.2f, 11.4f, 7.1f, 14.6f)
                moveTo(16.9f, 8.2f)
                quadTo(18.8f, 11.4f, 16.9f, 14.6f)
                // Outer wave arcs
                moveTo(4.4f, 6.2f)
                quadTo(1.8f, 11.4f, 4.4f, 16.6f)
                moveTo(19.6f, 6.2f)
                quadTo(22.2f, 11.4f, 19.6f, 16.6f)
                // Minimal pedestal stand
                moveTo(12f, 15.8f)
                lineTo(12f, 20.2f)
                moveTo(8.8f, 20.2f)
                lineTo(15.2f, 20.2f)
            }
            // Live spark diamond above capsule
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2.4f)
                lineTo(13.1f, 3.8f)
                lineTo(12f, 5.2f)
                lineTo(10.9f, 3.8f)
                close()
            }
        }.build()
    }

    /**
     * Quick Parchment Fold ("مسودة") with ink spark for the quick-draft handle & idea bank.
     */
    val QuickParchment: ImageVector by lazy {
        ImageVector.Builder(
            name = "MatnQuickParchment",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.0f, 3.6f)
                lineTo(14.5f, 3.6f)
                lineTo(18.6f, 7.7f)
                lineTo(18.6f, 20.2f)
                lineTo(6.0f, 20.2f)
                close()
                // Corner fold
                moveTo(14.5f, 3.6f)
                lineTo(14.5f, 7.7f)
                lineTo(18.6f, 7.7f)
                // Quick calligraphy lines
                moveTo(8.8f, 11.4f)
                lineTo(15.6f, 11.4f)
                moveTo(8.8f, 15.0f)
                lineTo(13.4f, 15.0f)
            }
            // Swift inspiration spark on bottom-right corner
            path(fill = SolidColor(Color.Black)) {
                moveTo(16.6f, 14.0f)
                quadTo(16.8f, 16.0f, 18.8f, 16.2f)
                quadTo(16.8f, 16.4f, 16.6f, 18.4f)
                quadTo(16.4f, 16.4f, 14.4f, 16.2f)
                quadTo(16.4f, 16.0f, 16.6f, 14.0f)
                close()
            }
        }.build()
    }

    /**
     * Staggered folio lines with diamond seal for the Main Navigation Drawer handle.
     */
    val FolioMenuSeal: ImageVector by lazy {
        ImageVector.Builder(
            name = "MatnFolioMenuSeal",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(4.2f, 6.6f)
                lineTo(19.8f, 6.6f)
                moveTo(4.2f, 12.0f)
                lineTo(14.8f, 12.0f)
                moveTo(4.2f, 17.4f)
                lineTo(17.4f, 17.4f)
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(18.6f, 10.3f)
                lineTo(20.3f, 12.0f)
                lineTo(18.6f, 13.7f)
                lineTo(16.9f, 12.0f)
                close()
            }
        }.build()
    }
}
