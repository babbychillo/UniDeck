package com.unideck.app.ui.companions.freeday

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

val RABBIT_STORY_BEATS = listOf(
    "Zero lectures today. Emergency carrot stash is officially on guard duty.",
    "Checked your timetable twice - not a single bell is ringing.",
    "Crunch break initiated. Notes can wait until after a quick hop.",
    "Ear radar detects 0% attendance risk in this sector.",
    "Clocking out early. Enjoy the wide-open hours!"
)

val RABBIT_WARNING_CAPTION = "Watch the ears!"
val RABBIT_TANTRUM_CAPTION = "Hmph! Careful, you'll drop my carrot!"
val RABBIT_PEEK_CAPTION = "Are you done poking me yet?"

private enum class RabbitEyeStyle {
    NEUTRAL,
    HAPPY_CARET,
    GRUMPY_X,
    ONE_EYE_PEEK
}

private data class CrumbSlot(
    val angle: Float,
    val speed: Float,
    val radius: Float,
    val spin: Float
)

private data class SteamSlot(
    val xOffset: Float,
    val phase: Float,
    val radius: Float
)

private class RabbitRenderCache {
    val nosePath = Path()
    val mouthPath = Path()
    val browPath = Path()
    val carrotBodyPath = Path()
    val carrotLeavesPath = Path()
    val squigglePath = Path()
    val exclamationPath = Path()

    val crumbSlots = Array(8) { i ->
        CrumbSlot(
            angle = -2.4f + (i / 7f) * 1.9f,
            speed = 0.7f + (i % 3) * 0.25f,
            radius = 2.2f + (i % 3) * 0.9f,
            spin = if (i % 2 == 0) 1f else -1f
        )
    }

    val steamSlots = Array(6) { i ->
        SteamSlot(
            xOffset = -16f + (i % 3) * 16f,
            phase = i / 6f,
            radius = 4.5f + (i % 3) * 1.6f
        )
    }
}

