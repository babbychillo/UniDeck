package com.unideck.app.ui.settings.companions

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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * "The Precision Ratchet Mechanic" hero illustration for the Settings header.
 * Renders the UniDeck bold-outlined kawaii white bunny perched beside the main gear,
 * ratcheting a miniature angled wrench on the center axle bolt while its orange carrot
 * shimmers upright on the opposite side.
 */
@Composable
internal fun RabbitMechanicHero(
    speedMultiplier: Float,
    hopProgress: Float,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val primary = cs.primary
    val secondary = cs.secondary
    val tertiary = cs.tertiary
    val hubColor = cs.surfaceContainerHighest
    val axleColor = cs.onPrimaryContainer
    val isDark = cs.background.luminance() < 0.5f

    val furMain = if (isDark) Color(0xFFF6F2EC) else Color(0xFFFFFBF7)
    val furShade = if (isDark) Color(0xFFE3DBD2) else Color(0xFFF2E8DF)
    val earPink = lerp(Color(0xFFFFA8C5), tertiary, 0.22f)
    val ink = Color(0xFF2B2228)
    val carrotOrange = Color(0xFFFF8A2B)
    val carrotLeaf = Color(0xFF4CAF50)
    val amberShimmer = Color(0xFFFFB74D)
    val sparkColor = lerp(tertiary, Color(0xFFFFE082), 0.55f)

    // Pre-computed static Paths in 1f = 1dp-equivalent unit coordinates (zero per-frame allocations)
    val paths = remember { RabbitMechanicPaths() }

    val currentSpeed by rememberUpdatedState(speedMultiplier)

    var gearBaseDeg by remember { mutableFloatStateOf(0f) }
    var ratchetGearOffsetDeg by remember { mutableFloatStateOf(0f) }
    var ratchetPhase by remember { mutableFloatStateOf(0f) }
    var breathPhase by remember { mutableFloatStateOf(0f) }
    var earPhase by remember { mutableFloatStateOf(0f) }
    var blinkTimerSec by remember { mutableFloatStateOf(0f) }
    var shimmerPhase by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos == 0L) {
                    lastNanos = frameNanos
                    return@withFrameNanos
                }
                val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = frameNanos

                val speed = currentSpeed.coerceAtLeast(0.5f)
                // Base gear spin (30 deg/s at 1x) + micro-burst during clockwise ratchet power stroke
                gearBaseDeg = (gearBaseDeg + 28f * speed * dt) % 360f

                val prevPhase = ratchetPhase
                val nextPhase = (prevPhase + (dt / 1.38f) * speed) % 1f
                ratchetPhase = nextPhase

                // Subtle micro-burst in center gear's spin during the clockwise power stroke (0.00..0.42)
                if (nextPhase in 0.0f..0.42f) {
                    val strokeDt = if (nextPhase >= prevPhase) nextPhase - prevPhase else (1f - prevPhase) + nextPhase
                    val strokePulse = sin((nextPhase / 0.42f) * PI.toFloat())
                    ratchetGearOffsetDeg = (ratchetGearOffsetDeg + strokeDt * 34f * (0.5f + strokePulse)) % 360f
                }

                breathPhase = (breathPhase + dt * 2.5f) % (2f * PI.toFloat())
                earPhase = (earPhase + dt * 3.1f * (0.85f + 0.15f * speed)) % (2f * PI.toFloat())
                blinkTimerSec = (blinkTimerSec + dt) % 3.8f
                shimmerPhase = (shimmerPhase + dt * 2.2f) % (2f * PI.toFloat())
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val unit = size.minDimension / 112f
        if (unit <= 0f) return@Canvas

        val mainGearDeg = (gearBaseDeg + ratchetGearOffsetDeg) % 360f
        val pinionDeg = -mainGearDeg * (12f / 8f)
        val lowerGearDeg = mainGearDeg * (12f / 7f)

        val mainCenter = Offset(size.width * 0.48f, size.height * 0.56f)

        // 1. Interlocking mechanical gears cluster
        drawMechanicalGearsCluster(
            primaryColor = primary,
            secondaryColor = secondary,
            tertiaryColor = tertiary,
            hubColor = hubColor,
            axleColor = axleColor,
            mainRotationDeg = mainGearDeg,
            pinionRotationDeg = pinionDeg,
            lowerGearRotationDeg = lowerGearDeg,
            mainGearCenter = mainCenter
        )

        // Ratchet angle (-18 deg to +22 deg clockwise power stroke, then crisp snap-back)
        val ratchetTwistDeg = computeRatchetTwistDeg(ratchetPhase)

        // Torque-click spark progress on ratchet peak (0.40..0.78)
        val sparkProgress = if (ratchetPhase in 0.40f..0.78f) {
            (ratchetPhase - 0.40f) / 0.38f
        } else {
            -1f
        }

        val unitW = size.width / unit
        val unitH = size.height / unit

        // All character, wrench, carrot, and spark geometry rendered in uniform 1dp-equivalent unit space
        scale(scale = unit, pivot = Offset.Zero) {
            val mainCenterU = Offset(mainCenter.x / unit, mainCenter.y / unit)
            val bunnyX = unitW * 0.22f
            val bunnyBaseY = unitH * 0.84f

            // 2. Upright Orange Carrot on the opposite (right) side with soft warm amber shimmer
            val carrotCenter = Offset(unitW * 0.855f, unitH * 0.67f)
            drawCarrotWithShimmer(
                paths = paths,
                center = carrotCenter,
                shimmerPhase = shimmerPhase,
                ratchetPhase = ratchetPhase,
                hopProgress = hopProgress,
                carrotOrange = carrotOrange,
                carrotLeaf = carrotLeaf,
                amberShimmer = amberShimmer,
                ink = ink
            )

            // 3. Miniature angled wrench gripping the center axle bolt
            val pawTargetBase = Offset(bunnyX + 16f, bunnyBaseY - 22f)
            val baseWrenchAngleDeg = Math.toDegrees(
                atan2(
                    (pawTargetBase.y - mainCenterU.y).toDouble(),
                    (pawTargetBase.x - mainCenterU.x).toDouble()
                )
            ).toFloat()
            val totalWrenchAngleDeg = baseWrenchAngleDeg + ratchetTwistDeg
            val totalWrenchRad = totalWrenchAngleDeg * (PI.toFloat() / 180f)

            // Wrench handle grip point in unit space (distance 30f from axle center along wrench shaft)
            val gripDistance = 30f
            val wrenchGripPos = Offset(
                x = mainCenterU.x + cos(totalWrenchRad) * gripDistance,
                y = mainCenterU.y + sin(totalWrenchRad) * gripDistance
            )

            drawRatchetWrench(
                paths = paths,
                axleCenter = mainCenterU,
                angleDeg = totalWrenchAngleDeg,
                wrenchFill = hubColor,
                accentColor = primary,
                ink = ink
            )

            // 4. UniDeck bold-outlined kawaii white bunny perched beside the main gear
            val isBlinking = blinkTimerSec in 3.58f..3.76f
            drawMechanicBunny(
                paths = paths,
                baseCenter = Offset(bunnyX, bunnyBaseY),
                wrenchGripPos = wrenchGripPos,
                breathPhase = breathPhase,
                earPhase = earPhase,
                ratchetTwistDeg = ratchetTwistDeg,
                hopProgress = hopProgress,
                isBlinking = isBlinking,
                furMain = furMain,
                furShade = furShade,
                earPink = earPink,
                ink = ink
            )

            // 5. Metallic torque-click sparks (+ glints and radial tick bursts) at the bolt on ratchet peak
            if (sparkProgress in 0f..1f) {
                drawTorqueClickSparks(
                    paths = paths,
                    boltCenter = mainCenterU,
                    progress = sparkProgress,
                    sparkColor = sparkColor,
                    accentColor = primary
                )
            }
        }
    }
}

