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
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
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
 * Expressive geometric animal companion rendered in Compose Canvas using dynamic
 * Material 3 colorScheme tokens. Supports smooth visibility-gated idle animations
 * and interactive tap bounce + spark/heart burst.
 */
@Composable
fun AnimalCompanionView(
    species: String,
    modifier: Modifier = Modifier,
    interactive: Boolean = true,
    hapticsEnabled: Boolean = true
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

    LaunchedEffect(tapPulse) {
        if (tapPulse > 0 && interactive) {
            isBouncing = true
            isHappy = true
            delay(170L)
            isBouncing = false
            delay(480L)
            isHappy = false
        }
    }

    LaunchedEffect(tapPulse) {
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
        }
    } else {
        baseModifier
    }

    Box(modifier = finalModifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = size.minDimension
            if (minDim <= 0f) return@Canvas

            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = minDim * 0.42f

            // Soft dynamic M3 backdrop halo
            drawCircle(
                color = palette.primaryContainer.copy(alpha = 0.45f),
                radius = r * 1.08f,
                center = Offset(cx, cy + r * 0.05f)
            )

            val bobPx = idleBob * (minDim * 0.022f) - ((bounceScale - 1f) * minDim * 0.14f)
            val breathScale = 1f + idleBob * 0.018f

            translate(top = bobPx) {
                scale(
                    scaleX = bounceScale * breathScale,
                    scaleY = bounceScale * (2f - breathScale),
                    pivot = Offset(cx, cy + r * 0.3f)
                ) {
                    when (resolvedSpecies) {
                        CompanionSpecies.FOX -> drawFox(cx, cy, r, palette, idleSway, isBlinking, isHappy)
                        CompanionSpecies.OWL -> drawOwl(cx, cy, r, palette, idleSway, isBlinking, isHappy)
                        CompanionSpecies.CAT -> drawCat(cx, cy, r, palette, idleSway, isBlinking, isHappy)
                        CompanionSpecies.BEAR -> drawBear(cx, cy, r, palette, idleSway, isBlinking, isHappy)
                        CompanionSpecies.PENGUIN -> drawPenguin(cx, cy, r, palette, idleSway, isBlinking, isHappy)
                    }
                }
            }

            if (interactive && burstProgress.value > 0f && burstProgress.value < 1f) {
                drawTapBurst(cx, cy, minDim * 0.48f, burstProgress.value, palette)
            }
        }
    }
}

private fun DrawScope.drawFox(
    cx: Float,
    cy: Float,
    r: Float,
    palette: CompanionPalette,
    sway: Float,
    isBlinking: Boolean,
    isHappy: Boolean
) {
    // Swishing tail behind body
    rotate(degrees = sway * 11f, pivot = Offset(cx + r * 0.35f, cy + r * 0.55f)) {
        val tailPath = Path().apply {
            moveTo(cx + r * 0.28f, cy + r * 0.55f)
            cubicTo(
                cx + r * 1.05f, cy + r * 0.55f,
                cx + r * 1.05f, cy - r * 0.08f,
                cx + r * 0.68f, cy - r * 0.18f
            )
            cubicTo(
                cx + r * 0.52f, cy + r * 0.05f,
                cx + r * 0.42f, cy + r * 0.32f,
                cx + r * 0.28f, cy + r * 0.55f
            )
            close()
        }
        drawPath(tailPath, color = palette.primary)
        drawCircle(
            color = palette.primaryContainer,
            radius = r * 0.16f,
            center = Offset(cx + r * 0.72f, cy - r * 0.09f)
        )
    }

    // Left & right pointed fox ears
    val earAngle = sway * 4.5f
    drawFoxEar(cx, cy, r, isLeft = true, earAngle = -earAngle, palette = palette)
    drawFoxEar(cx, cy, r, isLeft = false, earAngle = earAngle, palette = palette)

    // Head base
    drawOval(
        color = palette.primary,
        topLeft = Offset(cx - r * 0.74f, cy - r * 0.48f),
        size = Size(r * 1.48f, r * 1.18f)
    )

    // Cheek fur mask
    val cheekPath = Path().apply {
        moveTo(cx - r * 0.72f, cy + r * 0.12f)
        quadraticTo(cx - r * 0.38f, cy - r * 0.02f, cx, cy + r * 0.30f)
        quadraticTo(cx + r * 0.38f, cy - r * 0.02f, cx + r * 0.72f, cy + r * 0.12f)
        quadraticTo(cx + r * 0.48f, cy + r * 0.70f, cx, cy + r * 0.70f)
        quadraticTo(cx - r * 0.48f, cy + r * 0.70f, cx - r * 0.72f, cy + r * 0.12f)
        close()
    }
    drawPath(cheekPath, color = palette.primaryContainer)

    // Blush
    drawOval(
        color = palette.tertiary.copy(alpha = 0.4f),
        topLeft = Offset(cx - r * 0.56f, cy + r * 0.18f),
        size = Size(r * 0.22f, r * 0.13f)
    )
    drawOval(
        color = palette.tertiary.copy(alpha = 0.4f),
        topLeft = Offset(cx + r * 0.34f, cy + r * 0.18f),
        size = Size(r * 0.22f, r * 0.13f)
    )

    // Eyes
    drawCompanionEyes(
        leftCenter = Offset(cx - r * 0.28f, cy + r * 0.02f),
        rightCenter = Offset(cx + r * 0.28f, cy + r * 0.02f),
        eyeRadius = r * 0.095f,
        color = palette.onPrimaryContainer,
        isBlinking = isBlinking,
        isHappy = isHappy
    )

    // Nose
    drawOval(
        color = palette.onPrimaryContainer,
        topLeft = Offset(cx - r * 0.10f, cy + r * 0.28f),
        size = Size(r * 0.20f, r * 0.14f)
    )
}

