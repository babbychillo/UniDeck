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
import androidx.compose.ui.graphics.drawscope.clipPath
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

private data class FoxPalette(
    val coat: Color,
    val coatShade: Color,
    val earTip: Color,
    val earInner: Color,
    val cream: Color,
    val blush: Color,
    val ink: Color,
    val fireflyCore: Color,
    val fireflyGlow: Color,
    val leafAmber: Color,
    val leafCrimson: Color,
    val warning: Color,
    val heart: Color,
    val isDark: Boolean
)

private class FoxRenderCache {
    val tailPath = Path()
    val leftEarPath = Path()
    val leftEarInnerPath = Path()
    val rightEarPath = Path()
    val rightEarInnerPath = Path()
    val headPath = Path()
    val maskPath = Path()
    val bodyPath = Path()
    val chestPath = Path()
    val nosePath = Path()
    val mouthPath = Path()
    val browPath = Path()
    val eyePath = Path()
    val fxPath = Path()
}

@Composable
fun FoxFreeDayCompanionCanvas(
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
        FoxPalette(
            coat = if (isDark) Color(0xFFF28A3C) else Color(0xFFEA7E2E),
            coatShade = if (isDark) Color(0xFFCE6522) else Color(0xFFC4581A),
            earTip = if (isDark) Color(0xFF5D3A28) else Color(0xFF422719),
            earInner = Color(0xFFF7C9AF),
            cream = Color(0xFFFFF6EC),
            blush = lerp(Color(0xFFF49A9A), cs.tertiary, 0.14f),
            ink = Color(0xFF281812),
            fireflyCore = Color(0xFFFFE57F),
            fireflyGlow = Color(0xFFFFA726),
            leafAmber = Color(0xFFFF9838),
            leafCrimson = Color(0xFFE65C3B),
            warning = lerp(Color(0xFFFF7A45), cs.error, 0.35f),
            heart = Color(0xFFFF6B95),
            isDark = isDark
        )
    }
    val cache = remember { FoxRenderCache() }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .semantics {
                role = Role.Button
                contentDescription = "Fox companion"
            }
            .pointerInput(Unit) {
                detectTapGestures { currentOnTap() }
            }
    ) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        // Same visual scale & bounding box as Cat, Penguin, and Bunny
        val u = (76.dp.toPx() / 72f).coerceAtLeast(0.5f)
        val centerX = w * 0.5f
        val groundY = h * 0.80f
        val t = state.idleTimeSec
        val p = state.trickProgress.coerceIn(0f, 1f)
        val ap = state.apologyProgress.coerceIn(0f, 1f)

        var bodyX = 0f
        var bodyY = sin(t * 1.85f) * 1.15f
        var bodyRotDeg = 0f
        var headTiltDeg = sin(t * 1.15f) * 1.7f
        var stretch = sin(t * 1.85f) * 0.018f
        var scaleTurnX = 1f
        var leftEarDeg = sin(t * 1.55f) * 2.4f
        var rightEarDeg = sin(t * 1.55f - 0.5f) * 2.4f
        var tailSwayDeg = sin(t * 2.15f - 0.6f) * 6f
        var tailScarfWrap = 0f
        var tailBristle = false
        var leftPawLift = 0f
        var rightPawLift = 0f
        var eyeMode = 0 // 0=neutral, 1=happy, 2=side-eye glare, 3=wink, 4=shifty creep
        var eyeLookX = 0f
        var mouthMode = 0 // 0=smile, 1=happy open, 2=smirk-glare, 3=yip open
        var cheekPuff = 0f

        var showDustPuffs = false
        var dustP = 0f
        var showFireflyBoop = false
        var showYipArcs = false
        var showAlert = false
        var showHeroWhirl = false
        var backFacing = false
        var peekTurnDeg = 0f
        var showForgiveHeart = false

        when (state.mood) {
            CompanionInteractionMood.CALM -> Unit

            CompanionInteractionMood.PLAYFUL -> {
                when (state.activeTrickIndex % 5) {
                    0 -> {
                        // Trick 0: Fluffy Tail Scarf (sweeps tail across front like a scarf + sly wink)
                        val env = sin(p * PI.toFloat())
                        tailScarfWrap = env
                        stretch = -0.06f * env
                        bodyY = 2.0f * env
                        headTiltDeg = -8f * env
                        eyeMode = if (env > 0.35f) 3 else 0
                    }

                    1 -> {
                        // Trick 1: Snow-Dive Pounce (perked ears -> wiggle -> playful arc -> nose-first pounce + dust puffs)
                        when {
                            p < 0.22f -> {
                                val c = p / 0.22f
                                stretch = -0.16f * sin(c * PI.toFloat() * 0.5f)
                                bodyY = 2.5f * c
                                bodyRotDeg = sin(c * 28f) * 4.5f
                                leftEarDeg = -6f * c
                                rightEarDeg = 6f * c
                            }
                            p < 0.70f -> {
                                val air = (p - 0.22f) / 0.48f
                                val arc = sin(air * PI.toFloat())
                                bodyY = -arc * 28f
                                stretch = 0.14f * arc
                                bodyRotDeg = (air - 0.4f) * 32f
                                leftEarDeg = -14f * arc
                                rightEarDeg = 14f * arc
                                eyeMode = 1
                            }
                            else -> {
                                val lp = (p - 0.70f) / 0.30f
                                val sq = sin(lp * PI.toFloat())
                                bodyY = 4f * sq
                                stretch = -0.14f * sq
                                headTiltDeg = 14f * sq
                                showDustPuffs = true
                                dustP = lp
                            }
                        }
                    }

                    2 -> {
                        // Trick 2: Sly Tip-Toe Creep (crouches, two sneaky sideways steps, shifty eyes, snaps upright)
                        if (p < 0.76f) {
                            val cp = p / 0.76f
                            stretch = -0.12f
                            bodyY = 2.8f
                            bodyX = sin(cp * TWO_PI) * 14f
                            leftPawLift = maxOf(0f, sin(cp * TWO_PI * 2f)) * 4.2f
                            rightPawLift = maxOf(0f, -sin(cp * TWO_PI * 2f)) * 4.2f
                            eyeMode = 4
                            eyeLookX = cos(cp * TWO_PI) * 2.0f
                            tailSwayDeg = sin(cp * 10f) * 10f
                        } else {
                            val sp = (p - 0.76f) / 0.24f
                            stretch = 0.09f * sin(sp * PI.toFloat())
                            headTiltDeg = 0f
                        }
                    }

                    3 -> {
                        // Trick 3: Firefly Boop (warm amber firefly drifts in, fox leans up to boop, orbits once)
                        showFireflyBoop = true
                        val lean = sin(p * PI.toFloat())
                        stretch = 0.10f * lean
                        headTiltDeg = -8f * lean
                        bodyY = -4f * lean
                        eyeMode = if (p in 0.45f..0.75f) 1 else 0
                    }

                    else -> {
                        // Trick 4: Tail-Chase Spin (one snappy chase spin -> freezes upright acting dignified)
                        if (p < 0.64f) {
                            val sp = p / 0.64f
                            scaleTurnX = cos(sp * TWO_PI)
                            if (abs(scaleTurnX) < 0.2f) scaleTurnX = if (scaleTurnX >= 0f) 0.2f else -0.2f
                            bodyY = -sin(sp * PI.toFloat()) * 8f
                            tailSwayDeg = sin(sp * 16f) * 20f
                            headTiltDeg = 16f
                            eyeMode = 1
                        } else {
                            val fp = (p - 0.64f) / 0.36f
                            stretch = 0.05f * sin(fp * PI.toFloat())
                            eyeMode = 0
                        }
                    }
                }
            }

            CompanionInteractionMood.HERO -> {
                // Autumn Firefly Whirl (no moon! unique to Fox):
                // Spiraling amber fireflies & autumn leaves -> graceful spinning leap with glowing tail-ribbon arc
                // -> lands curled behind fluffy tail -> one glowing firefly lands right on nose -> slow confident wink!
                showHeroWhirl = true
                when {
                    p < 0.56f -> {
                        val sp = p / 0.56f
                        val arc = sin(sp * PI.toFloat())
                        bodyY = -arc * 32f
                        scaleTurnX = cos(sp * TWO_PI * 1.5f)
                        if (abs(scaleTurnX) < 0.2f) scaleTurnX = if (scaleTurnX >= 0f) 0.2f else -0.2f
                        bodyRotDeg = sin(sp * TWO_PI) * 14f
                        stretch = 0.14f * arc
                        tailSwayDeg = sin(sp * 18f) * 22f
                        eyeMode = 1
                        mouthMode = 1
                    }
                    else -> {
                        val lp = (p - 0.56f) / 0.44f
                        val curlEnv = (lp / 0.35f).coerceIn(0f, 1f)
                        tailScarfWrap = curlEnv * 0.85f
                        stretch = -0.06f * curlEnv
                        bodyY = 2.0f * curlEnv
                        eyeMode = if (lp > 0.62f) 3 else 0 // slow confident wink!
                    }
                }
            }

            CompanionInteractionMood.FRUSTRATED_1 -> {
                // Sly Side-Eye & Tail Thwap: narrowed smirk-glare, angled ears, tail thwaps ground + dust puff + "!"
                leftEarDeg = -26f
                rightEarDeg = 26f
                eyeMode = 2
                mouthMode = 2
                val thwap = sin(p * TWO_PI * 1.5f)
                tailSwayDeg = -18f + thwap * 28f
                bodyX = sin(t * 36f) * 1.0f
                showDustPuffs = p in 0.20f..0.85f
                dustP = ((p - 0.20f) / 0.65f).coerceIn(0f, 1f)
                showAlert = true
            }

            CompanionInteractionMood.FRUSTRATED_2 -> {
                // Bushy Puff & Mini Yip: extra fluffy tail, puffed cheeks, sharp yip with ))) arcs & ember sparks
                tailBristle = true
                cheekPuff = 1f
                leftEarDeg = -28f
                rightEarDeg = 28f
                eyeMode = 2
                mouthMode = 3
                val yipBounce = abs(sin(p * TWO_PI * 2f))
                bodyY = -yipBounce * 7f
                stretch = 0.08f * yipBounce
                bodyX = sin(t * 46f) * 1.5f
                showYipArcs = true
            }

            CompanionInteractionMood.POUTING -> {
                backFacing = state.poutWeight > 0.35f
                leftEarDeg = -28f * state.poutWeight
                rightEarDeg = 28f * state.poutWeight
                tailSwayDeg = sin(t * 0.8f) * 2.5f
                bodyY += 2.2f * state.poutWeight
            }

            CompanionInteractionMood.APOLOGY_FORGIVE -> {
                showForgiveHeart = true
                when {
                    ap < 0.35f -> {
                        backFacing = true
                        peekTurnDeg = (ap / 0.35f) * 14f
                    }
                    ap < 0.68f -> {
                        backFacing = false
                        peekTurnDeg = (1f - (ap - 0.35f) / 0.33f) * -14f
                        eyeMode = 3
                    }
                    else -> {
                        val sp = (ap - 0.68f) / 0.32f
                        backFacing = false
                        bodyY -= 6f * sin(sp * PI.toFloat())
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

        // 1. Autumn Firefly Whirl swirling leaves & glowing tail-ribbon arc (behind fox during Hero!)
        if (showHeroWhirl) {
            val env = sin(p * PI.toFloat()).coerceIn(0f, 1f)
            drawAutumnWhirlBackdrop(cache, palette, centerX, groundY, u, p, env)
        }

        // 2. Diffused ground shadow
        val liftRatio = (abs(finalY) / 36f).coerceIn(0f, 1f)
        drawSoftGroundShadow(
            center = Offset(centerX + finalX * u, groundY + 2.5f * u),
            halfWidth = 30f * u * (1f - liftRatio * 0.34f),
            halfHeight = 5.6f * u * (1f - liftRatio * 0.25f),
            isDark = palette.isDark,
            alphaScale = 1f - liftRatio * 0.44f
        )

        // 3. Fox body, tail, head
        translate(left = centerX + finalX * u, top = groundY + finalY * u) {
            scale(scaleX = scaleX, scaleY = scaleY, pivot = Offset.Zero) {
                rotate(degrees = finalRot, pivot = Offset(0f, -14f * u)) {
                    if (backFacing) {
                        drawFoxBackView(cache, palette, leftEarDeg, rightEarDeg, tailSwayDeg, u)
                    } else {
                        if (tailScarfWrap < 0.25f) {
                            drawFoxTailBehind(cache, palette, tailSwayDeg, tailBristle, u)
                        }

                        drawFoxBody(cache, palette, leftPawLift, rightPawLift, u)

                        rotate(degrees = headTiltDeg, pivot = Offset(0f, -24f * u)) {
                            drawFoxHead(
                                cache = cache,
                                palette = palette,
                                leftEarDeg = leftEarDeg,
                                rightEarDeg = rightEarDeg,
                                eyeMode = eyeMode,
                                eyeLookX = eyeLookX,
                                mouthMode = mouthMode,
                                blink = state.blinkAmount,
                                cheekPuff = cheekPuff,
                                u = u
                            )
                        }

                        // Cozy fluffy tail wrapped across the front like a scarf!
                        if (tailScarfWrap >= 0.25f) {
                            drawFoxTailScarfFront(cache, palette, tailScarfWrap, u)
                        }
                    }
                }
            }

            // 4. Move FX & Badges
            if (showDustPuffs) {
                val a = sin(dustP * PI.toFloat()).coerceIn(0f, 1f) * 0.58f
                drawCircle(palette.cream.copy(alpha = a), radius = (3.4f + dustP * 4.5f) * u, center = Offset((-18f - dustP * 10f) * u, -2f * u))
                drawCircle(palette.leafAmber.copy(alpha = a * 0.85f), radius = (2.6f + dustP * 3.5f) * u, center = Offset((14f + dustP * 8f) * u, -3f * u))
            }

            if (showFireflyBoop) {
                val orbitT = ((p - 0.45f) / 0.55f).coerceIn(0f, 1f)
                val fx = if (p < 0.45f) {
                    (28f - (p / 0.45f) * 26f) * u
                } else {
                    cos(orbitT * TWO_PI) * 22f * u
                }
                val fy = if (p < 0.45f) {
                    (-44f + sin((p / 0.45f) * PI.toFloat()) * 14f) * u
                } else {
                    (-34f + sin(orbitT * TWO_PI) * 14f) * u
                }
                drawGlowFirefly(Offset(fx, fy), u, palette, 0.95f)
            }

            if (showHeroWhirl && p >= 0.56f) {
                // One glowing amber firefly lands right on the fox's nose!
                val lp = ((p - 0.56f) / 0.44f).coerceIn(0f, 1f)
                val landT = (lp / 0.45f).coerceIn(0f, 1f)
                val fx = (1f - landT) * 22f * u
                val fy = (-54f + landT * 27f) * u
                drawGlowFirefly(Offset(fx, fy), u, palette, 1f)
            }

            if (showYipArcs) {
                val pulse = sin(p * TWO_PI * 2f).let { abs(it) }
                for (i in 0..2) {
                    val r = (8f + i * 5.2f) * u
                    val a = (0.95f - i * 0.25f) * (0.45f + pulse * 0.55f)
                    drawArc(
                        color = palette.warning.copy(alpha = a),
                        startAngle = -35f,
                        sweepAngle = 70f,
                        useCenter = false,
                        topLeft = Offset(18f * u - r * 0.4f, -34f * u - r),
                        size = Size(r * 1.1f, r * 2f),
                        style = Stroke(width = 2.0f * u, cap = StrokeCap.Round)
                    )
                }
                drawFourPointStar(Offset(26f * u, -46f * u), 3.6f * u, palette.fireflyCore, cache.fxPath)
                drawFourPointStar(Offset(-24f * u, -44f * u), 3.0f * u, palette.leafCrimson, cache.fxPath)
            }

            if (showAlert) {
                drawAlertExclamation(
                    center = Offset(24f * u, -62f * u),
                    u = u,
                    color = palette.warning,
                    outlineColor = palette.ink,
                    bob = sin(t * 14f) * 2.0f * u
                )
            }

            if (state.mood == CompanionInteractionMood.POUTING && state.poutWeight > 0.2f) {
                drawGrumpyCloud(
                    center = Offset(0f, -68f * u),
                    u = u,
                    timeSec = t,
                    isDark = palette.isDark,
                    tintColor = palette.leafAmber,
                    alpha = state.poutWeight
                )
            }

            if (showForgiveHeart) {
                val ha = sin(ap * PI.toFloat()).coerceIn(0f, 1f)
                drawTinyHeartShape(
                    center = Offset(0f, (-64f - ap * 18f) * u),
                    size = (4.6f + ha * 1.4f) * u,
                    color = palette.heart.copy(alpha = ha),
                    path = cache.fxPath
                )
            }
        }
    }
}

private fun DrawScope.drawGlowFirefly(center: Offset, u: Float, palette: FoxPalette, alpha: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                palette.fireflyGlow.copy(alpha = 0.65f * alpha),
                palette.fireflyGlow.copy(alpha = 0.16f * alpha),
                Color.Transparent
            ),
            center = center,
            radius = 9.5f * u
        ),
        radius = 9.5f * u,
        center = center
    )
    drawCircle(color = palette.fireflyCore.copy(alpha = alpha), radius = 2.6f * u, center = center)
    drawCircle(color = Color.White.copy(alpha = alpha), radius = 0.9f * u, center = center)
}

