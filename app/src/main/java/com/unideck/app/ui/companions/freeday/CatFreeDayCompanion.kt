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

private val STROKE_OUTLINE = Stroke(width = 2.35f, cap = StrokeCap.Round, join = StrokeJoin.Round)
private val STROKE_PAW = Stroke(width = 1.85f, cap = StrokeCap.Round, join = StrokeJoin.Round)
private val STROKE_TAIL_INK = Stroke(width = 8.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
private val STROKE_TAIL_COAT = Stroke(width = 4.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
private val STROKE_TAIL_PUFF = Stroke(width = 11.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
private val STROKE_FEATURE = Stroke(width = 1.95f, cap = StrokeCap.Round, join = StrokeJoin.Round)
private val STROKE_NOSE = Stroke(width = 1.2f, join = StrokeJoin.Round)
private val STROKE_YARN_THREAD = Stroke(width = 2.0f, cap = StrokeCap.Round)
private val STROKE_YARN_ARC = Stroke(width = 1.65f, cap = StrokeCap.Round)
private val STROKE_SLASH = Stroke(width = 2.4f, cap = StrokeCap.Round)

private class CatRenderCache {
    val headPath = Path()
    val leftEarPath = Path()
    val leftEarInnerPath = Path()
    val rightEarPath = Path()
    val rightEarInnerPath = Path()
    val tailPath = Path()
    val nosePath = Path()
    val mouthPath = Path()
    val eyePath = Path()
    val browPath = Path()
    val yarnClipPath = Path()
    val yarnThreadPath = Path()
    val fxPath = Path()
    val slashPath = Path()
}

private data class CatPalette(
    val coat: Color,
    val coatShade: Color,
    val earInner: Color,
    val belly: Color,
    val ink: Color,
    val yarnMain: Color,
    val yarnHighlight: Color,
    val purrRipple: Color,
    val heart: Color,
    val warning: Color,
    val laserCore: Color,
    val laserGlow: Color,
    val sparkle: Color,
    val isDark: Boolean
)

@Composable
fun CatFreeDayCompanionCanvas(
    state: FreeDayCompanionFrameState,
    onTap: () -> Unit,
    onPoseSample: (x: Float, y: Float, rotDeg: Float, stretch: Float) -> Unit = { _, _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnPoseSample by rememberUpdatedState(onPoseSample)
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f

    val palette = remember(cs.primary, cs.primaryContainer, cs.tertiary, cs.error, isDark) {
        val coat = lerp(Color(0xFFFFC2D4), cs.primary, 0.16f)
        CatPalette(
            coat = coat,
            coatShade = lerp(coat, Color(0xFFD6869E), 0.34f),
            earInner = lerp(Color(0xFFFF85A1), cs.tertiary, 0.24f),
            belly = Color(0xFFFFF5F8),
            ink = Color(0xFF281A2B),
            yarnMain = lerp(Color(0xFF7E66F5), cs.primary, 0.34f),
            yarnHighlight = lerp(Color(0xFFCBBFFF), cs.primaryContainer, 0.35f),
            purrRipple = Color(0xFFB79CFF),
            heart = Color(0xFFFF6B95),
            warning = lerp(Color(0xFFFF7A45), cs.error, 0.35f),
            laserCore = Color(0xFFFF3B6B),
            laserGlow = Color(0xFFFF78A8),
            sparkle = Color(0xFFD8C9FF),
            isDark = isDark
        )
    }
    val cache = remember { CatRenderCache() }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .semantics {
                role = Role.Button
                contentDescription = "Cat study companion"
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
        val baseY = h * 0.56f
        val t = state.idleTimeSec
        val p = state.trickProgress.coerceIn(0f, 1f)
        val ap = state.apologyProgress.coerceIn(0f, 1f)

        var bodyX = 0f
        var bodyY = sin(t * 1.85f) * 1.35f
        var bodyRotDeg = 0f
        var stretch = sin(t * 1.85f) * 0.018f
        var puffScale = 1f
        var headTiltDeg = sin(t * 1.05f) * 1.6f
        var leftEarDeg = sin(t * 1.4f) * 2.2f
        var rightEarDeg = sin(t * 1.4f - 0.5f) * 2.2f
        var tailPhase = sin(t * 2.05f)
        var tailTipLag = sin(t * 2.05f - 0.72f)
        var tailBristle = false
        var leftPawX = 0f
        var leftPawY = 0f
        var rightPawX = 0f
        var rightPawY = 0f
        var eyeMode = 0 // 0=neutral, 1=happy(^ ^), 2=glare, 3=smug half-lid, 4=surprised
        var eyeLookX = 0f
        var eyeLookY = 0f
        var yawnOpen = 0f
        var blink = state.blinkAmount.coerceIn(0f, 1f)
        var cheekPuff = 0f
        var archStretch = 0f

        var yarnOffsetX = 0f
        var yarnOffsetY = 0f
        var yarnRollDeg = sin(t * 1.35f) * 4f
        var yarnThreadLoop = 0f

        // Special Hero & FX flags
        var showLaserDot = false
        var laserX = 0f
        var laserY = 0f
        var showAfterimage = false
        var afterimageDx = 0f
        var showQuestion = false
        var questionAlpha = 0f
        var showPurrFx = false
        var showSlashFx = false
        var showDustPuffs = false
        var dustP = 0f
        var showSteamPuffs = false
        var showAlert = false
        var backFacing = false
        var peekTurnDeg = 0f
        var showForgiveHeart = false

        when (state.mood) {
            CompanionInteractionMood.CALM -> {
                if (state.isCalmIdle) {
                    headTiltDeg = sin(t * 0.7f) * 2.4f
                }
            }

            CompanionInteractionMood.PLAYFUL -> {
                when (state.activeTrickIndex % 5) {
                    0 -> {
                        // Trick 0: Yarn Bat & Bounce (smacks yarn in parabolic arc, eyes track bounce)
                        if (p < 0.18f) {
                            val ap0 = p / 0.18f
                            stretch = -0.10f * sin(ap0 * PI.toFloat())
                            rightPawX = -4f * ap0
                            rightPawY = -8f * ap0
                            headTiltDeg = 6f * ap0
                        } else {
                            val bp = (p - 0.18f) / 0.82f
                            // Crisp batting paw follow-through
                            if (bp < 0.24f) {
                                val sw = bp / 0.24f
                                rightPawX = 11f * sin(sw * PI.toFloat())
                                rightPawY = -7f * sin(sw * PI.toFloat())
                                bodyRotDeg = 5f * sin(sw * PI.toFloat())
                            }
                            // Parabolic arc out & clean bounce back
                            val outEnv = sin(bp * PI.toFloat())
                            val bounce1 = abs(sin(bp * 2.5f * PI.toFloat()))
                            yarnOffsetX = outEnv * 28f
                            yarnOffsetY = -bounce1 * 18f * outEnv
                            yarnRollDeg = bp * 540f
                            yarnThreadLoop = outEnv
                            // Eyes track the yarn ball
                            eyeLookX = (yarnOffsetX / 28f) * 2.1f
                            eyeLookY = (yarnOffsetY / 18f) * 1.4f
                            headTiltDeg = outEnv * 10f
                        }
                    }

                    1 -> {
                        // Trick 1: Smug Slow-Blink & Purr (^ ^ eyes + soft squash + purple purr ripples & heart)
                        val env = sin(p * PI.toFloat())
                        stretch = -0.09f * env + sin(p * 6f * PI.toFloat()) * 0.025f * env
                        bodyY = 2.4f * env
                        headTiltDeg = 4.5f * sin(p * 2f * PI.toFloat())
                        eyeMode = 1
                        tailPhase = sin(p * 3f * PI.toFloat()) * 0.85f
                        showPurrFx = true
                    }

                    2 -> {
                        // Trick 2: Big Arch Stretch (arched back, outstretched front paws, lifted tail, tiny yawn)
                        val env = sin(p * PI.toFloat())
                        archStretch = env
                        stretch = -0.14f * env
                        bodyY = 4.2f * env
                        bodyRotDeg = -11f * env
                        leftPawX = -4.5f * env
                        leftPawY = 2.2f * env
                        rightPawX = 8.5f * env
                        rightPawY = 2.2f * env
                        headTiltDeg = 12f * env
                        leftEarDeg = -10f * env
                        rightEarDeg = 10f * env
                        tailPhase = -1.35f * env
                        tailTipLag = -1.8f * env
                        eyeMode = if (env > 0.3f) 1 else 0
                        yawnOpen = if (p in 0.25f..0.75f) sin(((p - 0.25f) / 0.5f) * PI.toFloat()) else 0f
                    }

                    3 -> {
                        // Trick 3: Nimble Backflip (crouch -> snappy 360 spin -> landing dust puffs, unbothered)
                        when {
                            p < 0.20f -> {
                                val c = p / 0.20f
                                stretch = -0.22f * sin(c * PI.toFloat() * 0.5f)
                                bodyY = 5.0f * c
                                leftEarDeg = -16f * c
                                rightEarDeg = 16f * c
                            }
                            p < 0.72f -> {
                                val jp = (p - 0.20f) / 0.52f
                                val arc = sin(jp * PI.toFloat())
                                bodyY = -arc * 31f
                                bodyRotDeg = -jp * 360f
                                stretch = 0.14f * arc
                                leftEarDeg = -12f * arc
                                rightEarDeg = 12f * arc
                            }
                            else -> {
                                val lp = (p - 0.72f) / 0.28f
                                val sq = sin(lp * PI.toFloat())
                                stretch = -0.16f * sq * (1f - lp * 0.4f)
                                bodyY = 2.5f * sq
                                eyeMode = 3 // unbothered smug landing
                                showDustPuffs = true
                                dustP = lp
                            }
                        }
                    }

                    else -> {
                        // Trick 4: Playful Paw Swipe (curious head tilt + fast paw swipe + lavender sparkle slash)
                        if (p < 0.30f) {
                            val cp = p / 0.30f
                            headTiltDeg = -14f * sin(cp * PI.toFloat() * 0.5f)
                            rightPawX = -5f * cp
                            rightPawY = -12f * cp
                        } else {
                            val sp = (p - 0.30f) / 0.70f
                            val slash = sin(sp.coerceAtMost(0.6f) / 0.6f * PI.toFloat())
                            headTiltDeg = -14f * (1f - sp)
                            bodyRotDeg = 8f * slash
                            rightPawX = 14f * slash
                            rightPawY = -10f * slash + 4f * sp
                            showSlashFx = sp in 0.05f..0.78f
                        }
                    }
                }
            }

            CompanionInteractionMood.HERO -> {
                // Laser-Dot Zoomies: figure-8 red/magenta dot, rapid chase with afterimages,
                // pounce leap, peek under paw (dot gone!), confused "?" blink, smug recovery.
                when {
                    p < 0.50f -> {
                        val lp = p / 0.50f
                        val theta = lp * 2f * PI.toFloat()
                        laserX = sin(theta) * 44f
                        laserY = 18f + sin(theta * 2f) * 10f
                        showLaserDot = true

                        val lagTheta = (lp - 0.08f).coerceAtLeast(0f) * 2f * PI.toFloat()
                        bodyX = sin(lagTheta) * 28f
                        bodyY = -abs(sin(lagTheta * 2f)) * 9f
                        bodyRotDeg = cos(lagTheta) * 14f
                        stretch = 0.08f * abs(cos(lagTheta))
                        eyeLookX = (laserX - bodyX).coerceIn(-12f, 12f) / 5f
                        eyeMode = 4
                        showAfterimage = true
                        afterimageDx = -cos(lagTheta) * 13f
                        tailPhase = sin(lp * 28f) * 1.4f
                    }
                    p < 0.66f -> {
                        val jp = (p - 0.50f) / 0.16f
                        val arc = sin(jp * PI.toFloat())
                        bodyX = (1f - jp) * 8f
                        bodyY = -arc * 24f
                        stretch = if (jp < 0.5f) 0.18f * arc else -0.18f * arc
                        bodyRotDeg = 10f * arc
                        leftPawY = -4f * arc
                        rightPawY = 4f * arc
                        eyeMode = 4
                        laserX = 6f
                        laserY = 29f
                        showLaserDot = jp < 0.72f
                    }
                    p < 0.84f -> {
                        // Peek under paw: dot is gone, brief confused "?" blink
                        val kp = (p - 0.66f) / 0.18f
                        stretch = -0.10f
                        bodyY = 2.6f
                        rightPawX = 3f
                        rightPawY = -7.5f * sin(kp * PI.toFloat())
                        headTiltDeg = 16f * sin(kp * PI.toFloat())
                        eyeLookX = 1.6f
                        eyeLookY = 1.6f
                        showQuestion = true
                        questionAlpha = sin(kp * PI.toFloat()).coerceIn(0f, 1f)
                    }
                    else -> {
                        // Shake it off & act totally smug like it meant to do that
                        val sp = (p - 0.84f) / 0.16f
                        val shake = sin(sp * 3f * PI.toFloat()) * (1f - sp) * 8f
                        headTiltDeg = shake
                        leftEarDeg = -shake * 1.2f
                        rightEarDeg = shake * 1.2f
                        eyeMode = 3
                        stretch = sin(sp * PI.toFloat()) * 0.06f
                    }
                }
            }

            CompanionInteractionMood.FRUSTRATED_1 -> {
                // Airplane Ears & Tail Lash: flattened ears, narrowed glare, "!", fast tail whip
                val lash = sin(t * 20f)
                bodyX = sin(t * 42f) * 1.3f
                leftEarDeg = -58f
                rightEarDeg = 58f
                eyeMode = 2
                tailPhase = lash * 1.65f
                tailTipLag = -lash * 1.8f
                showAlert = true
                yarnOffsetX = -3f
            }

            CompanionInteractionMood.FRUSTRATED_2 -> {
                // Puffed-Up Table-Knock: puffs ~18% larger + grumpy steam + bats yarn off-stage
                val puffEnv = sin((p.coerceAtMost(0.85f) / 0.85f) * PI.toFloat()).coerceIn(0.4f, 1f)
                puffScale = 1f + 0.18f * puffEnv
                tailBristle = true
                cheekPuff = 1f
                leftEarDeg = -48f
                rightEarDeg = 48f
                eyeMode = 2
                bodyX = sin(t * 46f) * 1.6f
                rightPawX = 12f * sin(p.coerceAtMost(0.5f) / 0.5f * PI.toFloat())
                rightPawY = -5f * sin(p.coerceAtMost(0.5f) / 0.5f * PI.toFloat())
                showSteamPuffs = true
            }

            CompanionInteractionMood.POUTING -> {
                // Turn back in place: drooped ears/tail + subtle grumpy cloud overhead
                backFacing = state.poutWeight > 0.35f
                leftEarDeg = -28f * state.poutWeight
                rightEarDeg = 28f * state.poutWeight
                bodyY += 2.2f * state.poutWeight
                tailPhase = sin(t * 0.9f) * 0.25f
                tailTipLag = -0.35f
                stretch = -0.06f * state.poutWeight
            }

            CompanionInteractionMood.APOLOGY_FORGIVE -> {
                // Heart pop -> over-the-shoulder peek -> spring back facing forward
                showForgiveHeart = true
                when {
                    ap < 0.35f -> {
                        backFacing = true
                        leftEarDeg = -18f
                        rightEarDeg = 18f
                        peekTurnDeg = (ap / 0.35f) * 14f
                    }
                    ap < 0.65f -> {
                        backFacing = false
                        peekTurnDeg = (1f - (ap - 0.35f) / 0.30f) * -14f
                        headTiltDeg = 12f
                        eyeLookX = 1.5f
                        stretch = 0.08f
                    }
                    else -> {
                        val sp = (ap - 0.65f) / 0.35f
                        val bounce = sin(sp * PI.toFloat())
                        backFacing = false
                        stretch = 0.12f * bounce
                        bodyY -= 6f * bounce
                        eyeMode = 1
                    }
                }
            }
        }

        // Seamless rapid-tap blending from previous live pose into newly triggered move
        val bw = state.blendWeight
        val finalX = blendFromPrevious(state.blendFromX, bodyX, bw)
        val finalY = blendFromPrevious(state.blendFromY, bodyY, bw)
        val finalRot = blendFromPrevious(state.blendFromRotDeg, bodyRotDeg, bw) + peekTurnDeg
        val finalStretch = blendFromPrevious(state.blendFromStretch, stretch, bw)
        currentOnPoseSample(finalX, finalY, finalRot, finalStretch)

        // Yarn ball rolls off-stage during FRUSTRATED_2 & rolls smoothly back on APOLOGY_FORGIVE
        val knock = state.propKnockedProgress.coerceIn(0f, 1f)
        val yarnAlpha = (1f - (knock - 0.55f).coerceAtLeast(0f) / 0.45f).coerceIn(0f, 1f)
        val finalYarnX = yarnOffsetX + knock * 78f
        val finalYarnY = yarnOffsetY + knock * knock * 14f
        val finalYarnRoll = yarnRollDeg + knock * 460f

        val scaleY = volumePreservingScaleY(finalStretch) * puffScale
        val scaleX = volumePreservingScaleX(finalStretch) * puffScale

        // 1. Diffused ground shadow (no #000000)
        val liftRatio = (abs(finalY) / 48f).coerceIn(0f, 1f)
        drawSoftGroundShadow(
            center = Offset(centerX + (finalX + 2f) * u, baseY + 35.5f * u),
            halfWidth = 34f * u * (1f - liftRatio * 0.35f),
            halfHeight = 5.8f * u * (1f - liftRatio * 0.25f),
            isDark = palette.isDark,
            alphaScale = 1f - liftRatio * 0.45f
        )

        // 2. Faint motion afterimage during Hero laser zoomies
        if (showAfterimage) {
            translate(left = centerX + (finalX + afterimageDx) * u, top = baseY + finalY * u) {
                scale(scale = u, pivot = Offset.Zero) {
                    drawOval(
                        color = palette.coat.copy(alpha = 0.26f),
                        topLeft = Offset(-16f, 2f),
                        size = Size(32f, 28f)
                    )
                    drawCircle(
                        color = palette.coat.copy(alpha = 0.22f),
                        radius = 16f,
                        center = Offset(0f, -2f)
                    )
                }
            }
        }

        // 3. Cat character + Yarn Ball prop
        translate(left = centerX + finalX * u, top = baseY + finalY * u) {
            scale(scale = u, pivot = Offset.Zero) {
                // Grounded yarn ball (stays on stage even when cat jumps/flips)
                if (yarnAlpha > 0.02f) {
                    drawYarnBallProp(
                        palette = palette,
                        cache = cache,
                        offsetX = finalYarnX,
                        offsetY = finalYarnY,
                        rollDeg = finalYarnRoll,
                        threadLoop = yarnThreadLoop * (1f - knock),
                        alpha = yarnAlpha
                    )
                }

                // Articulated Cat body pivoted at feet (0f, 34f)
                scale(scaleX = scaleX, scaleY = scaleY, pivot = Offset(0f, 34f)) {
                    rotate(degrees = finalRot, pivot = Offset(0f, 16f)) {
                        if (backFacing) {
                            drawCatBackView(
                                palette = palette,
                                cache = cache,
                                leftEarDeg = leftEarDeg,
                                rightEarDeg = rightEarDeg,
                                tailPhase = tailPhase,
                                tailTipLag = tailTipLag
                            )
                        } else {
                            drawCatTail(
                                palette = palette,
                                cache = cache,
                                tailPhase = tailPhase,
                                tailTipLag = tailTipLag,
                                bristled = tailBristle
                            )

                            val bodyWidth = 34f + archStretch * 8f
                            val bodyHeight = 26.5f - archStretch * 5f
                            val bodyTop = 6f - archStretch * 6f
                            drawOval(
                                color = palette.coat,
                                topLeft = Offset(-bodyWidth * 0.5f, bodyTop),
                                size = Size(bodyWidth, bodyHeight)
                            )
                            drawOval(
                                color = palette.belly,
                                topLeft = Offset(-9.5f, bodyTop + 5f),
                                size = Size(19f, (bodyHeight - 7f).coerceAtLeast(10f))
                            )
                            drawOval(
                                color = palette.ink,
                                topLeft = Offset(-bodyWidth * 0.5f, bodyTop),
                                size = Size(bodyWidth, bodyHeight),
                                style = STROKE_OUTLINE
                            )

                            rotate(degrees = headTiltDeg, pivot = Offset(0f, 4f)) {
                                drawCatHeadAndFace(
                                    palette = palette,
                                    cache = cache,
                                    leftEarDeg = leftEarDeg,
                                    rightEarDeg = rightEarDeg,
                                    eyeMode = eyeMode,
                                    eyeLookX = eyeLookX,
                                    eyeLookY = eyeLookY,
                                    blink = blink,
                                    cheekPuff = cheekPuff,
                                    yawnOpen = yawnOpen
                                )
                            }

                            drawCatPaw(Offset(-11f + leftPawX, 25.5f + leftPawY), palette)
                            drawCatPaw(Offset(2.5f + rightPawX, 25.5f + rightPawY), palette)
                        }
                    }
                }

                // 4. Micro-particles & signature move FX
                if (showPurrFx) {
                    for (i in 0 until 2) {
                        val rp = (p * 1.4f + i * 0.35f) % 1f
                        val r = 20f + rp * 16f
                        val a = sin(rp * PI.toFloat()).coerceIn(0f, 1f) * 0.55f
                        drawArc(
                            color = palette.purrRipple.copy(alpha = a),
                            startAngle = 210f,
                            sweepAngle = 120f,
                            useCenter = false,
                            topLeft = Offset(-r, -12f - r * 0.6f),
                            size = Size(r * 2f, r * 1.4f),
                            style = Stroke(width = 1.6f, cap = StrokeCap.Round)
                        )
                    }
                    val hp = p
                    drawTinyHeartShape(
                        center = Offset(14f + sin(hp * 6f) * 3f, -24f - hp * 18f),
                        size = 4.2f,
                        color = palette.heart.copy(alpha = sin(hp * PI.toFloat()).coerceIn(0f, 1f)),
                        path = cache.fxPath
                    )
                }

                if (showSlashFx) {
                    val sa = sin(((p - 0.30f) / 0.50f).coerceIn(0f, 1f) * PI.toFloat())
                    cache.slashPath.reset()
                    cache.slashPath.moveTo(12f, -18f)
                    cache.slashPath.quadraticTo(28f, -6f, 22f, 10f)
                    drawPath(cache.slashPath, color = palette.sparkle.copy(alpha = sa * 0.9f), style = STROKE_SLASH)
                    drawFourPointStar(Offset(24f, -4f), 4.0f * sa, palette.yarnHighlight.copy(alpha = sa), cache.fxPath)
                }

                if (showDustPuffs) {
                    val a = sin(dustP * PI.toFloat()).coerceIn(0f, 1f) * 0.55f
                    drawCircle(palette.coatShade.copy(alpha = a), radius = 3.2f + dustP * 4f, center = Offset(-16f - dustP * 10f, 32f))
                    drawCircle(palette.coatShade.copy(alpha = a), radius = 3.0f + dustP * 4f, center = Offset(16f + dustP * 10f, 32f))
                }

                if (showSteamPuffs) {
                    for (i in 0 until 4) {
                        val sp = (t * 1.25f + i * 0.25f) % 1f
                        val a = sin(sp * PI.toFloat()).coerceIn(0f, 1f) * 0.65f
                        drawCircle(
                            color = palette.belly.copy(alpha = a),
                            radius = 2.6f + sp * 3.0f,
                            center = Offset(-18f + i * 12f + sin(sp * 5f) * 2.5f, -20f - sp * 18f)
                        )
                    }
                    drawCrossVeinBadge(Offset(22f, -24f), 1f, palette.warning, cache.fxPath, pulse = 1f + sin(t * 14f) * 0.14f)
                }

                if (showAlert) {
                    drawAlertExclamation(
                        center = Offset(22f, -28f),
                        u = 1f,
                        color = palette.warning,
                        outlineColor = palette.ink,
                        bob = sin(t * 14f) * 2.0f
                    )
                }

                if (showQuestion) {
                    drawQuestionGlyph(
                        center = Offset(22f, -28f),
                        u = 1.15f,
                        color = palette.yarnHighlight,
                        path = cache.fxPath,
                        alpha = questionAlpha
                    )
                }

                if (state.mood == CompanionInteractionMood.POUTING && state.poutWeight > 0.2f) {
                    drawGrumpyCloud(
                        center = Offset(0f, -34f),
                        u = 1.1f,
                        timeSec = t,
                        isDark = palette.isDark,
                        tintColor = palette.purrRipple,
                        alpha = state.poutWeight
                    )
                }

                if (showForgiveHeart) {
                    val ha = sin(ap * PI.toFloat()).coerceIn(0f, 1f)
                    drawTinyHeartShape(
                        center = Offset(0f, -30f - ap * 18f),
                        size = 4.6f + ha * 1.6f,
                        color = palette.heart.copy(alpha = ha),
                        path = cache.fxPath
                    )
                }
            }

            // 5. Laser dot glowing across full stage (outside body scale transform)
            if (showLaserDot) {
                translate(left = laserX * u, top = laserY * u) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                palette.laserGlow.copy(alpha = 0.72f),
                                palette.laserCore.copy(alpha = 0.24f),
                                Color.Transparent
                            ),
                            center = Offset.Zero,
                            radius = 12f * u
                        ),
                        radius = 12f * u,
                        center = Offset.Zero
                    )
                    drawCircle(color = palette.laserCore, radius = 3.2f * u, center = Offset.Zero)
                    drawCircle(color = Color.White, radius = 1.1f * u, center = Offset.Zero)
                }
            }
        }
    }
}

