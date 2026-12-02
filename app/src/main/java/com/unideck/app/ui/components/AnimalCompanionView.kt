package com.unideck.app.ui.components

import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.gestures.awaitEachGesture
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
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

enum class AnimalCompanionSpecies(
    val key: String,
    val label: String,
    val propLabel: String
) {
    RABBIT("rabbit", "Rabbit", "Carrot"),
    BEE("bee", "Bee", "Honey Pot"),
    PENGUIN("penguin", "Penguin", "Scarf & Fish"),
    CAT("cat", "Cat", "Yarn Ball");

    companion object {
        val validKeys: Set<String> = entries.mapTo(HashSet()) { it.key }

        fun fromKey(raw: String?): AnimalCompanionSpecies {
            val normalized = raw?.trim()?.lowercase()
            return entries.firstOrNull { it.key == normalized } ?: RABBIT
        }
    }
}

enum class CompanionMood {
    IDLE,
    HAPPY,
    PETTED,
    ANGRY,
    PEEKING,
    DRAGGING
}

private data class CompanionPalette(
    val primary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val secondaryContainer: Color,
    val tertiary: Color,
    val tertiaryContainer: Color,
    val surfaceContainerHigh: Color,
    val outlineVariant: Color,
    val error: Color,
    val isDark: Boolean,
    val isAmoled: Boolean
)

private data class CompanionVisualState(
    val bob: Float,
    val sway: Float,
    val accentMotion: Float,
    val isBlinking: Boolean,
    val isHappy: Boolean,
    val isPetting: Boolean,
    val isAngry: Boolean,
    val isSurprised: Boolean
)

/**
 * Classic UniDeck Animal Companions (Rabbit, Bee, Penguin, Cat) drawn in Compose Canvas
 * with per-animal themed Material You backdrops, unique animated signature props,
 * dead-center proportional geometry, visibility-gated idle life, and interactive physics
 * (tap bounce & burst, finger-glide petting, rapid-poke anger + screen-left dash/peek,
 * and hold-and-drag with bouncy spring return).
 */