private fun DrawScope.drawAutumnWhirlBackdrop(
    cache: FoxRenderCache,
    palette: FoxPalette,
    centerX: Float,
    groundY: Float,
    u: Float,
    progress: Float,
    alpha: Float
) {
    if (alpha <= 0.02f) return
    val cy = groundY - 34f * u

    // Warm golden tail-ribbon arc
    drawArc(
        color = palette.fireflyGlow.copy(alpha = 0.42f * alpha),
        startAngle = progress * 240f,
        sweepAngle = 175f,
        useCenter = false,
        topLeft = Offset(centerX - 48f * u, cy - 26f * u),
        size = Size(96f * u, 52f * u),
        style = Stroke(width = 4.2f * u, cap = StrokeCap.Round)
    )

    // Spiraling warm fireflies & autumn leaves
    for (i in 0 until 6) {
        val ang = progress * TWO_PI * 1.8f + i * (TWO_PI / 6f)
        val rx = (38f + (i % 2) * 12f) * u
        val ry = 22f * u
        val px = centerX + cos(ang) * rx
        val py = cy + sin(ang) * ry
        if (i % 2 == 0) {
            drawGlowFirefly(Offset(px, py), u * 0.9f, palette, alpha)
        } else {
            val leafColor = if (i % 3 == 0) palette.leafCrimson else palette.leafAmber
            rotate(degrees = (ang * 57.3f), pivot = Offset(px, py)) {
                drawOval(
                    color = leafColor.copy(alpha = 0.88f * alpha),
                    topLeft = Offset(px - 4.4f * u, py - 2.3f * u),
                    size = Size(8.8f * u, 4.6f * u)
                )
            }
        }
    }
    cache.fxPath.reset()
}

