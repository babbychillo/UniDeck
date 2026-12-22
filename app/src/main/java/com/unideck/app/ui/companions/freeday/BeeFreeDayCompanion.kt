package com.unideck.app.ui.companions.freeday

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

val BEE_STORY_BEATS = listOf(
    "Schedule's empty - clocking in for honey-pot patrol.",
    "Buzzed past every lecture hall. All doors are quiet today.",
    "Pollen levels: high. Stress levels: zero.",
    "Sweetest math of the week: zero classes to miss today.",
    "Hovering on standby. Go grab a real break!"
)

val BEE_WARNING_CAPTION = "Easy - you'll spill the honey!"
val BEE_TANTRUM_CAPTION = "Bzzzt! Too many pokes!"
val BEE_PEEK_CAPTION = "Is it safe to come back?"

private val BeeGold = Color(0xFFFFD43B)
private val BeeShade = Color(0xFFF5B700)
private val BeeWingTint = Color(0xFFE3F7FF)
private val BeeInk = Color(0xFF231F20)
private val BeeBlush = Color(0xFFFF85A1)
private val BeePotAmber = Color(0xFFD97736)
private val BeePotShade = Color(0xFFB85B22)
private val BeeHoneyGold = Color(0xFFFFB703)
private val BeeHoneyGlow = Color(0xFFFFE066)
private val BeeShadowColor = Color(0xFF2B1D0E)
private val BeeTantrumRed = Color(0xFFE63946)

private enum class BeeEyeMode {
    NEUTRAL,
    HAPPY,
    GRUMPY,
    DROWSY,
    PEEK_ONE_EYE
}

private enum class BeeMouthMode {
    SMILE,
    OPEN_HAPPY,
    GRUMPY,
    PUFFED,
    DROWSY
}

private class BeeDrawCache {
    val bodyClipPath = Path()
    val stingerPath = Path()
    val leftAntennaPath = Path()
    val rightAntennaPath = Path()
    val honeyDripPath = Path()
    val mouthPath = Path()
    val leftBrowPath = Path()
    val rightBrowPath = Path()
    val squigglePath = Path()
    val starPath = Path()
    val wingArcPath = Path()

    var cachedSize: Size = Size.Zero
    var shadowBrush: Brush? = null

    fun ensureBrushes(size: Size) {
        if (size == cachedSize && shadowBrush != null) return
        cachedSize = size
        shadowBrush = Brush.radialGradient(
            colors = listOf(
                BeeShadowColor.copy(alpha = 0.20f),
                BeeShadowColor.copy(alpha = 0.06f),
                Color.Transparent
            ),
            center = Offset.Zero,
            radius = 1f
        )
    }
}

@Composable
fun BeeFreeDayCompanionCanvas(
    state: FreeDayCompanionFrameState,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cache = remember { BeeDrawCache() }

    // Direct transparent Canvas: companion + subtle contact shadow + Honey Pot prop only
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .semantics {
                role = Role.Button
                contentDescription = "Bee free day companion"
            }
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onTap() })
            }
    ) {
        cache.ensureBrushes(size)
        drawBeeStageForeground(state = state, cache = cache)
    }
}

