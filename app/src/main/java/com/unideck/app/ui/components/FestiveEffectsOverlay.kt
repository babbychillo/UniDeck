package com.unideck.app.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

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
 * Pure-Canvas celebratory confetti burst overlay triggered as a short, non-blocking
 * one-shot burst when the user completes the final class of the semester.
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