private fun DrawScope.drawFoxBackView(
    cache: FoxRenderCache,
    palette: FoxPalette,
    leftEarDeg: Float,
    rightEarDeg: Float,
    tailSwayDeg: Float,
    u: Float
) {
    drawFoxTailBehind(cache, palette, tailSwayDeg, bristled = false, u = u)

    rotate(degrees = -8f + leftEarDeg, pivot = Offset(-12f * u, -39f * u)) {
        cache.leftEarPath.reset()
        cache.leftEarPath.moveTo(-19f * u, -36f * u)
        cache.leftEarPath.lineTo(-18.5f * u, -55f * u)
        cache.leftEarPath.lineTo(-5f * u, -44f * u)
        cache.leftEarPath.close()
        clipPath(cache.leftEarPath) {
            drawPath(cache.leftEarPath, color = palette.coat)
            drawRect(palette.earTip, topLeft = Offset(-22f * u, -59f * u), size = Size(19f * u, 11.5f * u))
        }
        drawPath(cache.leftEarPath, color = palette.ink, style = Stroke(width = 2.2f * u, join = StrokeJoin.Round))
    }
    rotate(degrees = 8f + rightEarDeg, pivot = Offset(12f * u, -39f * u)) {
        cache.rightEarPath.reset()
        cache.rightEarPath.moveTo(19f * u, -36f * u)
        cache.rightEarPath.lineTo(18.5f * u, -55f * u)
        cache.rightEarPath.lineTo(5f * u, -44f * u)
        cache.rightEarPath.close()
        clipPath(cache.rightEarPath) {
            drawPath(cache.rightEarPath, color = palette.coat)
            drawRect(palette.earTip, topLeft = Offset(3f * u, -59f * u), size = Size(19f * u, 11.5f * u))
        }
        drawPath(cache.rightEarPath, color = palette.ink, style = Stroke(width = 2.2f * u, join = StrokeJoin.Round))
    }

    drawOval(palette.coat, topLeft = Offset(-15.5f * u, -23f * u), size = Size(31f * u, 23f * u))
    drawOval(palette.ink, topLeft = Offset(-15.5f * u, -23f * u), size = Size(31f * u, 23f * u), style = Stroke(width = 2.2f * u))
    drawOval(palette.coat, topLeft = Offset(-20f * u, -47f * u), size = Size(40f * u, 29.5f * u))
    drawOval(palette.ink, topLeft = Offset(-20f * u, -47f * u), size = Size(40f * u, 29.5f * u), style = Stroke(width = 2.3f * u))
}

