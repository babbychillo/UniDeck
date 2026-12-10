package com.unideck.app.ui.companions.freeday

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

val PENGUIN_STORY_BEATS = listOf(
    "Scarf wrapped, fish secured, and nowhere to rush today.",
    "Today's forecast: 0% chance of surprise pop quizzes.",
    "Waddled straight past the morning alarm—today is yours.",
    "Fish-toss practice first, productive hobbies maybe later.",
    "Cozy mode locked in. Stay chill!"
)

val PENGUIN_WARNING_CAPTION = "Hey, personal space!"
val PENGUIN_TANTRUM_CAPTION = "Brrr! Back off the flippers!"
val PENGUIN_PEEK_CAPTION = "Still watching you..."

private const val FROST_MOTE_COUNT = 16
private const val EFFECT_PARTICLE_COUNT = 12
private const val TWO_PI = (2.0 * PI).toFloat()

private class PenguinCanvasCache {
    // Character geometry paths
    val bodyPath = Path()
    val bellyPath = Path()
    val leftFlipperPath = Path()
    val rightFlipperPath = Path()
    val leftFootPath = Path()
    val rightFootPath = Path()
    val scarfTailBackPath = Path()
    val scarfTailFrontPath = Path()
    val beakPath = Path()
    val fishBodyPath = Path()
    val fishTailPath = Path()
    val eyePath = Path()
    val peekFlipperPath = Path()

    // Backdrop & FX paths
    val auroraUpperPath = Path()
    val auroraLowerPath = Path()
    val snowSlopePath = Path()
    val squigglePath = Path()
    val sparklePath = Path()

    // Fixed-size pre-allocated frost mote parameters (xNorm, yNorm, radius, speed, phase)
    val frostX = FloatArray(FROST_MOTE_COUNT) { i -> ((i * 37 + 13) % 100) / 100f }
    val frostY = FloatArray(FROST_MOTE_COUNT) { i -> ((i * 53 + 7) % 82) / 100f }
    val frostRadius = FloatArray(FROST_MOTE_COUNT) { i -> 1.4f + (i % 3) * 0.85f }
    val frostSpeed = FloatArray(FROST_MOTE_COUNT) { i -> 0.35f + (i % 4) * 0.18f }
    val frostPhase = FloatArray(FROST_MOTE_COUNT) { i -> i * 0.72f }

    // Fixed-size pre-allocated burst/spray/steam particle angles & speeds
    val fxAngle = FloatArray(EFFECT_PARTICLE_COUNT) { i -> (i.toFloat() / EFFECT_PARTICLE_COUNT) * TWO_PI }
    val fxSpeed = FloatArray(EFFECT_PARTICLE_COUNT) { i -> 0.65f + (i % 3) * 0.28f }
    val fxSize = FloatArray(EFFECT_PARTICLE_COUNT) { i -> 2.2f + (i % 3) * 1.1f }
}

private enum class PenguinEyeMode {
    NEUTRAL,
    HAPPY,
    GRUMPY,
    PEEK
}

private data class PenguinColors(
    val coat: Color,
    val coatHighlight: Color,
    val belly: Color,
    val beak: Color,
    val blush: Color,
    val ink: Color,
    val scarfMain: Color,
    val scarfStripe: Color,
    val fishBody: Color,
    val fishFin: Color,
    val auroraCyan: Color,
    val auroraViolet: Color,
    val snowTop: Color,
    val snowBottom: Color,
    val frostMote: Color,
    val warningColor: Color,
    val shadowColor: Color
)

/**
 * Ring-free, zero-allocation Free Day stage canvas for the Penguin companion.
 * Renders a feathered Polar Aurora & Snow Drift scenic backdrop in an offscreen
 * radial-vignette layer and an articulated 12-principles Penguin with scarf & blue fish.
 */
