package com.unideck.app.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.unideck.app.data.prefs.EmptyStateCompanion
import com.unideck.app.domain.HolidayEffectType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal enum class CompanionMood {
    IDLE,
    PLAYFUL,
    ANGRY,
    STORMED_OFF
}

internal enum class CompanionFestiveMode {
    NONE,
    DIWALI,
    HOLI,
    CHRISTMAS,
    NEW_YEAR,
    PATRIOTIC,
    BIRTHDAY;

    val replacesSideProp: Boolean
        get() = this == DIWALI || this == PATRIOTIC || this == BIRTHDAY

    val prefersHappyEyes: Boolean
        get() = this == DIWALI || this == BIRTHDAY
}

internal data class CompanionFestiveAnchors(
    val headTop: Offset,
    val bodyCenter: Offset,
    val sidePropBase: Offset,
    val unit: Float,
    val headPivot: Offset = headTop,
    val headRotationDeg: Float = 0f,
    val isAnimalVisible: Boolean = true
)

internal fun resolveCompanionFestiveMode(
    holidayEffect: HolidayEffectType,
    isUserBirthday: Boolean
): CompanionFestiveMode = when {
    isUserBirthday -> CompanionFestiveMode.BIRTHDAY
    holidayEffect == HolidayEffectType.DIWALI_DIYAS -> CompanionFestiveMode.DIWALI
    holidayEffect == HolidayEffectType.HOLI_GULAL -> CompanionFestiveMode.HOLI
    holidayEffect == HolidayEffectType.CHRISTMAS_SNOW -> CompanionFestiveMode.CHRISTMAS
    holidayEffect == HolidayEffectType.NEW_YEAR_FIREWORKS -> CompanionFestiveMode.NEW_YEAR
    holidayEffect == HolidayEffectType.PATRIOTIC_CONFETTI -> CompanionFestiveMode.PATRIOTIC
    else -> CompanionFestiveMode.NONE
}

internal fun computeFestiveIdleHop(mode: CompanionFestiveMode, idlePhase: Float): Float {
    return when (mode) {
        CompanionFestiveMode.HOLI -> {
            val wave = sin(idlePhase * 2f)
            if (wave > 0.3f) ((wave - 0.3f) / 0.7f) * 0.36f else 0f
        }
        CompanionFestiveMode.NEW_YEAR -> {
            val wave = sin(idlePhase * 1.5f)
            if (wave > 0.65f) ((wave - 0.65f) / 0.35f) * 0.56f else 0f
        }
        CompanionFestiveMode.PATRIOTIC -> {
            abs(sin(idlePhase * 2.5f)) * 0.24f
        }
        CompanionFestiveMode.BIRTHDAY -> {
            val wave = sin(idlePhase * 2.5f)
            if (wave > 0.2f) ((wave - 0.2f) / 0.8f) * 0.44f else 0f
        }
        else -> 0f
    }
}

/**
 * Interactive, silent, Material You Canvas companion displayed centered above
 * "No classes today" and "Use the + button to add a new class" when a date has zero classes.
 * Celebrates major holidays and the user's birthday with pure-Canvas props & animations.
 */
@Composable
fun NoClassesEmptyState(
    companion: EmptyStateCompanion,
    selectedEpochDay: Long,
    titleText: String,
    subtitleText: String = "Use the + button to add a new class",
    holidayEffect: HolidayEffectType = HolidayEffectType.NONE,
    isUserBirthday: Boolean = false,
    festiveGreetingLabel: String? = null,
    modifier: Modifier = Modifier
) {
    val festiveMode = remember(holidayEffect, isUserBirthday) {
        resolveCompanionFestiveMode(holidayEffect, isUserBirthday)
    }
    val festivePillLabel = remember(isUserBirthday, festiveGreetingLabel) {
        when {
            isUserBirthday -> "Happy Birthday! \uD83C\uDF82"
            !festiveGreetingLabel.isNullOrBlank() -> festiveGreetingLabel
            else -> null
        }
    }
    key(selectedEpochDay, companion) {
        val cs = MaterialTheme.colorScheme
        val haptics = rememberUniDeckHaptics()

        var mood by remember { mutableStateOf(CompanionMood.IDLE) }
        var tapCount by remember { mutableIntStateOf(0) }
        var playfulPulse by remember { mutableIntStateOf(0) }
        var angryPulse by remember { mutableIntStateOf(0) }

        val hopAnim = remember { Animatable(0f) }
        val shakeAnim = remember { Animatable(0f) }
        val propAnim = remember { Animatable(0f) }
        val exitAnim = remember { Animatable(0f) }
        val entryScale = remember { Animatable(0.86f) }

        LaunchedEffect(Unit) {
            entryScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }

        // Auto-settle back to IDLE after ~3 seconds in PLAYFUL or ANGRY state
        LaunchedEffect(mood, tapCount) {
            if (mood == CompanionMood.PLAYFUL || mood == CompanionMood.ANGRY) {
                delay(3000L)
                mood = CompanionMood.IDLE
                tapCount = 0
            }
        }

        // Playful spring hop + prop reaction (wool roll / splash ripple / wing flap)
        LaunchedEffect(playfulPulse) {
            if (playfulPulse > 0) {
                launch {
                    hopAnim.snapTo(0f)
                    hopAnim.animateTo(
                        1f,
                        animationSpec = tween(160, easing = FastOutSlowInEasing)
                    )
                    hopAnim.animateTo(
                        0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                }
                launch {
                    propAnim.snapTo(0f)
                    propAnim.animateTo(1f, animationSpec = tween(240, easing = FastOutSlowInEasing))
                    propAnim.animateTo(
                        0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessLow
                        )
                    )
                }
            }
        }

        // Angry rapid horizontal shake
        LaunchedEffect(angryPulse) {
            if (angryPulse > 0) {
                shakeAnim.snapTo(0f)
                val peaks = listOf(-1f, 1f, -0.85f, 0.85f, -0.5f, 0.5f, 0f)
                peaks.forEach { p ->
                    shakeAnim.animateTo(p, animationSpec = tween(42, easing = LinearEasing))
                }
            }
        }

        // Storm-off exit vs smooth "Call back" entrance
        LaunchedEffect(mood) {
            if (mood == CompanionMood.STORMED_OFF) {
                launch {
                    exitAnim.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing)
                    )
                }
                launch {
                    propAnim.snapTo(0f)
                    propAnim.animateTo(1f, animationSpec = tween(550, easing = FastOutSlowInEasing))
                    propAnim.animateTo(0f, animationSpec = tween(700, easing = FastOutSlowInEasing))
                }
            } else if (exitAnim.value > 0f) {
                exitAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                )
            }
        }

        val shouldAnimate = rememberShouldAnimateInTab(extraCondition = mood != CompanionMood.STORMED_OFF)
        val staticZeroState: State<Float> = remember { mutableFloatStateOf(0f) }

        val infinite = if (shouldAnimate) rememberInfiniteTransition(label = "companionIdle") else null
        val idlePhaseState: State<Float> = if (infinite != null) {
            infinite.animateFloat(
                initialValue = 0f,
                targetValue = (2.0 * PI).toFloat(),
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 3600, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "idlePhase"
            )
        } else {
            staticZeroState
        }
        val ripplePhaseState: State<Float> = if (infinite != null) {
            infinite.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 2800, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "ripplePhase"
            )
        } else {
            staticZeroState
        }
        val needsFastPhase = shouldAnimate && (mood == CompanionMood.PLAYFUL || mood == CompanionMood.ANGRY)
        val fastPhaseState: State<Float> = if (infinite != null && needsFastPhase) {
            infinite.animateFloat(
                initialValue = 0f,
                targetValue = (2.0 * PI).toFloat(),
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 520, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "fastPhase"
            )
        } else {
            staticZeroState
        }

        val angerMixState = animateFloatAsState(
            targetValue = if (mood == CompanionMood.ANGRY) 1f else 0f,
            animationSpec = tween(durationMillis = 220),
            label = "angerMix"
        )

        val tapInteractionSource = remember { MutableInteractionSource() }

        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp)
                .testTag("empty_schedule_banner"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .semantics {
                        contentDescription = "${companion.displayName} companion. Tap to interact."
                    }
                    .clickable(
                        interactionSource = tapInteractionSource,
                        indication = null,
                        enabled = mood != CompanionMood.STORMED_OFF,
                        role = Role.Button
                    ) {
                        val nextTaps = tapCount + 1
                        tapCount = nextTaps
                        when {
                            mood == CompanionMood.ANGRY && nextTaps >= 6 -> {
                                mood = CompanionMood.STORMED_OFF
                                haptics.heavy()
                            }
                            nextTaps >= 4 -> {
                                mood = CompanionMood.ANGRY
                                angryPulse++
                                haptics.reject()
                            }
                            else -> {
                                mood = CompanionMood.PLAYFUL
                                playfulPulse++
                                haptics.tick()
                            }
                        }
                    }
                    .testTag("empty_state_companion"),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Read ALL animated values strictly inside DrawScope so animations run
                    // purely in the GPU draw phase with zero Compose recompositions per frame.
                    val idlePhase = idlePhaseState.value
                    val ripplePhase = ripplePhaseState.value
                    val fastPhase = fastPhaseState.value
                    val angerMix = angerMixState.value
                    val blinkClosed = ((idlePhase / (2.0 * PI)).toFloat()) in 0.86f..0.91f
                    val festiveHop = if (mood == CompanionMood.IDLE) {
                        computeFestiveIdleHop(festiveMode, idlePhase)
                    } else 0f
                    val hop = (hopAnim.value + festiveHop).coerceAtMost(1.35f)
                    val shake = shakeAnim.value
                    val prop = propAnim.value
                    val exit = exitAnim.value
                    val entry = entryScale.value
                    val replaceSideProp = festiveMode.replacesSideProp
                    val forceHappyEyes = festiveMode.prefersHappyEyes && mood != CompanionMood.ANGRY

                    drawCompanionFestiveBackdrop(
                        mode = festiveMode,
                        idlePhase = idlePhase,
                        fastPhase = fastPhase
                    )

                    val anchors = when (companion) {
                        EmptyStateCompanion.CAT -> drawCatScene(
                            cs = cs,
                            mood = mood,
                            idlePhase = idlePhase,
                            fastPhase = fastPhase,
                            blinkClosed = blinkClosed,
                            hop = hop,
                            shake = shake,
                            prop = prop,
                            exit = exit,
                            angerMix = angerMix,
                            entryScale = entry,
                            replaceSideProp = replaceSideProp,
                            forceHappyEyes = forceHappyEyes
                        )

                        EmptyStateCompanion.SHEEP -> drawSheepScene(
                            cs = cs,
                            mood = mood,
                            idlePhase = idlePhase,
                            fastPhase = fastPhase,
                            blinkClosed = blinkClosed,
                            hop = hop,
                            shake = shake,
                            exit = exit,
                            angerMix = angerMix,
                            entryScale = entry,
                            replaceSideProp = replaceSideProp,
                            forceHappyEyes = forceHappyEyes
                        )

                        EmptyStateCompanion.OWL -> drawOwlScene(
                            cs = cs,
                            mood = mood,
                            idlePhase = idlePhase,
                            fastPhase = fastPhase,
                            blinkClosed = blinkClosed,
                            hop = hop,
                            shake = shake,
                            prop = prop,
                            exit = exit,
                            angerMix = angerMix,
                            entryScale = entry,
                            forceHappyEyes = forceHappyEyes
                        )

                        EmptyStateCompanion.FROG -> drawFrogScene(
                            cs = cs,
                            mood = mood,
                            idlePhase = idlePhase,
                            ripplePhase = ripplePhase,
                            fastPhase = fastPhase,
                            blinkClosed = blinkClosed,
                            hop = hop,
                            shake = shake,
                            prop = prop,
                            exit = exit,
                            angerMix = angerMix,
                            entryScale = entry,
                            forceHappyEyes = forceHappyEyes
                        )

                        EmptyStateCompanion.PENGUIN -> drawPenguinScene(
                            cs = cs,
                            mood = mood,
                            idlePhase = idlePhase,
                            fastPhase = fastPhase,
                            blinkClosed = blinkClosed,
                            hop = hop,
                            shake = shake,
                            prop = prop,
                            exit = exit,
                            angerMix = angerMix,
                            entryScale = entry,
                            forceHappyEyes = forceHappyEyes
                        )

                        EmptyStateCompanion.BUNNY -> drawBunnyScene(
                            cs = cs,
                            mood = mood,
                            idlePhase = idlePhase,
                            fastPhase = fastPhase,
                            blinkClosed = blinkClosed,
                            hop = hop,
                            shake = shake,
                            prop = prop,
                            exit = exit,
                            angerMix = angerMix,
                            entryScale = entry,
                            replaceSideProp = replaceSideProp,
                            forceHappyEyes = forceHappyEyes
                        )

                        EmptyStateCompanion.BEE -> drawBeeScene(
                            cs = cs,
                            mood = mood,
                            idlePhase = idlePhase,
                            fastPhase = fastPhase,
                            blinkClosed = blinkClosed,
                            hop = hop,
                            shake = shake,
                            prop = prop,
                            exit = exit,
                            angerMix = angerMix,
                            entryScale = entry,
                            replaceSideProp = replaceSideProp,
                            forceHappyEyes = forceHappyEyes
                        )

                        EmptyStateCompanion.DUCK -> drawDuckScene(
                            cs = cs,
                            mood = mood,
                            idlePhase = idlePhase,
                            ripplePhase = ripplePhase,
                            fastPhase = fastPhase,
                            blinkClosed = blinkClosed,
                            hop = hop,
                            shake = shake,
                            prop = prop,
                            exit = exit,
                            angerMix = angerMix,
                            entryScale = entry,
                            forceHappyEyes = forceHappyEyes
                        )
                    }

                    drawCompanionFestiveForeground(
                        mode = festiveMode,
                        anchors = anchors,
                        idlePhase = idlePhase,
                        fastPhase = fastPhase,
                        hop = hop,
                        prop = prop,
                        entryScale = entry
                    )
                }
            }

            if (festivePillLabel != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = CircleShape,
                    color = cs.secondaryContainer.copy(alpha = 0.88f),
                    modifier = Modifier.testTag("companion_festive_pill")
                ) {
                    Text(
                        text = festivePillLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = titleText,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = cs.onSurface,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = subtitleText,
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            AnimatedVisibility(
                visible = mood == CompanionMood.STORMED_OFF,
                enter = fadeIn(tween(240)) + expandVertically(),
                exit = fadeOut(tween(180)) + shrinkVertically()
            ) {
                TextButton(
                    onClick = {
                        haptics.confirm()
                        tapCount = 0
                        mood = CompanionMood.IDLE
                    },
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .testTag("companion_call_back_button")
                ) {
                    Text(
                        text = "Call back",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = cs.primary
                    )
                }
            }
        }
    }
}