private fun DrawScope.drawBeeStageForeground(
    state: FreeDayCompanionFrameState,
    cache: BeeDrawCache
) {
    val w = size.width
    val h = size.height
    val u = (76.dp.toPx() / 62f).coerceAtLeast(0.5f)
    val stageCenterX = w * 0.5f + state.offsetXFraction * (w * 0.5f)
    val groundY = h * 0.85f

    if (state.mood == FreeDayCompanionMood.PEEKING) {
        drawPeekingBee(
            state = state,
            cache = cache,
            stageCenterX = stageCenterX,
            centerY = h * 0.52f,
            u = u
        )
        return
    }

    val t = state.idleTimeSec
    val tp = state.trickProgress.coerceIn(0f, 1f)

    // Base honey pot anchor with clean separation from Bee body/wings
    var potX = stageCenterX + 24f * u
    var potY = groundY - 11f * u
    var potTilt = sin(t * 1.4f) * 1.2f

    // Base bee anchor hovering above/left of honey pot
    var beeX = stageCenterX - 16f * u
    var beeY = h * 0.44f
    var beeTilt = sin(t * 1.6f) * 2.2f
    var stretch = sin(t * 1.9f) * 0.02f
    var wingSpeedMult = 1f
    var wingFlare = 0f
    var facingSign = 1f // 1f = facing front-left (default), -1f = turned away
    var eyeMode = BeeEyeMode.NEUTRAL
    var mouthMode = BeeMouthMode.SMILE
    var cheekPuff = 0f
    var antennaLagOffset = sin(t * 2.0f - 0.5f) * 1.8f * u

    var honeyStrandPull = 0f

    when (state.mood) {
        FreeDayCompanionMood.IDLE -> {
            // Calm idle: smooth subtle figure-8 hover (+-3.dp) with fluttering translucent wings
            val amp = 3.dp.toPx()
            beeX += sin(t * 1.15f) * amp
            beeY += sin(t * 2.30f) * (amp * 0.5f)
            beeTilt = cos(t * 1.15f) * 3.0f
        }

        FreeDayCompanionMood.TRICK -> {
            when (state.activeTrickIndex % 7) {
                0 -> {
                    // Trick 0: Sticky Honey-Dip Pull (dips into pot, pulls golden Bezier honey strand until snap)
                    when {
                        tp < 0.22f -> {
                            val d = sin((tp / 0.22f) * PI.toFloat() * 0.5f)
                            beeX = lerpFloat(beeX, potX - 4f * u, d)
                            beeY = lerpFloat(beeY, potY - 12f * u, d)
                            beeTilt = 16f * d
                            potTilt = 5f * d
                        }
                        tp < 0.72f -> {
                            val pull = (tp - 0.22f) / 0.50f
                            beeX = potX - 4f * u
                            beeY = lerpFloat(potY - 12f * u, h * 0.34f, pull)
                            honeyStrandPull = 1f - pull * 0.15f
                            stretch = 0.12f * pull
                            potTilt = sin(pull * 24f) * 4f
                            cheekPuff = 0.5f
                            eyeMode = BeeEyeMode.HAPPY
                        }
                        else -> {
                            val snap = (tp - 0.72f) / 0.28f
                            val bounce = sin(snap * PI.toFloat())
                            beeY = h * 0.34f - bounce * 8f * u
                            stretch = -0.10f * bounce
                            eyeMode = BeeEyeMode.HAPPY
                            mouthMode = BeeMouthMode.OPEN_HAPPY
                            cheekPuff = 0.7f
                        }
                    }
                }

                1 -> {
                    // Trick 1: Loop-de-Loop Zoom (banks hard and darts across executing 360° vertical loop)
                    val env = sin(tp * PI.toFloat()).coerceIn(0f, 1f)
                    val loopAngle = tp * 2f * PI.toFloat()
                    beeX = stageCenterX - 6f * u + sin(loopAngle) * 34f * u * env
                    beeY = h * 0.44f - cos(loopAngle) * 14f * u * env + 14f * u * env
                    beeTilt = tp * 360f
                    wingSpeedMult = 2.8f
                    wingFlare = 0.85f * env
                    stretch = 0.08f * env
                    eyeMode = BeeEyeMode.HAPPY
                    mouthMode = BeeMouthMode.OPEN_HAPPY
                }

                2 -> {
                    // Trick 2: Honey-Pot Trampoline (bounces rhythmically twice on honey-pot rim)
                    val bounceWave = abs(sin(tp * 2f * PI.toFloat()))
                    val compress = if (bounceWave < 0.18f) (1f - bounceWave / 0.18f) else 0f
                    beeX = potX - 2f * u
                    beeY = potY - 18f * u - bounceWave * 22f * u
                    stretch = -0.14f * compress + bounceWave * 0.08f
                    potTilt = sin(tp * 4f * PI.toFloat()) * 6f
                    wingSpeedMult = 1.5f
                    eyeMode = BeeEyeMode.HAPPY
                    mouthMode = BeeMouthMode.OPEN_HAPPY
                }

                3 -> {
                    // Trick 3: Dizzy Spin & Shake-Off (rapid spin -> dizzy wobble with orbiting stars -> head-shake)
                    when {
                        tp < 0.45f -> {
                            val sp = tp / 0.45f
                            beeTilt = sp * 720f
                            wingSpeedMult = 2.6f
                        }
                        tp < 0.80f -> {
                            val wob = (tp - 0.45f) / 0.35f
                            beeX += sin(wob * 18f) * 8f * u
                            beeTilt = sin(wob * 14f) * 18f
                            eyeMode = BeeEyeMode.DROWSY
                            mouthMode = BeeMouthMode.PUFFED
                        }
                        else -> {
                            val sh = (tp - 0.80f) / 0.20f
                            beeTilt = sin(sh * 36f) * 14f * (1f - sh)
                            antennaLagOffset = sin(sh * 36f) * 5f * u
                        }
                    }
                }

                4 -> {
                    // Trick 4: Figure-8 Patrol & Hover Brake
                    if (tp < 0.78f) {
                        val p8 = tp / 0.78f
                        val env = sin(p8 * PI.toFloat()).coerceIn(0f, 1f)
                        val angle = p8 * 2f * PI.toFloat() * 1.5f
                        beeX = stageCenterX + 4f * u + sin(angle) * 28f * u * env
                        beeY = h * 0.44f + sin(angle * 2f) * 10f * u * env
                        beeTilt = cos(angle) * 14f * env
                        wingSpeedMult = 2.4f
                        wingFlare = 0.65f * env
                        eyeMode = BeeEyeMode.HAPPY
                        mouthMode = BeeMouthMode.OPEN_HAPPY
                    } else {
                        val brk = (tp - 0.78f) / 0.22f
                        beeTilt = -22f * sin(brk * PI.toFloat())
                        stretch = -0.08f * sin(brk * PI.toFloat())
                        wingFlare = 0.9f * (1f - brk)
                    }
                }

                5 -> {
                    // Trick 5: Pollen Sneeze (inhale curl scale=0.92f -> sudden achoo burst -> nose wipe)
                    when {
                        tp < 0.35f -> {
                            val inh = tp / 0.35f
                            stretch = -0.08f * inh
                            beeTilt = -14f * inh
                            beeX += 5f * u * inh
                        }
                        tp < 0.65f -> {
                            val snz = (tp - 0.35f) / 0.30f
                            val burst = sin(snz * PI.toFloat())
                            stretch = 0.14f * burst
                            beeTilt = 20f * burst
                            beeX -= 8f * u * burst
                            eyeMode = BeeEyeMode.GRUMPY
                            mouthMode = BeeMouthMode.OPEN_HAPPY
                        }
                        else -> {
                            val wp = (tp - 0.65f) / 0.35f
                            beeTilt = sin(wp * 12f) * 4f * (1f - wp)
                        }
                    }
                }

                else -> {
                    // Trick 6: Pot Rim Nap-Perch (flutters onto pot rim, tucks wings, drowsy sway, pops back)
                    val perch = sin(tp * PI.toFloat()).coerceIn(0f, 1f)
                    val smoothPerch = perch * perch * (3f - 2f * perch)
                    val targetX = potX - 3f * u
                    val targetY = potY - 19f * u
                    beeX = lerpFloat(beeX, targetX, smoothPerch)
                    beeY = lerpFloat(beeY, targetY, smoothPerch)
                    beeTilt = lerpFloat(beeTilt, -4f, smoothPerch) + sin(tp * 12f) * 3f * smoothPerch
                    stretch = -0.09f * smoothPerch
                    wingSpeedMult = lerpFloat(1f, 0.22f, smoothPerch)
                    eyeMode = if (smoothPerch > 0.50f) BeeEyeMode.DROWSY else BeeEyeMode.NEUTRAL
                    mouthMode = if (smoothPerch > 0.50f) BeeMouthMode.DROWSY else BeeMouthMode.SMILE
                }
            }
        }

        FreeDayCompanionMood.ANNOYED_WARNING -> {
            // Furrowed brows, micro-jitter, "!" particle, protective honey pot grab
            val jitterX = sin(t * 42f) * 1.9f * u
            val jitterY = cos(t * 37f) * 1.3f * u
            beeX = potX - 8f * u + jitterX
            beeY = potY - 14f * u + jitterY
            potX += jitterX * 0.45f
            potTilt = sin(t * 28f) * 4f
            beeTilt = -8f + sin(t * 30f) * 3f
            stretch = -0.06f
            wingSpeedMult = 1.7f
            eyeMode = BeeEyeMode.GRUMPY
            mouthMode = BeeMouthMode.GRUMPY
        }

        FreeDayCompanionMood.TANTRUM -> {
            // Puffed cheeks, frustration squiggle, steam puffs, rapid wing-flare, ~25 deg turn away
            val stomp = abs(sin(t * 16f))
            beeX = potX - 6f * u + sin(t * 34f) * 2.2f * u
            beeY = potY - 17f * u - stomp * 5f * u
            beeTilt = 25f + sin(t * 22f) * 5f
            facingSign = -1f
            stretch = 0.08f * sin(t * 18f)
            wingSpeedMult = 2.8f
            wingFlare = 0.9f
            eyeMode = BeeEyeMode.GRUMPY
            mouthMode = BeeMouthMode.PUFFED
            cheekPuff = 1f
        }

        FreeDayCompanionMood.OFF_SCREEN -> {
            // Hugs honey pot and darts off-screen in fast zip
            val dir = if (state.exitDirection >= 0f) 1f else -1f
            potX = stageCenterX + 4f * u * dir
            potY = groundY - 18f * u
            beeX = stageCenterX - 6f * u * dir
            beeY = groundY - 22f * u
            beeTilt = 22f * dir
            stretch = -0.10f // elongated horizontally for fast zip
            wingSpeedMult = 3.0f
            wingFlare = 0.95f
            eyeMode = BeeEyeMode.GRUMPY
            mouthMode = BeeMouthMode.PUFFED
            cheekPuff = 0.8f
        }

        FreeDayCompanionMood.PEEKING -> Unit
    }

    // Volume-preserving squash & stretch
    val scaleY = (1f + stretch).coerceIn(0.78f, 1.25f)
    val scaleX = (1f / (1f + stretch * 0.85f)).coerceIn(0.78f, 1.28f)

    // Soft diffused ground shadow ellipse beneath honey pot (zero hard border/ring)
    drawDiffusedGroundShadow(
        cache = cache,
        centerX = potX,
        centerY = groundY + 6f * u,
        radiusX = 24f * u,
        radiusY = 6.5f * u
    )

    // Honey Pot Prop
    drawHoneyPot(
        cache = cache,
        centerX = potX,
        centerY = potY,
        tiltDegrees = potTilt,
        u = u
    )

    // Articulated Bee
    drawArticulatedBee(
        state = state,
        cache = cache,
        centerX = beeX,
        centerY = beeY,
        tiltDegrees = beeTilt,
        scaleX = scaleX * facingSign,
        scaleY = scaleY,
        wingSpeedMult = wingSpeedMult,
        wingFlare = wingFlare,
        antennaLagOffset = antennaLagOffset,
        eyeMode = eyeMode,
        mouthMode = mouthMode,
        cheekPuff = cheekPuff,
        u = u
    )

    // Sticky Bezier honey strand during Trick 0 pull
    if (honeyStrandPull > 0.05f) {
        cache.honeyDripPath.reset()
        cache.honeyDripPath.moveTo(potX - 2f * u, potY - 11f * u)
        cache.honeyDripPath.quadraticTo(
            (potX + beeX) * 0.5f,
            (potY + beeY) * 0.5f,
            beeX,
            beeY + 8f * u
        )
        drawPath(
            path = cache.honeyDripPath,
            color = BeeHoneyGold.copy(alpha = 0.9f),
            style = Stroke(width = (2.6f * honeyStrandPull) * u, cap = StrokeCap.Round)
        )
    }

    // Mood & Trick Particles (fixed-size slots, zero allocations)
    when {
        state.mood == FreeDayCompanionMood.TRICK &&
            (state.activeTrickIndex % 7 == 0 && tp > 0.70f ||
                state.activeTrickIndex % 7 == 2 ||
                state.activeTrickIndex % 7 == 5 && tp in 0.35f..0.75f) -> {
            drawHoneySplashDroplets(
                originX = if (state.activeTrickIndex % 7 == 5) beeX - 10f * u else potX,
                originY = if (state.activeTrickIndex % 7 == 5) beeY else potY - 12f * u,
                progress = tp,
                u = u
            )
        }

        state.mood == FreeDayCompanionMood.TRICK && state.activeTrickIndex % 7 == 3 && tp in 0.45f..0.85f -> {
            drawOrbitingStars(
                cache = cache,
                centerX = beeX,
                centerY = beeY - 22f * u,
                progress = tp,
                u = u
            )
        }

        state.mood == FreeDayCompanionMood.ANNOYED_WARNING -> {
            drawWarningExclamation(
                x = beeX + 18f * u,
                y = beeY - 24f * u + sin(t * 14f) * 2f * u,
                u = u
            )
        }

        state.mood == FreeDayCompanionMood.TANTRUM -> {
            drawTantrumEffects(
                cache = cache,
                originX = beeX,
                originY = beeY - 22f * u,
                timeSec = t,
                u = u
            )
        }
    }
}