@Composable
fun PenguinFreeDayCompanionCanvas(
    state: FreeDayCompanionFrameState,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f

    val colors = remember(cs.primary, cs.secondary, cs.tertiary, cs.error, isDark) {
        PenguinColors(
            coat = Color(0xFF2B3648),
            coatHighlight = Color(0xFF3E4E68),
            belly = Color(0xFFFDFEFE),
            beak = Color(0xFFFF9F1C),
            blush = Color(0xFFFF8FA3),
            ink = Color(0xFF151C26),
            scarfMain = lerp(Color(0xFFE63946), cs.primary, 0.22f),
            scarfStripe = Color(0xFFFFE066),
            fishBody = lerp(Color(0xFF4CC9F0), cs.secondary, 0.22f),
            fishFin = Color(0xFF90E0EF),
            auroraCyan = Color(0xFF4CC9F0),
            auroraViolet = Color(0xFF9D4EDD),
            snowTop = if (isDark) Color(0xFF283A4E) else Color(0xFFEAF6FF),
            snowBottom = if (isDark) Color(0xFF16212E) else Color(0xFFCDE7F8),
            frostMote = if (isDark) Color(0xFFD6F4FF) else Color(0xFFFFFFFF),
            warningColor = cs.error,
            shadowColor = if (isDark) Color(0xFF070B10) else Color(0xFF1A2838)
        )
    }

    val cache = remember { PenguinCanvasCache() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .semantics {
                contentDescription = "Penguin companion"
                role = Role.Button
            }
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onTap() })
            }
    ) {
        // Layer 1: Polar Aurora & Snow Drift scenic backdrop in an offscreen layer,
        // feathered smoothly to 0f alpha at edges via BlendMode.DstIn.
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val minDim = min(w, h)
                    val vignetteBrush = Brush.radialGradient(
                        0.0f to Color.White,
                        0.46f to Color.White.copy(alpha = 0.88f),
                        0.78f to Color.White.copy(alpha = 0.28f),
                        1.0f to Color.Transparent,
                        center = Offset(w * 0.5f, h * 0.5f),
                        radius = minDim * 0.58f
                    )
                    val auroraGlowStroke = Stroke(
                        width = minDim * 0.14f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                    val auroraCoreStroke = Stroke(
                        width = minDim * 0.045f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                    val auroraBrush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            colors.auroraCyan.copy(alpha = 0.55f),
                            colors.auroraViolet.copy(alpha = 0.62f),
                            colors.auroraCyan.copy(alpha = 0.45f),
                            Color.Transparent
                        ),
                        startX = 0f,
                        endX = w
                    )
                    val snowBrush = Brush.verticalGradient(
                        colors = listOf(
                            colors.snowTop.copy(alpha = 0.58f),
                            colors.snowBottom.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        startY = h * 0.68f,
                        endY = h
                    )

                    onDrawBehind {
                        val fgOffsetX = state.offsetXFraction * (w * 0.42f)
                        val parallaxX = -fgOffsetX * 0.25f
                        val ambient = state.ambientAlpha.coerceIn(0.2f, 1.0f)

                        drawPolarAuroraBackdrop(
                            cache = cache,
                            colors = colors,
                            timeSec = state.idleTimeSec,
                            parallaxX = parallaxX,
                            ambientAlpha = ambient,
                            auroraBrush = auroraBrush,
                            auroraGlowStroke = auroraGlowStroke,
                            auroraCoreStroke = auroraCoreStroke,
                            snowBrush = snowBrush
                        )

                        // Feather entire backdrop smoothly to 0f alpha at edges (zero hard box/circle)
                        scale(scaleX = if (minDim > 0f) w / minDim else 1f, scaleY = 1f, pivot = center) {
                            drawCircle(
                                brush = vignetteBrush,
                                radius = minDim * 0.58f,
                                center = center,
                                blendMode = BlendMode.DstIn
                            )
                        }
                    }
                }
        )

        // Layer 2: Soft diffused ground shadow + articulated Penguin, Scarf & Blue Fish
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val unit = min(w, h) / 110f
                    val shadowBrush = Brush.radialGradient(
                        colors = listOf(
                            colors.shadowColor.copy(alpha = 0.26f),
                            colors.shadowColor.copy(alpha = 0.09f),
                            Color.Transparent
                        ),
                        center = Offset.Zero,
                        radius = 34f * unit
                    )

                    onDrawBehind {
                        drawPenguinForeground(
                            cache = cache,
                            colors = colors,
                            state = state,
                            unit = unit,
                            shadowBrush = shadowBrush
                        )
                    }
                }
        )
    }
}

private fun DrawScope.drawPolarAuroraBackdrop(
    cache: PenguinCanvasCache,
    colors: PenguinColors,
    timeSec: Float,
    parallaxX: Float,
    ambientAlpha: Float,
    auroraBrush: Brush,
    auroraGlowStroke: Stroke,
    auroraCoreStroke: Stroke,
    snowBrush: Brush
) {
    val w = size.width
    val h = size.height
    if (w <= 1f || h <= 1f) return

    // Undulating dual-harmonic aurora ribbon
    val phase = timeSec * 0.85f
    val upperPath = cache.auroraUpperPath
    val lowerPath = cache.auroraLowerPath
    upperPath.reset()
    lowerPath.reset()

    val steps = 14
    val startX = -w * 0.08f + parallaxX * 0.8f
    val spanW = w * 1.16f
    for (i in 0..steps) {
        val f = i.toFloat() / steps
        val x = startX + spanW * f
        val harmonic1 = sin(f * TWO_PI * 1.15f + phase) * (h * 0.085f)
        val harmonic2 = sin(f * TWO_PI * 2.3f - phase * 0.7f) * (h * 0.035f)
        val y1 = h * 0.29f + harmonic1 + harmonic2
        val y2 = h * 0.37f + harmonic1 * 0.8f - harmonic2 * 0.9f
        if (i == 0) {
            upperPath.moveTo(x, y1)
            lowerPath.moveTo(x, y2)
        } else {
            upperPath.lineTo(x, y1)
            lowerPath.lineTo(x, y2)
        }
    }

    drawPath(
        path = upperPath,
        brush = auroraBrush,
        alpha = 0.42f * ambientAlpha,
        style = auroraGlowStroke
    )
    drawPath(
        path = upperPath,
        brush = auroraBrush,
        alpha = 0.72f * ambientAlpha,
        style = auroraCoreStroke
    )
    drawPath(
        path = lowerPath,
        brush = auroraBrush,
        alpha = 0.30f * ambientAlpha,
        style = auroraCoreStroke
    )

    // Subtle snow slope at bottom
    val slopePath = cache.snowSlopePath
    slopePath.reset()
    val slopeShift = parallaxX * 0.5f
    slopePath.moveTo(-w * 0.1f, h)
    slopePath.lineTo(-w * 0.1f, h * 0.77f)
    slopePath.cubicTo(
        w * 0.25f + slopeShift, h * 0.70f,
        w * 0.68f + slopeShift, h * 0.82f,
        w * 1.1f, h * 0.74f
    )
    slopePath.lineTo(w * 1.1f, h)
    slopePath.close()
    drawPath(slopePath, brush = snowBrush)

    // Crisp parallax frost motes
    for (i in 0 until FROST_MOTE_COUNT) {
        val drift = (timeSec * cache.frostSpeed[i] * 0.025f) % 1f
        val mx = ((cache.frostX[i] + drift) % 1f) * w + parallaxX * (0.4f + (i % 3) * 0.2f)
        val bob = sin(timeSec * 1.4f + cache.frostPhase[i]) * (h * 0.02f)
        val my = cache.frostY[i] * h + bob
        val twinkle = 0.45f + 0.55f * sin(timeSec * 2.1f + cache.frostPhase[i])
        val alpha = (0.28f + 0.44f * twinkle) * ambientAlpha
        drawCircle(
            color = colors.frostMote.copy(alpha = alpha.coerceIn(0f, 1f)),
            radius = cache.frostRadius[i],
            center = Offset(mx, my)
        )
    }
}

