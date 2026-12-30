package com.unideck.app.ui.companions.freeday

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.sin

/**
 * Shared dark-slate shadow tint (never pure #000000).
 */
internal val COMPANION_SHADOW_DARK = Color(0xFF131722)
internal val COMPANION_SHADOW_LIGHT = Color(0xFF282436)

/**
 * Layered diffused oval shadow beneath a companion without any hard border or #000000 fill.
 */
internal fun DrawScope.drawSoftGroundShadow(
    center: Offset,
    halfWidth: Float,
    halfHeight: Float,
    isDark: Boolean,
    alphaScale: Float = 1f
) {
    val baseColor = if (isDark) COMPANION_SHADOW_DARK else COMPANION_SHADOW_LIGHT
    val baseAlpha = (if (isDark) 0.30f else 0.16f) * alphaScale.coerceIn(0f, 1.2f)
    for (layer in 0..2) {
        val expand = 1f + layer * 0.28f
        val a = baseAlpha * (0.48f - layer * 0.14f)
        if (a > 0.004f) {
            drawOval(
                color = baseColor.copy(alpha = a),
                topLeft = Offset(center.x - halfWidth * expand, center.y - halfHeight * expand),
                size = Size(halfWidth * 2f * expand, halfHeight * 2f * expand)
            )
        }
    }
}

/**
 * Crisp exclamation "!" alert badge for FRUSTRATED_1.
 */
internal fun DrawScope.drawAlertExclamation(
    center: Offset,
    u: Float,
    color: Color,
    outlineColor: Color,
    bob: Float = 0f
) {
    val cx = center.x
    val cy = center.y + bob
    drawCircle(
        color = color.copy(alpha = 0.20f),
        radius = 8.6f * u,
        center = Offset(cx, cy - 1.5f * u)
    )
    drawLine(
        color = outlineColor,
        start = Offset(cx, cy - 8.2f * u),
        end = Offset(cx, cy - 0.6f * u),
        strokeWidth = 4.6f * u,
        cap = StrokeCap.Round
    )
    drawLine(
        color = color,
        start = Offset(cx, cy - 8.2f * u),
        end = Offset(cx, cy - 0.6f * u),
        strokeWidth = 2.7f * u,
        cap = StrokeCap.Round
    )
    drawCircle(color = outlineColor, radius = 2.5f * u, center = Offset(cx, cy + 3.4f * u))
    drawCircle(color = color, radius = 1.55f * u, center = Offset(cx, cy + 3.4f * u))
}

/**
 * Crisp comic "?" glyph (used when Cat peeks under paw for missing laser dot).
 */