private fun DrawScope.drawFoxTailBehind(
    cache: FoxRenderCache,
    palette: FoxPalette,
    swayDeg: Float,
    bristled: Boolean,
    u: Float
) {
    val boost = if (bristled) 1.24f else 1f
    val pivot = Offset(-10f * u, -8f * u)
    rotate(degrees = swayDeg, pivot = pivot) {
        scale(scaleX = boost, scaleY = boost, pivot = pivot) {
            val tail = cache.tailPath
            tail.reset()
            tail.moveTo(-9f * u, -4f * u)
            tail.cubicTo(-27f * u, -1f * u, -35f * u, -16f * u, -29f * u, -30f * u)
            tail.cubicTo(-26f * u, -35f * u, -20f * u, -34f * u, -18f * u, -28f * u)
            tail.cubicTo(-14f * u, -19f * u, -13f * u, -12f * u, -7f * u, -9f * u)
            tail.close()
            clipPath(tail) {
                drawPath(tail, color = palette.coat)
                drawOval(palette.coatShade.copy(alpha = 0.4f), topLeft = Offset(-36f * u, -14f * u), size = Size(30f * u, 18f * u))
                drawCircle(palette.cream, radius = 9.5f * u, center = Offset(-27f * u, -29f * u))
            }
            drawPath(tail, color = palette.ink, style = Stroke(width = 2.2f * u, join = StrokeJoin.Round, cap = StrokeCap.Round))
        }
    }
}