@Composable
fun AnimalCompanionView(
    species: String,
    modifier: Modifier = Modifier,
    interactive: Boolean = true,
    showBackdrop: Boolean = true,
    hapticsEnabled: Boolean = true,
    onTap: () -> Unit = {},
    onMoodChange: (CompanionMood) -> Unit = {}
) {
    val resolvedSpecies = remember(species) { AnimalCompanionSpecies.fromKey(species) }
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f
    val isAmoled = isDark && cs.background == Color.Black
    val palette = CompanionPalette(
        primary = cs.primary,
        primaryContainer = cs.primaryContainer,
        onPrimaryContainer = cs.onPrimaryContainer,
        secondary = cs.secondary,
        secondaryContainer = cs.secondaryContainer,
        tertiary = cs.tertiary,
        tertiaryContainer = cs.tertiaryContainer,
        surfaceContainerHigh = cs.surfaceContainerHigh,
        outlineVariant = cs.outlineVariant,
        error = cs.error,
        isDark = isDark,
        isAmoled = isAmoled
    )

    val shouldAnimate = rememberShouldAnimateInTab()
    val view = LocalView.current
    val globalHapticsEnabled = LocalHapticsEnabled.current
    val haptics = remember(view, hapticsEnabled, globalHapticsEnabled) {
        UniDeckHaptics(view, enabled = hapticsEnabled && globalHapticsEnabled)
    }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    // Dynamic bounds in root window so left-edge dash & peek never rely on hardcoded screen sizes
    val fallbackHalfSpanPx = with(density) { 210.dp.toPx() }
    val fallbackSizePx = with(density) { 136.dp.toPx() }
    var centerXInRootPx by remember { mutableFloatStateOf(fallbackHalfSpanPx) }
    var measuredWidthPx by remember { mutableFloatStateOf(fallbackSizePx) }

    // Interactive mood & physics states
    var tapPulse by remember { mutableIntStateOf(0) }
    var isBouncing by remember { mutableStateOf(false) }
    var isHappy by remember { mutableStateOf(false) }
    var isPetting by remember { mutableStateOf(false) }
    var petTiltTarget by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var isLandingSquish by remember { mutableStateOf(false) }

    // Rapid-poke anger & screen-left dash/peek states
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

    // Broadcast live mood to host (e.g., EmptyScheduleState for playful moral-support copy)
    val currentMood = when {
        isPeeking -> CompanionMood.PEEKING
        isDragging -> CompanionMood.DRAGGING
        isAngry || isHidingLeft -> CompanionMood.ANGRY
        isPetting -> CompanionMood.PETTED
        isHappy -> CompanionMood.HAPPY
        else -> CompanionMood.IDLE
    }
    LaunchedEffect(currentMood) {
        if (interactive) {
            onMoodChange(currentMood)
        }
    }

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
            delay(175L)
            isBouncing = false
            delay(520L)
            isHappy = false
        }
    }

    // One-shot ~600ms sparkle/heart burst on tap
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

    // Gentle floating hearts while petting
    LaunchedEffect(isPetting, shouldAnimate) {
        if (!shouldAnimate || !isPetting || !interactive) return@LaunchedEffect
        while (isPetting) {
            burstProgress.snapTo(0f)
            burstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 580, easing = FastOutSlowInEasing)
            )
            burstProgress.snapTo(0f)
            delay(150L)
        }
    }

    // Snappy angry shake
    LaunchedEffect(angryPulse, shouldAnimate) {
        if (!shouldAnimate || !isAngry || !interactive) {
            angryShakeX.snapTo(0f)
            return@LaunchedEffect
        }
        val amp = with(density) { 7.5.dp.toPx() }
        listOf(-amp, amp, -amp * 0.72f, amp * 0.72f, -amp * 0.35f, 0f).forEach { target ->
            angryShakeX.animateTo(
                targetValue = target,
                animationSpec = tween(durationMillis = 46, easing = LinearEasing)
            )
        }
    }

    // Auto-calm cooldown when angry (if not hiding off-screen)
    LaunchedEffect(isAngry, angryPulse, isHidingLeft) {
        if (isAngry && !isHidingLeft) {
            delay(3600L)
            isAngry = false
            rapidTapCount = 0
            angryPokeCount = 0
        }
    }

    // Screen-left huff dash -> grumpy peek from left edge -> bouncy hop back to center
    LaunchedEffect(isHidingLeft, coaxReturnPulse) {
        if (!isHidingLeft) return@LaunchedEffect
        val offScreenLeft = -(centerXInRootPx + measuredWidthPx * 0.85f)
        val peekLeft = -(centerXInRootPx - measuredWidthPx * 0.24f)

        if (!isPeeking) {
            dashOffsetX.animateTo(
                targetValue = offScreenLeft,
                animationSpec = tween(durationMillis = 270, easing = FastOutSlowInEasing)
            )
            delay(360L)
            isPeeking = true
            dashOffsetX.animateTo(
                targetValue = peekLeft,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            delay(2500L)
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

    // Periodic natural eye blinking (strictly visibility-gated)
    var isBlinking by remember { mutableStateOf(false) }
    LaunchedEffect(shouldAnimate) {
        if (!shouldAnimate) {
            isBlinking = false
            return@LaunchedEffect
        }
        while (true) {
            delay(3050L)
            isBlinking = true
            delay(130L)
            isBlinking = false
        }
    }

    // Idle breathing / sway / ear-wing-tail-prop micro-motion (strictly visibility-gated)
    val idleBob: Float
    val idleSway: Float
    val idleAccentMotion: Float
    if (shouldAnimate) {
        val transition = rememberInfiniteTransition(label = "classic_companion_idle")
        val bob by transition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1950, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "companion_bob"
        )
        val sway by transition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "companion_sway"
        )
        val accentMotion by transition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1150, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "companion_accent_motion"
        )
        idleBob = bob
        idleSway = sway
        idleAccentMotion = accentMotion
    } else {
        idleBob = 0f
        idleSway = 0f
        idleAccentMotion = 0f
    }

    val bounceScale by animateFloatAsState(
        targetValue = when {
            isDragging -> 1.08f
            isBouncing -> 1.15f
            isLandingSquish -> 0.91f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "companion_bounce_scale"
    )

    val petTilt by animateFloatAsState(
        targetValue = when {
            isPeeking -> 16f
            isPetting -> petTiltTarget
            else -> 0f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "companion_tilt"
    )

    val handleTap: () -> Unit = {
        if (isPeeking) {
            haptics.confirm()
            coaxReturnPulse++
        } else if (!isHidingLeft) {
            val now = System.currentTimeMillis()
            if (now - lastTapTimeMs <= 1300L) {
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
        .onGloballyPositioned { coords ->
            if (!isHidingLeft && !isDragging) {
                val bounds = coords.boundsInRoot()
                if (bounds.width > 0f) {
                    measuredWidthPx = bounds.width
                    centerXInRootPx = bounds.center.x.coerceAtLeast(bounds.width * 0.5f)
                }
            }
        }
        .semantics {
            contentDescription = "${resolvedSpecies.label} companion with ${resolvedSpecies.propLabel}"
            if (interactive) {
                role = Role.Button
            }
        }
        .graphicsLayer {
            translationX = dragOffset.value.x + dashOffsetX.value + angryShakeX.value
            translationY = dragOffset.value.y
            rotationZ = when {
                isDragging -> (dragOffset.value.x * 0.045f).coerceIn(-14f, 14f)
                isPeeking || isPetting -> petTilt
                else -> 0f
            }
        }

    val finalModifier = if (interactive) {
        baseModifier.pointerInput(resolvedSpecies, hapticsEnabled, globalHapticsEnabled) {
            val grabHoldMs = 280L
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val downPos = down.position
                var movedPastSlop = false
                var releasedBeforeGrab = false

                val grabTimedOut = withTimeoutOrNull(grabHoldMs) {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                        if (change == null || !change.pressed) {
                            releasedBeforeGrab = true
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

                if (releasedBeforeGrab) {
                    handleTap()
                } else if (movedPastSlop) {
                    // Immediate glide-over = Happy Petting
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
                } else if (grabTimedOut) {
                    // Brief hold + drag = Grab & Drag with bouncy spring return
                    isDragging = true
                    isAngry = false
                    rapidTapCount = 0
                    angryPokeCount = 0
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
                        delay(115L)
                        isLandingSquish = false
                    }
                }
            }
        }
    } else {
        baseModifier
    }

    val visualState = CompanionVisualState(
        bob = idleBob,
        sway = idleSway,
        accentMotion = idleAccentMotion,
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
            // Unified 100x100 virtual canvas strictly relative to center so every animal,
            // ear, wing, signature prop, and themed backdrop sits dead-center & unclipped.
            val unit = minDim / 100f
            val bobOffsetUnits = idleBob * 1.45f - (bounceScale - 1f) * 7.5f
            val breathScale = 1f + idleBob * 0.014f
            val squishX = when {
                isPetting -> 1.06f
                isLandingSquish -> 1.09f
                else -> 1f
            }
            val squishY = when {
                isPetting -> 0.94f
                isLandingSquish -> 0.90f
                else -> 1f
            }

            translate(
                left = center.x - 50f * unit,
                top = center.y - 50f * unit
            ) {
                scale(
                    scaleX = unit,
                    scaleY = unit,
                    pivot = Offset.Zero
                ) {
                    // 1. Per-animal cohesive themed backdrop (adapts to Material You / Light / Dark / AMOLED)
                    if (showBackdrop) {
                        drawSpeciesBackdrop(
                            species = resolvedSpecies,
                            palette = palette,
                            state = visualState
                        )
                    }

                    // 2. Soft grounded shadow beneath the buddy
                    val shadowScale = (1f - ((bounceScale - 1f).coerceAtLeast(0f) * 0.8f)).coerceIn(0.68f, 1.08f)
                    val shadowAlpha = if (isDragging) 0.08f else if (palette.isDark) 0.28f else 0.14f
                    drawOval(
                        color = Color.Black.copy(alpha = shadowAlpha),
                        topLeft = Offset(50f - 22f * shadowScale, 79.5f),
                        size = Size(44f * shadowScale, 6.2f * shadowScale)
                    )

                    // 3. Animal + Unique Signature Prop with breathing, bounce & squish
                    translate(top = bobOffsetUnits) {
                        scale(
                            scaleX = bounceScale * breathScale * squishX,
                            scaleY = bounceScale * (2f - breathScale) * squishY,
                            pivot = Offset(50f, 56f)
                        ) {
                            when (resolvedSpecies) {
                                AnimalCompanionSpecies.RABBIT -> drawClassicRabbit(palette, visualState)
                                AnimalCompanionSpecies.BEE -> drawClassicBee(palette, visualState)
                                AnimalCompanionSpecies.PENGUIN -> drawClassicPenguin(palette, visualState)
                                AnimalCompanionSpecies.CAT -> drawClassicCat(palette, visualState)
                            }
                            if (visualState.isAngry) {
                                drawAngerVeinMark(palette.error)
                            }
                        }
                    }
                }
            }

            // 4. One-shot tap/petting heart & sparkle burst radiating from center
            if (interactive && burstProgress.value > 0f && burstProgress.value < 1f) {
                drawTapBurst(
                    cx = center.x,
                    cy = center.y,
                    maxRadius = minDim * 0.48f,
                    progress = burstProgress.value,
                    palette = palette
                )
            }
        }
    }
}

/**
 * Draws a distinct, harmonious circular stage backdrop per animal that blends signature
 * habitat hues with MaterialTheme.colorScheme so it looks crisp in Light, Dark, and AMOLED.
 */
private fun DrawScope.drawSpeciesBackdrop(
    species: AnimalCompanionSpecies,
    palette: CompanionPalette,
    state: CompanionVisualState
) {
    val stageCenter = Offset(50f, 50f)
    val stageRadius = 45f
    val circleClip = Path().apply {
        addOval(Rect(center = stageCenter, radius = stageRadius))
    }

    val (topTint, bottomTint, accentTint, borderTint) = when (species) {
        AnimalCompanionSpecies.RABBIT -> {
            // Warm sunlit meadow backdrop
            val meadow = if (palette.isDark) Color(0xFF284735) else Color(0xFFD7F2D9)
            val sky = if (palette.isDark) Color(0xFF263B3D) else Color(0xFFFFF4DC)
            Quadruple(
                lerp(palette.surfaceContainerHigh, sky, if (palette.isDark) 0.55f else 0.72f),
                lerp(palette.primaryContainer, meadow, if (palette.isDark) 0.50f else 0.65f),
                lerp(palette.tertiary, Color(0xFF66BB6A), 0.55f),
                lerp(palette.primary, Color(0xFF81C784), 0.40f)
            )
        }
        AnimalCompanionSpecies.BEE -> {
            // Golden sunlit honeycomb backdrop
            val honey = if (palette.isDark) Color(0xFF47371B) else Color(0xFFFFF0B8)
            val nectar = if (palette.isDark) Color(0xFF3A2C16) else Color(0xFFFFF8DF)
            Quadruple(
                lerp(palette.surfaceContainerHigh, nectar, if (palette.isDark) 0.58f else 0.78f),
                lerp(palette.tertiaryContainer, honey, if (palette.isDark) 0.55f else 0.70f),
                lerp(palette.tertiary, Color(0xFFFFCA28), 0.60f),
                lerp(palette.tertiary, Color(0xFFFFB300), 0.45f)
            )
        }
        AnimalCompanionSpecies.PENGUIN -> {
            // Crisp arctic frost backdrop
            val ice = if (palette.isDark) Color(0xFF1D3547) else Color(0xFFD4EEFF)
            val frost = if (palette.isDark) Color(0xFF243B4D) else Color(0xFFEDF8FF)
            Quadruple(
                lerp(palette.surfaceContainerHigh, frost, if (palette.isDark) 0.56f else 0.76f),
                lerp(palette.secondaryContainer, ice, if (palette.isDark) 0.52f else 0.68f),
                lerp(palette.secondary, Color(0xFF64B5F6), 0.55f),
                lerp(palette.secondary, Color(0xFF4FC3F7), 0.40f)
            )
        }
        AnimalCompanionSpecies.CAT -> {
            // Cozy twilight cushion & starlight backdrop
            val twilight = if (palette.isDark) Color(0xFF38284A) else Color(0xFFF3E2FA)
            val dusk = if (palette.isDark) Color(0xFF2B203B) else Color(0xFFFFECF4)
            Quadruple(
                lerp(palette.surfaceContainerHigh, dusk, if (palette.isDark) 0.55f else 0.74f),
                lerp(palette.primaryContainer, twilight, if (palette.isDark) 0.52f else 0.66f),
                lerp(palette.primary, Color(0xFFF48FB1), 0.52f),
                lerp(palette.primary, Color(0xFFCE93D8), 0.40f)
            )
        }
    }

    clipPath(circleClip) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(topTint, bottomTint),
                center = Offset(50f, 36f),
                radius = stageRadius * 1.18f
            ),
            radius = stageRadius,
            center = stageCenter
        )

        val motifAlpha = if (palette.isDark) 0.24f else 0.34f
        when (species) {
            AnimalCompanionSpecies.RABBIT -> {
                // Soft rolling meadow hill at base + sunlit clover dots
                drawOval(
                    color = accentTint.copy(alpha = motifAlpha),
                    topLeft = Offset(2f, 70f),
                    size = Size(96f, 36f)
                )
                drawTinySparkle(Offset(22f, 28f + state.bob * 1.0f), 2.8f, accentTint.copy(alpha = motifAlpha * 1.5f))
                drawCircle(
                    color = accentTint.copy(alpha = motifAlpha * 1.2f),
                    radius = 2.0f,
                    center = Offset(78f, 29f - state.bob * 0.8f)
                )
                drawCircle(
                    color = accentTint.copy(alpha = motifAlpha),
                    radius = 1.6f,
                    center = Offset(19f, 52f)
                )
            }
            AnimalCompanionSpecies.BEE -> {
                // Faint honeycomb hexagons + warm pollen dots
                val hexColor = accentTint.copy(alpha = motifAlpha * 1.1f)
                drawHexOutline(Offset(25f, 30f), 7.5f, hexColor)
                drawHexOutline(Offset(37f, 23f), 7.5f, hexColor)
                drawHexOutline(Offset(76f, 34f), 6.8f, hexColor)
                drawCircle(
                    color = accentTint.copy(alpha = motifAlpha * 1.6f),
                    radius = 2.1f,
                    center = Offset(22f, 64f + state.bob * 1.0f)
                )
                drawCircle(
                    color = accentTint.copy(alpha = motifAlpha * 1.3f),
                    radius = 1.6f,
                    center = Offset(79f, 22f - state.bob * 0.9f)
                )
            }
            AnimalCompanionSpecies.PENGUIN -> {
                // Gentle icy snowbank + crystalline frost glints
                val snowColor = if (palette.isDark) Color(0xFFB3E5FC).copy(alpha = 0.16f) else Color.White.copy(alpha = 0.65f)
                drawOval(
                    color = snowColor,
                    topLeft = Offset(0f, 72f),
                    size = Size(100f, 34f)
                )
                drawTinySparkle(Offset(24f, 29f + state.bob * 0.8f), 3.0f, accentTint.copy(alpha = motifAlpha * 1.7f))
                drawTinySparkle(Offset(77f, 31f - state.bob * 0.8f), 2.4f, accentTint.copy(alpha = motifAlpha * 1.5f))
                drawCircle(
                    color = snowColor,
                    radius = 2.0f,
                    center = Offset(18f, 50f)
                )
            }
            AnimalCompanionSpecies.CAT -> {
                // Soft plush cushion curve + tiny crescent moon & twinkling stars
                drawOval(
                    color = accentTint.copy(alpha = motifAlpha * 0.85f),
                    topLeft = Offset(4f, 72f),
                    size = Size(92f, 32f)
                )
                // Crescent moon top-left
                val moonColor = if (palette.isDark) Color(0xFFFFE082).copy(alpha = 0.55f) else accentTint.copy(alpha = 0.52f)
                drawArc(
                    color = moonColor,
                    startAngle = 35f,
                    sweepAngle = 210f,
                    useCenter = false,
                    topLeft = Offset(18f, 20f),
                    size = Size(10f, 10f),
                    style = Stroke(width = 2.4f, cap = StrokeCap.Round)
                )
                drawTinySparkle(Offset(78f, 27f + state.bob * 0.9f), 2.9f, moonColor)
                drawCircle(
                    color = moonColor,
                    radius = 1.5f,
                    center = Offset(70f, 19f)
                )
            }
        }
    }

    // Crisp adaptive halo ring (extra clarity in Pure AMOLED dark mode)
    drawCircle(
        color = borderTint.copy(alpha = if (palette.isAmoled) 0.52f else if (palette.isDark) 0.34f else 0.28f),
        radius = stageRadius,
        center = stageCenter,
        style = Stroke(width = if (palette.isAmoled) 2.2f else 1.6f)
    )
}

