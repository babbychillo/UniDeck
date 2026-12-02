package com.unideck.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class CompanionSpecies(val key: String, val label: String) {
    FOX("fox", "Fox"),
    OWL("owl", "Owl"),
    CAT("cat", "Cat"),
    BEAR("bear", "Bear"),
    PENGUIN("penguin", "Penguin");

    companion object {
        fun fromKey(raw: String): CompanionSpecies {
            val normalized = raw.trim().lowercase()
            return entries.firstOrNull { it.key == normalized } ?: FOX
        }
    }
}

private data class CompanionPalette(
    val primary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val tertiary: Color
)

/**
 * Expressive geometric animal companion rendered in Compose Canvas matching UniDeck's
 * adaptive animal app icons (108x108 viewport), dynamically recolored with Material 3
 * colorScheme tokens. Supports visibility-gated idle animations and interactive tap
 * spring bounce, expression change, and spark/heart burst.
 */
@Composable
fun AnimalCompanionView(
    species: String,
    modifier: Modifier = Modifier,
    interactive: Boolean = true,
    hapticsEnabled: Boolean = true,
    onTap: () -> Unit = {}
) {
    val resolvedSpecies = remember(species) { CompanionSpecies.fromKey(species) }
    val cs = MaterialTheme.colorScheme
    val palette = CompanionPalette(
        primary = cs.primary,
        primaryContainer = cs.primaryContainer,
        onPrimaryContainer = cs.onPrimaryContainer,
        secondary = cs.secondary,
        tertiary = cs.tertiary
    )

    val shouldAnimate = rememberShouldAnimateInTab()
    val view = LocalView.current
    val globalHapticsEnabled = LocalHapticsEnabled.current
    val haptics = remember(view, hapticsEnabled, globalHapticsEnabled) {
        UniDeckHaptics(view, enabled = hapticsEnabled && globalHapticsEnabled)
    }

    var tapPulse by remember { mutableIntStateOf(0) }
    var isBouncing by remember { mutableStateOf(false) }
    var isHappy by remember { mutableStateOf(false) }
    val burstProgress = remember { Animatable(0f) }

    LaunchedEffect(tapPulse, shouldAnimate) {
        if (!shouldAnimate) {
            isBouncing = false
            isHappy = false
            return@LaunchedEffect
        }
        if (tapPulse > 0 && interactive) {
            isBouncing = true
            isHappy = true
            delay(170L)
            isBouncing = false
            delay(480L)
            isHappy = false
        }
    }

    LaunchedEffect(tapPulse, shouldAnimate) {
        if (!shouldAnimate) {
            burstProgress.snapTo(0f)
            return@LaunchedEffect
        }
        if (tapPulse > 0 && interactive) {
            burstProgress.snapTo(0f)
            burstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing)
            )
            burstProgress.snapTo(0f)
        }
    }

    var isBlinking by remember { mutableStateOf(false) }
    LaunchedEffect(shouldAnimate) {
        if (!shouldAnimate) {
            isBlinking = false
            return@LaunchedEffect
        }
        while (true) {
            delay(3100L)
            isBlinking = true
            delay(130L)
            isBlinking = false
        }
    }

    val idleBob: Float
    val idleSway: Float
    if (shouldAnimate) {
        val transition = rememberInfiniteTransition(label = "companion_idle")
        val bob by transition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "companion_bob"
        )
        val sway by transition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "companion_sway"
        )
        idleBob = bob
        idleSway = sway
    } else {
        idleBob = 0f
        idleSway = 0f
    }

    val bounceScale by animateFloatAsState(
        targetValue = if (isBouncing) 1.16f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "companion_bounce_scale"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val baseModifier = modifier.semantics {
        contentDescription = "${resolvedSpecies.label} companion"
    }
    val finalModifier = if (interactive) {
        baseModifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            role = Role.Button
        ) {
            tapPulse++
            haptics.confirm()
            onTap()
        }
    } else {
        baseModifier
    }

    Box(
        modifier = finalModifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = size.minDimension
            if (minDim <= 0f) return@Canvas

            val cx = size.width / 2f
            val cy = size.height / 2f

            // Map the 108x108 adaptive icon viewport (safe-zone artwork ~28..80) with
            // generous safe-zone padding so idle bobbing and tap bounce never clip.
            val viewportScale = minDim / 78f
            val bobPx = idleBob * (minDim * 0.018f) - ((bounceScale - 1f) * minDim * 0.10f)
            val breathScale = 1f + idleBob * 0.015f

            translate(
                left = cx - 54f * viewportScale,
                top = cy - 54.8f * viewportScale + bobPx
            ) {
                scale(
                    scaleX = viewportScale * bounceScale * breathScale,
                    scaleY = viewportScale * bounceScale * (2f - breathScale),
                    pivot = Offset(54f, 54.8f)
                ) {
                    when (resolvedSpecies) {
                        CompanionSpecies.FOX -> drawFoxIcon(palette, idleSway, isBlinking, isHappy)
                        CompanionSpecies.OWL -> drawOwlIcon(palette, idleSway, isBlinking, isHappy)
                        CompanionSpecies.CAT -> drawKittyIcon(palette, idleSway, isBlinking, isHappy)
                        CompanionSpecies.BEAR -> drawBearIcon(palette, idleSway, isBlinking, isHappy)
                        CompanionSpecies.PENGUIN -> drawPenguinIcon(palette, idleSway, isBlinking, isHappy)
                    }
                }
            }

            if (interactive && burstProgress.value > 0f && burstProgress.value < 1f) {
                drawTapBurst(cx, cy, minDim * 0.48f, burstProgress.value, palette)
            }
        }
    }
}

