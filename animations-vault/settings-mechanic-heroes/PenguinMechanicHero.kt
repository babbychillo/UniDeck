package com.unideck.app.ui.settings.companions

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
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
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

private class PenguinHeroPaths {
    val body = Path()
    val belly = Path()
    val leftFoot = Path()
    val rightFoot = Path()
    val beak = Path()
    val leftFlipper = Path()
    val rightFlipper = Path()
    val scarfTailUpper = Path()
    val scarfTailLower = Path()
    val wrenchShaft = Path()
    val wrenchJaw = Path()
    val fishTail = Path()
    val effortWave1 = Path()
    val effortWave2 = Path()
}

private val PenguinCoatColor = Color(0xFF2B3648)
private val PenguinBellyColor = Color(0xFFFDFEFE)
private val PenguinBeakOrange = Color(0xFFFF9F1C)
private val PenguinBlushColor = Color(0xFFFF8FA3)
private val PenguinInkColor = Color(0xFF151C26)
private val ScarfOrangeColor = Color(0xFFFF7B3D)
private val ScarfWhiteColor = Color(0xFFFDFEFE)
private val FishBlueColor = Color(0xFF56CFE1)
private val FishHighlightColor = Color(0xFFB8F2FF)
private val FrostCyanColor = Color(0xFF7CE8FF)

/**
 * "The Cozy Workshop Pusher"
 * UniDeck bold-outlined kawaii slate-black penguin wearing a striped orange-and-white scarf,
 * leaning into an oversized two-handed wrench hooked onto the main gear while its light-blue
 * fish rests near the lower-left gear.
 */
@Composable
internal fun PenguinMechanicHero(
    speedMultiplier: Float,
    hopProgress: Float,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val paths = remember { PenguinHeroPaths() }
    val currentSpeed by rememberUpdatedState(speedMultiplier)

    // Smoothly accumulated phases so speedMultiplier boosts never cause gear or push jumps.
    var mainGearBaseDeg by remember { mutableFloatStateOf(0f) }
    var pushPhaseRad by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastNanos = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = now
                val speed = currentSpeed.coerceAtLeast(0.25f)
                // Base gear speed: 24 deg/s clockwise; push cycle: ~0.85 Hz
                mainGearBaseDeg = (mainGearBaseDeg + dt * 24f * speed) % 360f
                pushPhaseRad = (pushPhaseRad + dt * 5.2f * speed) % (2f * PI.toFloat())
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "penguin_hero_ambient")
    val fishCycle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "fish_wiggle_cycle"
    )
    val frostCycle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "frost_drift_cycle"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val u = size.minDimension / 112f
        if (u <= 0f) return@Canvas

        // Heave-ho push wave (-1..1) and forward effort (0..1)
        val pushWave = sin(pushPhaseRad)
        val effort = ((pushWave + 1f) * 0.5f).pow(1.45f)
        val gearSurgeDeg = effort * 4.5f
        val mainDeg = mainGearBaseDeg + gearSurgeDeg
        val pinionDeg = -mainDeg * (12f / 7f) + 14f
        val lowerDeg = -mainDeg * 1.15f

        val mainGearCenter = Offset(w * 0.48f, h * 0.56f)
        val mainGearRadius = size.minDimension * 0.34f
        val lowerGearCenter = Offset(w * 0.28f, h * 0.68f)
        val lowerGearRadius = size.minDimension * 0.17f

        // 1. Interlocking mechanical gears cluster
        drawMechanicalGearsCluster(
            primaryColor = cs.primary,
            secondaryColor = cs.secondary,
            tertiaryColor = cs.tertiary,
            hubColor = cs.surfaceContainerHighest,
            axleColor = cs.onPrimaryContainer,
            mainRotationDeg = mainDeg,
            pinionRotationDeg = pinionDeg,
            lowerGearRotationDeg = lowerDeg,
            mainGearCenter = mainGearCenter,
            mainGearRadius = mainGearRadius,
            lowerGearCenter = lowerGearCenter,
            lowerGearRadius = lowerGearRadius
        )

        // 2. Light-blue Fish prop near the lower-left gear (occasional tail-flip hop ~3.5s loop)
        drawLittleFishProp(
            paths = paths,
            baseCenter = Offset(
                x = (lowerGearCenter.x - lowerGearRadius - 12f * u).coerceAtLeast(16f * u),
                y = lowerGearCenter.y + 8f * u
            ),
            u = u,
            fishCycle = fishCycle,
            hopProgress = hopProgress
        )

        // 3. Drifting icy-cyan frost motes & tiny snowflakes around the penguin
        val penguinAnchor = Offset(
            x = (mainGearCenter.x + mainGearRadius + 27f * u).coerceAtMost(w - 22f * u),
            y = h * 0.85f
        )
        drawFrostMotes(
            center = Offset(penguinAnchor.x, penguinAnchor.y - 24f * u),
            u = u,
            frostCycle = frostCycle
        )

        // 4. Penguin + oversized wrench + fluttering scarf + effort lines
        drawPushingPenguinAndWrench(
            paths = paths,
            penguinBase = penguinAnchor,
            toothHookTarget = Offset(
                x = mainGearCenter.x + mainGearRadius * 0.87f,
                y = mainGearCenter.y - mainGearRadius * 0.40f
            ),
            u = u,
            pushWave = pushWave,
            pushPhaseRad = pushPhaseRad,
            effort = effort,
            speedMultiplier = speedMultiplier,
            hopProgress = hopProgress,
            wrenchBodyColor = cs.surfaceContainerHighest,
            wrenchAccentColor = cs.onPrimaryContainer
        )
    }
}

