package com.unideck.app.ui.companions.freeday

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.unideck.app.ui.components.AnimalCompanionSpecies
import com.unideck.app.ui.components.CompanionAngerStage
import com.unideck.app.ui.components.CompanionSessionState
import com.unideck.app.ui.components.CompanionSessionStore
import com.unideck.app.ui.components.rememberShouldAnimateInTab
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

enum class FreeDayCompanionMood {
    IDLE,
    TRICK,
    ANNOYED_WARNING,
    TANTRUM,
    OFF_SCREEN,
    PEEKING
}

data class FreeDayCompanionFrameState(
    val speciesKey: String,
    val mood: FreeDayCompanionMood,
    val activeTrickIndex: Int,
    val trickProgress: Float,
    val idleTimeSec: Float,
    val frustrationLevel: Int,
    val exitDirection: Float,
    val offsetXFraction: Float,
    val ambientAlpha: Float,
    val blinkAmount: Float,
    val isCalmIdle: Boolean
)

/**
 * Volume-preserving vertical scale for 12-principles squash & stretch.
 */
fun volumePreservingScaleY(stretch: Float): Float = (1f + stretch).coerceAtLeast(0.45f)

/**
 * Volume-preserving horizontal scale paired with [volumePreservingScaleY].
 */
fun volumePreservingScaleX(stretch: Float): Float =
    1f / (1f + stretch * 0.85f).coerceAtLeast(0.45f)

/**
 * Returns an anticipation crouch factor in [-1f, 0f] during the first ~90ms of a trick.
 */
fun computeAnticipationCrouch(
    trickProgress: Float,
    totalDurationMs: Float = 760f,
    anticipationMs: Float = 90f
): Float {
    val window = (anticipationMs / totalDurationMs).coerceIn(0.05f, 0.35f)
    if (trickProgress <= 0f || trickProgress >= window) return 0f
    val localT = (trickProgress / window).coerceIn(0f, 1f)
    return -sin(localT * PI.toFloat())
}

/**
 * Phase-lagged sinusoidal wave for secondary motion (ears, wings, scarf tails, whiskers, tail).
 */
fun phaseLaggedWave(
    timeSec: Float,
    frequencyHz: Float,
    phaseLagRad: Float
): Float = sin((timeSec * frequencyHz * 2f * PI.toFloat()) - phaseLagRad)

