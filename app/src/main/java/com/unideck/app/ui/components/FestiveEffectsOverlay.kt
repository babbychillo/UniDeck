package com.unideck.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.unideck.app.domain.HolidayEffectType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class AmbientParticle(
    val xFrac: Float,
    val yFrac: Float,
    val speed: Float,
    val radiusDp: Float,
    val phase: Float,
    val swayAmp: Float,
    val colorSlot: Int,
    val spinSpeed: Float,
    val aspect: Float
)

private data class FireworkSeed(
    val cxFrac: Float,
    val cyFrac: Float,
    val cycleSec: Float,
    val phaseOffset: Float,
    val rays: Int,
    val colorSlot: Int
)

private data class BurstParticle(
    val angleRad: Float,
    val speedFactor: Float,
    val widthDp: Float,
    val heightDp: Float,
    val spinDegPerSec: Float,
    val colorSlot: Int,
    val isCircle: Boolean
)

/**
 * Pure-Canvas, 60fps+, non-blocking ambient festive particle overlay for major holidays.
 * - Zero touch interception (does not consume any pointer input).
 * - Lifecycle-aware: automatically pauses frame ticking when the host screen is stopped/backgrounded.
 * - Reads animation time strictly inside Canvas DrawScope (zero recompositions per frame).
 */