private fun DrawScope.drawPenguinForeground(
    cache: PenguinCanvasCache,
    colors: PenguinColors,
    state: FreeDayCompanionFrameState,
    unit: Float,
    shadowBrush: Brush
) {
    val w = size.width
    val h = size.height
    if (w <= 1f || h <= 1f) return

    val t = state.idleTimeSec
    val mood = state.mood

    // Handle OFF_SCREEN / PEEKING edge peek pose
    if (mood == FreeDayCompanionMood.PEEKING) {
        drawPenguinEdgePeek(cache, colors, state, unit)
        return
    }

    val baseCenterX = w * 0.5f + state.offsetXFraction * (w * 0.42f)
    val groundY = h * 0.81f

    // Determine kinematics from mood / trick / calm idle
    var bodyXOffset = 0f
    var bodyYOffset = 0f
    var bodyRotDeg = 0f
    var stretch = 0f
    var leftFlapDeg = 0f
    var rightFlapDeg = 0f
    var leftFootLift = 0f
    var rightFootLift = 0f
    var scarfLagDeg = sin(t * 2.4f - 0.6f) * (if (state.isCalmIdle) 4f else 2.5f)
    var eyeMode = PenguinEyeMode.NEUTRAL
    var beakOpen = 0f
    var blushBoost = 0f
    var fishGrabbed = false
    var fishXOffset = 0f
    var fishYOffset = 0f
    var fishRotDeg = -12f + sin(t * 2.2f) * 4f
    var showExclamation = false
    var showTantrumFx = false
    var turnAwayScaleX = 1f

    when (mood) {
        FreeDayCompanionMood.IDLE, FreeDayCompanionMood.OFF_SCREEN -> {
            if (mood == FreeDayCompanionMood.OFF_SCREEN) {
                // Toboggan belly-slide off-screen snatching fish
                val dir = if (state.exitDirection >= 0f) 1f else -1f
                bodyRotDeg = dir * 78f
                bodyYOffset = 10f * unit
                stretch = 0.08f
                fishGrabbed = true
                eyeMode = PenguinEyeMode.GRUMPY
            } else if (state.isCalmIdle) {
                // Gentle rock with soft scarf shiver
                bodyRotDeg = sin(t * 1.4f) * 2.6f
                stretch = sin(t * 2.0f) * 0.025f
                scarfLagDeg = sin(t * 1.4f - 0.8f) * 5.5f + sin(t * 9.5f) * 1.3f
                leftFlapDeg = sin(t * 1.4f) * 3f
                rightFlapDeg = -sin(t * 1.4f) * 3f
            } else {
                // Standard alert idle breathing
                bodyRotDeg = sin(t * 2.0f) * 1.8f
                stretch = sin(t * 2.8f) * 0.022f
                leftFlapDeg = sin(t * 2.6f) * 4f
                rightFlapDeg = -sin(t * 2.6f) * 4f
            }
        }

        FreeDayCompanionMood.TRICK -> {
            val p = state.trickProgress.coerceIn(0f, 1f)
            when (state.activeTrickIndex % 4) {
                0 -> {
                    // Trick 0: Cheerful rhythmic flipper-flap waddle (+-10 deg rock) + phase-delayed scarf wave
                    val waddleWave = sin(p * TWO_PI * 3f)
                    bodyRotDeg = waddleWave * 10f
                    bodyYOffset = -abs(waddleWave) * 3.5f * unit
                    stretch = abs(waddleWave) * 0.05f
                    leftFlapDeg = -14f + sin(p * TWO_PI * 6f) * 24f
                    rightFlapDeg = 14f - sin(p * TWO_PI * 6f) * 24f
                    leftFootLift = maxOf(0f, waddleWave) * 4.5f * unit
                    rightFootLift = maxOf(0f, -waddleWave) * 4.5f * unit
                    scarfLagDeg = sin(p * TWO_PI * 3f - 0.85f) * 18f
                    eyeMode = PenguinEyeMode.HAPPY
                    beakOpen = 0.35f
                }

                1 -> {
                    // Trick 1: Tosses blue fish upward and boops/catches it back on beak
                    eyeMode = PenguinEyeMode.HAPPY
                    if (p < 0.14f) {
                        // Anticipation crouch
                        val cp = p / 0.14f
                        stretch = -0.15f * sin(cp * PI).toFloat()
                        rightFlapDeg = 22f * cp
                    } else if (p < 0.72f) {
                        val ap = (p - 0.14f) / 0.58f
                        val arc = 4f * ap * (1f - ap)
                        fishXOffset = -29f * unit * sin(ap * PI * 0.5f).toFloat()
                        fishYOffset = -arc * 44f * unit - (if (ap > 0.65f) 16f * unit else 0f)
                        fishRotDeg = ap * 360f
                        // Penguin tracks fish & stretches up to boop-catch on beak
                        if (ap > 0.6f) {
                            stretch = 0.14f * ((ap - 0.6f) / 0.4f)
                            beakOpen = 0.6f
                        }
                        rightFlapDeg = 35f * (1f - ap)
                        leftFlapDeg = -16f * arc
                    } else {
                        // Boop settle & happy bounce
                        val sp = (p - 0.72f) / 0.28f
                        val bounce = sin(sp * PI).toFloat()
                        stretch = -0.10f * bounce
                        fishXOffset = -29f * unit * (1f - sp)
                        fishYOffset = -16f * unit * (1f - sp)
                        fishRotDeg = -12f * sp
                        beakOpen = 0.4f * (1f - sp)
                        leftFlapDeg = -18f * bounce
                        rightFlapDeg = 18f * bounce
                    }
                    scarfLagDeg = -stretch * 45f
                }

                2 -> {
                    // Trick 2: Dramatic scarf-whirl spin kicking up aurora sparkles & snowflake motes
                    val spin = sin(p * PI).toFloat()
                    // Simulated 3D spin via horizontal scale cosine
                    turnAwayScaleX = cos(p * TWO_PI * 2f)
                    if (abs(turnAwayScaleX) < 0.18f) {
                        turnAwayScaleX = if (turnAwayScaleX >= 0f) 0.18f else -0.18f
                    }
                    bodyYOffset = -spin * 7f * unit
                    stretch = spin * 0.09f
                    scarfLagDeg = sin(p * TWO_PI * 4f) * 38f
                    leftFlapDeg = -28f * spin
                    rightFlapDeg = 28f * spin
                    eyeMode = PenguinEyeMode.HAPPY
                }

                else -> {
                    // Trick 3: ~90ms anticipation crouch into fast toboggan belly-slide + snow spray + springy return
                    if (p < 0.14f) {
                        // Anticipation crouch (~90ms)
                        val cp = p / 0.14f
                        stretch = -0.18f * cp
                        bodyRotDeg = 12f * cp
                        leftFlapDeg = 18f * cp
                        rightFlapDeg = -18f * cp
                        scarfLagDeg = -12f * cp
                    } else if (p < 0.68f) {
                        // Fast toboggan belly-slide across snow slope
                        val sp = (p - 0.14f) / 0.54f
                        val slideCurve = sin(sp * PI).toFloat()
                        bodyXOffset = slideCurve * (w * 0.22f)
                        bodyYOffset = 11f * unit
                        bodyRotDeg = 82f * (1f - 0.15f * (1f - slideCurve))
                        stretch = 0.12f * slideCurve
                        scarfLagDeg = -34f * slideCurve
                        leftFlapDeg = -32f
                        rightFlapDeg = 22f
                        eyeMode = PenguinEyeMode.HAPPY
                        beakOpen = 0.45f
                    } else {
                        // Springy slide back to center and pop upright
                        val rp = (p - 0.68f) / 0.32f
                        val easeBack = 1f - rp
                        val pop = sin(rp * PI * 1.5f).toFloat()
                        bodyRotDeg = 82f * easeBack * easeBack - pop * 8f
                        bodyYOffset = 11f * unit * easeBack
                        stretch = 0.12f * pop
                        scarfLagDeg = 24f * easeBack
                        eyeMode = PenguinEyeMode.HAPPY
                    }
                }
            }
        }

        FreeDayCompanionMood.ANNOYED_WARNING -> {
            // Furrowed brows, micro-jitter, "!" particle, protective fish grab
            bodyXOffset = sin(t * 46f) * 1.8f * unit
            bodyRotDeg = sin(t * 28f) * 2.4f
            eyeMode = PenguinEyeMode.GRUMPY
            fishGrabbed = true
            rightFlapDeg = -28f
            leftFlapDeg = 10f
            showExclamation = true
            scarfLagDeg = sin(t * 22f) * 4f
        }

        FreeDayCompanionMood.TANTRUM -> {
            // Puffed cheeks, frustration squiggle, steam puffs, rapid flipper stomp, ~25 deg turn away
            val stomp = sin(t * 24f)
            bodyXOffset = sin(t * 52f) * 2.2f * unit
            bodyRotDeg = -25f * 0.32f + stomp * 4f
            turnAwayScaleX = 0.88f
            stretch = -0.05f + abs(stomp) * 0.06f
            leftFlapDeg = -22f + stomp * 26f
            rightFlapDeg = 22f - stomp * 26f
            leftFootLift = maxOf(0f, stomp) * 5f * unit
            rightFootLift = maxOf(0f, -stomp) * 5f * unit
            eyeMode = PenguinEyeMode.GRUMPY
            blushBoost = 1f
            beakOpen = 0.55f
            fishGrabbed = true
            showTantrumFx = true
            scarfLagDeg = -18f + stomp * 12f
        }
    }

    val pivotX = baseCenterX + bodyXOffset
    val shadowX = pivotX

    // Soft diffused ground shadow ellipse beneath feet/fish (no hard oval border)
    translate(left = shadowX, top = groundY + 4f * unit) {
        scale(scaleX = 1.15f, scaleY = 0.24f, pivot = Offset.Zero) {
            drawCircle(brush = shadowBrush, radius = 34f * unit, center = Offset.Zero)
        }
    }

    // Volume-preserving squash & stretch anchored at groundY
    val scaleY = (1f + stretch).coerceIn(0.75f, 1.32f)
    val scaleX = (1f / (1f + stretch * 0.85f)).coerceIn(0.75f, 1.32f) * turnAwayScaleX

    translate(left = pivotX, top = groundY + bodyYOffset) {
        scale(scaleX = scaleX, scaleY = scaleY, pivot = Offset.Zero) {
            rotate(degrees = bodyRotDeg, pivot = Offset(0f, -6f * unit)) {
                drawArticulatedPenguinBody(
                    cache = cache,
                    colors = colors,
                    unit = unit,
                    leftFlapDeg = leftFlapDeg,
                    rightFlapDeg = rightFlapDeg,
                    leftFootLift = leftFootLift,
                    rightFootLift = rightFootLift,
                    scarfLagDeg = scarfLagDeg,
                    eyeMode = eyeMode,
                    blinkAmount = state.blinkAmount,
                    beakOpen = beakOpen,
                    blushBoost = blushBoost
                )

                // Fish held close to chest when grabbed protectively
                if (fishGrabbed) {
                    drawBlueFish(
                        cache = cache,
                        colors = colors,
                        unit = unit,
                        center = Offset(14f * unit, -19f * unit),
                        rotDeg = 18f
                    )
                }
            }

            // Blue fish resting/tossed beside right flipper when not grabbed
            if (!fishGrabbed) {
                drawBlueFish(
                    cache = cache,
                    colors = colors,
                    unit = unit,
                    center = Offset(29f * unit + fishXOffset, -8f * unit + fishYOffset),
                    rotDeg = fishRotDeg
                )
            }
        }
    }

    // Trick & Frustration particle overlays (fixed-size slots, zero allocations)
    if (mood == FreeDayCompanionMood.TRICK) {
        val trickIdx = state.activeTrickIndex % 4
        val p = state.trickProgress.coerceIn(0f, 1f)
        if (trickIdx == 1 && p in 0.62f..0.95f) {
            // Boop sparkle burst above beak
            val bp = (p - 0.62f) / 0.33f
            drawSparkleBurst(cache, colors.auroraCyan, Offset(pivotX, groundY - 46f * unit), unit, bp)
        } else if (trickIdx == 2) {
            // Whirl aurora sparkles & snowflake motes
            drawSparkleBurst(cache, colors.auroraViolet, Offset(pivotX, groundY - 26f * unit), unit * 1.25f, p)
        } else if (trickIdx == 3 && p in 0.14f..0.68f) {
            // Toboggan snow spray behind penguin
            val sp = (p - 0.14f) / 0.54f
            drawSnowSpray(cache, colors.frostMote, Offset(pivotX - 18f * unit, groundY - 2f * unit), unit, sp)
        }
    }

    if (showExclamation) {
        drawExclamationMark(
            color = colors.warningColor,
            center = Offset(pivotX + 20f * unit, groundY - 62f * unit),
            unit = unit
        )
    }

    if (showTantrumFx) {
        drawTantrumSquiggleAndSteam(
            cache = cache,
            colors = colors,
            headTop = Offset(pivotX, groundY - 60f * unit),
            unit = unit,
            timeSec = t
        )
    }
}

