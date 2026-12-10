package com.unideck.app.ui.companions.freeday.backdrops

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import com.unideck.app.ui.companions.freeday.FreeDayCompanionFrameState
import com.unideck.app.ui.companions.freeday.FreeDayCompanionMood
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin

/**
 * Archived Free Day Scenic Backdrop: "Sunbeam & Crescent Twilight" (Cat)
 * Feathered in an offscreen layer via BlendMode.DstIn radial vignette.
 */
private val STAR_X_FRAC = floatArrayOf(0.14f, 0.24f, 0.35f, 0.48f, 0.62f, 0.74f, 0.85f, 0.19f, 0.56f, 0.79f)
private val STAR_Y_FRAC = floatArrayOf(0.18f, 0.32f, 0.14f, 0.24f, 0.16f, 0.29f, 0.20f, 0.44f, 0.38f, 0.42f)
private val STAR_RADIUS = floatArrayOf(1.6f, 1.2f, 1.9f, 1.3f, 1.5f, 1.8f, 1.2f, 1.1f, 1.4f, 1.5f)
private val STAR_PHASE = floatArrayOf(0.0f, 1.1f, 2.3f, 3.4f, 4.2f, 5.1f, 0.8f, 2.9f, 4.7f, 1.8f)

class CatTwilightSunbeamCache {
    val sunbeamPath = Path()
    val crescentPath = Path()

    var cachedW = -1f
    var cachedH = -1f
    var cachedIsDark = false
    var cachedWarmBucket = -1
    var vignetteBrush: Brush? = null
    var mistBrush: Brush? = null
    var sunbeamBrush: Brush? = null

    fun ensureBackdropBrushes(w: Float, h: Float, isDark: Boolean, warmth: Float) {
        val warmBucket = (warmth * 10f).toInt().coerceIn(0, 10)
        if (w != cachedW || h != cachedH || isDark != cachedIsDark || vignetteBrush == null) {
            cachedW = w
            cachedH = h
            cachedIsDark = isDark
            val center = Offset(w * 0.5f, h * 0.5f)
            val radius = max(w, h) * 0.56f
            vignetteBrush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color.White,
                    0.58f to Color.White.copy(alpha = 0.86f),
                    0.82f to Color.White.copy(alpha = 0.34f),
                    1.0f to Color.Transparent
                ),
                center = center,
                radius = radius.coerceAtLeast(1f)
            )
            val mistTop = if (isDark) Color(0xFF1F1938).copy(alpha = 0.72f) else Color(0xFF3E3466).copy(alpha = 0.16f)
            val mistBottom = if (isDark) Color(0xFF2E2347).copy(alpha = 0.45f) else Color(0xFF5D4E8C).copy(alpha = 0.08f)
            mistBrush = Brush.verticalGradient(
                colors = listOf(mistTop, mistBottom),
                startY = 0f,
                endY = h
            )
            cachedWarmBucket = -1
        }
        if (warmBucket != cachedWarmBucket || sunbeamBrush == null) {
            cachedWarmBucket = warmBucket
            val t = warmBucket / 10f
            val beamTop = lerp(
                if (isDark) Color(0xFFFFD875).copy(alpha = 0.34f) else Color(0xFFFFCA58).copy(alpha = 0.38f),
                if (isDark) Color(0xFFFFA94D).copy(alpha = 0.46f) else Color(0xFFFF9F40).copy(alpha = 0.48f),
                t
            )
            val beamBottom = lerp(
                Color(0xFFFFE599).copy(alpha = 0.05f),
                Color(0xFFFFB866).copy(alpha = 0.12f),
                t
            )
            sunbeamBrush = Brush.linearGradient(
                colors = listOf(beamTop, beamBottom),
                start = Offset(w * 0.15f, 0f),
                end = Offset(w * 0.72f, h * 0.95f)
            )
        }
    }
}

