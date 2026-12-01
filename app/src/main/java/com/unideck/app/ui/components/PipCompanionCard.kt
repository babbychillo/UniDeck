package com.unideck.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.domain.PipCompanionState
import com.unideck.app.domain.PipInsightKind
import com.unideck.app.domain.PipMood
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun PipCompanionCard(
    state: PipCompanionState,
    hapticsEnabled: Boolean,
    eventPulse: Int = 0,
    lastLoggedStatus: String? = null,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()
    val interactionSource = remember { MutableInteractionSource() }

    var insightKind by remember { mutableStateOf(PipInsightKind.SKIP_BUFFER) }
    var tapPulse by remember { mutableIntStateOf(0) }
    var isBouncing by remember { mutableStateOf(false) }

    val burstProgress = remember { Animatable(0f) }

    LaunchedEffect(tapPulse, eventPulse) {
        if (tapPulse + eventPulse > 0) {
            isBouncing = true
            delay(140L)
            isBouncing = false
        }
    }

    LaunchedEffect(eventPulse) {
        if (eventPulse > 0) {
            val isPresentTap = lastLoggedStatus != null &&
                AttendanceStatus.normalize(lastLoggedStatus) == AttendanceStatus.PRESENT
            val shouldCelebrate = isPresentTap || state.isStreakMilestone || state.isTargetMilestone
            if (shouldCelebrate) {
                burstProgress.snapTo(0f)
                burstProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing)
                )
                burstProgress.snapTo(0f)
            }
        }
    }

    val bounceScale by animateFloatAsState(
        targetValue = if (isBouncing) 1.12f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "pipBounceScale"
    )

    val visorPerk by animateFloatAsState(
        targetValue = if (isBouncing) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "pipVisorPerk"
    )

    val currentInsight = state.insightFor(insightKind)
    val cardShape = RoundedCornerShape(24.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pip_companion_card")
            .clip(cardShape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button
            ) {
                if (hapticsEnabled) {
                    haptics.tick()
                }
                insightKind = insightKind.next()
                tapPulse += 1
            }
            .semantics {
                contentDescription = "Pip companion: ${state.headline}. $currentInsight. Tap to cycle insights."
            },
        shape = cardShape,
        color = cs.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(56.dp),
                contentAlignment = Alignment.Center
            ) {
                val primary = cs.primary
                val onPrimary = cs.onPrimary
                val primaryContainer = cs.primaryContainer
                val onPrimaryContainer = cs.onPrimaryContainer
                val secondary = cs.secondary
                val tertiary = cs.tertiary

                Canvas(
                    modifier = Modifier
                        .size(56.dp)
                        .graphicsLayer {
                            scaleX = bounceScale
                            scaleY = bounceScale
                        }
                ) {
                    drawPipRobotHead(
                        mood = state.mood,
                        visorPerk = visorPerk,
                        primary = primary,
                        onPrimary = onPrimary,
                        primaryContainer = primaryContainer,
                        onPrimaryContainer = onPrimaryContainer,
                        secondary = secondary,
                        tertiary = tertiary
                    )

                    val p = burstProgress.value
                    if (p > 0f) {
                        drawPipCelebrationBurst(
                            progress = p,
                            primary = primary,
                            secondary = secondary,
                            tertiary = tertiary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = state.headline,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    PipInsightDots(
                        activeKind = insightKind,
                        activeColor = cs.primary,
                        inactiveColor = cs.onSurfaceVariant.copy(alpha = 0.28f)
                    )
                }

                AnimatedContent(
                    targetState = insightKind to currentInsight,
                    transitionSpec = {
                        fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                    },
                    label = "pipInsightText"
                ) { (_, text) ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun PipInsightDots(
    activeKind: PipInsightKind,
    activeColor: Color,
    inactiveColor: Color
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PipInsightKind.entries.forEach { kind ->
            val isActive = kind == activeKind
            Box(
                modifier = Modifier
                    .height(5.dp)
                    .width(if (isActive) 12.dp else 5.dp)
                    .clip(CircleShape)
                    .background(if (isActive) activeColor else inactiveColor)
            )
        }
    }
}

private fun DrawScope.drawPipRobotHead(
    mood: PipMood,
    visorPerk: Float,
    primary: Color,
    onPrimary: Color,
    primaryContainer: Color,
    onPrimaryContainer: Color,
    secondary: Color,
    tertiary: Color
) {
    val w = size.width
    val h = size.height
    val cx = w / 2f

    // Antenna stem & node
    val antennaTopY = h * 0.08f - (visorPerk * 1.5.dp.toPx())
    val headTopY = h * 0.24f
    val antennaColor = when (mood) {
        PipMood.THRIVING -> tertiary
        PipMood.ALERT -> primary
        PipMood.IDLE -> secondary
    }

    drawLine(
        color = onPrimaryContainer.copy(alpha = 0.5f),
        start = Offset(cx, headTopY),
        end = Offset(cx, antennaTopY + 3.dp.toPx()),
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawCircle(
        color = antennaColor,
        radius = 3.2.dp.toPx(),
        center = Offset(cx, antennaTopY + 1.5.dp.toPx())
    )

    // Side ear pods
    val earW = 3.5.dp.toPx()
    val earH = h * 0.22f
    val earY = h * 0.45f
    drawRoundRect(
        color = secondary.copy(alpha = 0.7f),
        topLeft = Offset(w * 0.08f, earY),
        size = Size(earW, earH),
        cornerRadius = CornerRadius(2.dp.toPx())
    )
    drawRoundRect(
        color = secondary.copy(alpha = 0.7f),
        topLeft = Offset(w * 0.92f - earW, earY),
        size = Size(earW, earH),
        cornerRadius = CornerRadius(2.dp.toPx())
    )

    // Main geometric head shell
    val headLeft = w * 0.14f
    val headWidth = w * 0.72f
    val headHeight = h * 0.64f
    val headCorner = CornerRadius(12.dp.toPx(), 12.dp.toPx())

    drawRoundRect(
        color = primaryContainer,
        topLeft = Offset(headLeft, headTopY),
        size = Size(headWidth, headHeight),
        cornerRadius = headCorner
    )
    drawRoundRect(
        color = primary.copy(alpha = 0.45f),
        topLeft = Offset(headLeft, headTopY),
        size = Size(headWidth, headHeight),
        cornerRadius = headCorner,
        style = Stroke(width = 1.6.dp.toPx())
    )

    // Inner visor screen
    val visorMarginX = headWidth * 0.13f
    val visorMarginY = headHeight * 0.20f
    val visorLeft = headLeft + visorMarginX
    val visorTop = headTopY + visorMarginY
    val visorWidth = headWidth - (visorMarginX * 2f)
    val visorHeight = headHeight - (visorMarginY * 2f)

    drawRoundRect(
        color = primary,
        topLeft = Offset(visorLeft, visorTop),
        size = Size(visorWidth, visorHeight),
        cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
    )

    // Expressive eyes inside visor
    val eyeCy = visorTop + visorHeight * 0.50f - (visorPerk * 1.2.dp.toPx())
    val leftEyeX = visorLeft + visorWidth * 0.30f
    val rightEyeX = visorLeft + visorWidth * 0.70f
    val eyeStroke = 2.2.dp.toPx()

    when (mood) {
        PipMood.THRIVING -> {
            // Happy upward curved arcs + subtle sparkle accent
            val arcW = visorWidth * 0.18f
            val arcH = visorHeight * 0.24f
            for (eyeX in listOf(leftEyeX, rightEyeX)) {
                val path = Path().apply {
                    moveTo(eyeX - arcW, eyeCy + arcH * 0.25f)
                    quadraticTo(eyeX, eyeCy - arcH * 0.85f, eyeX + arcW, eyeCy + arcH * 0.25f)
                }
                drawPath(
                    path = path,
                    color = onPrimary,
                    style = Stroke(width = eyeStroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
            // Tiny sparkle diamond on top-right of visor
            val sx = visorLeft + visorWidth * 0.84f
            val sy = visorTop + visorHeight * 0.24f
            val sr = 2.0.dp.toPx() + (visorPerk * 0.8.dp.toPx())
            val sparkle = Path().apply {
                moveTo(sx, sy - sr)
                lineTo(sx + sr * 0.45f, sy - sr * 0.45f)
                lineTo(sx + sr, sy)
                lineTo(sx + sr * 0.45f, sy + sr * 0.45f)
                lineTo(sx, sy + sr)
                lineTo(sx - sr * 0.45f, sy + sr * 0.45f)
                lineTo(sx - sr, sy)
                lineTo(sx - sr * 0.45f, sy - sr * 0.45f)
                close()
            }
            drawPath(path = sparkle, color = onPrimary.copy(alpha = 0.9f))
        }

        PipMood.ALERT -> {
            // Focused / determined eyes (angled brows + crisp pill pupils)
            val eyeW = visorWidth * 0.15f
            val tilt = visorHeight * 0.14f
            val leftPath = Path().apply {
                moveTo(leftEyeX - eyeW, eyeCy - tilt)
                lineTo(leftEyeX + eyeW, eyeCy + tilt * 0.5f)
            }
            val rightPath = Path().apply {
                moveTo(rightEyeX - eyeW, eyeCy + tilt * 0.5f)
                lineTo(rightEyeX + eyeW, eyeCy - tilt)
            }
            drawPath(
                path = leftPath,
                color = onPrimary,
                style = Stroke(width = eyeStroke, cap = StrokeCap.Round)
            )
            drawPath(
                path = rightPath,
                color = onPrimary,
                style = Stroke(width = eyeStroke, cap = StrokeCap.Round)
            )
            val pupilR = 1.8.dp.toPx() + (visorPerk * 0.5.dp.toPx())
            drawCircle(color = onPrimary, radius = pupilR, center = Offset(leftEyeX, eyeCy + 2.5.dp.toPx()))
            drawCircle(color = onPrimary, radius = pupilR, center = Offset(rightEyeX, eyeCy + 2.5.dp.toPx()))
        }

        PipMood.IDLE -> {
            // Relaxed calm rounded pill eyes
            val pillW = 5.5.dp.toPx()
            val pillH = 2.6.dp.toPx() + (visorPerk * 1.2.dp.toPx())
            for (eyeX in listOf(leftEyeX, rightEyeX)) {
                drawRoundRect(
                    color = onPrimary,
                    topLeft = Offset(eyeX - pillW / 2f, eyeCy - pillH / 2f),
                    size = Size(pillW, pillH),
                    cornerRadius = CornerRadius(pillH / 2f, pillH / 2f)
                )
            }
        }
    }
}

private fun DrawScope.drawPipCelebrationBurst(
    progress: Float,
    primary: Color,
    secondary: Color,
    tertiary: Color
) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val baseRadius = size.minDimension * 0.34f
    val maxTravel = size.minDimension * 0.24f
    val alpha = (1f - progress).coerceIn(0f, 1f)
    val palette = listOf(primary, secondary, tertiary)
    val particleCount = 8

    for (i in 0 until particleCount) {
        val angle = (i.toFloat() / particleCount) * (2f * PI.toFloat()) - (PI.toFloat() / 2f)
        val dist = baseRadius + (maxTravel * progress)
        val px = cx + cos(angle) * dist
        val py = cy + sin(angle) * dist
        val color = palette[i % palette.size].copy(alpha = alpha)
        val r = (2.4.dp.toPx() * (1f - progress * 0.4f)).coerceAtLeast(0.8f)

        if (i % 2 == 0) {
            drawCircle(
                color = color,
                radius = r,
                center = Offset(px, py)
            )
        } else {
            val innerDist = dist - 3.5.dp.toPx() * (1f - progress * 0.5f)
            drawLine(
                color = color,
                start = Offset(cx + cos(angle) * innerDist, cy + sin(angle) * innerDist),
                end = Offset(px, py),
                strokeWidth = 1.8.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}