private fun DrawScope.drawPenguinEdgePeek(
    cache: PenguinCanvasCache,
    colors: PenguinColors,
    state: FreeDayCompanionFrameState,
    unit: Float
) {
    val w = size.width
    val h = size.height
    val fromRight = state.exitDirection >= 0f
    val edgeX = if (fromRight) w else 0f
    val dir = if (fromRight) -1f else 1f
    val groundY = h * 0.62f
    val blink = state.blinkAmount.coerceIn(0f, 1f)

    // Half-face peeking in from the edge + ONE flipper tip gripping the bezel + ONE squinting eye
    translate(left = edgeX, top = groundY) {
        scale(scaleX = dir, scaleY = 1f, pivot = Offset.Zero) {
            // Partial head/body silhouette emerging from edge
            val bodyPath = cache.bodyPath
            bodyPath.reset()
            bodyPath.moveTo(-4f * unit, -28f * unit)
            bodyPath.cubicTo(16f * unit, -28f * unit, 24f * unit, -14f * unit, 24f * unit, 4f * unit)
            bodyPath.cubicTo(24f * unit, 20f * unit, 14f * unit, 30f * unit, -4f * unit, 30f * unit)
            bodyPath.close()
            drawPath(bodyPath, color = colors.coat)
            drawPath(bodyPath, color = colors.ink, style = Stroke(width = 2.4f * unit, join = StrokeJoin.Round))

            // White face patch
            val bellyPath = cache.bellyPath
            bellyPath.reset()
            bellyPath.moveTo(-2f * unit, -16f * unit)
            bellyPath.cubicTo(12f * unit, -16f * unit, 18f * unit, -6f * unit, 18f * unit, 8f * unit)
            bellyPath.cubicTo(18f * unit, 20f * unit, 10f * unit, 26f * unit, -2f * unit, 26f * unit)
            bellyPath.close()
            drawPath(bellyPath, color = colors.belly)
            drawPath(bellyPath, color = colors.ink, style = Stroke(width = 1.8f * unit))

            // ONE squinting suspicious eye
            drawSingleEye(
                cache = cache,
                center = Offset(9f * unit, -4f * unit),
                radius = 3.2f * unit,
                ink = colors.ink,
                mode = PenguinEyeMode.PEEK,
                blinkAmount = blink,
                isLeft = false
            )

            // Tip of orange beak peeking
            val beak = cache.beakPath
            beak.reset()
            beak.moveTo(15f * unit, 1f * unit)
            beak.lineTo(22f * unit, 4f * unit)
            beak.lineTo(15f * unit, 7f * unit)
            beak.close()
            drawPath(beak, color = colors.beak)
            drawPath(beak, color = colors.ink, style = Stroke(width = 1.8f * unit, join = StrokeJoin.Round))

            // ONE flipper tip gripping the bezel edge
            val grip = cache.peekFlipperPath
            grip.reset()
            grip.moveTo(-2f * unit, 12f * unit)
            grip.cubicTo(8f * unit, 10f * unit, 11f * unit, 19f * unit, 2f * unit, 22f * unit)
            grip.close()
            drawPath(grip, color = colors.coat)
            drawPath(grip, color = colors.ink, style = Stroke(width = 2.0f * unit, join = StrokeJoin.Round))
        }
    }
}