private fun DrawScope.drawFoxIcon(
    palette: CompanionPalette,
    sway: Float,
    isBlinking: Boolean,
    isHappy: Boolean
) {
    rotate(degrees = sway * 2.4f, pivot = Offset(54f, 56f)) {
        // Lower cheek/jaw base (ic_fg_fox.xml)
        val basePath = Path().apply {
            moveTo(31f, 32f)
            lineTo(45f, 42f)
            lineTo(63f, 42f)
            lineTo(77f, 32f)
            lineTo(79f, 54f)
            lineTo(54f, 78f)
            lineTo(29f, 54f)
            close()
        }
        drawPath(basePath, color = palette.primaryContainer)

        // Upper crown & ears
        val crownPath = Path().apply {
            moveTo(31f, 32f)
            lineTo(45f, 42f)
            lineTo(63f, 42f)
            lineTo(77f, 32f)
            lineTo(78.2f, 49f)
            lineTo(64f, 58f)
            lineTo(54f, 67f)
            lineTo(44f, 58f)
            lineTo(29.8f, 49f)
            close()
        }
        drawPath(crownPath, color = palette.primary)

        // Inner ear triangles
        val leftInnerEar = Path().apply {
            moveTo(34.5f, 37.5f)
            lineTo(42f, 43f)
            lineTo(34f, 46f)
            close()
        }
        val rightInnerEar = Path().apply {
            moveTo(73.5f, 37.5f)
            lineTo(66f, 43f)
            lineTo(74f, 46f)
            close()
        }
        drawPath(leftInnerEar, color = palette.secondary)
        drawPath(rightInnerEar, color = palette.secondary)

        // Minimal eyes
        drawIconEyes(
            leftCenter = Offset(44f, 55f),
            rightCenter = Offset(64f, 55f),
            radius = 2.8f,
            color = palette.onPrimaryContainer,
            isBlinking = isBlinking,
            isHappy = isHappy
        )

        // Geometric nose tip
        val nose = Path().apply {
            moveTo(49.5f, 72f)
            lineTo(58.5f, 72f)
            lineTo(54f, 78f)
            close()
        }
        drawPath(nose, color = palette.onPrimaryContainer)
    }
}