@Composable
fun HolidayAmbientCanvasEffect(
    effectType: HolidayEffectType,
    isScreenVisible: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (effectType == HolidayEffectType.NONE) return

    val shouldAnimate = rememberShouldAnimateInTab(extraCondition = isScreenVisible)

    val timeState = remember(effectType) { mutableFloatStateOf(0f) }

    LaunchedEffect(effectType, shouldAnimate) {
        if (!shouldAnimate) return@LaunchedEffect
        var lastNanos = withFrameNanos { it }
        while (true) {
            val nowNanos = withFrameNanos { it }
            val dt = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastNanos = nowNanos
            timeState.floatValue += dt
        }
    }

    val particles = remember(effectType) {
        val rng = Random(effectType.ordinal * 7919 + 1337)
        val count = when (effectType) {
            HolidayEffectType.CHRISTMAS_SNOW -> 44
            HolidayEffectType.HOLI_GULAL -> 36
            HolidayEffectType.DIWALI_DIYAS -> 38
            HolidayEffectType.PATRIOTIC_CONFETTI -> 38
            HolidayEffectType.NEW_YEAR_FIREWORKS -> 30
            HolidayEffectType.NONE -> 0
        }
        List(count) {
            AmbientParticle(
                xFrac = rng.nextFloat(),
                yFrac = rng.nextFloat(),
                speed = 0.055f + rng.nextFloat() * 0.095f,
                radiusDp = 2.8f + rng.nextFloat() * 5.0f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                swayAmp = 0.018f + rng.nextFloat() * 0.035f,
                colorSlot = rng.nextInt(6),
                spinSpeed = (rng.nextFloat() - 0.5f) * 180f,
                aspect = 1.6f + rng.nextFloat() * 1.1f
            )
        }
    }

    val fireworkSeeds = remember(effectType) {
        if (effectType != HolidayEffectType.NEW_YEAR_FIREWORKS) {
            emptyList()
        } else {
            listOf(
                FireworkSeed(0.18f, 0.14f, 3.2f, 0.0f, 12, 0),
                FireworkSeed(0.80f, 0.12f, 3.6f, 0.9f, 14, 1),
                FireworkSeed(0.50f, 0.24f, 3.9f, 1.8f, 12, 2),
                FireworkSeed(0.26f, 0.42f, 3.5f, 2.5f, 10, 3),
                FireworkSeed(0.74f, 0.48f, 4.0f, 1.4f, 12, 4),
                FireworkSeed(0.46f, 0.58f, 3.7f, 3.0f, 10, 0)
            )
        }
    }

    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.35f || isSystemInDarkTheme()

    Canvas(modifier = modifier.fillMaxSize()) {
        val t = timeState.floatValue
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        when (effectType) {
            HolidayEffectType.NEW_YEAR_FIREWORKS -> {
                val palette = listOf(
                    Color(0xFFFFD54F), // Rich gold
                    Color(0xFF38BDF8), // Electric cyan
                    Color(0xFFF472B6), // Vibrant magenta
                    Color(0xFFFFAB40), // Amber burst
                    Color(0xFFA78BFA), // Festive violet
                    Color(0xFFFFF59D)  // Pale starlight gold
                )
                // Multi-ring vibrant firework bursts across upper & middle screen
                for (fw in fireworkSeeds) {
                    val local = ((t + fw.phaseOffset) % fw.cycleSec) / fw.cycleSec
                    if (local > 0.84f) continue
                    val progress = local / 0.84f
                    val eased = 1f - (1f - progress) * (1f - progress)
                    val fade = when {
                        progress < 0.14f -> progress / 0.14f
                        else -> (1f - (progress - 0.14f) / 0.86f).coerceIn(0f, 1f)
                    }
                    val cx = w * fw.cxFrac
                    val cy = h * fw.cyFrac
                    val maxRadius = (w * 0.20f).coerceAtMost(112.dp.toPx())
                    val outerColor = palette[fw.colorSlot % palette.size]
                    val innerColor = palette[(fw.colorSlot + 2) % palette.size]
                    val burstAlpha = if (isDark) 0.86f else 0.72f

                    // Soft radial flash glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                outerColor.copy(alpha = fade * (if (isDark) 0.36f else 0.26f)),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = maxRadius * 0.65f * (0.4f + eased * 0.6f)
                        ),
                        radius = maxRadius * 0.65f * (0.4f + eased * 0.6f),
                        center = Offset(cx, cy)
                    )

                    val step = (2.0 * PI / fw.rays).toFloat()
                    for (r in 0 until fw.rays) {
                        val angle = r * step + fw.phaseOffset
                        val innerDist = maxRadius * eased * 0.44f
                        val outerDist = maxRadius * eased
                        val gravityDrop = progress * progress * 20.dp.toPx()
                        val x1 = cx + cos(angle) * innerDist
                        val y1 = cy + sin(angle) * innerDist + gravityDrop * 0.65f
                        val x2 = cx + cos(angle) * outerDist
                        val y2 = cy + sin(angle) * outerDist + gravityDrop
                        drawLine(
                            color = outerColor.copy(alpha = fade * burstAlpha * 0.82f),
                            start = Offset(x1, y1),
                            end = Offset(x2, y2),
                            strokeWidth = 2.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = outerColor.copy(alpha = fade * burstAlpha),
                            radius = 2.6.dp.toPx(),
                            center = Offset(x2, y2)
                        )
                        // Secondary contrasting inner ring spark
                        val midDist = maxRadius * eased * 0.58f
                        val midAngle = angle + step * 0.5f
                        val mx = cx + cos(midAngle) * midDist
                        val my = cy + sin(midAngle) * midDist + gravityDrop * 0.75f
                        drawCircle(
                            color = innerColor.copy(alpha = fade * burstAlpha * 0.85f),
                            radius = 1.9.dp.toPx(),
                            center = Offset(mx, my)
                        )
                    }
                }
                // Twinkling 4-point gold & cyan starlight sparkles
                for (p in particles) {
                    val twinkle = (0.35f + 0.65f * sin(t * 3.1f + p.phase)).coerceIn(0f, 1f)
                    val x = w * p.xFrac
                    val y = h * (0.04f + p.yFrac * 0.64f)
                    val col = palette[p.colorSlot % palette.size].copy(
                        alpha = twinkle * (if (isDark) 0.72f else 0.56f)
                    )
                    val sr = (p.radiusDp * 0.75f).dp.toPx()
                    drawLine(col, Offset(x - sr, y), Offset(x + sr, y), 1.4.dp.toPx(), StrokeCap.Round)
                    drawLine(col, Offset(x, y - sr), Offset(x, y + sr), 1.4.dp.toPx(), StrokeCap.Round)
                }
            }

            HolidayEffectType.HOLI_GULAL -> {
                val gulalColors = listOf(
                    Color(0xFFEC4899), // Vibrant gulal pink
                    Color(0xFFFACC15), // Turmeric yellow
                    Color(0xFF22D3EE), // Bright sky cyan
                    Color(0xFFA855F7), // Vivid violet
                    Color(0xFF4ADE80), // Lime mint green
                    Color(0xFFFB923C)  // Marigold orange
                )
                for (p in particles) {
                    val y = ((p.yFrac + t * p.speed * 0.42f) % 1.14f - 0.07f) * h
                    val sway = sin(t * 0.95f + p.phase) * w * p.swayAmp
                    val x = (w * p.xFrac + sway + w) % w
                    val col = gulalColors[p.colorSlot % gulalColors.size]
                    val radiusPx = (p.radiusDp * 3.6f).dp.toPx()
                    val puffAlpha = if (isDark) 0.48f else 0.40f

                    // Soft-edged vibrant powder cloud
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                col.copy(alpha = puffAlpha),
                                col.copy(alpha = puffAlpha * 0.42f),
                                Color.Transparent
                            ),
                            center = Offset(x, y),
                            radius = radiusPx
                        ),
                        radius = radiusPx,
                        center = Offset(x, y)
                    )
                    // Crisp pigment splatter droplets
                    drawCircle(
                        color = col.copy(alpha = if (isDark) 0.68f else 0.56f),
                        radius = (p.radiusDp * 0.52f).dp.toPx(),
                        center = Offset(x + radiusPx * 0.22f, y - radiusPx * 0.16f)
                    )
                    drawCircle(
                        color = col.copy(alpha = if (isDark) 0.54f else 0.44f),
                        radius = (p.radiusDp * 0.30f).dp.toPx(),
                        center = Offset(x - radiusPx * 0.26f, y + radiusPx * 0.20f)
                    )
                }
            }

            HolidayEffectType.DIWALI_DIYAS -> {
                val emberColors = listOf(
                    Color(0xFFFFD54F),
                    Color(0xFFFFB300),
                    Color(0xFFFF8F00),
                    Color(0xFFFFE082),
                    Color(0xFFFF6F00),
                    Color(0xFFFFCA28)
                )
                // Warm golden glow along the lower edge
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFFFF8F00).copy(alpha = if (isDark) 0.18f else 0.11f)
                        ),
                        startY = h * 0.70f,
                        endY = h
                    )
                )
                for (p in particles) {
                    val cycle = (p.yFrac + t * p.speed * 0.65f) % 1f
                    // Rise gently from bottom edge across the full height
                    val y = h * (1.04f - cycle * 1.04f)
                    val sway = sin(t * 1.35f + p.phase) * w * p.swayAmp
                    val x = (w * p.xFrac + sway + w) % w
                    val fade = when {
                        cycle < 0.12f -> cycle / 0.12f
                        cycle > 0.78f -> ((1f - cycle) / 0.22f).coerceIn(0f, 1f)
                        else -> 1f
                    }
                    val flicker = 0.76f + 0.24f * sin(t * 6.0f + p.phase * 2.2f)
                    val col = emberColors[p.colorSlot % emberColors.size]
                    val haloRadius = (p.radiusDp * 3.2f).dp.toPx()

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                col.copy(alpha = fade * flicker * (if (isDark) 0.52f else 0.42f)),
                                col.copy(alpha = fade * flicker * (if (isDark) 0.18f else 0.12f)),
                                Color.Transparent
                            ),
                            center = Offset(x, y),
                            radius = haloRadius
                        ),
                        radius = haloRadius,
                        center = Offset(x, y)
                    )
                    // Bright warm incandescent ember core
                    drawCircle(
                        color = Color(0xFFFFF8E1).copy(alpha = fade * flicker * (if (isDark) 0.88f else 0.74f)),
                        radius = (p.radiusDp * 0.54f).dp.toPx(),
                        center = Offset(x, y)
                    )
                }
            }

            HolidayEffectType.CHRISTMAS_SNOW -> {
                val snowColor = if (isDark) Color.White else Color(0xFF0284C7)
                for (p in particles) {
                    val y = ((p.yFrac + t * p.speed * 0.58f) % 1.08f - 0.04f) * h
                    val sway = sin(t * 0.95f + p.phase) * w * p.swayAmp
                    val x = (w * p.xFrac + sway + w) % w
                    val rPx = (p.radiusDp * 1.05f).dp.toPx()
                    val alpha = if (isDark) 0.74f else 0.62f

                    if (p.radiusDp > 4.6f) {
                        // Crisp 6-point crystal snowflake with delicate branch ticks
                        val angleBase = t * 0.42f + p.phase
                        for (k in 0 until 3) {
                            val a = angleBase + k * (PI.toFloat() / 3f)
                            val dx = cos(a) * rPx * 1.25f
                            val dy = sin(a) * rPx * 1.25f
                            drawLine(
                                color = snowColor.copy(alpha = alpha),
                                start = Offset(x - dx, y - dy),
                                end = Offset(x + dx, y + dy),
                                strokeWidth = 1.4.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                        drawCircle(
                            color = snowColor.copy(alpha = alpha * 0.9f),
                            radius = 1.6.dp.toPx(),
                            center = Offset(x, y)
                        )
                    } else {
                        drawCircle(
                            color = snowColor.copy(alpha = alpha * 0.85f),
                            radius = rPx * 0.56f,
                            center = Offset(x, y)
                        )
                    }
                }
            }

            HolidayEffectType.PATRIOTIC_CONFETTI -> {
                val tricolor = listOf(
                    Color(0xFFFF9933), // Saffron
                    if (isDark) Color(0xFFFFFFFF) else Color(0xFF1E3A8A), // Crisp white / Chakra navy on light
                    Color(0xFF138808)  // India green
                )
                for (p in particles) {
                    val cycle = (p.yFrac + t * p.speed * 0.52f) % 1f
                    // Drift gracefully down the ENTIRE screen
                    val y = h * (-0.04f + cycle * 1.08f)
                    val sway = sin(t * 1.45f + p.phase) * w * p.swayAmp
                    val x = (w * p.xFrac + sway + w) % w
                    val fade = when {
                        cycle < 0.06f -> cycle / 0.06f
                        cycle > 0.86f -> ((1f - cycle) / 0.14f).coerceIn(0f, 1f)
                        else -> 1f
                    }
                    val col = tricolor[p.colorSlot % 3]
                    val rw = (p.radiusDp * 2.1f).dp.toPx()
                    val rh = (p.radiusDp * 0.82f).dp.toPx()
                    val rot = p.phase * 57f + t * p.spinSpeed
                    val tumbleY = (0.35f + 0.65f * kotlin.math.abs(cos(t * 3.2f + p.phase))).coerceIn(0.3f, 1f)

                    withTransform({
                        translate(left = x, top = y)
                        rotate(degrees = rot, pivot = Offset.Zero)
                        scale(scaleX = 1f, scaleY = tumbleY, pivot = Offset.Zero)
                    }) {
                        drawRoundRect(
                            color = col.copy(alpha = fade * (if (isDark) 0.78f else 0.68f)),
                            topLeft = Offset(-rw / 2f, -rh / 2f),
                            size = Size(rw, rh),
                            cornerRadius = CornerRadius(rh / 2f, rh / 2f)
                        )
                    }
                }
            }

            HolidayEffectType.NONE -> Unit
        }
    }
}