private fun DrawScope.drawFoxEar(
    cx: Float,
    cy: Float,
    r: Float,
    isLeft: Boolean,
    earAngle: Float,
    palette: CompanionPalette
) {
    val dir = if (isLeft) -1f else 1f
    val pivot = Offset(cx + dir * r * 0.42f, cy - r * 0.34f)
    rotate(degrees = earAngle, pivot = pivot) {
        val outer = Path().apply {
            moveTo(cx + dir * r * 0.16f, cy - r * 0.36f)
            lineTo(cx + dir * r * 0.66f, cy - r * 0.94f)
            lineTo(cx + dir * r * 0.68f, cy - r * 0.18f)
            close()
        }
        drawPath(outer, color = palette.primary)
        val inner = Path().apply {
            moveTo(cx + dir * r * 0.28f, cy - r * 0.36f)
            lineTo(cx + dir * r * 0.58f, cy - r * 0.76f)
            lineTo(cx + dir * r * 0.58f, cy - r * 0.24f)
            close()
        }
        drawPath(inner, color = palette.secondary)
    }
}

private fun DrawScope.drawOwl(
    cx: Float,
    cy: Float,
    r: Float,
    palette: CompanionPalette,
    sway: Float,
    isBlinking: Boolean,
    isHappy: Boolean
) {
    // Flapping wings
    val wingAngle = sway * 9f
    rotate(degrees = -wingAngle, pivot = Offset(cx - r * 0.62f, cy + r * 0.04f)) {
        drawOval(
            color = palette.secondary,
            topLeft = Offset(cx - r * 0.88f, cy - r * 0.02f),
            size = Size(r * 0.36f, r * 0.72f)
        )
    }
    rotate(degrees = wingAngle, pivot = Offset(cx + r * 0.62f, cy + r * 0.04f)) {
        drawOval(
            color = palette.secondary,
            topLeft = Offset(cx + r * 0.52f, cy - r * 0.02f),
            size = Size(r * 0.36f, r * 0.72f)
        )
    }

    // Ear tufts
    val leftTuft = Path().apply {
        moveTo(cx - r * 0.52f, cy - r * 0.50f)
        lineTo(cx - r * 0.66f, cy - r * 0.88f)
        lineTo(cx - r * 0.24f, cy - r * 0.64f)
        close()
    }
    val rightTuft = Path().apply {
        moveTo(cx + r * 0.52f, cy - r * 0.50f)
        lineTo(cx + r * 0.66f, cy - r * 0.88f)
        lineTo(cx + r * 0.24f, cy - r * 0.64f)
        close()
    }
    drawPath(leftTuft, color = palette.secondary)
    drawPath(rightTuft, color = palette.secondary)

    // Plump body
    drawOval(
        color = palette.primary,
        topLeft = Offset(cx - r * 0.68f, cy - r * 0.64f),
        size = Size(r * 1.36f, r * 1.46f)
    )

    // Belly patch
    drawOval(
        color = palette.primaryContainer,
        topLeft = Offset(cx - r * 0.44f, cy + r * 0.14f),
        size = Size(r * 0.88f, r * 0.60f)
    )

    // Big owl eye discs
    drawCircle(
        color = palette.primaryContainer,
        radius = r * 0.27f,
        center = Offset(cx - r * 0.27f, cy - r * 0.18f)
    )
    drawCircle(
        color = palette.primaryContainer,
        radius = r * 0.27f,
        center = Offset(cx + r * 0.27f, cy - r * 0.18f)
    )

    // Pupils
    drawCompanionEyes(
        leftCenter = Offset(cx - r * 0.27f, cy - r * 0.18f),
        rightCenter = Offset(cx + r * 0.27f, cy - r * 0.18f),
        eyeRadius = r * 0.11f,
        color = palette.onPrimaryContainer,
        isBlinking = isBlinking,
        isHappy = isHappy
    )

    // Diamond beak
    val beak = Path().apply {
        moveTo(cx, cy - r * 0.08f)
        lineTo(cx + r * 0.13f, cy + r * 0.06f)
        lineTo(cx, cy + r * 0.22f)
        lineTo(cx - r * 0.13f, cy + r * 0.06f)
        close()
    }
    drawPath(beak, color = palette.tertiary)

    // Tiny feet
    drawRoundRect(
        color = palette.tertiary,
        topLeft = Offset(cx - r * 0.34f, cy + r * 0.74f),
        size = Size(r * 0.22f, r * 0.10f),
        cornerRadius = CornerRadius(r * 0.05f)
    )
    drawRoundRect(
        color = palette.tertiary,
        topLeft = Offset(cx + r * 0.12f, cy + r * 0.74f),
        size = Size(r * 0.22f, r * 0.10f),
        cornerRadius = CornerRadius(r * 0.05f)
    )
}