private fun DrawScope.drawArticulatedPenguinBody(
    cache: PenguinCanvasCache,
    colors: PenguinColors,
    unit: Float,
    leftFlapDeg: Float,
    rightFlapDeg: Float,
    leftFootLift: Float,
    rightFootLift: Float,
    scarfLagDeg: Float,
    eyeMode: PenguinEyeMode,
    blinkAmount: Float,
    beakOpen: Float,
    blushBoost: Float
) {
    // Origin (0,0) is at the ground/feet center; penguin extends upward to ~ -54 * unit.
    val strokeBody = 2.3f * unit
    val strokeDetail = 1.8f * unit

    // Left & right flippers (drawn behind body)
    rotate(degrees = -leftFlapDeg, pivot = Offset(-18f * unit, -24f * unit)) {
        val lf = cache.leftFlipperPath
        lf.reset()
        lf.moveTo(-17f * unit, -29f * unit)
        lf.cubicTo(-26.5f * unit, -23f * unit, -26.5f * unit, -11f * unit, -18f * unit, -8f * unit)
        lf.close()
        drawPath(lf, color = colors.coat)
        drawPath(lf, color = colors.ink, style = Stroke(width = strokeBody, join = StrokeJoin.Round))
    }

    rotate(degrees = rightFlapDeg, pivot = Offset(18f * unit, -24f * unit)) {
        val rf = cache.rightFlipperPath
        rf.reset()
        rf.moveTo(17f * unit, -29f * unit)
        rf.cubicTo(26.5f * unit, -23f * unit, 26.5f * unit, -11f * unit, 18f * unit, -8f * unit)
        rf.close()
        drawPath(rf, color = colors.coat)
        drawPath(rf, color = colors.ink, style = Stroke(width = strokeBody, join = StrokeJoin.Round))
    }

    // Webbed orange feet
    val lFoot = cache.leftFootPath
    lFoot.reset()
    lFoot.moveTo(-11f * unit, -2.5f * unit - leftFootLift)
    lFoot.cubicTo(-15f * unit, -2.5f * unit - leftFootLift, -16.5f * unit, 0.5f * unit - leftFootLift, -12.5f * unit, 2.2f * unit - leftFootLift)
    lFoot.lineTo(-4.5f * unit, 2.2f * unit - leftFootLift)
    lFoot.cubicTo(-2.5f * unit, 0.5f * unit - leftFootLift, -5.5f * unit, -2.5f * unit - leftFootLift, -11f * unit, -2.5f * unit - leftFootLift)
    lFoot.close()
    drawPath(lFoot, color = colors.beak)
    drawPath(lFoot, color = colors.ink, style = Stroke(width = strokeDetail, join = StrokeJoin.Round))

    val rFoot = cache.rightFootPath
    rFoot.reset()
    rFoot.moveTo(11f * unit, -2.5f * unit - rightFootLift)
    rFoot.cubicTo(5.5f * unit, -2.5f * unit - rightFootLift, 2.5f * unit, 0.5f * unit - rightFootLift, 4.5f * unit, 2.2f * unit - rightFootLift)
    rFoot.lineTo(12.5f * unit, 2.2f * unit - rightFootLift)
    rFoot.cubicTo(16.5f * unit, 0.5f * unit - rightFootLift, 15f * unit, -2.5f * unit - rightFootLift, 11f * unit, -2.5f * unit - rightFootLift)
    rFoot.close()
    drawPath(rFoot, color = colors.beak)
    drawPath(rFoot, color = colors.ink, style = Stroke(width = strokeDetail, join = StrokeJoin.Round))

    // Plump penguin silhouette
    val body = cache.bodyPath
    body.reset()
    body.moveTo(-19f * unit, -25f * unit)
    body.cubicTo(-19f * unit, -44f * unit, -11f * unit, -53f * unit, 0f, -53f * unit)
    body.cubicTo(11f * unit, -53f * unit, 19f * unit, -44f * unit, 19f * unit, -25f * unit)
    body.cubicTo(19f * unit, -9f * unit, 12f * unit, -0.5f * unit, 0f, -0.5f * unit)
    body.cubicTo(-12f * unit, -0.5f * unit, -19f * unit, -9f * unit, -19f * unit, -25f * unit)
    body.close()
    drawPath(body, color = colors.coat)
    drawPath(body, color = colors.ink, style = Stroke(width = strokeBody, join = StrokeJoin.Round))

    // White heart-arched face & belly
    val belly = cache.bellyPath
    belly.reset()
    belly.moveTo(-12.5f * unit, -23f * unit)
    belly.cubicTo(-12.5f * unit, -35f * unit, -8.5f * unit, -41f * unit, 0f, -37f * unit)
    belly.cubicTo(8.5f * unit, -41f * unit, 12.5f * unit, -35f * unit, 12.5f * unit, -23f * unit)
    belly.cubicTo(12.5f * unit, -10f * unit, 8f * unit, -3.5f * unit, 0f, -3.5f * unit)
    belly.cubicTo(-8f * unit, -3.5f * unit, -12.5f * unit, -10f * unit, -12.5f * unit, -23f * unit)
    belly.close()
    drawPath(belly, color = colors.belly)
    drawPath(belly, color = colors.ink, style = Stroke(width = strokeDetail))

    // Phase-lagged trailing scarf tails (2-layer tail)
    rotate(degrees = -5f + scarfLagDeg, pivot = Offset(-13f * unit, -21f * unit)) {
        val backTail = cache.scarfTailBackPath
        backTail.reset()
        backTail.moveTo(-14.5f * unit, -22f * unit)
        backTail.lineTo(-21f * unit, -9.5f * unit)
        backTail.lineTo(-14f * unit, -8.5f * unit)
        backTail.lineTo(-9.5f * unit, -21f * unit)
        backTail.close()
        drawPath(backTail, color = colors.scarfMain)
        drawLine(
            color = colors.scarfStripe,
            start = Offset(-17.8f * unit, -15f * unit),
            end = Offset(-11.8f * unit, -14.2f * unit),
            strokeWidth = 2.2f * unit
        )
        drawPath(backTail, color = colors.ink, style = Stroke(width = strokeDetail, join = StrokeJoin.Round))
    }

    // Scarf neck wrap
    drawRoundRect(
        color = colors.scarfMain,
        topLeft = Offset(-16.5f * unit, -24.5f * unit),
        size = Size(33f * unit, 6.2f * unit),
        cornerRadius = CornerRadius(3.1f * unit, 3.1f * unit)
    )
    drawLine(colors.scarfStripe, Offset(-8f * unit, -23.6f * unit), Offset(-8f * unit, -19.2f * unit), strokeWidth = 2.1f * unit)
    drawLine(colors.scarfStripe, Offset(2f * unit, -23.6f * unit), Offset(2f * unit, -19.2f * unit), strokeWidth = 2.1f * unit)
    drawLine(colors.scarfStripe, Offset(10f * unit, -23.6f * unit), Offset(10f * unit, -19.2f * unit), strokeWidth = 2.1f * unit)
    drawRoundRect(
        color = colors.ink,
        topLeft = Offset(-16.5f * unit, -24.5f * unit),
        size = Size(33f * unit, 6.2f * unit),
        cornerRadius = CornerRadius(3.1f * unit, 3.1f * unit),
        style = Stroke(width = strokeDetail)
    )

    // Rosy cheeks (puffed during tantrum)
    val cheekColor = if (blushBoost > 0.5f) colors.warningColor.copy(alpha = 0.72f) else colors.blush.copy(alpha = 0.65f)
    val cheekR = (2.8f + blushBoost * 1.1f) * unit
    drawCircle(color = cheekColor, radius = cheekR, center = Offset(-10f * unit, -28.5f * unit))
    drawCircle(color = cheekColor, radius = cheekR, center = Offset(10f * unit, -28.5f * unit))

    // Eyes & Brows
    drawSingleEye(
        cache = cache,
        center = Offset(-8f * unit, -33.5f * unit),
        radius = 2.7f * unit,
        ink = colors.ink,
        mode = eyeMode,
        blinkAmount = blinkAmount,
        isLeft = true
    )
    drawSingleEye(
        cache = cache,
        center = Offset(8f * unit, -33.5f * unit),
        radius = 2.7f * unit,
        ink = colors.ink,
        mode = eyeMode,
        blinkAmount = blinkAmount,
        isLeft = false
    )

    // Rounded orange beak
    val beak = cache.beakPath
    beak.reset()
    beak.moveTo(-4.5f * unit, -30.5f * unit)
    beak.lineTo(4.5f * unit, -30.5f * unit)
    beak.lineTo(0f, (-24.8f + beakOpen * 2.2f) * unit)
    beak.close()
    drawPath(beak, color = colors.beak)
    drawPath(beak, color = colors.ink, style = Stroke(width = strokeDetail, join = StrokeJoin.Round))
}