/**
 * 1. Classic Rabbit + Signature Carrot Prop
 */
private fun DrawScope.drawClassicRabbit(
    palette: CompanionPalette,
    state: CompanionVisualState
) {
    val furMain = if (palette.isDark) Color(0xFFF6F2EC) else Color(0xFFFFFBF7)
    val furShade = if (palette.isDark) Color(0xFFE3DBD2) else Color(0xFFF2E8DF)
    val earPink = lerp(Color(0xFFFFA8C5), palette.tertiary, 0.22f)
    val ink = Color(0xFF2B2228)
    val carrotOrange = Color(0xFFFF8A2B)
    val carrotLeaf = Color(0xFF4CAF50)

    // Fluffy cotton tail behind lower-left hip
    rotate(degrees = state.accentMotion * 5.5f, pivot = Offset(28f, 67f)) {
        drawCircle(color = furMain, radius = 6.2f, center = Offset(25.5f, 66.5f))
        drawCircle(color = ink, radius = 6.2f, center = Offset(25.5f, 66.5f), style = Stroke(width = 2.0f))
    }

    rotate(degrees = state.sway * 2.0f, pivot = Offset(48f, 58f)) {
        val earTwitch = state.accentMotion * 3.8f
        val angryEarDroop = if (state.isAngry) 10f else 0f

        // Left long ear
        rotate(degrees = -7f - earTwitch - angryEarDroop, pivot = Offset(40f, 36f)) {
            drawOval(color = furMain, topLeft = Offset(33.5f, 13.5f), size = Size(11.5f, 26f))
            drawOval(color = earPink, topLeft = Offset(36.3f, 17.5f), size = Size(5.8f, 18.5f))
            drawOval(color = ink, topLeft = Offset(33.5f, 13.5f), size = Size(11.5f, 26f), style = Stroke(width = 2.2f))
        }
        // Right long ear
        rotate(degrees = 7f + earTwitch + angryEarDroop, pivot = Offset(56f, 36f)) {
            drawOval(color = furMain, topLeft = Offset(51f, 13.5f), size = Size(11.5f, 26f))
            drawOval(color = earPink, topLeft = Offset(53.8f, 17.5f), size = Size(5.8f, 18.5f))
            drawOval(color = ink, topLeft = Offset(51f, 13.5f), size = Size(11.5f, 26f), style = Stroke(width = 2.2f))
        }

        // Plump sitting bunny body
        drawOval(color = furMain, topLeft = Offset(30.5f, 52f), size = Size(35f, 29f))
        drawOval(color = furShade, topLeft = Offset(37f, 58f), size = Size(22f, 20f))
        drawOval(color = ink, topLeft = Offset(30.5f, 52f), size = Size(35f, 29f), style = Stroke(width = 2.3f))

        // Rounded bunny head
        drawOval(color = furMain, topLeft = Offset(29f, 31f), size = Size(38f, 31f))
        drawOval(color = ink, topLeft = Offset(29f, 31f), size = Size(38f, 31f), style = Stroke(width = 2.3f))

        // Cute paws tucked in front
        drawOval(color = furMain, topLeft = Offset(36.5f, 64f), size = Size(9.5f, 7f))
        drawOval(color = ink, topLeft = Offset(36.5f, 64f), size = Size(9.5f, 7f), style = Stroke(width = 1.9f))
        drawOval(color = furMain, topLeft = Offset(50f, 64f), size = Size(9.5f, 7f))
        drawOval(color = ink, topLeft = Offset(50f, 64f), size = Size(9.5f, 7f), style = Stroke(width = 1.9f))

        // Rosy cheeks
        drawCheekBlush(Offset(35.8f, 50.5f), Offset(60.2f, 50.5f), 3.3f, earPink, palette.error, state)

        // Eyes
        drawCompanionEyes(
            leftCenter = Offset(40.5f, 45.5f),
            rightCenter = Offset(55.5f, 45.5f),
            radius = 2.9f,
            ink = ink,
            highlight = Color.White,
            state = state
        )

        // Pink triangle nose
        val nose = Path().apply {
            moveTo(45.6f, 49.4f)
            lineTo(50.4f, 49.4f)
            lineTo(48f, 52.3f)
            close()
        }
        drawPath(nose, color = earPink)
        drawPath(nose, color = ink, style = Stroke(width = 1.4f, join = StrokeJoin.Round))

        // Expressive bunny mouth
        drawCompanionMouth(centerX = 48f, y = 54.6f, ink = ink, state = state)
    }

    // Signature Prop: Crunchy Carrot with leafy green top (gently bobs beside the bunny)
    rotate(degrees = 20f + state.accentMotion * 4.5f, pivot = Offset(74f, 69f)) {
        // Leafy green crown
        val leaves = Path().apply {
            moveTo(74f, 58f)
            cubicTo(70f, 51.5f, 68f, 52f, 71.5f, 58.5f)
            moveTo(74f, 58f)
            cubicTo(74f, 50f, 77f, 50f, 75.5f, 58.2f)
            moveTo(74.8f, 58.5f)
            cubicTo(79.5f, 52.5f, 81.5f, 54.5f, 76.5f, 59.5f)
        }
        drawPath(leaves, color = carrotLeaf, style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))

        // Tapered carrot body
        val carrotBody = Path().apply {
            moveTo(69.2f, 59.5f)
            cubicTo(69.5f, 57.5f, 78.5f, 57.5f, 78.8f, 59.5f)
            lineTo(75.2f, 79.2f)
            cubicTo(74.6f, 81f, 73.4f, 81f, 72.8f, 79.2f)
            close()
        }
        drawPath(carrotBody, color = carrotOrange)
        drawPath(carrotBody, color = ink, style = Stroke(width = 2.0f, join = StrokeJoin.Round))
        // Carrot ridge detail lines
        drawLine(ink.copy(alpha = 0.55f), Offset(71.5f, 64f), Offset(75.2f, 64f), strokeWidth = 1.4f, cap = StrokeCap.Round)
        drawLine(ink.copy(alpha = 0.55f), Offset(73.2f, 69.5f), Offset(76.4f, 69.5f), strokeWidth = 1.4f, cap = StrokeCap.Round)
    }
}