private fun DrawScope.drawDiffusedGroundShadow(
    cache: BeeDrawCache,
    centerX: Float,
    centerY: Float,
    radiusX: Float,
    radiusY: Float
) {
    val brush = cache.shadowBrush ?: return
    translate(left = centerX, top = centerY) {
        scale(scaleX = radiusX, scaleY = radiusY, pivot = Offset.Zero) {
            drawCircle(
                brush = brush,
                radius = 1f,
                center = Offset.Zero
            )
        }
    }
}

private fun DrawScope.drawHoneyPot(
    cache: BeeDrawCache,
    centerX: Float,
    centerY: Float,
    tiltDegrees: Float,
    u: Float
) {
    translate(left = centerX, top = centerY) {
        rotate(degrees = tiltDegrees, pivot = Offset(0f, 8f * u)) {
            // Rounded amber honey pot body
            val bodyW = 28f * u
            val bodyH = 24f * u
            drawOval(
                color = BeePotAmber,
                topLeft = Offset(-bodyW * 0.5f, -bodyH * 0.35f),
                size = Size(bodyW, bodyH)
            )
            // Subtle lower shading
            drawOval(
                color = BeePotShade.copy(alpha = 0.4f),
                topLeft = Offset(-bodyW * 0.44f, bodyH * 0.16f),
                size = Size(bodyW * 0.88f, bodyH * 0.44f)
            )
            drawOval(
                color = BeeInk,
                topLeft = Offset(-bodyW * 0.5f, -bodyH * 0.35f),
                size = Size(bodyW, bodyH),
                style = Stroke(width = 2.1f * u)
            )

            // Pot neck / rim
            val rimW = 21f * u
            val rimH = 6.8f * u
            drawRoundRect(
                color = BeePotAmber,
                topLeft = Offset(-rimW * 0.5f, -bodyH * 0.52f),
                size = Size(rimW, rimH),
                cornerRadius = CornerRadius(3.2f * u, 3.2f * u)
            )
            drawRoundRect(
                color = BeeInk,
                topLeft = Offset(-rimW * 0.5f, -bodyH * 0.52f),
                size = Size(rimW, rimH),
                cornerRadius = CornerRadius(3.2f * u, 3.2f * u),
                style = Stroke(width = 2.0f * u)
            )

            // Glossy golden honey drip over the rim
            cache.honeyDripPath.reset()
            cache.honeyDripPath.apply {
                moveTo(-9.2f * u, -9.8f * u)
                lineTo(9.2f * u, -9.8f * u)
                lineTo(9.2f * u, -4.0f * u)
                cubicTo(7.2f * u, -4.0f * u, 6.4f * u, 3.0f * u, 4.0f * u, 3.0f * u)
                cubicTo(1.6f * u, 3.0f * u, 1.4f * u, -3.5f * u, -1.2f * u, -3.5f * u)
                cubicTo(-3.6f * u, -3.5f * u, -4.0f * u, 0.8f * u, -6.4f * u, 0.8f * u)
                cubicTo(-8.4f * u, 0.8f * u, -9.2f * u, -4.0f * u, -9.2f * u, -9.8f * u)
                close()
            }
            drawPath(cache.honeyDripPath, color = BeeHoneyGold)
            drawPath(
                cache.honeyDripPath,
                color = BeeInk,
                style = Stroke(width = 1.6f * u, join = StrokeJoin.Round)
            )
            // Specular highlight on honey
            drawCircle(
                color = Color.White.copy(alpha = 0.65f),
                radius = 1.3f * u,
                center = Offset(4.0f * u, -5.8f * u)
            )
        }
    }
}