private fun DrawScope.drawSingleEye(
    cache: PenguinCanvasCache,
    center: Offset,
    radius: Float,
    ink: Color,
    mode: PenguinEyeMode,
    blinkAmount: Float,
    isLeft: Boolean
) {
    val strokeW = radius * 0.65f
    when (mode) {
        PenguinEyeMode.HAPPY -> {
            // Happy ^ ^ arc
            val p = cache.eyePath
            p.reset()
            p.moveTo(center.x - radius * 1.1f, center.y + radius * 0.2f)
            p.quadraticBezierTo(center.x, center.y - radius * 1.1f, center.x + radius * 1.1f, center.y + radius * 0.2f)
            drawPath(p, color = ink, style = Stroke(width = strokeW, cap = StrokeCap.Round))
        }

        PenguinEyeMode.GRUMPY -> {
            // Grumpy > < chevrons + furrowed brow
            val p = cache.eyePath
            p.reset()
            if (isLeft) {
                p.moveTo(center.x - radius, center.y - radius * 0.7f)
                p.lineTo(center.x + radius * 0.8f, center.y)
                p.lineTo(center.x - radius, center.y + radius * 0.7f)
            } else {
                p.moveTo(center.x + radius, center.y - radius * 0.7f)
                p.lineTo(center.x - radius * 0.8f, center.y)
                p.lineTo(center.x + radius, center.y + radius * 0.7f)
            }
            drawPath(p, color = ink, style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }

        PenguinEyeMode.PEEK -> {
            // Suspicious squinting 1-eye peek
            if (blinkAmount > 0.6f) {
                drawLine(
                    color = ink,
                    start = Offset(center.x - radius, center.y),
                    end = Offset(center.x + radius, center.y),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
            } else {
                drawCircle(color = ink, radius = radius * 0.85f, center = center)
                drawCircle(color = Color.White, radius = radius * 0.32f, center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f))
                // Suspicious flat upper eyelid
                drawLine(
                    color = ink,
                    start = Offset(center.x - radius * 1.2f, center.y - radius * 0.45f),
                    end = Offset(center.x + radius * 1.2f, center.y - radius * 0.75f),
                    strokeWidth = strokeW * 1.1f,
                    cap = StrokeCap.Round
                )
            }
        }

        PenguinEyeMode.NEUTRAL -> {
            if (blinkAmount > 0.55f) {
                drawLine(
                    color = ink,
                    start = Offset(center.x - radius, center.y),
                    end = Offset(center.x + radius, center.y),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
            } else {
                drawCircle(color = ink, radius = radius, center = center)
                drawCircle(
                    color = Color.White,
                    radius = radius * 0.36f,
                    center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f)
                )
            }
        }
    }
}

private fun DrawScope.drawBlueFish(
    cache: PenguinCanvasCache,
    colors: PenguinColors,
    unit: Float,
    center: Offset,
    rotDeg: Float
) {
    rotate(degrees = rotDeg, pivot = center) {
        val tail = cache.fishTailPath
        tail.reset()
        tail.moveTo(center.x + 4f * unit, center.y)
        tail.lineTo(center.x + 9.5f * unit, center.y - 4.2f * unit)
        tail.lineTo(center.x + 8.2f * unit, center.y)
        tail.lineTo(center.x + 9.5f * unit, center.y + 4.2f * unit)
        tail.close()
        drawPath(tail, color = colors.fishFin)
        drawPath(tail, color = colors.ink, style = Stroke(width = 1.6f * unit, join = StrokeJoin.Round))

        val body = cache.fishBodyPath
        body.reset()
        body.addOval(
            Rect(
                left = center.x - 8f * unit,
                top = center.y - 4.8f * unit,
                right = center.x + 5.5f * unit,
                bottom = center.y + 4.8f * unit
            )
        )
        drawPath(body, color = colors.fishBody)
        drawPath(body, color = colors.ink, style = Stroke(width = 1.7f * unit))
        drawCircle(color = colors.ink, radius = 1.15f * unit, center = Offset(center.x - 4.4f * unit, center.y - 0.8f * unit))
        drawCircle(color = Color.White.copy(alpha = 0.72f), radius = 1.0f * unit, center = Offset(center.x - 0.5f * unit, center.y - 2.1f * unit))
    }
}

private fun DrawScope.drawSparkleBurst(
    cache: PenguinCanvasCache,
    color: Color,
    origin: Offset,
    unit: Float,
    progress: Float
) {
    val alpha = (1f - progress).coerceIn(0f, 1f)
    if (alpha <= 0.02f) return
    val dist = progress * 24f * unit
    for (i in 0 until EFFECT_PARTICLE_COUNT) {
        val a = cache.fxAngle[i]
        val r = dist * cache.fxSpeed[i]
        val px = origin.x + cos(a) * r
        val py = origin.y + sin(a) * r
        val s = cache.fxSize[i] * unit * (1f - progress * 0.45f)
        val sp = cache.sparklePath
        sp.reset()
        sp.moveTo(px, py - s)
        sp.lineTo(px + s * 0.4f, py)
        sp.lineTo(px, py + s)
        sp.lineTo(px - s * 0.4f, py)
        sp.close()
        drawPath(sp, color = color.copy(alpha = alpha * 0.85f))
    }
}

private fun DrawScope.drawSnowSpray(
    cache: PenguinCanvasCache,
    color: Color,
    origin: Offset,
    unit: Float,
    progress: Float
) {
    for (i in 0 until 8) {
        val localP = (progress * 1.8f + i * 0.11f) % 1f
        val px = origin.x - localP * 22f * unit * cache.fxSpeed[i]
        val py = origin.y - sin(localP * PI).toFloat() * 12f * unit
        val alpha = (1f - localP).coerceIn(0f, 1f) * 0.8f
        drawCircle(
            color = color.copy(alpha = alpha),
            radius = cache.fxSize[i] * unit * 0.75f,
            center = Offset(px, py)
        )
    }
}

private fun DrawScope.drawExclamationMark(
    color: Color,
    center: Offset,
    unit: Float
) {
    drawLine(
        color = color,
        start = Offset(center.x, center.y - 7f * unit),
        end = Offset(center.x, center.y + 1.5f * unit),
        strokeWidth = 2.8f * unit,
        cap = StrokeCap.Round
    )
    drawCircle(
        color = color,
        radius = 1.6f * unit,
        center = Offset(center.x, center.y + 5.5f * unit)
    )
}

private fun DrawScope.drawTantrumSquiggleAndSteam(
    cache: PenguinCanvasCache,
    colors: PenguinColors,
    headTop: Offset,
    unit: Float,
    timeSec: Float
) {
    // Classic comic frustration squiggle
    val sq = cache.squigglePath
    sq.reset()
    val sx = headTop.x + 16f * unit
    val sy = headTop.y + 4f * unit
    sq.moveTo(sx - 4f * unit, sy)
    sq.lineTo(sx - 1.5f * unit, sy - 4f * unit)
    sq.lineTo(sx + 1.5f * unit, sy + 2f * unit)
    sq.lineTo(sx + 4.5f * unit, sy - 3f * unit)
    drawPath(
        sq,
        color = colors.warningColor,
        style = Stroke(width = 2.0f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Rising steam puffs
    for (i in 0 until 3) {
        val phase = (timeSec * 1.8f + i * 0.33f) % 1f
        val px = headTop.x + (i - 1) * 9f * unit
        val py = headTop.y - 4f * unit - phase * 16f * unit
        val alpha = (1f - phase) * 0.65f
        drawCircle(
            color = colors.frostMote.copy(alpha = alpha),
            radius = (2.4f + phase * 2.0f) * unit,
            center = Offset(px, py)
        )
    }
}
