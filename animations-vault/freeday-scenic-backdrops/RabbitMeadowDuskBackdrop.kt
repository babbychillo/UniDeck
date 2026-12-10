package com.unideck.app.ui.companions.freeday.backdrops

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.unideck.app.ui.companions.freeday.FreeDayCompanionFrameState
import com.unideck.app.ui.companions.freeday.FreeDayCompanionMood
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

/**
 * Archived Free Day Scenic Backdrop: "Clover Meadow & Dandelion Dusk" (Rabbit)
 * Feathered with an offscreen radial DstIn vignette mask and parallax clover/dandelion motes.
 */
data class DandelionSeedSlot(
    val baseX: Float,
    val baseY: Float,
    val phase: Float,
    val speed: Float,
    val size: Float,
    val scatterAngle: Float,
    val scatterDist: Float
)

class RabbitMeadowDuskCache {
    val hillBackPath = Path()
    val hillFrontPath = Path()
    val tuftPath = Path()

    val dandelionSlots = Array(14) { i ->
        val f = i / 14f
        DandelionSeedSlot(
            baseX = (0.12f + ((i * 37) % 76) / 100f),
            baseY = (0.18f + ((i * 53) % 58) / 100f),
            phase = f * (2f * PI.toFloat()),
            speed = 0.35f + (i % 4) * 0.12f,
            size = 2.0f + (i % 3) * 0.9f,
            scatterAngle = -PI.toFloat() * 0.85f + (i / 13f) * PI.toFloat() * 0.7f,
            scatterDist = 0.14f + (i % 5) * 0.045f
        )
    }
}