/**
 * Reusable live pure-Canvas animated animal host for Onboarding and Birthday celebrations.
 * Reads all animated values strictly inside DrawScope / graphicsLayer for locked 60fps+.
 * Plays a joyful hop, wiggle, and sparkle burst whenever [reactionTrigger] increments or tapped.
 */
@Composable
fun CompanionStageHost(
    companion: EmptyStateCompanion,
    reactionTrigger: Int = 0,
    isBirthdayMode: Boolean = false,
    holidayEffect: HolidayEffectType = HolidayEffectType.NONE,
    onTap: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()
    val festiveMode = remember(holidayEffect, isBirthdayMode) {
        resolveCompanionFestiveMode(holidayEffect, isBirthdayMode)
    }

    var localTapPulse by remember { mutableIntStateOf(0) }
    var isPlayful by remember { mutableStateOf(false) }

    val hopAnim = remember { Animatable(0f) }
    val propAnim = remember { Animatable(0f) }
    val wiggleAnim = remember { Animatable(0f) }
    val sparkleAnim = remember { Animatable(0f) }
    val switchScale = remember { Animatable(0.86f) }

    // Smooth bounce-in when switching buddies
    LaunchedEffect(companion) {
        switchScale.snapTo(0.82f)
        switchScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        )
    }

    // Joyful hop + wiggle + sparkle burst on page turns, taps, or birthday triggers
    LaunchedEffect(reactionTrigger, localTapPulse) {
        if (reactionTrigger > 0 || localTapPulse > 0) {
            isPlayful = true
            launch {
                hopAnim.snapTo(0f)
                hopAnim.animateTo(1f, animationSpec = tween(150, easing = FastOutSlowInEasing))
                hopAnim.animateTo(
                    0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
            launch {
                propAnim.snapTo(0f)
                propAnim.animateTo(1f, animationSpec = tween(220, easing = FastOutSlowInEasing))
                propAnim.animateTo(
                    0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                )
            }
            launch {
                wiggleAnim.snapTo(0f)
                for (angle in listOf(-6f, 6f, -3.5f, 3.5f, 0f)) {
                    wiggleAnim.animateTo(angle, animationSpec = tween(55, easing = FastOutSlowInEasing))
                }
            }
            launch {
                sparkleAnim.snapTo(0.01f)
                sparkleAnim.animateTo(1f, animationSpec = tween(540, easing = FastOutSlowInEasing))
                sparkleAnim.snapTo(0f)
            }
            delay(1400L)
            isPlayful = false
        }
    }

    val shouldAnimateStage = rememberShouldAnimateInTab()
    val staticZeroState: State<Float> = remember { mutableFloatStateOf(0f) }
    val infinite = if (shouldAnimateStage) rememberInfiniteTransition(label = "stageHostIdle") else null
    val idlePhaseState: State<Float> = if (infinite != null) {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "stageIdlePhase"
        )
    } else {
        staticZeroState
    }
    val ripplePhaseState: State<Float> = if (infinite != null) {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "stageRipplePhase"
        )
    } else {
        staticZeroState
    }
    val fastPhaseState: State<Float> = if (infinite != null && isPlayful) {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 520, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "stageFastPhase"
        )
    } else {
        staticZeroState
    }

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .semantics {
                contentDescription = "${companion.displayName} buddy. Tap to play."
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button
            ) {
                haptics.tick()
                localTapPulse++
                onTap?.invoke()
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val idlePhase = idlePhaseState.value
            val ripplePhase = ripplePhaseState.value
            val fastPhase = fastPhaseState.value
            val blinkClosed = ((idlePhase / (2.0 * PI)).toFloat()) in 0.86f..0.91f
            val festiveHop = computeFestiveIdleHop(festiveMode, idlePhase)
            val hop = (hopAnim.value + festiveHop).coerceAtMost(1.35f)
            val prop = propAnim.value
            val wiggleDeg = wiggleAnim.value
            val sparkle = sparkleAnim.value
            val entry = switchScale.value
            val mood = if (isPlayful || isBirthdayMode) CompanionMood.PLAYFUL else CompanionMood.IDLE
            val replaceSideProp = festiveMode.replacesSideProp
            val forceHappyEyes = festiveMode.prefersHappyEyes

            drawCompanionFestiveBackdrop(
                mode = festiveMode,
                idlePhase = idlePhase,
                fastPhase = fastPhase
            )

            withTransform({
                rotate(degrees = wiggleDeg, pivot = Offset(size.width / 2f, size.height * 0.62f))
            }) {
                val anchors = when (companion) {
                    EmptyStateCompanion.CAT -> drawCatScene(
                        cs = cs, mood = mood, idlePhase = idlePhase, fastPhase = fastPhase,
                        blinkClosed = blinkClosed, hop = hop, shake = 0f, prop = prop,
                        exit = 0f, angerMix = 0f, entryScale = entry,
                        replaceSideProp = replaceSideProp, forceHappyEyes = forceHappyEyes
                    )
                    EmptyStateCompanion.SHEEP -> drawSheepScene(
                        cs = cs, mood = mood, idlePhase = idlePhase, fastPhase = fastPhase,
                        blinkClosed = blinkClosed, hop = hop, shake = 0f,
                        exit = 0f, angerMix = 0f, entryScale = entry,
                        replaceSideProp = replaceSideProp, forceHappyEyes = forceHappyEyes
                    )
                    EmptyStateCompanion.OWL -> drawOwlScene(
                        cs = cs, mood = mood, idlePhase = idlePhase, fastPhase = fastPhase,
                        blinkClosed = blinkClosed, hop = hop, shake = 0f, prop = prop,
                        exit = 0f, angerMix = 0f, entryScale = entry,
                        forceHappyEyes = forceHappyEyes
                    )
                    EmptyStateCompanion.FROG -> drawFrogScene(
                        cs = cs, mood = mood, idlePhase = idlePhase, ripplePhase = ripplePhase,
                        fastPhase = fastPhase, blinkClosed = blinkClosed, hop = hop, shake = 0f,
                        prop = prop, exit = 0f, angerMix = 0f, entryScale = entry,
                        forceHappyEyes = forceHappyEyes
                    )
                    EmptyStateCompanion.PENGUIN -> drawPenguinScene(
                        cs = cs, mood = mood, idlePhase = idlePhase, fastPhase = fastPhase,
                        blinkClosed = blinkClosed, hop = hop, shake = 0f, prop = prop,
                        exit = 0f, angerMix = 0f, entryScale = entry,
                        forceHappyEyes = forceHappyEyes
                    )
                    EmptyStateCompanion.BUNNY -> drawBunnyScene(
                        cs = cs, mood = mood, idlePhase = idlePhase, fastPhase = fastPhase,
                        blinkClosed = blinkClosed, hop = hop, shake = 0f, prop = prop,
                        exit = 0f, angerMix = 0f, entryScale = entry,
                        replaceSideProp = replaceSideProp, forceHappyEyes = forceHappyEyes
                    )
                    EmptyStateCompanion.BEE -> drawBeeScene(
                        cs = cs, mood = mood, idlePhase = idlePhase, fastPhase = fastPhase,
                        blinkClosed = blinkClosed, hop = hop, shake = 0f, prop = prop,
                        exit = 0f, angerMix = 0f, entryScale = entry,
                        replaceSideProp = replaceSideProp, forceHappyEyes = forceHappyEyes
                    )
                    EmptyStateCompanion.DUCK -> drawDuckScene(
                        cs = cs, mood = mood, idlePhase = idlePhase, ripplePhase = ripplePhase,
                        fastPhase = fastPhase, blinkClosed = blinkClosed, hop = hop, shake = 0f,
                        prop = prop, exit = 0f, angerMix = 0f, entryScale = entry,
                        forceHappyEyes = forceHappyEyes
                    )
                }

                drawCompanionFestiveForeground(
                    mode = festiveMode,
                    anchors = anchors,
                    idlePhase = idlePhase,
                    fastPhase = fastPhase,
                    hop = hop,
                    prop = prop,
                    entryScale = entry
                )
            }

            // Sparkle burst on reaction / page turn
            if (sparkle > 0.01f) {
                val alpha = (1f - sparkle).coerceIn(0f, 1f) * 0.9f
                val cx = size.width / 2f
                val cy = size.height * 0.44f
                val maxR = minOf(size.width, size.height) * 0.42f
                val sparkColors = listOf(cs.primary, cs.tertiary, cs.secondary)
                for (i in 0 until 6) {
                    val angle = (i * 60f - 30f) * (PI / 180.0)
                    val dist = maxR * (0.45f + 0.55f * sparkle)
                    val sx = cx + (cos(angle) * dist).toFloat()
                    val sy = cy + (sin(angle) * dist * 0.72f).toFloat()
                    val sr = (3.2f + 2.4f * (1f - sparkle)) * density
                    val color = sparkColors[i % sparkColors.size].copy(alpha = alpha)
                    drawLine(
                        color = color,
                        start = Offset(sx - sr, sy),
                        end = Offset(sx + sr, sy),
                        strokeWidth = 1.8f * density,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = color,
                        start = Offset(sx, sy - sr),
                        end = Offset(sx, sy + sr),
                        strokeWidth = 1.8f * density,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Ambient gentle floating confetti dots when celebrating the user's birthday
            if (isBirthdayMode) {
                val confettiColors = listOf(cs.primary, cs.tertiary, cs.secondary)
                for (i in 0 until 8) {
                    val t = (ripplePhase + i * 0.125f) % 1f
                    val px = size.width * (0.12f + ((i * 37) % 76) / 100f) +
                        sin(idlePhase + i * 1.1f) * 4f * density
                    val py = size.height * (0.85f - t * 0.78f)
                    val fade = sin(t * PI).toFloat().coerceIn(0f, 1f) * 0.85f
                    drawCircle(
                        color = confettiColors[i % confettiColors.size].copy(alpha = fade),
                        radius = (2.4f + (i % 2) * 1.1f) * density,
                        center = Offset(px, py)
                    )
                }
            }
        }
    }
}

/**
 * Compact dynamic-themed Canvas mini-icon for the Appearance settings companion picker chips.
 */
@Composable
fun CompanionMiniIcon(
    companion: EmptyStateCompanion,
    selected: Boolean,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val fg = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant
    val accent = if (selected) cs.primary else cs.secondary

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = minOf(w, h) * 0.36f

        when (companion) {
            EmptyStateCompanion.CAT -> {
                val leftEar = Path().apply {
                    moveTo(cx - r * 0.78f, cy - r * 0.25f)
                    lineTo(cx - r * 0.65f, cy - r * 1.15f)
                    lineTo(cx - r * 0.1f, cy - r * 0.65f)
                    close()
                }
                val rightEar = Path().apply {
                    moveTo(cx + r * 0.78f, cy - r * 0.25f)
                    lineTo(cx + r * 0.65f, cy - r * 1.15f)
                    lineTo(cx + r * 0.1f, cy - r * 0.65f)
                    close()
                }
                drawPath(leftEar, accent)
                drawPath(rightEar, accent)
                drawCircle(fg, r * 0.88f, Offset(cx, cy + r * 0.12f))
                drawCircle(cs.surface, r * 0.16f, Offset(cx - r * 0.32f, cy + r * 0.05f))
                drawCircle(cs.surface, r * 0.16f, Offset(cx + r * 0.32f, cy + r * 0.05f))
            }

            EmptyStateCompanion.SHEEP -> {
                val puffR = r * 0.52f
                listOf(
                    Offset(cx - r * 0.48f, cy),
                    Offset(cx + r * 0.48f, cy),
                    Offset(cx, cy - r * 0.42f),
                    Offset(cx - r * 0.32f, cy + r * 0.32f),
                    Offset(cx + r * 0.32f, cy + r * 0.32f)
                ).forEach { drawCircle(accent, puffR, it) }
                drawCircle(fg, r * 0.46f, Offset(cx, cy + r * 0.1f))
            }

            EmptyStateCompanion.OWL -> {
                drawOval(
                    color = accent,
                    topLeft = Offset(cx - r * 0.82f, cy - r * 0.92f),
                    size = Size(r * 1.64f, r * 1.84f)
                )
                drawCircle(cs.surface, r * 0.32f, Offset(cx - r * 0.34f, cy - r * 0.18f))
                drawCircle(cs.surface, r * 0.32f, Offset(cx + r * 0.34f, cy - r * 0.18f))
                drawCircle(fg, r * 0.15f, Offset(cx - r * 0.34f, cy - r * 0.18f))
                drawCircle(fg, r * 0.15f, Offset(cx + r * 0.34f, cy - r * 0.18f))
            }

            EmptyStateCompanion.FROG -> {
                drawCircle(accent, r * 0.34f, Offset(cx - r * 0.46f, cy - r * 0.48f))
                drawCircle(accent, r * 0.34f, Offset(cx + r * 0.46f, cy - r * 0.48f))
                drawOval(
                    color = accent,
                    topLeft = Offset(cx - r * 0.95f, cy - r * 0.42f),
                    size = Size(r * 1.9f, r * 1.18f)
                )
                drawCircle(cs.surface, r * 0.18f, Offset(cx - r * 0.46f, cy - r * 0.48f))
                drawCircle(cs.surface, r * 0.18f, Offset(cx + r * 0.46f, cy - r * 0.48f))
                drawCircle(fg, r * 0.09f, Offset(cx - r * 0.46f, cy - r * 0.48f))
                drawCircle(fg, r * 0.09f, Offset(cx + r * 0.46f, cy - r * 0.48f))
            }

            EmptyStateCompanion.PENGUIN -> {
                drawOval(
                    color = accent,
                    topLeft = Offset(cx - r * 0.78f, cy - r * 0.96f),
                    size = Size(r * 1.56f, r * 1.92f)
                )
                drawOval(
                    color = cs.surface,
                    topLeft = Offset(cx - r * 0.48f, cy - r * 0.30f),
                    size = Size(r * 0.96f, r * 1.12f)
                )
                drawCircle(cs.surface, r * 0.15f, Offset(cx - r * 0.28f, cy - r * 0.46f))
                drawCircle(cs.surface, r * 0.15f, Offset(cx + r * 0.28f, cy - r * 0.46f))
                val beak = Path().apply {
                    moveTo(cx - r * 0.22f, cy - r * 0.22f)
                    lineTo(cx + r * 0.22f, cy - r * 0.22f)
                    lineTo(cx, cy + r * 0.04f)
                    close()
                }
                drawPath(beak, fg)
            }

            EmptyStateCompanion.BUNNY -> {
                drawOval(
                    color = accent,
                    topLeft = Offset(cx - r * 0.56f, cy - r * 1.18f),
                    size = Size(r * 0.40f, r * 0.98f)
                )
                drawOval(
                    color = accent,
                    topLeft = Offset(cx + r * 0.16f, cy - r * 1.18f),
                    size = Size(r * 0.40f, r * 0.98f)
                )
                drawCircle(fg, r * 0.78f, Offset(cx, cy + r * 0.26f))
                drawCircle(cs.surface, r * 0.14f, Offset(cx - r * 0.28f, cy + r * 0.18f))
                drawCircle(cs.surface, r * 0.14f, Offset(cx + r * 0.28f, cy + r * 0.18f))
            }

            EmptyStateCompanion.BEE -> {
                drawOval(
                    color = cs.surface.copy(alpha = 0.85f),
                    topLeft = Offset(cx - r * 0.42f, cy - r * 0.96f),
                    size = Size(r * 0.48f, r * 0.64f)
                )
                drawOval(
                    color = cs.surface.copy(alpha = 0.85f),
                    topLeft = Offset(cx - r * 0.02f, cy - r * 0.92f),
                    size = Size(r * 0.44f, r * 0.60f)
                )
                drawOval(
                    color = accent,
                    topLeft = Offset(cx - r * 0.92f, cy - r * 0.42f),
                    size = Size(r * 1.84f, r * 1.16f)
                )
                drawLine(fg, Offset(cx - r * 0.30f, cy - r * 0.34f), Offset(cx - r * 0.30f, cy + r * 0.66f), r * 0.22f)
                drawLine(fg, Offset(cx + r * 0.12f, cy - r * 0.36f), Offset(cx + r * 0.12f, cy + r * 0.68f), r * 0.22f)
            }

            EmptyStateCompanion.DUCK -> {
                drawOval(
                    color = accent,
                    topLeft = Offset(cx - r * 0.96f, cy - r * 0.04f),
                    size = Size(r * 1.72f, r * 0.94f)
                )
                drawCircle(accent, r * 0.54f, Offset(cx + r * 0.32f, cy - r * 0.40f))
                drawRoundRect(
                    color = fg,
                    topLeft = Offset(cx + r * 0.66f, cy - r * 0.48f),
                    size = Size(r * 0.44f, r * 0.24f),
                    cornerRadius = CornerRadius(r * 0.12f, r * 0.12f)
                )
                drawCircle(cs.surface, r * 0.13f, Offset(cx + r * 0.42f, cy - r * 0.48f))
            }
        }
    }
}