private fun DrawScope.drawArticulatedBee(
    state: FreeDayCompanionFrameState,
    cache: BeeDrawCache,
    centerX: Float,
    centerY: Float,
    tiltDegrees: Float,
    scaleX: Float,
    scaleY: Float,
    wingSpeedMult: Float,
    wingFlare: Float,
    antennaLagOffset: Float,
    eyeMode: BeeEyeMode,
    mouthMode: BeeMouthMode,
    cheekPuff: Float,
    u: Float
) {
    // ~110ms wing cycle (period = 0.110s -> ~57.1 rad/s)
    val wingOmega = (2f * PI.toFloat() / 0.110f) * wingSpeedMult
    val wingOsc = sin(state.idleTimeSec * wingOmega)
    val wingFlapDeg = wingOsc * (8f + wingFlare * 16f)

    translate(left = centerX, top = centerY) {
        rotate(degrees = tiltDegrees, pivot = Offset.Zero) {
            scale(scaleX = scaleX, scaleY = scaleY, pivot = Offset.Zero) {
                // Translucent wing-blur arcs (~110ms cycle)
                val blurAlpha = (0.20f + 0.14f * abs(wingOsc) + wingFlare * 0.22f).coerceIn(0.12f, 0.55f)
                cache.wingArcPath.reset()
                cache.wingArcPath.addArc(
                    oval = Rect(-16f * u, -36f * u, 10f * u, -8f * u),
                    startAngleDegrees = 205f,
                    sweepAngleDegrees = 70f
                )
                drawPath(
                    path = cache.wingArcPath,
                    color = BeeWingTint.copy(alpha = blurAlpha),
                    style = Stroke(width = (2.4f + wingFlare * 1.4f) * u, cap = StrokeCap.Round)
                )
                cache.wingArcPath.reset()
                cache.wingArcPath.addArc(
                    oval = Rect(2f * u, -36f * u, 28f * u, -8f * u),
                    startAngleDegrees = 265f,
                    sweepAngleDegrees = 70f
                )
                drawPath(
                    path = cache.wingArcPath,
                    color = BeeWingTint.copy(alpha = blurAlpha),
                    style = Stroke(width = (2.4f + wingFlare * 1.4f) * u, cap = StrokeCap.Round)
                )

                // Back wing
                rotate(degrees = 18f + wingFlapDeg, pivot = Offset(6f * u, -12f * u)) {
                    drawOval(
                        color = BeeWingTint.copy(alpha = 0.88f),
                        topLeft = Offset(1f * u, -34f * u),
                        size = Size(17f * u, 23f * u)
                    )
                    drawOval(
                        color = BeeInk,
                        topLeft = Offset(1f * u, -34f * u),
                        size = Size(17f * u, 23f * u),
                        style = Stroke(width = 2.0f * u)
                    )
                }

                // Front wing
                rotate(degrees = -18f - wingFlapDeg, pivot = Offset(-3f * u, -12f * u)) {
                    drawOval(
                        color = BeeWingTint.copy(alpha = 0.92f),
                        topLeft = Offset(-18f * u, -34f * u),
                        size = Size(17f * u, 23f * u)
                    )
                    drawOval(
                        color = BeeInk,
                        topLeft = Offset(-18f * u, -34f * u),
                        size = Size(17f * u, 23f * u),
                        style = Stroke(width = 2.0f * u)
                    )
                }

                // Phase-lagged curly antennae
                cache.leftAntennaPath.reset()
                cache.leftAntennaPath.moveTo(-9f * u, -15f * u)
                cache.leftAntennaPath.cubicTo(
                    -13f * u, -24f * u,
                    -20f * u + antennaLagOffset, -27f * u,
                    -21f * u + antennaLagOffset, -23f * u
                )
                cache.rightAntennaPath.reset()
                cache.rightAntennaPath.moveTo(0f, -16f * u)
                cache.rightAntennaPath.cubicTo(
                    -2f * u, -25f * u,
                    -7f * u + antennaLagOffset, -29f * u,
                    -9f * u + antennaLagOffset, -25f * u
                )
                drawPath(
                    cache.leftAntennaPath,
                    color = BeeInk,
                    style = Stroke(width = 2.1f * u, cap = StrokeCap.Round)
                )
                drawPath(
                    cache.rightAntennaPath,
                    color = BeeInk,
                    style = Stroke(width = 2.1f * u, cap = StrokeCap.Round)
                )
                drawCircle(
                    color = BeeInk,
                    radius = 2.4f * u,
                    center = Offset(-21f * u + antennaLagOffset, -23f * u)
                )
                drawCircle(
                    color = BeeInk,
                    radius = 2.4f * u,
                    center = Offset(-9f * u + antennaLagOffset, -25f * u)
                )

                // Cute tiny stinger on right-rear
                cache.stingerPath.reset()
                cache.stingerPath.moveTo(21f * u, 1f * u)
                cache.stingerPath.lineTo(29f * u, 4f * u)
                cache.stingerPath.lineTo(21f * u, 7f * u)
                cache.stingerPath.close()
                drawPath(cache.stingerPath, color = BeeInk)

                // Plump golden bee body clipped for clean dark stripes
                val bodyRect = Rect(-24f * u, -17f * u, 24f * u, 21f * u)
                cache.bodyClipPath.reset()
                cache.bodyClipPath.addOval(bodyRect)
                clipPath(cache.bodyClipPath) {
                    drawOval(color = BeeGold, topLeft = bodyRect.topLeft, size = bodyRect.size)
                    drawOval(
                        color = BeeShade.copy(alpha = 0.45f),
                        topLeft = Offset(-24f * u, 7f * u),
                        size = Size(48f * u, 17f * u)
                    )
                    // Bold stripes
                    drawRect(
                        color = BeeInk,
                        topLeft = Offset(-1.5f * u, -19f * u),
                        size = Size(6.8f * u, 42f * u)
                    )
                    drawRect(
                        color = BeeInk,
                        topLeft = Offset(10.5f * u, -19f * u),
                        size = Size(6.8f * u, 42f * u)
                    )
                }
                drawOval(
                    color = BeeInk,
                    topLeft = bodyRect.topLeft,
                    size = bodyRect.size,
                    style = Stroke(width = 2.4f * u)
                )

                // Rosy or puffed cheeks
                val cheekRadius = (3.0f + cheekPuff * 1.4f) * u
                val cheekColor = if (cheekPuff > 0.2f) BeeTantrumRed.copy(alpha = 0.65f) else BeeBlush.copy(alpha = 0.72f)
                drawCircle(color = cheekColor, radius = cheekRadius, center = Offset(-18.2f * u, 6.5f * u))
                drawCircle(color = cheekColor, radius = cheekRadius, center = Offset(-5.5f * u, 6.5f * u))

                // Eyes & Brows
                drawBeeEyes(
                    cache = cache,
                    leftCenter = Offset(-16.2f * u, 0.2f * u),
                    rightCenter = Offset(-7.2f * u, 0.2f * u),
                    radius = 2.8f * u,
                    blinkAmount = state.blinkAmount,
                    eyeMode = eyeMode,
                    u = u
                )

                // Mouth
                drawBeeMouth(
                    cache = cache,
                    centerX = -11.7f * u,
                    y = 6.2f * u,
                    mouthMode = mouthMode,
                    u = u
                )
            }
        }
    }
}

