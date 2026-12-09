package com.unideck.app.ui.settings.companions

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val SUPPORTED_COMPANIONS = setOf("rabbit", "bee", "penguin", "cat")

private val sharedGearPath: ThreadLocal<Path> = ThreadLocal.withInitial { Path() }
private val sharedGlintPath: ThreadLocal<Path> = ThreadLocal.withInitial { Path() }

@Composable
fun SettingsCompanionHero(
    companionEnabled: Boolean,
    selectedCompanion: String,
    hapticsEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val normalizedId = selectedCompanion.trim().lowercase()
    val effectiveState = if (companionEnabled && normalizedId in SUPPORTED_COMPANIONS) {
        true to normalizedId
    } else {
        false to "gears"
    }

    var tapCount by remember { mutableIntStateOf(0) }
    val gearSpeedMultiplier = remember { Animatable(1f) }
    val hopProgress = remember { Animatable(0f) }

    LaunchedEffect(tapCount) {
        if (tapCount == 0) return@LaunchedEffect
        launch {
            gearSpeedMultiplier.snapTo(2.6f)
            gearSpeedMultiplier.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1_200, easing = FastOutSlowInEasing)
            )
        }
        launch {
            hopProgress.snapTo(0f)
            hopProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)
            )
            hopProgress.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.48f, stiffness = 360f)
            )
        }
    }

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .width(200.dp)
            .height(112.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                if (hapticsEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                tapCount++
            },
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = effectiveState,
            transitionSpec = {
                (fadeIn(animationSpec = tween(220)) +
                    scaleIn(initialScale = 0.92f, animationSpec = tween(220)))
                    .togetherWith(
                        fadeOut(animationSpec = tween(180)) +
                            scaleOut(targetScale = 0.92f, animationSpec = tween(180))
                    )
                    .using(SizeTransform(clip = false))
            },
            label = "settings_companion_hero"
        ) { targetState ->
            key(targetState) {
                val (enabled, companionId) = targetState
                val speed = gearSpeedMultiplier.value
                val hop = hopProgress.value
                if (!enabled) {
                    PlainMechanicalGearsHero(
                        speedMultiplier = speed,
                        hopProgress = hop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    when (companionId) {
                        "rabbit" -> RabbitMechanicHero(
                            speedMultiplier = speed,
                            hopProgress = hop,
                            modifier = Modifier.fillMaxSize()
                        )
                        "bee" -> BeeMechanicHero(
                            speedMultiplier = speed,
                            hopProgress = hop,
                            modifier = Modifier.fillMaxSize()
                        )
                        "penguin" -> PenguinMechanicHero(
                            speedMultiplier = speed,
                            hopProgress = hop,
                            modifier = Modifier.fillMaxSize()
                        )
                        "cat" -> CatMechanicHero(
                            speedMultiplier = speed,
                            hopProgress = hop,
                            modifier = Modifier.fillMaxSize()
                        )
                        else -> PlainMechanicalGearsHero(
                            speedMultiplier = speed,
                            hopProgress = hop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlainMechanicalGearsHero(
    speedMultiplier: Float,
    hopProgress: Float,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "plain_gears_hero")
    val baseMainAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "plain_main_gear"
    )
    val basePinionAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = -360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "plain_pinion_gear"
    )
    val glintPulse by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "plain_glint_pulse"
    )

    val primary = cs.primary
    val secondary = cs.secondary
    val tertiary = cs.tertiary
    val hubColor = cs.onPrimaryContainer
    val axleColor = cs.surfaceContainerHighest

    val boostOffset = (speedMultiplier - 1f) * 38f + hopProgress * 14f
    val mainRotation = baseMainAngle + boostOffset
    val pinionRotation = basePinionAngle - boostOffset * 1.5f

    Canvas(modifier = modifier.fillMaxSize()) {
        val mainCenter = Offset(size.width * 0.48f, size.height * 0.56f - hopProgress * 3.dp.toPx())
        val orbitRadius = size.minDimension * 0.43f

        // Orbital motion arcs
        drawArc(
            color = primary.copy(alpha = 0.24f),
            startAngle = -38f + mainRotation * 0.28f,
            sweepAngle = 72f,
            useCenter = false,
            topLeft = Offset(mainCenter.x - orbitRadius, mainCenter.y - orbitRadius),
            size = Size(orbitRadius * 2f, orbitRadius * 2f),
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        )
        drawArc(
            color = tertiary.copy(alpha = 0.24f),
            startAngle = 142f + mainRotation * 0.28f,
            sweepAngle = 68f,
            useCenter = false,
            topLeft = Offset(mainCenter.x - orbitRadius, mainCenter.y - orbitRadius),
            size = Size(orbitRadius * 2f, orbitRadius * 2f),
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        )

        drawMechanicalGearsCluster(
            primaryColor = primary,
            secondaryColor = secondary,
            tertiaryColor = tertiary,
            hubColor = hubColor,
            axleColor = axleColor,
            mainRotationDeg = mainRotation,
            pinionRotationDeg = pinionRotation,
            mainGearCenter = mainCenter
        )

        // Subtle 4-point glints
        val glintPath = sharedGlintPath.get() ?: Path().also { sharedGlintPath.set(it) }
        drawStarGlint(
            path = glintPath,
            center = Offset(size.width * 0.22f, size.height * 0.28f),
            radius = 4.2.dp.toPx() * (0.75f + 0.25f * glintPulse),
            color = tertiary.copy(alpha = 0.55f * glintPulse)
        )
        drawStarGlint(
            path = glintPath,
            center = Offset(size.width * 0.80f, size.height * 0.68f),
            radius = 3.5.dp.toPx() * (0.75f + 0.25f * (1.4f - glintPulse)),
            color = primary.copy(alpha = 0.5f * glintPulse)
        )
    }
}

internal fun DrawScope.drawMechanicalGearsCluster(
    primaryColor: Color,
    secondaryColor: Color,
    tertiaryColor: Color,
    hubColor: Color,
    axleColor: Color,
    mainRotationDeg: Float,
    pinionRotationDeg: Float,
    lowerGearRotationDeg: Float = -mainRotationDeg * 1.15f,
    mainGearCenter: Offset = Offset(size.width * 0.48f, size.height * 0.56f),
    mainGearRadius: Float = size.minDimension * 0.34f,
    pinionCenter: Offset = Offset(size.width * 0.69f, size.height * 0.31f),
    pinionRadius: Float = size.minDimension * 0.19f,
    lowerGearCenter: Offset = Offset(size.width * 0.28f, size.height * 0.68f),
    lowerGearRadius: Float = size.minDimension * 0.17f
) {
    val gearPath = sharedGearPath.get() ?: Path().also { sharedGearPath.set(it) }

    drawMechanicalGear(
        path = gearPath,
        center = pinionCenter,
        radius = pinionRadius,
        teeth = 8,
        spokes = 4,
        rotationDeg = pinionRotationDeg + 22f,
        bodyColor = tertiaryColor,
        hubColor = hubColor,
        axleColor = axleColor
    )

    drawMechanicalGear(
        path = gearPath,
        center = lowerGearCenter,
        radius = lowerGearRadius,
        teeth = 7,
        spokes = 4,
        rotationDeg = lowerGearRotationDeg + 15f,
        bodyColor = secondaryColor,
        hubColor = hubColor,
        axleColor = axleColor
    )

    drawMechanicalGear(
        path = gearPath,
        center = mainGearCenter,
        radius = mainGearRadius,
        teeth = 12,
        spokes = 6,
        rotationDeg = mainRotationDeg,
        bodyColor = primaryColor,
        hubColor = hubColor,
        axleColor = axleColor
    )
}

private fun DrawScope.drawMechanicalGear(
    path: Path,
    center: Offset,
    radius: Float,
    teeth: Int,
    spokes: Int,
    rotationDeg: Float,
    bodyColor: Color,
    hubColor: Color,
    axleColor: Color
) {
    if (radius <= 0f || teeth <= 0) return
    val rootRadius = radius * 0.77f
    val channelOuterRadius = radius * 0.61f
    val channelInnerRadius = radius * 0.35f
    val hubRadius = radius * 0.31f
    val axleRadius = radius * 0.17f

    rotate(degrees = rotationDeg, pivot = center) {
        path.rewind()
        val step = (2.0 * PI) / teeth
        val valleyHalf = step * 0.24
        val toothHalf = step * 0.26

        for (i in 0 until teeth) {
            val a0 = i * step
            val a1 = a0 + valleyHalf * 0.45
            val a2 = a0 + valleyHalf
            val a3 = a2 + toothHalf * 0.26
            val a4 = a3 + toothHalf * 0.74
            val a5 = a4 + toothHalf * 0.26

            val x1 = center.x + rootRadius * cos(a1).toFloat()
            val y1 = center.y + rootRadius * sin(a1).toFloat()
            val x2 = center.x + rootRadius * cos(a2).toFloat()
            val y2 = center.y + rootRadius * sin(a2).toFloat()
            val x3 = center.x + radius * cos(a3).toFloat()
            val y3 = center.y + radius * sin(a3).toFloat()
            val x4 = center.x + radius * cos(a4).toFloat()
            val y4 = center.y + radius * sin(a4).toFloat()
            val x5 = center.x + rootRadius * cos(a5).toFloat()
            val y5 = center.y + rootRadius * sin(a5).toFloat()

            if (i == 0) {
                path.moveTo(x1, y1)
            } else {
                path.lineTo(x1, y1)
            }
            path.lineTo(x2, y2)
            path.lineTo(x3, y3)
            path.lineTo(x4, y4)
            path.lineTo(x5, y5)
        }
        path.close()
        drawPath(path = path, color = bodyColor)

        // Recessed inner channel
        drawCircle(
            color = axleColor.copy(alpha = 0.28f),
            radius = channelOuterRadius,
            center = center
        )
        drawCircle(
            color = hubColor.copy(alpha = 0.22f),
            radius = (channelOuterRadius + channelInnerRadius) * 0.5f,
            center = center,
            style = Stroke(width = (channelOuterRadius - channelInnerRadius) * 0.45f)
        )

        // Radial spokes
        val spokeStroke = (radius * 0.13f).coerceAtLeast(1.5f)
        val spokeStep = (2.0 * PI) / spokes
        for (s in 0 until spokes) {
            val angle = s * spokeStep
            val end = Offset(
                x = center.x + channelOuterRadius * cos(angle).toFloat(),
                y = center.y + channelOuterRadius * sin(angle).toFloat()
            )
            drawLine(
                color = bodyColor,
                start = center,
                end = end,
                strokeWidth = spokeStroke,
                cap = StrokeCap.Round
            )
        }

        // Center hub & axle bolt
        drawCircle(
            color = hubColor,
            radius = hubRadius,
            center = center
        )
        drawCircle(
            color = axleColor,
            radius = axleRadius,
            center = center
        )
        val slotHalf = axleRadius * 0.58f
        drawLine(
            color = hubColor.copy(alpha = 0.72f),
            start = Offset(center.x - slotHalf, center.y),
            end = Offset(center.x + slotHalf, center.y),
            strokeWidth = (axleRadius * 0.28f).coerceAtLeast(1.2f),
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawStarGlint(
    path: Path,
    center: Offset,
    radius: Float,
    color: Color
) {
    val inner = radius * 0.28f
    path.rewind()
    path.moveTo(center.x, center.y - radius)
    path.lineTo(center.x + inner, center.y - inner)
    path.lineTo(center.x + radius, center.y)
    path.lineTo(center.x + inner, center.y + inner)
    path.lineTo(center.x, center.y + radius)
    path.lineTo(center.x - inner, center.y + inner)
    path.lineTo(center.x - radius, center.y)
    path.lineTo(center.x - inner, center.y - inner)
    path.close()
    drawPath(path = path, color = color)
}