@Composable
fun FreeDayCompanionStage(
    speciesKey: String,
    hapticsEnabled: Boolean,
    @Suppress("UNUSED_PARAMETER") onStoryBeatChange: (beatIndex: Int, captionText: String, isSpecialCaption: Boolean) -> Unit = { _, _, _ -> },
    onTapCycleQuote: () -> Unit = {},
    onAngerStageChange: (stage: CompanionAngerStage, lineIndex: Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val resolvedSpecies = remember(speciesKey) { AnimalCompanionSpecies.fromKey(speciesKey) }
    val normalizedSpeciesKey = speciesKey.trim().lowercase().ifEmpty { resolvedSpecies.key }

    key(normalizedSpeciesKey) {
        val shouldAnimate = rememberShouldAnimateInTab()
        val haptic = LocalHapticFeedback.current
        val scope = rememberCoroutineScope()

        val sessionSnap = CompanionSessionStore.snapshotFor(normalizedSpeciesKey)
        val initialMood = when (sessionSnap.stage) {
            CompanionAngerStage.ANNOYED_FIRST -> FreeDayCompanionMood.ANNOYED_WARNING
            CompanionAngerStage.FURIOUS_SECOND -> FreeDayCompanionMood.TANTRUM
            CompanionAngerStage.GONE_FOR_SESSION -> FreeDayCompanionMood.OFF_SCREEN
            CompanionAngerStage.CALM -> FreeDayCompanionMood.IDLE
        }

        var mood by remember { mutableStateOf(initialMood) }
        var activeTrickIndex by remember { mutableIntStateOf(0) }
        var trickCycleCount by remember { mutableIntStateOf(0) }
        var lastPokeRevisionMs by remember { mutableLongStateOf(sessionSnap.lastTapMs) }
        var untouchedSec by remember { mutableFloatStateOf(0f) }
        var exitDirection by remember { mutableFloatStateOf(sessionSnap.exitDirection) }
        var idleTimeSec by remember { mutableFloatStateOf(0f) }
        var blinkAmount by remember { mutableFloatStateOf(0f) }

        val trickProgressAnim = remember { Animatable(0f) }
        val offsetXAnim = remember {
            Animatable(
                if (sessionSnap.stage == CompanionAngerStage.GONE_FOR_SESSION && sessionSnap.exitAnimationFinished) {
                    sessionSnap.exitDirection * 1.4f
                } else {
                    0f
                }
            )
        }
        val ambientAlphaAnim = remember {
            Animatable(
                if (sessionSnap.stage == CompanionAngerStage.GONE_FOR_SESSION && sessionSnap.exitAnimationFinished) {
                    0f
                } else {
                    1f
                }
            )
        }

        var activeTrickJob by remember { mutableStateOf<Job?>(null) }
        var activeSequenceJob by remember { mutableStateOf<Job?>(null) }

        // Clean up all timers/jobs on exit or species switch
        DisposableEffect(normalizedSpeciesKey) {
            onDispose {
                activeTrickJob?.cancel()
                activeSequenceJob?.cancel()
                activeTrickJob = null
                activeSequenceJob = null
            }
        }

        // Sync host callback whenever session stage or line changes
        LaunchedEffect(sessionSnap.stage, sessionSnap.lineIndex) {
            onAngerStageChange(sessionSnap.stage, sessionSnap.lineIndex)
            when (sessionSnap.stage) {
                CompanionAngerStage.GONE_FOR_SESSION -> {
                    mood = FreeDayCompanionMood.OFF_SCREEN
                    if (sessionSnap.exitAnimationFinished) {
                        offsetXAnim.snapTo(sessionSnap.exitDirection * 1.4f)
                        ambientAlphaAnim.snapTo(0f)
                    }
                }
                CompanionAngerStage.FURIOUS_SECOND -> mood = FreeDayCompanionMood.TANTRUM
                CompanionAngerStage.ANNOYED_FIRST -> mood = FreeDayCompanionMood.ANNOYED_WARNING
                CompanionAngerStage.CALM -> {
                    if (mood == FreeDayCompanionMood.ANNOYED_WARNING || mood == FreeDayCompanionMood.TANTRUM) {
                        mood = FreeDayCompanionMood.IDLE
                    }
                }
            }
        }

        // Zero-allocation frame clock for idle motion, blinking (~3.8s), and calm-idle detection
        LaunchedEffect(shouldAnimate, normalizedSpeciesKey, sessionSnap.stage) {
            if (!shouldAnimate || sessionSnap.stage == CompanionAngerStage.GONE_FOR_SESSION) return@LaunchedEffect
            var lastNanos = 0L
            while (isActive) {
                withFrameNanos { frameNanos ->
                    if (lastNanos != 0L) {
                        val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                        idleTimeSec += dt
                        untouchedSec += dt

                        // Natural periodic blink every ~3.8s (~160ms close/open)
                        val blinkCycle = idleTimeSec % 3.8f
                        blinkAmount = if (blinkCycle in 3.60f..3.76f) {
                            val local = (blinkCycle - 3.60f) / 0.16f
                            sin(local * PI.toFloat()).coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                    }
                    lastNanos = frameNanos
                }
            }
        }

        // Auto-calm cooldown after ~4.5s untouched (never undoes GONE_FOR_SESSION)
        LaunchedEffect(sessionSnap.stage, lastPokeRevisionMs) {
            if (sessionSnap.stage == CompanionAngerStage.ANNOYED_FIRST ||
                sessionSnap.stage == CompanionAngerStage.FURIOUS_SECOND
            ) {
                delay(CompanionSessionState.ANGER_COOLDOWN_MS)
                val latest = CompanionSessionStore.snapshotFor(normalizedSpeciesKey)
                if (latest.stage == CompanionAngerStage.ANNOYED_FIRST ||
                    latest.stage == CompanionAngerStage.FURIOUS_SECOND
                ) {
                    CompanionSessionStore.calmDown(normalizedSpeciesKey)
                    mood = FreeDayCompanionMood.IDLE
                }
            }
        }

        val handleTap: () -> Unit = remember(normalizedSpeciesKey, hapticsEnabled, onTapCycleQuote) {
            {
                val currentStage = CompanionSessionStore.stageFor(normalizedSpeciesKey)
                if (currentStage == CompanionAngerStage.GONE_FOR_SESSION) {
                    // Ignore taps while storming off or gone for the session
                } else {
                    val now = System.currentTimeMillis()
                    untouchedSec = 0f
                    val next = CompanionSessionStore.registerPoke(normalizedSpeciesKey, now)
                    lastPokeRevisionMs = next.lastTapMs
                    onAngerStageChange(next.stage, next.lineIndex)

                    when (next.stage) {
                        CompanionAngerStage.GONE_FOR_SESSION -> {
                            activeTrickJob?.cancel()
                            activeSequenceJob?.cancel()
                            exitDirection = next.exitDirection
                            mood = FreeDayCompanionMood.OFF_SCREEN
                            if (hapticsEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            activeSequenceJob = scope.launch {
                                // Brief pause so the parting stormOffLine is readable as the companion exits
                                delay(260L)
                                if (hapticsEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                ambientAlphaAnim.animateTo(0.25f, tween(340))
                                offsetXAnim.animateTo(
                                    targetValue = exitDirection * 1.45f,
                                    animationSpec = tween(380, easing = FastOutSlowInEasing)
                                )
                                ambientAlphaAnim.snapTo(0f)
                                // Stay gone for the rest of this process lifetime (no peek-back)
                                CompanionSessionStore.markStormOffExitFinished(normalizedSpeciesKey)
                            }
                        }

                        CompanionAngerStage.FURIOUS_SECOND -> {
                            activeTrickJob?.cancel()
                            mood = FreeDayCompanionMood.TANTRUM
                            if (hapticsEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                scope.launch {
                                    delay(95L)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                            activeTrickJob = scope.launch {
                                trickProgressAnim.snapTo(0f)
                                trickProgressAnim.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
                            }
                        }

                        CompanionAngerStage.ANNOYED_FIRST -> {
                            activeTrickJob?.cancel()
                            mood = FreeDayCompanionMood.ANNOYED_WARNING
                            if (hapticsEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            activeTrickJob = scope.launch {
                                trickProgressAnim.snapTo(0f)
                                trickProgressAnim.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
                            }
                        }

                        CompanionAngerStage.CALM -> {
                            onTapCycleQuote()
                            activeTrickJob?.cancel()
                            activeTrickIndex = trickCycleCount % 7
                            trickCycleCount += 1
                            mood = FreeDayCompanionMood.TRICK
                            if (hapticsEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            activeTrickJob = scope.launch {
                                trickProgressAnim.snapTo(0f)
                                trickProgressAnim.animateTo(1f, tween(840, easing = FastOutSlowInEasing))
                                if (mood == FreeDayCompanionMood.TRICK) {
                                    mood = FreeDayCompanionMood.IDLE
                                }
                            }
                        }
                    }
                }
            }
        }

        val isCalmIdle = mood == FreeDayCompanionMood.IDLE && untouchedSec >= 10f
        val frameState = FreeDayCompanionFrameState(
            speciesKey = normalizedSpeciesKey,
            mood = mood,
            activeTrickIndex = activeTrickIndex,
            trickProgress = trickProgressAnim.value,
            idleTimeSec = idleTimeSec,
            frustrationLevel = when (sessionSnap.stage) {
                CompanionAngerStage.CALM -> sessionSnap.rapidTapCount
                CompanionAngerStage.ANNOYED_FIRST -> 5 + sessionSnap.stagePokeCount
                CompanionAngerStage.FURIOUS_SECOND -> 7 + sessionSnap.stagePokeCount
                CompanionAngerStage.GONE_FOR_SESSION -> 10
            },
            exitDirection = exitDirection,
            offsetXFraction = offsetXAnim.value,
            ambientAlpha = ambientAlphaAnim.value,
            blinkAmount = blinkAmount,
            isCalmIdle = isCalmIdle
        )

        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(140.dp)
                .clipToBounds(),
            contentAlignment = Alignment.Center
        ) {
            when (resolvedSpecies) {
                AnimalCompanionSpecies.RABBIT -> RabbitFreeDayCompanionCanvas(
                    state = frameState,
                    onTap = handleTap,
                    modifier = Modifier.fillMaxSize()
                )
                AnimalCompanionSpecies.BEE -> BeeFreeDayCompanionCanvas(
                    state = frameState,
                    onTap = handleTap,
                    modifier = Modifier.fillMaxSize()
                )
                AnimalCompanionSpecies.PENGUIN -> PenguinFreeDayCompanionCanvas(
                    state = frameState,
                    onTap = handleTap,
                    modifier = Modifier.fillMaxSize()
                )
                AnimalCompanionSpecies.CAT -> CatFreeDayCompanionCanvas(
                    state = frameState,
                    onTap = handleTap,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