private fun DrawScope.drawOwlIcon(
    palette: CompanionPalette,
    sway: Float,
    isBlinking: Boolean,
    isHappy: Boolean
) {
    rotate(degrees = sway * 2.6f, pivot = Offset(54f, 58f)) {
        // Bold-outlined owl silhouette with ear tufts (ic_fg_owl.xml)
        val bodyPath = Path().apply {
            moveTo(31f, 34f)
            lineTo(42f, 40f)
            cubicTo(45.5f, 38.5f, 49.6f, 37.8f, 54f, 37.8f)
            cubicTo(58.4f, 37.8f, 62.5f, 38.5f, 66f, 40f)
            lineTo(77f, 34f)
            lineTo(75f, 49f)
            cubicTo(77.5f, 53f, 78.5f, 57.5f, 78.5f, 62f)
            cubicTo(78.5f, 73f, 67.5f, 78f, 54f, 78f)
            cubicTo(40.5f, 78f, 29.5f, 73f, 29.5f, 62f)
            cubicTo(29.5f, 57.5f, 30.5f, 53f, 33f, 49f)
            close()
        }
        drawPath(bodyPath, color = palette.primary)
        drawPath(
            bodyPath,
            color = palette.onPrimaryContainer,
            style = Stroke(width = 3.2f, join = StrokeJoin.Round)
        )

        // Facial discs
        listOf(43f, 65f).forEach { ex ->
            drawCircle(color = palette.primaryContainer, radius = 9f, center = Offset(ex, 54f))
            drawCircle(
                color = palette.onPrimaryContainer,
                radius = 9f,
                center = Offset(ex, 54f),
                style = Stroke(width = 2.8f)
            )
        }

        // Eyes
        drawIconEyes(
            leftCenter = Offset(43f, 54f),
            rightCenter = Offset(65f, 54f),
            radius = 4.2f,
            color = palette.onPrimaryContainer,
            isBlinking = isBlinking,
            isHappy = isHappy
        )

        // Beak
        val beak = Path().apply {
            moveTo(49f, 60f)
            lineTo(59f, 60f)
            lineTo(54f, 68f)
            close()
        }
        drawPath(beak, color = palette.tertiary)
        drawPath(
            beak,
            color = palette.onPrimaryContainer,
            style = Stroke(width = 2.6f, join = StrokeJoin.Round)
        )
    }
}