internal fun DrawScope.drawAngerMark(center: Offset, unit: Float, color: Color) {
    val stroke = Stroke(width = unit * 0.11f, cap = StrokeCap.Round)
    val gap = unit * 0.14f
    val arm = unit * 0.28f
    listOf(-1f to -1f, 1f to -1f, -1f to 1f, 1f to 1f).forEach { (sx, sy) ->
        val p = Path().apply {
            moveTo(center.x + sx * (gap + arm), center.y + sy * gap)
            quadraticTo(
                center.x + sx * gap,
                center.y + sy * gap,
                center.x + sx * gap,
                center.y + sy * (gap + arm)
            )
        }
        drawPath(p, color = color, style = stroke)
    }
}

internal fun DrawScope.drawHappySquintEye(center: Offset, radius: Float, color: Color, strokeWidth: Float) {
    val p = Path().apply {
        moveTo(center.x - radius, center.y + radius * 0.25f)
        quadraticTo(center.x, center.y - radius * 0.85f, center.x + radius, center.y + radius * 0.25f)
    }
    drawPath(p, color = color, style = Stroke(width = strokeWidth, cap = StrokeCap.Round))
}

private fun DrawScope.drawCatScene(
    cs: ColorScheme,
    mood: CompanionMood,
    idlePhase: Float,
    fastPhase: Float,
    blinkClosed: Boolean,
    hop: Float,
    shake: Float,
    prop: Float,
    exit: Float,
    angerMix: Float,
    entryScale: Float,
    replaceSideProp: Boolean = false,
    forceHappyEyes: Boolean = false
): CompanionFestiveAnchors {
    val w = size.width
    val h = size.height
    val u = minOf(w, h) * 0.22f
    val groundY = h * 0.82f
    val baseCx = w * 0.44f
    val sidePropAnchor = Offset(baseCx + u * 1.48f, groundY)

    // Subtle ground shadow ellipse
    drawOval(
        color = cs.surfaceVariant.copy(alpha = 0.55f),
        topLeft = Offset(baseCx - u * 1.4f, groundY - u * 0.14f),
        size = Size(u * 3.4f, u * 0.30f)
    )

    // Environmental Prop: Ball of Wool (replaced by Diya / Flag / Birthday Cake on holidays)
    val idleNudge = if (!replaceSideProp && mood == CompanionMood.IDLE) {
        val n = sin(idlePhase * 2f)
        if (n > 0.72f) (n - 0.72f) * u * 0.45f else 0f
    } else 0f
    if (!replaceSideProp) {
        val woolRollX = when (mood) {
            CompanionMood.PLAYFUL -> prop * u * 0.95f
            CompanionMood.STORMED_OFF -> (1f - (1f - exit) * (1f - exit)) * u * 0.75f + prop * u * 0.35f
            else -> idleNudge
        }
        val woolRadius = u * 0.42f
        val woolCenter = Offset(baseCx + u * 1.48f + woolRollX, groundY - woolRadius)
        val woolAngle = (woolRollX / woolRadius) * 57.3f

        // Trailing yarn thread
        val threadPath = Path().apply {
            moveTo(woolCenter.x - woolRadius * 0.65f, groundY - woolRadius * 0.12f)
            quadraticTo(
                woolCenter.x - woolRadius * 1.3f,
                groundY - woolRadius * 0.35f,
                woolCenter.x - woolRadius * 1.75f,
                groundY - woolRadius * 0.05f
            )
        }
        drawPath(
            path = threadPath,
            color = cs.tertiary.copy(alpha = 0.7f),
            style = Stroke(width = u * 0.07f, cap = StrokeCap.Round)
        )

        rotate(degrees = woolAngle, pivot = woolCenter) {
            drawCircle(color = cs.tertiary, radius = woolRadius, center = woolCenter)
            val strandStroke = Stroke(width = u * 0.055f, cap = StrokeCap.Round)
            val strandColor = cs.tertiaryContainer.copy(alpha = 0.85f)
            drawArc(
                color = strandColor,
                startAngle = -35f,
                sweepAngle = 155f,
                useCenter = false,
                topLeft = Offset(woolCenter.x - woolRadius * 0.75f, woolCenter.y - woolRadius * 0.75f),
                size = Size(woolRadius * 1.5f, woolRadius * 1.5f),
                style = strandStroke
            )
            drawArc(
                color = strandColor,
                startAngle = 125f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(woolCenter.x - woolRadius * 0.55f, woolCenter.y - woolRadius * 0.65f),
                size = Size(woolRadius * 1.1f, woolRadius * 1.3f),
                style = strandStroke
            )
        }
    }

    if (exit >= 0.99f) {
        return CompanionFestiveAnchors(
            headTop = Offset(baseCx, groundY - u * 1.8f),
            bodyCenter = Offset(baseCx, groundY - u * 0.9f),
            sidePropBase = sidePropAnchor,
            unit = u,
            isAnimalVisible = false
        )
    }

    val breath = sin(idlePhase) * 0.03f
    val sprintTx = exit * (w * 0.78f)
    val sprintBob = if (exit > 0.01f) abs(sin(fastPhase * 1.4f)) * u * 0.32f else 0f
    val catCx = baseCx + shake * u * 0.18f + sprintTx
    val catCy = groundY - u * 0.86f - hop * u * 0.65f - sprintBob
    val bodyColor = lerp(cs.primaryContainer, cs.error.copy(alpha = 0.32f), angerMix)
    val accentColor = lerp(cs.primary, cs.error, angerMix)
    val archLift = angerMix * u * 0.24f

    withTransform({
        scale(entryScale, entryScale, pivot = Offset(catCx, groundY))
    }) {
        // Curved swaying tail (or rigid puffed upright tail when angry)
        val tailSway = if (mood == CompanionMood.ANGRY) sin(fastPhase * 2f) * u * 0.06f else sin(idlePhase * 1.5f) * u * 0.25f
        val tailPath = Path().apply {
            moveTo(catCx - u * 0.78f, catCy + u * 0.35f)
            if (mood == CompanionMood.ANGRY) {
                quadraticTo(
                    catCx - u * 1.32f + tailSway,
                    catCy - u * 0.15f,
                    catCx - u * 1.08f + tailSway,
                    catCy - u * 0.82f
                )
            } else {
                cubicTo(
                    catCx - u * 1.38f,
                    catCy + u * 0.22f,
                    catCx - u * 1.42f + tailSway,
                    catCy - u * 0.42f,
                    catCx - u * 1.05f + tailSway,
                    catCy - u * 0.58f
                )
            }
        }
        drawPath(
            path = tailPath,
            color = accentColor,
            style = Stroke(width = if (mood == CompanionMood.ANGRY) u * 0.24f else u * 0.17f, cap = StrokeCap.Round)
        )

        // Round geometric cat body (arches upward when angry)
        val bodyW = u * 1.72f * (1f + breath)
        val bodyH = u * 1.46f * (1f - breath * 0.6f) + archLift
        drawOval(
            color = bodyColor,
            topLeft = Offset(catCx - bodyW / 2f, catCy - bodyH / 2f + u * 0.16f - archLift * 0.5f),
            size = Size(bodyW, bodyH)
        )

        // Little paws (right paw nudges wool ball on playful or idle)
        val pawReach = if (mood == CompanionMood.PLAYFUL) prop * u * 0.42f else idleNudge * 0.9f
        drawCircle(bodyColor, u * 0.18f, Offset(catCx - u * 0.34f, groundY - u * 0.16f - hop * u * 0.5f))
        drawCircle(accentColor.copy(alpha = 0.85f), u * 0.19f, Offset(catCx + u * 0.42f + pawReach, groundY - u * 0.18f - hop * u * 0.55f))

        // Triangle ears
        val headY = catCy - u * 0.42f - archLift * 0.25f
        val leftEar = Path().apply {
            moveTo(catCx - u * 0.66f, headY - u * 0.08f)
            lineTo(catCx - u * 0.56f, headY - u * 0.78f)
            lineTo(catCx - u * 0.08f, headY - u * 0.44f)
            close()
        }
        val rightEar = Path().apply {
            moveTo(catCx + u * 0.66f, headY - u * 0.08f)
            lineTo(catCx + u * 0.56f, headY - u * 0.78f)
            lineTo(catCx + u * 0.08f, headY - u * 0.44f)
            close()
        }
        drawPath(leftEar, bodyColor)
        drawPath(rightEar, bodyColor)

        val leftInner = Path().apply {
            moveTo(catCx - u * 0.54f, headY - u * 0.18f)
            lineTo(catCx - u * 0.49f, headY - u * 0.58f)
            lineTo(catCx - u * 0.20f, headY - u * 0.38f)
            close()
        }
        val rightInner = Path().apply {
            moveTo(catCx + u * 0.54f, headY - u * 0.18f)
            lineTo(catCx + u * 0.49f, headY - u * 0.58f)
            lineTo(catCx + u * 0.20f, headY - u * 0.38f)
            close()
        }
        drawPath(leftInner, accentColor.copy(alpha = 0.7f))
        drawPath(rightInner, accentColor.copy(alpha = 0.7f))

        // Head
        drawCircle(color = bodyColor, radius = u * 0.62f, center = Offset(catCx, headY))

        // Eyes
        val eyeY = headY - u * 0.04f
        val eyeDx = u * 0.24f
        when {
            mood == CompanionMood.PLAYFUL || forceHappyEyes -> {
                drawHappySquintEye(Offset(catCx - eyeDx, eyeY), u * 0.13f, cs.onSurface, u * 0.08f)
                drawHappySquintEye(Offset(catCx + eyeDx, eyeY), u * 0.13f, cs.onSurface, u * 0.08f)
            }
            blinkClosed && mood == CompanionMood.IDLE -> {
                drawLine(cs.onSurface, Offset(catCx - eyeDx - u * 0.11f, eyeY), Offset(catCx - eyeDx + u * 0.11f, eyeY), u * 0.07f, StrokeCap.Round)
                drawLine(cs.onSurface, Offset(catCx + eyeDx - u * 0.11f, eyeY), Offset(catCx + eyeDx + u * 0.11f, eyeY), u * 0.07f, StrokeCap.Round)
            }
            else -> {
                drawCircle(cs.onSurface, u * 0.095f, Offset(catCx - eyeDx, eyeY))
                drawCircle(cs.onSurface, u * 0.095f, Offset(catCx + eyeDx, eyeY))
                if (mood == CompanionMood.ANGRY) {
                    drawLine(cs.error, Offset(catCx - eyeDx - u * 0.14f, eyeY - u * 0.18f), Offset(catCx - eyeDx + u * 0.12f, eyeY - u * 0.08f), u * 0.085f, StrokeCap.Round)
                    drawLine(cs.error, Offset(catCx + eyeDx + u * 0.14f, eyeY - u * 0.18f), Offset(catCx + eyeDx - u * 0.12f, eyeY - u * 0.08f), u * 0.085f, StrokeCap.Round)
                }
            }
        }

        // Nose & whiskers
        drawCircle(accentColor, u * 0.065f, Offset(catCx, headY + u * 0.11f))
        val whiskerColor = cs.onSurfaceVariant.copy(alpha = 0.65f)
        val wStroke = u * 0.04f
        drawLine(whiskerColor, Offset(catCx - u * 0.45f, headY + u * 0.08f), Offset(catCx - u * 0.85f, headY + u * 0.02f), wStroke, StrokeCap.Round)
        drawLine(whiskerColor, Offset(catCx - u * 0.45f, headY + u * 0.18f), Offset(catCx - u * 0.82f, headY + u * 0.22f), wStroke, StrokeCap.Round)
        drawLine(whiskerColor, Offset(catCx + u * 0.45f, headY + u * 0.08f), Offset(catCx + u * 0.85f, headY + u * 0.02f), wStroke, StrokeCap.Round)
        drawLine(whiskerColor, Offset(catCx + u * 0.45f, headY + u * 0.18f), Offset(catCx + u * 0.82f, headY + u * 0.22f), wStroke, StrokeCap.Round)

        if (mood == CompanionMood.ANGRY) {
            drawAngerMark(Offset(catCx + u * 0.78f, headY - u * 0.62f), u * 0.72f, cs.error)
        }
    }

    val catHeadY = catCy - u * 0.42f - archLift * 0.25f
    return CompanionFestiveAnchors(
        headTop = Offset(catCx, catHeadY - u * 0.54f),
        bodyCenter = Offset(catCx, catCy - u * 0.06f),
        sidePropBase = sidePropAnchor,
        unit = u
    )
}