private fun DrawScope.drawLittleFishProp(
    paths: PenguinHeroPaths,
    baseCenter: Offset,
    u: Float,
    fishCycle: Float,
    hopProgress: Float
) {
    // Occasional tail-flip hop in the last ~25% of the 3.5s loop
    val flipWindow = if (fishCycle in 0.70f..0.95f) (fishCycle - 0.70f) / 0.25f else 0f
    val hopArc = if (flipWindow > 0f) sin(flipWindow * PI.toFloat()) else 0f
    val fishHopY = -(hopArc * 6.5f + hopProgress * 3.5f) * u
    val bodyTilt = -8f + if (flipWindow > 0f) sin(flipWindow * 4f * PI.toFloat()) * 15f else 0f
    val tailWag = if (flipWindow > 0f) sin(flipWindow * 6f * PI.toFloat()) * 20f else sin(fishCycle * 2f * PI.toFloat()) * 4f

    val cx = baseCenter.x
    val cy = baseCenter.y + fishHopY

    rotate(degrees = bodyTilt, pivot = Offset(cx, cy)) {
        // Forked tail with extra wag
        rotate(degrees = tailWag, pivot = Offset(cx - 5.5f * u, cy)) {
            paths.fishTail.reset()
            paths.fishTail.moveTo(cx - 4.8f * u, cy)
            paths.fishTail.lineTo(cx - 10.5f * u, cy - 4.0f * u)
            paths.fishTail.lineTo(cx - 8.8f * u, cy)
            paths.fishTail.lineTo(cx - 10.5f * u, cy + 4.0f * u)
            paths.fishTail.close()
            drawPath(paths.fishTail, color = FishBlueColor)
            drawPath(
                paths.fishTail,
                color = PenguinInkColor,
                style = Stroke(width = 1.6f * u, join = StrokeJoin.Round)
            )
        }

        // Plump fish body
        val bodyTopLeft = Offset(cx - 6.2f * u, cy - 4.5f * u)
        val bodySize = Size(13.2f * u, 9.0f * u)
        drawOval(color = FishBlueColor, topLeft = bodyTopLeft, size = bodySize)
        drawOval(
            color = PenguinInkColor,
            topLeft = bodyTopLeft,
            size = bodySize,
            style = Stroke(width = 1.7f * u)
        )
        // Specular highlight & eye
        drawCircle(
            color = FishHighlightColor.copy(alpha = 0.85f),
            radius = 1.2f * u,
            center = Offset(cx - 0.5f * u, cy - 1.8f * u)
        )
        drawCircle(
            color = PenguinInkColor,
            radius = 1.15f * u,
            center = Offset(cx + 3.2f * u, cy - 0.7f * u)
        )
        drawCircle(
            color = Color.White,
            radius = 0.45f * u,
            center = Offset(cx + 3.5f * u, cy - 1.0f * u)
        )
    }
}

