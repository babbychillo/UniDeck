package com.unideck.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Custom Material 3 Expressive vector icon for Semester Wrapped:
 * a soft rounded recap card containing ascending attendance bars
 * crowned with a crisp 4-point sparkle burst.
 */
val SemesterWrappedIcon: ImageVector
    get() {
        val existing = _semesterWrappedIcon
        if (existing != null) return existing
        val icon = ImageVector.Builder(
            name = "SemesterWrapped",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Soft expressive rounded card frame (top-right corner open for sparkle)
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12.2f, 4.2f)
                lineTo(7.4f, 4.2f)
                curveTo(5.19f, 4.2f, 3.4f, 5.99f, 3.4f, 8.2f)
                lineTo(3.4f, 16.4f)
                curveTo(3.4f, 18.61f, 5.19f, 20.4f, 7.4f, 20.4f)
                lineTo(15.6f, 20.4f)
                curveTo(17.81f, 20.4f, 19.6f, 18.61f, 19.6f, 16.4f)
                lineTo(19.6f, 11.6f)
            }
            // Ascending attendance pulse bars (left: short, mid: medium, right: tall)
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(7.8f, 16.2f)
                lineTo(7.8f, 13.4f)
            }
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(11.5f, 16.2f)
                lineTo(11.5f, 10.8f)
            }
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(15.2f, 16.2f)
                lineTo(15.2f, 9.1f)
            }
            // Material You expressive 4-point sparkle burst at top-right
            path(
                fill = SolidColor(Color.Black),
                stroke = null
            ) {
                moveTo(18.5f, 2.0f)
                lineTo(19.45f, 4.75f)
                lineTo(22.2f, 5.7f)
                lineTo(19.45f, 6.65f)
                lineTo(18.5f, 9.4f)
                lineTo(17.55f, 6.65f)
                lineTo(14.8f, 5.7f)
                lineTo(17.55f, 4.75f)
                close()
            }
        }.build()
        _semesterWrappedIcon = icon
        return icon
    }

private var _semesterWrappedIcon: ImageVector? = null