private fun DrawScope.drawCatBackView(
    palette: CatPalette,
    cache: CatRenderCache,
    leftEarDeg: Float,
    rightEarDeg: Float,
    tailPhase: Float,
    tailTipLag: Float
) {
    // Sleek back-turned cat silhouette for POUTING
    drawOval(color = palette.coat, topLeft = Offset(-16.5f, 6f), size = Size(33f, 26f))
    drawOval(color = palette.coatShade.copy(alpha = 0.26f), topLeft = Offset(-10f, 10f), size = Size(20f, 18f))
    drawOval(color = palette.ink, topLeft = Offset(-16.5f, 6f), size = Size(33f, 26f), style = STROKE_OUTLINE)

    rotate(degrees = leftEarDeg, pivot = Offset(-11.5f, -13f)) {
        cache.leftEarPath.reset()
        cache.leftEarPath.moveTo(-17f, -6f)
        cache.leftEarPath.lineTo(-18f, -21f)
        cache.leftEarPath.lineTo(-6.5f, -15.5f)
        cache.leftEarPath.close()
        drawPath(cache.leftEarPath, color = palette.coat)
        drawPath(cache.leftEarPath, color = palette.ink, style = STROKE_OUTLINE)
    }
    rotate(degrees = rightEarDeg, pivot = Offset(11.5f, -13f)) {
        cache.rightEarPath.reset()
        cache.rightEarPath.moveTo(17f, -6f)
        cache.rightEarPath.lineTo(18f, -21f)
        cache.rightEarPath.lineTo(6.5f, -15.5f)
        cache.rightEarPath.close()
        drawPath(cache.rightEarPath, color = palette.coat)
        drawPath(cache.rightEarPath, color = palette.ink, style = STROKE_OUTLINE)
    }

    drawOval(color = palette.coat, topLeft = Offset(-18.5f, -15f), size = Size(37f, 32f))
    drawOval(color = palette.ink, topLeft = Offset(-18.5f, -15f), size = Size(37f, 32f), style = STROKE_OUTLINE)

    // Back-view curled drooping tail
    cache.tailPath.reset()
    cache.tailPath.moveTo(0f, 26f)
    cache.tailPath.cubicTo(-12f, 28f, -19f + tailPhase * 4f, 19f, -15f + tailTipLag * 6f, 12f)
    drawPath(cache.tailPath, color = palette.ink, style = STROKE_TAIL_INK)
    drawPath(cache.tailPath, color = palette.coatShade, style = STROKE_TAIL_COAT)
}