private fun computeRatchetTwistDeg(phase: Float): Float {
    return when {
        phase < 0.42f -> {
            // Crisp clockwise power stroke (-18 deg -> +22 deg)
            val t = phase / 0.42f
            val eased = t * t * (3f - 2f * t)
            -18f + 40f * eased
        }
        phase < 0.56f -> {
            // Brief torque-click hold at peak (+22 deg)
            22f
        }
        phase < 0.88f -> {
            // Crisp ratchet snap-back (+22 deg -> -18 deg)
            val t = (phase - 0.56f) / 0.32f
            val eased = 1f - (1f - t) * (1f - t)
            22f - 40f * eased
        }
        else -> -18f
    }
}

private fun DrawScope.drawMechanicBunny(
    paths: RabbitMechanicPaths,
    baseCenter: Offset,
    wrenchGripPos: Offset,
    breathPhase: Float,
    earPhase: Float,
    ratchetTwistDeg: Float,
    hopProgress: Float,
    isBlinking: Boolean,
    furMain: Color,
    furShade: Color,
    earPink: Color,
    ink: Color
) {
    val breath = sin(breathPhase)
    val hopLift = hopProgress * 8.5f
    val scaleX = 1f + breath * 0.022f - hopProgress * 0.05f
    val scaleY = 1f - breath * 0.026f + hopProgress * 0.075f

    // Subtle body lean synced with wrench push
    val bodyLeanDeg = (ratchetTwistDeg / 22f) * 3.2f

    // Fluffy cotton tail behind lower-left hip
    val tailBob = sin(earPhase * 1.3f) * 4f
    translate(left = baseCenter.x, top = baseCenter.y - hopLift) {
        scale(scaleX = scaleX, scaleY = scaleY, pivot = Offset.Zero) {
            rotate(degrees = bodyLeanDeg, pivot = Offset(0f, -12f)) {
                // Cotton tail
                rotate(degrees = tailBob, pivot = Offset(-15f, -15f)) {
                    drawCircle(color = furMain, radius = 5.4f, center = Offset(-18.5f, -15f))
                    drawCircle(color = ink, radius = 5.4f, center = Offset(-18.5f, -15f), style = Stroke(width = 1.9f))
                }

                // Asynchronous springy ear bobs
                val ratchetKick = (ratchetTwistDeg / 22f) * 2.5f
                val leftEarDeg = -8f + sin(earPhase) * 4.5f + sin(earPhase * 2.1f) * 1.4f - ratchetKick
                val rightEarDeg = 7f + sin(earPhase + 0.9f) * 4.2f + cos(earPhase * 1.7f) * 1.5f + ratchetKick

                // Left long ear
                rotate(degrees = leftEarDeg, pivot = Offset(-7.5f, -45f)) {
                    drawOval(color = furMain, topLeft = Offset(-13.5f, -68f), size = Size(10.5f, 24.5f))
                    drawOval(color = earPink, topLeft = Offset(-11.0f, -64f), size = Size(5.4f, 17.2f))
                    drawOval(color = ink, topLeft = Offset(-13.5f, -68f), size = Size(10.5f, 24.5f), style = Stroke(width = 2.0f))
                }

                // Right long ear
                rotate(degrees = rightEarDeg, pivot = Offset(7.5f, -45f)) {
                    drawOval(color = furMain, topLeft = Offset(3.0f, -68f), size = Size(10.5f, 24.5f))
                    drawOval(color = earPink, topLeft = Offset(5.6f, -64f), size = Size(5.4f, 17.2f))
                    drawOval(color = ink, topLeft = Offset(3.0f, -68f), size = Size(10.5f, 24.5f), style = Stroke(width = 2.0f))
                }

                // Plump seated bunny body
                drawOval(color = furMain, topLeft = Offset(-16f, -31f), size = Size(32f, 29f))
                drawOval(color = furShade, topLeft = Offset(-10f, -25f), size = Size(20f, 19f))
                drawOval(color = ink, topLeft = Offset(-16f, -31f), size = Size(32f, 29f), style = Stroke(width = 2.1f))

                // Little tucked feet
                drawOval(color = furMain, topLeft = Offset(-12.5f, -5.5f), size = Size(10f, 5.5f))
                drawOval(color = ink, topLeft = Offset(-12.5f, -5.5f), size = Size(10f, 5.5f), style = Stroke(width = 1.8f))
                drawOval(color = furMain, topLeft = Offset(2.5f, -5.5f), size = Size(10f, 5.5f))
                drawOval(color = ink, topLeft = Offset(2.5f, -5.5f), size = Size(10f, 5.5f), style = Stroke(width = 1.8f))

                // Rounded kawaii bunny head
                drawOval(color = furMain, topLeft = Offset(-17.5f, -50f), size = Size(35f, 28.5f))
                drawOval(color = ink, topLeft = Offset(-17.5f, -50f), size = Size(35f, 28.5f), style = Stroke(width = 2.1f))

                // Left resting paw
                drawOval(color = furMain, topLeft = Offset(-12f, -21f), size = Size(8.5f, 6.5f))
                drawOval(color = ink, topLeft = Offset(-12f, -21f), size = Size(8.5f, 6.5f), style = Stroke(width = 1.8f))

                // Rosy cheeks
                drawCircle(color = earPink.copy(alpha = 0.45f), radius = 3.0f, center = Offset(-11.2f, -32.5f))
                drawCircle(color = earPink.copy(alpha = 0.45f), radius = 3.0f, center = Offset(11.2f, -32.5f))

                // Whiskers (2 crisp lines on each cheek)
                drawPath(
                    path = paths.whiskers,
                    color = ink.copy(alpha = 0.72f),
                    style = Stroke(width = 1.25f, cap = StrokeCap.Round)
                )

                // Eyes (open glossy kawaii or ~3.8s blink)
                if (isBlinking) {
                    drawArc(
                        color = ink,
                        startAngle = 15f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(-9.6f, -39.0f),
                        size = Size(5.4f, 3.8f),
                        style = Stroke(width = 1.8f, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = ink,
                        startAngle = 15f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(4.2f, -39.0f),
                        size = Size(5.4f, 3.8f),
                        style = Stroke(width = 1.8f, cap = StrokeCap.Round)
                    )
                } else {
                    // Left eye
                    drawCircle(color = ink, radius = 2.7f, center = Offset(-6.9f, -36.8f))
                    drawCircle(color = Color.White, radius = 1.0f, center = Offset(-7.7f, -37.7f))
                    // Right eye
                    drawCircle(color = ink, radius = 2.7f, center = Offset(6.9f, -36.8f))
                    drawCircle(color = Color.White, radius = 1.0f, center = Offset(6.1f, -37.7f))
                }

                // Pink triangle nose
                drawPath(paths.nose, color = earPink)
                drawPath(paths.nose, color = ink, style = Stroke(width = 1.3f, join = StrokeJoin.Round))

                // Expressive bunny "w" mouth
                drawPath(
                    paths.mouth,
                    color = ink,
                    style = Stroke(width = 1.7f, cap = StrokeCap.Round)
                )
            }
        }
    }

    // Right paw gripping the wrench handle (drawn in world-unit coordinates so it stays locked on the wrench)
    val shoulderPos = Offset(baseCenter.x + 11f, baseCenter.y - hopLift - 21f)
    val armAngleDeg = Math.toDegrees(
        atan2(
            (wrenchGripPos.y - shoulderPos.y).toDouble(),
            (wrenchGripPos.x - shoulderPos.x).toDouble()
        )
    ).toFloat()

    // Short connecting arm stroke
    drawLine(
        color = ink,
        start = shoulderPos,
        end = wrenchGripPos,
        strokeWidth = 6.4f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = furMain,
        start = shoulderPos,
        end = wrenchGripPos,
        strokeWidth = 3.2f,
        cap = StrokeCap.Round
    )
    // Right paw gripping the wrench shaft
    rotate(degrees = armAngleDeg, pivot = wrenchGripPos) {
        drawOval(
            color = furMain,
            topLeft = Offset(wrenchGripPos.x - 4.5f, wrenchGripPos.y - 3.6f),
            size = Size(9.0f, 7.2f)
        )
        drawOval(
            color = ink,
            topLeft = Offset(wrenchGripPos.x - 4.5f, wrenchGripPos.y - 3.6f),
            size = Size(9.0f, 7.2f),
            style = Stroke(width = 1.8f)
        )
    }
}

private fun DrawScope.drawRatchetWrench(
    paths: RabbitMechanicPaths,
    axleCenter: Offset,
    angleDeg: Float,
    wrenchFill: Color,
    accentColor: Color,
    ink: Color
) {
    translate(left = axleCenter.x, top = axleCenter.y) {
        rotate(degrees = angleDeg, pivot = Offset.Zero) {
            drawPath(path = paths.wrench, color = wrenchFill)
            // Subtle metallic shaft accent groove
            drawLine(
                color = accentColor.copy(alpha = 0.55f),
                start = Offset(-9.5f, 0f),
                end = Offset(-31f, 0f),
                strokeWidth = 1.5f,
                cap = StrokeCap.Round
            )
            drawPath(
                path = paths.wrench,
                color = ink,
                style = Stroke(width = 1.8f, join = StrokeJoin.Round)
            )
            // Center socket ring around the bolt
            drawCircle(
                color = ink,
                radius = 4.2f,
                center = Offset.Zero,
                style = Stroke(width = 1.5f)
            )
        }
    }
}

private fun DrawScope.drawCarrotWithShimmer(
    paths: RabbitMechanicPaths,
    center: Offset,
    shimmerPhase: Float,
    ratchetPhase: Float,
    hopProgress: Float,
    carrotOrange: Color,
    carrotLeaf: Color,
    amberShimmer: Color,
    ink: Color
) {
    val pulse = 0.5f + 0.5f * sin(shimmerPhase)
    val tilt = -7f + sin(shimmerPhase * 0.7f) * 2.5f
    val hopOffset = hopProgress * 4.5f

    translate(left = center.x, top = center.y - hopOffset) {
        // Soft warm carrot-amber shimmer tight around the carrot
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    amberShimmer.copy(alpha = 0.16f + 0.10f * pulse),
                    amberShimmer.copy(alpha = 0.05f),
                    Color.Transparent
                ),
                center = Offset.Zero,
                radius = 18f
            ),
            radius = 18f,
            center = Offset.Zero
        )

        rotate(degrees = tilt, pivot = Offset(0f, 10f)) {
            drawPath(
                path = paths.carrotLeaves,
                color = carrotLeaf,
                style = Stroke(width = 2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(path = paths.carrotBody, color = carrotOrange)
            // Warm highlight stripe along carrot edge
            drawLine(
                color = amberShimmer.copy(alpha = 0.6f),
                start = Offset(-2.6f, -6f),
                end = Offset(-0.9f, 9f),
                strokeWidth = 1.5f,
                cap = StrokeCap.Round
            )
            drawPath(
                path = paths.carrotBody,
                color = ink,
                style = Stroke(width = 1.9f, join = StrokeJoin.Round)
            )
            // Carrot ridge details
            drawLine(
                color = ink.copy(alpha = 0.55f),
                start = Offset(-3.0f, -3.5f),
                end = Offset(0.8f, -3.5f),
                strokeWidth = 1.3f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = ink.copy(alpha = 0.55f),
                start = Offset(-0.8f, 2.5f),
                end = Offset(2.6f, 2.5f),
                strokeWidth = 1.3f,
                cap = StrokeCap.Round
            )
        }

        // Tiny warm amber shimmer glints drifting beside the carrot
        val mote1Alpha = (0.35f + 0.45f * pulse).coerceIn(0f, 1f)
        val mote2Alpha = (0.35f + 0.45f * (1f - pulse)).coerceIn(0f, 1f)
        translate(left = -10f, top = -11f - pulse * 3f) {
            scale(scale = 0.65f + 0.25f * pulse, pivot = Offset.Zero) {
                drawPath(paths.sparkStar, color = amberShimmer.copy(alpha = mote1Alpha))
            }
        }
        val extraGlint = if (ratchetPhase in 0.40f..0.75f) 0.25f else 0f
        translate(left = 9.5f, top = -4f - (1f - pulse) * 3f) {
            scale(scale = 0.55f + 0.2f * (1f - pulse) + extraGlint, pivot = Offset.Zero) {
                drawPath(paths.sparkStar, color = amberShimmer.copy(alpha = mote2Alpha))
            }
        }
    }
}