private fun DrawScope.drawSheepScene(
    cs: ColorScheme,
    mood: CompanionMood,
    idlePhase: Float,
    fastPhase: Float,
    blinkClosed: Boolean,
    hop: Float,
    shake: Float,
    exit: Float,
    angerMix: Float,
    entryScale: Float,
    replaceSideProp: Boolean = false,
    forceHappyEyes: Boolean = false
): CompanionFestiveAnchors {
    val w = size.width
    val h = size.height
    val u = minOf(w, h) * 0.22f
    val groundY = h * 0.84f
    val baseCx = w * 0.50f
    val sidePropAnchor = Offset(baseCx + u * 1.72f, groundY)

    // Environmental Prop: Swaying Grass Tufts (rightmost tuft cleared when festive side prop is shown)
    val grassSway = sin(idlePhase * 1.2f) * u * 0.10f
    val tuftCenters = if (replaceSideProp) {
        listOf(baseCx - u * 1.45f, baseCx + u * 0.76f)
    } else {
        listOf(baseCx - u * 1.45f, baseCx + u * 0.92f, baseCx + u * 1.55f)
    }
    tuftCenters.forEachIndexed { idx, tx ->
        val bladeColor = if (idx % 2 == 0) cs.secondary else cs.primary
        val bladeH = u * (0.48f + (idx % 2) * 0.14f)
        listOf(-0.22f, 0f, 0.22f).forEach { lean ->
            val p = Path().apply {
                moveTo(tx, groundY)
                quadraticTo(
                    tx + lean * u + grassSway * 0.5f,
                    groundY - bladeH * 0.55f,
                    tx + lean * u * 1.6f + grassSway,
                    groundY - bladeH
                )
            }
            drawPath(p, color = bladeColor.copy(alpha = 0.85f), style = Stroke(width = u * 0.09f, cap = StrokeCap.Round))
        }
    }

    if (exit >= 0.99f) {
        return CompanionFestiveAnchors(
            headTop = Offset(baseCx + u * 0.84f, groundY - u * 1.3f),
            bodyCenter = Offset(baseCx, groundY - u * 0.96f),
            sidePropBase = sidePropAnchor,
            unit = u,
            isAnimalVisible = false
        )
    }

    val exitHops = if (exit > 0.01f) abs(sin(exit * 4.0 * PI).toFloat()) * u * 0.48f else 0f
    val sheepCx = baseCx + shake * u * 0.16f + exit * (w * 0.76f)
    val sheepCy = groundY - u * 0.96f - hop * u * 0.62f - exitHops

    val woolColor = lerp(cs.primaryContainer, cs.error.copy(alpha = 0.34f), angerMix)
    val woolHighlight = lerp(cs.secondaryContainer, cs.error.copy(alpha = 0.24f), angerMix)
    val faceColor = cs.onSurfaceVariant
    val fluffScale = 1f + sin(idlePhase) * 0.025f + hop * 0.08f

    withTransform({
        scale(entryScale, entryScale, pivot = Offset(sheepCx, groundY))
    }) {
        // Legs (stamp alternately when angry)
        val stampL = if (mood == CompanionMood.ANGRY) abs(sin(fastPhase * 2f)) * u * 0.16f else 0f
        val stampR = if (mood == CompanionMood.ANGRY) abs(cos(fastPhase * 2f)) * u * 0.16f else 0f
        val legStroke = u * 0.17f
        val legPositions = listOf(
            sheepCx - u * 0.62f to stampL,
            sheepCx - u * 0.24f to stampR,
            sheepCx + u * 0.22f to stampL,
            sheepCx + u * 0.56f to stampR
        )
        legPositions.forEach { (lx, lift) ->
            drawLine(
                color = faceColor,
                start = Offset(lx, sheepCy + u * 0.34f),
                end = Offset(lx, groundY - u * 0.08f - hop * u * 0.55f - exitHops - lift),
                strokeWidth = legStroke,
                cap = StrokeCap.Round
            )
        }

        // Fluffy cloud body (overlapping circles)
        withTransform({
            scale(fluffScale, fluffScale, pivot = Offset(sheepCx, sheepCy))
        }) {
            val puffs = listOf(
                Triple(-0.68f, 0.05f, 0.54f),
                Triple(0.62f, 0.06f, 0.52f),
                Triple(-0.34f, -0.34f, 0.56f),
                Triple(0.28f, -0.34f, 0.54f),
                Triple(0f, 0.14f, 0.62f),
                Triple(-0.42f, 0.28f, 0.44f),
                Triple(0.38f, 0.26f, 0.44f)
            )
            puffs.forEachIndexed { idx, (dx, dy, r) ->
                drawCircle(
                    color = if (idx % 2 == 0) woolColor else woolHighlight,
                    radius = u * r,
                    center = Offset(sheepCx + dx * u, sheepCy + dy * u)
                )
            }
        }

        // Head dips smoothly down & up in relaxed grass-munching motion during IDLE
        val munchDip = if (mood == CompanionMood.IDLE) {
            val wave = ((sin(idlePhase - PI.toFloat() / 2f) + 1f) * 0.5f)
            wave * u * 0.34f
        } else 0f
        val headX = sheepCx + u * 0.84f
        val headY = sheepCy + u * 0.04f + munchDip
        val earWiggle = if (mood == CompanionMood.PLAYFUL) sin(fastPhase * 2f) * 18f else 0f

        // Small floppy ears
        rotate(degrees = -22f + earWiggle, pivot = Offset(headX - u * 0.25f, headY - u * 0.12f)) {
            drawOval(
                color = faceColor,
                topLeft = Offset(headX - u * 0.62f, headY - u * 0.24f),
                size = Size(u * 0.44f, u * 0.22f)
            )
        }
        rotate(degrees = 22f - earWiggle, pivot = Offset(headX + u * 0.25f, headY - u * 0.12f)) {
            drawOval(
                color = faceColor,
                topLeft = Offset(headX + u * 0.18f, headY - u * 0.24f),
                size = Size(u * 0.44f, u * 0.22f)
            )
        }

        // Oval sheep face
        drawOval(
            color = faceColor,
            topLeft = Offset(headX - u * 0.38f, headY - u * 0.34f),
            size = Size(u * 0.76f, u * 0.82f)
        )
        // Little wool tuft on forehead
        drawCircle(woolColor, u * 0.22f, Offset(headX - u * 0.10f, headY - u * 0.34f))
        drawCircle(woolHighlight, u * 0.18f, Offset(headX + u * 0.10f, headY - u * 0.30f))

        // Eyes
        val eyeY = headY + u * 0.02f
        when {
            mood == CompanionMood.PLAYFUL || forceHappyEyes -> {
                drawHappySquintEye(Offset(headX - u * 0.13f, eyeY), u * 0.09f, cs.surface, u * 0.065f)
                drawHappySquintEye(Offset(headX + u * 0.15f, eyeY), u * 0.09f, cs.surface, u * 0.065f)
            }
            blinkClosed && mood == CompanionMood.IDLE -> {
                drawLine(cs.surface, Offset(headX - u * 0.20f, eyeY), Offset(headX - u * 0.06f, eyeY), u * 0.06f, StrokeCap.Round)
                drawLine(cs.surface, Offset(headX + u * 0.08f, eyeY), Offset(headX + u * 0.22f, eyeY), u * 0.06f, StrokeCap.Round)
            }
            else -> {
                drawCircle(cs.surface, u * 0.075f, Offset(headX - u * 0.13f, eyeY))
                drawCircle(cs.surface, u * 0.075f, Offset(headX + u * 0.15f, eyeY))
                if (mood == CompanionMood.ANGRY) {
                    drawLine(cs.error, Offset(headX - u * 0.24f, eyeY - u * 0.15f), Offset(headX - u * 0.04f, eyeY - u * 0.07f), u * 0.08f, StrokeCap.Round)
                    drawLine(cs.error, Offset(headX + u * 0.26f, eyeY - u * 0.15f), Offset(headX + u * 0.06f, eyeY - u * 0.07f), u * 0.08f, StrokeCap.Round)
                }
            }
        }

        if (mood == CompanionMood.ANGRY) {
            drawAngerMark(Offset(headX + u * 0.45f, headY - u * 0.56f), u * 0.68f, cs.error)
        }
    }

    val sheepMunch = if (mood == CompanionMood.IDLE) {
        ((sin(idlePhase - PI.toFloat() / 2f) + 1f) * 0.5f) * u * 0.34f
    } else 0f
    return CompanionFestiveAnchors(
        headTop = Offset(sheepCx + u * 0.84f, sheepCy - u * 0.38f + sheepMunch),
        bodyCenter = Offset(sheepCx + u * 0.18f, sheepCy),
        sidePropBase = sidePropAnchor,
        unit = u
    )
}