internal fun DrawScope.drawQuestionGlyph(
    center: Offset,
    u: Float,
    color: Color,
    path: Path,
    alpha: Float = 1f
) {
    if (alpha <= 0.02f) return
    val cx = center.x
    val cy = center.y
    path.reset()
    path.moveTo(cx - 2.6f * u, cy - 5.2f * u)
    path.cubicTo(
        cx - 2.6f * u, cy - 8.8f * u,
        cx + 3.2f * u, cy - 8.8f * u,
        cx + 3.0f * u, cy - 4.8f * u
    )
    path.cubicTo(
        cx + 2.8f * u, cy - 2.2f * u,
        cx, cy - 2.4f * u,
        cx, cy - 0.2f * u
    )
    drawPath(
        path = path,
        color = color.copy(alpha = alpha),
        style = Stroke(width = 2.2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawCircle(
        color = color.copy(alpha = alpha),
        radius = 1.25f * u,
        center = Offset(cx, cy + 3.0f * u)
    )
}

/**
 * Hovering subtle grumpy cloud used for POUTING & Bunny's FRUSTRATED_2 ear-shield.
 */
internal fun DrawScope.drawGrumpyCloud(
    center: Offset,
    u: Float,
    timeSec: Float,
    isDark: Boolean,
    tintColor: Color,
    alpha: Float = 1f
) {
    if (alpha <= 0.02f) return
    val cx = center.x + sin(timeSec * 2.4f) * 2.0f * u
    val cy = center.y + sin(timeSec * 3.1f) * 1.4f * u
    val fill = if (isDark) Color(0xFF4C556B) else Color(0xFF9AA3B8)
    val shade = if (isDark) Color(0xFF394154) else Color(0xFF7D879E)
    val dropColor = tintColor.copy(alpha = alpha * 0.72f)

    // Soft rain/grump drops beneath cloud
    for (i in 0 until 3) {
        val phase = (timeSec * 1.35f + i * 0.33f) % 1f
        val dx = cx + (i - 1) * 4.6f * u
        val dy = cy + (5.2f + phase * 8.0f) * u
        val dropAlpha = sin(phase * PI.toFloat()).coerceIn(0f, 1f) * alpha * 0.75f
        drawLine(
            color = dropColor.copy(alpha = dropAlpha),
            start = Offset(dx, dy),
            end = Offset(dx - 0.8f * u, dy + 2.8f * u),
            strokeWidth = 1.5f * u,
            cap = StrokeCap.Round
        )
    }

    drawCircle(shade.copy(alpha = alpha * 0.9f), radius = 5.4f * u, center = Offset(cx - 5.2f * u, cy + 1.0f * u))
    drawCircle(shade.copy(alpha = alpha * 0.9f), radius = 5.0f * u, center = Offset(cx + 5.6f * u, cy + 1.2f * u))
    drawCircle(fill.copy(alpha = alpha * 0.95f), radius = 6.2f * u, center = Offset(cx, cy - 1.5f * u))
    drawCircle(fill.copy(alpha = alpha * 0.95f), radius = 4.6f * u, center = Offset(cx - 4.8f * u, cy + 0.4f * u))
    drawCircle(fill.copy(alpha = alpha * 0.95f), radius = 4.4f * u, center = Offset(cx + 4.8f * u, cy + 0.5f * u))
}

/**
 * Tiny floating heart used on APOLOGY_FORGIVE and Cat's slow-blink purr.
 */
internal fun DrawScope.drawTinyHeartShape(
    center: Offset,
    size: Float,
    color: Color,
    path: Path
) {
    path.reset()
    path.moveTo(center.x, center.y + size * 0.85f)
    path.cubicTo(
        center.x - size * 1.4f, center.y - size * 0.1f,
        center.x - size * 0.8f, center.y - size * 1.15f,
        center.x, center.y - size * 0.35f
    )
    path.cubicTo(
        center.x + size * 0.8f, center.y - size * 1.15f,
        center.x + size * 1.4f, center.y - size * 0.1f,
        center.x, center.y + size * 0.85f
    )
    path.close()
    drawPath(path = path, color = color)
}

/**
 * Crisp 4-point sparkle star without heap allocations.
 */
internal fun DrawScope.drawFourPointStar(
    center: Offset,
    radius: Float,
    color: Color,
    path: Path
) {
    val inner = radius * 0.32f
    path.reset()
    path.moveTo(center.x, center.y - radius)
    path.lineTo(center.x + inner, center.y - inner)
    path.lineTo(center.x + radius, center.y)
    path.lineTo(center.x + inner, center.y + inner)
    path.lineTo(center.x, center.y + radius)
    path.lineTo(center.x - inner, center.y + inner)
    path.lineTo(center.x - radius, center.y)
    path.lineTo(center.x - inner, center.y - inner)
    path.close()
    drawPath(path = path, color = color)
}

/**
 * Subtle comic annoyance vein mark for angry states.
 */
internal fun DrawScope.drawCrossVeinBadge(
    center: Offset,
    u: Float,
    color: Color,
    path: Path,
    pulse: Float = 1f
) {
    val s = 3.6f * u * pulse
    path.reset()
    path.moveTo(center.x - s, center.y - s * 0.35f)
    path.quadraticTo(center.x - s * 0.25f, center.y - s * 0.25f, center.x - s * 0.35f, center.y - s)
    path.moveTo(center.x + s, center.y - s * 0.35f)
    path.quadraticTo(center.x + s * 0.25f, center.y - s * 0.25f, center.x + s * 0.35f, center.y - s)
    path.moveTo(center.x - s, center.y + s * 0.35f)
    path.quadraticTo(center.x - s * 0.25f, center.y + s * 0.25f, center.x - s * 0.35f, center.y + s)
    path.moveTo(center.x + s, center.y + s * 0.35f)
    path.quadraticTo(center.x + s * 0.25f, center.y + s * 0.25f, center.x + s * 0.35f, center.y + s)
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = 1.9f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}