/**
 * 2. Classic Bee + Signature Golden Honey Pot & Blossom Prop
 */
private fun DrawScope.drawClassicBee(
    palette: CompanionPalette,
    state: CompanionVisualState
) {
    val beeGold = Color(0xFFFFD43B)
    val beeShade = Color(0xFFF5B700)
    val wingTint = Color(0xFFE3F7FF)
    val ink = Color(0xFF231F20)
    val blush = Color(0xFFFF85A1)
    val potAmber = Color(0xFFD97736)
    val honeyGold = Color(0xFFFFB703)

    val hoverOffset = state.bob * 1.3f
    val wingFlap = state.accentMotion * (if (state.isHappy || state.isPetting || state.isAngry) 11f else 6.5f)

    translate(top = hoverOffset) {
        rotate(degrees = state.sway * 2.6f, pivot = Offset(46f, 52f)) {
            // Translucent fluttering wings
            rotate(degrees = -18f - wingFlap, pivot = Offset(44f, 39f)) {
                drawOval(color = wingTint.copy(alpha = 0.92f), topLeft = Offset(30f, 20f), size = Size(16f, 21f))
                drawOval(color = ink, topLeft = Offset(30f, 20f), size = Size(16f, 21f), style = Stroke(width = 2.2f))
            }
            rotate(degrees = 18f + wingFlap, pivot = Offset(53f, 39f)) {
                drawOval(color = wingTint.copy(alpha = 0.92f), topLeft = Offset(48f, 20f), size = Size(16f, 21f))
                drawOval(color = ink, topLeft = Offset(48f, 20f), size = Size(16f, 21f), style = Stroke(width = 2.2f))
            }

            // Bouncy curly antennae
            val antennaSway = state.sway * 2.0f
            val leftAnt = Path().apply {
                moveTo(39f, 37f)
                cubicTo(35f, 29f, 29f + antennaSway, 27f, 28f + antennaSway, 30f)
            }
            val rightAnt = Path().apply {
                moveTo(47f, 36f)
                cubicTo(45f, 28f, 41f + antennaSway, 25f, 39f + antennaSway, 28f)
            }
            drawPath(leftAnt, color = ink, style = Stroke(width = 2.0f, cap = StrokeCap.Round))
            drawPath(rightAnt, color = ink, style = Stroke(width = 2.0f, cap = StrokeCap.Round))
            drawCircle(color = ink, radius = 2.3f, center = Offset(28f + antennaSway, 30f))
            drawCircle(color = ink, radius = 2.3f, center = Offset(39f + antennaSway, 28f))

            // Cute tiny stinger on right-rear
            val stinger = Path().apply {
                moveTo(65.5f, 52.5f)
                lineTo(72.5f, 55.5f)
                lineTo(65.5f, 58.5f)
                close()
            }
            drawPath(stinger, color = ink)

            // Plump golden bee body clipped for clean dark stripes
            val bodyRect = Rect(left = 24f, top = 36f, right = 68f, bottom = 71f)
            val bodyClip = Path().apply { addOval(bodyRect) }
            clipPath(bodyClip) {
                drawOval(color = beeGold, topLeft = bodyRect.topLeft, size = bodyRect.size)
                // Soft lower shading
                drawOval(color = beeShade.copy(alpha = 0.45f), topLeft = Offset(24f, 58f), size = Size(44f, 16f))
                // Bold curved stripes
                drawRect(color = ink, topLeft = Offset(44.5f, 34f), size = Size(6.2f, 40f))
                drawRect(color = ink, topLeft = Offset(55.5f, 34f), size = Size(6.2f, 40f))
            }
            drawOval(color = ink, topLeft = bodyRect.topLeft, size = bodyRect.size, style = Stroke(width = 2.4f))

            // Rosy cheeks
            drawCheekBlush(Offset(29.8f, 57.5f), Offset(41.8f, 57.5f), 2.7f, blush, palette.error, state)

            // Cute face on the front-left of the bee
            drawCompanionEyes(
                leftCenter = Offset(31.5f, 51.5f),
                rightCenter = Offset(40.5f, 51.5f),
                radius = 2.6f,
                ink = ink,
                highlight = Color.White,
                state = state
            )
            drawCompanionMouth(centerX = 36f, y = 57.5f, ink = ink, state = state)
        }
    }

    // Signature Prop: Golden Honey Pot with dripping honey & tiny blossom (bottom-right)
    rotate(degrees = state.accentMotion * 2.8f, pivot = Offset(75f, 73f)) {
        // Rounded honey pot body
        drawOval(color = potAmber, topLeft = Offset(66f, 64f), size = Size(18.5f, 16.5f))
        drawOval(color = ink, topLeft = Offset(66f, 64f), size = Size(18.5f, 16.5f), style = Stroke(width = 2.0f))
        // Pot neck/rim
        drawRoundRect(
            color = potAmber,
            topLeft = Offset(68.2f, 60.5f),
            size = Size(14f, 4.8f),
            cornerRadius = CornerRadius(2.4f, 2.4f)
        )
        drawRoundRect(
            color = ink,
            topLeft = Offset(68.2f, 60.5f),
            size = Size(14f, 4.8f),
            cornerRadius = CornerRadius(2.4f, 2.4f),
            style = Stroke(width = 1.9f)
        )
        // Glossy golden honey drip over the rim
        val honeyDrip = Path().apply {
            moveTo(69f, 62.5f)
            lineTo(81.5f, 62.5f)
            lineTo(81.5f, 66.5f)
            cubicTo(80f, 66.5f, 79.5f, 71.5f, 77.8f, 71.5f)
            cubicTo(76f, 71.5f, 76f, 66.8f, 74.2f, 66.8f)
            cubicTo(72.5f, 66.8f, 72.2f, 69.5f, 70.6f, 69.5f)
            cubicTo(69.2f, 69.5f, 69f, 66.5f, 69f, 62.5f)
            close()
        }
        drawPath(honeyDrip, color = honeyGold)
        drawPath(honeyDrip, color = ink, style = Stroke(width = 1.5f, join = StrokeJoin.Round))

        // Tiny 5-petal daisy blossom tucked beside the honey pot
        val flowerCenter = Offset(64.5f, 77.5f)
        for (i in 0 until 5) {
            val angle = (i * 72f * PI / 180.0).toFloat()
            drawCircle(
                color = Color.White,
                radius = 2.3f,
                center = Offset(flowerCenter.x + cos(angle) * 2.8f, flowerCenter.y + sin(angle) * 2.8f)
            )
        }
        drawCircle(color = honeyGold, radius = 2.0f, center = flowerCenter)
    }
}