private fun DrawScope.drawOwlScene(
    cs: ColorScheme,
    mood: CompanionMood,
    idlePhase: Float,
    fastPhase: Float,
    blinkClosed: Boolean,
    hop: Float,
    shake: Float,
    prop: Float,
    exit: Float,
    angerMix: Float,
    entryScale: Float,
    forceHappyEyes: Boolean = false
): CompanionFestiveAnchors {
    val w = size.width
    val h = size.height
    val u = minOf(w, h) * 0.22f
    val perchY = h * 0.77f
    val baseCx = w * 0.50f

    // Environmental Prop: Twig/Branch with 2 swaying leaves (stays and bounces when Owl flies off!)
    val twigBounce = if (mood == CompanionMood.STORMED_OFF) sin(fastPhase * 1.6f) * prop * u * 0.14f else 0f
    val leafSway = sin(idlePhase * 1.4f) * 8f + twigBounce * 1.4f
    val branchY = perchY + twigBounce
    val sidePropAnchor = Offset(baseCx + u * 1.46f, branchY - u * 0.02f)

    val branchPath = Path().apply {
        moveTo(baseCx - u * 2.25f, branchY + u * 0.08f)
        quadraticTo(baseCx, branchY - u * 0.04f, baseCx + u * 2.25f, branchY + u * 0.06f)
    }
    drawPath(
        path = branchPath,
        color = cs.surfaceVariant,
        style = Stroke(width = u * 0.22f, cap = StrokeCap.Round)
    )
    drawPath(
        path = branchPath,
        color = cs.onSurfaceVariant.copy(alpha = 0.55f),
        style = Stroke(width = u * 0.08f, cap = StrokeCap.Round)
    )

    // 2 small leaves on right end of twig
    val leafBase = Offset(baseCx + u * 1.52f, branchY + u * 0.02f)
    rotate(degrees = -34f + leafSway, pivot = leafBase) {
        drawOval(
            color = cs.secondary,
            topLeft = Offset(leafBase.x, leafBase.y - u * 0.34f),
            size = Size(u * 0.52f, u * 0.26f)
        )
    }
    rotate(degrees = 26f + leafSway * 0.8f, pivot = Offset(baseCx + u * 1.85f, branchY + u * 0.04f)) {
        drawOval(
            color = cs.primary.copy(alpha = 0.85f),
            topLeft = Offset(baseCx + u * 1.85f, branchY - u * 0.12f),
            size = Size(u * 0.44f, u * 0.22f)
        )
    }

    if (exit >= 0.99f) {
        return CompanionFestiveAnchors(
            headTop = Offset(baseCx, perchY - u * 1.72f),
            bodyCenter = Offset(baseCx, perchY - u * 0.88f),
            sidePropBase = sidePropAnchor,
            unit = u,
            isAnimalVisible = false
        )
    }

    val flyTx = exit * (w * 0.72f)
    val flyTy = -exit * (h * 1.15f)
    val breathBob = sin(idlePhase) * u * 0.05f
    val owlCx = baseCx + shake * u * 0.16f + flyTx
    val owlCy = perchY - u * 0.88f - hop * u * 0.55f + breathBob + flyTy

    val headTilt = if (mood == CompanionMood.IDLE) {
        val t = sin(idlePhase * 0.75f)
        if (abs(t) > 0.65f) (t - 0.65f * if (t > 0) 1f else -1f) * 26f else 0f
    } else 0f
    val puffScale = (1f + angerMix * 0.12f) * entryScale
    val wingFlapDeg = when {
        mood == CompanionMood.STORMED_OFF -> sin(fastPhase * 3.2f) * 52f
        mood == CompanionMood.PLAYFUL -> sin(fastPhase * 2.4f) * 34f * prop.coerceAtLeast(0.4f)
        mood == CompanionMood.ANGRY -> 14f
        else -> sin(idlePhase) * 3f
    }

    val bodyColor = lerp(cs.primaryContainer, cs.error.copy(alpha = 0.32f), angerMix)
    val wingColor = lerp(cs.primary, cs.error, angerMix)

    withTransform({
        scale(puffScale, puffScale, pivot = Offset(owlCx, owlCy + u * 0.6f))
        rotate(degrees = headTilt, pivot = Offset(owlCx, owlCy))
    }) {
        // Side wing arcs
        rotate(degrees = -wingFlapDeg, pivot = Offset(owlCx - u * 0.66f, owlCy - u * 0.05f)) {
            drawOval(
                color = wingColor,
                topLeft = Offset(owlCx - u * 1.04f, owlCy - u * 0.22f),
                size = Size(u * 0.54f, u * 0.96f)
            )
        }
        rotate(degrees = wingFlapDeg, pivot = Offset(owlCx + u * 0.66f, owlCy - u * 0.05f)) {
            drawOval(
                color = wingColor,
                topLeft = Offset(owlCx + u * 0.50f, owlCy - u * 0.22f),
                size = Size(u * 0.54f, u * 0.96f)
            )
        }

        // Ear tufts
        val leftTuft = Path().apply {
            moveTo(owlCx - u * 0.60f, owlCy - u * 0.56f)
            lineTo(owlCx - u * 0.74f, owlCy - u * 1.04f)
            lineTo(owlCx - u * 0.24f, owlCy - u * 0.78f)
            close()
        }
        val rightTuft = Path().apply {
            moveTo(owlCx + u * 0.60f, owlCy - u * 0.56f)
            lineTo(owlCx + u * 0.74f, owlCy - u * 1.04f)
            lineTo(owlCx + u * 0.24f, owlCy - u * 0.78f)
            close()
        }
        drawPath(leftTuft, wingColor)
        drawPath(rightTuft, wingColor)

        // Oval owl body
        drawOval(
            color = bodyColor,
            topLeft = Offset(owlCx - u * 0.78f, owlCy - u * 0.90f),
            size = Size(u * 1.56f, u * 1.78f)
        )

        // Belly patch
        drawOval(
            color = cs.secondaryContainer.copy(alpha = 0.85f),
            topLeft = Offset(owlCx - u * 0.48f, owlCy + u * 0.06f),
            size = Size(u * 0.96f, u * 0.72f)
        )

        // Large circular eyes
        val eyeY = owlCy - u * 0.28f
        val eyeDx = u * 0.30f
        drawCircle(cs.surface, u * 0.28f, Offset(owlCx - eyeDx, eyeY))
        drawCircle(cs.surface, u * 0.28f, Offset(owlCx + eyeDx, eyeY))

        when {
            mood == CompanionMood.PLAYFUL || forceHappyEyes -> {
                drawHappySquintEye(Offset(owlCx - eyeDx, eyeY), u * 0.14f, cs.onSurface, u * 0.08f)
                drawHappySquintEye(Offset(owlCx + eyeDx, eyeY), u * 0.14f, cs.onSurface, u * 0.08f)
            }
            blinkClosed && mood == CompanionMood.IDLE -> {
                drawLine(cs.onSurface, Offset(owlCx - eyeDx - u * 0.14f, eyeY), Offset(owlCx - eyeDx + u * 0.14f, eyeY), u * 0.075f, StrokeCap.Round)
                drawLine(cs.onSurface, Offset(owlCx + eyeDx - u * 0.14f, eyeY), Offset(owlCx + eyeDx + u * 0.14f, eyeY), u * 0.075f, StrokeCap.Round)
            }
            else -> {
                drawCircle(cs.onSurface, u * 0.13f, Offset(owlCx - eyeDx, eyeY))
                drawCircle(cs.onSurface, u * 0.13f, Offset(owlCx + eyeDx, eyeY))
                if (mood == CompanionMood.ANGRY) {
                    drawLine(cs.error, Offset(owlCx - eyeDx - u * 0.24f, eyeY - u * 0.24f), Offset(owlCx - eyeDx + u * 0.20f, eyeY - u * 0.10f), u * 0.095f, StrokeCap.Round)
                    drawLine(cs.error, Offset(owlCx + eyeDx + u * 0.24f, eyeY - u * 0.24f), Offset(owlCx + eyeDx - u * 0.20f, eyeY - u * 0.10f), u * 0.095f, StrokeCap.Round)
                }
            }
        }

        // Triangle beak
        val beak = Path().apply {
            moveTo(owlCx - u * 0.13f, owlCy - u * 0.05f)
            lineTo(owlCx + u * 0.13f, owlCy - u * 0.05f)
            lineTo(owlCx, owlCy + u * 0.14f)
            close()
        }
        drawPath(beak, cs.tertiary)

        // Little claws gripping the twig (visible when perched)
        if (exit < 0.12f) {
            val clawColor = cs.tertiary
            drawRoundRect(clawColor, Offset(owlCx - u * 0.34f, perchY - u * 0.12f - hop * u * 0.55f), Size(u * 0.22f, u * 0.16f), CornerRadius(u * 0.08f))
            drawRoundRect(clawColor, Offset(owlCx + u * 0.12f, perchY - u * 0.12f - hop * u * 0.55f), Size(u * 0.22f, u * 0.16f), CornerRadius(u * 0.08f))
        }

        if (mood == CompanionMood.ANGRY) {
            drawAngerMark(Offset(owlCx + u * 0.84f, owlCy - u * 0.88f), u * 0.68f, cs.error)
        }
    }

    return CompanionFestiveAnchors(
        headTop = Offset(owlCx, owlCy - u * 0.84f),
        bodyCenter = Offset(owlCx, owlCy),
        sidePropBase = sidePropAnchor,
        unit = u,
        headPivot = Offset(owlCx, owlCy),
        headRotationDeg = headTilt
    )
}