private fun DrawScope.drawCat(
    cx: Float,
    cy: Float,
    r: Float,
    palette: CompanionPalette,
    sway: Float,
    isBlinking: Boolean,
    isHappy: Boolean
) {
    // Curled wagging tail
    rotate(degrees = sway * 10f, pivot = Offset(cx + r * 0.45f, cy + r * 0.56f)) {
        val tail = Path().apply {
            moveTo(cx + r * 0.40f, cy + r * 0.56f)
            cubicTo(
                cx + r * 0.96f, cy + r * 0.56f,
                cx + r * 1.02f, cy + r * 0.05f,
                cx + r * 0.74f, cy + r * 0.02f
            )
        }
        drawPath(
            path = tail,
            color = palette.primary,
            style = Stroke(width = r * 0.20f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }

    // Pointed ears
    val earTilt = sway * 4f
    listOf(-1f, 1f).forEach { dir ->
        rotate(degrees = dir * earTilt, pivot = Offset(cx + dir * r * 0.40f, cy - r * 0.36f)) {
            val outer = Path().apply {
                moveTo(cx + dir * r * 0.14f, cy - r * 0.40f)
                lineTo(cx + dir * r * 0.62f, cy - r * 0.90f)
                lineTo(cx + dir * r * 0.66f, cy - r * 0.18f)
                close()
            }
            drawPath(outer, color = palette.primary)
            val inner = Path().apply {
                moveTo(cx + dir * r * 0.25f, cy - r * 0.38f)
                lineTo(cx + dir * r * 0.55f, cy - r * 0.72f)
                lineTo(cx + dir * r * 0.56f, cy - r * 0.24f)
                close()
            }
            drawPath(inner, color = palette.tertiary.copy(alpha = 0.75f))
        }
    }

    // Rounded cat head
    drawOval(
        color = palette.primary,
        topLeft = Offset(cx - r * 0.72f, cy - r * 0.50f),
        size = Size(r * 1.44f, r * 1.24f)
    )

    // Soft muzzle patch
    drawOval(
        color = palette.primaryContainer,
        topLeft = Offset(cx - r * 0.34f, cy + r * 0.14f),
        size = Size(r * 0.68f, r * 0.46f)
    )

    // Eyes
    drawCompanionEyes(
        leftCenter = Offset(cx - r * 0.28f, cy - r * 0.02f),
        rightCenter = Offset(cx + r * 0.28f, cy - r * 0.02f),
        eyeRadius = r * 0.095f,
        color = palette.onPrimaryContainer,
        isBlinking = isBlinking,
        isHappy = isHappy
    )

    // Triangle nose
    val nose = Path().apply {
        moveTo(cx - r * 0.09f, cy + r * 0.20f)
        lineTo(cx + r * 0.09f, cy + r * 0.20f)
        lineTo(cx, cy + r * 0.31f)
        close()
    }
    drawPath(nose, color = palette.tertiary)

    // Whiskers
    val whiskerStroke = r * 0.045f
    listOf(-1f, 1f).forEach { dir ->
        drawLine(
            color = palette.onPrimaryContainer.copy(alpha = 0.72f),
            start = Offset(cx + dir * r * 0.42f, cy + r * 0.20f),
            end = Offset(cx + dir * r * 0.84f, cy + r * 0.12f),
            strokeWidth = whiskerStroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = palette.onPrimaryContainer.copy(alpha = 0.72f),
            start = Offset(cx + dir * r * 0.42f, cy + r * 0.32f),
            end = Offset(cx + dir * r * 0.84f, cy + r * 0.36f),
            strokeWidth = whiskerStroke,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawBear(
    cx: Float,
    cy: Float,
    r: Float,
    palette: CompanionPalette,
    sway: Float,
    isBlinking: Boolean,
    isHappy: Boolean
) {
    // Round bear ears
    val earBob = sway * (r * 0.03f)
    listOf(-1f, 1f).forEach { dir ->
        val earCenter = Offset(cx + dir * r * 0.50f, cy - r * 0.50f + earBob * dir)
        drawCircle(color = palette.primary, radius = r * 0.27f, center = earCenter)
        drawCircle(color = palette.secondary, radius = r * 0.14f, center = earCenter)
    }

    // Little waving paws
    val pawAngle = sway * 10f
    rotate(degrees = -pawAngle, pivot = Offset(cx - r * 0.54f, cy + r * 0.44f)) {
        drawOval(
            color = palette.secondary,
            topLeft = Offset(cx - r * 0.78f, cy + r * 0.30f),
            size = Size(r * 0.30f, r * 0.36f)
        )
    }
    rotate(degrees = pawAngle, pivot = Offset(cx + r * 0.54f, cy + r * 0.44f)) {
        drawOval(
            color = palette.secondary,
            topLeft = Offset(cx + r * 0.48f, cy + r * 0.30f),
            size = Size(r * 0.30f, r * 0.36f)
        )
    }

    // Chubby round head
    drawOval(
        color = palette.primary,
        topLeft = Offset(cx - r * 0.74f, cy - r * 0.56f),
        size = Size(r * 1.48f, r * 1.32f)
    )

    // Snout oval
    drawOval(
        color = palette.primaryContainer,
        topLeft = Offset(cx - r * 0.36f, cy + r * 0.04f),
        size = Size(r * 0.72f, r * 0.54f)
    )

    // Rosy cheeks
    drawCircle(
        color = palette.tertiary.copy(alpha = 0.42f),
        radius = r * 0.11f,
        center = Offset(cx - r * 0.46f, cy + r * 0.16f)
    )
    drawCircle(
        color = palette.tertiary.copy(alpha = 0.42f),
        radius = r * 0.11f,
        center = Offset(cx + r * 0.46f, cy + r * 0.16f)
    )

    // Eyes
    drawCompanionEyes(
        leftCenter = Offset(cx - r * 0.28f, cy - r * 0.10f),
        rightCenter = Offset(cx + r * 0.28f, cy - r * 0.10f),
        eyeRadius = r * 0.095f,
        color = palette.onPrimaryContainer,
        isBlinking = isBlinking,
        isHappy = isHappy
    )

    // Nose & smile
    drawOval(
        color = palette.onPrimaryContainer,
        topLeft = Offset(cx - r * 0.12f, cy + r * 0.12f),
        size = Size(r * 0.24f, r * 0.16f)
    )
    drawArc(
        color = palette.onPrimaryContainer,
        startAngle = 20f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(cx - r * 0.16f, cy + r * 0.24f),
        size = Size(r * 0.32f, r * 0.20f),
        style = Stroke(width = r * 0.055f, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawPenguin(
    cx: Float,
    cy: Float,
    r: Float,
    palette: CompanionPalette,
    sway: Float,
    isBlinking: Boolean,
    isHappy: Boolean
) {
    // Flapping flippers
    val flipperAngle = sway * 12f
    rotate(degrees = -flipperAngle - 16f, pivot = Offset(cx - r * 0.54f, cy + r * 0.04f)) {
        drawOval(
            color = palette.primary,
            topLeft = Offset(cx - r * 0.86f, cy - r * 0.02f),
            size = Size(r * 0.34f, r * 0.68f)
        )
    }
    rotate(degrees = flipperAngle + 16f, pivot = Offset(cx + r * 0.54f, cy + r * 0.04f)) {
        drawOval(
            color = palette.primary,
            topLeft = Offset(cx + r * 0.52f, cy - r * 0.02f),
            size = Size(r * 0.34f, r * 0.68f)
        )
    }

    // Feet
    drawOval(
        color = palette.tertiary,
        topLeft = Offset(cx - r * 0.42f, cy + r * 0.66f),
        size = Size(r * 0.30f, r * 0.16f)
    )
    drawOval(
        color = palette.tertiary,
        topLeft = Offset(cx + r * 0.12f, cy + r * 0.66f),
        size = Size(r * 0.30f, r * 0.16f)
    )

    // Sleek penguin body
    drawOval(
        color = palette.primary,
        topLeft = Offset(cx - r * 0.64f, cy - r * 0.68f),
        size = Size(r * 1.28f, r * 1.44f)
    )

    // Belly & twin face mask
    drawOval(
        color = palette.primaryContainer,
        topLeft = Offset(cx - r * 0.46f, cy - r * 0.10f),
        size = Size(r * 0.92f, r * 0.80f)
    )
    drawCircle(
        color = palette.primaryContainer,
        radius = r * 0.28f,
        center = Offset(cx - r * 0.20f, cy - r * 0.22f)
    )
    drawCircle(
        color = palette.primaryContainer,
        radius = r * 0.28f,
        center = Offset(cx + r * 0.20f, cy - r * 0.22f)
    )

    // Cheeks
    drawCircle(
        color = palette.secondary.copy(alpha = 0.55f),
        radius = r * 0.095f,
        center = Offset(cx - r * 0.38f, cy - r * 0.02f)
    )
    drawCircle(
        color = palette.secondary.copy(alpha = 0.55f),
        radius = r * 0.095f,
        center = Offset(cx + r * 0.38f, cy - r * 0.02f)
    )

    // Eyes
    drawCompanionEyes(
        leftCenter = Offset(cx - r * 0.22f, cy - r * 0.22f),
        rightCenter = Offset(cx + r * 0.22f, cy - r * 0.22f),
        eyeRadius = r * 0.09f,
        color = palette.onPrimaryContainer,
        isBlinking = isBlinking,
        isHappy = isHappy
    )

    // Rounded beak
    val beak = Path().apply {
        moveTo(cx - r * 0.16f, cy - r * 0.08f)
        quadraticTo(cx, cy - r * 0.15f, cx + r * 0.16f, cy - r * 0.08f)
        quadraticTo(cx, cy + r * 0.14f, cx - r * 0.16f, cy - r * 0.08f)
        close()
    }
    drawPath(beak, color = palette.tertiary)
}

private fun DrawScope.drawCompanionEyes(
    leftCenter: Offset,
    rightCenter: Offset,
    eyeRadius: Float,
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
                    topLeft = Offset(center.x - eyeRadius * 1.15f, center.y - eyeRadius * 0.7f),
                    size = Size(eyeRadius * 2.3f, eyeRadius * 1.6f),
                    style = Stroke(width = eyeRadius * 0.55f, cap = StrokeCap.Round)
                )
            }
            isBlinking -> {
                drawLine(
                    color = color,
                    start = Offset(center.x - eyeRadius, center.y),
                    end = Offset(center.x + eyeRadius, center.y),
                    strokeWidth = eyeRadius * 0.5f,
                    cap = StrokeCap.Round
                )
            }
            else -> {
                drawCircle(color = color, radius = eyeRadius, center = center)
                drawCircle(
                    color = Color.White.copy(alpha = 0.85f),
                    radius = eyeRadius * 0.32f,
                    center = Offset(center.x - eyeRadius * 0.28f, center.y - eyeRadius * 0.28f)
                )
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
            // Tiny geometric heart
            val heart = Path().apply {
                moveTo(px, py + size * 0.65f)
                cubicTo(px - size * 1.1f, py - size * 0.1f, px - size * 0.55f, py - size * 0.9f, px, py - size * 0.3f)
                cubicTo(px + size * 0.55f, py - size * 0.9f, px + size * 1.1f, py - size * 0.1f, px, py + size * 0.65f)
                close()
            }
            drawPath(heart, color = particleColor)
        } else {
            // 4-point spark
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
