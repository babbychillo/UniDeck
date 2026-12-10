package com.unideck.app.ui.settings.companions

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

private class CatHeroPaths {
    val head = Path()
    val leftEarInner = Path()
    val rightEarInner = Path()
    val tail = Path()
    val nose = Path()
    val mouth = Path()
    val yarnClip = Path()
    val threadBack = Path()
    val threadFront = Path()
    val star = Path()
    val crescent = Path()
}

/**
 * "The Playful Cog Batter":
 * UniDeck bold-outlined kawaii soft peach-pink cat curled beside the interlocking gears
 * with its blue-grey Yarn Ball and trailing thread looped around the lower-left axle,
 * rhythmically batting at the spinning upper pinion gear teeth.
 */
@Composable
internal fun CatMechanicHero(
    speedMultiplier: Float,
    hopProgress: Float,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val paths = remember { CatHeroPaths() }

    // Continuous 60fps phase clock scaled smoothly by speedMultiplier without phase jumps
    var animClock by remember { mutableFloatStateOf(0f) }
    var gearAngle by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    val effectiveSpeed = speedMultiplier.coerceAtLeast(0.5f)
                    animClock += dt * effectiveSpeed
                    gearAngle = (gearAngle + dt * 32f * effectiveSpeed) % 3600f
                }
                lastNanos = nanos
            }
        }
    }

    val primary = cs.primary
    val secondary = cs.secondary
    val tertiary = cs.tertiary
    val onPrimaryContainer = cs.onPrimaryContainer
    val surfaceContainerHighest = cs.surfaceContainerHighest

    val catCoat = remember(primary) { lerp(Color(0xFFFFC5B8), primary, 0.12f) }
    val catEarInner = remember(tertiary) { lerp(Color(0xFFFF889E), tertiary, 0.20f) }
    val catBelly = Color(0xFFFFF6F3)
    val ink = Color(0xFF281A2B)
    val yarnMain = remember(secondary) { lerp(Color(0xFF6C859E), secondary, 0.22f) }
    val yarnHighlight = remember(secondary) { lerp(Color(0xFFB3C7DA), secondary, 0.18f) }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val minDim = size.minDimension
        if (w <= 0f || h <= 0f) return@Canvas

        // Scale factor normalized to standard 200dp x 112dp canvas (~112dp minDim)
        val u = minDim / 112f

        // 1. Paw bat cycle (~1.6s period at 1x speed)
        val batCycle = (animClock / 1.6f) % 1f
        // Anticipation raise (0.0..0.48), brisk downward swat (0.48..0.64), follow-through & settle (0.64..1.0)
        val batRaise: Float
        val swatImpact: Float
        when {
            batCycle < 0.48f -> {
                val t = batCycle / 0.48f
                batRaise = sin(t * PI * 0.5).toFloat()
                swatImpact = 0f
            }
            batCycle < 0.64f -> {
                val t = (batCycle - 0.48f) / 0.16f
                batRaise = 1f - t * 1.15f
                swatImpact = sin(t * PI).toFloat()
            }
            else -> {
                val t = (batCycle - 0.64f) / 0.36f
                batRaise = (-0.15f) * (1f - t)
                swatImpact = (1f - t).pow(2f) * 0.35f
            }
        }

        // 2. Tail S-curve swish (~2.4s loop)
        val tailPhase = animClock * (2f * PI.toFloat() / 2.4f)
        val tailSwing = sin(tailPhase)

        // 3. Periodic ear twitch (~3.2s cycle)
        val earCycle = (animClock % 3.2f) / 3.2f
        val earTwitchDeg = if (earCycle in 0.72f..0.86f) {
            val t = (earCycle - 0.72f) / 0.14f
            sin(t * PI.toFloat() * 3f) * 7.5f
        } else {
            0f
        }

        // 4. Periodic happy blink (~3.6s cycle)
        val blinkCycle = (animClock % 3.6f) / 3.6f
        val isBlinking = blinkCycle in 0.88f..0.96f
        val isHappyEyes = hopProgress > 0.15f || swatImpact > 0.55f

        // Gear centers matching SettingsCompanionHero defaults
        val mainGearCenter = Offset(w * 0.48f, h * 0.56f)
        val mainGearRadius = minDim * 0.34f
        val pinionCenter = Offset(w * 0.69f, h * 0.31f)
        val pinionRadius = minDim * 0.19f
        val lowerGearCenter = Offset(w * 0.28f, h * 0.68f)
        val lowerGearRadius = minDim * 0.17f

        // Subtle gear torque nudge synced with paw swat
        val mainRot = gearAngle + swatImpact * 5.5f
        val pinionRot = -mainRot * 1.42f - swatImpact * 9f
        val lowerRot = -mainRot * 1.15f + swatImpact * 4f

        // Draw thread back-loop behind the lower-left gear axle
        val yarnCenter = Offset(w * 0.135f, h * 0.78f + swatImpact * 1.2f * u)
        val yarnRadius = 10.5f * u
        val threadTensionY = -swatImpact * 3.2f * u

        paths.threadBack.reset()
        paths.threadBack.moveTo(yarnCenter.x + yarnRadius * 0.55f, yarnCenter.y + yarnRadius * 0.45f)
        paths.threadBack.cubicTo(
            lowerGearCenter.x - lowerGearRadius * 0.6f,
            lowerGearCenter.y + lowerGearRadius * 0.95f + threadTensionY,
            lowerGearCenter.x - lowerGearRadius * 0.2f,
            lowerGearCenter.y - lowerGearRadius * 0.65f,
            lowerGearCenter.x + lowerGearRadius * 0.38f,
            lowerGearCenter.y - lowerGearRadius * 0.35f
        )
        drawPath(
            path = paths.threadBack,
            color = yarnMain.copy(alpha = 0.85f),
            style = Stroke(width = 2.0f * u, cap = StrokeCap.Round)
        )

        // Draw interlocking mechanical gears cluster
        drawMechanicalGearsCluster(
            primaryColor = primary,
            secondaryColor = secondary,
            tertiaryColor = tertiary,
            hubColor = onPrimaryContainer,
            axleColor = surfaceContainerHighest,
            mainRotationDeg = mainRot,
            pinionRotationDeg = pinionRot,
            lowerGearRotationDeg = lowerRot,
            mainGearCenter = mainGearCenter,
            mainGearRadius = mainGearRadius,
            pinionCenter = pinionCenter,
            pinionRadius = pinionRadius,
            lowerGearCenter = lowerGearCenter,
            lowerGearRadius = lowerGearRadius
        )

        // Draw foreground yarn thread looping around lower-left axle toward the cat's paw
        val catPivot = Offset(w * 0.805f, h * 0.72f)
        val hopY = -hopProgress * (h * 0.085f)
        val pawTarget = Offset(
            x = pinionCenter.x + pinionRadius * 0.78f - swatImpact * 4.5f * u,
            y = pinionCenter.y + pinionRadius * 0.62f + hopY + (1f - batRaise) * 6.5f * u
        )

        paths.threadFront.reset()
        paths.threadFront.moveTo(
            lowerGearCenter.x + lowerGearRadius * 0.38f,
            lowerGearCenter.y - lowerGearRadius * 0.35f
        )
        paths.threadFront.cubicTo(
            lowerGearCenter.x + lowerGearRadius * 0.82f,
            lowerGearCenter.y + lowerGearRadius * 0.45f,
            lowerGearCenter.x - lowerGearRadius * 0.15f,
            lowerGearCenter.y + lowerGearRadius * 0.65f + threadTensionY,
            w * 0.48f,
            h * 0.88f + threadTensionY * 0.8f
        )
        paths.threadFront.cubicTo(
            w * 0.64f,
            h * 0.92f + threadTensionY,
            catPivot.x - 16f * u,
            h * 0.82f,
            pawTarget.x + 2f * u,
            pawTarget.y + 3f * u
        )

        drawPath(
            path = paths.threadFront,
            color = yarnMain,
            style = Stroke(width = 2.1f * u, cap = StrokeCap.Round)
        )

        // Soft thread-bounce shimmer along the yarn thread
        val shimmerAlpha = (0.28f + swatImpact * 0.52f).coerceIn(0f, 0.85f)
        drawPath(
            path = paths.threadFront,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    yarnHighlight.copy(alpha = shimmerAlpha),
                    Color.White.copy(alpha = shimmerAlpha * 0.75f),
                    Color.Transparent
                ),
                startX = lowerGearCenter.x,
                endX = pawTarget.x
            ),
            style = Stroke(width = 1.4f * u, cap = StrokeCap.Round)
        )

        // Draw rocking blue-grey Yarn Ball (lower-left)
        val yarnRockDeg = -10f * batRaise + swatImpact * 18f + tailSwing * 3.5f
        rotate(degrees = yarnRockDeg, pivot = yarnCenter) {
            paths.yarnClip.reset()
            paths.yarnClip.addOval(Rect(center = yarnCenter, radius = yarnRadius))
            clipPath(paths.yarnClip) {
                drawCircle(color = yarnMain, radius = yarnRadius, center = yarnCenter)
                drawArc(
                    color = yarnHighlight,
                    startAngle = 205f,
                    sweepAngle = 125f,
                    useCenter = false,
                    topLeft = Offset(yarnCenter.x - 12f * u, yarnCenter.y - 7.5f * u),
                    size = Size(22f * u, 19f * u),
                    style = Stroke(width = 2.0f * u, cap = StrokeCap.Round)
                )
                drawArc(
                    color = yarnHighlight.copy(alpha = 0.85f),
                    startAngle = 20f,
                    sweepAngle = 130f,
                    useCenter = false,
                    topLeft = Offset(yarnCenter.x - 8.5f * u, yarnCenter.y - 11f * u),
                    size = Size(20f * u, 19f * u),
                    style = Stroke(width = 1.9f * u, cap = StrokeCap.Round)
                )
                drawArc(
                    color = ink.copy(alpha = 0.28f),
                    startAngle = 140f,
                    sweepAngle = 115f,
                    useCenter = false,
                    topLeft = Offset(yarnCenter.x - 5f * u, yarnCenter.y - 8.5f * u),
                    size = Size(19f * u, 18f * u),
                    style = Stroke(width = 1.6f * u, cap = StrokeCap.Round)
                )
            }
            drawCircle(
                color = ink,
                radius = yarnRadius,
                center = yarnCenter,
                style = Stroke(width = 2.1f * u)
            )
        }

        // Draw Cat ("The Playful Cog Batter") on the right side
        val bodyScaleX = 1f - hopProgress * 0.06f
        val bodyScaleY = 1f + hopProgress * 0.08f
        val breathe = sin(animClock * 2.4f) * 0.8f * u

        translate(left = 0f, top = hopY) {
            scale(scaleX = bodyScaleX, scaleY = bodyScaleY, pivot = catPivot) {
                // Curled S-curve swishing tail behind the cat body
                val tailBase = Offset(catPivot.x + 12f * u, catPivot.y + 14f * u)
                val tailTipX = tailBase.x + (13f + tailSwing * 5.5f) * u
                val tailTipY = tailBase.y - (21f + cos(tailPhase.toDouble()).toFloat() * 3f) * u
                paths.tail.reset()
                paths.tail.moveTo(tailBase.x, tailBase.y)
                paths.tail.cubicTo(
                    tailBase.x + (18f + tailSwing * 4f) * u,
                    tailBase.y + 2f * u,
                    tailBase.x + (2f - tailSwing * 5f) * u,
                    tailBase.y - 15f * u,
                    tailTipX,
                    tailTipY
                )
                drawPath(
                    path = paths.tail,
                    color = ink,
                    style = Stroke(width = 8.8f * u, cap = StrokeCap.Round)
                )
                drawPath(
                    path = paths.tail,
                    color = catCoat,
                    style = Stroke(width = 4.6f * u, cap = StrokeCap.Round)
                )

                // Curled sitting body
                val bodyTopLeft = Offset(catPivot.x - 16f * u, catPivot.y - 2f * u + breathe * 0.5f)
                val bodySize = Size(33f * u, 25f * u - breathe * 0.5f)
                drawOval(color = catCoat, topLeft = bodyTopLeft, size = bodySize)
                drawOval(
                    color = catBelly,
                    topLeft = Offset(catPivot.x - 11f * u, catPivot.y + 3f * u + breathe * 0.5f),
                    size = Size(18f * u, 17.5f * u - breathe * 0.5f)
                )
                drawOval(
                    color = ink,
                    topLeft = bodyTopLeft,
                    size = bodySize,
                    style = Stroke(width = 2.3f * u)
                )

                // Resting left/back paw
                drawOval(
                    color = catCoat,
                    topLeft = Offset(catPivot.x - 2f * u, catPivot.y + 17.5f * u),
                    size = Size(9.5f * u, 6.2f * u)
                )
                drawOval(
                    color = ink,
                    topLeft = Offset(catPivot.x - 2f * u, catPivot.y + 17.5f * u),
                    size = Size(9.5f * u, 6.2f * u),
                    style = Stroke(width = 2.0f * u)
                )

                // Head tilted slightly toward the spinning upper pinion
                val headCenter = Offset(catPivot.x - 1f * u, catPivot.y - 14f * u + breathe)
                val headTilt = -6f - batRaise * 3.5f + swatImpact * 4f
                rotate(degrees = headTilt, pivot = headCenter) {
                    val hx = headCenter.x
                    val hy = headCenter.y

                    paths.head.reset()
                    paths.head.moveTo(hx - 17.5f * u, hy - 4f * u)
                    paths.head.lineTo(hx - 17.5f * u, hy - 19.5f * u)
                    paths.head.cubicTo(
                        hx - 17.5f * u, hy - 21.8f * u,
                        hx - 15.2f * u, hy - 22.6f * u,
                        hx - 13.6f * u, hy - 21.2f * u
                    )
                    paths.head.lineTo(hx - 5.5f * u, hy - 13.8f * u)
                    paths.head.cubicTo(
                        hx - 2.5f * u, hy - 14.7f * u,
                        hx + 2.5f * u, hy - 14.7f * u,
                        hx + 5.5f * u, hy - 13.8f * u
                    )
                    // Right ear (with periodic ear twitch)
                    val earTwitchOffset = earTwitchDeg * 0.22f * u
                    paths.head.lineTo(hx + 13.6f * u + earTwitchOffset, hy - 21.2f * u)
                    paths.head.cubicTo(
                        hx + 15.2f * u + earTwitchOffset, hy - 22.6f * u,
                        hx + 17.5f * u + earTwitchOffset, hy - 21.8f * u,
                        hx + 17.5f * u + earTwitchOffset * 0.5f, hy - 19.5f * u
                    )
                    paths.head.lineTo(hx + 17.5f * u, hy - 4f * u)
                    paths.head.cubicTo(
                        hx + 19.2f * u, hy - 1f * u,
                        hx + 20f * u, hy + 2.5f * u,
                        hx + 20f * u, hy + 5.5f * u
                    )
                    paths.head.cubicTo(
                        hx + 20f * u, hy + 14.2f * u,
                        hx + 11f * u, hy + 18.8f * u,
                        hx, hy + 18.8f * u
                    )
                    paths.head.cubicTo(
                        hx - 11f * u, hy + 18.8f * u,
                        hx - 20f * u, hy + 14.2f * u,
                        hx - 20f * u, hy + 5.5f * u
                    )
                    paths.head.cubicTo(
                        hx - 20f * u, hy + 2.5f * u,
                        hx - 19.2f * u, hy - 1f * u,
                        hx - 17.5f * u, hy - 4f * u
                    )
                    paths.head.close()

                    drawPath(path = paths.head, color = catCoat)
                    drawPath(
                        path = paths.head,
                        color = ink,
                        style = Stroke(width = 2.3f * u, join = StrokeJoin.Round)
                    )

                    // Inner ears
                    paths.leftEarInner.reset()
                    paths.leftEarInner.moveTo(hx - 14.4f * u, hy - 17.2f * u)
                    paths.leftEarInner.lineTo(hx - 8.8f * u, hy - 11.8f * u)
                    paths.leftEarInner.lineTo(hx - 14.4f * u, hy - 8.8f * u)
                    paths.leftEarInner.close()
                    drawPath(path = paths.leftEarInner, color = catEarInner)

                    paths.rightEarInner.reset()
                    paths.rightEarInner.moveTo(hx + 14.4f * u + earTwitchOffset * 0.6f, hy - 17.2f * u)
                    paths.rightEarInner.lineTo(hx + 8.8f * u, hy - 11.8f * u)
                    paths.rightEarInner.lineTo(hx + 14.4f * u, hy - 8.8f * u)
                    paths.rightEarInner.close()
                    drawPath(path = paths.rightEarInner, color = catEarInner)

                    // Whiskers
                    val whiskerColor = ink.copy(alpha = 0.55f)
                    drawLine(
                        color = whiskerColor,
                        start = Offset(hx - 16f * u, hy + 4.5f * u),
                        end = Offset(hx - 24f * u, hy + 3f * u),
                        strokeWidth = 1.4f * u,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = whiskerColor,
                        start = Offset(hx - 16f * u, hy + 7.5f * u),
                        end = Offset(hx - 24f * u, hy + 9f * u),
                        strokeWidth = 1.4f * u,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = whiskerColor,
                        start = Offset(hx + 16f * u, hy + 4.5f * u),
                        end = Offset(hx + 24f * u, hy + 3f * u),
                        strokeWidth = 1.4f * u,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = whiskerColor,
                        start = Offset(hx + 16f * u, hy + 7.5f * u),
                        end = Offset(hx + 24f * u, hy + 9f * u),
                        strokeWidth = 1.4f * u,
                        cap = StrokeCap.Round
                    )

                    // Cheek blush
                    val blushAlpha = if (isHappyEyes) 0.58f else 0.40f
                    drawCircle(
                        color = catEarInner.copy(alpha = blushAlpha),
                        radius = 3.0f * u,
                        center = Offset(hx - 12.2f * u, hy + 6.5f * u)
                    )
                    drawCircle(
                        color = catEarInner.copy(alpha = blushAlpha),
                        radius = 3.0f * u,
                        center = Offset(hx + 12.2f * u, hy + 6.5f * u)
                    )

                    // Kawaii eyes (looking playfully toward the gears, or happy blink)
                    val leftEye = Offset(hx - 7.8f * u, hy + 1.5f * u)
                    val rightEye = Offset(hx + 7.8f * u, hy + 1.5f * u)
                    val eyeR = 2.8f * u
                    for (eye in listOf(leftEye, rightEye)) {
                        when {
                            isHappyEyes -> {
                                drawArc(
                                    color = ink,
                                    startAngle = 195f,
                                    sweepAngle = 150f,
                                    useCenter = false,
                                    topLeft = Offset(eye.x - eyeR * 1.1f, eye.y - eyeR * 0.65f),
                                    size = Size(eyeR * 2.2f, eyeR * 1.5f),
                                    style = Stroke(width = 1.8f * u, cap = StrokeCap.Round)
                                )
                            }
                            isBlinking -> {
                                drawLine(
                                    color = ink,
                                    start = Offset(eye.x - eyeR, eye.y),
                                    end = Offset(eye.x + eyeR, eye.y),
                                    strokeWidth = 1.6f * u,
                                    cap = StrokeCap.Round
                                )
                            }
                            else -> {
                                drawCircle(color = ink, radius = eyeR, center = eye)
                                drawCircle(
                                    color = Color.White,
                                    radius = eyeR * 0.38f,
                                    center = Offset(eye.x - eyeR * 0.32f, eye.y - eyeR * 0.28f)
                                )
                            }
                        }
                    }

                    // Tiny triangle nose
                    paths.nose.reset()
                    paths.nose.moveTo(hx - 2.2f * u, hy + 5.2f * u)
                    paths.nose.lineTo(hx + 2.2f * u, hy + 5.2f * u)
                    paths.nose.lineTo(hx, hy + 7.8f * u)
                    paths.nose.close()
                    drawPath(path = paths.nose, color = catEarInner)
                    drawPath(
                        path = paths.nose,
                        color = ink,
                        style = Stroke(width = 1.3f * u, join = StrokeJoin.Round)
                    )

                    // Kawaii 'w' cat mouth
                    paths.mouth.reset()
                    paths.mouth.moveTo(hx - 3.6f * u, hy + 10.2f * u)
                    paths.mouth.cubicTo(
                        hx - 2.2f * u, hy + 12.1f * u,
                        hx - 0.6f * u, hy + 11.4f * u,
                        hx, hy + 9.6f * u
                    )
                    paths.mouth.cubicTo(
                        hx + 0.6f * u, hy + 11.4f * u,
                        hx + 2.2f * u, hy + 12.1f * u,
                        hx + 3.6f * u, hy + 10.2f * u
                    )
                    drawPath(
                        path = paths.mouth,
                        color = ink,
                        style = Stroke(width = 1.8f * u, cap = StrokeCap.Round)
                    )
                }

                // Raised batting right paw reaching toward the upper pinion gear teeth
                val shoulder = Offset(catPivot.x - 11f * u, catPivot.y + 4f * u)
                val pawTip = Offset(pawTarget.x, pawTarget.y - hopY)
                drawLine(
                    color = ink,
                    start = shoulder,
                    end = pawTip,
                    strokeWidth = 9.2f * u,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = catCoat,
                    start = shoulder,
                    end = pawTip,
                    strokeWidth = 5.2f * u,
                    cap = StrokeCap.Round
                )
                // Cute paw pad bean on the swatting paw
                drawCircle(
                    color = catEarInner.copy(alpha = 0.85f),
                    radius = 1.7f * u,
                    center = pawTip
                )
            }
        }

        // Playful paw-swipe motion arcs during swat
        val swipeAlpha = max(swatImpact, hopProgress * 0.7f)
        if (swipeAlpha > 0.08f) {
            drawArc(
                color = primary.copy(alpha = swipeAlpha * 0.75f),
                startAngle = 145f,
                sweepAngle = 55f,
                useCenter = false,
                topLeft = Offset(pawTarget.x - 14f * u, pawTarget.y - 12f * u),
                size = Size(24f * u, 24f * u),
                style = Stroke(width = 1.8f * u, cap = StrokeCap.Round)
            )
            drawArc(
                color = tertiary.copy(alpha = swipeAlpha * 0.65f),
                startAngle = 152f,
                sweepAngle = 44f,
                useCenter = false,
                topLeft = Offset(pawTarget.x - 19f * u, pawTarget.y - 16f * u),
                size = Size(30f * u, 30f * u),
                style = Stroke(width = 1.4f * u, cap = StrokeCap.Round)
            )
        }

        // Floating tiny crescent & star motes
        val mote1Phase = (animClock * 1.4f) % (2f * PI.toFloat())
        val mote1Alpha = (0.35f + 0.45f * sin(mote1Phase)).coerceIn(0.15f, 0.85f)
        drawSparkleStar(
            path = paths.star,
            center = Offset(w * 0.89f, h * 0.22f + sin(mote1Phase) * 2.5f * u),
            radius = (3.4f + hopProgress * 1.4f) * u,
            color = tertiary.copy(alpha = mote1Alpha)
        )

        val mote2Phase = (animClock * 1.1f + 1.8f) % (2f * PI.toFloat())
        val mote2Alpha = (0.30f + 0.45f * sin(mote2Phase)).coerceIn(0.12f, 0.80f)
        drawSparkleStar(
            path = paths.star,
            center = Offset(w * 0.14f, h * 0.34f + cos(mote2Phase) * 2.2f * u),
            radius = 2.8f * u,
            color = primary.copy(alpha = mote2Alpha)
        )

        val crescentPhase = (animClock * 0.9f + 0.7f) % (2f * PI.toFloat())
        val crescentAlpha = (0.35f + 0.40f * sin(crescentPhase)).coerceIn(0.15f, 0.80f)
        drawCrescentMote(
            path = paths.crescent,
            center = Offset(w * 0.56f, h * 0.14f + sin(crescentPhase) * 2.0f * u),
            radius = 3.2f * u,
            color = secondary.copy(alpha = crescentAlpha)
        )
    }
}

private fun DrawScope.drawSparkleStar(
    path: Path,
    center: Offset,
    radius: Float,
    color: Color
) {
    val inner = radius * 0.34f
    path.reset()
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

private fun DrawScope.drawCrescentMote(
    path: Path,
    center: Offset,
    radius: Float,
    color: Color
) {
    path.reset()
    path.moveTo(center.x - radius * 0.2f, center.y - radius)
    path.cubicTo(
        center.x + radius * 0.85f, center.y - radius * 0.7f,
        center.x + radius * 0.85f, center.y + radius * 0.7f,
        center.x - radius * 0.2f, center.y + radius
    )
    path.cubicTo(
        center.x + radius * 0.35f, center.y + radius * 0.45f,
        center.x + radius * 0.35f, center.y - radius * 0.45f,
        center.x - radius * 0.2f, center.y - radius
    )
    path.close()
    drawPath(path = path, color = color)
}
