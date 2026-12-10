package com.unideck.app.ui.companions.freeday

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

val BEE_STORY_BEATS = listOf(
    "Schedule's empty—clocking in for honey-pot patrol.",
    "Buzzed past every lecture hall. All doors are quiet today.",
    "Pollen levels: high. Stress levels: zero.",
    "Sweetest math of the week: zero classes to miss today.",
    "Hovering on standby. Go grab a real break!"
)

val BEE_WARNING_CAPTION = "Easy—you'll spill the honey!"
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
private val BeeSunbeamWarm = Color(0xFFFFD166)
private val BeeDaisyWhite = Color(0xFFFFFDF7)
private val BeeStemGreen = Color(0xFF6BA368)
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
    val hexBokehPath = Path()
    val mouthPath = Path()
    val leftBrowPath = Path()
    val rightBrowPath = Path()
    val squigglePath = Path()
    val starPath = Path()
    val wingArcPath = Path()
    val daisyStemPath = Path()

    var cachedSize: Size = Size.Zero
    var vignetteBrush: Brush? = null
    var sunbeamBrush: Brush? = null
    var shadowBrush: Brush? = null

    fun ensureBrushes(size: Size) {
        if (size == cachedSize && vignetteBrush != null) return
        cachedSize = size
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val vignetteRadius = maxOf(size.width * 0.52f, size.height * 0.62f, 1f)
        vignetteBrush = Brush.radialGradient(
            0.0f to Color.Black,
            0.58f to Color.Black,
            0.84f to Color.Black.copy(alpha = 0.45f),
            1.0f to Color.Transparent,
            center = Offset(cx, cy),
            radius = vignetteRadius
        )
        sunbeamBrush = Brush.radialGradient(
            colors = listOf(
                BeeSunbeamWarm.copy(alpha = 0.34f),
                BeeHoneyGlow.copy(alpha = 0.14f),
                Color.Transparent
            ),
            center = Offset(size.width * 0.36f, size.height * 0.24f),
            radius = maxOf(size.width * 0.62f, size.height * 0.85f, 1f)
        )
        shadowBrush = Brush.radialGradient(
            colors = listOf(
                BeeShadowColor.copy(alpha = 0.24f),
                BeeShadowColor.copy(alpha = 0.08f),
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

    Box(
        modifier = modifier
            .semantics {
                role = Role.Button
                contentDescription = "Bee free day companion"
            }
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onTap() })
            }
    ) {
        // Layer 1: Scenic Backdrop ("Warm Sunbeam & Honeycomb Bokeh")
        // Rendered in an offscreen layer feathered smoothly to 0f alpha at edges via DstIn.
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                }
        ) {
            cache.ensureBrushes(size)
            drawWarmSunbeamBackdrop(state = state, cache = cache)
            cache.vignetteBrush?.let { brush ->
                drawRect(brush = brush, blendMode = BlendMode.DstIn)
            }
        }

        // Layer 2: Ring-free foreground stage (ground shadow, honey pot, articulated bee, particles)
        Canvas(modifier = Modifier.fillMaxSize()) {
            cache.ensureBrushes(size)
            drawBeeStageForeground(state = state, cache = cache)
        }
    }
}