/**
 * 3. Classic Penguin + Signature Cozy Striped Scarf & Little Fish Prop
 */
private fun DrawScope.drawClassicPenguin(
    palette: CompanionPalette,
    state: CompanionVisualState
) {
    val coatColor = Color(0xFF2B3648)
    val bellyColor = Color(0xFFFDFEFE)
    val beakOrange = Color(0xFFFF9F1C)
    val blush = Color(0xFFFF8FA3)
    val ink = Color(0xFF151C26)
    val scarfMain = lerp(Color(0xFFE63946), palette.primary, 0.25f)
    val scarfStripe = Color(0xFFFFE066)
    val fishBody = lerp(Color(0xFF4CC9F0), palette.secondary, 0.25f)

    rotate(degrees = state.sway * 2.5f, pivot = Offset(48f, 76f)) {
        val flap = state.accentMotion * (if (state.isHappy || state.isPetting) 9f else 4.8f)

        // Left & right flippers
        rotate(degrees = -flap, pivot = Offset(30f, 54f)) {
            val leftFlipper = Path().apply {
                moveTo(31f, 49f)
                cubicTo(22.5f, 54f, 22.5f, 65f, 30f, 68f)
                close()
            }
            drawPath(leftFlipper, color = coatColor)
            drawPath(leftFlipper, color = ink, style = Stroke(width = 2.3f, join = StrokeJoin.Round))
        }
        rotate(degrees = flap, pivot = Offset(66f, 54f)) {
            val rightFlipper = Path().apply {
                moveTo(65f, 49f)
                cubicTo(73.5f, 54f, 73.5f, 65f, 66f, 68f)
                close()
            }
            drawPath(rightFlipper, color = coatColor)
            drawPath(rightFlipper, color = ink, style = Stroke(width = 2.3f, join = StrokeJoin.Round))
        }

        // Webbed orange feet
        val leftFoot = Path().apply {
            moveTo(37f, 76.5f)
            cubicTo(33.5f, 76.5f, 32f, 79f, 35.5f, 81f)
            lineTo(43.5f, 81f)
            cubicTo(45.5f, 79f, 42.5f, 76.5f, 37f, 76.5f)
            close()
        }
        val rightFoot = Path().apply {
            moveTo(59f, 76.5f)
            cubicTo(53.5f, 76.5f, 50.5f, 79f, 52.5f, 81f)
            lineTo(60.5f, 81f)
            cubicTo(64f, 79f, 62.5f, 76.5f, 59f, 76.5f)
            close()
        }
        listOf(leftFoot, rightFoot).forEach { foot ->
            drawPath(foot, color = beakOrange)
            drawPath(foot, color = ink, style = Stroke(width = 2.1f, join = StrokeJoin.Round))
        }

        // Plump penguin silhouette
        val bodyPath = Path().apply {
            moveTo(29f, 53f)
            cubicTo(29f, 34f, 37f, 25f, 48f, 25f)
            cubicTo(59f, 25f, 67f, 34f, 67f, 53f)
            cubicTo(67f, 69f, 60f, 78f, 48f, 78f)
            cubicTo(36f, 78f, 29f, 69f, 29f, 53f)
            close()
        }
        drawPath(bodyPath, color = coatColor)
        drawPath(bodyPath, color = ink, style = Stroke(width = 2.5f, join = StrokeJoin.Round))

        // White heart-arched face & belly
        val bellyPath = Path().apply {
            moveTo(35.5f, 55f)
            cubicTo(35.5f, 43f, 39.5f, 37f, 48f, 41f)
            cubicTo(56.5f, 37f, 60.5f, 43f, 60.5f, 55f)
            cubicTo(60.5f, 68f, 56f, 75f, 48f, 75f)
            cubicTo(40f, 75f, 35.5f, 68f, 35.5f, 55f)
            close()
        }
        drawPath(bellyPath, color = bellyColor)
        drawPath(bellyPath, color = ink, style = Stroke(width = 2.0f))

        // Signature Prop Part 1: Cozy Striped Scarf wrapped around neck + fluttering scarf tail
        rotate(degrees = -5f + state.sway * 5f, pivot = Offset(34f, 57f)) {
            val tailPath = Path().apply {
                moveTo(32.5f, 56f)
                lineTo(27.5f, 69.5f)
                lineTo(35.2f, 70.5f)
                lineTo(38.5f, 57f)
                close()
            }
            drawPath(tailPath, color = scarfMain)
            drawLine(scarfStripe, Offset(30.3f, 63f), Offset(36.3f, 63.8f), strokeWidth = 2.3f)
            drawPath(tailPath, color = ink, style = Stroke(width = 1.9f, join = StrokeJoin.Round))
        }
        drawRoundRect(
            color = scarfMain,
            topLeft = Offset(31.5f, 53.5f),
            size = Size(33f, 6.2f),
            cornerRadius = CornerRadius(3.1f, 3.1f)
        )
        // Scarf stripe accents
        drawLine(scarfStripe, Offset(40f, 54.4f), Offset(40f, 58.8f), strokeWidth = 2.2f)
        drawLine(scarfStripe, Offset(50f, 54.4f), Offset(50f, 58.8f), strokeWidth = 2.2f)
        drawLine(scarfStripe, Offset(58f, 54.4f), Offset(58f, 58.8f), strokeWidth = 2.2f)
        drawRoundRect(
            color = ink,
            topLeft = Offset(31.5f, 53.5f),
            size = Size(33f, 6.2f),
            cornerRadius = CornerRadius(3.1f, 3.1f),
            style = Stroke(width = 1.9f)
        )

        // Rosy cheeks
        drawCheekBlush(Offset(38f, 49.5f), Offset(58f, 49.5f), 2.9f, blush, palette.error, state)

        // Eyes
        drawCompanionEyes(
            leftCenter = Offset(40f, 44.5f),
            rightCenter = Offset(56f, 44.5f),
            radius = 2.7f,
            ink = ink,
            highlight = Color.White,
            state = state
        )

        // Rounded orange beak
        val beak = Path().apply {
            moveTo(43.5f, 47.5f)
            lineTo(52.5f, 47.5f)
            lineTo(48f, if (state.isSurprised) 54.5f else 53.2f)
            close()
        }
        drawPath(beak, color = beakOrange)
        drawPath(beak, color = ink, style = Stroke(width = 2.0f, join = StrokeJoin.Round))
    }

    // Signature Prop Part 2: Little shiny fish snack beside the right flipper
    rotate(degrees = -12f + state.accentMotion * 5f, pivot = Offset(77f, 69f)) {
        // Forked fish tail
        val tail = Path().apply {
            moveTo(81f, 69f)
            lineTo(86.5f, 64.8f)
            lineTo(85.2f, 69f)
            lineTo(86.5f, 73.2f)
            close()
        }
        drawPath(tail, color = fishBody)
        drawPath(tail, color = ink, style = Stroke(width = 1.7f, join = StrokeJoin.Round))

        // Plump fish body
        drawOval(color = fishBody, topLeft = Offset(69f, 64.2f), size = Size(13.5f, 9.6f))
        drawOval(color = ink, topLeft = Offset(69f, 64.2f), size = Size(13.5f, 9.6f), style = Stroke(width = 1.8f))
        // Tiny fish eye & highlight
        drawCircle(color = ink, radius = 1.2f, center = Offset(72.5f, 68.2f))
        drawCircle(color = Color.White.copy(alpha = 0.7f), radius = 1.1f, center = Offset(76.5f, 66.8f))
    }
}