private fun DrawScope.drawTorqueClickSparks(
    paths: RabbitMechanicPaths,
    boltCenter: Offset,
    progress: Float,
    sparkColor: Color,
    accentColor: Color
) {
    val alpha = (1f - progress).coerceIn(0f, 1f)
    val burstEase = 1f - (1f - progress) * (1f - progress)

    translate(left = boltCenter.x, top = boltCenter.y) {
        // Radial tick bursts around the center axle bolt
        val tickAnglesDeg = floatArrayOf(-50f, -15f, 25f, 145f, 200f)
        for (i in tickAnglesDeg.indices) {
            val rad = tickAnglesDeg[i] * (PI.toFloat() / 180f)
            val innerR = 7.5f + burstEase * 6.5f
            val outerR = innerR + 3.8f * (1f - progress * 0.5f)
            drawLine(
                color = (if (i % 2 == 0) sparkColor else accentColor).copy(alpha = alpha * 0.9f),
                start = Offset(cos(rad) * innerR, sin(rad) * innerR),
                end = Offset(cos(rad) * outerR, sin(rad) * outerR),
                strokeWidth = 1.6f,
                cap = StrokeCap.Round
            )
        }

        // Tiny metallic 4-point "+" glints popping off the bolt
        val glintOffsets = arrayOf(
            Offset(10f + burstEase * 6f, -9f - burstEase * 5f),
            Offset(-8f - burstEase * 5f, -11f - burstEase * 4f),
            Offset(11f + burstEase * 4f, 8f + burstEase * 4f)
        )
        val glintScale = sin(progress * PI.toFloat()).coerceAtLeast(0f) * 0.95f
        for (i in glintOffsets.indices) {
            val pos = glintOffsets[i]
            translate(left = pos.x, top = pos.y) {
                scale(scale = glintScale, pivot = Offset.Zero) {
                    drawPath(
                        path = paths.sparkStar,
                        color = (if (i == 1) Color.White else sparkColor).copy(alpha = alpha)
                    )
                }
            }
        }
    }
}