private fun DrawScope.drawCatTail(
    palette: CatPalette,
    cache: CatRenderCache,
    tailPhase: Float,
    tailTipLag: Float,
    bristled: Boolean
) {
    cache.tailPath.reset()
    cache.tailPath.moveTo(-13f, 23.5f)
    cache.tailPath.cubicTo(
        -21.5f, 24.5f,
        -24f + tailPhase * 3.5f, 18.5f - abs(tailPhase) * 2.2f,
        -24.5f + tailTipLag * 8.5f, if (bristled) -3f else 3f - tailTipLag * 2.2f
    )
    if (bristled) {
        drawPath(cache.tailPath, color = palette.ink, style = STROKE_TAIL_PUFF)
        drawPath(cache.tailPath, color = palette.coatShade, style = STROKE_TAIL_COAT)
    } else {
        drawPath(cache.tailPath, color = palette.ink, style = STROKE_TAIL_INK)
        drawPath(cache.tailPath, color = palette.coat, style = STROKE_TAIL_COAT)
    }
}

private fun DrawScope.drawCatHeadAndFace(
    palette: CatPalette,
    cache: CatRenderCache,
    leftEarDeg: Float,
    rightEarDeg: Float,
    eyeMode: Int,
    eyeLookX: Float,
    eyeLookY: Float,
    blink: Float,
    cheekPuff: Float,
    yawnOpen: Float
) {
    rotate(degrees = leftEarDeg, pivot = Offset(-11.5f, -13f)) {
        cache.leftEarPath.reset()
        cache.leftEarPath.moveTo(-17.5f, -6f)
        cache.leftEarPath.lineTo(-18.5f, -22.5f)
        cache.leftEarPath.cubicTo(-18.5f, -24.5f, -16.2f, -25.4f, -14.6f, -24f)
        cache.leftEarPath.lineTo(-6.2f, -16.2f)
        cache.leftEarPath.close()
        drawPath(cache.leftEarPath, color = palette.coat)
        drawPath(cache.leftEarPath, color = palette.ink, style = STROKE_OUTLINE)

        cache.leftEarInnerPath.reset()
        cache.leftEarInnerPath.moveTo(-15.5f, -19.2f)
        cache.leftEarInnerPath.lineTo(-9.6f, -14f)
        cache.leftEarInnerPath.lineTo(-15.5f, -10.8f)
        cache.leftEarInnerPath.close()
        drawPath(cache.leftEarInnerPath, color = palette.earInner)
    }

    rotate(degrees = rightEarDeg, pivot = Offset(11.5f, -13f)) {
        cache.rightEarPath.reset()
        cache.rightEarPath.moveTo(17.5f, -6f)
        cache.rightEarPath.lineTo(18.5f, -22.5f)
        cache.rightEarPath.cubicTo(18.5f, -24.5f, 16.2f, -25.4f, 14.6f, -24f)
        cache.rightEarPath.lineTo(6.2f, -16.2f)
        cache.rightEarPath.close()
        drawPath(cache.rightEarPath, color = palette.coat)
        drawPath(cache.rightEarPath, color = palette.ink, style = STROKE_OUTLINE)

        cache.rightEarInnerPath.reset()
        cache.rightEarInnerPath.moveTo(15.5f, -19.2f)
        cache.rightEarInnerPath.lineTo(9.6f, -14f)
        cache.rightEarInnerPath.lineTo(15.5f, -10.8f)
        cache.rightEarInnerPath.close()
        drawPath(cache.rightEarInnerPath, color = palette.earInner)
    }

    val cs = cheekPuff * 2.2f
    cache.headPath.reset()
    cache.headPath.moveTo(-18f, -7f)
    cache.headPath.cubicTo(-12f, -17f, 12f, -17f, 18f, -7f)
    cache.headPath.cubicTo(21f + cs, -2f, 21f + cs, 4f, 19.5f + cs, 7f)
    cache.headPath.cubicTo(17f, 15.5f, 9f, 18.5f, 0f, 18.5f)
    cache.headPath.cubicTo(-9f, 18.5f, -17f, 15.5f, -19.5f - cs, 7f)
    cache.headPath.cubicTo(-21f - cs, 4f, -21f - cs, -2f, -18f, -7f)
    cache.headPath.close()
    drawPath(cache.headPath, color = palette.coat)
    drawPath(cache.headPath, color = palette.ink, style = STROKE_OUTLINE)

    val wc = palette.ink.copy(alpha = 0.56f)
    drawLine(wc, Offset(-16.5f, 3.5f), Offset(-25.5f, 2f), strokeWidth = 1.3f, cap = StrokeCap.Round)
    drawLine(wc, Offset(-16.5f, 6.5f), Offset(-25.5f, 8f), strokeWidth = 1.3f, cap = StrokeCap.Round)
    drawLine(wc, Offset(16.5f, 3.5f), Offset(25.5f, 2f), strokeWidth = 1.3f, cap = StrokeCap.Round)
    drawLine(wc, Offset(16.5f, 6.5f), Offset(25.5f, 8f), strokeWidth = 1.3f, cap = StrokeCap.Round)

    val blush = if (eyeMode == 2 || cheekPuff > 0f) palette.warning.copy(alpha = 0.45f) else palette.earInner.copy(alpha = 0.48f)
    drawOval(blush, topLeft = Offset(-15.5f, 4f), size = Size(6.2f + cheekPuff * 2f, 3.6f))
    drawOval(blush, topLeft = Offset(9.3f - cheekPuff * 2f, 4f), size = Size(6.2f + cheekPuff * 2f, 3.6f))

    drawCatEyes(Offset(-8.2f, 0.2f), Offset(8.2f, 0.2f), palette, cache, eyeMode, eyeLookX, eyeLookY, blink)

    cache.nosePath.reset()
    cache.nosePath.moveTo(-2.3f, 4.2f)
    cache.nosePath.lineTo(2.3f, 4.2f)
    cache.nosePath.lineTo(0f, 7f)
    cache.nosePath.close()
    drawPath(cache.nosePath, color = palette.earInner)
    drawPath(cache.nosePath, color = palette.ink, style = STROKE_NOSE)

    if (yawnOpen > 0.15f) {
        drawOval(
            color = palette.earInner,
            topLeft = Offset(-2.6f, 8.2f),
            size = Size(5.2f, 3.2f + yawnOpen * 3.8f)
        )
        drawOval(
            color = palette.ink,
            topLeft = Offset(-2.6f, 8.2f),
            size = Size(5.2f, 3.2f + yawnOpen * 3.8f),
            style = Stroke(width = 1.5f)
        )
    } else {
        cache.mouthPath.reset()
        if (eyeMode == 2) {
            cache.mouthPath.moveTo(-3.4f, 10.6f)
            cache.mouthPath.quadraticTo(0f, 8.0f, 3.4f, 10.6f)
        } else {
            cache.mouthPath.moveTo(-4.2f, 9.2f)
            cache.mouthPath.quadraticTo(-2.1f, 11.4f, 0f, 9.2f)
            cache.mouthPath.quadraticTo(2.1f, 11.4f, 4.2f, 9.2f)
        }
        drawPath(cache.mouthPath, color = palette.ink, style = STROKE_FEATURE)
    }
}