/**
 * 4. Classic Cat + Signature Cozy Yarn Ball Prop
 */
private fun DrawScope.drawClassicCat(
    palette: CompanionPalette,
    state: CompanionVisualState
) {
    val catCoat = lerp(Color(0xFFFFC2D4), palette.primary, 0.20f)
    val catEarInner = lerp(Color(0xFFFF85A1), palette.tertiary, 0.25f)
    val catBelly = Color(0xFFFFF5F8)
    val ink = Color(0xFF281A2B)
    val yarnMain = lerp(Color(0xFF7C6CF6), palette.primary, 0.40f)
    val yarnHighlight = lerp(Color(0xFFC8BFFF), palette.primaryContainer, 0.45f)

    // Articulated swishing curved tail behind body
    rotate(degrees = state.accentMotion * 7.5f, pivot = Offset(30f, 70f)) {
        val tailPath = Path().apply {
            moveTo(32f, 71f)
            cubicTo(20f, 70f, 17.5f, 58f, 23f, 50f)
        }
        drawPath(tailPath, color = ink, style = Stroke(width = 8.4f, cap = StrokeCap.Round))
        drawPath(tailPath, color = catCoat, style = Stroke(width = 4.6f, cap = StrokeCap.Round))
    }

    rotate(degrees = state.sway * 2.2f, pivot = Offset(48f, 56f)) {
        // Sitting kitty body
        drawOval(color = catCoat, topLeft = Offset(31f, 54f), size = Size(34f, 26.5f))
        drawOval(color = catBelly, topLeft = Offset(38.5f, 59f), size = Size(19f, 19f))
        drawOval(color = ink, topLeft = Offset(31f, 54f), size = Size(34f, 26.5f), style = Stroke(width = 2.3f))

        // Classic pointed-ear cat head
        val headPath = Path().apply {
            moveTo(29.5f, 43f)
            lineTo(29.5f, 26.5f)
            cubicTo(29.5f, 24.5f, 31.8f, 23.6f, 33.4f, 25f)
            lineTo(41.8f, 32.8f)
            cubicTo(43.8f, 32.1f, 45.9f, 31.8f, 48f, 31.8f)
            cubicTo(50.1f, 31.8f, 52.2f, 32.1f, 54.2f, 32.8f)
            lineTo(62.6f, 25f)
            cubicTo(64.2f, 23.6f, 66.5f, 24.5f, 66.5f, 26.5f)
            lineTo(66.5f, 43f)
            cubicTo(68.2f, 46f, 69f, 49.4f, 69f, 52.5f)
            cubicTo(69f, 61.5f, 59.5f, 66.5f, 48f, 66.5f)
            cubicTo(36.5f, 66.5f, 27f, 61.5f, 27f, 52.5f)
            cubicTo(27f, 49.4f, 27.8f, 46f, 29.5f, 43f)
            close()
        }
        drawPath(headPath, color = catCoat)
        drawPath(headPath, color = ink, style = Stroke(width = 2.3f, join = StrokeJoin.Round))

        // Inner ears
        val leftInner = Path().apply {
            moveTo(32.8f, 29.5f)
            lineTo(38.6f, 35.2f)
            lineTo(32.8f, 38.2f)
            close()
        }
        val rightInner = Path().apply {
            moveTo(63.2f, 29.5f)
            lineTo(57.4f, 35.2f)
            lineTo(63.2f, 38.2f)
            close()
        }
        drawPath(leftInner, color = catEarInner)
        drawPath(rightInner, color = catEarInner)

        // Cute front paws
        drawOval(color = catCoat, topLeft = Offset(37f, 73.5f), size = Size(8.5f, 6f))
        drawOval(color = ink, topLeft = Offset(37f, 73.5f), size = Size(8.5f, 6f), style = Stroke(width = 1.9f))
        drawOval(color = catCoat, topLeft = Offset(50.5f, 73.5f), size = Size(8.5f, 6f))
        drawOval(color = ink, topLeft = Offset(50.5f, 73.5f), size = Size(8.5f, 6f), style = Stroke(width = 1.9f))

        // Delicate whiskers
        val whiskerColor = ink.copy(alpha = 0.55f)
        drawLine(whiskerColor, Offset(31f, 52f), Offset(22.5f, 50.5f), strokeWidth = 1.4f, cap = StrokeCap.Round)
        drawLine(whiskerColor, Offset(31f, 55f), Offset(22.5f, 56.5f), strokeWidth = 1.4f, cap = StrokeCap.Round)
        drawLine(whiskerColor, Offset(65f, 52f), Offset(73.5f, 50.5f), strokeWidth = 1.4f, cap = StrokeCap.Round)
        drawLine(whiskerColor, Offset(65f, 55f), Offset(73.5f, 56.5f), strokeWidth = 1.4f, cap = StrokeCap.Round)

        // Cheek blush
        drawCheekBlush(Offset(35f, 53.5f), Offset(61f, 53.5f), 3.1f, catEarInner, palette.error, state)

        // Eyes
        drawCompanionEyes(
            leftCenter = Offset(39.8f, 48.2f),
            rightCenter = Offset(56.2f, 48.2f),
            radius = 2.9f,
            ink = ink,
            highlight = Color.White,
            state = state
        )

        // Tiny triangle nose
        val nose = Path().apply {
            moveTo(45.7f, 52.2f)
            lineTo(50.3f, 52.2f)
            lineTo(48f, 55f)
            close()
        }
        drawPath(nose, color = catEarInner)
        drawPath(nose, color = ink, style = Stroke(width = 1.3f, join = StrokeJoin.Round))

        // Cat mouth
        drawCompanionMouth(centerX = 48f, y = 57.5f, ink = ink, state = state)
    }

    // Signature Prop: Cozy Wound Yarn Ball with playful trailing thread (bottom-right)
    val yarnCenter = Offset(74.5f, 72f)
    val yarnRadius = 8.4f
    // Trailing loose yarn thread curving gently out
    val looseThread = Path().apply {
        moveTo(yarnCenter.x - 4f, yarnCenter.y + 7.2f)
        cubicTo(
            yarnCenter.x - 10f, yarnCenter.y + 10.5f + state.sway * 1.2f,
            yarnCenter.x - 14f, yarnCenter.y + 6.5f,
            yarnCenter.x - 18f, yarnCenter.y + 8.5f
        )
    }
    drawPath(looseThread, color = yarnMain, style = Stroke(width = 2.1f, cap = StrokeCap.Round))

    rotate(degrees = state.accentMotion * 5.5f, pivot = yarnCenter) {
        val yarnClip = Path().apply {
            addOval(Rect(center = yarnCenter, radius = yarnRadius))
        }
        clipPath(yarnClip) {
            drawCircle(color = yarnMain, radius = yarnRadius, center = yarnCenter)
            // Crisscrossing wound wool arcs
            drawArc(
                color = yarnHighlight,
                startAngle = 210f,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = Offset(yarnCenter.x - 10f, yarnCenter.y - 6f),
                size = Size(18f, 16f),
                style = Stroke(width = 1.8f, cap = StrokeCap.Round)
            )
            drawArc(
                color = yarnHighlight.copy(alpha = 0.85f),
                startAngle = 20f,
                sweepAngle = 125f,
                useCenter = false,
                topLeft = Offset(yarnCenter.x - 7f, yarnCenter.y - 9f),
                size = Size(17f, 16f),
                style = Stroke(width = 1.7f, cap = StrokeCap.Round)
            )
            drawArc(
                color = ink.copy(alpha = 0.28f),
                startAngle = 140f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(yarnCenter.x - 4f, yarnCenter.y - 7f),
                size = Size(16f, 15f),
                style = Stroke(width = 1.5f, cap = StrokeCap.Round)
            )
        }
        drawCircle(color = ink, radius = yarnRadius, center = yarnCenter, style = Stroke(width = 2.0f))
    }
}

