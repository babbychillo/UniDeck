package com.unideck.app.ui.companions.freeday

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.unideck.app.ui.components.AnimalCompanionSpecies
import com.unideck.app.ui.components.CompanionSessionStore
import com.unideck.app.ui.components.rememberShouldAnimateInTab
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Per-frame kinematics & state snapshot consumed by each companion Canvas renderer.
 * Supports smooth rapid-tap blending from the previous pose via [blendWeight] and
 * [prevOffsetX]/[prevOffsetY]/[prevRotDeg]/[prevStretch].
 */
data class FreeDayCompanionFrameState(
    val speciesKey: String,
    val mood: CompanionInteractionMood,
    val activeTrickIndex: Int,
    val activeMoveId: String,
    val trickProgress: Float,
    val idleTimeSec: Float,
    val blinkAmount: Float,
    val isCalmIdle: Boolean,
    val poutWeight: Float,
    val apologyProgress: Float,
    val propKnockedProgress: Float,
    val blendFromX: Float,
    val blendFromY: Float,
    val blendFromRotDeg: Float,
    val blendFromStretch: Float,
    val blendWeight: Float,
    val tapBurstProgress: Float
)

/**
 * Helper to smoothly blend a rapid-tap interrupted pose into the newly triggered move.
 */
fun blendFromPrevious(previous: Float, target: Float, weight: Float): Float {
    val w = weight.coerceIn(0f, 1f)
    return previous + (target - previous) * w
}

/**
 * Volume-preserving vertical scale for squash & stretch.
 */
fun volumePreservingScaleY(stretch: Float): Float = (1f + stretch).coerceIn(0.62f, 1.38f)

/**
 * Volume-preserving horizontal scale paired with [volumePreservingScaleY].
 */
fun volumePreservingScaleX(stretch: Float): Float =
    (1f / (1f + stretch * 0.85f).coerceAtLeast(0.55f)).coerceIn(0.66f, 1.38f)

