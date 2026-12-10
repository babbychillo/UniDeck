package com.unideck.app.ui.settings.companions

import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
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
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

private val BeeGold = Color(0xFFFFD43B)
private val BeeShade = Color(0xFFF5B700)
private val BeeStripeBrown = Color(0xFF4A2E1B)
private val BeeWingTint = Color(0xFFE3F7FF)
private val BeeInk = Color(0xFF231F20)
private val BeeBlush = Color(0xFFFF85A1)
private val PotAmber = Color(0xFFD97736)
private val HoneyGold = Color(0xFFFFB703)
private val WrenchSilver = Color(0xFFD8DEE9)
private val WrenchShade = Color(0xFF9AA5B4)

/**
 * Reusable [Path] and [Stroke] cache for [BeeMechanicHero] to keep 60fps Canvas draws allocation-free.
 */
private class BeeMechanicDrawCache {
    val bodyClipPath = Path()
    val stingerPath = Path()
    val leftAntennaPath = Path()
    val rightAntennaPath = Path()
    val honeyDripPath = Path()
    val wrenchPath = Path()

    val outlineStroke = Stroke(width = 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val thinOutlineStroke = Stroke(width = 1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val antennaStroke = Stroke(width = 1.9f, cap = StrokeCap.Round)
    val wingStroke = Stroke(width = 1.8f, cap = StrokeCap.Round)
    val wingArcStroke = Stroke(width = 1.4f, cap = StrokeCap.Round)
    val smileStroke = Stroke(width = 1.7f, cap = StrokeCap.Round)
}

/**
 * "The Hovering Pit-Crew Engineer":
 * Bold-outlined kawaii golden-and-brown striped bee hovering beside the upper-right pinion gear,
 * tightening an upper tooth with a tiny wrench while an overflowing honey pot & daisy sit near
 * the lower-left cog.
 */
@Composable
internal fun BeeMechanicHero(
    speedMultiplier: Float,
    hopProgress: Float,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val primaryColor = cs.primary
    val secondaryColor = cs.secondary
    val tertiaryColor = cs.tertiary
    val axleColor = cs.onPrimaryContainer
    val hubColor = cs.surfaceContainerHighest

    val currentSpeed by rememberUpdatedState(speedMultiplier.coerceAtLeast(0.1f))
    val drawCache = remember { BeeMechanicDrawCache() }

    // Continuous phase accumulators so speedMultiplier ramps smoothly without angle jumps.
    var mainGearDeg by remember { mutableFloatStateOf(0f) }
    var hoverPhase by remember { mutableFloatStateOf(0f) }
    var wingPhase by remember { mutableFloatStateOf(0f) }
    var nudgePhase by remember { mutableFloatStateOf(0f) }
    var sparklePhase by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastFrameNs = 0L
        while (true) {
            withInfiniteAnimationFrameNanos { frameNs ->
                if (lastFrameNs != 0L) {
                    val dt = ((frameNs - lastFrameNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    val speed = currentSpeed

                    // Base: 12-tooth center gear rotates 30 deg/sec (12s per revolution).
                    mainGearDeg = (mainGearDeg + dt * 30f * speed) % 360f
                    // Figure-8 hover loop (~2.6s base cycle)
                    hoverPhase = (hoverPhase + dt * (2f * PI.toFloat() / 2.6f) * speed) % (2f * PI.toFloat())
                    // Rapid wing flutter (~110ms cycle)
                    wingPhase = (wingPhase + dt * (2f * PI.toFloat() / 0.110f) * speed) % (2f * PI.toFloat())
                    // Wrench nudge every ~2.2s
                    nudgePhase = (nudgePhase + dt * (1f / 2.2f) * speed) % 1f
                    // Rising honey/pollen sparkles (~3.0s loop)
                    sparklePhase = (sparklePhase + dt * (1f / 3.0f) * (0.7f + 0.3f * speed)) % 1f
                }
                lastFrameNs = frameNs
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val minDim = size.minDimension

        // Wrench nudge impulse: quick dip & tap around nudgePhase in [0.58..0.86]
        val nudgePulse = computeNudgeImpulse(nudgePhase)
        val reactiveGearBounce = computeGearBounce(nudgePhase) * 6.5f

        val mainRot = mainGearDeg + reactiveGearBounce * 0.35f
        val pinionRot = -mainGearDeg * (12f / 9f) - reactiveGearBounce
        val lowerRot = mainGearDeg * (12f / 6f) + reactiveGearBounce * 0.45f

        val mainCenter = Offset(w * 0.48f, h * 0.56f)
        val mainRadius = minDim * 0.34f
        val pinionCenter = Offset(w * 0.69f, h * 0.31f)
        val pinionRadius = minDim * 0.19f
        val lowerCenter = Offset(w * 0.28f, h * 0.68f)
        val lowerRadius = minDim * 0.17f

        // Soft amber halo pulse behind bee & honey pot (no hard discs or borders)
        val haloPulse = 0.5f + 0.5f * sin(hoverPhase)
        val beeAnchor = Offset(w * 0.835f, h * 0.34f)
        val potAnchor = Offset(w * 0.135f, h * 0.75f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    BeeGold.copy(alpha = 0.20f + 0.10f * haloPulse),
                    HoneyGold.copy(alpha = 0.08f + 0.05f * haloPulse),
                    Color.Transparent
                ),
                center = beeAnchor,
                radius = minDim * 0.38f
            ),
            radius = minDim * 0.38f,
            center = beeAnchor
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    HoneyGold.copy(alpha = 0.18f + 0.08f * (1f - haloPulse)),
                    Color.Transparent
                ),
                center = potAnchor,
                radius = minDim * 0.26f
            ),
            radius = minDim * 0.26f,
            center = potAnchor
        )

        // Interlocking gears cluster from SettingsCompanionHero.kt
        drawMechanicalGearsCluster(
            primaryColor = primaryColor,
            secondaryColor = secondaryColor,
            tertiaryColor = tertiaryColor,
            hubColor = hubColor,
            axleColor = axleColor,
            mainRotationDeg = mainRot,
            pinionRotationDeg = pinionRot,
            lowerGearRotationDeg = lowerRot,
            mainGearCenter = mainCenter,
            mainGearRadius = mainRadius,
            pinionCenter = pinionCenter,
            pinionRadius = pinionRadius,
            lowerGearCenter = lowerCenter,
            lowerGearRadius = lowerRadius
        )

        // Grounded Honey Pot + Daisy near lower-left cog
        val potScale = (minDim / 112f).coerceIn(0.65f, 1.5f)
        drawGroundedHoneyPot(
            cache = drawCache,
            anchor = potAnchor,
            unitScale = potScale,
            wobbleDeg = sin(hoverPhase * 0.5f) * 1.8f + hopProgress * 3.5f
        )

        // Rising golden pollen & honey-droplet sparkles drifting upward from the honey pot
        drawRisingHoneySparkles(
            potCenter = potAnchor,
            unitScale = potScale,
            phase = sparklePhase
        )

        // Hovering Bee + Wrench beside the upper-right pinion gear
        val maxFloatY = 4.dp.toPx()
        val maxFloatX = 1.6.dp.toPx()
        val figure8Y = sin(hoverPhase) * maxFloatY
        val figure8X = sin(hoverPhase * 2f) * maxFloatX
        val tapHopY = -hopProgress * 6.5.dp.toPx()
        val nudgeDipX = -nudgePulse * 4.2.dp.toPx()
        val nudgeDipY = nudgePulse * 2.0.dp.toPx()

        val beeCenter = Offset(
            x = beeAnchor.x + figure8X + nudgeDipX,
            y = beeAnchor.y + figure8Y + tapHopY + nudgeDipY
        )

        val beeScale = (minDim / 112f).coerceIn(0.65f, 1.5f)
        val squashX = 1f + hopProgress * 0.08f - nudgePulse * 0.04f
        val squashY = 1f - hopProgress * 0.06f + nudgePulse * 0.04f

        drawHoveringEngineerBee(
            cache = drawCache,
            center = beeCenter,
            unitScale = beeScale,
            squashX = squashX,
            squashY = squashY,
            wingFlap = sin(wingPhase),
            antennaBob = sin(hoverPhase - 0.65f),
            nudgePulse = nudgePulse,
            hopProgress = hopProgress
        )

        // Subtle torque-tap glint on the upper pinion tooth during wrench nudge peak
        if (nudgePulse > 0.35f) {
            val glintAlpha = ((nudgePulse - 0.35f) / 0.65f).coerceIn(0f, 1f)
            val contactPoint = Offset(
                x = pinionCenter.x + pinionRadius * 0.42f,
                y = pinionCenter.y - pinionRadius * 0.86f
            )
            drawTorqueGlint(center = contactPoint, radius = 4.5f * beeScale, alpha = glintAlpha)
        }
    }
}

private fun computeNudgeImpulse(phase: Float): Float {
    // Active tap window between 0.58 and 0.86 of the 2.2s cycle
    if (phase < 0.58f || phase > 0.86f) return 0f
    val local = (phase - 0.58f) / 0.28f
    // Smooth bell curve peaking at 0.5
    return sin(local * PI.toFloat()).pow(1.6f)
}

private fun computeGearBounce(phase: Float): Float {
    // Reactive bounce right after the wrench contact peak (~0.72..0.95)
    if (phase < 0.70f || phase > 0.96f) return 0f
    val local = (phase - 0.70f) / 0.26f
    val decay = 1f - local
    return sin(local * PI.toFloat() * 2.5f) * decay
}

private fun DrawScope.drawHoveringEngineerBee(
    cache: BeeMechanicDrawCache,
    center: Offset,
    unitScale: Float,
    squashX: Float,
    squashY: Float,
    wingFlap: Float,
    antennaBob: Float,
    nudgePulse: Float,
    hopProgress: Float
) {
    translate(left = center.x, top = center.y) {
        scale(scaleX = unitScale * squashX, scaleY = unitScale * squashY, pivot = Offset.Zero) {
            val bodyTilt = -6f - nudgePulse * 11f - hopProgress * 5f
            rotate(degrees = bodyTilt, pivot = Offset.Zero) {
                // Translucent wing-flutter motion arcs behind wings
                drawWingMotionArcs(cache = cache, wingFlap = wingFlap)

                // Back & front translucent fluttering wings
                val flapDeg = wingFlap * (13f + hopProgress * 7f)
                rotate(degrees = -16f - flapDeg, pivot = Offset(-1f, -10f)) {
                    drawOval(
                        color = BeeWingTint.copy(alpha = 0.88f),
                        topLeft = Offset(-10f, -27f),
                        size = Size(13f, 18f)
                    )
                    drawOval(
                        color = BeeInk,
                        topLeft = Offset(-10f, -27f),
                        size = Size(13f, 18f),
                        style = cache.wingStroke
                    )
                }
                rotate(degrees = 18f + flapDeg, pivot = Offset(6f, -10f)) {
                    drawOval(
                        color = BeeWingTint.copy(alpha = 0.88f),
                        topLeft = Offset(3f, -27f),
                        size = Size(13f, 18f)
                    )
                    drawOval(
                        color = BeeInk,
                        topLeft = Offset(3f, -27f),
                        size = Size(13f, 18f),
                        style = cache.wingStroke
                    )
                }

                // Bobbing curly antennae
                val antOffset = antennaBob * 2.2f
                cache.leftAntennaPath.reset()
                cache.leftAntennaPath.moveTo(-7f, -12f)
                cache.leftAntennaPath.cubicTo(-10f, -19f, -15f + antOffset, -21f, -16f + antOffset, -18f)
                cache.rightAntennaPath.reset()
                cache.rightAntennaPath.moveTo(-1f, -13f)
                cache.rightAntennaPath.cubicTo(-3f, -20f, -7f + antOffset, -23f, -9f + antOffset, -20f)

                drawPath(cache.leftAntennaPath, color = BeeInk, style = cache.antennaStroke)
                drawPath(cache.rightAntennaPath, color = BeeInk, style = cache.antennaStroke)
                drawCircle(color = BeeInk, radius = 2.0f, center = Offset(-16f + antOffset, -18f))
                drawCircle(color = BeeInk, radius = 2.0f, center = Offset(-9f + antOffset, -20f))

                // Cute tiny stinger on right-rear
                cache.stingerPath.reset()
                cache.stingerPath.moveTo(17.5f, -1.5f)
                cache.stingerPath.lineTo(23.5f, 1.0f)
                cache.stingerPath.lineTo(17.5f, 3.5f)
                cache.stingerPath.close()
                drawPath(cache.stingerPath, color = BeeInk)

                // Plump golden-and-brown striped bee body
                val bodyRect = Rect(left = -18f, top = -13f, right = 19f, bottom = 15f)
                cache.bodyClipPath.reset()
                cache.bodyClipPath.addOval(bodyRect)
                clipPath(cache.bodyClipPath) {
                    drawOval(color = BeeGold, topLeft = bodyRect.topLeft, size = bodyRect.size)
                    // Soft lower shading
                    drawOval(
                        color = BeeShade.copy(alpha = 0.45f),
                        topLeft = Offset(-18f, 4f),
                        size = Size(37f, 13f)
                    )
                    // Bold brown stripes
                    drawRect(color = BeeStripeBrown, topLeft = Offset(-0.5f, -15f), size = Size(5.4f, 32f))
                    drawRect(color = BeeStripeBrown, topLeft = Offset(8.8f, -15f), size = Size(5.4f, 32f))
                }
                drawOval(
                    color = BeeInk,
                    topLeft = bodyRect.topLeft,
                    size = bodyRect.size,
                    style = cache.outlineStroke
                )

                // Rosy cheeks
                drawCircle(color = BeeBlush.copy(alpha = 0.68f), radius = 2.3f, center = Offset(-13.5f, 4.2f))
                drawCircle(color = BeeBlush.copy(alpha = 0.68f), radius = 2.3f, center = Offset(-3.5f, 4.2f))

                // Kawaii eyes (facing left toward the pinion gear)
                val leftEye = Offset(-12.2f, -1.0f)
                val rightEye = Offset(-4.8f, -1.0f)
                drawCircle(color = BeeInk, radius = 2.2f, center = leftEye)
                drawCircle(color = BeeInk, radius = 2.2f, center = rightEye)
                drawCircle(color = Color.White, radius = 0.8f, center = leftEye + Offset(-0.6f, -0.7f))
                drawCircle(color = Color.White, radius = 0.8f, center = rightEye + Offset(-0.6f, -0.7f))

                // Happy smile
                drawArc(
                    color = BeeInk,
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(-10.8f, 2.0f),
                    size = Size(4.6f, 3.2f),
                    style = cache.smileStroke
                )

                // Front legs + tiny metallic wrench reaching toward the upper-right pinion tooth
                val wrenchAngle = -28f - nudgePulse * 24f
                rotate(degrees = wrenchAngle, pivot = Offset(-11f, 8f)) {
                    // Wrench shaft
                    drawRoundRect(
                        color = WrenchSilver,
                        topLeft = Offset(-27f, 6.2f),
                        size = Size(16f, 3.4f),
                        cornerRadius = CornerRadius(1.7f, 1.7f)
                    )
                    drawRoundRect(
                        color = BeeInk,
                        topLeft = Offset(-27f, 6.2f),
                        size = Size(16f, 3.4f),
                        cornerRadius = CornerRadius(1.7f, 1.7f),
                        style = cache.thinOutlineStroke
                    )

                    // C-shaped open wrench head gripping the gear tooth
                    cache.wrenchPath.reset()
                    cache.wrenchPath.moveTo(-25.5f, 4.2f)
                    cache.wrenchPath.lineTo(-30.5f, 4.2f)
                    cache.wrenchPath.lineTo(-32.0f, 6.2f)
                    cache.wrenchPath.lineTo(-28.5f, 6.6f)
                    cache.wrenchPath.lineTo(-28.5f, 9.2f)
                    cache.wrenchPath.lineTo(-32.0f, 9.6f)
                    cache.wrenchPath.lineTo(-30.5f, 11.6f)
                    cache.wrenchPath.lineTo(-25.5f, 11.6f)
                    cache.wrenchPath.close()

                    drawPath(cache.wrenchPath, color = WrenchShade)
                    drawPath(cache.wrenchPath, color = BeeInk, style = cache.thinOutlineStroke)

                    // Tiny front legs gripping the wrench handle
                    drawCircle(color = BeeGold, radius = 2.3f, center = Offset(-13.5f, 8.2f))
                    drawCircle(color = BeeInk, radius = 2.3f, center = Offset(-13.5f, 8.2f), style = cache.thinOutlineStroke)
                    drawCircle(color = BeeGold, radius = 2.1f, center = Offset(-18.0f, 8.0f))
                    drawCircle(color = BeeInk, radius = 2.1f, center = Offset(-18.0f, 8.0f), style = cache.thinOutlineStroke)
                }
            }
        }
    }
}

private fun DrawScope.drawWingMotionArcs(
    cache: BeeMechanicDrawCache,
    wingFlap: Float
) {
    val alphaBase = 0.25f + 0.30f * abs(wingFlap)
    drawArc(
        color = BeeWingTint.copy(alpha = alphaBase),
        startAngle = 215f,
        sweepAngle = 52f,
        useCenter = false,
        topLeft = Offset(-16f, -33f),
        size = Size(18f, 14f),
        style = cache.wingArcStroke
    )
    drawArc(
        color = BeeWingTint.copy(alpha = alphaBase * 0.8f),
        startAngle = 275f,
        sweepAngle = 50f,
        useCenter = false,
        topLeft = Offset(4f, -33f),
        size = Size(18f, 14f),
        style = cache.wingArcStroke
    )
}

private fun DrawScope.drawGroundedHoneyPot(
    cache: BeeMechanicDrawCache,
    anchor: Offset,
    unitScale: Float,
    wobbleDeg: Float
) {
    translate(left = anchor.x, top = anchor.y) {
        scale(scaleX = unitScale, scaleY = unitScale, pivot = Offset.Zero) {
            rotate(degrees = wobbleDeg, pivot = Offset(0f, 6f)) {
                // Rounded honey pot body
                drawOval(
                    color = PotAmber,
                    topLeft = Offset(-10.5f, -5.5f),
                    size = Size(21f, 18.5f)
                )
                drawOval(
                    color = BeeInk,
                    topLeft = Offset(-10.5f, -5.5f),
                    size = Size(21f, 18.5f),
                    style = cache.outlineStroke
                )

                // Pot neck / rim
                drawRoundRect(
                    color = PotAmber,
                    topLeft = Offset(-8.0f, -9.5f),
                    size = Size(16f, 5.2f),
                    cornerRadius = CornerRadius(2.6f, 2.6f)
                )
                drawRoundRect(
                    color = BeeInk,
                    topLeft = Offset(-8.0f, -9.5f),
                    size = Size(16f, 5.2f),
                    cornerRadius = CornerRadius(2.6f, 2.6f),
                    style = cache.thinOutlineStroke
                )

                // Glossy overflowing golden honey drip over the rim
                cache.honeyDripPath.reset()
                cache.honeyDripPath.moveTo(-7.2f, -7.2f)
                cache.honeyDripPath.lineTo(7.2f, -7.2f)
                cache.honeyDripPath.lineTo(7.2f, -2.5f)
                cache.honeyDripPath.cubicTo(5.4f, -2.5f, 4.9f, 3.0f, 3.0f, 3.0f)
                cache.honeyDripPath.cubicTo(1.1f, 3.0f, 1.0f, -2.0f, -0.9f, -2.0f)
                cache.honeyDripPath.cubicTo(-2.7f, -2.0f, -3.1f, 1.2f, -4.9f, 1.2f)
                cache.honeyDripPath.cubicTo(-6.5f, 1.2f, -7.2f, -2.2f, -7.2f, -7.2f)
                cache.honeyDripPath.close()

                drawPath(cache.honeyDripPath, color = HoneyGold)
                drawPath(cache.honeyDripPath, color = BeeInk, style = cache.thinOutlineStroke)

                // Tiny 5-petal white daisy tucked beside the honey pot
                val flowerCenter = Offset(9.5f, 9.2f)
                for (i in 0 until 5) {
                    val angle = (i * 72f * PI / 180.0).toFloat()
                    drawCircle(
                        color = Color.White,
                        radius = 2.4f,
                        center = Offset(
                            flowerCenter.x + cos(angle) * 2.9f,
                            flowerCenter.y + sin(angle) * 2.9f
                        )
                    )
                }
                drawCircle(color = HoneyGold, radius = 2.0f, center = flowerCenter)
            }
        }
    }
}

private fun DrawScope.drawRisingHoneySparkles(
    potCenter: Offset,
    unitScale: Float,
    phase: Float
) {
    val particleCount = 4
    for (i in 0 until particleCount) {
        val t = (phase + i * 0.25f) % 1f
        // Fade in quickly, drift up, fade out smoothly
        val alpha = when {
            t < 0.15f -> t / 0.15f
            t > 0.72f -> (1f - t) / 0.28f
            else -> 1f
        }.coerceIn(0f, 1f) * 0.85f

        val driftX = sin(t * PI.toFloat() * 2f + i * 1.4f) * 5.5f * unitScale + (i - 1.5f) * 3.5f * unitScale
        val riseY = -12f * unitScale - t * 34f * unitScale
        val pCenter = Offset(potCenter.x + driftX, potCenter.y + riseY)
        val radius = (2.1f - t * 0.7f) * unitScale

        val color = if (i % 2 == 0) HoneyGold else BeeGold
        drawCircle(
            color = color.copy(alpha = alpha),
            radius = radius,
            center = pCenter
        )
    }
}

private fun DrawScope.drawTorqueGlint(
    center: Offset,
    radius: Float,
    alpha: Float
) {
    val glintColor = BeeGold.copy(alpha = alpha * 0.9f)
    drawLine(
        color = glintColor,
        start = center + Offset(-radius, 0f),
        end = center + Offset(radius, 0f),
        strokeWidth = 1.6f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = glintColor,
        start = center + Offset(0f, -radius),
        end = center + Offset(0f, radius),
        strokeWidth = 1.6f,
        cap = StrokeCap.Round
    )
}