private fun DrawScope.drawWarmSunbeamBackdrop(
    state: FreeDayCompanionFrameState,
    cache: BeeDrawCache
) {
    val w = size.width
    val h = size.height
    val u = (minOf(w, h) / 140f).coerceAtLeast(0.5f)
    val foregroundOffsetX = state.offsetXFraction * (w * 0.5f)
    val parallaxX = -foregroundOffsetX * 0.25f

    val isScoopTrick = state.mood == FreeDayCompanionMood.TRICK && state.activeTrickIndex == 1
    val scoopPulse = if (isScoopTrick) {
        sin(state.trickProgress * PI.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val ambient = (state.ambientAlpha + scoopPulse * 0.25f).coerceIn(0.25f, 1f)

    translate(left = parallaxX) {
        // Soft diagonal honey-gold radial light wash
        cache.sunbeamBrush?.let { brush ->
            drawRect(brush = brush, alpha = (0.72f + ambient * 0.28f).coerceIn(0f, 1f))
        }

        // Diagonal sunbeam shaft
        val beamAlpha = (0.10f + ambient * 0.08f + scoopPulse * 0.08f).coerceIn(0f, 0.35f)
        drawLine(
            color = BeeHoneyGlow.copy(alpha = beamAlpha),
            start = Offset(w * 0.22f, -h * 0.1f),
            end = Offset(w * 0.72f, h * 1.05f),
            strokeWidth = 64f * u,
            cap = StrokeCap.Round
        )

        // 5 translucent hexagonal bokeh outlines drifting in depth (fixed slots, zero alloc)
        val t = state.idleTimeSec
        for (i in 0 until 5) {
            val baseX = when (i) {
                0 -> w * 0.22f
                1 -> w * 0.38f
                2 -> w * 0.56f
                3 -> w * 0.72f
                else -> w * 0.83f
            }
            val baseY = when (i) {
                0 -> h * 0.32f
                1 -> h * 0.22f
                2 -> h * 0.64f
                3 -> h * 0.28f
                else -> h * 0.56f
            }
            val depth = 0.65f + (i % 3) * 0.25f
            val hexRadius = (8f + (i % 3) * 4.5f) * u
            val driftX = sin(t * (0.45f + i * 0.09f) + i * 1.4f) * 6f * u * depth
            val driftY = cos(t * (0.38f + i * 0.11f) + i * 2.1f) * 4.5f * u * depth
            val hexAlpha = (0.14f + 0.10f * sin(t * 0.8f + i) + scoopPulse * 0.18f) * ambient

            buildHexagonPath(
                path = cache.hexBokehPath,
                cx = baseX + driftX + parallaxX * (depth - 1f),
                cy = baseY + driftY,
                radius = hexRadius
            )
            drawPath(
                path = cache.hexBokehPath,
                color = BeeHoneyGold.copy(alpha = hexAlpha.coerceIn(0.04f, 0.45f)),
                style = Stroke(width = (1.3f + (i % 2) * 0.6f) * u, join = StrokeJoin.Round)
            )
        }

        // Tiny swaying white daisies framing the honey pot area
        drawSwayingDaisy(
            cache = cache,
            baseX = w * 0.31f,
            baseY = h * 0.80f,
            height = 17f * u,
            petalRadius = 2.4f * u,
            swayPhase = t * 1.5f + 0.3f,
            u = u,
            alpha = 0.78f * ambient
        )
        drawSwayingDaisy(
            cache = cache,
            baseX = w * 0.68f,
            baseY = h * 0.79f,
            height = 15f * u,
            petalRadius = 2.2f * u,
            swayPhase = t * 1.4f + 2.0f,
            u = u,
            alpha = 0.74f * ambient
        )
        drawSwayingDaisy(
            cache = cache,
            baseX = w * 0.74f,
            baseY = h * 0.82f,
            height = 11f * u,
            petalRadius = 1.8f * u,
            swayPhase = t * 1.7f + 3.4f,
            u = u,
            alpha = 0.64f * ambient
        )
    }
}

private fun buildHexagonPath(path: Path, cx: Float, cy: Float, radius: Float) {
    path.reset()
    for (corner in 0 until 6) {
        val angle = (corner * 60f - 30f) * (PI.toFloat() / 180f)
        val px = cx + cos(angle) * radius
        val py = cy + sin(angle) * radius
        if (corner == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
}

private fun DrawScope.drawSwayingDaisy(
    cache: BeeDrawCache,
    baseX: Float,
    baseY: Float,
    height: Float,
    petalRadius: Float,
    swayPhase: Float,
    u: Float,
    alpha: Float
) {
    val swayX = sin(swayPhase) * 2.6f * u
    val headX = baseX + swayX
    val headY = baseY - height

    cache.daisyStemPath.reset()
    cache.daisyStemPath.moveTo(baseX, baseY)
    cache.daisyStemPath.quadraticTo(
        baseX + swayX * 0.45f,
        baseY - height * 0.5f,
        headX,
        headY
    )
    drawPath(
        path = cache.daisyStemPath,
        color = BeeStemGreen.copy(alpha = alpha * 0.75f),
        style = Stroke(width = 1.4f * u, cap = StrokeCap.Round)
    )

    val ringDist = petalRadius * 1.15f
    for (p in 0 until 5) {
        val angle = p * (2f * PI.toFloat() / 5f) + swayX * 0.04f
        drawCircle(
            color = BeeDaisyWhite.copy(alpha = alpha),
            radius = petalRadius,
            center = Offset(headX + cos(angle) * ringDist, headY + sin(angle) * ringDist)
        )
    }
    drawCircle(
        color = BeeHoneyGold.copy(alpha = alpha),
        radius = petalRadius * 0.9f,
        center = Offset(headX, headY)
    )
}

private fun DrawScope.drawBeeStageForeground(
    state: FreeDayCompanionFrameState,
    cache: BeeDrawCache
) {
    val w = size.width
    val h = size.height
    val u = (minOf(w, h) / 140f).coerceAtLeast(0.5f)
    val stageCenterX = w * 0.5f + state.offsetXFraction * (w * 0.5f)
    val groundY = h * 0.79f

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

    // Base honey pot anchor near center-bottom
    var potX = stageCenterX + 18f * u
    var potY = groundY - 12f * u
    var potTilt = sin(t * 1.6f) * 1.8f

    // Base bee anchor hovering above/left of honey pot
    var beeX = stageCenterX - 10f * u
    var beeY = h * 0.45f
    var beeTilt = sin(t * 1.8f) * 3.2f
    var stretch = sin(t * 2.2f) * 0.03f
    var wingSpeedMult = 1f
    var wingFlare = 0f
    var facingSign = 1f // 1f = facing front-left (default), -1f = turned away
    var eyeMode = BeeEyeMode.NEUTRAL
    var mouthMode = BeeMouthMode.SMILE
    var cheekPuff = 0f
    var antennaLagOffset = sin(t * 2.4f - 0.55f) * 2.5f * u

    when (state.mood) {
        FreeDayCompanionMood.IDLE -> {
            if (state.isCalmIdle) {
                // Calm figure-8 hover
                val figX = sin(t * 1.05f) * 14f * u
                val figY = sin(t * 2.10f) * 5.5f * u
                beeX += figX
                beeY += figY
                beeTilt = cos(t * 1.05f) * 5.5f
                antennaLagOffset = sin(t * 1.05f - 0.65f) * 3.2f * u
            } else {
                beeX += sin(t * 1.4f) * 5.5f * u
                beeY += sin(t * 2.3f) * 4.5f * u
            }
        }

        FreeDayCompanionMood.TRICK -> {
            when (state.activeTrickIndex % 4) {
                0 -> {
                    // Trick 0: Fast figure-8 buzz patrol around honey pot with wing-blur arcs
                    val env = sin(tp * PI.toFloat()).coerceIn(0f, 1f)
                    val angle = tp * 2f * PI.toFloat() * 1.5f
                    val figX = sin(angle) * 28f * u * env
                    val figY = sin(angle * 2f) * 10f * u * env
                    beeX = stageCenterX + 4f * u + figX
                    beeY = h * 0.44f + figY
                    beeTilt = cos(angle) * 14f * env
                    wingSpeedMult = 2.4f
                    wingFlare = 0.65f * env
                    stretch = 0.05f * sin(angle * 2f)
                    eyeMode = BeeEyeMode.HAPPY
                    mouthMode = BeeMouthMode.OPEN_HAPPY
                    antennaLagOffset = -cos(angle - 0.4f) * 4.5f * u
                }

                1 -> {
                    // Trick 1: Dips down to scoop from honey pot with golden splash droplets + bokeh pulse
                    val dip = if (tp < 0.2f) {
                        // Anticipation lift
                        -sin((tp / 0.2f) * PI.toFloat()) * 0.25f
                    } else if (tp < 0.65f) {
                        sin(((tp - 0.2f) / 0.45f) * PI.toFloat())
                    } else {
                        0f
                    }
                    beeX = stageCenterX - 10f * u + dip.coerceAtLeast(0f) * 24f * u
                    beeY = h * 0.45f + dip * 22f * u
                    beeTilt = dip * 18f
                    stretch = if (dip > 0.7f) -0.10f else dip * 0.08f
                    potTilt = if (dip > 0.55f) sin((tp - 0.45f) * 28f) * 7f else potTilt
                    wingSpeedMult = 1.6f
                    eyeMode = if (tp > 0.35f) BeeEyeMode.HAPPY else BeeEyeMode.NEUTRAL
                    mouthMode = if (tp > 0.35f) BeeMouthMode.OPEN_HAPPY else BeeMouthMode.SMILE
                }

                2 -> {
                    // Trick 2: Dizzy spiral belly-spin wobble with tiny orbiting stars
                    val env = sin(tp * PI.toFloat()).coerceIn(0f, 1f)
                    val spinAngle = tp * 4f * PI.toFloat()
                    beeX += cos(spinAngle) * 11f * u * env
                    beeY += sin(spinAngle) * 7f * u * env
                    beeTilt = sin(spinAngle) * 24f * env + tp * 360f * env * 0.08f
                    stretch = sin(spinAngle * 2f) * 0.11f * env
                    wingSpeedMult = 1.8f
                    eyeMode = BeeEyeMode.HAPPY
                    mouthMode = BeeMouthMode.OPEN_HAPPY
                    antennaLagOffset = sin(spinAngle - 0.7f) * 5f * u
                }

                else -> {
                    // Trick 3: Gently lands and perches drowsily on rim of honey pot
                    val perch = sin(tp * PI.toFloat()).coerceIn(0f, 1f)
                    val smoothPerch = perch * perch * (3f - 2f * perch)
                    val targetX = potX - 3f * u
                    val targetY = potY - 19f * u
                    beeX = lerpFloat(beeX, targetX, smoothPerch)
                    beeY = lerpFloat(beeY, targetY, smoothPerch)
                    beeTilt = lerpFloat(beeTilt, -4f, smoothPerch)
                    stretch = -0.09f * smoothPerch * (1f - 0.4f * abs(sin(tp * PI.toFloat() * 2f)))
                    wingSpeedMult = lerpFloat(1f, 0.25f, smoothPerch)
                    eyeMode = if (smoothPerch > 0.55f) BeeEyeMode.DROWSY else BeeEyeMode.NEUTRAL
                    mouthMode = if (smoothPerch > 0.55f) BeeMouthMode.DROWSY else BeeMouthMode.SMILE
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

    // Mood & Trick Particles (fixed-size slots, zero allocations)
    when {
        state.mood == FreeDayCompanionMood.TRICK && state.activeTrickIndex % 4 == 1 && tp > 0.35f -> {
            drawHoneySplashDroplets(
                originX = potX,
                originY = potY - 12f * u,
                progress = ((tp - 0.35f) / 0.65f).coerceIn(0f, 1f),
                u = u
            )
        }

        state.mood == FreeDayCompanionMood.TRICK && state.activeTrickIndex % 4 == 2 -> {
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