fun DrawScope.drawRabbitMeadowDuskBackdrop(
    state: FreeDayCompanionFrameState,
    cache: RabbitMeadowDuskCache,
    isDark: Boolean
) {
    val w = size.width
    val h = size.height
    if (w <= 1f || h <= 1f) return

    val sageBack = if (isDark) Color(0xFF293B31) else Color(0xFFB7CEB8)
    val sageFront = if (isDark) Color(0xFF344C3D) else Color(0xFF96B89A)
    val duskAmber = if (isDark) Color(0xFF705333) else Color(0xFFFFD8A8)
    val duskRose = if (isDark) Color(0xFF4A3746) else Color(0xFFFAD3C4)
    val carrotLeaf = Color(0xFF4CAF50)
    val seedColor = if (isDark) Color(0xFFF5F3EC) else Color(0xFFFFFFFF)

    val skyBrush = Brush.verticalGradient(
        colors = listOf(
            duskRose.copy(alpha = 0.26f),
            duskAmber.copy(alpha = 0.42f),
            sageBack.copy(alpha = 0.28f)
        ),
        startY = 0f,
        endY = h
    )
    val vignetteBrush = Brush.radialGradient(
        colorStops = arrayOf(
            0.0f to Color.White,
            0.62f to Color.White.copy(alpha = 0.92f),
            0.84f to Color.White.copy(alpha = 0.35f),
            1.0f to Color.Transparent
        ),
        center = Offset(w * 0.5f, h * 0.52f),
        radius = max(w, h) * 0.54f
    )

    val fgOffsetX = state.offsetXFraction * w * 0.36f
    val parallaxX = -fgOffsetX * 0.25f
    val horizonY = h * 0.70f
    val ambient = state.ambientAlpha.coerceIn(0.25f, 1f)

    drawRect(brush = skyBrush, alpha = ambient)
    drawCircle(
        color = duskAmber.copy(alpha = 0.36f * ambient),
        radius = h * 0.26f,
        center = Offset(w * 0.5f + parallaxX * 0.5f, h * 0.44f)
    )

    cache.hillBackPath.apply {
        reset()
        moveTo(-w * 0.25f + parallaxX, h)
        lineTo(-w * 0.25f + parallaxX, horizonY + 8f)
        cubicTo(
            w * 0.10f + parallaxX, horizonY - 26f,
            w * 0.42f + parallaxX, horizonY - 10f,
            w * 0.72f + parallaxX, horizonY - 22f
        )
        cubicTo(
            w * 0.92f + parallaxX, horizonY - 28f,
            w * 1.12f + parallaxX, horizonY - 8f,
            w * 1.25f + parallaxX, horizonY + 6f
        )
        lineTo(w * 1.25f + parallaxX, h)
        close()
    }
    drawPath(cache.hillBackPath, color = sageBack.copy(alpha = 0.72f * ambient))

    cache.hillFrontPath.apply {
        reset()
        moveTo(-w * 0.25f + parallaxX * 1.15f, h)
        lineTo(-w * 0.25f + parallaxX * 1.15f, horizonY + 18f)
        cubicTo(
            w * 0.18f + parallaxX * 1.15f, horizonY + 2f,
            w * 0.55f + parallaxX * 1.15f, horizonY + 16f,
            w * 0.88f + parallaxX * 1.15f, horizonY + 2f
        )
        cubicTo(
            w * 1.05f + parallaxX * 1.15f, horizonY - 4f,
            w * 1.18f + parallaxX * 1.15f, horizonY + 8f,
            w * 1.25f + parallaxX * 1.15f, horizonY + 14f
        )
        lineTo(w * 1.25f + parallaxX * 1.15f, h)
        close()
    }
    drawPath(cache.hillFrontPath, color = sageFront.copy(alpha = 0.82f * ambient))

    drawSwayingCloverTuft(
        path = cache.tuftPath,
        base = Offset(w * 0.20f + parallaxX * 1.2f, horizonY + 14f),
        scale = 0.95f,
        sway = sin(state.idleTimeSec * 1.8f + 0.2f),
        color = sageFront.copy(alpha = 0.95f * ambient)
    )
    drawSwayingCloverTuft(
        path = cache.tuftPath,
        base = Offset(w * 0.36f + parallaxX * 1.2f, horizonY + 18f),
        scale = 0.78f,
        sway = sin(state.idleTimeSec * 1.9f + 1.4f),
        color = carrotLeaf.copy(alpha = 0.45f * ambient)
    )
    drawSwayingCloverTuft(
        path = cache.tuftPath,
        base = Offset(w * 0.67f + parallaxX * 1.2f, horizonY + 16f),
        scale = 0.90f,
        sway = sin(state.idleTimeSec * 1.7f + 2.7f),
        color = carrotLeaf.copy(alpha = 0.42f * ambient)
    )
    drawSwayingCloverTuft(
        path = cache.tuftPath,
        base = Offset(w * 0.82f + parallaxX * 1.2f, horizonY + 12f),
        scale = 1.05f,
        sway = sin(state.idleTimeSec * 2.0f + 4.0f),
        color = sageFront.copy(alpha = 0.95f * ambient)
    )

    val isHopLanding = state.mood == FreeDayCompanionMood.TRICK &&
        state.activeTrickIndex == 1 &&
        state.trickProgress >= 0.56f
    val scatterT = if (isHopLanding) {
        ((state.trickProgress - 0.56f) / 0.44f).coerceIn(0f, 1f)
    } else {
        0f
    }
    val scatterEase = 1f - (1f - scatterT).pow(2f)

    for (i in cache.dandelionSlots.indices) {
        val slot = cache.dandelionSlots[i]
        val driftX = sin(state.idleTimeSec * slot.speed + slot.phase) * w * 0.03f
        val driftY = cos(state.idleTimeSec * slot.speed * 0.8f + slot.phase) * h * 0.035f
        val sx = slot.baseX * w + parallaxX * 0.85f + driftX +
            cos(slot.scatterAngle) * slot.scatterDist * w * scatterEase
        val sy = slot.baseY * h + driftY +
            sin(slot.scatterAngle) * slot.scatterDist * h * scatterEase
        val moteAlpha = (0.45f + 0.35f * sin(state.idleTimeSec * 1.4f + slot.phase)) *
            ambient * (1f - scatterT * 0.45f)

        drawCircle(
            color = seedColor.copy(alpha = moteAlpha.coerceIn(0f, 0.85f)),
            radius = slot.size,
            center = Offset(sx, sy)
        )
        drawLine(
            color = seedColor.copy(alpha = (moteAlpha * 0.65f).coerceIn(0f, 0.6f)),
            start = Offset(sx, sy),
            end = Offset(sx - 3.2f, sy - 4.2f),
            strokeWidth = 1.1f,
            cap = StrokeCap.Round
        )
    }

    drawRect(brush = vignetteBrush, blendMode = BlendMode.DstIn)
}

private fun DrawScope.drawSwayingCloverTuft(
    path: Path,
    base: Offset,
    scale: Float,
    sway: Float,
    color: Color
) {
    val tipShift = sway * 5.5f * scale
    path.apply {
        reset()
        moveTo(base.x, base.y)
        quadraticTo(
            base.x - 5f * scale + tipShift * 0.4f,
            base.y - 11f * scale,
            base.x - 7f * scale + tipShift,
            base.y - 17f * scale
        )
        moveTo(base.x, base.y)
        quadraticTo(
            base.x + tipShift * 0.5f,
            base.y - 13f * scale,
            base.x + 1f * scale + tipShift,
            base.y - 21f * scale
        )
        moveTo(base.x, base.y)
        quadraticTo(
            base.x + 6f * scale + tipShift * 0.4f,
            base.y - 10f * scale,
            base.x + 8f * scale + tipShift,
            base.y - 15f * scale
        )
    }
    drawPath(
        path,
        color = color,
        style = Stroke(width = 2.2f * scale, cap = StrokeCap.Round)
    )
}