private class RabbitMechanicPaths {
    val nose: Path = Path().apply {
        moveTo(-2.3f, -33.3f)
        lineTo(2.3f, -33.3f)
        lineTo(0f, -30.5f)
        close()
    }

    val mouth: Path = Path().apply {
        moveTo(-3.5f, -28.6f)
        cubicTo(-2.1f, -26.8f, -0.6f, -27.3f, 0f, -29.2f)
        cubicTo(0.6f, -27.3f, 2.1f, -26.8f, 3.5f, -28.6f)
    }

    val whiskers: Path = Path().apply {
        // Left whiskers
        moveTo(-11.5f, -33.6f)
        lineTo(-20.0f, -35.2f)
        moveTo(-11.5f, -31.2f)
        lineTo(-19.5f, -30.5f)
        // Right whiskers
        moveTo(11.5f, -33.6f)
        lineTo(20.0f, -35.2f)
        moveTo(11.5f, -31.2f)
        lineTo(19.5f, -30.5f)
    }

    // Angled miniature wrench with box-head at (0, 0) and shaft along -X
    val wrench: Path = Path().apply {
        addOval(Rect(center = Offset.Zero, radius = 7.2f))
        moveTo(-5.8f, -2.8f)
        lineTo(-34.5f, -2.5f)
        cubicTo(-37.5f, -2.5f, -37.5f, 2.5f, -34.5f, 2.5f)
        lineTo(-5.8f, 2.8f)
        close()
    }

    val carrotLeaves: Path = Path().apply {
        moveTo(0f, -10.5f)
        cubicTo(-4.2f, -17.5f, -6.2f, -16.8f, -2.5f, -10f)
        moveTo(0f, -10.5f)
        cubicTo(0f, -19.0f, 3.2f, -19.0f, 1.5f, -10.3f)
        moveTo(0.8f, -10f)
        cubicTo(5.6f, -16.2f, 7.6f, -14.2f, 2.4f, -9f)
    }

    val carrotBody: Path = Path().apply {
        moveTo(-5.0f, -9.0f)
        cubicTo(-4.6f, -11.2f, 4.6f, -11.2f, 5.0f, -9.0f)
        lineTo(1.2f, 13.5f)
        cubicTo(0.6f, 15.4f, -0.6f, 15.4f, -1.2f, 13.5f)
        close()
    }

    val sparkStar: Path = Path().apply {
        val outer = 4.2f
        val inner = 1.15f
        moveTo(0f, -outer)
        lineTo(inner, -inner)
        lineTo(outer, 0f)
        lineTo(inner, inner)
        lineTo(0f, outer)
        lineTo(-inner, inner)
        lineTo(-outer, 0f)
        lineTo(-inner, -inner)
        close()
    }
}
