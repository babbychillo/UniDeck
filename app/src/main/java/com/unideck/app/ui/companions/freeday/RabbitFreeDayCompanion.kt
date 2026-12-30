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

private data class CrumbSlot(
    val angle: Float,
    val speed: Float,
    val radius: Float
)

private class RabbitRenderCache {
    val nosePath = Path()
    val mouthPath = Path()
    val browPath = Path()
    val carrotBodyPath = Path()
    val carrotLeavesPath = Path()
    val eyePath = Path()
    val fxPath = Path()

    val crumbSlots = Array(7) { i ->
        CrumbSlot(
            angle = -2.35f + (i / 6f) * 1.85f,
            speed = 0.72f + (i % 3) * 0.24f,
            radius = 1.9f + (i % 3) * 0.7f
        )
    }
}

private data class RabbitPalette(
    val furMain: Color,
    val furShade: Color,
    val earPink: Color,
    val ink: Color,
    val carrotOrange: Color,
    val carrotShade: Color,
    val carrotLeaf: Color,
    val goldenCarrot: Color,
    val goldenHighlight: Color,
    val moonGlow: Color,
    val pastelStar: Color,
    val warning: Color,
    val heart: Color,
    val isDark: Boolean
)

@Composable
fun RabbitFreeDayCompanionCanvas(
    state: FreeDayCompanionFrameState,
    onTap: () -> Unit,
    onPoseSample: (x: Float, y: Float, rotDeg: Float, stretch: Float) -> Unit = { _, _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnPoseSample by rememberUpdatedState(onPoseSample)
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f

    val palette = remember(cs.tertiary, cs.error, isDark) {
        RabbitPalette(
            furMain = if (isDark) Color(0xFFF6F2EC) else Color(0xFFFFFBF7),
            furShade = if (isDark) Color(0xFFE1D8CE) else Color(0xFFF1E6DC),
            earPink = lerp(Color(0xFFFFA6C4), cs.tertiary, 0.22f),
            ink = Color(0xFF2B2228),
            carrotOrange = Color(0xFFFF8A2B),
            carrotShade = Color(0xFFDF6A14),
            carrotLeaf = Color(0xFF4CAF50),
            goldenCarrot = Color(0xFFFFD056),
            goldenHighlight = Color(0xFFFFF0B8),
            moonGlow = Color(0xFFD9D6FF),
            pastelStar = Color(0xFFFFD3E6),
            warning = lerp(Color(0xFFFF7A45), cs.error, 0.35f),
            heart = Color(0xFFFF6B95),
            isDark = isDark
        )
    }
    val cache = remember { RabbitRenderCache() }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .semantics {
                role = Role.Button
                contentDescription = "Bunny companion"
            }
            .pointerInput(Unit) {
                detectTapGestures { currentOnTap() }
            }
    ) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        // Same visual scale as Cat, Penguin, and Fox
        val u = (76.dp.toPx() / 84f).coerceAtLeast(0.5f)
        val centerX = w * 0.5f
        val groundY = h * 0.84f
        val t = state.idleTimeSec
        val p = state.trickProgress.coerceIn(0f, 1f)
        val ap = state.apologyProgress.coerceIn(0f, 1f)

        var bodyX = 0f
        var bodyY = sin(t * 1.85f) * 1.3f
        var bodyRotDeg = 0f
        var stretch = sin(t * 1.85f) * 0.02f
        var leftEarDeg = sin(t * 1.5f) * 2.5f
        var rightEarDeg = sin(t * 1.5f - 0.5f) * 2.5f
        var earsHelicopterSpin = false
        var helicopterSpinDeg = 0f
        var earsOverFace = false
        var earShield = false
        var noseTwitch = if (state.isCalmIdle) sin(t * 5.2f) * 0.8f * maxOf(0f, sin(t * 0.9f)) else 0f
        var blushBoost = 0f
        var cheekPuff = 0f
        var eyeMode = 0 // 0=neutral, 1=happy(^ ^), 2=grumpy, 3=sparkle hero eyes
        var carrotMode = 0 // 0=resting, 1=munch, 2=hug defensive, 3=toss&catch, 4=golden hero hug
        var carrotTossY = 0f
        var carrotTossSpin = 0f
        var hindFootThumpY = 0f
        var hindKickDeg = 0f
        var crossedPaws = false

        var showCrumbs = false
        var showStars = false
        var showShockwave = false
        var shockwaveP = 0f
        var showAlert = false
        var showGrumpyCloud = false
        var showMoonlight = false
        var backFacing = false
        var peekTurnDeg = 0f
        var showForgiveHeart = false

        when (state.mood) {
            CompanionInteractionMood.CALM -> Unit

            CompanionInteractionMood.PLAYFUL -> {
                when (state.activeTrickIndex % 5) {
                    0 -> {
                        // Trick 0: Rapid Carrot Munch (fast nibbling + orange crumb sparkles + nose wiggle)
                        carrotMode = 1
                        val env = sin(p * PI.toFloat())
                        val chomp = abs(sin(p * PI.toFloat() * 7f))
                        stretch = -0.05f * chomp * env
                        noseTwitch = sin(p * 42f) * 2.2f * env
                        leftEarDeg = -6f * env + chomp * 4f
                        rightEarDeg = 6f * env - chomp * 4f
                        eyeMode = if (env > 0.35f) 1 else 0
                        showCrumbs = p in 0.14f..0.92f
                    }

                    1 -> {
                        // Trick 1: Helicopter Ears (ears spin rapidly lifting bunny briefly hovering!)
                        earsHelicopterSpin = true
                        val env = sin(p * PI.toFloat())
                        helicopterSpinDeg = p * 1800f
                        bodyY = -env * 28f
                        stretch = 0.08f * env
                        bodyRotDeg = sin(p * 4f * PI.toFloat()) * 5f * env
                        eyeMode = 1
                        hindKickDeg = sin(p * 18f) * 14f * env
                    }

                    2 -> {
                        // Trick 2: Happy Binky Hop (launches up, twists mid-air with kicking hind feet + pastel stars)
                        when {
                            p < 0.16f -> {
                                val c = p / 0.16f
                                stretch = -0.18f * sin(c * PI.toFloat() * 0.5f)
                                bodyY = 4f * c
                                leftEarDeg = -18f * c
                                rightEarDeg = 18f * c
                            }
                            p < 0.72f -> {
                                val air = (p - 0.16f) / 0.56f
                                val arc = sin(air * PI.toFloat())
                                bodyY = -arc * 36f
                                bodyRotDeg = sin(air * 2f * PI.toFloat()) * 22f
                                stretch = 0.15f * arc
                                hindKickDeg = sin(air * 16f) * 24f
                                leftEarDeg = -16f * arc
                                rightEarDeg = 16f * arc
                                eyeMode = 1
                                showStars = true
                            }
                            else -> {
                                val lp = (p - 0.72f) / 0.28f
                                stretch = -0.16f * sin(lp * PI.toFloat())
                                bodyY = 2.5f * sin(lp * PI.toFloat())
                            }
                        }
                    }

                    3 -> {
                        // Trick 3: Ear Peek-a-Boo (both ears flop over face, then spring open with rosy blush!)
                        if (p < 0.62f) {
                            earsOverFace = true
                            val c = sin((p / 0.62f) * PI.toFloat())
                            stretch = -0.07f * c
                            bodyY = 2f * c
                        } else {
                            val pop = (p - 0.62f) / 0.38f
                            val hop = sin(pop * PI.toFloat())
                            bodyY = -14f * hop
                            stretch = 0.12f * hop
                            leftEarDeg = -18f * hop
                            rightEarDeg = 18f * hop
                            blushBoost = hop
                            eyeMode = 1
                        }
                    }

                    else -> {
                        // Trick 4: Carrot Toss & Catch (flips carrot spinning high, catches cleanly with proud bounce)
                        carrotMode = 3
                        when {
                            p < 0.15f -> {
                                val c = p / 0.15f
                                stretch = -0.14f * sin(c * PI.toFloat() * 0.5f)
                                bodyY = 3f * c
                            }
                            p < 0.78f -> {
                                val air = (p - 0.15f) / 0.63f
                                val arc = sin(air * PI.toFloat())
                                carrotTossY = -44f * arc
                                carrotTossSpin = air * 540f
                                bodyRotDeg = -6f * arc
                                leftEarDeg = -10f * arc
                                rightEarDeg = 10f * arc
                            }
                            else -> {
                                val cp = (p - 0.78f) / 0.22f
                                val bounce = sin(cp * PI.toFloat())
                                stretch = 0.11f * bounce
                                bodyY = -7f * bounce
                                eyeMode = 1
                            }
                        }
                    }
                }
            }

            CompanionInteractionMood.HERO -> {
                // Moonlight Super-Binky: charge wiggle -> double-twist binky with pastel star arc & soft moonlit glow
                // -> lands hugging shimmering golden carrot with sparkling eyes!
                showMoonlight = true
                when {
                    p < 0.20f -> {
                        val c = p / 0.20f
                        stretch = -0.20f * sin(c * PI.toFloat() * 0.5f)
                        bodyY = 5f * c
                        leftEarDeg = -16f * c + sin(c * 28f) * 6f
                        rightEarDeg = 16f * c - sin(c * 28f) * 6f
                    }
                    p < 0.68f -> {
                        val air = (p - 0.20f) / 0.48f
                        val arc = sin(air * PI.toFloat())
                        bodyY = -arc * 44f
                        bodyRotDeg = air * 720f // double-twist binky!
                        stretch = 0.16f * arc
                        hindKickDeg = sin(air * 22f) * 26f
                        eyeMode = 3
                        showStars = true
                    }
                    else -> {
                        val lp = (p - 0.68f) / 0.32f
                        val bounce = sin(lp * PI.toFloat()) * (1f - lp * 0.55f)
                        stretch = -0.10f * bounce
                        carrotMode = 4 // hugs shimmering golden carrot!
                        eyeMode = 3
                        blushBoost = 0.85f
                    }
                }
            }

            CompanionInteractionMood.FRUSTRATED_1 -> {
                // Double Foot Thump: crosses paws, puffs cheeks, thumps twice with expanding ground shockwave rings + "!"
                crossedPaws = true
                cheekPuff = 1f
                eyeMode = 2
                leftEarDeg = -18f
                rightEarDeg = 18f
                val beat = (p * 2f) % 1f
                hindFootThumpY = -10f * sin(beat * PI.toFloat())
                stretch = -0.06f * (1f - sin(beat * PI.toFloat()))
                showShockwave = true
                shockwaveP = beat
                showAlert = true
            }

            CompanionInteractionMood.FRUSTRATED_2 -> {
                // Ear-Shield Shiver: pulls both ears down like armor while hugging carrot defensively + grumpy cloud
                earShield = true
                carrotMode = 2
                eyeMode = 2
                cheekPuff = 0.8f
                bodyX = sin(t * 48f) * 2.2f
                stretch = -0.09f
                bodyY = 2.5f
                showGrumpyCloud = true
            }

            CompanionInteractionMood.POUTING -> {
                backFacing = state.poutWeight > 0.35f
                leftEarDeg = -34f * state.poutWeight
                rightEarDeg = 34f * state.poutWeight
                bodyY += 2.5f * state.poutWeight
                showGrumpyCloud = state.poutWeight > 0.2f
            }

            CompanionInteractionMood.APOLOGY_FORGIVE -> {
                showForgiveHeart = true
                when {
                    ap < 0.35f -> {
                        backFacing = true
                        leftEarDeg = -20f
                        rightEarDeg = 20f
                        peekTurnDeg = (ap / 0.35f) * 14f
                    }
                    ap < 0.68f -> {
                        backFacing = false
                        peekTurnDeg = (1f - (ap - 0.35f) / 0.33f) * -14f
                        blushBoost = 0.7f
                    }
                    else -> {
                        val sp = (ap - 0.68f) / 0.32f
                        backFacing = false
                        bodyY -= 8f * sin(sp * PI.toFloat())
                        stretch = 0.11f * sin(sp * PI.toFloat())
                        eyeMode = 1
                        blushBoost = 0.9f
                    }
                }
            }
        }

        val bw = state.blendWeight
        val finalX = blendFromPrevious(state.blendFromX, bodyX, bw)
        val finalY = blendFromPrevious(state.blendFromY, bodyY, bw)
        val finalRot = blendFromPrevious(state.blendFromRotDeg, bodyRotDeg, bw) + peekTurnDeg
        val finalStretch = blendFromPrevious(state.blendFromStretch, stretch, bw)
        currentOnPoseSample(finalX, finalY, finalRot, finalStretch)

        val scaleY = volumePreservingScaleY(finalStretch)
        val scaleX = volumePreservingScaleX(finalStretch)

        // 1. Soft Moonlight glow & pastel star arc (Hero ONLY - unique to Bunny!)
        if (showMoonlight) {
            val env = sin(p * PI.toFloat()).coerceIn(0f, 1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.moonGlow.copy(alpha = 0.34f * env),
                        palette.pastelStar.copy(alpha = 0.12f * env),
                        Color.Transparent
                    ),
                    center = Offset(centerX, groundY - 46f * u),
                    radius = 68f * u
                ),
                radius = 68f * u,
                center = Offset(centerX, groundY - 46f * u)
            )
            // Soft crescent moon accent above right shoulder
            val moonPos = Offset(centerX + 38f * u, groundY - 68f * u)
            drawCircle(palette.moonGlow.copy(alpha = 0.85f * env), radius = 10f * u, center = moonPos)
            drawCircle(
                color = if (palette.isDark) Color(0xFF1A1C28) else Color(0xFFF3F0FF),
                radius = 8.4f * u,
                center = Offset(moonPos.x + 3.8f * u, moonPos.y - 2.2f * u)
            )
        }

        // 2. Diffused ground shadow
        val heightRatio = (-finalY / 44f).coerceIn(0f, 1f)
        drawSoftGroundShadow(
            center = Offset(centerX + finalX * u, groundY + 1.5f * u),
            halfWidth = 28f * u * (1f - heightRatio * 0.35f),
            halfHeight = 6.2f * u * (1f - heightRatio * 0.25f),
            isDark = palette.isDark,
            alphaScale = 1f - heightRatio * 0.45f
        )

        // 3. Expanding shockwave rings for Double Foot Thump
        if (showShockwave) {
            val ringAlpha = (1f - shockwaveP).coerceIn(0f, 1f) * 0.72f
            val rx = (14f + shockwaveP * 28f) * u
            val ry = (3.5f + shockwaveP * 6f) * u
            drawOval(
                color = palette.warning.copy(alpha = ringAlpha),
                topLeft = Offset(centerX + 10f * u - rx, groundY - ry),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(width = 2.0f * u)
            )
        }

        // 4. Bunny character + Carrot prop
        translate(left = centerX + finalX * u, top = groundY + finalY * u) {
            scale(scaleX = u * scaleX, scaleY = u * scaleY, pivot = Offset.Zero) {
                rotate(degrees = finalRot, pivot = Offset(0f, -24f)) {
                    if (backFacing) {
                        drawBunnyBackView(palette, leftEarDeg, rightEarDeg, t)
                    } else {
                        // Cotton tail
                        rotate(degrees = sin(t * 3.2f) * 5f, pivot = Offset(-18f, -15f)) {
                            drawCircle(palette.furMain, radius = 7.5f, center = Offset(-22f, -15f))
                            drawCircle(palette.ink, radius = 7.5f, center = Offset(-22f, -15f), style = Stroke(width = 2.0f))
                        }

                        // Hind feet (kicking on binky / thumping on FRUSTRATED_1)
                        rotate(degrees = -hindKickDeg, pivot = Offset(-12f, -8f)) {
                            drawOval(palette.furShade, topLeft = Offset(-20f, -10f), size = Size(16f, 9f))
                            drawOval(palette.ink, topLeft = Offset(-20f, -10f), size = Size(16f, 9f), style = Stroke(width = 2.0f))
                        }
                        rotate(degrees = hindKickDeg, pivot = Offset(12f, -8f)) {
                            drawOval(palette.furMain, topLeft = Offset(4f, -10f + hindFootThumpY), size = Size(16f, 9f))
                            drawOval(palette.ink, topLeft = Offset(4f, -10f + hindFootThumpY), size = Size(16f, 9f), style = Stroke(width = 2.0f))
                        }

                        // Body
                        drawOval(palette.furMain, topLeft = Offset(-20f, -34f), size = Size(40f, 31f))
                        drawOval(palette.furShade, topLeft = Offset(-12f, -27f), size = Size(24f, 21f))
                        drawOval(palette.ink, topLeft = Offset(-20f, -34f), size = Size(40f, 31f), style = Stroke(width = 2.35f))

                        // Long ears behind head (normal or helicopter spinning!)
                        if (earsHelicopterSpin) {
                            rotate(degrees = helicopterSpinDeg, pivot = Offset(-7f, -56f)) {
                                drawOval(palette.furMain, topLeft = Offset(-13.5f, -82f), size = Size(12.5f, 28f))
                                drawOval(palette.earPink, topLeft = Offset(-10.5f, -77f), size = Size(6.5f, 19f))
                                drawOval(palette.ink, topLeft = Offset(-13.5f, -82f), size = Size(12.5f, 28f), style = Stroke(width = 2.0f))
                            }
                            rotate(degrees = -helicopterSpinDeg, pivot = Offset(7f, -56f)) {
                                drawOval(palette.furMain, topLeft = Offset(1f, -82f), size = Size(12.5f, 28f))
                                drawOval(palette.earPink, topLeft = Offset(4f, -77f), size = Size(6.5f, 19f))
                                drawOval(palette.ink, topLeft = Offset(1f, -82f), size = Size(12.5f, 28f), style = Stroke(width = 2.0f))
                            }
                        } else if (!earsOverFace && !earShield) {
                            rotate(degrees = -9f + leftEarDeg, pivot = Offset(-9f, -53f)) {
                                drawOval(palette.furMain, topLeft = Offset(-16f, -80f), size = Size(13f, 30f))
                                drawOval(palette.earPink, topLeft = Offset(-13f, -75f), size = Size(7f, 21f))
                                drawOval(palette.ink, topLeft = Offset(-16f, -80f), size = Size(13f, 30f), style = Stroke(width = 2.2f))
                            }
                            rotate(degrees = 9f + rightEarDeg, pivot = Offset(9f, -53f)) {
                                drawOval(palette.furMain, topLeft = Offset(3f, -80f), size = Size(13f, 30f))
                                drawOval(palette.earPink, topLeft = Offset(6f, -75f), size = Size(7f, 21f))
                                drawOval(palette.ink, topLeft = Offset(3f, -80f), size = Size(13f, 30f), style = Stroke(width = 2.2f))
                            }
                        }

                        // Head
                        drawOval(palette.furMain, topLeft = Offset(-21f, -59f), size = Size(42f, 33f))
                        drawOval(palette.ink, topLeft = Offset(-21f, -59f), size = Size(42f, 33f), style = Stroke(width = 2.3f))

                        // Cheeks
                        val cr = 3.6f + cheekPuff * 1.5f + blushBoost * 1.0f
                        val cc = if (eyeMode == 2) palette.warning.copy(alpha = 0.42f) else palette.earPink.copy(alpha = 0.52f + blushBoost * 0.25f)
                        drawCircle(cc, radius = cr, center = Offset(-13f, -38f))
                        drawCircle(cc, radius = cr, center = Offset(13f, -38f))

                        // Eyes
                        drawRabbitEyes(cache, palette, eyeMode, state.blinkAmount)

                        // Nose & Whiskers
                        val nx = noseTwitch
                        cache.nosePath.apply {
                            reset()
                            moveTo(-2.6f + nx, -39.5f)
                            lineTo(2.6f + nx, -39.5f)
                            lineTo(nx, -36.5f)
                            close()
                        }
                        drawPath(cache.nosePath, color = palette.earPink)
                        drawPath(cache.nosePath, color = palette.ink, style = Stroke(width = 1.4f, join = StrokeJoin.Round))

                        // Mouth
                        cache.mouthPath.apply {
                            reset()
                            when {
                                eyeMode == 2 -> {
                                    moveTo(-4.2f, -32.8f)
                                    quadraticTo(0f, -35.2f, 4.2f, -32.8f)
                                }
                                carrotMode == 1 -> {
                                    moveTo(-3.8f, -34.2f)
                                    quadraticTo(0f, -30.2f, 3.8f, -34.2f)
                                }
                                else -> {
                                    moveTo(-4.4f, -34f)
                                    cubicTo(-2.2f, -31.5f, -0.5f, -31.5f, 0f, -34f)
                                    cubicTo(0.5f, -31.5f, 2.2f, -31.5f, 4.4f, -34f)
                                }
                            }
                        }
                        drawPath(cache.mouthPath, color = palette.ink, style = Stroke(width = 1.85f, cap = StrokeCap.Round, join = StrokeJoin.Round))

                        // Ears folded forward (Peek-a-boo OR defensive Ear-Shield!)
                        if (earsOverFace || earShield) {
                            val angle = if (earShield) 152f else 132f
                            rotate(degrees = -angle, pivot = Offset(-11f, -53f)) {
                                drawOval(palette.furMain, topLeft = Offset(-17.5f, -80f), size = Size(13f, 29f))
                                drawOval(palette.earPink, topLeft = Offset(-14.5f, -75f), size = Size(7f, 20f))
                                drawOval(palette.ink, topLeft = Offset(-17.5f, -80f), size = Size(13f, 29f), style = Stroke(width = 2.2f))
                            }
                            rotate(degrees = angle, pivot = Offset(11f, -53f)) {
                                drawOval(palette.furMain, topLeft = Offset(4.5f, -80f), size = Size(13f, 29f))
                                drawOval(palette.earPink, topLeft = Offset(7.5f, -75f), size = Size(7f, 20f))
                                drawOval(palette.ink, topLeft = Offset(4.5f, -80f), size = Size(13f, 29f), style = Stroke(width = 2.2f))
                            }
                        }

                        // Carrot Prop (normal, munch, defensive hug, tossed, or shimmering golden hero carrot!)
                        when (carrotMode) {
                            1 -> {
                                val nb = sin(p * PI.toFloat() * 10f) * 2.0f
                                rotate(degrees = -52f + nb, pivot = Offset(10f, -26f)) {
                                    drawCarrot(cache, Offset(12f, -34f), palette, golden = false)
                                }
                            }
                            2 -> {
                                rotate(degrees = -14f, pivot = Offset(2f, -20f)) {
                                    drawCarrot(cache, Offset(4f, -29f), palette, golden = false)
                                }
                            }
                            3 -> {
                                rotate(degrees = carrotTossSpin, pivot = Offset(14f, -18f + carrotTossY)) {
                                    drawCarrot(cache, Offset(14f, -28f + carrotTossY), palette, golden = false)
                                }
                            }
                            4 -> {
                                rotate(degrees = -18f, pivot = Offset(0f, -20f)) {
                                    drawCarrot(cache, Offset(0f, -31f), palette, golden = true)
                                }
                                drawFourPointStar(Offset(-14f, -34f), 4.2f, palette.goldenHighlight, cache.fxPath)
                                drawFourPointStar(Offset(15f, -26f), 3.4f, palette.goldenHighlight, cache.fxPath)
                            }
                            else -> {
                                rotate(degrees = 20f + sin(t * 2.2f) * 4f, pivot = Offset(28f, -15f)) {
                                    drawCarrot(cache, Offset(28f, -26f), palette, golden = false)
                                }
                            }
                        }

                        // Front paws (normal or crossed sassy pose)
                        val py = if (carrotMode > 0) -24f else -20f
                        val lx = if (crossedPaws) -7.5f else -12f
                        val rx = if (crossedPaws) -1.5f else 2.5f
                        drawOval(palette.furMain, topLeft = Offset(lx, py), size = Size(9.5f, 7f))
                        drawOval(palette.ink, topLeft = Offset(lx, py), size = Size(9.5f, 7f), style = Stroke(width = 1.9f))
                        drawOval(palette.furMain, topLeft = Offset(rx, py), size = Size(9.5f, 7f))
                        drawOval(palette.ink, topLeft = Offset(rx, py), size = Size(9.5f, 7f), style = Stroke(width = 1.9f))
                    }
                }

                // 5. Particles & badges
                if (showCrumbs) {
                    val ct = (p - 0.14f) / 0.78f
                    for (i in cache.crumbSlots.indices) {
                        val slot = cache.crumbSlots[i]
                        val lt = ((ct * 1.45f) - (i % 3) * 0.14f).coerceIn(0f, 1f)
                        if (lt > 0f && lt < 1f) {
                            val d = lt * 24f * slot.speed
                            drawCircle(
                                color = palette.carrotOrange.copy(alpha = 1f - lt),
                                radius = slot.radius * (1f - lt * 0.35f),
                                center = Offset(2f + cos(slot.angle) * d, -34f + sin(slot.angle) * d + lt * lt * 12f)
                            )
                        }
                    }
                }

                if (showStars) {
                    val sa = sin(p * PI.toFloat()).coerceIn(0f, 1f)
                    for (i in 0 until 5) {
                        val ang = -PI.toFloat() * 0.85f + i * (PI.toFloat() * 0.42f)
                        val r = 34f + (i % 2) * 8f
                        drawFourPointStar(
                            center = Offset(cos(ang) * r, -36f + sin(ang) * r * 0.75f),
                            radius = (4.2f - (i % 2) * 1.0f) * sa,
                            color = (if (i % 2 == 0) palette.pastelStar else palette.moonGlow).copy(alpha = sa),
                            path = cache.fxPath
                        )
                    }
                }

                if (showAlert) {
                    drawAlertExclamation(
                        center = Offset(26f, -68f),
                        u = 1.05f,
                        color = palette.warning,
                        outlineColor = palette.ink,
                        bob = sin(t * 14f) * 2f
                    )
                }

                if (showGrumpyCloud) {
                    drawGrumpyCloud(
                        center = Offset(0f, -84f),
                        u = 1.15f,
                        timeSec = t,
                        isDark = palette.isDark,
                        tintColor = palette.moonGlow,
                        alpha = if (state.mood == CompanionInteractionMood.POUTING) state.poutWeight else 0.92f
                    )
                }

                if (showForgiveHeart) {
                    val ha = sin(ap * PI.toFloat()).coerceIn(0f, 1f)
                    drawTinyHeartShape(
                        center = Offset(0f, -76f - ap * 18f),
                        size = 5.0f + ha * 1.5f,
                        color = palette.heart.copy(alpha = ha),
                        path = cache.fxPath
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawBunnyBackView(
    palette: RabbitPalette,
    leftEarDeg: Float,
    rightEarDeg: Float,
    timeSec: Float
) {
    rotate(degrees = -12f + leftEarDeg, pivot = Offset(-9f, -53f)) {
        drawOval(palette.furMain, topLeft = Offset(-16f, -79f), size = Size(13f, 29f))
        drawOval(palette.ink, topLeft = Offset(-16f, -79f), size = Size(13f, 29f), style = Stroke(width = 2.2f))
    }
    rotate(degrees = 12f + rightEarDeg, pivot = Offset(9f, -53f)) {
        drawOval(palette.furMain, topLeft = Offset(3f, -79f), size = Size(13f, 29f))
        drawOval(palette.ink, topLeft = Offset(3f, -79f), size = Size(13f, 29f), style = Stroke(width = 2.2f))
    }
    drawOval(palette.furMain, topLeft = Offset(-20f, -34f), size = Size(40f, 31f))
    drawOval(palette.ink, topLeft = Offset(-20f, -34f), size = Size(40f, 31f), style = Stroke(width = 2.3f))
    drawOval(palette.furMain, topLeft = Offset(-21f, -59f), size = Size(42f, 33f))
    drawOval(palette.ink, topLeft = Offset(-21f, -59f), size = Size(42f, 33f), style = Stroke(width = 2.3f))
    // Fluffy cotton tail centered on the back!
    val wiggle = sin(timeSec * 1.8f) * 1.0f
    drawCircle(palette.furMain, radius = 8.4f, center = Offset(wiggle, -12f))
    drawCircle(palette.ink, radius = 8.4f, center = Offset(wiggle, -12f), style = Stroke(width = 2.1f))
}

private fun DrawScope.drawRabbitEyes(
    cache: RabbitRenderCache,
    palette: RabbitPalette,
    mode: Int,
    blink: Float
) {
    val left = Offset(-8.5f, -43.5f)
    val right = Offset(8.5f, -43.5f)
    val r = 3.1f

    when (mode) {
        1 -> {
            for (c in 0..1) {
                val pt = if (c == 0) left else right
                cache.eyePath.reset()
                cache.eyePath.moveTo(pt.x - r, pt.y + 1f)
                cache.eyePath.quadraticTo(pt.x, pt.y - r * 1.15f, pt.x + r, pt.y + 1f)
                drawPath(cache.eyePath, color = palette.ink, style = Stroke(width = 2.1f, cap = StrokeCap.Round))
            }
        }
        2 -> {
            for (c in 0..1) {
                val pt = if (c == 0) left else right
                drawOval(palette.ink, topLeft = Offset(pt.x - r, pt.y - 1.4f), size = Size(r * 2f, 2.8f))
            }
            cache.browPath.apply {
                reset()
                moveTo(-13.5f, -49f)
                lineTo(-5.5f, -46f)
                moveTo(13.5f, -49f)
                lineTo(5.5f, -46f)
            }
            drawPath(cache.browPath, color = palette.ink, style = Stroke(width = 2.1f, cap = StrokeCap.Round))
        }
        3 -> {
            // Sparkling hero eyes
            for (c in 0..1) {
                val pt = if (c == 0) left else right
                drawCircle(palette.ink, radius = r * 1.12f, center = pt)
                drawFourPointStar(Offset(pt.x - 0.8f, pt.y - 0.8f), 1.9f, palette.goldenHighlight, cache.fxPath)
            }
        }
        else -> {
            if (blink > 0.65f) {
                drawLine(palette.ink, Offset(left.x - r, left.y), Offset(left.x + r, left.y), strokeWidth = 2.0f, cap = StrokeCap.Round)
                drawLine(palette.ink, Offset(right.x - r, right.y), Offset(right.x + r, right.y), strokeWidth = 2.0f, cap = StrokeCap.Round)
            } else {
                drawCircle(palette.ink, radius = r, center = left)
                drawCircle(Color.White, radius = r * 0.36f, center = Offset(left.x - 0.9f, left.y - 0.9f))
                drawCircle(palette.ink, radius = r, center = right)
                drawCircle(Color.White, radius = r * 0.36f, center = Offset(right.x - 0.9f, right.y - 0.9f))
            }
        }
    }
}

private fun DrawScope.drawCarrot(
    cache: RabbitRenderCache,
    origin: Offset,
    palette: RabbitPalette,
    golden: Boolean
) {
    val ox = origin.x
    val oy = origin.y
    val bodyColor = if (golden) palette.goldenCarrot else palette.carrotOrange
    val shadeColor = if (golden) Color(0xFFE5A424) else palette.carrotShade

    cache.carrotLeavesPath.apply {
        reset()
        moveTo(ox, oy)
        cubicTo(ox - 4f, oy - 7f, ox - 6f, oy - 6f, ox - 2.5f, oy + 0.5f)
        moveTo(ox, oy)
        cubicTo(ox, oy - 8.5f, ox + 3f, oy - 8.5f, ox + 1.5f, oy + 0.2f)
        moveTo(ox + 0.8f, oy + 0.5f)
        cubicTo(ox + 5.5f, oy - 5.5f, ox + 7.5f, oy - 3.5f, ox + 2.5f, oy + 1.5f)
    }
    drawPath(cache.carrotLeavesPath, color = palette.carrotLeaf, style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))

    cache.carrotBodyPath.apply {
        reset()
        moveTo(ox - 4.8f, oy + 1.5f)
        cubicTo(ox - 4.5f, oy - 0.5f, ox + 4.5f, oy - 0.5f, ox + 4.8f, oy + 1.5f)
        lineTo(ox + 1.2f, oy + 21.5f)
        cubicTo(ox + 0.6f, oy + 23.3f, ox - 0.6f, oy + 23.3f, ox - 1.2f, oy + 21.5f)
        close()
    }
    drawPath(cache.carrotBodyPath, color = bodyColor)
    drawLine(shadeColor.copy(alpha = 0.6f), Offset(ox + 1.5f, oy + 3f), Offset(ox + 0.4f, oy + 19f), strokeWidth = 2.0f, cap = StrokeCap.Round)
    drawPath(cache.carrotBodyPath, color = palette.ink, style = Stroke(width = 2.0f, join = StrokeJoin.Round))
    if (golden) {
        drawLine(palette.goldenHighlight.copy(alpha = 0.85f), Offset(ox - 2f, oy + 4f), Offset(ox - 0.8f, oy + 14f), strokeWidth = 1.6f, cap = StrokeCap.Round)
    }
}