private fun DrawScope.drawFrostMotes(
    center: Offset,
    u: Float,
    frostCycle: Float
) {
    // 5 deterministic drifting icy-cyan motes / tiny snowflakes
    for (i in 0 until 5) {
        val phase = (frostCycle + i * 0.21f) % 1f
        val angle = i * 1.25f + phase * 1.4f
        val radiusX = (15f + (i % 3) * 6f) * u
        val driftY = -phase * 22f * u + (i % 2) * 8f * u
        val mx = center.x + cos(angle) * radiusX
        val my = center.y + driftY
        val alpha = sin(phase * PI.toFloat()).coerceIn(0f, 1f) * 0.85f

        if (i % 2 == 0) {
            // Tiny 6-point frost glint
            val arm = (2.1f + (i % 2) * 0.6f) * u
            val moteColor = FrostCyanColor.copy(alpha = alpha)
            for (k in 0 until 3) {
                val a = k * (PI.toFloat() / 3f) + phase * 0.8f
                val dx = cos(a) * arm
                val dy = sin(a) * arm
                drawLine(
                    color = moteColor,
                    start = Offset(mx - dx, my - dy),
                    end = Offset(mx + dx, my + dy),
                    strokeWidth = 1.05f * u,
                    cap = StrokeCap.Round
                )
            }
        } else {
            drawCircle(
                color = FishHighlightColor.copy(alpha = alpha),
                radius = 1.4f * u,
                center = Offset(mx, my)
            )
        }
    }
}

