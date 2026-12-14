package com.unideck.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Custom bold, rounded-cap circular Undo icon:
 * - Broad ~278° counter-clockwise circular arc with a clean open gap on the lower-left
 * - Crisp left-pointing chevron arrowhead at the top-left end of the loop
 * - Styled with round caps and joins for high legibility at 20.dp–24.dp
 */
val UndoRoundedLoopIcon: ImageVector
    get() {
        val existing = _undoRoundedLoopIcon
        if (existing != null) return existing
        val icon = ImageVector.Builder(
            name = "UndoRoundedLoop",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Broad circular arc (~278° sweep clockwise from top-left to lower-left,
            // representing a counter-clockwise undo motion ending at the top-left tip).
            // Circle center (12.4, 12.6), radius 7.1, start 222° (7.12, 7.85) -> end 140° (6.96, 17.16).
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.12f, 7.85f)
                arcTo(
                    horizontalEllipseRadius = 7.1f,
                    verticalEllipseRadius = 7.1f,
                    theta = 0f,
                    isMoreThanHalf = true,
                    isPositiveArc = true,
                    x1 = 6.96f,
                    y1 = 17.16f
                )
            }
            // Bold left-pointing chevron arrowhead at the top-left end of the curve.
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.1f, 3.85f)
                lineTo(6.45f, 8.45f)
                lineTo(11.05f, 8.05f)
            }
        }.build()
        _undoRoundedLoopIcon = icon
        return icon
    }

private var _undoRoundedLoopIcon: ImageVector? = null