@Composable
fun FreeDayCompanionStage(
    speciesKey: String,
    hapticsEnabled: Boolean,
    onCaptionChange: (CompanionCaptionState) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val resolvedSpecies = remember(speciesKey) { AnimalCompanionSpecies.fromKey(speciesKey) }
    val normalizedSpeciesKey = resolvedSpecies.key

    key(normalizedSpeciesKey) {
        val shouldAnimate = rememberShouldAnimateInTab()
        val haptic = LocalHapticFeedback.current
        val scope = rememberCoroutineScope()

        val controller = remember { CompanionInteractionController() }
        var state by remember { mutableStateOf(controller.initialState(normalizedSpeciesKey)) }

        var idleTimeSec by remember { mutableFloatStateOf(0f) }
        var blinkAmount by remember { mutableFloatStateOf(0f) }
        var lastMoveElapsedSec by remember { mutableFloatStateOf(0f) }

        // Continuous Animatable drivers for smooth spring choreography & rapid-tap blending
        val trickProgressAnim = remember { Animatable(0f) }
        val blendWeightAnim = remember { Animatable(1f) }
        val poutWeightAnim = remember { Animatable(0f) }
        val apologyProgressAnim = remember { Animatable(0f) }
        val propKnockedAnim = remember { Animatable(0f) }
        val tapBurstAnim = remember { Animatable(0f) }

        // Last rendered pose snapshot for seamless mid-trick blending
        var prevX by remember { mutableFloatStateOf(0f) }
        var prevY by remember { mutableFloatStateOf(0f) }
        var prevRot by remember { mutableFloatStateOf(0f) }
        var prevStretch by remember { mutableFloatStateOf(0f) }
        var liveX by remember { mutableFloatStateOf(0f) }
        var liveY by remember { mutableFloatStateOf(0f) }
        var liveRot by remember { mutableFloatStateOf(0f) }
        var liveStretch by remember { mutableFloatStateOf(0f) }

        var activeMoveJob by remember { mutableStateOf<Job?>(null) }
        var activeHapticJob by remember { mutableStateOf<Job?>(null) }
        var activeBurstJob by remember { mutableStateOf<Job?>(null) }

        DisposableEffect(normalizedSpeciesKey) {
            onDispose {
                activeMoveJob?.cancel()
                activeHapticJob?.cancel()
                activeBurstJob?.cancel()
                activeMoveJob = null
                activeHapticJob = null
                activeBurstJob = null
            }
        }

        // Cancel in-flight choreography cleanly if tab goes offscreen or app pauses
        LaunchedEffect(shouldAnimate) {
            if (!shouldAnimate) {
                activeMoveJob?.cancel()
                activeHapticJob?.cancel()
                activeBurstJob?.cancel()
                trickProgressAnim.snapTo(0f)
                tapBurstAnim.snapTo(0f)
                blendWeightAnim.snapTo(1f)
            }
        }

        // Emit caption updates cleanly to host (single-source captionState)
        LaunchedEffect(state.captionState) {
            onCaptionChange(state.captionState)
        }

        // Zero-allocation frame clock for breathing, blinks (~3.6s), and calm-idle feel
        LaunchedEffect(shouldAnimate, normalizedSpeciesKey) {
            if (!shouldAnimate) return@LaunchedEffect
            var lastNanos = 0L
            while (isActive) {
                withFrameNanos { frameNanos ->
                    if (lastNanos != 0L) {
                        val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                        idleTimeSec += dt
                        if (!state.isAnimating && state.mood == CompanionInteractionMood.CALM) {
                            lastMoveElapsedSec += dt
                        } else {
                            lastMoveElapsedSec = 0f
                        }

                        // Natural occasional blink every ~3.6s (~150ms close/open)
                        val cycle = idleTimeSec % 3.6f
                        blinkAmount = if (cycle in 3.42f..3.57f) {
                            val local = (cycle - 3.42f) / 0.15f
                            sin(local * PI.toFloat()).coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                    }
                    lastNanos = frameNanos
                }
            }
        }

        // Smooth spring transition for POUTING pose (turns back + droops ears/tail)
        LaunchedEffect(state.mood) {
            val targetPout = if (state.mood == CompanionInteractionMood.POUTING) 1f else 0f
            poutWeightAnim.animateTo(
                targetValue = targetPout,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }

        // Smooth prop knock-off & restore (e.g., Cat yarn ball rolls off on FRUSTRATED_2, rolls back on APOLOGY_FORGIVE)
        LaunchedEffect(state.propKnockedOff, state.mood) {
            val target = if (state.propKnockedOff) 1f else 0f
            if (target > propKnockedAnim.value) {
                propKnockedAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
                )
            } else {
                propKnockedAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        }

        // Start APOLOGY_FORGIVE sequence whenever entered (either by tap OR auto-cooldown)
        fun launchForgiveSequence() {
            activeMoveJob?.cancel()
            activeHapticJob?.cancel()
            activeMoveJob = scope.launch {
                apologyProgressAnim.snapTo(0f)
                apologyProgressAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = CompanionInteractionController.APOLOGY_FORGIVE_DURATION_MS.toInt(),
                        easing = FastOutSlowInEasing
                    )
                )
                state = controller.onMoveFinished(state, System.currentTimeMillis())
                apologyProgressAnim.snapTo(0f)
            }
        }

        // Trigger auto-forgive after 4.5s in POUTING, and 5.5s idle decay in PLAYFUL/FRUSTRATED
        LaunchedEffect(state.mood, state.lastTapMs, state.isAnimating, state.poutEnteredMs) {
            when (state.mood) {
                CompanionInteractionMood.PLAYFUL,
                CompanionInteractionMood.FRUSTRATED_1,
                CompanionInteractionMood.FRUSTRATED_2 -> {
                    if (!state.isAnimating) {
                        val elapsed = (System.currentTimeMillis() - state.lastTapMs).coerceAtLeast(0L)
                        val waitMs = (CompanionInteractionController.IDLE_DECAY_MS - elapsed).coerceAtLeast(0L)
                        delay(waitMs)
                        val updated = controller.onTick(state, System.currentTimeMillis())
                        if (updated != state) {
                            state = updated
                        }
                    }
                }

                CompanionInteractionMood.POUTING -> {
                    val elapsed = (System.currentTimeMillis() - state.poutEnteredMs).coerceAtLeast(0L)
                    val waitMs = (CompanionInteractionController.POUT_AUTO_FORGIVE_MS - elapsed).coerceAtLeast(0L)
                    delay(waitMs)
                    val updated = controller.onTick(state, System.currentTimeMillis())
                    if (updated.mood == CompanionInteractionMood.APOLOGY_FORGIVE) {
                        state = updated
                        if (hapticsEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        launchForgiveSequence()
                    }
                }

                else -> Unit
            }
        }

        val handleTap: () -> Unit = remember(normalizedSpeciesKey, hapticsEnabled) {
            {
                if (!CompanionSessionStore.isTutorialActive) {
                    val now = System.currentTimeMillis()
                    val previousState = state
                    val nextState = controller.onTap(previousState, now)

                    if (nextState != previousState && nextState.moveSequence != previousState.moveSequence) {
                        // Snapshot current live transform for seamless mid-trick blending
                        prevX = liveX
                        prevY = liveY
                        prevRot = liveRot
                        prevStretch = liveStretch
                        state = nextState

                        // Layered haptics
                        if (hapticsEnabled) {
                            activeHapticJob?.cancel()
                            when (nextState.pendingHaptic) {
                                CompanionHapticCue.PLAYFUL_TICK -> {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                CompanionHapticCue.HERO_CLIMAX -> {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    activeHapticJob = scope.launch {
                                        delay((nextState.moveDurationMs * 0.44f).toLong())
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                }
                                CompanionHapticCue.FRUSTRATED_SHARP -> {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (nextState.mood == CompanionInteractionMood.FRUSTRATED_2) {
                                        activeHapticJob = scope.launch {
                                            delay(95L)
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                }
                                CompanionHapticCue.FORGIVE_SOFT -> {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                CompanionHapticCue.NONE -> Unit
                            }
                        }

                        // Soft micro-burst pulse for playful/hero taps
                        if (nextState.mood == CompanionInteractionMood.PLAYFUL ||
                            nextState.mood == CompanionInteractionMood.HERO
                        ) {
                            activeBurstJob?.cancel()
                            activeBurstJob = scope.launch {
                                tapBurstAnim.snapTo(0f)
                                tapBurstAnim.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(durationMillis = 540, easing = FastOutSlowInEasing)
                                )
                                tapBurstAnim.snapTo(0f)
                            }
                        }

                        // Launch move choreography (smooth blend from previous Animatable values)
                        when (nextState.mood) {
                            CompanionInteractionMood.APOLOGY_FORGIVE -> {
                                launchForgiveSequence()
                            }

                            CompanionInteractionMood.POUTING -> {
                                activeMoveJob?.cancel()
                                activeMoveJob = scope.launch {
                                    blendWeightAnim.snapTo(0f)
                                    blendWeightAnim.animateTo(
                                        targetValue = 1f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    )
                                }
                            }

                            CompanionInteractionMood.PLAYFUL,
                            CompanionInteractionMood.HERO,
                            CompanionInteractionMood.FRUSTRATED_1,
                            CompanionInteractionMood.FRUSTRATED_2 -> {
                                activeMoveJob?.cancel()
                                activeMoveJob = scope.launch {
                                    val blendIn = launch {
                                        blendWeightAnim.snapTo(0f)
                                        blendWeightAnim.animateTo(
                                            targetValue = 1f,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness = Spring.StiffnessMediumLow
                                            )
                                        )
                                    }
                                    trickProgressAnim.snapTo(0f)
                                    trickProgressAnim.animateTo(
                                        targetValue = 1f,
                                        animationSpec = tween(
                                            durationMillis = nextState.moveDurationMs.toInt().coerceAtLeast(300),
                                            easing = LinearEasing
                                        )
                                    )
                                    blendIn.join()
                                    state = controller.onMoveFinished(state, System.currentTimeMillis())
                                    trickProgressAnim.snapTo(0f)
                                    liveX = 0f
                                    liveY = 0f
                                    liveRot = 0f
                                    liveStretch = 0f
                                }
                            }

                            CompanionInteractionMood.CALM -> Unit
                        }
                    }
                }
            }
        }

        val frameState = FreeDayCompanionFrameState(
            speciesKey = normalizedSpeciesKey,
            mood = state.mood,
            activeTrickIndex = state.activeTrickIndex,
            activeMoveId = state.activeMoveId,
            trickProgress = trickProgressAnim.value,
            idleTimeSec = idleTimeSec,
            blinkAmount = blinkAmount,
            isCalmIdle = state.mood == CompanionInteractionMood.CALM && lastMoveElapsedSec >= 8f,
            poutWeight = poutWeightAnim.value,
            apologyProgress = apologyProgressAnim.value,
            propKnockedProgress = propKnockedAnim.value,
            blendFromX = prevX,
            blendFromY = prevY,
            blendFromRotDeg = prevRot,
            blendFromStretch = prevStretch,
            blendWeight = blendWeightAnim.value,
            tapBurstProgress = tapBurstAnim.value
        )

        val poseCallback: (Float, Float, Float, Float) -> Unit = remember {
            { x, y, rot, stretch ->
                liveX = x
                liveY = y
                liveRot = rot
                liveStretch = stretch
            }
        }

        // Generous non-clipping stage so hops, helicopter ears, laser dots, aurora, and fireflies never clip
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(164.dp),
            contentAlignment = Alignment.Center
        ) {
            when (resolvedSpecies) {
                AnimalCompanionSpecies.RABBIT -> RabbitFreeDayCompanionCanvas(
                    state = frameState,
                    onTap = handleTap,
                    onPoseSample = poseCallback,
                    modifier = Modifier.fillMaxSize()
                )
                AnimalCompanionSpecies.FOX -> FoxFreeDayCompanionCanvas(
                    state = frameState,
                    onTap = handleTap,
                    onPoseSample = poseCallback,
                    modifier = Modifier.fillMaxSize()
                )
                AnimalCompanionSpecies.PENGUIN -> PenguinFreeDayCompanionCanvas(
                    state = frameState,
                    onTap = handleTap,
                    onPoseSample = poseCallback,
                    modifier = Modifier.fillMaxSize()
                )
                AnimalCompanionSpecies.CAT -> CatFreeDayCompanionCanvas(
                    state = frameState,
                    onTap = handleTap,
                    onPoseSample = poseCallback,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