/**
 * Pure-Canvas celebratory confetti burst overlay triggered when the user completes
 * the final class of the semester. Zero touch interception, locked 60fps+.
 */
@Composable
fun SemesterCompleteConfettiOverlay(
    burstTrigger: Int,
    modifier: Modifier = Modifier
) {
    if (burstTrigger <= 0) return

    val isLifecycleActive = rememberShouldAnimateInTab()

    var isBurstActive by remember(burstTrigger) { mutableStateOf(true) }
    val burstTime = remember(burstTrigger) { mutableFloatStateOf(0f) }

    val particles = remember(burstTrigger) {
        val rng = Random(burstTrigger * 31337 + 91)
        List(36) {
            val spreadAngle = (-PI.toFloat() * 0.88f) + rng.nextFloat() * (PI.toFloat() * 0.76f)
            BurstParticle(
                angleRad = spreadAngle,
                speedFactor = 0.42f + rng.nextFloat() * 0.82f,
                widthDp = 5.5f + rng.nextFloat() * 4.5f,
                heightDp = 3.2f + rng.nextFloat() * 3.0f,
                spinDegPerSec = (rng.nextFloat() - 0.5f) * 380f,
                colorSlot = rng.nextInt(6),
                isCircle = rng.nextFloat() < 0.28f
            )
        }
    }

    LaunchedEffect(burstTrigger, isLifecycleActive) {
        if (!isLifecycleActive || !isBurstActive) return@LaunchedEffect
        val totalDuration = 3.1f
        var lastNanos = withFrameNanos { it }
        while (burstTime.floatValue < totalDuration) {
            val nowNanos = withFrameNanos { it }
            val dt = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastNanos = nowNanos
            burstTime.floatValue += dt
        }
        isBurstActive = false
    }

    if (!isBurstActive) return

    val cs = MaterialTheme.colorScheme
    val palette = remember(cs) {
        listOf(
            cs.primary,
            cs.tertiary,
            Color(0xFFFFD54F),
            Color(0xFF34D399),
            Color(0xFFF472B6),
            Color(0xFF38BDF8)
        )
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val t = burstTime.floatValue
        val duration = 3.1f
        val progress = (t / duration).coerceIn(0f, 1f)
        val fade = if (progress > 0.68f) ((1f - progress) / 0.32f).coerceIn(0f, 1f) else 1f
        val originX = size.width * 0.5f
        val originY = size.height * 0.24f
        val baseVel = minOf(size.width, size.height) * 0.92f
        val gravity = size.height * 0.58f

        for (p in particles) {
            val vx = cos(p.angleRad) * baseVel * p.speedFactor
            val vy = sin(p.angleRad) * baseVel * p.speedFactor
            val drag = 1f - (progress * 0.35f)
            val x = originX + vx * t * drag
            val y = originY + vy * t * drag + 0.5f * gravity * t * t
            if (y > size.height + 24.dp.toPx()) continue

            val col = palette[p.colorSlot % palette.size].copy(alpha = fade * 0.92f)
            val rw = p.widthDp.dp.toPx()
            val rh = p.heightDp.dp.toPx()
            val tumbleScaleY = (0.35f + 0.65f * kotlin.math.abs(cos(t * 5.2f + p.angleRad))).coerceIn(0.25f, 1f)

            withTransform({
                translate(left = x, top = y)
                rotate(degrees = t * p.spinDegPerSec, pivot = Offset.Zero)
                scale(scaleX = 1f, scaleY = tumbleScaleY, pivot = Offset.Zero)
            }) {
                if (p.isCircle) {
                    drawCircle(color = col, radius = rh * 0.65f, center = Offset.Zero)
                } else {
                    drawRoundRect(
                        color = col,
                        topLeft = Offset(-rw / 2f, -rh / 2f),
                        size = Size(rw, rh),
                        cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                    )
                }
            }
        }
    }
}
