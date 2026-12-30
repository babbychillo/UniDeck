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
    val propLabel: String,
    val traitSubtitle: String
) {
    RABBIT("rabbit", "Rabbit", "Snack Tactician", "Guards breaks, timetable & crunch time"),
    FOX("fox", "Fox", "Clever Scout", "Outsmarts busy days with ease"),
    PENGUIN("penguin", "Penguin", "Cozy Strategist", "Zero panic, peak winter vibes"),
    CAT("cat", "Cat", "Nap Tactician", "Untangles deadlines with style");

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
 * Classic UniDeck Animal Companions (Rabbit, Fox, Penguin, Cat) drawn in Compose Canvas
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
    enableIdleMotion: Boolean = true,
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

    val shouldAnimate = rememberShouldAnimateInTab() && enableIdleMotion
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

    // Session-scoped escalating poke state (in-memory only; never persisted to Room/DataStore)
    val sessionSnap = if (interactive) {
        CompanionSessionStore.snapshotFor(species)
    } else {
        CompanionPokeSnapshot()
    }
    val angerStage = sessionSnap.stage
    val isAngry = angerStage == CompanionAngerStage.ANNOYED_FIRST ||
        angerStage == CompanionAngerStage.FURIOUS_SECOND
    val isFurious = angerStage == CompanionAngerStage.FURIOUS_SECOND
    val isGoneForSession = angerStage == CompanionAngerStage.GONE_FOR_SESSION
    val isGoneAndHidden = isGoneForSession && sessionSnap.exitAnimationFinished

    var angryPulse by remember { mutableIntStateOf(0) }
    var lastPokeMs by remember { mutableLongStateOf(sessionSnap.lastTapMs) }

    val burstProgress = remember { Animatable(0f) }
    val angryShakeX = remember { Animatable(0f) }
    val dashOffsetX = remember {
        Animatable(
            if (isGoneAndHidden) {
                sessionSnap.exitDirection * (centerXInRootPx + measuredWidthPx)
            } else {
                0f
            }
        )
    }
    val dragOffset = remember { Animatable(Offset.Zero, Offset.VectorConverter) }

    // Broadcast live mood to host (e.g., EmptyScheduleState for playful moral-support copy)
    val currentMood = when {
        isDragging -> CompanionMood.DRAGGING
        isAngry || isGoneForSession -> CompanionMood.ANGRY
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

    // Snappy angry shake (stronger on FURIOUS_SECOND than ANNOYED_FIRST)
    LaunchedEffect(angryPulse, angerStage, shouldAnimate) {
        if (!shouldAnimate || !isAngry || !interactive) {
            angryShakeX.snapTo(0f)
            return@LaunchedEffect
        }
        val amp = with(density) { (if (isFurious) 10.5.dp else 6.5.dp).toPx() }
        val steps = if (isFurious) {
            listOf(-amp, amp, -amp * 0.85f, amp * 0.85f, -amp * 0.55f, amp * 0.45f, 0f)
        } else {
            listOf(-amp, amp, -amp * 0.65f, amp * 0.65f, 0f)
        }
        steps.forEach { target ->
            angryShakeX.animateTo(
                targetValue = target,
                animationSpec = tween(durationMillis = if (isFurious) 38 else 46, easing = LinearEasing)
            )
        }
    }

    // Auto-calm cooldown when angry (never undoes GONE_FOR_SESSION)
    LaunchedEffect(angerStage, lastPokeMs, interactive) {
        if (interactive && isAngry) {
            delay(CompanionSessionState.ANGER_COOLDOWN_MS)
            CompanionSessionStore.calmDown(species)
        }
    }

    // Smooth storm-off dash when GONE_FOR_SESSION triggers; stays gone for the rest of the process lifetime
    LaunchedEffect(isGoneForSession, sessionSnap.exitAnimationFinished, interactive) {
        if (!interactive || !isGoneForSession) return@LaunchedEffect
        if (sessionSnap.exitAnimationFinished) {
            val offX = sessionSnap.exitDirection * (centerXInRootPx + measuredWidthPx)
            dashOffsetX.snapTo(offX)
            return@LaunchedEffect
        }
        val offX = sessionSnap.exitDirection * (centerXInRootPx + measuredWidthPx * 0.95f)
        delay(220L)
        dashOffsetX.animateTo(
            targetValue = offX,
            animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
        )
        CompanionSessionStore.markStormOffExitFinished(species)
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
        targetValue = if (isPetting) petTiltTarget else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "companion_tilt"
    )

    val handleTap: () -> Unit = {
        if (!isGoneForSession) {
            val now = System.currentTimeMillis()
            val next = CompanionSessionStore.registerPoke(species, now)
            lastPokeMs = next.lastTapMs
            when (next.stage) {
                CompanionAngerStage.GONE_FOR_SESSION -> {
                    isHappy = false
                    haptics.reject()
                }
                CompanionAngerStage.FURIOUS_SECOND,
                CompanionAngerStage.ANNOYED_FIRST -> {
                    isHappy = false
                    angryPulse++
                    haptics.reject()
                }
                CompanionAngerStage.CALM -> {
                    tapPulse++
                    haptics.confirm()
                    onTap()
                }
            }
        }
    }

    val baseModifier = modifier
        .onGloballyPositioned { coords ->
            if (!isGoneForSession && !isDragging) {
                val bounds = coords.boundsInRoot()
                if (bounds.width > 0f) {
                    measuredWidthPx = bounds.width
                    centerXInRootPx = bounds.center.x.coerceAtLeast(bounds.width * 0.5f)
                }
            }
        }
        .semantics {
            contentDescription = if (isGoneAndHidden) {
                COMPANION_GONE_HINT
            } else {
                "${resolvedSpecies.label} companion with ${resolvedSpecies.propLabel}"
            }
            if (interactive) {
                role = Role.Button
            }
        }
        .graphicsLayer {
            translationX = dragOffset.value.x + dashOffsetX.value + angryShakeX.value
            translationY = dragOffset.value.y
            alpha = if (isGoneAndHidden) 0f else 1f
            rotationZ = when {
                isDragging -> (dragOffset.value.x * 0.045f).coerceIn(-14f, 14f)
                isPetting -> petTilt
                else -> 0f
            }
        }

    val finalModifier = if (interactive) {
        baseModifier.pointerInput(resolvedSpecies, isGoneForSession, hapticsEnabled, globalHapticsEnabled) {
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
                } else if (isGoneForSession) {
                    // Do not pet or drag an empty storm-off slot back into view.
                } else if (movedPastSlop) {
                    // Immediate glide-over = Happy Petting
                    isPetting = true
                    CompanionSessionStore.calmDown(species)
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
                    CompanionSessionStore.calmDown(species)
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
                                AnimalCompanionSpecies.FOX -> drawClassicFox(palette, visualState)
                                AnimalCompanionSpecies.PENGUIN -> drawClassicPenguin(palette, visualState)
                                AnimalCompanionSpecies.CAT -> drawClassicCat(palette, visualState)
                            }
                            if (visualState.isAngry) {
                                drawAngerVeinMark(
                                    color = palette.error,
                                    scaleFactor = if (isFurious) 1.32f else 1f
                                )
                                if (isFurious) {
                                    drawAngerVeinMark(
                                        color = palette.error,
                                        cx = 24f,
                                        cy = 27f,
                                        scaleFactor = 0.85f
                                    )
                                }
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
 * Draws a soft, diffused ground shadow beneath the companion without any circular disc,
 * clip, or outer ring border so the buddy sits cleanly on any surface.
 */
private fun DrawScope.drawSpeciesBackdrop(
    species: AnimalCompanionSpecies,
    palette: CompanionPalette,
    state: CompanionVisualState
) {
    val tint = when (species) {
        AnimalCompanionSpecies.RABBIT -> if (palette.isDark) Color(0xFF1F3829) else Color(0xFF4CAF50)
        AnimalCompanionSpecies.FOX -> if (palette.isDark) Color(0xFF3A2416) else Color(0xFFEC8438)
        AnimalCompanionSpecies.PENGUIN -> if (palette.isDark) Color(0xFF1B3142) else Color(0xFF4FC3F7)
        AnimalCompanionSpecies.CAT -> if (palette.isDark) Color(0xFF2D203D) else Color(0xFFCE93D8)
    }
    val center = Offset(50f, 82.5f)
    val shadowAlpha = if (palette.isAmoled) 0.36f else if (palette.isDark) 0.28f else 0.16f
    val breathShift = (state.bob * 1.5f).coerceIn(-2f, 2f)

    scale(scaleX = 1f, scaleY = 0.28f, pivot = center) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Black.copy(alpha = shadowAlpha),
                    tint.copy(alpha = shadowAlpha * 0.45f),
                    Color.Transparent
                ),
                center = center,
                radius = 34f + breathShift
            ),
            radius = 34f + breathShift,
            center = center
        )
    }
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
 * 2. Classic Fox (Single Companion, Red Fox / Fennec Fox Aesthetic)
 */
private fun DrawScope.drawClassicFox(
    palette: CompanionPalette,
    state: CompanionVisualState
) {
    val coat = if (palette.isDark) Color(0xFFF28E42) else Color(0xFFEC8438)
    val coatShade = if (palette.isDark) Color(0xFFD26B28) else Color(0xFFC85F1E)
    val earTip = if (palette.isDark) Color(0xFF6A4430) else Color(0xFF472C1E)
    val earInner = Color(0xFFF6C8AE)
    val cream = Color(0xFFFFF6EC)
    val blush = lerp(Color(0xFFF49A9A), palette.tertiary, 0.14f)
    val ink = Color(0xFF231610)

    // Fluffy upturned cream-tipped tail attached behind lower-left hip
    rotate(degrees = state.accentMotion * 6.5f, pivot = Offset(34f, 70f)) {
        val tailPath = Path().apply {
            moveTo(35f, 74f)
            cubicTo(18f, 76f, 12f, 60f, 19f, 47f)
            cubicTo(22f, 42f, 28f, 43f, 29f, 49f)
            cubicTo(32f, 58f, 34f, 65f, 38f, 68f)
            close()
        }
        clipPath(tailPath) {
            drawPath(tailPath, color = coat)
            drawOval(color = coatShade.copy(alpha = 0.42f), topLeft = Offset(11f, 62f), size = Size(28f, 16f))
            drawCircle(color = cream, radius = 9.2f, center = Offset(21f, 48f))
        }
        drawPath(tailPath, color = ink, style = Stroke(width = 2.2f, join = StrokeJoin.Round, cap = StrokeCap.Round))
    }

    rotate(degrees = state.sway * 2.0f, pivot = Offset(50f, 62f)) {
        val earTwitch = state.accentMotion * 3.2f
        val angryEarDroop = if (state.isAngry) 12f else 0f

        // Left perky triangular ear with dark tip
        rotate(degrees = -6f - earTwitch - angryEarDroop, pivot = Offset(39f, 39f)) {
            val leftEar = Path().apply {
                moveTo(31.5f, 41f)
                lineTo(31.5f, 22f)
                cubicTo(32f, 19f, 35.5f, 19f, 37.8f, 21.5f)
                lineTo(45.5f, 33f)
                close()
            }
            clipPath(leftEar) {
                drawPath(leftEar, color = coat)
                drawRect(color = earTip, topLeft = Offset(29f, 17f), size = Size(19f, 11.5f))
            }
            drawPath(leftEar, color = ink, style = Stroke(width = 2.2f, join = StrokeJoin.Round))
            val leftInner = Path().apply {
                moveTo(34.8f, 37f)
                lineTo(35.2f, 26f)
                lineTo(41.8f, 34.5f)
                close()
            }
            drawPath(leftInner, color = earInner)
        }

        // Right perky triangular ear with dark tip
        rotate(degrees = 6f + earTwitch + angryEarDroop, pivot = Offset(61f, 39f)) {
            val rightEar = Path().apply {
                moveTo(68.5f, 41f)
                lineTo(68.5f, 22f)
                cubicTo(68f, 19f, 64.5f, 19f, 62.2f, 21.5f)
                lineTo(54.5f, 33f)
                close()
            }
            clipPath(rightEar) {
                drawPath(rightEar, color = coat)
                drawRect(color = earTip, topLeft = Offset(52f, 17f), size = Size(19f, 11.5f))
            }
            drawPath(rightEar, color = ink, style = Stroke(width = 2.2f, join = StrokeJoin.Round))
            val rightInner = Path().apply {
                moveTo(65.2f, 37f)
                lineTo(64.8f, 26f)
                lineTo(58.2f, 34.5f)
                close()
            }
            drawPath(rightInner, color = earInner)
        }

        // Sitting fox body + cream chest fluff
        val bodyPath = Path().apply {
            moveTo(36f, 61f)
            cubicTo(33.5f, 71f, 35.5f, 79f, 44f, 79f)
            lineTo(56f, 79f)
            cubicTo(64.5f, 79f, 66.5f, 71f, 64f, 61f)
            cubicTo(59.5f, 54f, 40.5f, 54f, 36f, 61f)
            close()
        }
        drawPath(bodyPath, color = coat)
        val chestPath = Path().apply {
            moveTo(41.5f, 57f)
            cubicTo(39f, 66f, 43f, 75.5f, 50f, 76.5f)
            cubicTo(57f, 75.5f, 61f, 66f, 58.5f, 57f)
            close()
        }
        drawPath(chestPath, color = cream)
        drawPath(bodyPath, color = ink, style = Stroke(width = 2.2f, join = StrokeJoin.Round))

        // Front dark-tipped fox paws
        drawOval(color = earTip, topLeft = Offset(39.5f, 73.5f), size = Size(8.0f, 5.8f))
        drawOval(color = ink, topLeft = Offset(39.5f, 73.5f), size = Size(8.0f, 5.8f), style = Stroke(width = 1.9f))
        drawOval(color = earTip, topLeft = Offset(52.5f, 73.5f), size = Size(8.0f, 5.8f))
        drawOval(color = ink, topLeft = Offset(52.5f, 73.5f), size = Size(8.0f, 5.8f), style = Stroke(width = 1.9f))

        // Rounded fox head with crisp cheek tufts
        val headPath = Path().apply {
            moveTo(50f, 30.5f)
            cubicTo(61.5f, 30.5f, 69f, 37.5f, 70f, 46f)
            lineTo(72.5f, 48.5f)
            cubicTo(71f, 55f, 61.5f, 60f, 50f, 60f)
            cubicTo(38.5f, 60f, 29f, 55f, 27.5f, 48.5f)
            lineTo(30f, 46f)
            cubicTo(31f, 37.5f, 38.5f, 30.5f, 50f, 30.5f)
            close()
        }
        clipPath(headPath) {
            drawPath(headPath, color = coat)
            val maskPath = Path().apply {
                moveTo(26f, 48.5f)
                cubicTo(35f, 45f, 42.5f, 48f, 50f, 44f)
                cubicTo(57.5f, 48f, 65f, 45f, 74f, 48.5f)
                lineTo(74f, 62f)
                lineTo(26f, 62f)
                close()
            }
            drawPath(maskPath, color = cream)
        }
        drawPath(headPath, color = ink, style = Stroke(width = 2.3f, join = StrokeJoin.Round))

        // Cream brow pips
        drawOval(color = cream, topLeft = Offset(39.4f, 37.5f), size = Size(4.2f, 2.4f))
        drawOval(color = cream, topLeft = Offset(56.4f, 37.5f), size = Size(4.2f, 2.4f))

        // Rosy cheeks
        drawCheekBlush(Offset(36.2f, 51.0f), Offset(63.8f, 51.0f), 3.1f, blush, palette.error, state)

        // Eyes
        drawCompanionEyes(
            leftCenter = Offset(41.8f, 45.5f),
            rightCenter = Offset(58.2f, 45.5f),
            radius = 2.9f,
            ink = ink,
            highlight = Color.White,
            state = state
        )

        // Cute rounded fox nose
        val nose = Path().apply {
            moveTo(47.3f, 49.8f)
            cubicTo(47.3f, 48.4f, 52.7f, 48.4f, 52.7f, 49.8f)
            cubicTo(52.7f, 51.6f, 50.8f, 52.7f, 50f, 52.7f)
            cubicTo(49.2f, 52.7f, 47.3f, 51.6f, 47.3f, 49.8f)
            close()
        }
        drawPath(nose, color = ink)
        drawCircle(color = Color.White.copy(alpha = 0.55f), radius = 0.75f, center = Offset(49.1f, 49.7f))

        // Mouth
        drawCompanionMouth(centerX = 50f, y = 54.6f, ink = ink, state = state)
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

private fun DrawScope.drawAngerVeinMark(
    color: Color,
    cx: Float = 77f,
    cy: Float = 22f,
    scaleFactor: Float = 1f
) {
    val s = 3.4f * scaleFactor
    val stroke = Stroke(width = 1.8f * scaleFactor.coerceAtMost(1.25f), cap = StrokeCap.Round)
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