fun DrawScope.drawSunbeamTwilightBackdrop(
    state: FreeDayCompanionFrameState,
    cache: CatTwilightSunbeamCache,
    isDark: Boolean
) {
    val w = size.width
    val h = size.height
    if (w <= 1f || h <= 1f) return

    val warmth = if (state.mood == FreeDayCompanionMood.TRICK && state.activeTrickIndex == 2) {
        sin(state.trickProgress.coerceIn(0f, 1f) * PI.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    cache.ensureBackdropBrushes(w, h, isDark, warmth)
    val moonColor = if (isDark) Color(0xFFFFF0B8) else Color(0xFFFFDF85)
    val starColor = if (isDark) Color(0xFFFFF6D6) else Color(0xFFE6C265)
    val foregroundOffsetX = state.offsetXFraction * (w * 0.5f)
    val parallaxX = -foregroundOffsetX * 0.25f
    val ambientPulse = state.ambientAlpha.coerceIn(0.35f, 1.2f)

    cache.mistBrush?.let { brush ->
        drawRect(brush = brush, alpha = (0.85f * ambientPulse).coerceIn(0f, 1f))
    }

    translate(left = parallaxX, top = 0f) {
        for (i in STAR_X_FRAC.indices) {
            val sx = w * STAR_X_FRAC[i]
            val sy = h * STAR_Y_FRAC[i]
            val twinkle = 0.42f + 0.58f * (0.5f + 0.5f * sin(state.idleTimeSec * 1.9f + STAR_PHASE[i]))
            val starAlpha = (twinkle * ambientPulse * if (isDark) 0.72f else 0.50f).coerceIn(0f, 1f)
            drawCircle(
                color = starColor.copy(alpha = starAlpha),
                radius = STAR_RADIUS[i] * (h / 180f).coerceIn(0.8f, 1.4f),
                center = Offset(sx, sy)
            )
        }

        val moonCx = w * 0.76f
        val moonCy = h * 0.24f
        val moonR = (h * 0.085f).coerceIn(10f, 20f)
        drawCircle(
            color = moonColor.copy(alpha = (0.14f * ambientPulse).coerceIn(0f, 0.3f)),
            radius = moonR * 1.9f,
            center = Offset(moonCx, moonCy)
        )
        cache.crescentPath.reset()
        cache.crescentPath.moveTo(moonCx + moonR * 0.15f, moonCy - moonR)
        cache.crescentPath.cubicTo(
            moonCx - moonR * 0.95f, moonCy - moonR * 0.75f,
            moonCx - moonR * 0.95f, moonCy + moonR * 0.75f,
            moonCx + moonR * 0.15f, moonCy + moonR
        )
        cache.crescentPath.cubicTo(
            moonCx - moonR * 0.38f, moonCy + moonR * 0.62f,
            moonCx - moonR * 0.38f, moonCy - moonR * 0.62f,
            moonCx + moonR * 0.15f, moonCy - moonR
        )
        cache.crescentPath.close()
        drawPath(
            path = cache.crescentPath,
            color = moonColor.copy(alpha = (0.68f * ambientPulse).coerceIn(0f, 0.9f))
        )

        val swayShift = sin(state.idleTimeSec * 0.7f) * w * 0.015f
        cache.sunbeamPath.reset()
        cache.sunbeamPath.moveTo(w * 0.08f + swayShift, -h * 0.05f)
        cache.sunbeamPath.lineTo(w * 0.36f + swayShift, -h * 0.05f)
        cache.sunbeamPath.lineTo(w * 0.76f + swayShift * 0.5f, h * 0.98f)
        cache.sunbeamPath.lineTo(w * 0.28f + swayShift * 0.5f, h * 0.98f)
        cache.sunbeamPath.close()
        cache.sunbeamBrush?.let { beam ->
            drawPath(
                path = cache.sunbeamPath,
                brush = beam,
                alpha = (0.85f * ambientPulse + warmth * 0.15f).coerceIn(0f, 1f)
            )
        }
    }

    cache.vignetteBrush?.let { mask ->
        drawRect(brush = mask, blendMode = BlendMode.DstIn)
    }
}