private fun DrawScope.drawCheekBlush(
    leftCenter: Offset,
    rightCenter: Offset,
    radius: Float,
    warmColor: Color,
    errorColor: Color,
    state: CompanionVisualState
) {
    val blushColor = when {
        state.isAngry -> errorColor.copy(alpha = 0.50f)
        state.isPetting || state.isHappy -> warmColor.copy(alpha = 0.62f)
        else -> warmColor.copy(alpha = 0.42f)
    }
    drawCircle(color = blushColor, radius = radius, center = leftCenter)
    drawCircle(color = blushColor, radius = radius, center = rightCenter)
}

private fun DrawScope.drawCompanionMouth(
    centerX: Float,
    y: Float,
    ink: Color,
    state: CompanionVisualState
) {
    when {
        state.isSurprised -> {
            drawCircle(
                color = ink,
                radius = 1.9f,
                center = Offset(centerX, y + 0.7f),
                style = Stroke(width = 1.8f)
            )
        }
        state.isAngry -> {
            val frown = Path().apply {
                moveTo(centerX - 3.6f, y + 2.0f)
                cubicTo(centerX - 1.5f, y - 0.8f, centerX + 1.5f, y - 0.8f, centerX + 3.6f, y + 2.0f)
            }
            drawPath(frown, color = ink, style = Stroke(width = 1.9f, cap = StrokeCap.Round))
        }
        else -> {
            val smile = Path().apply {
                moveTo(centerX - 3.8f, y)
                cubicTo(centerX - 2.3f, y + 2.0f, centerX - 0.7f, y + 1.4f, centerX, y - 0.6f)
                cubicTo(centerX + 0.7f, y + 1.4f, centerX + 2.3f, y + 2.0f, centerX + 3.8f, y)
            }
            drawPath(smile, color = ink, style = Stroke(width = 1.9f, cap = StrokeCap.Round))
        }
    }
}