private fun DrawScope.drawPushingPenguinAndWrench(
    paths: PenguinHeroPaths,
    penguinBase: Offset,
    toothHookTarget: Offset,
    u: Float,
    pushWave: Float,
    pushPhaseRad: Float,
    effort: Float,
    speedMultiplier: Float,
    hopProgress: Float,
    wrenchBodyColor: Color,
    wrenchAccentColor: Color
) {
    val hopLift = hopProgress * 7f * u
    val waddleDeg = -pushWave * 8f
    val leanDeg = -effort * 6f
    val totalTiltDeg = waddleDeg + leanDeg
    val squashY = (1.0f - effort * 0.06f - hopProgress * 0.04f).coerceIn(0.90f, 1.04f)
    val stretchX = 1.0f + (1.0f - squashY) * 0.7f

    val pivot = Offset(penguinBase.x, penguinBase.y - hopLift)
    val leanRad = totalTiltDeg * (PI.toFloat() / 180f)

    // Compute where the penguin's gripping hands sit in world space so the wrench stays locked to the cog tooth
    val localGrip = Offset(-13.5f * u, -21f * u * squashY)
    val gripWorld = Offset(
        x = pivot.x + localGrip.x * cos(leanRad) - localGrip.y * sin(leanRad),
        y = pivot.y + localGrip.x * sin(leanRad) + localGrip.y * cos(leanRad)
    )

    // Draw oversized wrench behind the front flipper & beak, hooked onto the cog tooth
    drawOversizedWrench(
        paths = paths,
        hookCenter = toothHookTarget,
        gripCenter = gripWorld,
        u = u,
        wrenchBodyColor = wrenchBodyColor,
        wrenchAccentColor = wrenchAccentColor
    )

    // Draw the penguin body with waddle tilt + forward effort squash
    rotate(degrees = totalTiltDeg, pivot = pivot) {
        scale(scaleX = stretchX, scaleY = squashY, pivot = pivot) {
            val cx = pivot.x
            val by = pivot.y

            // Webbed orange feet
            paths.leftFoot.reset()
            paths.leftFoot.moveTo(cx - 10.5f * u, by - 3.5f * u)
            paths.leftFoot.cubicTo(
                cx - 14.5f * u, by - 3.5f * u,
                cx - 15.5f * u, by - 0.3f * u,
                cx - 11.5f * u, by + 0.5f * u
            )
            paths.leftFoot.lineTo(cx - 3.5f * u, by + 0.5f * u)
            paths.leftFoot.cubicTo(
                cx - 1.5f * u, by - 1.2f * u,
                cx - 4.5f * u, by - 3.5f * u,
                cx - 10.5f * u, by - 3.5f * u
            )
            paths.leftFoot.close()

            paths.rightFoot.reset()
            paths.rightFoot.moveTo(cx + 8.5f * u, by - 3.5f * u)
            paths.rightFoot.cubicTo(
                cx + 3.5f * u, by - 3.5f * u,
                cx + 1.5f * u, by - 1.2f * u,
                cx + 3.5f * u, by + 0.5f * u
            )
            paths.rightFoot.lineTo(cx + 11.5f * u, by + 0.5f * u)
            paths.rightFoot.cubicTo(
                cx + 15.5f * u, by - 0.3f * u,
                cx + 13.5f * u, by - 3.5f * u,
                cx + 8.5f * u, by - 3.5f * u
            )
            paths.rightFoot.close()

            drawPath(paths.leftFoot, color = PenguinBeakOrange)
            drawPath(paths.leftFoot, color = PenguinInkColor, style = Stroke(width = 1.9f * u, join = StrokeJoin.Round))
            drawPath(paths.rightFoot, color = PenguinBeakOrange)
            drawPath(paths.rightFoot, color = PenguinInkColor, style = Stroke(width = 1.9f * u, join = StrokeJoin.Round))

            // Trailing striped orange-and-white scarf tails (behind body, fluttering with phase delay)
            drawScarfTails(
                paths = paths,
                neckAnchor = Offset(cx + 10.5f * u, by - 21.5f * u),
                u = u,
                pushPhaseRad = pushPhaseRad,
                speedMultiplier = speedMultiplier,
                hopProgress = hopProgress
            )

            // Back/far flipper reaching toward wrench
            paths.leftFlipper.reset()
            paths.leftFlipper.moveTo(cx - 10f * u, by - 24f * u)
            paths.leftFlipper.cubicTo(
                cx - 18f * u, by - 25f * u,
                cx - 18f * u, by - 18f * u,
                cx - 11f * u, by - 16f * u
            )
            paths.leftFlipper.close()
            drawPath(paths.leftFlipper, color = PenguinCoatColor)
            drawPath(paths.leftFlipper, color = PenguinInkColor, style = Stroke(width = 2.0f * u, join = StrokeJoin.Round))

            // Round plump slate-black penguin body
            paths.body.reset()
            paths.body.moveTo(cx - 15.5f * u, by - 21f * u)
            paths.body.cubicTo(
                cx - 15.5f * u, by - 37.5f * u,
                cx - 8.5f * u, by - 45f * u,
                cx, by - 45f * u
            )
            paths.body.cubicTo(
                cx + 8.5f * u, by - 45f * u,
                cx + 15.5f * u, by - 37.5f * u,
                cx + 15.5f * u, by - 21f * u
            )
            paths.body.cubicTo(
                cx + 15.5f * u, by - 8f * u,
                cx + 9.5f * u, by - 1.5f * u,
                cx, by - 1.5f * u
            )
            paths.body.cubicTo(
                cx - 9.5f * u, by - 1.5f * u,
                cx - 15.5f * u, by - 8f * u,
                cx - 15.5f * u, by - 21f * u
            )
            paths.body.close()
            drawPath(paths.body, color = PenguinCoatColor)
            drawPath(paths.body, color = PenguinInkColor, style = Stroke(width = 2.2f * u, join = StrokeJoin.Round))

            // White heart-arched face & belly
            paths.belly.reset()
            paths.belly.moveTo(cx - 11.2f * u, by - 19f * u)
            paths.belly.cubicTo(
                cx - 11.2f * u, by - 30.5f * u,
                cx - 7.5f * u, by - 35.5f * u,
                cx - 1.2f * u, by - 31.8f * u
            )
            paths.belly.cubicTo(
                cx + 5.5f * u, by - 35.5f * u,
                cx + 10.2f * u, by - 30.5f * u,
                cx + 10.2f * u, by - 19f * u
            )
            paths.belly.cubicTo(
                cx + 10.2f * u, by - 8.5f * u,
                cx + 6.5f * u, by - 3.5f * u,
                cx - 0.5f * u, by - 3.5f * u
            )
            paths.belly.cubicTo(
                cx - 7.5f * u, by - 3.5f * u,
                cx - 11.2f * u, by - 8.5f * u,
                cx - 11.2f * u, by - 19f * u
            )
            paths.belly.close()
            drawPath(paths.belly, color = PenguinBellyColor)
            drawPath(paths.belly, color = PenguinInkColor, style = Stroke(width = 1.7f * u))

            // Cozy striped orange-and-white scarf collar around neck
            val collarTopLeft = Offset(cx - 13.5f * u, by - 23.2f * u)
            val collarSize = Size(27f * u, 5.4f * u)
            drawRoundRect(
                color = ScarfOrangeColor,
                topLeft = collarTopLeft,
                size = collarSize,
                cornerRadius = CornerRadius(2.7f * u, 2.7f * u)
            )
            // White scarf stripes
            for (sx in listOf(-7.5f, 0f, 7.5f)) {
                drawLine(
                    color = ScarfWhiteColor,
                    start = Offset(cx + sx * u, by - 22.3f * u),
                    end = Offset(cx + sx * u, by - 18.7f * u),
                    strokeWidth = 2.2f * u
                )
            }
            drawRoundRect(
                color = PenguinInkColor,
                topLeft = collarTopLeft,
                size = collarSize,
                cornerRadius = CornerRadius(2.7f * u, 2.7f * u),
                style = Stroke(width = 1.8f * u)
            )

            // Rosy cheeks
            drawCircle(
                color = PenguinBlushColor.copy(alpha = 0.65f),
                radius = 2.3f * u,
                center = Offset(cx - 8.2f * u, by - 26.2f * u)
            )
            drawCircle(
                color = PenguinBlushColor.copy(alpha = 0.65f),
                radius = 2.3f * u,
                center = Offset(cx + 6.2f * u, by - 26.2f * u)
            )

            // Kawaii eyes (slightly determined/squinted at peak effort!)
            val eyeSquint = effort * 0.25f
            for (ex in listOf(cx - 6.6f * u, cx + 4.4f * u)) {
                val ey = by - 29.8f * u
                drawOval(
                    color = PenguinInkColor,
                    topLeft = Offset(ex - 2.2f * u, ey - 2.3f * u * (1f - eyeSquint)),
                    size = Size(4.4f * u, 4.6f * u * (1f - eyeSquint))
                )
                drawCircle(
                    color = Color.White,
                    radius = 0.85f * u,
                    center = Offset(ex - 0.6f * u, ey - 0.8f * u)
                )
            }

            // Orange beak facing slightly left toward the wrench
            paths.beak.reset()
            paths.beak.moveTo(cx - 5.2f * u, by - 27.6f * u)
            paths.beak.lineTo(cx + 1.4f * u, by - 27.6f * u)
            paths.beak.lineTo(cx - 2.5f * u, by - 22.8f * u)
            paths.beak.close()
            drawPath(paths.beak, color = PenguinBeakOrange)
            drawPath(paths.beak, color = PenguinInkColor, style = Stroke(width = 1.8f * u, join = StrokeJoin.Round))

            // Front flipper gripping the wrench handle
            paths.rightFlipper.reset()
            paths.rightFlipper.moveTo(cx + 1.5f * u, by - 19.5f * u)
            paths.rightFlipper.cubicTo(
                cx - 4f * u, by - 22.5f * u,
                cx - 12.5f * u, by - 23.5f * u,
                cx - 14.5f * u, by - 20.5f * u
            )
            paths.rightFlipper.cubicTo(
                cx - 15.2f * u, by - 17.8f * u,
                cx - 6f * u, by - 15.5f * u,
                cx + 1.5f * u, by - 16.5f * u
            )
            paths.rightFlipper.close()
            drawPath(paths.rightFlipper, color = PenguinCoatColor)
            drawPath(paths.rightFlipper, color = PenguinInkColor, style = Stroke(width = 2.0f * u, join = StrokeJoin.Round))

            // Subtle effort motion lines (~) near beak during each push
            val effortAlpha = (effort * 1.25f - 0.35f).coerceIn(0f, 0.9f)
            if (effortAlpha > 0.02f) {
                val waveColor = PenguinInkColor.copy(alpha = effortAlpha * 0.72f)
                val bx = cx - 10.5f * u
                val wy = by - 31.5f * u

                paths.effortWave1.reset()
                paths.effortWave1.moveTo(bx, wy)
                paths.effortWave1.cubicTo(
                    bx - 2.0f * u, wy - 2.2f * u,
                    bx - 3.6f * u, wy + 1.8f * u,
                    bx - 5.5f * u, wy - 0.5f * u
                )
                drawPath(
                    paths.effortWave1,
                    color = waveColor,
                    style = Stroke(width = 1.35f * u, cap = StrokeCap.Round)
                )

                paths.effortWave2.reset()
                paths.effortWave2.moveTo(bx + 1.5f * u, wy + 4.0f * u)
                paths.effortWave2.cubicTo(
                    bx - 0.5f * u, wy + 2.0f * u,
                    bx - 2.0f * u, wy + 5.6f * u,
                    bx - 3.8f * u, wy + 3.6f * u
                )
                drawPath(
                    paths.effortWave2,
                    color = waveColor,
                    style = Stroke(width = 1.25f * u, cap = StrokeCap.Round)
                )
            }
        }
    }
}