@Composable
fun RabbitFreeDayCompanionCanvas(
    state: FreeDayCompanionFrameState,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnTap by rememberUpdatedState(onTap)
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f
    val furMain = if (isDark) Color(0xFFF6F2EC) else Color(0xFFFFFBF7)
    val furShade = if (isDark) Color(0xFFE3DBD2) else Color(0xFFF2E8DF)
    val earPink = lerp(Color(0xFFFFA8C5), cs.tertiary, 0.22f)
    val ink = Color(0xFF2B2228)
    val carrotOrange = Color(0xFFFF8A2B)
    val carrotShade = Color(0xFFE06A14)
    val carrotLeaf = Color(0xFF4CAF50)
    val shadowColor = if (isDark) Color(0xFF0B0E11) else Color(0xFF2D382F)
    val warningColor = cs.error

    val cache = remember { RabbitRenderCache() }

    // Direct transparent Canvas: companion + subtle contact shadow + Carrot prop only
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .semantics {
                role = Role.Button
                contentDescription = "Rabbit companion"
            }
            .pointerInput(Unit) {
                detectTapGestures(onTap = { currentOnTap() })
            }
    ) {
        val w = size.width
        val h = size.height
        val baseScale = (76.dp.toPx() / 84f).coerceAtLeast(0.5f)
        val uniformStroke = (2.4.dp.toPx() / baseScale).coerceAtLeast(1.4f)
        val centerX = w * 0.5f + state.offsetXFraction * w * 0.42f
        val groundY = h * 0.85f

            if (state.mood == FreeDayCompanionMood.OFF_SCREEN && abs(state.offsetXFraction) > 1.25f) {
                return@Canvas
            }

            if (state.mood == FreeDayCompanionMood.PEEKING) {
                drawPeekingRabbit(
                    centerX = centerX,
                    groundY = groundY,
                    canvasWidth = w,
                    baseScale = baseScale,
                    state = state,
                    cache = cache,
                    furMain = furMain,
                    furShade = furShade,
                    earPink = earPink,
                    ink = ink
                )
                return@Canvas
            }

            // Compute 12-principles kinematics for IDLE, TRICK, ANNOYED_WARNING, TANTRUM, OFF_SCREEN
            val t = state.idleTimeSec
            val p = state.trickProgress.coerceIn(0f, 1f)

            var hopOffsetY = 0f
            var stretch = 0f
            var bodyTiltDeg = 0f
            var leftEarDeg = 0f
            var rightEarDeg = 0f
            var earFlopOverEye = false
            var noseTwitch = 0f
            var carrotHoldMode = 0 // 0 = resting, 1 = crunch nibble, 2 = protective grab, 3 = flip toss, 4 = nose balance
            var carrotFlipOffsetY = 0f
            var carrotFlipSpinDeg = 0f
            var carrotBalanceTilt = 0f
            var thumpFootOffset = 0f
            var dustPuffProgress = 0f
            var jitterX = 0f
            var turnAwayDeg = 0f
            var flipAngleDeg = 0f

            when (state.mood) {
                FreeDayCompanionMood.IDLE -> {
                    val breath = sin(t * 1.8f)
                    stretch = breath * 0.022f
                    hopOffsetY = breath * (1.5.dp.toPx() / baseScale)
                    leftEarDeg = sin(t * 1.6f) * 2.4f
                    rightEarDeg = sin(t * 1.6f - 0.5f) * 2.4f
                    noseTwitch = if (state.isCalmIdle) sin(t * 5.5f) * 0.8f * max(0f, sin(t * 0.9f)) else 0f
                }
                FreeDayCompanionMood.TRICK -> {
                    when (state.activeTrickIndex % 7) {
                        0 -> {
                            // Trick 0: Carrot Flip & Catch (crouch -> toss 360° high -> track -> catch + proud chest puff)
                            carrotHoldMode = 3
                            when {
                                p < 0.14f -> {
                                    val c = p / 0.14f
                                    stretch = -0.15f * sin(c * PI.toFloat() * 0.5f)
                                    hopOffsetY = 3f * c
                                    leftEarDeg = -14f * c
                                    rightEarDeg = 14f * c
                                }
                                p < 0.78f -> {
                                    val air = (p - 0.14f) / 0.64f
                                    val arc = sin(air * PI.toFloat())
                                    carrotFlipOffsetY = -44f * arc
                                    carrotFlipSpinDeg = air * 360f
                                    bodyTiltDeg = -8f * arc
                                    leftEarDeg = -10f * arc
                                    rightEarDeg = 10f * arc
                                }
                                else -> {
                                    val catchP = (p - 0.78f) / 0.22f
                                    val puff = sin(catchP * PI.toFloat())
                                    stretch = 0.10f * puff
                                    leftEarDeg = -12f * puff
                                    rightEarDeg = 12f * puff
                                }
                            }
                        }
                        1 -> {
                            // Trick 1: Turbo Crunch & Cheek Puff (3 rapid chomps + orange crumbs + fresh carrot pop)
                            carrotHoldMode = 1
                            val nibbleEnv = sin(p * PI.toFloat())
                            val crunchPulse = abs(sin(p * PI.toFloat() * 6f))
                            stretch = -0.05f * crunchPulse * nibbleEnv
                            bodyTiltDeg = 4f * nibbleEnv + crunchPulse * 3f
                            noseTwitch = sin(p * 36f) * 2.2f * nibbleEnv
                            leftEarDeg = -7f * nibbleEnv + crunchPulse * 5f
                            rightEarDeg = 7f * nibbleEnv - crunchPulse * 5f
                        }
                        2 -> {
                            // Trick 2: 360° Mid-Air Binky Flip (deep crouch -> somersault -> squash landing)
                            when {
                                p < 0.14f -> {
                                    val c = p / 0.14f
                                    stretch = -0.18f * sin(c * PI.toFloat() * 0.5f)
                                    hopOffsetY = 4f * c
                                    leftEarDeg = -18f * c
                                    rightEarDeg = 18f * c
                                }
                                p < 0.68f -> {
                                    val air = (p - 0.14f) / 0.54f
                                    val arc = sin(air * PI.toFloat())
                                    hopOffsetY = -42f * arc
                                    flipAngleDeg = air * 360f
                                    stretch = 0.12f * arc
                                    leftEarDeg = -14f
                                    rightEarDeg = 14f
                                }
                                else -> {
                                    val land = (p - 0.68f) / 0.32f
                                    val squash = sin(land * PI.toFloat()) * (1f - land * 0.5f)
                                    stretch = -0.18f * squash
                                    hopOffsetY = 3f * squash
                                }
                            }
                        }
                        3 -> {
                            // Trick 3: Ear-Flop Peekaboo (ears flop over eyes -> one ear lifts to peek -> pop hop)
                            earFlopOverEye = p in 0.08f..0.76f
                            if (p < 0.76f) {
                                val c = sin((p / 0.76f) * PI.toFloat())
                                stretch = -0.06f * c
                                leftEarDeg = -32f * c
                            } else {
                                val pop = (p - 0.76f) / 0.24f
                                val hop = sin(pop * PI.toFloat())
                                hopOffsetY = -16f * hop
                                stretch = 0.10f * hop
                                leftEarDeg = -14f * hop
                                rightEarDeg = 14f * hop
                            }
                        }
                        4 -> {
                            // Trick 4: High-Alert Radar Scan (tiptoes + independent radar ear swivel + nose twitch)
                            val env = sin(p * PI.toFloat())
                            stretch = 0.11f * env
                            hopOffsetY = -6f * env
                            leftEarDeg = sin(p * PI.toFloat() * 4f) * 24f
                            rightEarDeg = cos(p * PI.toFloat() * 4f) * 24f
                            noseTwitch = sin(p * 44f) * 2.5f * env
                        }
                        5 -> {
                            // Trick 5: Rapid Thump & Ear-Wave (triple back-foot thump + dust puffs + ear ripple)
                            val thumpWave = abs(sin(p * PI.toFloat() * 3f))
                            thumpFootOffset = -7.5f * thumpWave
                            dustPuffProgress = p
                            stretch = -0.06f * thumpWave
                            bodyTiltDeg = -4.5f * thumpWave
                            leftEarDeg = sin(p * PI.toFloat() * 6f) * 14f
                            rightEarDeg = sin(p * PI.toFloat() * 6f - 0.9f) * 14f
                        }
                        else -> {
                            // Trick 6: Carrot Balancing Act (balances carrot upright on nose tip, wobbles, drops back)
                            carrotHoldMode = 4
                            val env = sin(p * PI.toFloat())
                            val wobble = sin(p * PI.toFloat() * 4f) * 12f * env
                            carrotBalanceTilt = wobble
                            bodyTiltDeg = wobble * 0.45f
                            stretch = 0.05f * env
                            leftEarDeg = -10f * env + wobble * 0.4f
                            rightEarDeg = 10f * env + wobble * 0.4f
                        }
                    }
                }
                FreeDayCompanionMood.ANNOYED_WARNING -> {
                    jitterX = sin(t * 36f) * 2.2f
                    carrotHoldMode = 2
                    leftEarDeg = -16f
                    rightEarDeg = 16f
                    stretch = -0.03f
                }
                FreeDayCompanionMood.TANTRUM -> {
                    jitterX = sin(t * 44f) * 3.0f
                    carrotHoldMode = 2
                    val stomp = abs(sin(t * 14f))
                    thumpFootOffset = -6.5f * stomp
                    stretch = -0.05f * stomp
                    leftEarDeg = -26f
                    rightEarDeg = 26f
                    turnAwayDeg = if (state.exitDirection >= 0f) 24f else -24f
                }
                FreeDayCompanionMood.OFF_SCREEN -> {
                    carrotHoldMode = 2
                    val dashHop = abs(sin(t * 18f))
                    hopOffsetY = -14f * dashHop
                    stretch = 0.08f * dashHop
                    bodyTiltDeg = if (state.exitDirection >= 0f) 12f else -12f
                }
                FreeDayCompanionMood.PEEKING -> Unit
            }

            // Volume-preserving squash & stretch
            val scaleY = (1f + stretch).coerceIn(0.76f, 1.24f)
            val scaleX = (1f / (1f + stretch * 0.85f)).coerceIn(0.78f, 1.24f)

            // Soft diffused ground shadow ellipse beneath feet/carrot (zero hard border)
            val heightRatio = (-hopOffsetY / 48f).coerceIn(0f, 1f)
            val shadowWidth = (58f * baseScale) * (1f - heightRatio * 0.34f) * scaleX
            val shadowHeight = (13f * baseScale) * (1f - heightRatio * 0.28f)
            val shadowAlpha = 0.20f * (1f - heightRatio * 0.5f)
            drawOval(
                color = shadowColor.copy(alpha = shadowAlpha),
                topLeft = Offset(centerX + jitterX - shadowWidth * 0.5f, groundY - shadowHeight * 0.35f),
                size = Size(shadowWidth, shadowHeight)
            )

            // Draw articulated Rabbit + Carrot
            val eyeStyle = when {
                state.mood == FreeDayCompanionMood.TANTRUM -> RabbitEyeStyle.GRUMPY_X
                state.mood == FreeDayCompanionMood.TRICK &&
                    (state.activeTrickIndex == 1 && p in 0.25f..0.75f ||
                        state.activeTrickIndex == 2 && p in 0.15f..0.85f) -> RabbitEyeStyle.HAPPY_CARET
                else -> RabbitEyeStyle.NEUTRAL
            }

            translate(left = centerX + jitterX, top = groundY + hopOffsetY) {
                scale(scaleX = baseScale * scaleX, scaleY = baseScale * scaleY, pivot = Offset.Zero) {
                    rotate(degrees = bodyTiltDeg + turnAwayDeg * 0.4f + flipAngleDeg, pivot = Offset(0f, -24f)) {
                        // Cotton tail behind hip
                        val tailSway = sin(t * 3.2f) * 5f
                        rotate(degrees = tailSway, pivot = Offset(-18f, -15f)) {
                            drawCircle(color = furMain, radius = 7.5f, center = Offset(-22f, -15f))
                            drawCircle(
                                color = ink,
                                radius = 7.5f,
                                center = Offset(-22f, -15f),
                                style = Stroke(width = 2.0f)
                            )
                        }

                        // Back feet (with playful thump on right foot)
                        drawOval(
                            color = furShade,
                            topLeft = Offset(-20f, -10f),
                            size = Size(16f, 9f)
                        )
                        drawOval(
                            color = ink,
                            topLeft = Offset(-20f, -10f),
                            size = Size(16f, 9f),
                            style = Stroke(width = 2.0f)
                        )
                        drawOval(
                            color = furMain,
                            topLeft = Offset(4f, -10f + thumpFootOffset),
                            size = Size(16f, 9f)
                        )
                        drawOval(
                            color = ink,
                            topLeft = Offset(4f, -10f + thumpFootOffset),
                            size = Size(16f, 9f),
                            style = Stroke(width = 2.0f)
                        )

                        // Plump sitting bunny body
                        drawOval(color = furMain, topLeft = Offset(-20f, -34f), size = Size(40f, 31f))
                        drawOval(color = furShade, topLeft = Offset(-12f, -27f), size = Size(24f, 21f))
                        drawOval(
                            color = ink,
                            topLeft = Offset(-20f, -34f),
                            size = Size(40f, 31f),
                            style = Stroke(width = uniformStroke)
                        )

                        // Ears (behind head)
                        // Left ear
                        rotate(degrees = -9f + leftEarDeg, pivot = Offset(-9f, -53f)) {
                            drawOval(color = furMain, topLeft = Offset(-16f, -80f), size = Size(13f, 30f))
                            drawOval(color = earPink, topLeft = Offset(-13f, -75f), size = Size(7f, 21f))
                            drawOval(
                                color = ink,
                                topLeft = Offset(-16f, -80f),
                                size = Size(13f, 30f),
                                style = Stroke(width = 2.2f)
                            )
                        }
                        // Right ear (unless flopping forward over eye in Trick 3)
                        if (!earFlopOverEye) {
                            rotate(degrees = 9f + rightEarDeg, pivot = Offset(9f, -53f)) {
                                drawOval(color = furMain, topLeft = Offset(3f, -80f), size = Size(13f, 30f))
                                drawOval(color = earPink, topLeft = Offset(6f, -75f), size = Size(7f, 21f))
                                drawOval(
                                    color = ink,
                                    topLeft = Offset(3f, -80f),
                                    size = Size(13f, 30f),
                                    style = Stroke(width = 2.2f)
                                )
                            }
                        }

                        // Rounded bunny head
                        drawOval(color = furMain, topLeft = Offset(-21f, -59f), size = Size(42f, 33f))
                        drawOval(
                            color = ink,
                            topLeft = Offset(-21f, -59f),
                            size = Size(42f, 33f),
                            style = Stroke(width = 2.3f)
                        )

                        // Rosy cheeks (puffed during TANTRUM)
                        val cheekRadius = if (state.mood == FreeDayCompanionMood.TANTRUM) 5.2f else 3.6f
                        val cheekColor = if (state.mood == FreeDayCompanionMood.TANTRUM ||
                            state.mood == FreeDayCompanionMood.ANNOYED_WARNING
                        ) {
                            warningColor.copy(alpha = 0.42f)
                        } else {
                            earPink.copy(alpha = 0.55f)
                        }
                        drawCircle(color = cheekColor, radius = cheekRadius, center = Offset(-13f, -38f))
                        drawCircle(color = cheekColor, radius = cheekRadius, center = Offset(13f, -38f))

                        // Eyes
                        drawRabbitEye(
                            center = Offset(-8.5f, -43.5f),
                            radius = 3.2f,
                            style = eyeStyle,
                            blinkAmount = state.blinkAmount,
                            ink = ink
                        )
                        drawRabbitEye(
                            center = Offset(8.5f, -43.5f),
                            radius = 3.2f,
                            style = eyeStyle,
                            blinkAmount = state.blinkAmount,
                            ink = ink
                        )

                        // Furrowed brows for ANNOYED_WARNING or TANTRUM
                        if (state.mood == FreeDayCompanionMood.ANNOYED_WARNING ||
                            state.mood == FreeDayCompanionMood.TANTRUM
                        ) {
                            cache.browPath.apply {
                                reset()
                                moveTo(-13f, -49f)
                                lineTo(-5.5f, -46.5f)
                                moveTo(13f, -49f)
                                lineTo(5.5f, -46.5f)
                            }
                            drawPath(
                                cache.browPath,
                                color = ink,
                                style = Stroke(width = 2.2f, cap = StrokeCap.Round)
                            )
                        }

                        // Flopped right ear over right eye (Trick 3)
                        if (earFlopOverEye) {
                            rotate(degrees = 128f, pivot = Offset(11f, -53f)) {
                                drawOval(color = furMain, topLeft = Offset(5f, -80f), size = Size(12.5f, 29f))
                                drawOval(color = earPink, topLeft = Offset(7.8f, -75f), size = Size(6.5f, 20f))
                                drawOval(
                                    color = ink,
                                    topLeft = Offset(5f, -80f),
                                    size = Size(12.5f, 29f),
                                    style = Stroke(width = 2.2f)
                                )
                            }
                        }

                        // Pink triangle nose + whiskers with twitch
                        val nx = noseTwitch
                        cache.nosePath.apply {
                            reset()
                            moveTo(-2.6f + nx, -39.5f)
                            lineTo(2.6f + nx, -39.5f)
                            lineTo(nx, -36.5f)
                            close()
                        }
                        drawPath(cache.nosePath, color = earPink)
                        drawPath(
                            cache.nosePath,
                            color = ink,
                            style = Stroke(width = 1.4f, join = StrokeJoin.Round)
                        )

                        // Whiskers
                        val wTwitch = noseTwitch * 0.6f
                        drawLine(
                            ink.copy(alpha = 0.65f),
                            Offset(-14f, -38.5f + wTwitch),
                            Offset(-23f, -40f + wTwitch),
                            strokeWidth = 1.3f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            ink.copy(alpha = 0.65f),
                            Offset(-14f, -36f - wTwitch),
                            Offset(-22.5f, -35.5f - wTwitch),
                            strokeWidth = 1.3f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            ink.copy(alpha = 0.65f),
                            Offset(14f, -38.5f + wTwitch),
                            Offset(23f, -40f + wTwitch),
                            strokeWidth = 1.3f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            ink.copy(alpha = 0.65f),
                            Offset(14f, -36f - wTwitch),
                            Offset(22.5f, -35.5f - wTwitch),
                            strokeWidth = 1.3f,
                            cap = StrokeCap.Round
                        )

                        // Mouth
                        cache.mouthPath.apply {
                            reset()
                            when {
                                state.mood == FreeDayCompanionMood.TANTRUM -> {
                                    moveTo(-4.5f, -32.5f)
                                    cubicTo(-2f, -35f, 2f, -35f, 4.5f, -32.5f)
                                }
                                state.mood == FreeDayCompanionMood.ANNOYED_WARNING -> {
                                    moveTo(-4f, -33.5f)
                                    lineTo(4f, -33.5f)
                                }
                                carrotHoldMode == 1 -> {
                                    // Happy open nibble mouth
                                    moveTo(-4f, -34.5f)
                                    cubicTo(-2f, -30.5f, 2f, -30.5f, 4f, -34.5f)
                                }
                                else -> {
                                    // Classic bunny 'w' smile
                                    moveTo(-4.5f, -34f)
                                    cubicTo(-2.5f, -31.5f, -0.5f, -31.5f, 0f, -34f)
                                    cubicTo(0.5f, -31.5f, 2.5f, -31.5f, 4.5f, -34f)
                                }
                            }
                        }
                        drawPath(
                            cache.mouthPath,
                            color = ink,
                            style = Stroke(width = 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )

                        // Carrot Prop (resting beside, lifted for crunch nibble, or clutched protectively)
                        when (carrotHoldMode) {
                            1 -> {
                                val nibbleBob = sin(p * PI.toFloat() * 8f) * 2.0f
                                rotate(degrees = -52f + nibbleBob, pivot = Offset(10f, -26f)) {
                                    drawCarrotProp(
                                        cache = cache,
                                        origin = Offset(12f, -34f),
                                        carrotOrange = carrotOrange,
                                        carrotShade = carrotShade,
                                        carrotLeaf = carrotLeaf,
                                        ink = ink
                                    )
                                }
                            }
                            2 -> {
                                rotate(degrees = -16f, pivot = Offset(4f, -20f)) {
                                    drawCarrotProp(
                                        cache = cache,
                                        origin = Offset(6f, -28f),
                                        carrotOrange = carrotOrange,
                                        carrotShade = carrotShade,
                                        carrotLeaf = carrotLeaf,
                                        ink = ink
                                    )
                                }
                            }
                            3 -> {
                                rotate(degrees = carrotFlipSpinDeg, pivot = Offset(12f, -20f + carrotFlipOffsetY)) {
                                    drawCarrotProp(
                                        cache = cache,
                                        origin = Offset(12f, -28f + carrotFlipOffsetY),
                                        carrotOrange = carrotOrange,
                                        carrotShade = carrotShade,
                                        carrotLeaf = carrotLeaf,
                                        ink = ink
                                    )
                                }
                            }
                            4 -> {
                                rotate(degrees = 180f + carrotBalanceTilt, pivot = Offset(0f, -44f)) {
                                    drawCarrotProp(
                                        cache = cache,
                                        origin = Offset(0f, -54f),
                                        carrotOrange = carrotOrange,
                                        carrotShade = carrotShade,
                                        carrotLeaf = carrotLeaf,
                                        ink = ink
                                    )
                                }
                            }
                            else -> {
                                val carrotBob = sin(t * 2.4f) * 4f
                                rotate(degrees = 20f + carrotBob, pivot = Offset(28f, -15f)) {
                                    drawCarrotProp(
                                        cache = cache,
                                        origin = Offset(28f, -26f),
                                        carrotOrange = carrotOrange,
                                        carrotShade = carrotShade,
                                        carrotLeaf = carrotLeaf,
                                        ink = ink
                                    )
                                }
                            }
                        }

                        // Front paws
                        val pawOffsetY = if (carrotHoldMode > 0) -24f else -20f
                        drawOval(color = furMain, topLeft = Offset(-12f, pawOffsetY), size = Size(9.5f, 7f))
                        drawOval(
                            color = ink,
                            topLeft = Offset(-12f, pawOffsetY),
                            size = Size(9.5f, 7f),
                            style = Stroke(width = 1.9f)
                        )
                        drawOval(color = furMain, topLeft = Offset(2.5f, pawOffsetY), size = Size(9.5f, 7f))
                        drawOval(
                            color = ink,
                            topLeft = Offset(2.5f, pawOffsetY),
                            size = Size(9.5f, 7f),
                            style = Stroke(width = 1.9f)
                        )

                        // Trick 5: Tiny ground dust puffs on thump
                        if (dustPuffProgress > 0f && dustPuffProgress < 1f) {
                            val puffAlpha = sin(dustPuffProgress * PI.toFloat()) * 0.45f
                            drawCircle(
                                color = furShade.copy(alpha = puffAlpha),
                                radius = 3.5f + dustPuffProgress * 3f,
                                center = Offset(18f + dustPuffProgress * 8f, -3f)
                            )
                            drawCircle(
                                color = furShade.copy(alpha = puffAlpha * 0.8f),
                                radius = 2.6f + dustPuffProgress * 2.5f,
                                center = Offset(23f + dustPuffProgress * 10f, -6f)
                            )
                        }

                        // Trick 1: Flying orange carrot crumb motes
                        if (carrotHoldMode == 1 && p in 0.15f..0.95f) {
                            val crumbT = (p - 0.15f) / 0.80f
                            for (i in cache.crumbSlots.indices) {
                                val slot = cache.crumbSlots[i]
                                val localT = ((crumbT * 1.4f) - (i % 3) * 0.14f).coerceIn(0f, 1f)
                                if (localT > 0f && localT < 1f) {
                                    val dist = localT * 26f * slot.speed
                                    val cx = 2f + cos(slot.angle) * dist
                                    val cy = -33f + sin(slot.angle) * dist + localT * localT * 14f
                                    drawCircle(
                                        color = carrotOrange.copy(alpha = (1f - localT).coerceIn(0f, 1f)),
                                        radius = slot.radius * (1f - localT * 0.4f),
                                        center = Offset(cx, cy)
                                    )
                                }
                            }
                        }

                        // ANNOYED_WARNING: "!" particle above head
                        if (state.mood == FreeDayCompanionMood.ANNOYED_WARNING) {
                            val pop = sin(t * 8f) * 2.5f
                            cache.exclamationPath.apply {
                                reset()
                                moveTo(24f, -74f + pop)
                                lineTo(24f, -63f + pop)
                            }
                            drawPath(
                                cache.exclamationPath,
                                color = warningColor,
                                style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                            )
                            drawCircle(color = warningColor, radius = 1.8f, center = Offset(24f, -58.5f + pop))
                        }

                        // TANTRUM: frustration squiggle + rising steam puffs
                        if (state.mood == FreeDayCompanionMood.TANTRUM) {
                            val sqBounce = sin(t * 14f) * 1.6f
                            cache.squigglePath.apply {
                                reset()
                                moveTo(-26f, -66f + sqBounce)
                                lineTo(-22f, -71f + sqBounce)
                                lineTo(-18f, -65f + sqBounce)
                                lineTo(-14f, -70f + sqBounce)
                            }
                            drawPath(
                                cache.squigglePath,
                                color = warningColor,
                                style = Stroke(width = 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )

                            for (i in cache.steamSlots.indices) {
                                val slot = cache.steamSlots[i]
                                val cycle = (t * 0.9f + slot.phase) % 1f
                                val sx = slot.xOffset + sin(cycle * 6f) * 3f
                                val sy = -64f - cycle * 24f
                                val steamAlpha = sin(cycle * PI.toFloat()) * 0.55f
                                drawCircle(
                                    color = Color.White.copy(alpha = steamAlpha),
                                    radius = slot.radius * (0.7f + cycle * 0.6f),
                                    center = Offset(sx, sy)
                                )
                            }
                        }
                    }
                }
            }
        }
}

private fun DrawScope.drawPeekingRabbit(
    centerX: Float,
    groundY: Float,
    canvasWidth: Float,
    baseScale: Float,
    state: FreeDayCompanionFrameState,
    cache: RabbitRenderCache,
    furMain: Color,
    furShade: Color,
    earPink: Color,
    ink: Color
) {
    // Anchor at left or right edge based on exitDirection
    val fromRight = state.exitDirection >= 0f
    val dirSign = if (fromRight) -1f else 1f
    val peekAnchorX = if (fromRight) {
        canvasWidth - (1f - abs(state.offsetXFraction).coerceIn(0.65f, 1.15f)) * canvasWidth * 0.36f
    } else {
        (1f - abs(state.offsetXFraction).coerceIn(0.65f, 1.15f)) * canvasWidth * 0.36f
    }
    val peekCenterY = groundY - 38f * baseScale
    val earSway = sin(state.idleTimeSec * 2.2f) * 4f

    translate(left = peekAnchorX, top = peekCenterY) {
        scale(scaleX = baseScale * dirSign, scaleY = baseScale, pivot = Offset.Zero) {
            // ONE long ear peeking out
            rotate(degrees = 14f + earSway, pivot = Offset(6f, -14f)) {
                drawOval(color = furMain, topLeft = Offset(0f, -44f), size = Size(13f, 32f))
                drawOval(color = earPink, topLeft = Offset(3f, -39f), size = Size(7f, 22f))
                drawOval(
                    color = ink,
                    topLeft = Offset(0f, -44f),
                    size = Size(13f, 32f),
                    style = Stroke(width = 2.2f)
                )
            }

            // Half-head peeking inward
            drawOval(color = furMain, topLeft = Offset(-16f, -18f), size = Size(34f, 32f))
            drawOval(color = furShade, topLeft = Offset(-12f, -2f), size = Size(20f, 13f))
            drawOval(
                color = ink,
                topLeft = Offset(-16f, -18f),
                size = Size(34f, 32f),
                style = Stroke(width = 2.3f)
            )

            // ONE suspicious blinking eye
            drawRabbitEye(
                center = Offset(7f, -3f),
                radius = 3.4f,
                style = RabbitEyeStyle.ONE_EYE_PEEK,
                blinkAmount = state.blinkAmount,
                ink = ink
            )

            // Suspicious flat brow
            drawLine(
                color = ink,
                start = Offset(2.5f, -8.5f),
                end = Offset(12f, -7.2f),
                strokeWidth = 2.0f,
                cap = StrokeCap.Round
            )

            // Paw gripping edge
            drawOval(color = furMain, topLeft = Offset(-6f, 8f), size = Size(11f, 8f))
            drawOval(
                color = ink,
                topLeft = Offset(-6f, 8f),
                size = Size(11f, 8f),
                style = Stroke(width = 1.9f)
            )
        }
    }
    // Keep unused parameter warning clean if needed
    if (centerX.isNaN()) {
        cache.nosePath.reset()
    }
}

private fun DrawScope.drawRabbitEye(
    center: Offset,
    radius: Float,
    style: RabbitEyeStyle,
    blinkAmount: Float,
    ink: Color
) {
    if (blinkAmount > 0.65f) {
        drawLine(
            color = ink,
            start = Offset(center.x - radius, center.y),
            end = Offset(center.x + radius, center.y),
            strokeWidth = 2.1f,
            cap = StrokeCap.Round
        )
        return
    }

    when (style) {
        RabbitEyeStyle.HAPPY_CARET -> {
            drawLine(
                color = ink,
                start = Offset(center.x - radius, center.y + 1f),
                end = Offset(center.x, center.y - radius * 0.85f),
                strokeWidth = 2.2f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = ink,
                start = Offset(center.x, center.y - radius * 0.85f),
                end = Offset(center.x + radius, center.y + 1f),
                strokeWidth = 2.2f,
                cap = StrokeCap.Round
            )
        }
        RabbitEyeStyle.GRUMPY_X -> {
            val r = radius * 0.88f
            drawLine(
                color = ink,
                start = Offset(center.x - r, center.y - r),
                end = Offset(center.x + r, center.y + r),
                strokeWidth = 2.2f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = ink,
                start = Offset(center.x + r, center.y - r),
                end = Offset(center.x - r, center.y + r),
                strokeWidth = 2.2f,
                cap = StrokeCap.Round
            )
        }
        RabbitEyeStyle.ONE_EYE_PEEK -> {
            // Half-lidded suspicious eye
            drawOval(
                color = ink,
                topLeft = Offset(center.x - radius, center.y - radius * 0.55f),
                size = Size(radius * 2f, radius * 1.1f)
            )
            drawCircle(
                color = Color.White,
                radius = radius * 0.34f,
                center = Offset(center.x - 0.8f, center.y - 0.4f)
            )
        }
        RabbitEyeStyle.NEUTRAL -> {
            drawCircle(color = ink, radius = radius, center = center)
            drawCircle(
                color = Color.White,
                radius = radius * 0.36f,
                center = Offset(center.x - radius * 0.3f, center.y - radius * 0.3f)
            )
        }
    }
}

private fun DrawScope.drawCarrotProp(
    cache: RabbitRenderCache,
    origin: Offset,
    carrotOrange: Color,
    carrotShade: Color,
    carrotLeaf: Color,
    ink: Color
) {
    val ox = origin.x
    val oy = origin.y

    // Leafy green crown
    cache.carrotLeavesPath.apply {
        reset()
        moveTo(ox, oy)
        cubicTo(ox - 4f, oy - 7f, ox - 6f, oy - 6f, ox - 2.5f, oy + 0.5f)
        moveTo(ox, oy)
        cubicTo(ox, oy - 8.5f, ox + 3f, oy - 8.5f, ox + 1.5f, oy + 0.2f)
        moveTo(ox + 0.8f, oy + 0.5f)
        cubicTo(ox + 5.5f, oy - 5.5f, ox + 7.5f, oy - 3.5f, ox + 2.5f, oy + 1.5f)
    }
    drawPath(
        cache.carrotLeavesPath,
        color = carrotLeaf,
        style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Tapered carrot body
    cache.carrotBodyPath.apply {
        reset()
        moveTo(ox - 4.8f, oy + 1.5f)
        cubicTo(ox - 4.5f, oy - 0.5f, ox + 4.5f, oy - 0.5f, ox + 4.8f, oy + 1.5f)
        lineTo(ox + 1.2f, oy + 21.5f)
        cubicTo(ox + 0.6f, oy + 23.3f, ox - 0.6f, oy + 23.3f, ox - 1.2f, oy + 21.5f)
        close()
    }
    drawPath(cache.carrotBodyPath, color = carrotOrange)
    drawLine(
        color = carrotShade.copy(alpha = 0.55f),
        start = Offset(ox + 1.5f, oy + 3f),
        end = Offset(ox + 0.4f, oy + 19f),
        strokeWidth = 2.0f,
        cap = StrokeCap.Round
    )
    drawPath(
        cache.carrotBodyPath,
        color = ink,
        style = Stroke(width = 2.0f, join = StrokeJoin.Round)
    )
    drawLine(
        ink.copy(alpha = 0.55f),
        Offset(ox - 2.5f, oy + 6f),
        Offset(ox + 1.2f, oy + 6f),
        strokeWidth = 1.4f,
        cap = StrokeCap.Round
    )
    drawLine(
        ink.copy(alpha = 0.55f),
        Offset(ox - 0.8f, oy + 11.5f),
        Offset(ox + 2.4f, oy + 11.5f),
        strokeWidth = 1.4f,
        cap = StrokeCap.Round
    )
}