private fun DrawScope.drawFrogScene(
    cs: ColorScheme,
    mood: CompanionMood,
    idlePhase: Float,
    ripplePhase: Float,
    fastPhase: Float,
    blinkClosed: Boolean,
    hop: Float,
    shake: Float,
    prop: Float,
    exit: Float,
    angerMix: Float,
    entryScale: Float,
    forceHappyEyes: Boolean = false
): CompanionFestiveAnchors {
    val w = size.width
    val h = size.height
    val u = minOf(w, h) * 0.22f
    val pondY = h * 0.78f
    val baseCx = w * 0.50f
    val sidePropAnchor = Offset(baseCx + u * 1.62f, pondY + u * 0.04f)

    // Environmental Prop: Pond Oval + Animated Concentric Water Ripples
    drawOval(
        color = cs.surfaceVariant.copy(alpha = 0.65f),
        topLeft = Offset(baseCx - u * 2.55f, pondY - u * 0.56f),
        size = Size(u * 5.10f, u * 1.12f)
    )

    val rippleColor = if (mood == CompanionMood.ANGRY) cs.error else cs.primary
    val activeRipple = if (mood == CompanionMood.ANGRY) (ripplePhase * 2f) % 1f else ripplePhase
    listOf(activeRipple, (activeRipple + 0.5f) % 1f).forEach { r ->
        val rw = u * (2.2f + r * 2.4f)
        val rh = u * (0.48f + r * 0.54f)
        drawOval(
            color = rippleColor.copy(alpha = (1f - r) * 0.36f),
            topLeft = Offset(baseCx - rw / 2f, pondY - rh / 2f),
            size = Size(rw, rh),
            style = Stroke(width = u * 0.055f)
        )
    }

    // Extra splash ring when landing from a playful hop or storming off!
    if (prop > 0.02f) {
        val sp = 1f - prop
        val sw = u * (1.8f + sp * 2.4f)
        val sh = u * (0.42f + sp * 0.52f)
        drawOval(
            color = cs.primary.copy(alpha = prop * 0.62f),
            topLeft = Offset(baseCx - sw / 2f, pondY - sh / 2f),
            size = Size(sw, sh),
            style = Stroke(width = u * 0.08f)
        )
    }

    // Notched circular lily pad (stays visible even after Frog leaps away!)
    drawArc(
        color = cs.primaryContainer,
        startAngle = 22f,
        sweepAngle = 318f,
        useCenter = true,
        topLeft = Offset(baseCx - u * 1.42f, pondY - u * 0.42f),
        size = Size(u * 2.84f, u * 0.80f)
    )
    drawArc(
        color = cs.secondary.copy(alpha = 0.45f),
        startAngle = 22f,
        sweepAngle = 318f,
        useCenter = true,
        topLeft = Offset(baseCx - u * 1.42f, pondY - u * 0.42f),
        size = Size(u * 2.84f, u * 0.80f),
        style = Stroke(width = u * 0.06f, join = StrokeJoin.Round)
    )

    if (exit >= 0.99f) {
        return CompanionFestiveAnchors(
            headTop = Offset(baseCx, pondY - u * 1.08f),
            bodyCenter = Offset(baseCx, pondY - u * 0.52f),
            sidePropBase = sidePropAnchor,
            unit = u,
            isAnimalVisible = false
        )
    }

    // Big parabolic leap when storming off
    val leapTx = exit * (w * 0.82f)
    val leapTy = if (exit > 0.01f) {
        -sin(exit * PI).toFloat() * h * 0.88f + exit * h * 0.18f
    } else 0f
    val frogCx = baseCx + shake * u * 0.18f + leapTx
    val frogCy = pondY - u * 0.52f - hop * u * 0.95f + leapTy

    val throatPuff = sin(idlePhase * 1.6f) * 0.055f
    val angerScale = 1f + angerMix * 0.15f
    val frogColor = lerp(cs.secondary, cs.error, angerMix)
    val bellyColor = lerp(cs.secondaryContainer, cs.error.copy(alpha = 0.35f), angerMix)

    withTransform({
        scale(entryScale * angerScale, entryScale * angerScale, pivot = Offset(frogCx, frogCy + u * 0.35f))
    }) {
        // Side folded hind legs
        drawOval(
            color = frogColor,
            topLeft = Offset(frogCx - u * 1.05f, frogCy - u * 0.06f),
            size = Size(u * 0.54f, u * 0.48f)
        )
        drawOval(
            color = frogColor,
            topLeft = Offset(frogCx + u * 0.51f, frogCy - u * 0.06f),
            size = Size(u * 0.54f, u * 0.48f)
        )

        // Wide oval frog body (gently puffs with throatPuff)
        val bw = u * 1.76f * (1f + throatPuff)
        val bh = u * 1.12f * (1f + throatPuff * 0.65f)
        drawOval(
            color = frogColor,
            topLeft = Offset(frogCx - bw / 2f, frogCy - bh / 2f),
            size = Size(bw, bh)
        )
        // Soft throat/belly oval
        drawOval(
            color = bellyColor,
            topLeft = Offset(frogCx - bw * 0.34f, frogCy - bh * 0.04f),
            size = Size(bw * 0.68f, bh * 0.48f)
        )

        // Two big eyes perched on top
        val eyeY = frogCy - u * 0.52f
        val eyeDx = u * 0.46f
        drawCircle(frogColor, u * 0.32f, Offset(frogCx - eyeDx, eyeY))
        drawCircle(frogColor, u * 0.32f, Offset(frogCx + eyeDx, eyeY))
        drawCircle(cs.surface, u * 0.21f, Offset(frogCx - eyeDx, eyeY))
        drawCircle(cs.surface, u * 0.21f, Offset(frogCx + eyeDx, eyeY))

        when {
            mood == CompanionMood.PLAYFUL || forceHappyEyes -> {
                drawHappySquintEye(Offset(frogCx - eyeDx, eyeY), u * 0.12f, cs.onSurface, u * 0.075f)
                drawHappySquintEye(Offset(frogCx + eyeDx, eyeY), u * 0.12f, cs.onSurface, u * 0.075f)
            }
            blinkClosed && mood == CompanionMood.IDLE -> {
                drawLine(cs.onSurface, Offset(frogCx - eyeDx - u * 0.12f, eyeY), Offset(frogCx - eyeDx + u * 0.12f, eyeY), u * 0.07f, StrokeCap.Round)
                drawLine(cs.onSurface, Offset(frogCx + eyeDx - u * 0.12f, eyeY), Offset(frogCx + eyeDx + u * 0.12f, eyeY), u * 0.07f, StrokeCap.Round)
            }
            else -> {
                drawCircle(cs.onSurface, u * 0.105f, Offset(frogCx - eyeDx, eyeY))
                drawCircle(cs.onSurface, u * 0.105f, Offset(frogCx + eyeDx, eyeY))
                if (mood == CompanionMood.ANGRY) {
                    drawLine(cs.error, Offset(frogCx - eyeDx - u * 0.20f, eyeY - u * 0.24f), Offset(frogCx - eyeDx + u * 0.16f, eyeY - u * 0.12f), u * 0.09f, StrokeCap.Round)
                    drawLine(cs.error, Offset(frogCx + eyeDx + u * 0.20f, eyeY - u * 0.24f), Offset(frogCx + eyeDx - u * 0.16f, eyeY - u * 0.12f), u * 0.09f, StrokeCap.Round)
                }
            }
        }

        // Cheek dots & smile
        drawCircle(cs.tertiary.copy(alpha = 0.78f), u * 0.11f, Offset(frogCx - u * 0.56f, frogCy + u * 0.02f))
        drawCircle(cs.tertiary.copy(alpha = 0.78f), u * 0.11f, Offset(frogCx + u * 0.56f, frogCy + u * 0.02f))
        val mouth = Path().apply {
            if (mood == CompanionMood.ANGRY) {
                moveTo(frogCx - u * 0.24f, frogCy + u * 0.10f)
                quadraticTo(frogCx, frogCy - u * 0.04f, frogCx + u * 0.24f, frogCy + u * 0.10f)
            } else {
                moveTo(frogCx - u * 0.26f, frogCy + u * 0.02f)
                quadraticTo(frogCx, frogCy + u * 0.18f, frogCx + u * 0.26f, frogCy + u * 0.02f)
            }
        }
        drawPath(mouth, cs.onSurface.copy(alpha = 0.85f), style = Stroke(width = u * 0.065f, cap = StrokeCap.Round))

        if (mood == CompanionMood.ANGRY) {
            drawAngerMark(Offset(frogCx + u * 0.92f, eyeY - u * 0.42f), u * 0.68f, cs.error)
        }
    }

    return CompanionFestiveAnchors(
        headTop = Offset(frogCx, frogCy - u * 0.56f),
        bodyCenter = Offset(frogCx, frogCy - u * 0.06f),
        sidePropBase = sidePropAnchor,
        unit = u
    )
}