private fun DrawScope.drawScarfTails(
    paths: PenguinHeroPaths,
    neckAnchor: Offset,
    u: Float,
    pushPhaseRad: Float,
    speedMultiplier: Float,
    hopProgress: Float
) {
    val amp = (2.2f + (speedMultiplier - 1f) * 1.2f + hopProgress * 2.5f) * u
    val wave1 = sin(pushPhaseRad - 0.85f) * amp
    val wave2 = sin(pushPhaseRad - 1.65f) * amp * 1.25f

    // Upper scarf tail
    paths.scarfTailUpper.reset()
    paths.scarfTailUpper.moveTo(neckAnchor.x, neckAnchor.y - 1.5f * u)
    paths.scarfTailUpper.quadraticTo(
        neckAnchor.x + 8f * u, neckAnchor.y - 3.5f * u + wave1 * 0.5f,
        neckAnchor.x + 15.5f * u, neckAnchor.y - 1.5f * u + wave2
    )
    paths.scarfTailUpper.lineTo(neckAnchor.x + 14.5f * u, neckAnchor.y + 3.0f * u + wave2)
    paths.scarfTailUpper.quadraticTo(
        neckAnchor.x + 7f * u, neckAnchor.y + 1.5f * u + wave1 * 0.5f,
        neckAnchor.x - 1f * u, neckAnchor.y + 2.2f * u
    )
    paths.scarfTailUpper.close()

    drawPath(paths.scarfTailUpper, color = ScarfOrangeColor)
    drawLine(
        color = ScarfWhiteColor,
        start = Offset(neckAnchor.x + 6.5f * u, neckAnchor.y - 2.0f * u + wave1 * 0.45f),
        end = Offset(neckAnchor.x + 6.0f * u, neckAnchor.y + 2.0f * u + wave1 * 0.45f),
        strokeWidth = 2.2f * u
    )
    drawLine(
        color = ScarfWhiteColor,
        start = Offset(neckAnchor.x + 11.8f * u, neckAnchor.y - 1.6f * u + wave2 * 0.8f),
        end = Offset(neckAnchor.x + 11.3f * u, neckAnchor.y + 2.5f * u + wave2 * 0.8f),
        strokeWidth = 2.0f * u
    )
    drawPath(
        paths.scarfTailUpper,
        color = PenguinInkColor,
        style = Stroke(width = 1.7f * u, join = StrokeJoin.Round)
    )

    // Lower secondary tail peeking underneath
    paths.scarfTailLower.reset()
    paths.scarfTailLower.moveTo(neckAnchor.x - 1f * u, neckAnchor.y + 1.2f * u)
    paths.scarfTailLower.quadraticTo(
        neckAnchor.x + 5.5f * u, neckAnchor.y + 4.5f * u + wave1 * 0.6f,
        neckAnchor.x + 11.5f * u, neckAnchor.y + 6.2f * u + wave2 * 0.9f
    )
    paths.scarfTailLower.lineTo(neckAnchor.x + 9.2f * u, neckAnchor.y + 9.2f * u + wave2 * 0.9f)
    paths.scarfTailLower.quadraticTo(
        neckAnchor.x + 3.5f * u, neckAnchor.y + 6.5f * u + wave1 * 0.6f,
        neckAnchor.x - 2.5f * u, neckAnchor.y + 3.5f * u
    )
    paths.scarfTailLower.close()

    drawPath(paths.scarfTailLower, color = ScarfOrangeColor)
    drawPath(
        paths.scarfTailLower,
        color = PenguinInkColor,
        style = Stroke(width = 1.6f * u, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawOversizedWrench(
    paths: PenguinHeroPaths,
    hookCenter: Offset,
    gripCenter: Offset,
    u: Float,
    wrenchBodyColor: Color,
    wrenchAccentColor: Color
) {
    val dx = gripCenter.x - hookCenter.x
    val dy = gripCenter.y - hookCenter.y
    val length = hypot(dx, dy).coerceAtLeast(12f * u)
    val angleDeg = atan2(dy, dx) * (180f / PI.toFloat())

    translate(left = hookCenter.x, top = hookCenter.y) {
        rotate(degrees = angleDeg, pivot = Offset.Zero) {
            // Wrench shaft from jaw (0,0) to grip (length + 5u, 0)
            val shaftLen = length + 5f * u
            val halfW = 2.6f * u
            paths.wrenchShaft.reset()
            paths.wrenchShaft.moveTo(3.5f * u, -halfW)
            paths.wrenchShaft.lineTo(shaftLen, -halfW * 1.08f)
            paths.wrenchShaft.cubicTo(
                shaftLen + 3.5f * u, -halfW * 1.08f,
                shaftLen + 3.5f * u, halfW * 1.08f,
                shaftLen, halfW * 1.08f
            )
            paths.wrenchShaft.lineTo(3.5f * u, halfW)
            paths.wrenchShaft.close()

            drawPath(paths.wrenchShaft, color = wrenchBodyColor)
            drawLine(
                color = wrenchAccentColor.copy(alpha = 0.45f),
                start = Offset(6f * u, 0f),
                end = Offset(shaftLen - 2f * u, 0f),
                strokeWidth = 1.3f * u,
                cap = StrokeCap.Round
            )
            drawPath(
                paths.wrenchShaft,
                color = PenguinInkColor,
                style = Stroke(width = 1.8f * u, join = StrokeJoin.Round)
            )

            // Oversized C-shaped wrench jaw hooking onto the gear tooth
            paths.wrenchJaw.reset()
            paths.wrenchJaw.moveTo(4.5f * u, -3.5f * u)
            paths.wrenchJaw.cubicTo(
                2f * u, -7.8f * u,
                -5.5f * u, -7.2f * u,
                -6.2f * u, -3.2f * u
            )
            paths.wrenchJaw.lineTo(-2.0f * u, -3.0f * u)
            paths.wrenchJaw.cubicTo(
                -0.8f * u, -1.8f * u,
                -0.8f * u, 1.8f * u,
                -2.0f * u, 3.0f * u
            )
            paths.wrenchJaw.lineTo(-6.2f * u, 3.2f * u)
            paths.wrenchJaw.cubicTo(
                -5.5f * u, 7.2f * u,
                2f * u, 7.8f * u,
                4.5f * u, 3.5f * u
            )
            paths.wrenchJaw.close()

            drawPath(paths.wrenchJaw, color = wrenchBodyColor)
            drawPath(
                paths.wrenchJaw,
                color = PenguinInkColor,
                style = Stroke(width = 1.9f * u, join = StrokeJoin.Round)
            )
        }
    }
}
