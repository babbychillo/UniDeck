package com.unideck.app.ui.companions.freeday.backdrops

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import com.unideck.app.ui.companions.freeday.FreeDayCompanionFrameState
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/**
 * Archived Free Day Scenic Backdrop: "Polar Aurora & Snow Drift" (Penguin)
 * Feathered in an offscreen layer via BlendMode.DstIn radial vignette.
 */
private const val FROST_MOTE_COUNT = 12
private const val TWO_PI = (2.0 * PI).toFloat()

class PenguinPolarAuroraCache {
    val auroraUpperPath = Path()
    val auroraLowerPath = Path()
    val snowSlopePath = Path()

    val frostX = FloatArray(FROST_MOTE_COUNT) { i -> ((i * 37 + 13) % 100) / 100f }
    val frostY = FloatArray(FROST_MOTE_COUNT) { i -> ((i * 53 + 7) % 82) / 100f }
    val frostRadius = FloatArray(FROST_MOTE_COUNT) { i -> 1.4f + (i % 3) * 0.85f }
    val frostSpeed = FloatArray(FROST_MOTE_COUNT) { i -> 0.35f + (i % 4) * 0.18f }
    val frostPhase = FloatArray(FROST_MOTE_COUNT) { i -> i * 0.72f }
}

fun DrawScope.drawPolarAuroraBackdrop(
    state: FreeDayCompanionFrameState,
    cache: PenguinPolarAuroraCache,
    isDark: Boolean
) {
    val w = size.width
    val h = size.height
    if (w <= 1f || h <= 1f) return
    val minDim = min(w, h)

    val auroraCyan = Color(0xFF4CC9F0)
    val auroraViolet = Color(0xFF9D4EDD)
    val snowTop = if (isDark) Color(0xFF283A4E) else Color(0xFFEAF6FF)
    val snowBottom = if (isDark) Color(0xFF16212E) else Color(0xFFCDE7F8)
    val frostMote = if (isDark) Color(0xFFD6F4FF) else Color(0xFFFFFFFF)

    val vignetteBrush = Brush.radialGradient(
        0.0f to Color.White,
        0.46f to Color.White.copy(alpha = 0.88f),
        0.78f to Color.White.copy(alpha = 0.28f),
        1.0f to Color.Transparent,
        center = Offset(w * 0.5f, h * 0.5f),
        radius = minDim * 0.58f
    )
    val auroraGlowStroke = Stroke(width = minDim * 0.14f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val auroraCoreStroke = Stroke(width = minDim * 0.045f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val auroraBrush = Brush.horizontalGradient(
        colors = listOf(
            Color.Transparent,
            auroraCyan.copy(alpha = 0.55f),
            auroraViolet.copy(alpha = 0.62f),
            auroraCyan.copy(alpha = 0.45f),
            Color.Transparent
        ),
        startX = 0f,
        endX = w
    )
    val snowBrush = Brush.verticalGradient(
        colors = listOf(
            snowTop.copy(alpha = 0.58f),
            snowBottom.copy(alpha = 0.16f),
            Color.Transparent
        ),
        startY = h * 0.68f,
        endY = h
    )

    val fgOffsetX = state.offsetXFraction * (w * 0.42f)
    val parallaxX = -fgOffsetX * 0.25f
    val ambientAlpha = state.ambientAlpha.coerceIn(0.2f, 1.0f)
    val timeSec = state.idleTimeSec
    val phase = timeSec * 0.85f

    val upperPath = cache.auroraUpperPath
    val lowerPath = cache.auroraLowerPath
    upperPath.reset()
    lowerPath.reset()

    val steps = 14
    val startX = -w * 0.08f + parallaxX * 0.8f
    val spanW = w * 1.16f
    for (i in 0..steps) {
        val f = i.toFloat() / steps
        val x = startX + spanW * f
        val harmonic1 = sin(f * TWO_PI * 1.15f + phase) * (h * 0.085f)
        val harmonic2 = sin(f * TWO_PI * 2.3f - phase * 0.7f) * (h * 0.035f)
        val y1 = h * 0.29f + harmonic1 + harmonic2
        val y2 = h * 0.37f + harmonic1 * 0.8f - harmonic2 * 0.9f
        if (i == 0) {
            upperPath.moveTo(x, y1)
            lowerPath.moveTo(x, y2)
        } else {
            upperPath.lineTo(x, y1)
            lowerPath.lineTo(x, y2)
        }
    }

    drawPath(path = upperPath, brush = auroraBrush, alpha = 0.42f * ambientAlpha, style = auroraGlowStroke)
    drawPath(path = upperPath, brush = auroraBrush, alpha = 0.72f * ambientAlpha, style = auroraCoreStroke)
    drawPath(path = lowerPath, brush = auroraBrush, alpha = 0.30f * ambientAlpha, style = auroraCoreStroke)

    val slopePath = cache.snowSlopePath
    slopePath.reset()
    val slopeShift = parallaxX * 0.5f
    slopePath.moveTo(-w * 0.1f, h)
    slopePath.lineTo(-w * 0.1f, h * 0.77f)
    slopePath.cubicTo(
        w * 0.25f + slopeShift, h * 0.70f,
        w * 0.68f + slopeShift, h * 0.82f,
        w * 1.1f, h * 0.74f
    )
    slopePath.lineTo(w * 1.1f, h)
    slopePath.close()
    drawPath(slopePath, brush = snowBrush)

    for (i in 0 until FROST_MOTE_COUNT) {
        val drift = (timeSec * cache.frostSpeed[i] * 0.025f) % 1f
        val mx = ((cache.frostX[i] + drift) % 1f) * w + parallaxX * (0.4f + (i % 3) * 0.2f)
        val bob = sin(timeSec * 1.4f + cache.frostPhase[i]) * (h * 0.02f)
        val my = cache.frostY[i] * h + bob
        val moteAlpha = (0.35f + 0.35f * sin(timeSec * 1.7f + cache.frostPhase[i])) * ambientAlpha
        drawCircle(
            color = frostMote.copy(alpha = moteAlpha.coerceIn(0.05f, 0.75f)),
            radius = cache.frostRadius[i],
            center = Offset(mx, my)
        )
    }

    scale(scaleX = if (minDim > 0f) w / minDim else 1f, scaleY = 1f, pivot = center) {
        drawCircle(
            brush = vignetteBrush,
            radius = minDim * 0.58f,
            center = center,
            blendMode = BlendMode.DstIn
        )
    }
}