/**
 * Soft warm radial backdrop rendered behind the animal for Diwali glow.
 */
internal fun DrawScope.drawCompanionFestiveBackdrop(
    mode: CompanionFestiveMode,
    idlePhase: Float,
    fastPhase: Float
) {
    if (mode != CompanionFestiveMode.DIWALI) return
    val flicker = 0.86f + 0.14f * sin(fastPhase * 1.4f + idlePhase)
    val glowRadius = minOf(size.width, size.height) * 0.58f
    val center = Offset(size.width * 0.50f, size.height * 0.56f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFD54F).copy(alpha = 0.28f * flicker),
                Color(0xFFFF8F00).copy(alpha = 0.12f * flicker),
                Color.Transparent
            ),
            center = center,
            radius = glowRadius
        ),
        radius = glowRadius,
        center = center
    )
}

/**
 * Pure-Canvas festive & birthday props overlaid onto any of the 8 animal companions:
 * - Diwali: Flickering clay Diya beside animal
 * - Holi: Colorful gulal smudges on cheeks/body + mini splash bursts on tap
 * - Christmas: Crisp red Santa Hat with white fur trim & bouncing pom-pom
 * - New Year: Festive Party Hat + popping golden 4-point sparkles
 * - Republic / Independence Day: Gently waving Indian Tricolor Flag beside animal
 * - User's Birthday: Party Hat + mini Birthday Cake with flickering candle
 */
internal fun DrawScope.drawCompanionFestiveForeground(
    mode: CompanionFestiveMode,
    anchors: CompanionFestiveAnchors,
    idlePhase: Float,
    fastPhase: Float,
    hop: Float,
    prop: Float,
    entryScale: Float
) {
    if (mode == CompanionFestiveMode.NONE) return
    val u = anchors.unit

    // 1. Side Environmental Props (stay anchored cleanly beside the animal)
    when (mode) {
        CompanionFestiveMode.DIWALI -> drawFestiveDiya(
            base = anchors.sidePropBase,
            u = u,
            idlePhase = idlePhase,
            fastPhase = fastPhase
        )
        CompanionFestiveMode.PATRIOTIC -> drawFestiveTricolorFlag(
            base = anchors.sidePropBase,
            u = u,
            idlePhase = idlePhase,
            fastPhase = fastPhase
        )
        CompanionFestiveMode.BIRTHDAY -> drawFestiveBirthdayCake(
            base = anchors.sidePropBase,
            u = u,
            idlePhase = idlePhase,
            fastPhase = fastPhase
        )
        else -> Unit
    }

    if (!anchors.isAnimalVisible) return

    // 2. Animal-Attached Props (Hats, Holi Gulal smudges, Sparkles)
    withTransform({
        scale(entryScale, entryScale, pivot = anchors.bodyCenter)
        if (anchors.headRotationDeg != 0f) {
            rotate(degrees = anchors.headRotationDeg, pivot = anchors.headPivot)
        }
    }) {
        when (mode) {
            CompanionFestiveMode.CHRISTMAS -> drawFestiveSantaHat(
                headTop = anchors.headTop,
                u = u,
                idlePhase = idlePhase,
                hop = hop
            )
            CompanionFestiveMode.NEW_YEAR -> {
                drawFestivePartyHat(
                    headTop = anchors.headTop,
                    u = u,
                    primaryCone = Color(0xFF7C3AED),
                    stripeColor = Color(0xFFFFD54F),
                    pomColor = Color(0xFF38BDF8)
                )
            }
            CompanionFestiveMode.BIRTHDAY -> {
                drawFestivePartyHat(
                    headTop = anchors.headTop,
                    u = u,
                    primaryCone = Color(0xFFEC4899),
                    stripeColor = Color(0xFFFACC15),
                    pomColor = Color(0xFF38BDF8)
                )
            }
            CompanionFestiveMode.HOLI -> {
                drawHoliBodySmudges(
                    bodyCenter = anchors.bodyCenter,
                    u = u
                )
            }
            else -> Unit
        }
    }

    // 3. Ambient / Tap Sparkles & Gulal Color Bursts
    when (mode) {
        CompanionFestiveMode.NEW_YEAR -> {
            val sparkColors = listOf(Color(0xFFFFD54F), Color(0xFF38BDF8), Color(0xFFF472B6), Color(0xFFFFF59D))
            for (i in 0 until 6) {
                val angle = (i * 60f - 25f) * (PI / 180.0)
                val pulse = 0.45f + 0.55f * sin(idlePhase * 2.2f + i * 1.1f).coerceAtLeast(0f)
                val dist = u * (1.15f + (i % 2) * 0.35f + hop * 0.25f)
                val sx = anchors.bodyCenter.x + (cos(angle) * dist).toFloat()
                val sy = anchors.bodyCenter.y + (sin(angle) * dist * 0.72f).toFloat() - u * 0.2f
                val sr = u * (0.14f + 0.08f * pulse)
                val col = sparkColors[i % sparkColors.size].copy(alpha = 0.35f + 0.60f * pulse)
                drawLine(col, Offset(sx - sr, sy), Offset(sx + sr, sy), u * 0.055f, StrokeCap.Round)
                drawLine(col, Offset(sx, sy - sr), Offset(sx, sy + sr), u * 0.055f, StrokeCap.Round)
            }
        }
        CompanionFestiveMode.HOLI -> {
            if (prop > 0.02f) {
                val burstColors = listOf(
                    Color(0xFFEC4899),
                    Color(0xFFFACC15),
                    Color(0xFF22D3EE),
                    Color(0xFF4ADE80),
                    Color(0xFFFB923C),
                    Color(0xFFA855F7)
                )
                val expand = 1f - prop * 0.35f
                for (i in 0 until 8) {
                    val angle = (i * 45f + 15f) * (PI / 180.0)
                    val dist = u * (0.85f + (1f - prop) * 1.1f + (i % 2) * 0.25f) * expand
                    val bx = anchors.bodyCenter.x + (cos(angle) * dist).toFloat()
                    val by = anchors.bodyCenter.y + (sin(angle) * dist * 0.78f).toFloat()
                    val col = burstColors[i % burstColors.size]
                    drawCircle(
                        color = col.copy(alpha = (prop * 0.85f).coerceIn(0f, 0.85f)),
                        radius = u * (0.13f + (i % 3) * 0.04f),
                        center = Offset(bx, by)
                    )
                }
            }
        }
        else -> Unit
    }
}

private fun DrawScope.drawFestiveDiya(
    base: Offset,
    u: Float,
    idlePhase: Float,
    fastPhase: Float
) {
    val flicker = sin(fastPhase * 2.4f + idlePhase) * 0.14f
    val flameSway = sin(fastPhase * 1.8f) * u * 0.06f
    val bowlW = u * 1.06f
    val bowlH = u * 0.44f
    val bowlTopY = base.y - bowlH

    // Warm golden halo around flame
    val flameCenter = Offset(base.x + flameSway * 0.5f, bowlTopY - u * 0.36f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFD54F).copy(alpha = 0.58f + flicker * 0.4f),
                Color(0xFFFF8F00).copy(alpha = 0.22f),
                Color.Transparent
            ),
            center = flameCenter,
            radius = u * 0.92f
        ),
        radius = u * 0.92f,
        center = flameCenter
    )

    // Clay terracotta Diya bowl
    val bowlPath = Path().apply {
        moveTo(base.x - bowlW * 0.52f, bowlTopY + u * 0.04f)
        quadraticTo(base.x, bowlTopY + bowlH * 1.32f, base.x + bowlW * 0.52f, bowlTopY + u * 0.04f)
        quadraticTo(base.x, bowlTopY + u * 0.18f, base.x - bowlW * 0.52f, bowlTopY + u * 0.04f)
        close()
    }
    drawPath(bowlPath, Color(0xFFB45309))
    // Decorative golden rim
    drawOval(
        color = Color(0xFFF59E0B),
        topLeft = Offset(base.x - bowlW * 0.48f, bowlTopY - u * 0.04f),
        size = Size(bowlW * 0.96f, u * 0.18f)
    )
    drawOval(
        color = Color(0xFF78350F),
        topLeft = Offset(base.x - bowlW * 0.34f, bowlTopY),
        size = Size(bowlW * 0.68f, u * 0.11f)
    )

    // Flickering outer teardrop flame
    val flameH = u * (0.64f + flicker * 0.35f)
    val outerFlame = Path().apply {
        moveTo(base.x, bowlTopY + u * 0.04f)
        cubicTo(
            base.x - u * 0.26f, bowlTopY - flameH * 0.34f,
            base.x - u * 0.14f + flameSway, bowlTopY - flameH * 0.78f,
            base.x + flameSway, bowlTopY - flameH
        )
        cubicTo(
            base.x + u * 0.14f + flameSway, bowlTopY - flameH * 0.78f,
            base.x + u * 0.26f, bowlTopY - flameH * 0.34f,
            base.x, bowlTopY + u * 0.04f
        )
        close()
    }
    drawPath(outerFlame, Color(0xFFFF8F00))

    // Bright golden-white inner flame core
    val innerH = flameH * 0.60f
    val innerFlame = Path().apply {
        moveTo(base.x, bowlTopY + u * 0.01f)
        cubicTo(
            base.x - u * 0.13f, bowlTopY - innerH * 0.38f,
            base.x - u * 0.06f + flameSway * 0.6f, bowlTopY - innerH * 0.80f,
            base.x + flameSway * 0.6f, bowlTopY - innerH
        )
        cubicTo(
            base.x + u * 0.06f + flameSway * 0.6f, bowlTopY - innerH * 0.80f,
            base.x + u * 0.13f, bowlTopY - innerH * 0.38f,
            base.x, bowlTopY + u * 0.01f
        )
        close()
    }
    drawPath(innerFlame, Color(0xFFFFF8E1))
}

