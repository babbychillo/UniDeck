package com.unideck.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Clean, minimal Material 3 vector icon for Offline Timetable PDF:
 * single-layer rounded document outline with a subtle folded top-right corner
 * and crisp rounded-stroke `PDF` lettering, tinted automatically by [MaterialTheme.colorScheme].
 */
val MinimalPdfIcon: ImageVector
    get() {
        val existing = _minimalPdfIcon
        if (existing != null) return existing
        val icon = ImageVector.Builder(
            name = "MinimalPdf",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Single-layer rounded document outline with dog-ear corner
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.65f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14.0f, 2.75f)
                lineTo(7.5f, 2.75f)
                curveTo(6.12f, 2.75f, 5.0f, 3.87f, 5.0f, 5.25f)
                lineTo(5.0f, 18.75f)
                curveTo(5.0f, 20.13f, 6.12f, 21.25f, 7.5f, 21.25f)
                lineTo(16.5f, 21.25f)
                curveTo(17.88f, 21.25f, 19.0f, 20.13f, 19.0f, 18.75f)
                lineTo(19.0f, 7.75f)
                close()
            }
            // Subtle folded corner crease
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.65f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14.0f, 2.75f)
                lineTo(14.0f, 6.25f)
                curveTo(14.0f, 7.08f, 14.67f, 7.75f, 15.5f, 7.75f)
                lineTo(19.0f, 7.75f)
            }
            // Letter 'P'
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.35f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.55f, 16.9f)
                lineTo(7.55f, 12.6f)
                lineTo(9.05f, 12.6f)
                curveTo(9.66f, 12.6f, 10.0f, 13.02f, 10.0f, 13.65f)
                curveTo(10.0f, 14.28f, 9.66f, 14.7f, 9.05f, 14.7f)
                lineTo(7.55f, 14.7f)
            }
            // Letter 'D'
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.35f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.35f, 16.9f)
                lineTo(11.35f, 12.6f)
                lineTo(12.2f, 12.6f)
                curveTo(13.25f, 12.6f, 13.85f, 13.4f, 13.85f, 14.75f)
                curveTo(13.85f, 16.1f, 13.25f, 16.9f, 12.2f, 16.9f)
                close()
            }
            // Letter 'F'
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.35f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15.2f, 16.9f)
                lineTo(15.2f, 12.6f)
                lineTo(16.95f, 12.6f)
                moveTo(15.2f, 14.7f)
                lineTo(16.55f, 14.7f)
            }
        }.build()
        _minimalPdfIcon = icon
        return icon
    }

private var _minimalPdfIcon: ImageVector? = null
