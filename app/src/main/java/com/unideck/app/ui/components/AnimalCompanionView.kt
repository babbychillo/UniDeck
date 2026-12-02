package com.unideck.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachPointerEvent
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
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
    val tertiary: Color,
    val error: Color
)

private data class CompanionVisualState(
    val sway: Float,
    val tailWag: Float,
    val isBlinking: Boolean,
    val isHappy: Boolean,
    val isPetting: Boolean,
    val isAngry: Boolean,
    val isSurprised: Boolean
)

/**
 * Expressive geometric animal companion rendered in Compose Canvas matching UniDeck's
 * adaptive animal app icons (108x108 virtual viewport), dynamically recolored with Material 3
 * colorScheme tokens. Supports visibility-gated idle animations, interactive tap bounce/burst,
 * rapid-tap anger + screen-left exit/peek, immediate rub/glide petting, and long-press drag-and-drop.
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
        tertiary = cs.tertiary,
        error = cs.error
    )

    val shouldAnimate = rememberShouldAnimateInTab()
    val view = LocalView.current
    val globalHapticsEnabled = LocalHapticsEnabled.current
    val haptics = remember(view, hapticsEnabled, globalHapticsEnabled) {
        UniDeckHaptics(view, enabled = hapticsEnabled && globalHapticsEnabled)
    }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val screenWidthPx = with(density) { LocalConfiguration.current.screenWidthDp.dp.toPx() }
    val companionApproxSizePx = with(density) { 132.dp.toPx() }

    // Tap & mood state
    var tapPulse by remember { mutableIntStateOf(0) }
    var isBouncing by remember { mutableStateOf(false) }
    var isHappy by remember { mutableStateOf(false) }
    var isPetting by remember { mutableStateOf(false) }
    var petTiltTarget by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var isLandingSquish by remember { mutableStateOf(false) }

    // Rapid-tap anger & screen-left exit/peek state
    var lastTapTimeMs by remember { mutableLongStateOf(0L) }
    var rapidTapCount by remember { mutableIntStateOf(0) }
    var isAngry by remember { mutableStateOf(false) }
    var angryPokeCount by remember { mutableIntStateOf(0) }
    var angryPulse by remember { mutableIntStateOf(0) }
    var isHidingLeft by remember { mutableStateOf(false) }
    var isPeeking by remember { mutableStateOf(false) }
    var coaxReturnPulse by remember { mutableIntStateOf(0) }

    val burstProgress = remember { Animatable(0f) }
    val angryShakeX = remember { Animatable(0f) }
    val dashOffsetX = remember { Animatable(0f) }
    val dragOffset = remember { Animatable(Offset.Zero, Offset.VectorConverter) }

    // Tap happy bounce & expression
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

    // One-shot ~600ms spark/heart burst (tap or petting)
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

    // Soft floating hearts while petting
    LaunchedEffect(isPetting, shouldAnimate) {
        if (!shouldAnimate || !isPetting || !interactive) return@LaunchedEffect
        while (isPetting) {
            burstProgress.snapTo(0f)
            burstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing)
            )
            burstProgress.snapTo(0f)
            delay(160L)
        }
    }

    // Angry shake & auto-calm cooldown
    LaunchedEffect(angryPulse, shouldAnimate) {
        if (!shouldAnimate || !isAngry || !interactive) {
            angryShakeX.snapTo(0f)
            return@LaunchedEffect
        }
        val amp = with(density) { 7.dp.toPx() }
        listOf(-amp, amp, -amp * 0.7f, amp * 0.7f, -amp * 0.35f, 0f).forEach { target ->
            angryShakeX.animateTo(target, animationSpec = tween(durationMillis = 48, easing = LinearEasing))
        }
    }

    LaunchedEffect(isAngry, angryPulse, isHidingLeft) {
        if (isAngry && !isHidingLeft) {
            delay(3600L)
            isAngry = false
            rapidTapCount = 0
            angryPokeCount = 0
        }
    }

    // Screen-left dash, peek, and hop back to center
    LaunchedEffect(isHidingLeft, coaxReturnPulse) {
        if (!isHidingLeft) return@LaunchedEffect
        val offScreenLeft = -(screenWidthPx * 0.5f + companionApproxSizePx)
        val peekLeft = -(screenWidthPx * 0.5f - companionApproxSizePx * 0.24f)

        if (!isPeeking) {
            dashOffsetX.animateTo(
                targetValue = offScreenLeft,
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
            )
            delay(320L)
            isPeeking = true
            dashOffsetX.animateTo(
                targetValue = peekLeft,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            delay(2200L)
        }

        dashOffsetX.animateTo(
            targetValue = 0f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
        isPeeking = false
        isHidingLeft = false
        isAngry = false
        rapidTapCount = 0
        angryPokeCount = 0
    }

    // Periodic natural eye blinking (visibility-gated)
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

    // Idle breathing/sway/tail-wag (visibility-gated)
    val idleBob: Float
    val idleSway: Float
    val idleTailWag: Float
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
        val tailWag by transition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "companion_tail_wag"
        )
        idleBob = bob
        idleSway = sway
        idleTailWag = tailWag
    } else {
        idleBob = 0f
        idleSway = 0f
        idleTailWag = 0f
    }

    val bounceScale by animateFloatAsState(
        targetValue = when {
            isDragging -> 1.09f
            isBouncing -> 1.16f
            isLandingSquish -> 0.92f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "companion_bounce_scale"
    )

    val petTilt by animateFloatAsState(
        targetValue = if (isPetting) petTiltTarget else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "companion_pet_tilt"
    )

    val handleTap: () -> Unit = {
        if (isPeeking) {
            haptics.confirm()
            coaxReturnPulse++
        } else if (!isHidingLeft) {
            val now = System.currentTimeMillis()
            if (now - lastTapTimeMs <= 1200L) {
                rapidTapCount++
            } else {
                rapidTapCount = 1
            }
            lastTapTimeMs = now

            if (isAngry) {
                angryPokeCount++
                if (angryPokeCount >= 2) {
                    haptics.reject()
                    isHidingLeft = true
                } else {
                    haptics.reject()
                    angryPulse++
                }
            } else if (rapidTapCount >= 4) {
                isAngry = true
                isHappy = false
                angryPokeCount = 0
                angryPulse++
                haptics.reject()
            } else {
                tapPulse++
                haptics.confirm()
                onTap()
            }
        }
    }

    val baseModifier = modifier
        .semantics {
            contentDescription = "${resolvedSpecies.label} companion"
            if (interactive) {
                role = Role.Button
            }
        }
        .graphicsLayer {
            translationX = dragOffset.value.x + dashOffsetX.value + angryShakeX.value
            translationY = dragOffset.value.y
            rotationZ = when {
                isDragging -> (dragOffset.value.x * 0.04f).coerceIn(-12f, 12f)
                isPetting -> petTilt
                else -> 0f
            }
        }

    val finalModifier = if (interactive) {
        baseModifier.pointerInput(resolvedSpecies, hapticsEnabled, globalHapticsEnabled) {
            awaitEachPointerEvent {
                val down = awaitFirstDown(requireUnconsumed = false)
                val downPos = down.position
                var movedPastSlop = false
                var releasedBeforeLongPress = false

                val longPressTimedOut = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                        if (change == null || !change.pressed) {
                            releasedBeforeLongPress = true
                            break
                        }
                        val dist = hypot(change.position.x - downPos.x, change.position.y - downPos.y)
                        if (dist > viewConfiguration.touchSlop) {
                            movedPastSlop = true
                            change.consume()
                            break
                        }
                    }
                    false
                } ?: true

                if (releasedBeforeLongPress) {
                    handleTap()
                } else if (movedPastSlop) {
                    // Immediate rub / glide = Petting
                    isPetting = true
                    isAngry = false
                    rapidTapCount = 0
                    angryPokeCount = 0
                    var lastPetHapticMs = 0L
                    haptics.tick()
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                        if (change == null || !change.pressed) {
                            break
                        }
                        val delta = change.positionChange()
                        if (delta != Offset.Zero) {
                            petTiltTarget = (delta.x * 0.65f).coerceIn(-9f, 9f)
                            val now = System.currentTimeMillis()
                            if (now - lastPetHapticMs >= 180L) {
                                lastPetHapticMs = now
                                haptics.tick()
                            }
                            change.consume()
                        }
                    }
                    isPetting = false
                    petTiltTarget = 0f
                } else if (longPressTimedOut) {
                    // Long-press + drag = Grab & Drag-and-Drop
                    isDragging = true
                    isAngry = false
                    haptics.heavy()
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                        if (change == null || !change.pressed) {
                            break
                        }
                        val delta = change.positionChange()
                        if (delta != Offset.Zero) {
                            scope.launch {
                                dragOffset.snapTo(dragOffset.value + delta)
                            }
                            change.consume()
                        }
                    }
                    isDragging = false
                    haptics.tick()
                    scope.launch {
                        dragOffset.animateTo(
                            targetValue = Offset.Zero,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                        isLandingSquish = true
                        delay(110L)
                        isLandingSquish = false
                    }
                }
            }
        }
    } else {
        baseModifier
    }

    val visualState = CompanionVisualState(
        sway = idleSway,
        tailWag = idleTailWag,
        isBlinking = isBlinking,
        isHappy = isHappy,
        isPetting = isPetting,
        isAngry = isAngry,
        isSurprised = isDragging
    )

    Box(
        modifier = finalModifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = size.minDimension
            if (minDim <= 0f) return@Canvas

            val center = Offset(size.width / 2f, size.height / 2f)
            // Map 108x108 virtual artwork (~26..82) strictly relative to canvas center
            // so ears, tails, whiskers, and bursts never clip at canvas edges.
            val unit = minDim / 84f
            val bobPx = idleBob * (minDim * 0.016f) - ((bounceScale - 1f) * minDim * 0.08f)
            val breathScale = 1f + idleBob * 0.015f
            val squishScaleX = if (isPetting) 1.05f else 1f
            val squishScaleY = if (isPetting) 0.95f else 1f

            translate(
                left = center.x - 54f * unit,
                top = center.y - 54f * unit + bobPx
            ) {
                scale(
                    scaleX = unit * bounceScale * breathScale * squishScaleX,
                    scaleY = unit * bounceScale * (2f - breathScale) * squishScaleY,
                    pivot = Offset(54f, 54f)
                ) {
                    when (resolvedSpecies) {
                        CompanionSpecies.FOX -> drawFoxIcon(palette, visualState)
                        CompanionSpecies.OWL -> drawOwlIcon(palette, visualState)
                        CompanionSpecies.CAT -> drawKittyIcon(palette, visualState)
                        CompanionSpecies.BEAR -> drawBearIcon(palette, visualState)
                        CompanionSpecies.PENGUIN -> drawPenguinIcon(palette, visualState)
                    }
                    if (visualState.isAngry) {
                        drawAngerVeinMark(palette.error)
                    }
                }
            }

            if (interactive && burstProgress.value > 0f && burstProgress.value < 1f) {
                drawTapBurst(center.x, center.y, minDim * 0.46f, burstProgress.value, palette)
            }
        }
    }
}

private fun DrawScope.drawFoxIcon(
    palette: CompanionPalette,
    state: CompanionVisualState
) {
    // Articulated bushy tail behind body
    rotate(degrees = state.tailWag * 6.5f, pivot = Offset(68f, 69f)) {
        val tailPath = Path().apply {
            moveTo(65f, 67f)
            cubicTo(77f, 64f, 84f, 55f, 81f, 47f)
            cubicTo(78f, 50f, 74f, 54f, 70f, 58f)
            cubicTo(71f, 62f, 69f, 66f, 65f, 67f)
            close()
        }
        drawPath(tailPath, color = palette.primary)
        val tailTip = Path().apply {
            moveTo(77.5f, 51f)
            cubicTo(81f, 48.5f, 82f, 47f, 81f, 47f)
            cubicTo(79.5f, 48f, 78.2f, 49.5f, 77.5f, 51f)
            close()
        }
        drawPath(tailTip, color = palette.primaryContainer)
    }

    rotate(degrees = state.sway * 2.2f, pivot = Offset(54f, 54f)) {
        // Lower cheek/jaw base
        val basePath = Path().apply {
            moveTo(31f, 31f)
            lineTo(45f, 41f)
            lineTo(63f, 41f)
            lineTo(77f, 31f)
            lineTo(79f, 53f)
            lineTo(54f, 77f)
            lineTo(29f, 53f)
            close()
        }
        drawPath(basePath, color = palette.primaryContainer)

        // Upper crown & ears
        val crownPath = Path().apply {
            moveTo(31f, 31f)
            lineTo(45f, 41f)
            lineTo(63f, 41f)
            lineTo(77f, 31f)
            lineTo(78.2f, 48f)
            lineTo(64f, 57f)
            lineTo(54f, 66f)
            lineTo(44f, 57f)
            lineTo(29.8f, 48f)
            close()
        }
        drawPath(crownPath, color = palette.primary)

        // Inner ear triangles
        val leftInnerEar = Path().apply {
            moveTo(34.5f, 36.5f)
            lineTo(42f, 42f)
            lineTo(34f, 45f)
            close()
        }
        val rightInnerEar = Path().apply {
            moveTo(73.5f, 36.5f)
            lineTo(66f, 42f)
            lineTo(74f, 45f)
            close()
        }
        drawPath(leftInnerEar, color = palette.secondary)
        drawPath(rightInnerEar, color = palette.secondary)

        // Cheek blush
        drawCheekBlush(Offset(38.5f, 59.5f), Offset(69.5f, 59.5f), 3.6f, palette, state)

        // Whiskers
        drawWhiskers(
            leftX = 36f,
            rightX = 72f,
            y = 61f,
            color = palette.onPrimaryContainer.copy(alpha = 0.42f)
        )

        // Expressive eyes
        drawIconEyes(
            leftCenter = Offset(44f, 54f),
            rightCenter = Offset(64f, 54f),
            radius = 2.9f,
            palette = palette,
            state = state
        )

        // Shaded geometric nose tip
        val nose = Path().apply {
            moveTo(49.5f, 71f)
            lineTo(58.5f, 71f)
            lineTo(54f, 77f)
            close()
        }
        drawPath(nose, color = palette.onPrimaryContainer)
        drawCircle(
            color = palette.primaryContainer.copy(alpha = 0.5f),
            radius = 1.0f,
            center = Offset(52.5f, 72.3f)
        )
    }
}

private fun DrawScope.drawOwlIcon(
    palette: CompanionPalette,
    state: CompanionVisualState
) {
    rotate(degrees = state.sway * 2.4f, pivot = Offset(54f, 56f)) {
        // Articulated wings with micro-flap
        val flap = state.tailWag * 3.8f
        rotate(degrees = -flap, pivot = Offset(33f, 56f)) {
            val leftWing = Path().apply {
                moveTo(31f, 51f)
                cubicTo(24.5f, 55f, 25f, 66f, 32f, 70f)
                close()
            }
            drawPath(leftWing, color = palette.primary)
            drawPath(leftWing, color = palette.onPrimaryContainer, style = Stroke(width = 2.6f, join = StrokeJoin.Round))
        }
        rotate(degrees = flap, pivot = Offset(75f, 56f)) {
            val rightWing = Path().apply {
                moveTo(77f, 51f)
                cubicTo(83.5f, 55f, 83f, 66f, 76f, 70f)
                close()
            }
            drawPath(rightWing, color = palette.primary)
            drawPath(rightWing, color = palette.onPrimaryContainer, style = Stroke(width = 2.6f, join = StrokeJoin.Round))
        }

        // Owl silhouette with ear tufts
        val bodyPath = Path().apply {
            moveTo(31f, 32f)
            lineTo(42f, 38f)
            cubicTo(45.5f, 36.5f, 49.6f, 35.8f, 54f, 35.8f)
            cubicTo(58.4f, 35.8f, 62.5f, 36.5f, 66f, 38f)
            lineTo(77f, 32f)
            lineTo(75f, 47f)
            cubicTo(77.5f, 51f, 78.5f, 55.5f, 78.5f, 60f)
            cubicTo(78.5f, 71f, 67.5f, 76.5f, 54f, 76.5f)
            cubicTo(40.5f, 76.5f, 29.5f, 71f, 29.5f, 60f)
            cubicTo(29.5f, 55.5f, 30.5f, 51f, 33f, 47f)
            close()
        }
        drawPath(bodyPath, color = palette.primary)
        drawPath(
            bodyPath,
            color = palette.onPrimaryContainer,
            style = Stroke(width = 3.0f, join = StrokeJoin.Round)
        )

        // Chest belly patch
        val bellyPatch = Path().apply {
            moveTo(43f, 65f)
            cubicTo(47f, 62f, 61f, 62f, 65f, 65f)
            cubicTo(65f, 72.5f, 60f, 75.5f, 54f, 75.5f)
            cubicTo(48f, 75.5f, 43f, 72.5f, 43f, 65f)
            close()
        }
        drawPath(bellyPatch, color = palette.primaryContainer)

        // Facial discs
        listOf(43f, 65f).forEach { ex ->
            drawCircle(color = palette.primaryContainer, radius = 9f, center = Offset(ex, 52f))
            drawCircle(
                color = palette.onPrimaryContainer,
                radius = 9f,
                center = Offset(ex, 52f),
                style = Stroke(width = 2.6f)
            )
        }

        // Cheek blush
        drawCheekBlush(Offset(37f, 59f), Offset(71f, 59f), 3.0f, palette, state)

        // Eyes
        drawIconEyes(
            leftCenter = Offset(43f, 52f),
            rightCenter = Offset(65f, 52f),
            radius = 4.0f,
            palette = palette,
            state = state
        )

        // Shaded beak
        val beak = Path().apply {
            moveTo(49f, 58f)
            lineTo(59f, 58f)
            lineTo(54f, 66f)
            close()
        }
        drawPath(beak, color = palette.tertiary)
        drawPath(
            beak,
            color = palette.onPrimaryContainer,
            style = Stroke(width = 2.4f, join = StrokeJoin.Round)
        )
    }
}

private fun DrawScope.drawKittyIcon(
    palette: CompanionPalette,
    state: CompanionVisualState
) {
    // Articulated curving tail
    rotate(degrees = state.tailWag * 6.5f, pivot = Offset(72f, 70f)) {
        val tailPath = Path().apply {
            moveTo(71f, 70f)
            cubicTo(81f, 69f, 84f, 58f, 79f, 52f)
        }
        drawPath(
            tailPath,
            color = palette.primary,
            style = Stroke(width = 5.2f, cap = StrokeCap.Round)
        )
    }

    rotate(degrees = state.sway * 2.2f, pivot = Offset(54f, 54f)) {
        // Cat head with pointed ears
        val headPath = Path().apply {
            moveTo(31f, 49f)
            lineTo(31f, 30f)
            cubicTo(31f, 28f, 33.4f, 27f, 34.9f, 28.4f)
            lineTo(45f, 38f)
            cubicTo(47.8f, 37.2f, 50.8f, 36.8f, 54f, 36.8f)
            cubicTo(57.2f, 36.8f, 60.2f, 37.2f, 63f, 38f)
            lineTo(73.1f, 28.4f)
            cubicTo(74.6f, 27f, 77f, 28f, 77f, 30f)
            lineTo(77f, 49f)
            cubicTo(79f, 52.5f, 80f, 56.4f, 80f, 60f)
            cubicTo(80f, 70.8f, 68.4f, 76.5f, 54f, 76.5f)
            cubicTo(39.6f, 76.5f, 28f, 70.8f, 28f, 60f)
            cubicTo(28f, 56.4f, 29f, 52.5f, 31f, 49f)
            close()
        }
        drawPath(headPath, color = palette.primary)

        // Inner ears
        val leftInner = Path().apply {
            moveTo(35f, 34f)
            lineTo(41.5f, 40f)
            lineTo(35f, 43f)
            close()
        }
        val rightInner = Path().apply {
            moveTo(73f, 34f)
            lineTo(66.5f, 40f)
            lineTo(73f, 43f)
            close()
        }
        drawPath(leftInner, color = palette.secondary)
        drawPath(rightInner, color = palette.secondary)

        // Cheek blush
        drawCheekBlush(Offset(37.5f, 60.5f), Offset(70.5f, 60.5f), 3.5f, palette, state)

        // Whiskers
        drawWhiskers(
            leftX = 34f,
            rightX = 74f,
            y = 61f,
            color = palette.onPrimaryContainer.copy(alpha = 0.45f)
        )

        // Eyes
        drawIconEyes(
            leftCenter = Offset(44f, 55f),
            rightCenter = Offset(64f, 55f),
            radius = 3.2f,
            palette = palette,
            state = state
        )

        // Tiny triangle nose
        val nose = Path().apply {
            moveTo(51.2f, 60.5f)
            lineTo(56.8f, 60.5f)
            lineTo(54f, 64f)
            close()
        }
        drawPath(nose, color = palette.tertiary)

        // Mouth (surprised O, grumpy frown, or cat smile)
        when {
            state.isSurprised -> {
                drawCircle(
                    color = palette.onPrimaryContainer,
                    radius = 2.0f,
                    center = Offset(54f, 68f),
                    style = Stroke(width = 1.9f)
                )
            }
            state.isAngry -> {
                val frown = Path().apply {
                    moveTo(49.5f, 69.5f)
                    cubicTo(51.5f, 66.5f, 56.5f, 66.5f, 58.5f, 69.5f)
                }
                drawPath(frown, color = palette.onPrimaryContainer, style = Stroke(width = 2.1f, cap = StrokeCap.Round))
            }
            else -> {
                val smile = Path().apply {
                    moveTo(49.5f, 66.2f)
                    cubicTo(51.2f, 68f, 53f, 67.5f, 54f, 65.2f)
                    cubicTo(55f, 67.5f, 56.8f, 68f, 58.5f, 66.2f)
                }
                drawPath(
                    smile,
                    color = palette.onPrimaryContainer,
                    style = Stroke(width = 2.1f, cap = StrokeCap.Round)
                )
            }
        }
    }
}

private fun DrawScope.drawBearIcon(
    palette: CompanionPalette,
    state: CompanionVisualState
) {
    rotate(degrees = state.sway * 1.8f, pivot = Offset(54f, 54f)) {
        // Rounded bear ears with gentle bob
        val earBob = state.tailWag * 1.0f
        listOf(-1f to 36f, 1f to 72f).forEach { (dir, ex) ->
            val center = Offset(ex, 36.5f + dir * earBob)
            drawCircle(color = palette.primary, radius = 8.5f, center = center)
            drawCircle(color = palette.secondary, radius = 4.3f, center = center)
        }

        // Rounded bear head
        val headPath = Path().apply {
            moveTo(54f, 33.5f)
            cubicTo(68f, 33.5f, 78f, 43f, 78f, 55f)
            cubicTo(78f, 67.5f, 67.5f, 75f, 54f, 75f)
            cubicTo(40.5f, 75f, 30f, 67.5f, 30f, 55f)
            cubicTo(30f, 43f, 40f, 33.5f, 54f, 33.5f)
            close()
        }
        drawPath(headPath, color = palette.primary)

        // Cute paws / chest patch
        drawCircle(color = palette.primaryContainer, radius = 5.2f, center = Offset(39f, 74f))
        drawCircle(color = palette.primaryContainer, radius = 5.2f, center = Offset(69f, 74f))

        // Snout
        val snoutPath = Path().apply {
            moveTo(54f, 55.5f)
            cubicTo(61f, 55.5f, 65.5f, 59.3f, 65.5f, 64f)
            cubicTo(65.5f, 68.5f, 60.5f, 71.7f, 54f, 71.7f)
            cubicTo(47.5f, 71.7f, 42.5f, 68.5f, 42.5f, 64f)
            cubicTo(42.5f, 59.3f, 47f, 55.5f, 54f, 55.5f)
            close()
        }
        drawPath(snoutPath, color = palette.primaryContainer)

        // Cheek blush
        drawCheekBlush(Offset(37.5f, 58.5f), Offset(70.5f, 58.5f), 3.4f, palette, state)

        // Eyes
        drawIconEyes(
            leftCenter = Offset(44f, 51.5f),
            rightCenter = Offset(64f, 51.5f),
            radius = 3.0f,
            palette = palette,
            state = state
        )

        // Rounded nose + highlight
        val nosePath = Path().apply {
            moveTo(54f, 58f)
            cubicTo(57.2f, 58f, 59f, 59.7f, 59f, 61.5f)
            cubicTo(59f, 63.3f, 56.8f, 65f, 54f, 65f)
            cubicTo(51.2f, 65f, 49f, 63.3f, 49f, 61.5f)
            cubicTo(49f, 59.7f, 50.8f, 58f, 54f, 58f)
            close()
        }
        drawPath(nosePath, color = palette.onPrimaryContainer)
        drawCircle(
            color = palette.primaryContainer.copy(alpha = 0.55f),
            radius = 1.0f,
            center = Offset(52.3f, 59.8f)
        )
    }
}

private fun DrawScope.drawPenguinIcon(
    palette: CompanionPalette,
    state: CompanionVisualState
) {
    rotate(degrees = state.sway * 2.5f, pivot = Offset(54f, 74f)) {
        // Articulated flippers
        val flap = state.tailWag * 4.5f
        rotate(degrees = -flap, pivot = Offset(34f, 53f)) {
            val leftFlipper = Path().apply {
                moveTo(34f, 49f)
                cubicTo(26f, 54f, 26f, 64f, 33f, 67f)
                close()
            }
            drawPath(leftFlipper, color = palette.primary)
            drawPath(leftFlipper, color = palette.onPrimaryContainer, style = Stroke(width = 2.6f, join = StrokeJoin.Round))
        }
        rotate(degrees = flap, pivot = Offset(74f, 53f)) {
            val rightFlipper = Path().apply {
                moveTo(74f, 49f)
                cubicTo(82f, 54f, 82f, 64f, 75f, 67f)
                close()
            }
            drawPath(rightFlipper, color = palette.primary)
            drawPath(rightFlipper, color = palette.onPrimaryContainer, style = Stroke(width = 2.6f, join = StrokeJoin.Round))
        }

        // Penguin body with bold outline
        val bodyPath = Path().apply {
            moveTo(34f, 52f)
            cubicTo(34f, 35f, 42f, 27f, 54f, 27f)
            cubicTo(66f, 27f, 74f, 35f, 74f, 52f)
            cubicTo(74f, 67f, 67f, 76f, 54f, 76f)
            cubicTo(41f, 76f, 34f, 67f, 34f, 52f)
            close()
        }
        drawPath(bodyPath, color = palette.primary)
        drawPath(
            bodyPath,
            color = palette.onPrimaryContainer,
            style = Stroke(width = 3.0f, join = StrokeJoin.Round)
        )

        // Belly & face mask
        val bellyPath = Path().apply {
            moveTo(41f, 54f)
            cubicTo(41f, 43f, 45f, 37f, 54f, 41f)
            cubicTo(63f, 37f, 67f, 43f, 67f, 54f)
            cubicTo(67f, 66f, 62f, 73f, 54f, 73f)
            cubicTo(46f, 73f, 41f, 66f, 41f, 54f)
            close()
        }
        drawPath(bellyPath, color = palette.primaryContainer)
        drawPath(
            bellyPath,
            color = palette.onPrimaryContainer,
            style = Stroke(width = 2.4f)
        )

        // Rosy cheeks
        drawCheekBlush(Offset(43f, 51.5f), Offset(65f, 51.5f), 3.2f, palette, state)

        // Eyes
        drawIconEyes(
            leftCenter = Offset(45f, 46f),
            rightCenter = Offset(63f, 46f),
            radius = 2.9f,
            palette = palette,
            state = state
        )

        // Beak
        val beakPath = Path().apply {
            moveTo(49f, 49f)
            lineTo(59f, 49f)
            lineTo(54f, 56f)
            close()
        }
        drawPath(beakPath, color = palette.tertiary)
        drawPath(
            beakPath,
            color = palette.onPrimaryContainer,
            style = Stroke(width = 2.4f, join = StrokeJoin.Round)
        )

        // Feet
        val leftFoot = Path().apply {
            moveTo(42f, 75f)
            cubicTo(39f, 75f, 37f, 77f, 40f, 79f)
            lineTo(48f, 79f)
            cubicTo(50f, 77f, 47f, 75f, 42f, 75f)
            close()
        }
        val rightFoot = Path().apply {
            moveTo(66f, 75f)
            cubicTo(61f, 75f, 58f, 77f, 60f, 79f)
            lineTo(68f, 79f)
            cubicTo(71f, 77f, 69f, 75f, 66f, 75f)
            close()
        }
        listOf(leftFoot, rightFoot).forEach { foot ->
            drawPath(foot, color = palette.tertiary)
            drawPath(
                foot,
                color = palette.onPrimaryContainer,
                style = Stroke(width = 2.3f)
            )
        }
    }
}

private fun DrawScope.drawCheekBlush(
    leftCenter: Offset,
    rightCenter: Offset,
    radius: Float,
    palette: CompanionPalette,
    state: CompanionVisualState
) {
    val blushColor = when {
        state.isAngry -> palette.error.copy(alpha = 0.42f)
        state.isPetting || state.isHappy -> palette.tertiary.copy(alpha = 0.42f)
        else -> palette.secondary.copy(alpha = 0.34f)
    }
    drawCircle(color = blushColor, radius = radius, center = leftCenter)
    drawCircle(color = blushColor, radius = radius, center = rightCenter)
}

private fun DrawScope.drawWhiskers(
    leftX: Float,
    rightX: Float,
    y: Float,
    color: Color
) {
    drawLine(color, Offset(leftX, y - 1.5f), Offset(leftX - 7.5f, y - 3.0f), strokeWidth = 1.4f, cap = StrokeCap.Round)
    drawLine(color, Offset(leftX, y + 1.5f), Offset(leftX - 7.5f, y + 2.5f), strokeWidth = 1.4f, cap = StrokeCap.Round)
    drawLine(color, Offset(rightX, y - 1.5f), Offset(rightX + 7.5f, y - 3.0f), strokeWidth = 1.4f, cap = StrokeCap.Round)
    drawLine(color, Offset(rightX, y + 1.5f), Offset(rightX + 7.5f, y + 2.5f), strokeWidth = 1.4f, cap = StrokeCap.Round)
}

private fun DrawScope.drawIconEyes(
    leftCenter: Offset,
    rightCenter: Offset,
    radius: Float,
    palette: CompanionPalette,
    state: CompanionVisualState
) {
    val eyeColor = palette.onPrimaryContainer
    val highlightColor = palette.primaryContainer
    listOfIndexed(leftCenter, rightCenter) { index, center ->
        when {
            state.isAngry -> {
                // Squinted/glaring eye + furrowed angled eyebrow
                drawLine(
                    color = eyeColor,
                    start = Offset(center.x - radius * 0.9f, center.y + 0.5f),
                    end = Offset(center.x + radius * 0.9f, center.y + 0.5f),
                    strokeWidth = radius * 0.65f,
                    cap = StrokeCap.Round
                )
                val browStartY = if (index == 0) center.y - radius * 1.4f else center.y - radius * 0.7f
                val browEndY = if (index == 0) center.y - radius * 0.7f else center.y - radius * 1.4f
                drawLine(
                    color = eyeColor,
                    start = Offset(center.x - radius * 1.1f, browStartY),
                    end = Offset(center.x + radius * 1.1f, browEndY),
                    strokeWidth = radius * 0.55f,
                    cap = StrokeCap.Round
                )
            }
            state.isSurprised -> {
                // Wide surprised eye with centered pupil + specular dot
                drawCircle(color = highlightColor, radius = radius * 1.2f, center = center)
                drawCircle(color = eyeColor, radius = radius * 1.2f, center = center, style = Stroke(width = 1.6f))
                drawCircle(color = eyeColor, radius = radius * 0.55f, center = center)
                drawCircle(color = highlightColor, radius = radius * 0.24f, center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f))
            }
            state.isHappy || state.isPetting -> {
                // Curved happy ^ ^ eyes
                drawArc(
                    color = eyeColor,
                    startAngle = 195f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius * 1.15f, center.y - radius * 0.7f),
                    size = Size(radius * 2.3f, radius * 1.6f),
                    style = Stroke(width = radius * 0.62f, cap = StrokeCap.Round)
                )
            }
            state.isBlinking -> {
                drawLine(
                    color = eyeColor,
                    start = Offset(center.x - radius, center.y),
                    end = Offset(center.x + radius, center.y),
                    strokeWidth = radius * 0.55f,
                    cap = StrokeCap.Round
                )
            }
            else -> {
                // Expressive eye with pupil & specular highlight
                drawCircle(color = eyeColor, radius = radius, center = center)
                drawCircle(
                    color = highlightColor,
                    radius = radius * 0.34f,
                    center = Offset(center.x - radius * 0.3f, center.y - radius * 0.3f)
                )
            }
        }
    }
}

private inline fun listOfIndexed(
    first: Offset,
    second: Offset,
    block: (Int, Offset) -> Unit
) {
    block(0, first)
    block(1, second)
}

private fun DrawScope.drawAngerVeinMark(color: Color) {
    val cx = 77f
    val cy = 28f
    val s = 3.2f
    val stroke = Stroke(width = 1.7f, cap = StrokeCap.Round)
    val paths = listOf(
        Path().apply {
            moveTo(cx - s, cy - s * 0.4f)
            cubicTo(cx - s * 0.2f, cy - s * 0.2f, cx - s * 0.2f, cy - s * 0.2f, cx - s * 0.4f, cy - s)
        },
        Path().apply {
            moveTo(cx + s, cy - s * 0.4f)
            cubicTo(cx + s * 0.2f, cy - s * 0.2f, cx + s * 0.2f, cy - s * 0.2f, cx + s * 0.4f, cy - s)
        },
        Path().apply {
            moveTo(cx - s, cy + s * 0.4f)
            cubicTo(cx - s * 0.2f, cy + s * 0.2f, cx - s * 0.2f, cy + s * 0.2f, cx - s * 0.4f, cy + s)
        },
        Path().apply {
            moveTo(cx + s, cy + s * 0.4f)
            cubicTo(cx + s * 0.2f, cy + s * 0.2f, cx + s * 0.2f, cy + s * 0.2f, cx + s * 0.4f, cy + s)
        }
    )
    paths.forEach { drawPath(it, color = color, style = stroke) }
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
