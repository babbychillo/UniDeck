package com.unideck.app.ui.companions.freeday.backdrops

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import com.unideck.app.ui.companions.freeday.FreeDayCompanionFrameState
import com.unideck.app.ui.companions.freeday.FreeDayCompanionMood
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Archived Free Day Scenic Backdrop: "Warm Sunbeam & Honeycomb Bokeh" (Bee)
 * Feathered in an offscreen layer via BlendMode.DstIn radial vignette.
 */
private val BeeHoneyGold = Color(0xFFFFB703)
private val BeeHoneyGlow = Color(0xFFFFE066)
private val BeeSunbeamWarm = Color(0xFFFFD166)
private val BeeDaisyWhite = Color(0xFFFFFDF7)
private val BeeStemGreen = Color(0xFF6BA368)

class BeeSunbeamHoneycombCache {
    val hexBokehPath = Path()
    val daisyStemPath = Path()

    var cachedSize: Size = Size.Zero
    var vignetteBrush: Brush? = null
    var sunbeamBrush: Brush? = null

    fun ensureBrushes(size: Size) {
        if (size == cachedSize && vignetteBrush != null) return
        cachedSize = size
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val vignetteRadius = maxOf(size.width * 0.52f, size.height * 0.62f, 1f)
        vignetteBrush = Brush.radialGradient(
            0.0f to Color.Black,
            0.58f to Color.Black,
            0.84f to Color.Black.copy(alpha = 0.45f),
            1.0f to Color.Transparent,
            center = Offset(cx, cy),
            radius = vignetteRadius
        )
        sunbeamBrush = Brush.radialGradient(
            colors = listOf(
                BeeSunbeamWarm.copy(alpha = 0.34f),
                BeeHoneyGlow.copy(alpha = 0.14f),
                Color.Transparent
            ),
            center = Offset(size.width * 0.36f, size.height * 0.24f),
            radius = maxOf(size.width * 0.62f, size.height * 0.85f, 1f)
        )
    }
}

fun DrawScope.drawWarmSunbeamBackdrop(
    state: FreeDayCompanionFrameState,
    cache: BeeSunbeamHoneycombCache
) {
    cache.ensureBrushes(size)
    val w = size.width
    val h = size.height
    if (w <= 1f || h <= 1f) return
    val u = (minOf(w, h) / 140f).coerceAtLeast(0.5f)
    val foregroundOffsetX = state.offsetXFraction * (w * 0.5f)
    val parallaxX = -foregroundOffsetX * 0.25f

    val isScoopTrick = state.mood == FreeDayCompanionMood.TRICK && state.activeTrickIndex == 1
    val scoopPulse = if (isScoopTrick) {
        sin(state.trickProgress * PI.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val ambient = (state.ambientAlpha + scoopPulse * 0.25f).coerceIn(0.25f, 1f)

    translate(left = parallaxX) {
        cache.sunbeamBrush?.let { brush ->
            drawRect(brush = brush, alpha = (0.72f + ambient * 0.28f).coerceIn(0f, 1f))
        }

        val beamAlpha = (0.10f + ambient * 0.08f + scoopPulse * 0.08f).coerceIn(0f, 0.35f)
        drawLine(
            color = BeeHoneyGlow.copy(alpha = beamAlpha),
            start = Offset(w * 0.22f, -h * 0.1f),
            end = Offset(w * 0.72f, h * 1.05f),
            strokeWidth = 64f * u,
            cap = StrokeCap.Round
        )

        val t = state.idleTimeSec
        for (i in 0 until 5) {
            val baseX = when (i) {
                0 -> w * 0.22f
                1 -> w * 0.38f
                2 -> w * 0.56f
                3 -> w * 0.72f
                else -> w * 0.83f
            }
            val baseY = when (i) {
                0 -> h * 0.32f
                1 -> h * 0.22f
                2 -> h * 0.64f
                3 -> h * 0.28f
                else -> h * 0.56f
            }
            val depth = 0.65f + (i % 3) * 0.25f
            val hexRadius = (8f + (i % 3) * 4.5f) * u
            val driftX = sin(t * (0.45f + i * 0.09f) + i * 1.4f) * 6f * u * depth
            val driftY = cos(t * (0.38f + i * 0.11f) + i * 2.1f) * 4.5f * u * depth
            val hexAlpha = (0.14f + 0.10f * sin(t * 0.8f + i) + scoopPulse * 0.18f) * ambient

            buildHexagonPath(
                path = cache.hexBokehPath,
                cx = baseX + driftX + parallaxX * (depth - 1f),
                cy = baseY + driftY,
                radius = hexRadius
            )
            drawPath(
                path = cache.hexBokehPath,
                color = BeeHoneyGold.copy(alpha = hexAlpha.coerceIn(0.04f, 0.45f)),
                style = Stroke(width = (1.3f + (i % 2) * 0.6f) * u, join = StrokeJoin.Round)
            )
        }

        drawSwayingDaisy(cache, w * 0.31f, h * 0.80f, 17f * u, 2.4f * u, t * 1.5f + 0.3f, u, 0.78f * ambient)
        drawSwayingDaisy(cache, w * 0.68f, h * 0.79f, 15f * u, 2.2f * u, t * 1.4f + 2.0f, u, 0.74f * ambient)
        drawSwayingDaisy(cache, w * 0.74f, h * 0.82f, 11f * u, 1.8f * u, t * 1.7f + 3.4f, u, 0.64f * ambient)
    }

    cache.vignetteBrush?.let { brush ->
        drawRect(brush = brush, blendMode = BlendMode.DstIn)
    }
}

private fun buildHexagonPath(path: Path, cx: Float, cy: Float, radius: Float) {
    path.reset()
    for (corner in 0 until 6) {
        val angle = (corner * 60f - 30f) * (PI.toFloat() / 180f)
        val px = cx + cos(angle) * radius
        val py = cy + sin(angle) * radius
        if (corner == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
}

private fun DrawScope.drawSwayingDaisy(
    cache: BeeSunbeamHoneycombCache,
    baseX: Float,
    baseY: Float,
    height: Float,
    petalRadius: Float,
    swayPhase: Float,
    u: Float,
    alpha: Float
) {
    val swayX = sin(swayPhase) * 2.6f * u
    val headX = baseX + swayX
    val headY = baseY - height

    cache.daisyStemPath.reset()
    cache.daisyStemPath.moveTo(baseX, baseY)
    cache.daisyStemPath.quadraticTo(
        baseX + swayX * 0.45f,
        baseY - height * 0.5f,
        headX,
        headY
    )
    drawPath(
        path = cache.daisyStemPath,
        color = BeeStemGreen.copy(alpha = alpha * 0.75f),
        style = Stroke(width = 1.4f * u, cap = StrokeCap.Round)
    )

    val ringDist = petalRadius * 1.15f
    for (p in 0 until 5) {
        val angle = p * (2f * PI.toFloat() / 5f) + swayX * 0.04f
        drawCircle(
            color = BeeDaisyWhite.copy(alpha = alpha),
            radius = petalRadius,
            center = Offset(headX + cos(angle) * ringDist, headY + sin(angle) * ringDist)
        )
    }
    drawCircle(
        color = BeeHoneyGold.copy(alpha = alpha),
        radius = petalRadius * 0.9f,
        center = Offset(headX, headY)
    )
}