private fun DrawScope.drawFestiveTricolorFlag(
    base: Offset,
    u: Float,
    idlePhase: Float,
    fastPhase: Float
) {
    val poleX = base.x - u * 0.22f
    val poleTopY = base.y - u * 1.48f
    // Metallic flagpole + golden finial knob
    drawLine(
        color = Color(0xFF94A3B8),
        start = Offset(poleX, base.y),
        end = Offset(poleX, poleTopY),
        strokeWidth = u * 0.08f,
        cap = StrokeCap.Round
    )
    drawCircle(Color(0xFFFFD54F), u * 0.085f, Offset(poleX, poleTopY - u * 0.03f))

    // Gently waving 3-band flag (Saffron, White, India Green)
    val flagW = u * 1.06f
    val bandH = u * 0.22f
    val wave1 = sin(idlePhase * 2.2f + fastPhase * 0.35f) * u * 0.08f
    val wave2 = cos(idlePhase * 2.2f + fastPhase * 0.35f) * u * 0.07f
    val bands = listOf(
        Color(0xFFFF9933),
        Color(0xFFFFFFFF),
        Color(0xFF138808)
    )
    bands.forEachIndexed { idx, bandColor ->
        val y0 = poleTopY + u * 0.06f + idx * bandH
        val y1 = y0 + bandH
        val p = Path().apply {
            moveTo(poleX + u * 0.03f, y0)
            cubicTo(
                poleX + flagW * 0.36f, y0 - wave1,
                poleX + flagW * 0.68f, y0 + wave2,
                poleX + flagW, y0 + wave1 * 0.6f
            )
            lineTo(poleX + flagW, y1 + wave1 * 0.6f)
            cubicTo(
                poleX + flagW * 0.68f, y1 + wave2,
                poleX + flagW * 0.36f, y1 - wave1,
                poleX + u * 0.03f, y1
            )
            close()
        }
        drawPath(p, bandColor)
    }

    // Crisp Ashoka Chakra navy dot & ring in center of white stripe
    val chakraCenter = Offset(
        poleX + flagW * 0.50f,
        poleTopY + u * 0.06f + bandH * 1.5f + (wave2 - wave1) * 0.25f
    )
    drawCircle(
        color = Color(0xFF1E3A8A),
        radius = bandH * 0.34f,
        center = chakraCenter,
        style = Stroke(width = u * 0.035f)
    )
    drawCircle(
        color = Color(0xFF1E3A8A),
        radius = bandH * 0.14f,
        center = chakraCenter
    )
}

private fun DrawScope.drawFestiveBirthdayCake(
    base: Offset,
    u: Float,
    idlePhase: Float,
    fastPhase: Float
) {
    val cakeW = u * 0.96f
    val cakeH = u * 0.58f
    val cakeTopY = base.y - cakeH
    val flicker = sin(fastPhase * 2.6f + idlePhase) * 0.15f
    val flameSway = sin(fastPhase * 2.0f) * u * 0.045f

    // Plate
    drawOval(
        color = Color(0xFFE2E8F0),
        topLeft = Offset(base.x - cakeW * 0.60f, base.y - u * 0.12f),
        size = Size(cakeW * 1.20f, u * 0.18f)
    )
    // Cake base layer
    drawRoundRect(
        color = Color(0xFFF472B6),
        topLeft = Offset(base.x - cakeW / 2f, cakeTopY),
        size = Size(cakeW, cakeH - u * 0.04f),
        cornerRadius = CornerRadius(u * 0.12f, u * 0.12f)
    )
    // Cream frosting top & scalloped drips
    drawRoundRect(
        color = Color(0xFFFFFBEB),
        topLeft = Offset(base.x - cakeW * 0.52f, cakeTopY - u * 0.02f),
        size = Size(cakeW * 1.04f, u * 0.20f),
        cornerRadius = CornerRadius(u * 0.10f, u * 0.10f)
    )
    val dripXs = listOf(-0.34f, -0.10f, 0.14f, 0.36f)
    dripXs.forEachIndexed { idx, dx ->
        drawCircle(
            color = Color(0xFFFFFBEB),
            radius = u * (0.09f + (idx % 2) * 0.03f),
            center = Offset(base.x + dx * cakeW, cakeTopY + u * 0.18f)
        )
    }
    // Colorful sprinkles
    drawCircle(Color(0xFF38BDF8), u * 0.045f, Offset(base.x - cakeW * 0.24f, cakeTopY + u * 0.38f))
    drawCircle(Color(0xFFFACC15), u * 0.045f, Offset(base.x + cakeW * 0.04f, cakeTopY + u * 0.42f))
    drawCircle(Color(0xFF4ADE80), u * 0.045f, Offset(base.x + cakeW * 0.26f, cakeTopY + u * 0.36f))

    // Striped candle
    val candleH = u * 0.36f
    drawRoundRect(
        color = Color(0xFF38BDF8),
        topLeft = Offset(base.x - u * 0.065f, cakeTopY - candleH),
        size = Size(u * 0.13f, candleH),
        cornerRadius = CornerRadius(u * 0.04f, u * 0.04f)
    )
    drawLine(
        color = Color.White,
        start = Offset(base.x - u * 0.055f, cakeTopY - candleH * 0.55f),
        end = Offset(base.x + u * 0.055f, cakeTopY - candleH * 0.38f),
        strokeWidth = u * 0.04f,
        cap = StrokeCap.Round
    )

    // Flickering candle flame + halo
    val flameBaseY = cakeTopY - candleH - u * 0.02f
    val flameH = u * (0.34f + flicker * 0.24f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFD54F).copy(alpha = 0.55f),
                Color.Transparent
            ),
            center = Offset(base.x + flameSway * 0.5f, flameBaseY - flameH * 0.5f),
            radius = u * 0.45f
        ),
        radius = u * 0.45f,
        center = Offset(base.x + flameSway * 0.5f, flameBaseY - flameH * 0.5f)
    )
    val flamePath = Path().apply {
        moveTo(base.x, flameBaseY)
        quadraticTo(base.x - u * 0.14f, flameBaseY - flameH * 0.48f, base.x + flameSway, flameBaseY - flameH)
        quadraticTo(base.x + u * 0.14f, flameBaseY - flameH * 0.48f, base.x, flameBaseY)
        close()
    }
    drawPath(flamePath, Color(0xFFFFB300))
    drawCircle(Color(0xFFFFFDE7), u * 0.055f, Offset(base.x + flameSway * 0.4f, flameBaseY - flameH * 0.42f))
}

private fun DrawScope.drawFestiveSantaHat(
    headTop: Offset,
    u: Float,
    idlePhase: Float,
    hop: Float
) {
    val brimW = u * 0.88f
    val brimH = u * 0.20f
    val pomBounce = sin(idlePhase * 2.2f) * u * 0.05f - hop * u * 0.10f
    val tipPos = Offset(headTop.x + u * 0.56f, headTop.y - u * 0.48f + pomBounce)

    // Crimson tilted Santa hat cone drooping to the right
    val hatPath = Path().apply {
        moveTo(headTop.x - brimW * 0.44f, headTop.y + u * 0.02f)
        quadraticTo(
            headTop.x - u * 0.02f, headTop.y - u * 0.86f,
            tipPos.x, tipPos.y
        )
        quadraticTo(
            headTop.x + u * 0.34f, headTop.y - u * 0.32f,
            headTop.x + brimW * 0.44f, headTop.y + u * 0.02f
        )
        close()
    }
    drawPath(hatPath, Color(0xFFDC2626))

    // Fluffy white fur brim
    drawRoundRect(
        color = Color(0xFFFFFFFF),
        topLeft = Offset(headTop.x - brimW / 2f, headTop.y - brimH * 0.52f),
        size = Size(brimW, brimH),
        cornerRadius = CornerRadius(brimH / 2f, brimH / 2f)
    )
    // Bouncing white pom-pom
    drawCircle(
        color = Color(0xFFFFFFFF),
        radius = u * 0.145f,
        center = tipPos
    )
}

private fun DrawScope.drawFestivePartyHat(
    headTop: Offset,
    u: Float,
    primaryCone: Color,
    stripeColor: Color,
    pomColor: Color
) {
    val baseW = u * 0.68f
    val hatH = u * 0.78f
    val apex = Offset(headTop.x + u * 0.06f, headTop.y - hatH)

    val cone = Path().apply {
        moveTo(headTop.x - baseW / 2f, headTop.y + u * 0.04f)
        lineTo(apex.x, apex.y)
        lineTo(headTop.x + baseW / 2f, headTop.y + u * 0.04f)
        close()
    }
    drawPath(cone, primaryCone)

    // Diagonal festive stripes across cone
    drawLine(
        color = stripeColor,
        start = Offset(headTop.x - baseW * 0.30f, headTop.y - hatH * 0.28f),
        end = Offset(headTop.x + baseW * 0.28f, headTop.y - hatH * 0.44f),
        strokeWidth = u * 0.075f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color.White.copy(alpha = 0.85f),
        start = Offset(headTop.x - baseW * 0.16f, headTop.y - hatH * 0.60f),
        end = Offset(headTop.x + baseW * 0.18f, headTop.y - hatH * 0.68f),
        strokeWidth = u * 0.06f,
        cap = StrokeCap.Round
    )
    // Bright pom-pom on top
    drawCircle(pomColor, u * 0.12f, apex)
    // Crisp brim dots
    drawCircle(stripeColor, u * 0.055f, Offset(headTop.x - baseW * 0.38f, headTop.y + u * 0.03f))
    drawCircle(pomColor, u * 0.055f, Offset(headTop.x, headTop.y + u * 0.05f))
    drawCircle(stripeColor, u * 0.055f, Offset(headTop.x + baseW * 0.38f, headTop.y + u * 0.03f))
}

private fun DrawScope.drawHoliBodySmudges(
    bodyCenter: Offset,
    u: Float
) {
    // Soft colorful gulal cheek smudges & playful pigment specks on body
    drawOval(
        color = Color(0xFFEC4899).copy(alpha = 0.72f),
        topLeft = Offset(bodyCenter.x - u * 0.48f, bodyCenter.y - u * 0.24f),
        size = Size(u * 0.26f, u * 0.16f)
    )
    drawOval(
        color = Color(0xFFFACC15).copy(alpha = 0.76f),
        topLeft = Offset(bodyCenter.x + u * 0.22f, bodyCenter.y - u * 0.22f),
        size = Size(u * 0.26f, u * 0.16f)
    )
    drawCircle(
        color = Color(0xFF22D3EE).copy(alpha = 0.74f),
        radius = u * 0.10f,
        center = Offset(bodyCenter.x - u * 0.20f, bodyCenter.y + u * 0.24f)
    )
    drawCircle(
        color = Color(0xFF4ADE80).copy(alpha = 0.74f),
        radius = u * 0.085f,
        center = Offset(bodyCenter.x + u * 0.28f, bodyCenter.y + u * 0.20f)
    )
    drawCircle(
        color = Color(0xFFFB923C).copy(alpha = 0.72f),
        radius = u * 0.07f,
        center = Offset(bodyCenter.x + u * 0.04f, bodyCenter.y - u * 0.44f)
    )
}