private fun DrawScope.drawCatEyes(
    leftCenter: Offset,
    rightCenter: Offset,
    palette: CatPalette,
    cache: CatRenderCache,
    eyeMode: Int,
    lookX: Float,
    lookY: Float,
    blink: Float
) {
    when {
        eyeMode == 1 -> {
            for (c in 0..1) {
                val pt = if (c == 0) leftCenter else rightCenter
                cache.eyePath.reset()
                cache.eyePath.moveTo(pt.x - 3.2f, pt.y + 1f)
                cache.eyePath.quadraticTo(pt.x, pt.y - 3f, pt.x + 3.2f, pt.y + 1f)
                drawPath(cache.eyePath, color = palette.ink, style = STROKE_FEATURE)
            }
        }
        eyeMode == 2 -> {
            // Narrowed glare + angry brows
            for (c in 0..1) {
                val pt = if (c == 0) leftCenter else rightCenter
                drawOval(
                    color = palette.ink,
                    topLeft = Offset(pt.x - 2.9f, pt.y - 1.3f),
                    size = Size(5.8f, 2.7f)
                )
            }
            cache.browPath.reset()
            cache.browPath.moveTo(leftCenter.x - 3.8f, leftCenter.y - 4.2f)
            cache.browPath.lineTo(leftCenter.x + 2.8f, leftCenter.y - 1.8f)
            cache.browPath.moveTo(rightCenter.x + 3.8f, rightCenter.y - 4.2f)
            cache.browPath.lineTo(rightCenter.x - 2.8f, rightCenter.y - 1.8f)
            drawPath(cache.browPath, color = palette.ink, style = STROKE_FEATURE)
        }
        eyeMode == 3 -> {
            // Smug half-lid eyes
            for (c in 0..1) {
                val pt = if (c == 0) leftCenter else rightCenter
                drawOval(
                    color = palette.ink,
                    topLeft = Offset(pt.x - 2.8f, pt.y - 0.6f),
                    size = Size(5.6f, 2.6f)
                )
                drawLine(palette.ink, Offset(pt.x - 3.2f, pt.y - 0.6f), Offset(pt.x + 3.2f, pt.y - 0.6f), strokeWidth = 1.7f, cap = StrokeCap.Round)
            }
        }
        eyeMode == 4 -> {
            // Wide excited zoomies eyes
            for (c in 0..1) {
                val pt = if (c == 0) leftCenter else rightCenter
                drawCircle(palette.ink, radius = 3.5f, center = Offset(pt.x + lookX * 0.4f, pt.y + lookY * 0.4f))
                drawCircle(Color.White, radius = 1.25f, center = Offset(pt.x - 1.0f + lookX * 0.3f, pt.y - 1.0f + lookY * 0.3f))
            }
        }
        blink > 0.7f -> {
            for (c in 0..1) {
                val pt = if (c == 0) leftCenter else rightCenter
                cache.eyePath.reset()
                cache.eyePath.moveTo(pt.x - 3f, pt.y + 0.4f)
                cache.eyePath.quadraticTo(pt.x, pt.y + 2.4f, pt.x + 3f, pt.y + 0.4f)
                drawPath(cache.eyePath, color = palette.ink, style = STROKE_FEATURE)
            }
        }
        else -> {
            val ry = (2.9f * (1f - blink * 0.75f)).coerceAtLeast(0.8f)
            for (c in 0..1) {
                val pt = if (c == 0) leftCenter else rightCenter
                val cx = pt.x + lookX * 0.5f
                val cy = pt.y + lookY * 0.5f
                drawOval(palette.ink, topLeft = Offset(cx - 2.8f, cy - ry), size = Size(5.6f, ry * 2f))
                if (ry > 1.5f) {
                    drawCircle(Color.White, radius = 0.95f, center = Offset(cx - 0.8f, cy - 0.8f))
                }
            }
        }
    }
}

