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
import androidx.compose.ui.geometry.CornerRadius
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

private const val TWO_PI = (2.0 * PI).toFloat()

private class PenguinRenderCache {
    val bodyPath = Path()
    val bellyPath = Path()
    val leftFlipperPath = Path()
    val rightFlipperPath = Path()
    val leftFootPath = Path()
    val rightFootPath = Path()
    val scarfTailPath = Path()
    val beakPath = Path()
    val eyePath = Path()
    val notePath = Path()
    val steamPath = Path()
    val auroraPath = Path()
    val fxPath = Path()
}

private data class PenguinPalette(
    val coat: Color,
    val coatShade: Color,
    val belly: Color,
    val beak: Color,
    val blush: Color,
    val ink: Color,
    val scarfMain: Color,
    val scarfStripe: Color,
    val headphoneBand: Color,
    val headphoneCup: Color,
    val headphoneGlow: Color,
    val mugBody: Color,
    val mugCocoa: Color,
    val auroraTeal: Color,
    val auroraViolet: Color,
    val iceSparkle: Color,
    val warning: Color,
    val heart: Color,
    val isDark: Boolean
)

@Composable
fun PenguinFreeDayCompanionCanvas(
    state: FreeDayCompanionFrameState,
    onTap: () -> Unit,
    onPoseSample: (x: Float, y: Float, rotDeg: Float, stretch: Float) -> Unit = { _, _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnPoseSample by rememberUpdatedState(onPoseSample)
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f

    val palette = remember(cs.primary, cs.secondary, cs.error, isDark) {
        PenguinPalette(
            coat = Color(0xFF2D394E),
            coatShade = Color(0xFF222B3B),
            belly = Color(0xFFFDFEFE),
            beak = Color(0xFFFFA024),
            blush = Color(0xFFFF8FA3),
            ink = Color(0xFF171E2B),
            scarfMain = lerp(Color(0xFFE63946), cs.primary, 0.22f),
            scarfStripe = Color(0xFFFFE066),
            headphoneBand = Color(0xFF475569),
            headphoneCup = lerp(Color(0xFF5CE1E6), cs.secondary, 0.35f),
            headphoneGlow = Color(0xFF7EF0F5),
            mugBody = lerp(Color(0xFFF4EFE6), cs.primaryContainer, 0.12f),
            mugCocoa = Color(0xFF7C4D33),
            auroraTeal = Color(0xFF3EF2C8),
            auroraViolet = Color(0xFFA78BFA),
            iceSparkle = Color(0xFFBAE6FD),
            warning = lerp(Color(0xFFFF7A45), cs.error, 0.35f),
            heart = Color(0xFFFF6B95),
            isDark = isDark
        )
    }
    val cache = remember { PenguinRenderCache() }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .semantics {
                role = Role.Button
                contentDescription = "Penguin lo-fi companion"
            }
            .pointerInput(Unit) {
                detectTapGestures { currentOnTap() }
            }
    ) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        val u = (76.dp.toPx() / 72f).coerceAtLeast(0.5f)
        val centerX = w * 0.5f
        val groundY = h * 0.80f
        val t = state.idleTimeSec
        val p = state.trickProgress.coerceIn(0f, 1f)
        val ap = state.apologyProgress.coerceIn(0f, 1f)

        var bodyX = 0f
        var bodyY = sin(t * 1.75f) * 1.2f
        var bodyRotDeg = sin(t * 1.3f) * 2.4f
        var stretch = sin(t * 1.75f) * 0.018f
        var scaleTurnX = 1f
        var leftFlapDeg = sin(t * 2.0f) * 3f
        var rightFlapDeg = -sin(t * 2.0f) * 3f
        var scarfLagDeg = sin(t * 1.7f - 0.6f) * 4f
        var eyeMode = 0 // 0=neutral, 1=happy(^ ^), 2=deadpan, 3=wink
        var headphoneLiftLeft = 0f
        var headphoneClamp = 0f
        var mugLiftY = 0f
        var mugTiltDeg = 0f
        var mugClose = 0f

        var showNotes = false
        var notesFrozen = false
        var showSteam = true
        var showSnowflake = false
        var showIceSpray = false
        var showAncShield = false
        var showAurora = false
        var showShades = false
        var showAlert = false
        var backFacing = false
        var peekTurnDeg = 0f
        var showForgiveHeart = false

        when (state.mood) {
            CompanionInteractionMood.CALM -> {
                if (state.isCalmIdle) {
                    bodyRotDeg = sin(t * 1.0f) * 3.0f
                }
            }

            CompanionInteractionMood.PLAYFUL -> {
                when (state.activeTrickIndex % 5) {
                    0 -> {
                        // Trick 0: Lo-Fi Head Bob (rhythmic bob + floating music notes + fluttering scarf)
                        val beat = sin(p * TWO_PI * 3f)
                        bodyY = -abs(beat) * 4.2f
                        stretch = -0.08f * (1f - abs(beat)) + 0.04f * abs(beat)
                        bodyRotDeg = beat * 6.5f
                        scarfLagDeg = sin(p * TWO_PI * 3f - 0.8f) * 16f
                        leftFlapDeg = 8f + beat * 12f
                        rightFlapDeg = -8f - beat * 12f
                        eyeMode = 1
                        showNotes = true
                    }

                    1 -> {
                        // Trick 1: Warm Mug Sip (lifts mug, cozy steam wisps rise, happy closed eyes)
                        val lift = sin(p * PI.toFloat())
                        mugLiftY = -18f * lift
                        mugTiltDeg = -28f * lift
                        mugClose = lift
                        stretch = -0.05f * lift
                        bodyRotDeg = -6f * lift
                        eyeMode = if (lift > 0.25f) 1 else 0
                        showSteam = true
                    }

                    2 -> {
                        // Trick 2: Waddle Twirl (joyful 360 spin, flapping flippers, trailing scarf)
                        val env = sin(p * PI.toFloat())
                        scaleTurnX = cos(p * TWO_PI)
                        if (abs(scaleTurnX) < 0.2f) scaleTurnX = if (scaleTurnX >= 0f) 0.2f else -0.2f
                        bodyY = -env * 10f
                        leftFlapDeg = -28f * env
                        rightFlapDeg = 28f * env
                        scarfLagDeg = sin(p * TWO_PI * 2f) * 34f
                        eyeMode = 1
                    }

                    3 -> {
                        // Trick 3: Belly Slide Loop (drops onto belly, glides with ice sparkles, pops back)
                        if (p < 0.16f) {
                            val c = p / 0.16f
                            stretch = -0.14f * c
                            bodyRotDeg = 18f * c
                        } else if (p < 0.72f) {
                            val sp = (p - 0.16f) / 0.56f
                            val slide = sin(sp * PI.toFloat())
                            bodyX = sin(sp * TWO_PI) * 24f
                            bodyY = 8f
                            bodyRotDeg = 76f
                            stretch = 0.08f * slide
                            scarfLagDeg = -32f * slide
                            leftFlapDeg = -28f
                            rightFlapDeg = 18f
                            eyeMode = 1
                            showIceSpray = true
                        } else {
                            val rp = (p - 0.72f) / 0.28f
                            bodyRotDeg = 76f * (1f - rp)
                            bodyY = 8f * (1f - rp)
                            stretch = 0.09f * sin(rp * PI.toFloat())
                            eyeMode = 1
                        }
                    }

                    else -> {
                        // Trick 4: Snowflake Catch (tilts up, catches snowflake on beak, tiny shimmer)
                        val env = sin(p * PI.toFloat())
                        bodyRotDeg = -10f * env
                        stretch = 0.08f * env
                        leftFlapDeg = -16f * env
                        rightFlapDeg = 16f * env
                        showSnowflake = true
                        eyeMode = if (p > 0.62f) 1 else 0
                    }
                }
            }

            CompanionInteractionMood.HERO -> {
                // Aurora Lo-Fi Drop: northern lights ribbons + mini EQ bars + beat groove + scarf whip + shades salute
                showAurora = true
                showNotes = true
                when {
                    p < 0.30f -> {
                        val b = sin((p / 0.30f) * TWO_PI * 2f)
                        bodyY = -abs(b) * 4f
                        stretch = -0.06f * (1f - abs(b))
                        bodyRotDeg = b * 6f
                        leftFlapDeg = 14f * b
                        rightFlapDeg = -14f * b
                    }
                    p < 0.68f -> {
                        val gp = (p - 0.30f) / 0.38f
                        val drop = sin(gp * TWO_PI * 2.5f)
                        bodyY = -abs(drop) * 12f
                        stretch = 0.12f * abs(drop)
                        bodyRotDeg = drop * 11f
                        scarfLagDeg = -drop * 38f
                        leftFlapDeg = -32f * abs(drop)
                        rightFlapDeg = 32f * abs(drop)
                        eyeMode = 1
                    }
                    else -> {
                        val fp = (p - 0.68f) / 0.32f
                        val settle = sin(fp * PI.toFloat())
                        stretch = 0.05f * settle
                        rightFlapDeg = -38f * settle // cool flipper salute
                        showShades = true
                    }
                }
            }

            CompanionInteractionMood.FRUSTRATED_1 -> {
                // One-Ear Lift & Deadpan Stare: pulls one cup off, raised brow + "!", frozen falling notes
                headphoneLiftLeft = 1f
                eyeMode = 2
                leftFlapDeg = -28f
                bodyX = sin(t * 36f) * 1.1f
                showNotes = true
                notesFrozen = true
                showAlert = true
            }

            CompanionInteractionMood.FRUSTRATED_2 -> {
                // ANC Max Bubble: clamps both headphones tight + translucent noise-cancelling ring + ANC: MAX pill
                headphoneClamp = 1f
                leftFlapDeg = -32f
                rightFlapDeg = 32f
                eyeMode = 2
                bodyX = sin(t * 42f) * 0.9f
                showAncShield = true
            }

            CompanionInteractionMood.POUTING -> {
                backFacing = state.poutWeight > 0.35f
                bodyY += 2f * state.poutWeight
                leftFlapDeg = 8f * state.poutWeight
                rightFlapDeg = -8f * state.poutWeight
                scarfLagDeg = -6f * state.poutWeight
                showSteam = false
            }

            CompanionInteractionMood.APOLOGY_FORGIVE -> {
                showForgiveHeart = true
                when {
                    ap < 0.35f -> {
                        backFacing = true
                        peekTurnDeg = (ap / 0.35f) * 12f
                    }
                    ap < 0.68f -> {
                        backFacing = false
                        peekTurnDeg = (1f - (ap - 0.35f) / 0.33f) * -12f
                        eyeMode = 3
                    }
                    else -> {
                        val sp = (ap - 0.68f) / 0.32f
                        backFacing = false
                        bodyY -= 5f * sin(sp * PI.toFloat())
                        stretch = 0.09f * sin(sp * PI.toFloat())
                        eyeMode = 1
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
        val scaleX = volumePreservingScaleX(finalStretch) * scaleTurnX

        // 1. Aurora northern-lights ribbons & mini EQ bars (behind penguin during Hero!)
        if (showAurora) {
            val env = sin(p * PI.toFloat()).coerceIn(0f, 1f)
            drawAuroraAndEq(
                cache = cache,
                palette = palette,
                centerX = centerX,
                groundY = groundY,
                u = u,
                timeSec = t,
                progress = p,
                alpha = env
            )
        }

        // 2. Soft ground shadow
        val liftRatio = (abs(finalY) / 36f).coerceIn(0f, 1f)
        drawSoftGroundShadow(
            center = Offset(centerX + finalX * u, groundY + 3.5f * u),
            halfWidth = 30f * u * (1f - liftRatio * 0.32f),
            halfHeight = 5.5f * u * (1f - liftRatio * 0.25f),
            isDark = palette.isDark,
            alphaScale = 1f - liftRatio * 0.42f
        )

        // 3. Penguin body + headphones + scarf + warm mug
        translate(left = centerX + finalX * u, top = groundY + finalY * u) {
            scale(scaleX = scaleX, scaleY = scaleY, pivot = Offset.Zero) {
                rotate(degrees = finalRot, pivot = Offset(0f, -14f * u)) {
                    if (backFacing) {
                        drawPenguinBackView(cache, palette, u, scarfLagDeg, leftFlapDeg, rightFlapDeg)
                    } else {
                        drawPenguinFrontView(
                            cache = cache,
                            palette = palette,
                            u = u,
                            leftFlapDeg = leftFlapDeg,
                            rightFlapDeg = rightFlapDeg,
                            scarfLagDeg = scarfLagDeg,
                            eyeMode = eyeMode,
                            blink = state.blinkAmount,
                            headphoneLiftLeft = headphoneLiftLeft,
                            headphoneClamp = headphoneClamp,
                            showShades = showShades,
                            shadesProgress = ((p - 0.68f) / 0.32f).coerceIn(0f, 1f)
                        )

                        // Warm mug prop held smoothly on right side
                        val mugX = (25f - mugClose * 17f) * u
                        val mugY = (-12f + mugLiftY) * u
                        drawWarmMug(
                            cache = cache,
                            palette = palette,
                            center = Offset(mugX, mugY),
                            u = u,
                            tiltDeg = mugTiltDeg,
                            timeSec = t,
                            showSteam = showSteam
                        )
                    }
                }
            }

            // 4. FX & Badges (drawn upright relative to penguin center)
            if (showNotes) {
                drawFloatingMusicNotes(
                    cache = cache,
                    color = palette.headphoneGlow,
                    origin = Offset(20f * u, -48f * u),
                    u = u,
                    timeSec = t,
                    frozen = notesFrozen
                )
            }

            if (showSnowflake) {
                val landT = p.coerceIn(0f, 1f)
                val sx = sin(landT * 5f) * 6f * (1f - landT) * u
                val sy = (-74f + landT * 46f) * u
                drawSnowflakeGlyph(Offset(sx, sy), 5.2f * u, palette.iceSparkle, cache.fxPath)
                if (landT > 0.72f) {
                    val sa = sin(((landT - 0.72f) / 0.28f) * PI.toFloat()).coerceIn(0f, 1f)
                    drawFourPointStar(Offset(sx + 8f * u, sy - 6f * u), 4.0f * u * sa, palette.iceSparkle.copy(alpha = sa), cache.fxPath)
                }
            }

            if (showIceSpray) {
                for (i in 0 until 6) {
                    val ip = (p * 2.2f + i * 0.16f) % 1f
                    drawFourPointStar(
                        center = Offset((-18f - ip * 20f) * u, (-2f - sin(ip * PI.toFloat()) * 14f) * u),
                        radius = (2.6f + (i % 2) * 1.1f) * u * (1f - ip * 0.5f),
                        color = palette.iceSparkle.copy(alpha = (1f - ip) * 0.9f),
                        path = cache.fxPath
                    )
                }
            }

            if (showAncShield) {
                val pulse = 1f + sin(t * 7f) * 0.04f
                val r = 36f * u * pulse
                drawCircle(
                    color = palette.headphoneCup.copy(alpha = 0.14f),
                    radius = r,
                    center = Offset(0f, -27f * u)
                )
                drawCircle(
                    color = palette.headphoneGlow.copy(alpha = 0.78f),
                    radius = r,
                    center = Offset(0f, -27f * u),
                    style = Stroke(width = 2.0f * u)
                )
                // Sleek ANC: MAX pill badge at top of shield
                val pillW = 34f * u
                val pillH = 10.5f * u
                drawRoundRect(
                    color = Color(0xFF1F2A3E),
                    topLeft = Offset(-pillW * 0.5f, -69f * u),
                    size = Size(pillW, pillH),
                    cornerRadius = CornerRadius(pillH * 0.5f, pillH * 0.5f)
                )
                drawRoundRect(
                    color = palette.headphoneGlow.copy(alpha = 0.85f),
                    topLeft = Offset(-pillW * 0.5f, -69f * u),
                    size = Size(pillW, pillH),
                    cornerRadius = CornerRadius(pillH * 0.5f, pillH * 0.5f),
                    style = Stroke(width = 1.2f * u)
                )
                // Minimal sound-wave slashed indicator inside pill
                drawCircle(color = palette.headphoneGlow, radius = 2.1f * u, center = Offset(-9.5f * u, -63.75f * u))
                drawLine(palette.headphoneGlow, Offset(-4f * u, -65.5f * u), Offset(10f * u, -65.5f * u), strokeWidth = 1.6f * u, cap = StrokeCap.Round)
                drawLine(palette.headphoneGlow.copy(alpha = 0.7f), Offset(-4f * u, -62f * u), Offset(6f * u, -62f * u), strokeWidth = 1.5f * u, cap = StrokeCap.Round)
            }

            if (showAlert) {
                drawAlertExclamation(
                    center = Offset(22f * u, -60f * u),
                    u = u,
                    color = palette.warning,
                    outlineColor = palette.ink,
                    bob = sin(t * 14f) * 1.8f * u
                )
            }

            if (state.mood == CompanionInteractionMood.POUTING && state.poutWeight > 0.2f) {
                drawGrumpyCloud(
                    center = Offset(0f, -66f * u),
                    u = u,
                    timeSec = t,
                    isDark = palette.isDark,
                    tintColor = palette.auroraViolet,
                    alpha = state.poutWeight
                )
            }

            if (showForgiveHeart) {
                val ha = sin(ap * PI.toFloat()).coerceIn(0f, 1f)
                drawTinyHeartShape(
                    center = Offset(0f, (-62f - ap * 18f) * u),
                    size = (4.5f + ha * 1.4f) * u,
                    color = palette.heart.copy(alpha = ha),
                    path = cache.fxPath
                )
            }
        }
    }
}

private fun DrawScope.drawPenguinFrontView(
    cache: PenguinRenderCache,
    palette: PenguinPalette,
    u: Float,
    leftFlapDeg: Float,
    rightFlapDeg: Float,
    scarfLagDeg: Float,
    eyeMode: Int,
    blink: Float,
    headphoneLiftLeft: Float,
    headphoneClamp: Float,
    showShades: Boolean,
    shadesProgress: Float
) {
    val swBody = 2.25f * u
    val swDetail = 1.75f * u

    // Flippers
    rotate(degrees = -leftFlapDeg, pivot = Offset(-18f * u, -24f * u)) {
        cache.leftFlipperPath.reset()
        cache.leftFlipperPath.moveTo(-17f * u, -29f * u)
        cache.leftFlipperPath.cubicTo(-26.5f * u, -23f * u, -26.5f * u, -11f * u, -18f * u, -8f * u)
        cache.leftFlipperPath.close()
        drawPath(cache.leftFlipperPath, color = palette.coat)
        drawPath(cache.leftFlipperPath, color = palette.ink, style = Stroke(width = swBody, join = StrokeJoin.Round))
    }
    rotate(degrees = rightFlapDeg, pivot = Offset(18f * u, -24f * u)) {
        cache.rightFlipperPath.reset()
        cache.rightFlipperPath.moveTo(17f * u, -29f * u)
        cache.rightFlipperPath.cubicTo(26.5f * u, -23f * u, 26.5f * u, -11f * u, 18f * u, -8f * u)
        cache.rightFlipperPath.close()
        drawPath(cache.rightFlipperPath, color = palette.coat)
        drawPath(cache.rightFlipperPath, color = palette.ink, style = Stroke(width = swBody, join = StrokeJoin.Round))
    }

    // Feet
    cache.leftFootPath.reset()
    cache.leftFootPath.moveTo(-11f * u, -2.5f * u)
    cache.leftFootPath.cubicTo(-15.5f * u, -2.5f * u, -16.5f * u, 1f * u, -12f * u, 2.2f * u)
    cache.leftFootPath.lineTo(-4.5f * u, 2.2f * u)
    cache.leftFootPath.cubicTo(-2.5f * u, 0.5f * u, -5.5f * u, -2.5f * u, -11f * u, -2.5f * u)
    cache.leftFootPath.close()
    drawPath(cache.leftFootPath, color = palette.beak)
    drawPath(cache.leftFootPath, color = palette.ink, style = Stroke(width = swDetail, join = StrokeJoin.Round))

    cache.rightFootPath.reset()
    cache.rightFootPath.moveTo(11f * u, -2.5f * u)
    cache.rightFootPath.cubicTo(5.5f * u, -2.5f * u, 2.5f * u, 0.5f * u, 4.5f * u, 2.2f * u)
    cache.rightFootPath.lineTo(12f * u, 2.2f * u)
    cache.rightFootPath.cubicTo(16.5f * u, 1f * u, 15.5f * u, -2.5f * u, 11f * u, -2.5f * u)
    cache.rightFootPath.close()
    drawPath(cache.rightFootPath, color = palette.beak)
    drawPath(cache.rightFootPath, color = palette.ink, style = Stroke(width = swDetail, join = StrokeJoin.Round))

    // Body
    cache.bodyPath.reset()
    cache.bodyPath.moveTo(-19f * u, -25f * u)
    cache.bodyPath.cubicTo(-19f * u, -44f * u, -11f * u, -53f * u, 0f, -53f * u)
    cache.bodyPath.cubicTo(11f * u, -53f * u, 19f * u, -44f * u, 19f * u, -25f * u)
    cache.bodyPath.cubicTo(19f * u, -9f * u, 12f * u, -0.5f * u, 0f, -0.5f * u)
    cache.bodyPath.cubicTo(-12f * u, -0.5f * u, -19f * u, -9f * u, -19f * u, -25f * u)
    cache.bodyPath.close()
    drawPath(cache.bodyPath, color = palette.coat)
    drawPath(cache.bodyPath, color = palette.ink, style = Stroke(width = swBody, join = StrokeJoin.Round))

    // Belly
    cache.bellyPath.reset()
    cache.bellyPath.moveTo(-12.5f * u, -23f * u)
    cache.bellyPath.cubicTo(-12.5f * u, -35f * u, -8.5f * u, -41f * u, 0f, -37f * u)
    cache.bellyPath.cubicTo(8.5f * u, -41f * u, 12.5f * u, -35f * u, 12.5f * u, -23f * u)
    cache.bellyPath.cubicTo(12.5f * u, -10f * u, 8f * u, -3.5f * u, 0f, -3.5f * u)
    cache.bellyPath.cubicTo(-8f * u, -3.5f * u, -12.5f * u, -10f * u, -12.5f * u, -23f * u)
    cache.bellyPath.close()
    drawPath(cache.bellyPath, color = palette.belly)
    drawPath(cache.bellyPath, color = palette.ink, style = Stroke(width = swDetail))

    // Scarf
    rotate(degrees = -5f + scarfLagDeg, pivot = Offset(-13f * u, -21f * u)) {
        cache.scarfTailPath.reset()
        cache.scarfTailPath.moveTo(-14.5f * u, -22f * u)
        cache.scarfTailPath.cubicTo(-18f * u, -17f * u, -20f * u, -13f * u, -19.5f * u, -9f * u)
        cache.scarfTailPath.quadraticTo(-16.5f * u, -7.8f * u, -14f * u, -9f * u)
        cache.scarfTailPath.cubicTo(-13.5f * u, -13f * u, -12f * u, -17f * u, -9.5f * u, -21f * u)
        cache.scarfTailPath.close()
        drawPath(cache.scarfTailPath, color = palette.scarfMain)
        drawLine(palette.scarfStripe, Offset(-17.8f * u, -15f * u), Offset(-11.8f * u, -14.2f * u), strokeWidth = 2.1f * u)
        drawPath(cache.scarfTailPath, color = palette.ink, style = Stroke(width = swDetail, join = StrokeJoin.Round))
    }
    drawRoundRect(
        color = palette.scarfMain,
        topLeft = Offset(-16.5f * u, -24.5f * u),
        size = Size(33f * u, 6.2f * u),
        cornerRadius = CornerRadius(3.1f * u, 3.1f * u)
    )
    drawLine(palette.scarfStripe, Offset(-8f * u, -23.6f * u), Offset(-8f * u, -19.2f * u), strokeWidth = 2.0f * u)
    drawLine(palette.scarfStripe, Offset(2f * u, -23.6f * u), Offset(2f * u, -19.2f * u), strokeWidth = 2.0f * u)
    drawLine(palette.scarfStripe, Offset(10f * u, -23.6f * u), Offset(10f * u, -19.2f * u), strokeWidth = 2.0f * u)
    drawRoundRect(
        color = palette.ink,
        topLeft = Offset(-16.5f * u, -24.5f * u),
        size = Size(33f * u, 6.2f * u),
        cornerRadius = CornerRadius(3.1f * u, 3.1f * u),
        style = Stroke(width = swDetail)
    )

    // Rosy cheeks
    drawCircle(palette.blush.copy(alpha = 0.62f), radius = 2.8f * u, center = Offset(-10f * u, -28.5f * u))
    drawCircle(palette.blush.copy(alpha = 0.62f), radius = 2.8f * u, center = Offset(10f * u, -28.5f * u))

    // Eyes
    drawPenguinEyes(cache, palette, u, eyeMode, blink)

    // Cool pixel-shades glint on Aurora Lo-Fi Drop climax
    if (showShades) {
        drawRoundRect(
            color = Color(0xFF1F2737),
            topLeft = Offset(-13f * u, -36.5f * u),
            size = Size(11.5f * u, 5.8f * u),
            cornerRadius = CornerRadius(1.2f * u, 1.2f * u)
        )
        drawRoundRect(
            color = Color(0xFF1F2737),
            topLeft = Offset(1.5f * u, -36.5f * u),
            size = Size(11.5f * u, 5.8f * u),
            cornerRadius = CornerRadius(1.2f * u, 1.2f * u)
        )
        drawLine(Color(0xFF1F2737), Offset(-1.5f * u, -34f * u), Offset(1.5f * u, -34f * u), strokeWidth = 2f * u)
        val glintX = (-12f + shadesProgress * 24f) * u
        drawLine(
            color = palette.auroraTeal.copy(alpha = 0.85f),
            start = Offset(glintX, -36f * u),
            end = Offset(glintX + 3.5f * u, -31.2f * u),
            strokeWidth = 1.6f * u,
            cap = StrokeCap.Round
        )
    }

    // Beak
    cache.beakPath.reset()
    cache.beakPath.moveTo(-4.5f * u, -30.5f * u)
    cache.beakPath.lineTo(4.5f * u, -30.5f * u)
    cache.beakPath.lineTo(0f, -24.8f * u)
    cache.beakPath.close()
    drawPath(cache.beakPath, color = palette.beak)
    drawPath(cache.beakPath, color = palette.ink, style = Stroke(width = swDetail, join = StrokeJoin.Round))

    // Lo-Fi Headphones (band over crown + glowing teal earcups)
    drawPenguinHeadphones(palette, u, headphoneLiftLeft, headphoneClamp)
}

private fun DrawScope.drawPenguinBackView(
    cache: PenguinRenderCache,
    palette: PenguinPalette,
    u: Float,
    scarfLagDeg: Float,
    leftFlapDeg: Float,
    rightFlapDeg: Float
) {
    val swBody = 2.25f * u
    val swDetail = 1.75f * u

    rotate(degrees = -leftFlapDeg, pivot = Offset(-18f * u, -24f * u)) {
        cache.leftFlipperPath.reset()
        cache.leftFlipperPath.moveTo(-17f * u, -29f * u)
        cache.leftFlipperPath.cubicTo(-26f * u, -23f * u, -26f * u, -11f * u, -18f * u, -8f * u)
        cache.leftFlipperPath.close()
        drawPath(cache.leftFlipperPath, color = palette.coatShade)
        drawPath(cache.leftFlipperPath, color = palette.ink, style = Stroke(width = swBody, join = StrokeJoin.Round))
    }
    rotate(degrees = rightFlapDeg, pivot = Offset(18f * u, -24f * u)) {
        cache.rightFlipperPath.reset()
        cache.rightFlipperPath.moveTo(17f * u, -29f * u)
        cache.rightFlipperPath.cubicTo(26f * u, -23f * u, 26f * u, -11f * u, 18f * u, -8f * u)
        cache.rightFlipperPath.close()
        drawPath(cache.rightFlipperPath, color = palette.coatShade)
        drawPath(cache.rightFlipperPath, color = palette.ink, style = Stroke(width = swBody, join = StrokeJoin.Round))
    }

    cache.bodyPath.reset()
    cache.bodyPath.moveTo(-19f * u, -25f * u)
    cache.bodyPath.cubicTo(-19f * u, -44f * u, -11f * u, -53f * u, 0f, -53f * u)
    cache.bodyPath.cubicTo(11f * u, -53f * u, 19f * u, -44f * u, 19f * u, -25f * u)
    cache.bodyPath.cubicTo(19f * u, -9f * u, 12f * u, -0.5f * u, 0f, -0.5f * u)
    cache.bodyPath.cubicTo(-12f * u, -0.5f * u, -19f * u, -9f * u, -19f * u, -25f * u)
    cache.bodyPath.close()
    drawPath(cache.bodyPath, color = palette.coat)
    drawPath(cache.bodyPath, color = palette.ink, style = Stroke(width = swBody, join = StrokeJoin.Round))

    // Scarf wrap seen from behind + tail
    rotate(degrees = scarfLagDeg, pivot = Offset(0f, -21f * u)) {
        cache.scarfTailPath.reset()
        cache.scarfTailPath.moveTo(-4f * u, -22f * u)
        cache.scarfTailPath.lineTo(-7f * u, -7f * u)
        cache.scarfTailPath.lineTo(0f, -6f * u)
        cache.scarfTailPath.lineTo(2f * u, -22f * u)
        cache.scarfTailPath.close()
        drawPath(cache.scarfTailPath, color = palette.scarfMain)
        drawLine(palette.scarfStripe, Offset(-5.8f * u, -13f * u), Offset(0.5f * u, -12.5f * u), strokeWidth = 2.0f * u)
        drawPath(cache.scarfTailPath, color = palette.ink, style = Stroke(width = swDetail, join = StrokeJoin.Round))
    }
    drawRoundRect(
        color = palette.scarfMain,
        topLeft = Offset(-16.5f * u, -24.5f * u),
        size = Size(33f * u, 6.2f * u),
        cornerRadius = CornerRadius(3.1f * u, 3.1f * u)
    )
    drawRoundRect(
        color = palette.ink,
        topLeft = Offset(-16.5f * u, -24.5f * u),
        size = Size(33f * u, 6.2f * u),
        cornerRadius = CornerRadius(3.1f * u, 3.1f * u),
        style = Stroke(width = swDetail)
    )

    drawPenguinHeadphones(palette, u, liftLeft = 0f, clamp = 0f)
}

private fun DrawScope.drawPenguinHeadphones(
    palette: PenguinPalette,
    u: Float,
    liftLeft: Float,
    clamp: Float
) {
    // Headband arc
    drawArc(
        color = palette.ink,
        startAngle = 192f,
        sweepAngle = 156f,
        useCenter = false,
        topLeft = Offset(-20.5f * u, -55.5f * u),
        size = Size(41f * u, 30f * u),
        style = Stroke(width = 5.6f * u, cap = StrokeCap.Round)
    )
    drawArc(
        color = palette.headphoneBand,
        startAngle = 192f,
        sweepAngle = 156f,
        useCenter = false,
        topLeft = Offset(-20.5f * u, -55.5f * u),
        size = Size(41f * u, 30f * u),
        style = Stroke(width = 3.2f * u, cap = StrokeCap.Round)
    )

    // Left earcup (lifts up on FRUSTRATED_1!)
    val lx = (-19.2f - liftLeft * 5.2f + clamp * 1.4f) * u
    val ly = (-34.5f - liftLeft * 6.0f) * u
    rotate(degrees = -liftLeft * 28f, pivot = Offset(lx, ly)) {
        drawRoundRect(
            color = palette.headphoneCup,
            topLeft = Offset(lx - 4.0f * u, ly - 6.8f * u),
            size = Size(8.0f * u, 13.6f * u),
            cornerRadius = CornerRadius(3.8f * u, 3.8f * u)
        )
        drawRoundRect(
            color = palette.ink,
            topLeft = Offset(lx - 4.0f * u, ly - 6.8f * u),
            size = Size(8.0f * u, 13.6f * u),
            cornerRadius = CornerRadius(3.8f * u, 3.8f * u),
            style = Stroke(width = 1.6f * u)
        )
        drawCircle(color = palette.headphoneGlow, radius = 1.6f * u, center = Offset(lx, ly))
    }

    // Right earcup
    val rx = (19.2f - clamp * 1.4f) * u
    val ry = -34.5f * u
    drawRoundRect(
        color = palette.headphoneCup,
        topLeft = Offset(rx - 4.0f * u, ry - 6.8f * u),
        size = Size(8.0f * u, 13.6f * u),
        cornerRadius = CornerRadius(3.8f * u, 3.8f * u)
    )
    drawRoundRect(
        color = palette.ink,
        topLeft = Offset(rx - 4.0f * u, ry - 6.8f * u),
        size = Size(8.0f * u, 13.6f * u),
        cornerRadius = CornerRadius(3.8f * u, 3.8f * u),
        style = Stroke(width = 1.6f * u)
    )
    drawCircle(color = palette.headphoneGlow, radius = 1.6f * u, center = Offset(rx, ry))
}

private fun DrawScope.drawPenguinEyes(
    cache: PenguinRenderCache,
    palette: PenguinPalette,
    u: Float,
    mode: Int,
    blink: Float
) {
    val left = Offset(-8f * u, -33.5f * u)
    val right = Offset(8f * u, -33.5f * u)
    val r = 2.65f * u
    val sw = 1.85f * u

    when (mode) {
        1 -> {
            for (c in 0..1) {
                val pt = if (c == 0) left else right
                cache.eyePath.reset()
                cache.eyePath.moveTo(pt.x - r * 1.15f, pt.y + r * 0.25f)
                cache.eyePath.quadraticTo(pt.x, pt.y - r * 1.15f, pt.x + r * 1.15f, pt.y + r * 0.25f)
                drawPath(cache.eyePath, color = palette.ink, style = Stroke(width = sw, cap = StrokeCap.Round))
            }
        }
        2 -> {
            // Deadpan stare with one raised brow
            drawLine(palette.ink, Offset(left.x - r, left.y), Offset(left.x + r, left.y), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(palette.ink, Offset(right.x - r, right.y), Offset(right.x + r, right.y), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(palette.ink, Offset(right.x - r, right.y - 4.5f * u), Offset(right.x + r, right.y - 6.0f * u), strokeWidth = 1.8f * u, cap = StrokeCap.Round)
        }
        3 -> {
            // Friendly wink on forgiveness peek
            cache.eyePath.reset()
            cache.eyePath.moveTo(left.x - r, left.y + 0.5f * u)
            cache.eyePath.quadraticTo(left.x, left.y - r, left.x + r, left.y + 0.5f * u)
            drawPath(cache.eyePath, color = palette.ink, style = Stroke(width = sw, cap = StrokeCap.Round))
            drawCircle(palette.ink, radius = r, center = right)
            drawCircle(Color.White, radius = r * 0.36f, center = Offset(right.x - r * 0.28f, right.y - r * 0.28f))
        }
        else -> {
            if (blink > 0.6f) {
                drawLine(palette.ink, Offset(left.x - r, left.y), Offset(left.x + r, left.y), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(palette.ink, Offset(right.x - r, right.y), Offset(right.x + r, right.y), strokeWidth = sw, cap = StrokeCap.Round)
            } else {
                drawCircle(palette.ink, radius = r, center = left)
                drawCircle(Color.White, radius = r * 0.36f, center = Offset(left.x - r * 0.28f, left.y - r * 0.28f))
                drawCircle(palette.ink, radius = r, center = right)
                drawCircle(Color.White, radius = r * 0.36f, center = Offset(right.x - r * 0.28f, right.y - r * 0.28f))
            }
        }
    }
}

private fun DrawScope.drawWarmMug(
    cache: PenguinRenderCache,
    palette: PenguinPalette,
    center: Offset,
    u: Float,
    tiltDeg: Float,
    timeSec: Float,
    showSteam: Boolean
) {
    rotate(degrees = tiltDeg, pivot = center) {
        val mw = 11f * u
        val mh = 11.5f * u
        // Mug handle
        drawArc(
            color = palette.ink,
            startAngle = -80f,
            sweepAngle = 160f,
            useCenter = false,
            topLeft = Offset(center.x + mw * 0.25f, center.y - mh * 0.30f),
            size = Size(5.6f * u, 7.0f * u),
            style = Stroke(width = 2.0f * u, cap = StrokeCap.Round)
        )
        // Mug body
        drawRoundRect(
            color = palette.mugBody,
            topLeft = Offset(center.x - mw * 0.5f, center.y - mh * 0.5f),
            size = Size(mw, mh),
            cornerRadius = CornerRadius(2.4f * u, 2.4f * u)
        )
        // Warm cocoa rim
        drawOval(
            color = palette.mugCocoa,
            topLeft = Offset(center.x - mw * 0.42f, center.y - mh * 0.54f),
            size = Size(mw * 0.84f, 3.0f * u)
        )
        drawRoundRect(
            color = palette.ink,
            topLeft = Offset(center.x - mw * 0.5f, center.y - mh * 0.5f),
            size = Size(mw, mh),
            cornerRadius = CornerRadius(2.4f * u, 2.4f * u),
            style = Stroke(width = 1.7f * u)
        )

        if (showSteam) {
            for (i in 0 until 2) {
                val sp = (timeSec * 0.72f + i * 0.5f) % 1f
                val sx = center.x + (i - 0.5f) * 3.8f * u
                val sy = center.y - mh * 0.7f - sp * 10f * u
                val alpha = sin(sp * PI.toFloat()).coerceIn(0f, 1f) * 0.65f
                cache.steamPath.reset()
                cache.steamPath.moveTo(sx, sy)
                cache.steamPath.quadraticTo(sx + 2.4f * u, sy - 3f * u, sx - 1.0f * u, sy - 6f * u)
                drawPath(
                    cache.steamPath,
                    color = palette.belly.copy(alpha = alpha),
                    style = Stroke(width = 1.4f * u, cap = StrokeCap.Round)
                )
            }
        }
    }
}

private fun DrawScope.drawFloatingMusicNotes(
    cache: PenguinRenderCache,
    color: Color,
    origin: Offset,
    u: Float,
    timeSec: Float,
    frozen: Boolean
) {
    for (i in 0 until 2) {
        val phase = if (frozen) 0.45f + i * 0.15f else (timeSec * 0.85f + i * 0.48f) % 1f
        val nx = origin.x + i * 9.5f * u + (if (frozen) 0f else sin(phase * 6f) * 3.0f * u)
        val ny = origin.y - (if (frozen) -phase * 8f else phase * 18f) * u
        val a = if (frozen) 0.55f else sin(phase * PI.toFloat()).coerceIn(0f, 1f) * 0.92f
        cache.notePath.reset()
        cache.notePath.moveTo(nx, ny)
        cache.notePath.lineTo(nx, ny - 7.5f * u)
        cache.notePath.lineTo(nx + 4.2f * u, ny - 5.8f * u)
        drawPath(cache.notePath, color = color.copy(alpha = a), style = Stroke(width = 1.6f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(color = color.copy(alpha = a), radius = 1.9f * u, center = Offset(nx - 1.4f * u, ny + 0.4f * u))
    }
}

private fun DrawScope.drawSnowflakeGlyph(center: Offset, r: Float, color: Color, path: Path) {
    for (i in 0 until 3) {
        val ang = i * (PI / 3.0).toFloat()
        val dx = cos(ang) * r
        val dy = sin(ang) * r
        drawLine(color, Offset(center.x - dx, center.y - dy), Offset(center.x + dx, center.y + dy), strokeWidth = r * 0.3f, cap = StrokeCap.Round)
    }
    drawCircle(color, radius = r * 0.25f, center = center)
    path.reset()
}

private fun DrawScope.drawAuroraAndEq(
    cache: PenguinRenderCache,
    palette: PenguinPalette,
    centerX: Float,
    groundY: Float,
    u: Float,
    timeSec: Float,
    progress: Float,
    alpha: Float
) {
    if (alpha <= 0.02f) return
    val topY = groundY - 72f * u
    val span = 82f * u

    // Northern lights flowing ribbons
    for (band in 0..1) {
        val by = topY + band * 14f * u
        val col = if (band == 0) palette.auroraTeal else palette.auroraViolet
        cache.auroraPath.reset()
        cache.auroraPath.moveTo(centerX - span, by + sin(timeSec * 3f + band) * 6f * u)
        cache.auroraPath.cubicTo(
            centerX - span * 0.4f, by - 14f * u + cos(timeSec * 2.5f) * 6f * u,
            centerX + span * 0.4f, by + 12f * u + sin(timeSec * 2.5f) * 5f * u,
            centerX + span, by - 4f * u
        )
        drawPath(
            path = cache.auroraPath,
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, col.copy(alpha = 0.55f * alpha), Color.Transparent),
                startX = centerX - span,
                endX = centerX + span
            ),
            style = Stroke(width = (10f - band * 2f) * u, cap = StrokeCap.Round)
        )
    }

    // Mini animated equalizer bars flanking the penguin
    for (side in -1..1 step 2) {
        for (i in 0 until 4) {
            val bx = centerX + side * (36f + i * 7.5f) * u
            val wave = abs(sin(progress * TWO_PI * 3.5f + i * 0.9f + side * 0.4f))
            val bh = (6f + wave * 24f) * u
            val barColor = if (i % 2 == 0) palette.auroraTeal else palette.auroraViolet
            drawRoundRect(
                color = barColor.copy(alpha = 0.72f * alpha),
                topLeft = Offset(bx - 2.1f * u, groundY - bh),
                size = Size(4.2f * u, bh),
                cornerRadius = CornerRadius(2f * u, 2f * u)
            )
        }
    }
}