private fun DrawScope.drawBeeEyes(
    cache: BeeDrawCache,
    leftCenter: Offset,
    rightCenter: Offset,
    radius: Float,
    blinkAmount: Float,
    eyeMode: BeeEyeMode,
    u: Float
) {
    val blink = blinkAmount.coerceIn(0f, 1f)
    when (eyeMode) {
        BeeEyeMode.HAPPY -> {
            // Happy ^ ^ arcs
            for (c in 0 until 2) {
                val center = if (c == 0) leftCenter else rightCenter
                cache.leftBrowPath.reset()
                cache.leftBrowPath.moveTo(center.x - radius * 1.1f, center.y + radius * 0.3f)
                cache.leftBrowPath.quadraticTo(
                    center.x,
                    center.y - radius * 1.35f,
                    center.x + radius * 1.1f,
                    center.y + radius * 0.3f
                )
                drawPath(
                    cache.leftBrowPath,
                    color = BeeInk,
                    style = Stroke(width = 2.0f * u, cap = StrokeCap.Round)
                )
            }
        }

        BeeEyeMode.DROWSY -> {
            for (c in 0 until 2) {
                val center = if (c == 0) leftCenter else rightCenter
                drawLine(
                    color = BeeInk,
                    start = Offset(center.x - radius, center.y + 0.4f * u),
                    end = Offset(center.x + radius, center.y + 0.4f * u),
                    strokeWidth = 2.0f * u,
                    cap = StrokeCap.Round
                )
            }
        }

        BeeEyeMode.GRUMPY -> {
            // Grumpy > < eyes
            cache.leftBrowPath.reset()
            cache.leftBrowPath.moveTo(leftCenter.x - radius, leftCenter.y - radius * 0.8f)
            cache.leftBrowPath.lineTo(leftCenter.x + radius * 0.8f, leftCenter.y)
            cache.leftBrowPath.lineTo(leftCenter.x - radius, leftCenter.y + radius * 0.8f)
            drawPath(
                cache.leftBrowPath,
                color = BeeInk,
                style = Stroke(width = 2.0f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            cache.rightBrowPath.reset()
            cache.rightBrowPath.moveTo(rightCenter.x + radius, rightCenter.y - radius * 0.8f)
            cache.rightBrowPath.lineTo(rightCenter.x - radius * 0.8f, rightCenter.y)
            cache.rightBrowPath.lineTo(rightCenter.x + radius, rightCenter.y + radius * 0.8f)
            drawPath(
                cache.rightBrowPath,
                color = BeeInk,
                style = Stroke(width = 2.0f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        BeeEyeMode.NEUTRAL, BeeEyeMode.PEEK_ONE_EYE -> {
            val openScale = (1f - blink * 0.88f).coerceIn(0.12f, 1f)
            if (blink > 0.78f) {
                for (c in 0 until 2) {
                    val center = if (c == 0) leftCenter else rightCenter
                    drawLine(
                        color = BeeInk,
                        start = Offset(center.x - radius, center.y),
                        end = Offset(center.x + radius, center.y),
                        strokeWidth = 1.9f * u,
                        cap = StrokeCap.Round
                    )
                }
            } else {
                for (c in 0 until 2) {
                    val center = if (c == 0) leftCenter else rightCenter
                    scale(scaleX = 1f, scaleY = openScale, pivot = center) {
                        drawCircle(color = BeeInk, radius = radius, center = center)
                        drawCircle(
                            color = Color.White,
                            radius = radius * 0.36f,
                            center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f)
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawBeeMouth(
    cache: BeeDrawCache,
    centerX: Float,
    y: Float,
    mouthMode: BeeMouthMode,
    u: Float
) {
    when (mouthMode) {
        BeeMouthMode.SMILE -> {
            cache.mouthPath.reset()
            cache.mouthPath.moveTo(centerX - 3.2f * u, y)
            cache.mouthPath.quadraticTo(centerX, y + 3.0f * u, centerX + 3.2f * u, y)
            drawPath(
                cache.mouthPath,
                color = BeeInk,
                style = Stroke(width = 1.8f * u, cap = StrokeCap.Round)
            )
        }

        BeeMouthMode.OPEN_HAPPY -> {
            cache.mouthPath.reset()
            cache.mouthPath.moveTo(centerX - 3.6f * u, y - 0.5f * u)
            cache.mouthPath.quadraticTo(centerX, y + 4.8f * u, centerX + 3.6f * u, y - 0.5f * u)
            cache.mouthPath.close()
            drawPath(cache.mouthPath, color = BeeInk)
        }

        BeeMouthMode.GRUMPY -> {
            cache.mouthPath.reset()
            cache.mouthPath.moveTo(centerX - 3.2f * u, y + 2.0f * u)
            cache.mouthPath.quadraticTo(centerX, y - 1.5f * u, centerX + 3.2f * u, y + 2.0f * u)
            drawPath(
                cache.mouthPath,
                color = BeeInk,
                style = Stroke(width = 1.8f * u, cap = StrokeCap.Round)
            )
        }

        BeeMouthMode.PUFFED -> {
            drawLine(
                color = BeeInk,
                start = Offset(centerX - 2.6f * u, y + 1.0f * u),
                end = Offset(centerX + 2.6f * u, y + 1.0f * u),
                strokeWidth = 1.9f * u,
                cap = StrokeCap.Round
            )
        }

        BeeMouthMode.DROWSY -> {
            drawCircle(
                color = BeeInk,
                radius = 1.4f * u,
                center = Offset(centerX, y + 1.0f * u)
            )
        }
    }
}

private fun DrawScope.drawPeekingBee(
    state: FreeDayCompanionFrameState,
    cache: BeeDrawCache,
    stageCenterX: Float,
    centerY: Float,
    u: Float
) {
    // Peeks back from exitDirection edge with ONE curved antenna + ONE grumpy eye
    val mirror = if (state.exitDirection < 0f) -1f else 1f
    val bob = sin(state.idleTimeSec * 2.4f) * 2.0f * u

    translate(left = stageCenterX, top = centerY + bob) {
        scale(scaleX = mirror, scaleY = 1f, pivot = Offset.Zero) {
            // ONE curved antenna peeking out
            cache.leftAntennaPath.reset()
            cache.leftAntennaPath.moveTo(-4f * u, -14f * u)
            cache.leftAntennaPath.cubicTo(
                -10f * u, -24f * u,
                -19f * u, -26f * u,
                -21f * u, -21f * u
            )
            drawPath(
                cache.leftAntennaPath,
                color = BeeInk,
                style = Stroke(width = 2.2f * u, cap = StrokeCap.Round)
            )
            drawCircle(color = BeeInk, radius = 2.5f * u, center = Offset(-21f * u, -21f * u))

            // Half-face golden bee body peeking in from the edge
            val bodyRect = Rect(-20f * u, -15f * u, 22f * u, 21f * u)
            cache.bodyClipPath.reset()
            cache.bodyClipPath.addOval(bodyRect)
            clipPath(cache.bodyClipPath) {
                drawOval(color = BeeGold, topLeft = bodyRect.topLeft, size = bodyRect.size)
                drawRect(
                    color = BeeInk,
                    topLeft = Offset(3f * u, -17f * u),
                    size = Size(7f * u, 40f * u)
                )
            }
            drawOval(
                color = BeeInk,
                topLeft = bodyRect.topLeft,
                size = bodyRect.size,
                style = Stroke(width = 2.4f * u)
            )

            // ONE grumpy eye peeking back
            val eyeCenter = Offset(-10.5f * u, 1.5f * u)
            val r = 3.0f * u
            drawCircle(color = BeeInk, radius = r, center = eyeCenter)
            drawCircle(
                color = Color.White,
                radius = r * 0.34f,
                center = Offset(eyeCenter.x - r * 0.25f, eyeCenter.y - r * 0.25f)
            )
            // Furrowed grumpy brow over the peeking eye
            drawLine(
                color = BeeInk,
                start = Offset(eyeCenter.x - 4.2f * u, eyeCenter.y - 4.8f * u),
                end = Offset(eyeCenter.x + 3.6f * u, eyeCenter.y - 2.4f * u),
                strokeWidth = 2.2f * u,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = BeeBlush.copy(alpha = 0.65f),
                radius = 2.8f * u,
                center = Offset(-11.5f * u, 7.2f * u)
            )
        }
    }
}

private fun DrawScope.drawHoneySplashDroplets(
    originX: Float,
    originY: Float,
    progress: Float,
    u: Float
) {
    // 5 fixed-slot golden splash droplets
    val alpha = (1f - progress).coerceIn(0f, 1f)
    for (i in 0 until 5) {
        val angle = (-145f + i * 27.5f) * (PI.toFloat() / 180f)
        val dist = (8f + (i % 2) * 5f) * u * progress * 2.2f
        val dx = cos(angle) * dist
        val dy = sin(angle) * dist + 14f * u * progress * progress
        val r = (2.6f - (i % 2) * 0.6f) * u * (1f - progress * 0.4f)
        drawCircle(
            color = BeeHoneyGold.copy(alpha = alpha),
            radius = r,
            center = Offset(originX + dx, originY + dy)
        )
    }
}

private fun DrawScope.drawOrbitingStars(
    cache: BeeDrawCache,
    centerX: Float,
    centerY: Float,
    progress: Float,
    u: Float
) {
    val alpha = sin(progress * PI.toFloat()).coerceIn(0f, 1f)
    for (i in 0 until 3) {
        val angle = progress * 4f * PI.toFloat() + i * (2f * PI.toFloat() / 3f)
        val sx = centerX + cos(angle) * 16f * u
        val sy = centerY + sin(angle) * 5.5f * u
        buildFourPointStarPath(cache.starPath, sx, sy, 3.8f * u)
        drawPath(
            path = cache.starPath,
            color = BeeHoneyGlow.copy(alpha = alpha)
        )
        drawPath(
            path = cache.starPath,
            color = BeeInk.copy(alpha = alpha * 0.7f),
            style = Stroke(width = 0.9f * u, join = StrokeJoin.Round)
        )
    }
}

private fun buildFourPointStarPath(path: Path, cx: Float, cy: Float, r: Float) {
    path.reset()
    val inner = r * 0.38f
    path.moveTo(cx, cy - r)
    path.lineTo(cx + inner, cy - inner)
    path.lineTo(cx + r, cy)
    path.lineTo(cx + inner, cy + inner)
    path.lineTo(cx, cy + r)
    path.lineTo(cx - inner, cy + inner)
    path.lineTo(cx - r, cy)
    path.lineTo(cx - inner, cy - inner)
    path.close()
}

private fun DrawScope.drawWarningExclamation(x: Float, y: Float, u: Float) {
    drawLine(
        color = BeeTantrumRed,
        start = Offset(x, y - 9f * u),
        end = Offset(x, y - 2.5f * u),
        strokeWidth = 2.8f * u,
        cap = StrokeCap.Round
    )
    drawCircle(
        color = BeeTantrumRed,
        radius = 1.6f * u,
        center = Offset(x, y + 1.2f * u)
    )
}

private fun DrawScope.drawTantrumEffects(
    cache: BeeDrawCache,
    originX: Float,
    originY: Float,
    timeSec: Float,
    u: Float
) {
    // Frustration squiggle
    val sx = originX + 16f * u
    val sy = originY - 4f * u
    cache.squigglePath.reset()
    cache.squigglePath.moveTo(sx - 4f * u, sy)
    cache.squigglePath.lineTo(sx - 1f * u, sy - 4f * u)
    cache.squigglePath.lineTo(sx + 2f * u, sy + 1f * u)
    cache.squigglePath.lineTo(sx + 5f * u, sy - 3f * u)
    drawPath(
        path = cache.squigglePath,
        color = BeeTantrumRed,
        style = Stroke(width = 2.0f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // 3 fixed-slot steam puffs
    for (i in 0 until 3) {
        val phase = (timeSec * 1.8f + i * 0.33f) % 1f
        val px = originX - (10f + i * 7f) * u - phase * 6f * u
        val py = originY - phase * 14f * u
        val alpha = (1f - phase) * 0.65f
        drawCircle(
            color = Color.White.copy(alpha = alpha),
            radius = (2.4f + phase * 2.2f) * u,
            center = Offset(px, py)
        )
    }
}

private fun lerpFloat(start: Float, stop: Float, fraction: Float): Float {
    return start + (stop - start) * fraction
}