private fun DrawScope.drawCatPaw(topLeft: Offset, palette: CatPalette) {
    drawOval(color = palette.coat, topLeft = topLeft, size = Size(8.5f, 6f))
    drawOval(color = palette.ink, topLeft = topLeft, size = Size(8.5f, 6f), style = STROKE_PAW)
}

private fun DrawScope.drawYarnBallProp(
    palette: CatPalette,
    cache: CatRenderCache,
    offsetX: Float,
    offsetY: Float,
    rollDeg: Float,
    threadLoop: Float,
    alpha: Float
) {
    val yarnCenter = Offset(25.5f + offsetX, 24.5f + offsetY)
    val yarnRadius = 8.4f

    cache.yarnThreadPath.reset()
    cache.yarnThreadPath.moveTo(yarnCenter.x - 4f, yarnCenter.y + 7f)
    if (threadLoop > 0.05f) {
        val lift = threadLoop * 12f
        cache.yarnThreadPath.cubicTo(yarnCenter.x - 10f, yarnCenter.y + 12f - lift, 10f, 34f - lift, 8f, 31f)
    } else {
        cache.yarnThreadPath.cubicTo(yarnCenter.x - 9f, yarnCenter.y + 10.5f, yarnCenter.x - 13f, yarnCenter.y + 6.5f, yarnCenter.x - 17f, yarnCenter.y + 8.5f)
    }
    drawPath(cache.yarnThreadPath, color = palette.yarnMain.copy(alpha = alpha), style = STROKE_YARN_THREAD)

    rotate(degrees = rollDeg, pivot = yarnCenter) {
        cache.yarnClipPath.reset()
        cache.yarnClipPath.addOval(Rect(center = yarnCenter, radius = yarnRadius))
        clipPath(cache.yarnClipPath) {
            drawCircle(color = palette.yarnMain.copy(alpha = alpha), radius = yarnRadius, center = yarnCenter)
            drawArc(
                color = palette.yarnHighlight.copy(alpha = alpha),
                startAngle = 210f,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = Offset(yarnCenter.x - 10f, yarnCenter.y - 6f),
                size = Size(18f, 16f),
                style = STROKE_YARN_ARC
            )
            drawArc(
                color = palette.yarnHighlight.copy(alpha = 0.85f * alpha),
                startAngle = 20f,
                sweepAngle = 125f,
                useCenter = false,
                topLeft = Offset(yarnCenter.x - 7f, yarnCenter.y - 9f),
                size = Size(17f, 16f),
                style = STROKE_YARN_ARC
            )
            drawArc(
                color = palette.yarnHighlight.copy(alpha = 0.65f * alpha),
                startAngle = 110f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(yarnCenter.x - 8f, yarnCenter.y - 2f),
                size = Size(16f, 14f),
                style = STROKE_YARN_ARC
            )
        }
        drawCircle(color = palette.ink.copy(alpha = alpha), radius = yarnRadius, center = yarnCenter, style = STROKE_PAW)
    }
}