private fun DrawScope.drawFoxTailScarfFront(
    cache: FoxRenderCache,
    palette: FoxPalette,
    wrap: Float,
    u: Float
) {
    val tail = cache.tailPath
    tail.reset()
    tail.moveTo((-18f + (1f - wrap) * -6f) * u, -9f * u)
    tail.cubicTo(-10f * u, 2f * u, 16f * u, 2f * u, 21f * u, -12f * u)
    tail.cubicTo(24f * u, -19f * u, 15f * u, -22f * u, 10f * u, -15f * u)
    tail.cubicTo(4f * u, -9f * u, -10f * u, -10f * u, -18f * u, -16f * u)
    tail.close()
    clipPath(tail) {
        drawPath(tail, color = palette.coat)
        drawCircle(palette.cream, radius = 8.8f * u, center = Offset(19f * u, -14f * u))
    }
    drawPath(tail, color = palette.ink, style = Stroke(width = 2.2f * u, join = StrokeJoin.Round, cap = StrokeCap.Round))
}

private fun DrawScope.drawFoxBody(
    cache: FoxRenderCache,
    palette: FoxPalette,
    leftPawLift: Float,
    rightPawLift: Float,
    u: Float
) {
    val body = cache.bodyPath
    body.reset()
    body.moveTo(-14.5f * u, -16f * u)
    body.cubicTo(-17f * u, -6f * u, -15f * u, 0f, -6f * u, 0f)
    body.lineTo(6f * u, 0f)
    body.cubicTo(15f * u, 0f, 17f * u, -6f * u, 14.5f * u, -16f * u)
    body.cubicTo(10f * u, -24f * u, -10f * u, -24f * u, -14.5f * u, -16f * u)
    body.close()
    drawPath(body, color = palette.coat)

    val chest = cache.chestPath
    chest.reset()
    chest.moveTo(-8.5f * u, -21f * u)
    chest.cubicTo(-11f * u, -12f * u, -7f * u, -3f * u, 0f, -2f * u)
    chest.cubicTo(7f * u, -3f * u, 11f * u, -12f * u, 8.5f * u, -21f * u)
    chest.close()
    drawPath(chest, color = palette.cream)
    drawPath(body, color = palette.ink, style = Stroke(width = 2.2f * u, join = StrokeJoin.Round))

    // Dark-espresso tipped paws
    drawOval(palette.earTip, topLeft = Offset(-10.5f * u, (-5.5f - leftPawLift) * u), size = Size(8.0f * u, 5.8f * u))
    drawOval(palette.ink, topLeft = Offset(-10.5f * u, (-5.5f - leftPawLift) * u), size = Size(8.0f * u, 5.8f * u), style = Stroke(width = 1.9f * u))
    drawOval(palette.earTip, topLeft = Offset(2.5f * u, (-5.5f - rightPawLift) * u), size = Size(8.0f * u, 5.8f * u))
    drawOval(palette.ink, topLeft = Offset(2.5f * u, (-5.5f - rightPawLift) * u), size = Size(8.0f * u, 5.8f * u), style = Stroke(width = 1.9f * u))
}