private fun DrawScope.drawCompanionEyes(
    leftCenter: Offset,
    rightCenter: Offset,
    radius: Float,
    ink: Color,
    highlight: Color,
    state: CompanionVisualState
) {
    for (index in 0..1) {
        val center = if (index == 0) leftCenter else rightCenter
        when {
            state.isAngry -> {
                // Glaring squinted eye + furrowed angled brow
                drawLine(
                    color = ink,
                    start = Offset(center.x - radius * 0.9f, center.y + 0.5f),
                    end = Offset(center.x + radius * 0.9f, center.y + 0.5f),
                    strokeWidth = radius * 0.65f,
                    cap = StrokeCap.Round
                )
                val browStartY = if (index == 0) center.y - radius * 1.45f else center.y - radius * 0.65f
                val browEndY = if (index == 0) center.y - radius * 0.65f else center.y - radius * 1.45f
                drawLine(
                    color = ink,
                    start = Offset(center.x - radius * 1.15f, browStartY),
                    end = Offset(center.x + radius * 1.15f, browEndY),
                    strokeWidth = radius * 0.55f,
                    cap = StrokeCap.Round
                )
            }
            state.isSurprised -> {
                // Wide surprised eye with centered pupil & specular dot
                drawCircle(color = highlight, radius = radius * 1.25f, center = center)
                drawCircle(color = ink, radius = radius * 1.25f, center = center, style = Stroke(width = 1.6f))
                drawCircle(color = ink, radius = radius * 0.56f, center = center)
                drawCircle(
                    color = highlight,
                    radius = radius * 0.25f,
                    center = Offset(center.x - radius * 0.24f, center.y - radius * 0.24f)
                )
            }
            state.isHappy || state.isPetting -> {
                // Joyful curved ^ ^ eyes
                drawArc(
                    color = ink,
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
                    color = ink,
                    start = Offset(center.x - radius, center.y),
                    end = Offset(center.x + radius, center.y),
                    strokeWidth = radius * 0.55f,
                    cap = StrokeCap.Round
                )
            }
            else -> {
                drawCircle(color = ink, radius = radius, center = center)
                drawCircle(
                    color = highlight,
                    radius = radius * 0.36f,
                    center = Offset(center.x - radius * 0.30f, center.y - radius * 0.30f)
                )
            }
        }
    }
}

private fun DrawScope.drawHexOutline(
    center: Offset,
    radius: Float,
    color: Color
) {
    val path = Path()
    for (i in 0 until 6) {
        val angle = ((i * 60f - 30f) * PI / 180.0).toFloat()
        val x = center.x + cos(angle) * radius
        val y = center.y + sin(angle) * radius
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = color, style = Stroke(width = 1.4f, join = StrokeJoin.Round))
}

private fun DrawScope.drawTinySparkle(
    center: Offset,
    radius: Float,
    color: Color
) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius * 0.3f, center.y - radius * 0.3f)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + radius * 0.3f, center.y + radius * 0.3f)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius * 0.3f, center.y + radius * 0.3f)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - radius * 0.3f, center.y - radius * 0.3f)
        close()
    }
    drawPath(path, color = color)
}

private fun DrawScope.drawAngerVeinMark(color: Color) {
    val cx = 77f
    val cy = 22f
    val s = 3.4f
    val stroke = Stroke(width = 1.8f, cap = StrokeCap.Round)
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
        val dist = maxRadius * (0.48f + 0.52f * progress)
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
            drawTinySparkle(Offset(px, py), size, particleColor)
        }
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