private fun DrawScope.drawKittyIcon(
    palette: CompanionPalette,
    sway: Float,
    isBlinking: Boolean,
    isHappy: Boolean
) {
    rotate(degrees = sway * 2.4f, pivot = Offset(54f, 56f)) {
        // Cat face with pointed ears (ic_fg_kitty.xml)
        val headPath = Path().apply {
            moveTo(31f, 51f)
            lineTo(31f, 32f)
            cubicTo(31f, 30f, 33.4f, 29f, 34.9f, 30.4f)
            lineTo(45f, 40f)
            cubicTo(47.8f, 39.2f, 50.8f, 38.8f, 54f, 38.8f)
            cubicTo(57.2f, 38.8f, 60.2f, 39.2f, 63f, 40f)
            lineTo(73.1f, 30.4f)
            cubicTo(74.6f, 29f, 77f, 30f, 77f, 32f)
            lineTo(77f, 51f)
            cubicTo(79f, 54.5f, 80f, 58.4f, 80f, 62f)
            cubicTo(80f, 72.8f, 68.4f, 78.5f, 54f, 78.5f)
            cubicTo(39.6f, 78.5f, 28f, 72.8f, 28f, 62f)
            cubicTo(28f, 58.4f, 29f, 54.5f, 31f, 51f)
            close()
        }
        drawPath(headPath, color = palette.primary)

        // Inner ears
        val leftInner = Path().apply {
            moveTo(35f, 36f)
            lineTo(41.5f, 42f)
            lineTo(35f, 45f)
            close()
        }
        val rightInner = Path().apply {
            moveTo(73f, 36f)
            lineTo(66.5f, 42f)
            lineTo(73f, 45f)
            close()
        }
        drawPath(leftInner, color = palette.secondary)
        drawPath(rightInner, color = palette.secondary)

        // Eyes
        drawIconEyes(
            leftCenter = Offset(44f, 57f),
            rightCenter = Offset(64f, 57f),
            radius = 3.2f,
            color = palette.onPrimaryContainer,
            isBlinking = isBlinking,
            isHappy = isHappy
        )

        // Tiny triangle nose
        val nose = Path().apply {
            moveTo(51.2f, 62.5f)
            lineTo(56.8f, 62.5f)
            lineTo(54f, 66f)
            close()
        }
        drawPath(nose, color = palette.tertiary)

        // Subtle smile
        val smile = Path().apply {
            moveTo(49.5f, 68.2f)
            cubicTo(51.2f, 70f, 53f, 69.5f, 54f, 67.2f)
            cubicTo(55f, 69.5f, 56.8f, 70f, 58.5f, 68.2f)
        }
        drawPath(
            smile,
            color = palette.onPrimaryContainer,
            style = Stroke(width = 2.1f, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawBearIcon(
    palette: CompanionPalette,
    sway: Float,
    isBlinking: Boolean,
    isHappy: Boolean
) {
    // Rounded bear ears with gentle bob (ic_fg_bear.xml)
    val earBob = sway * 0.9f
    listOf(-1f to 36f, 1f to 72f).forEach { (dir, ex) ->
        val center = Offset(ex, 39f + dir * earBob)
        drawCircle(color = palette.primary, radius = 8.5f, center = center)
        drawCircle(color = palette.secondary, radius = 4.2f, center = center)
    }

    // Rounded bear head
    val headPath = Path().apply {
        moveTo(54f, 36f)
        cubicTo(68f, 36f, 78f, 45.5f, 78f, 57.5f)
        cubicTo(78f, 70f, 67.5f, 77.5f, 54f, 77.5f)
        cubicTo(40.5f, 77.5f, 30f, 70f, 30f, 57.5f)
        cubicTo(30f, 45.5f, 40f, 36f, 54f, 36f)
        close()
    }
    drawPath(headPath, color = palette.primary)

    // Snout
    val snoutPath = Path().apply {
        moveTo(54f, 58f)
        cubicTo(61f, 58f, 65.5f, 61.8f, 65.5f, 66.5f)
        cubicTo(65.5f, 71f, 60.5f, 74.2f, 54f, 74.2f)
        cubicTo(47.5f, 74.2f, 42.5f, 71f, 42.5f, 66.5f)
        cubicTo(42.5f, 61.8f, 47f, 58f, 54f, 58f)
        close()
    }
    drawPath(snoutPath, color = palette.primaryContainer)

    // Minimal eyes
    drawIconEyes(
        leftCenter = Offset(44f, 54f),
        rightCenter = Offset(64f, 54f),
        radius = 2.9f,
        color = palette.onPrimaryContainer,
        isBlinking = isBlinking,
        isHappy = isHappy
    )

    // Rounded nose
    val nosePath = Path().apply {
        moveTo(54f, 60.5f)
        cubicTo(57.2f, 60.5f, 59f, 62.2f, 59f, 64f)
        cubicTo(59f, 65.8f, 56.8f, 67.5f, 54f, 67.5f)
        cubicTo(51.2f, 67.5f, 49f, 65.8f, 49f, 64f)
        cubicTo(49f, 62.2f, 50.8f, 60.5f, 54f, 60.5f)
        close()
    }
    drawPath(nosePath, color = palette.onPrimaryContainer)
}

private fun DrawScope.drawPenguinIcon(
    palette: CompanionPalette,
    sway: Float,
    isBlinking: Boolean,
    isHappy: Boolean
) {
    rotate(degrees = sway * 2.8f, pivot = Offset(54f, 76f)) {
        // Penguin body with bold outline (ic_fg_penguin.xml)
        val bodyPath = Path().apply {
            moveTo(34f, 54f)
            cubicTo(34f, 37f, 42f, 29f, 54f, 29f)
            cubicTo(66f, 29f, 74f, 37f, 74f, 54f)
            cubicTo(74f, 69f, 67f, 78f, 54f, 78f)
            cubicTo(41f, 78f, 34f, 69f, 34f, 54f)
            close()
        }
        drawPath(bodyPath, color = palette.primary)
        drawPath(
            bodyPath,
            color = palette.onPrimaryContainer,
            style = Stroke(width = 3.2f, join = StrokeJoin.Round)
        )

        // Belly & face mask
        val bellyPath = Path().apply {
            moveTo(41f, 56f)
            cubicTo(41f, 45f, 45f, 39f, 54f, 43f)
            cubicTo(63f, 39f, 67f, 45f, 67f, 56f)
            cubicTo(67f, 68f, 62f, 75f, 54f, 75f)
            cubicTo(46f, 75f, 41f, 68f, 41f, 56f)
            close()
        }
        drawPath(bellyPath, color = palette.primaryContainer)
        drawPath(
            bellyPath,
            color = palette.onPrimaryContainer,
            style = Stroke(width = 2.6f)
        )

        // Rosy cheeks
        drawCircle(color = palette.secondary, radius = 3.2f, center = Offset(43f, 53f))
        drawCircle(color = palette.secondary, radius = 3.2f, center = Offset(65f, 53f))

        // Eyes
        drawIconEyes(
            leftCenter = Offset(45f, 48f),
            rightCenter = Offset(63f, 48f),
            radius = 2.8f,
            color = palette.onPrimaryContainer,
            isBlinking = isBlinking,
            isHappy = isHappy
        )

        // Beak
        val beakPath = Path().apply {
            moveTo(49f, 51f)
            lineTo(59f, 51f)
            lineTo(54f, 58f)
            close()
        }
        drawPath(beakPath, color = palette.tertiary)
        drawPath(
            beakPath,
            color = palette.onPrimaryContainer,
            style = Stroke(width = 2.6f, join = StrokeJoin.Round)
        )

        // Feet
        val leftFoot = Path().apply {
            moveTo(42f, 77f)
            cubicTo(39f, 77f, 37f, 79f, 40f, 81f)
            lineTo(48f, 81f)
            cubicTo(50f, 79f, 47f, 77f, 42f, 77f)
            close()
        }
        val rightFoot = Path().apply {
            moveTo(66f, 77f)
            cubicTo(61f, 77f, 58f, 79f, 60f, 81f)
            lineTo(68f, 81f)
            cubicTo(71f, 79f, 69f, 77f, 66f, 77f)
            close()
        }
        listOf(leftFoot, rightFoot).forEach { foot ->
            drawPath(foot, color = palette.tertiary)
            drawPath(
                foot,
                color = palette.onPrimaryContainer,
                style = Stroke(width = 2.4f)
            )
        }
    }
}

private fun DrawScope.drawIconEyes(
    leftCenter: Offset,
    rightCenter: Offset,
    radius: Float,
    color: Color,
    isBlinking: Boolean,
    isHappy: Boolean
) {
    listOf(leftCenter, rightCenter).forEach { center ->
        when {
            isHappy -> {
                drawArc(
                    color = color,
                    startAngle = 195f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius * 1.15f, center.y - radius * 0.7f),
                    size = Size(radius * 2.3f, radius * 1.6f),
                    style = Stroke(width = radius * 0.6f, cap = StrokeCap.Round)
                )
            }
            isBlinking -> {
                drawLine(
                    color = color,
                    start = Offset(center.x - radius, center.y),
                    end = Offset(center.x + radius, center.y),
                    strokeWidth = radius * 0.55f,
                    cap = StrokeCap.Round
                )
            }
            else -> {
                drawCircle(color = color, radius = radius, center = center)
            }
        }
    }
}

private fun DrawScope.drawTapBurst(
    cx: Float,
    cy: Float,
    maxRadius: Float,
    progress: Float,
    palette: CompanionPalette
) {
    val alpha = (1f - progress).coerceIn(0f, 1f)
    val particleCount = 6
    val colors = listOf(palette.tertiary, palette.primary, palette.secondary)

    for (i in 0 until particleCount) {
        val angleRad = ((i * 60f - 90f) * PI / 180.0).toFloat()
        val dist = maxRadius * (0.45f + 0.55f * progress)
        val px = cx + cos(angleRad) * dist
        val py = cy + sin(angleRad) * dist
        val particleColor = colors[i % colors.size].copy(alpha = alpha)
        val size = maxRadius * 0.14f * (1f - progress * 0.35f)

        if (i % 2 == 0) {
            val heart = Path().apply {
                moveTo(px, py + size * 0.65f)
                cubicTo(px - size * 1.1f, py - size * 0.1f, px - size * 0.55f, py - size * 0.9f, px, py - size * 0.3f)
                cubicTo(px + size * 0.55f, py - size * 0.9f, px + size * 1.1f, py - size * 0.1f, px, py + size * 0.65f)
                close()
            }
            drawPath(heart, color = particleColor)
        } else {
            val spark = Path().apply {
                moveTo(px, py - size)
                lineTo(px + size * 0.32f, py - size * 0.32f)
                lineTo(px + size, py)
                lineTo(px + size * 0.32f, py + size * 0.32f)
                lineTo(px, py + size)
                lineTo(px - size * 0.32f, py + size * 0.32f)
                lineTo(px - size, py)
                lineTo(px - size * 0.32f, py - size * 0.32f)
                close()
            }
            drawPath(spark, color = particleColor)
        }
    }
}