private fun DrawScope.drawFoxHead(
    cache: FoxRenderCache,
    palette: FoxPalette,
    leftEarDeg: Float,
    rightEarDeg: Float,
    eyeMode: Int,
    eyeLookX: Float,
    mouthMode: Int,
    blink: Float,
    cheekPuff: Float,
    u: Float
) {
    // Ears with dark tips
    rotate(degrees = leftEarDeg, pivot = Offset(-12f * u, -39f * u)) {
        val le = cache.leftEarPath
        le.reset()
        le.moveTo(-19.5f * u, -36f * u)
        le.lineTo(-19.0f * u, -55.5f * u)
        le.cubicTo(-18.5f * u, -58.5f * u, -15.5f * u, -58.5f * u, -13.2f * u, -56.0f * u)
        le.lineTo(-4.8f * u, -44.5f * u)
        le.close()
        clipPath(le) {
            drawPath(le, color = palette.coat)
            drawRect(palette.earTip, topLeft = Offset(-22f * u, -60f * u), size = Size(19f * u, 11.5f * u))
        }
        drawPath(le, color = palette.ink, style = Stroke(width = 2.2f * u, join = StrokeJoin.Round))
        cache.leftEarInnerPath.apply {
            reset()
            moveTo(-16.2f * u, -40.5f * u)
            lineTo(-15.8f * u, -51.5f * u)
            lineTo(-8.8f * u, -43.0f * u)
            close()
        }
        drawPath(cache.leftEarInnerPath, color = palette.earInner)
    }

    rotate(degrees = rightEarDeg, pivot = Offset(12f * u, -39f * u)) {
        val re = cache.rightEarPath
        re.reset()
        re.moveTo(19.5f * u, -36f * u)
        re.lineTo(19.0f * u, -55.5f * u)
        re.cubicTo(18.5f * u, -58.5f * u, 15.5f * u, -58.5f * u, 13.2f * u, -56.0f * u)
        re.lineTo(4.8f * u, -44.5f * u)
        re.close()
        clipPath(re) {
            drawPath(re, color = palette.coat)
            drawRect(palette.earTip, topLeft = Offset(3f * u, -60f * u), size = Size(19f * u, 11.5f * u))
        }
        drawPath(re, color = palette.ink, style = Stroke(width = 2.2f * u, join = StrokeJoin.Round))
        cache.rightEarInnerPath.apply {
            reset()
            moveTo(16.2f * u, -40.5f * u)
            lineTo(15.8f * u, -51.5f * u)
            lineTo(8.8f * u, -43.0f * u)
            close()
        }
        drawPath(cache.rightEarInnerPath, color = palette.earInner)
    }

    val cs = cheekPuff * 2.2f
    val head = cache.headPath
    head.reset()
    head.moveTo(0f, -47f * u)
    head.cubicTo(12f * u, -47f * u, 19.5f * u, -40f * u, (20.5f + cs) * u, -31.5f * u)
    head.lineTo((23.0f + cs) * u, -29.0f * u)
    head.cubicTo((21.5f + cs) * u, -22.5f * u, 12f * u, -17.5f * u, 0f, -17.5f * u)
    head.cubicTo(-12f * u, -17.5f * u, (-21.5f - cs) * u, -22.5f * u, (-23.0f - cs) * u, -29.0f * u)
    head.lineTo((-20.5f - cs) * u, -31.5f * u)
    head.cubicTo(-19.5f * u, -40f * u, -12f * u, -47f * u, 0f, -47f * u)
    head.close()

    clipPath(head) {
        drawPath(head, color = palette.coat)
        cache.maskPath.apply {
            reset()
            moveTo((-24f - cs) * u, -29f * u)
            cubicTo(-15f * u, -32.5f * u, -7.5f * u, -29.5f * u, 0f, -33.5f * u)
            cubicTo(7.5f * u, -29.5f * u, 15f * u, -32.5f * u, (24f + cs) * u, -29f * u)
            lineTo((24f + cs) * u, -15f * u)
            lineTo((-24f - cs) * u, -15f * u)
            close()
        }
        drawPath(cache.maskPath, color = palette.cream)
    }
    drawPath(head, color = palette.ink, style = Stroke(width = 2.3f * u, join = StrokeJoin.Round))

    // Cream brow pips
    drawOval(palette.cream, topLeft = Offset(-10.8f * u, -40.2f * u), size = Size(4.4f * u, 2.5f * u))
    drawOval(palette.cream, topLeft = Offset(6.4f * u, -40.2f * u), size = Size(4.4f * u, 2.5f * u))

    // Blush
    val bc = if (cheekPuff > 0.2f) palette.warning.copy(alpha = 0.45f) else palette.blush.copy(alpha = 0.56f)
    drawOval(bc, topLeft = Offset(-16.8f * u, -27.8f * u), size = Size((6.2f + cheekPuff * 2f) * u, 3.8f * u))
    drawOval(bc, topLeft = Offset((10.6f - cheekPuff * 2f) * u, -27.8f * u), size = Size((6.2f + cheekPuff * 2f) * u, 3.8f * u))

    // Eyes
    drawFoxEyes(cache, palette, Offset(-8.4f * u, -32.2f * u), Offset(8.4f * u, -32.2f * u), 3.0f * u, eyeMode, eyeLookX * u, blink, u)

    // Nose
    cache.nosePath.apply {
        reset()
        moveTo(-2.8f * u, -27.8f * u)
        cubicTo(-2.8f * u, -29.2f * u, 2.8f * u, -29.2f * u, 2.8f * u, -27.8f * u)
        cubicTo(2.8f * u, -26.0f * u, 0.8f * u, -24.8f * u, 0f, -24.8f * u)
        cubicTo(-0.8f * u, -24.8f * u, -2.8f * u, -26.0f * u, -2.8f * u, -27.8f * u)
        close()
    }
    drawPath(cache.nosePath, color = palette.ink)
    drawCircle(Color.White.copy(alpha = 0.55f), radius = 0.8f * u, center = Offset(-0.9f * u, -27.8f * u))

    // Mouth
    cache.mouthPath.reset()
    when (mouthMode) {
        1 -> {
            cache.mouthPath.moveTo(-3.6f * u, -23.4f * u)
            cache.mouthPath.quadraticTo(0f, -18.5f * u, 3.6f * u, -23.4f * u)
            cache.mouthPath.close()
            drawPath(cache.mouthPath, color = palette.ink)
        }
        2 -> {
            cache.mouthPath.moveTo(-3.6f * u, -22.2f * u)
            cache.mouthPath.quadraticTo(0.8f * u, -24.2f * u, 3.8f * u, -22.6f * u)
            drawPath(cache.mouthPath, color = palette.ink, style = Stroke(width = 1.9f * u, cap = StrokeCap.Round))
        }
        3 -> {
            drawOval(palette.ink, topLeft = Offset(-2.6f * u, -24.2f * u), size = Size(5.2f * u, 4.6f * u))
            drawCircle(palette.blush, radius = 1.4f * u, center = Offset(0f, -21.2f * u))
        }
        else -> {
            cache.mouthPath.moveTo(-4.0f * u, -23.0f * u)
            cache.mouthPath.quadraticTo(-2.0f * u, -20.6f * u, 0f, -23.8f * u)
            cache.mouthPath.quadraticTo(2.0f * u, -20.6f * u, 4.0f * u, -23.0f * u)
            drawPath(cache.mouthPath, color = palette.ink, style = Stroke(width = 1.85f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

private fun DrawScope.drawFoxEyes(
    cache: FoxRenderCache,
    palette: FoxPalette,
    left: Offset,
    right: Offset,
    r: Float,
    mode: Int,
    lookX: Float,
    blink: Float,
    u: Float
) {
    when (mode) {
        1 -> {
            for (c in 0..1) {
                val pt = if (c == 0) left else right
                cache.eyePath.reset()
                cache.eyePath.moveTo(pt.x - r, pt.y + 0.8f * u)
                cache.eyePath.quadraticTo(pt.x, pt.y - r * 1.15f, pt.x + r, pt.y + 0.8f * u)
                drawPath(cache.eyePath, color = palette.ink, style = Stroke(width = 2.0f * u, cap = StrokeCap.Round))
            }
        }
        2 -> {
            // Sly side-eye glare
            for (c in 0..1) {
                val pt = if (c == 0) left else right
                drawOval(palette.ink, topLeft = Offset(pt.x - r, pt.y - 1.3f * u), size = Size(r * 2f, 2.7f * u))
            }
            cache.browPath.apply {
                reset()
                moveTo(left.x - r, left.y - 4.0f * u)
                lineTo(left.x + r, left.y - 2.2f * u)
                moveTo(right.x + r, right.y - 4.0f * u)
                lineTo(right.x - r, right.y - 2.2f * u)
            }
            drawPath(cache.browPath, color = palette.ink, style = Stroke(width = 2.0f * u, cap = StrokeCap.Round))
        }
        3 -> {
            // Confident sly wink
            cache.eyePath.reset()
            cache.eyePath.moveTo(left.x - r, left.y + 0.5f * u)
            cache.eyePath.quadraticTo(left.x, left.y - r * 0.9f, left.x + r, left.y + 0.5f * u)
            drawPath(cache.eyePath, color = palette.ink, style = Stroke(width = 2.1f * u, cap = StrokeCap.Round))
            drawCircle(palette.ink, radius = r, center = right)
            drawCircle(Color.White, radius = r * 0.36f, center = Offset(right.x - r * 0.28f, right.y - r * 0.28f))
        }
        else -> {
            if (blink > 0.7f) {
                drawLine(palette.ink, Offset(left.x - r, left.y), Offset(left.x + r, left.y), strokeWidth = 2.0f * u, cap = StrokeCap.Round)
                drawLine(palette.ink, Offset(right.x - r, right.y), Offset(right.x + r, right.y), strokeWidth = 2.0f * u, cap = StrokeCap.Round)
            } else {
                drawCircle(palette.ink, radius = r, center = Offset(left.x + lookX, left.y))
                drawCircle(Color.White, radius = r * 0.36f, center = Offset(left.x + lookX - r * 0.28f, left.y - r * 0.28f))
                drawCircle(palette.ink, radius = r, center = Offset(right.x + lookX, right.y))
                drawCircle(Color.White, radius = r * 0.36f, center = Offset(right.x + lookX - r * 0.28f, right.y - r * 0.28f))
            }
        }
    }
}
