package com.unideck.app.ui.companions.freeday

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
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
import kotlin.math.sin

val CAT_STORY_BEATS = listOf(
    "Claimed the best sunbeam. This yarn ball isn't going to bat itself.",
    "No classes on radar - switching straight to airplane-ears mode.",
    "Tangled in yarn, untangled from deadlines. Pure bliss.",
    "Checking the schedule... nope, still my nap window.",
    "Official decree: hydrate, stretch, and loaf like a pro."
)

const val CAT_WARNING_CAPTION = "Hands off the yarn!"
const val CAT_TANTRUM_CAPTION = "Hiss! Personal space, please!"
const val CAT_PEEK_CAPTION = "Are you done poking me yet?"

// Cached Strokes in normalized 72-unit cat space (2.4f == 2.4.dp at 72.dp buddy height)
private val STROKE_OUTLINE = Stroke(width = 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
private val STROKE_PAW = Stroke(width = 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
private val STROKE_TAIL_INK = Stroke(width = 8.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
private val STROKE_TAIL_COAT = Stroke(width = 4.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
private val STROKE_TAIL_BRISTLE = Stroke(width = 10.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
private val STROKE_WHISKER = Stroke(width = 1.35f, cap = StrokeCap.Round)
private val STROKE_FEATURE = Stroke(width = 1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
private val STROKE_NOSE = Stroke(width = 1.25f, join = StrokeJoin.Round)
private val STROKE_YARN_THREAD = Stroke(width = 2.0f, cap = StrokeCap.Round)
private val STROKE_YARN_ARC = Stroke(width = 1.65f, cap = StrokeCap.Round)
private val STROKE_PARTICLE = Stroke(width = 1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round)

private class CatRenderCache {
    // Cat geometry paths
    val headPath = Path()
    val leftEarPath = Path()
    val leftEarInnerPath = Path()
    val rightEarPath = Path()
    val rightEarInnerPath = Path()
    val tailPath = Path()
    val nosePath = Path()
    val mouthPath = Path()
    val browPath = Path()
    val eyePath = Path()
    val yarnClipPath = Path()
    val yarnThreadPath = Path()
    val particlePath = Path()
}

private data class CatPalette(
    val coat: Color,
    val coatShade: Color,
    val earInner: Color,
    val belly: Color,
    val ink: Color,
    val yarnMain: Color,
    val yarnHighlight: Color,
    val heart: Color,
    val warning: Color,
    val isDark: Boolean
)

@Composable
fun CatFreeDayCompanionCanvas(
    state: FreeDayCompanionFrameState,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f
    val palette = remember(cs, isDark) {
        val coat = lerp(Color(0xFFFFC2D4), cs.primary, 0.18f)
        CatPalette(
            coat = coat,
            coatShade = lerp(coat, Color(0xFFD6869E), 0.32f),
            earInner = lerp(Color(0xFFFF85A1), cs.tertiary, 0.25f),
            belly = Color(0xFFFFF5F8),
            ink = Color(0xFF281A2B),
            yarnMain = lerp(Color(0xFF7C6CF6), cs.primary, 0.38f),
            yarnHighlight = lerp(Color(0xFFC8BFFF), cs.primaryContainer, 0.45f),
            heart = Color(0xFFFF6B95),
            warning = lerp(Color(0xFFFF8A47), cs.error, 0.35f),
            isDark = isDark
        )
    }

    val cache = remember { CatRenderCache() }

    // Direct transparent Canvas: companion + subtle contact shadow + Yarn Ball prop only
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .semantics {
                role = Role.Button
                contentDescription = "Cat study buddy"
            }
            .pointerInput(onTap) {
                detectTapGestures { onTap() }
            }
    ) {
        drawCatForeground(
            state = state,
            palette = palette,
            cache = cache
        )
    }
}

private fun DrawScope.drawCatForeground(
    state: FreeDayCompanionFrameState,
    palette: CatPalette,
    cache: CatRenderCache
) {
    val w = size.width
    val h = size.height
    if (w <= 1f || h <= 1f) return

    val unit = (76.dp.toPx() / 72f).coerceAtLeast(0.5f)
    val baseY = h * 0.52f

    if (state.mood == FreeDayCompanionMood.PEEKING) {
        drawPeekingCat(
            state = state,
            palette = palette,
            cache = cache,
            unit = unit,
            w = w,
            h = h
        )
        return
    }

    val centerX = w * 0.5f + state.offsetXFraction * (w * 0.5f)

    // Compute 12-principles kinematics per mood & trick
    var bodyOffsetX = 0f
    var bodyOffsetY = 0f
    var bodyRotationDeg = 0f
    var stretch = 0f
    var headTiltDeg = 0f
    var leftEarDeg = 0f
    var rightEarDeg = 0f
    var tailPhase = sin(state.idleTimeSec * 2.1f)
    var tailTipLag = sin(state.idleTimeSec * 2.1f - 0.75f)
    var tailBristle = false
    var leftPawOffsetY = 0f
    var rightPawOffsetY = 0f
    var rightPawToYarn = false
    var yarnOffsetX = 0f
    var yarnOffsetY = 0f
    var yarnRollDeg = sin(state.idleTimeSec * 1.4f) * 4f
    var yarnThreadLoop = 0f
    var eyeMode = 0 // 0=neutral, 1=happy(^ ^), 2=grumpy(> <), 3=furrowed
    var blink = state.blinkAmount.coerceIn(0f, 1f)
    var cheekPuff = 0f

    // Quiet idle subtle breathing (+-1.5.dp)
    val breathWave = sin(state.idleTimeSec * 1.8f)
    stretch += breathWave * 0.018f

    when (state.mood) {
        FreeDayCompanionMood.IDLE -> {
            bodyOffsetY += breathWave * 1.5f
            headTiltDeg = sin(state.idleTimeSec * 1.0f) * 1.4f
        }

        FreeDayCompanionMood.TRICK -> {
            val p = state.trickProgress.coerceIn(0f, 1f)
            when (state.activeTrickIndex % 7) {
                0 -> {
                    // Trick 0: Yarn Pounce & Reel-In (bats yarn rolling -> wiggling crouch -> pounce -> reel back)
                    if (p < 0.22f) {
                        val ap = p / 0.22f
                        val wiggle = sin(ap * 24f) * 3.5f
                        stretch = -0.18f * sin(ap * PI.toFloat() * 0.5f)
                        bodyOffsetY += 3.5f * sin(ap * PI.toFloat() * 0.5f)
                        bodyRotationDeg = wiggle
                        headTiltDeg = 6f * sin(ap * PI.toFloat())
                    } else if (p < 0.62f) {
                        val jp = (p - 0.22f) / 0.40f
                        val arc = sin(jp * PI.toFloat())
                        bodyOffsetX = arc * 12f
                        bodyOffsetY = -arc * 16f
                        stretch += if (jp < 0.5f) arc * 0.18f else -((jp - 0.5f) * 2f) * 0.14f
                        bodyRotationDeg = sin(jp * 2f * PI.toFloat()) * 7f
                        rightPawToYarn = jp in 0.45f..0.95f
                    } else {
                        val lp = (p - 0.62f) / 0.38f
                        stretch -= sin(lp * PI.toFloat()) * 0.12f * (1f - lp)
                        bodyOffsetX = (1f - lp) * 6f
                    }
                    if (p in 0.18f..0.96f) {
                        val yp = (p - 0.18f) / 0.78f
                        val rollOut = sin(yp * PI.toFloat())
                        yarnOffsetX = rollOut * 22f
                        yarnOffsetY = -abs(sin(yp * 3f * PI.toFloat())) * 3.2f * rollOut
                        yarnRollDeg = yp * 420f
                        yarnThreadLoop = rollOut
                    }
                }

                1 -> {
                    // Trick 1: Belly-Up Air Knead (rolls onto back, curled paws knead, ^ ^ purr-squint + hearts)
                    val flopAngle = when {
                        p < 0.20f -> (p / 0.20f) * 165f
                        p < 0.82f -> 165f + sin((p - 0.20f) * 8f) * 2.5f
                        else -> (1f - (p - 0.82f) / 0.18f) * 165f
                    }
                    bodyRotationDeg = flopAngle
                    val knead = sin(p * 6f * PI.toFloat())
                    leftPawOffsetY = max(0f, knead) * 3.6f
                    rightPawOffsetY = max(0f, -knead) * 3.6f
                    if (p in 0.20f..0.82f) {
                        eyeMode = 1
                        tailTipLag = sin(p * 10f) * 1.8f
                    }
                }

                2 -> {
                    // Trick 2: High-Spring Air Swat (crouches low -> springs twisting mid-air to swat -> lands)
                    when {
                        p < 0.18f -> {
                            val c = p / 0.18f
                            stretch = -0.20f * sin(c * PI.toFloat() * 0.5f)
                            bodyOffsetY = 4f * c
                        }
                        p < 0.72f -> {
                            val jp = (p - 0.18f) / 0.54f
                            val arc = sin(jp * PI.toFloat())
                            bodyOffsetY = -arc * 24f
                            bodyRotationDeg = sin(jp * 2f * PI.toFloat()) * 24f
                            stretch = 0.18f * arc
                            rightPawOffsetY = -10f * arc
                            leftEarDeg = -14f * arc
                            rightEarDeg = 14f * arc
                        }
                        else -> {
                            val lp = (p - 0.72f) / 0.28f
                            stretch = -0.14f * sin(lp * PI.toFloat())
                            bodyOffsetY = 2f * sin(lp * PI.toFloat())
                        }
                    }
                }

                3 -> {
                    // Trick 3: Tail-Chase Spin (spins twice chasing tail tip -> stops abruptly -> slow blink)
                    if (p < 0.70f) {
                        val sp = p / 0.70f
                        bodyRotationDeg = sp * 720f
                        tailPhase = sin(sp * 16f) * 1.8f
                        tailTipLag = cos(sp * 16f) * 2.0f
                        bodyOffsetY = -sin(sp * PI.toFloat()) * 6f
                        headTiltDeg = 18f
                    } else {
                        val bp = (p - 0.70f) / 0.30f
                        blink = sin(bp * PI.toFloat())
                    }
                }

                4 -> {
                    // Trick 4: Cat Loaf & Tuck (tucks into compact loaf with ^ ^ sleepy eyes + S-curve tail curl)
                    val loaf = sin(p * PI.toFloat())
                    stretch = -0.22f * loaf
                    bodyOffsetY = 5.5f * loaf
                    leftPawOffsetY = -3f * loaf
                    rightPawOffsetY = -3f * loaf
                    tailPhase = -1.2f * loaf
                    tailTipLag = 0.8f * loaf
                    eyeMode = if (loaf > 0.45f) 1 else 0
                }

                5 -> {
                    // Trick 5: Dramatic Stretch & Yawn (long downward bow stretch with arched back -> snap back)
                    val bow = sin(p * PI.toFloat())
                    stretch = -0.18f * bow
                    bodyRotationDeg = -16f * bow
                    bodyOffsetY = 4f * bow
                    headTiltDeg = 14f * bow
                    leftEarDeg = -10f * bow
                    rightEarDeg = 10f * bow
                    tailTipLag = -1.6f * bow
                    eyeMode = if (bow > 0.4f) 1 else 0
                }

                else -> {
                    // Trick 6: Yarn-Tangle Untangle (yarn hops onto head briefly -> quick head-shake drops it)
                    if (p < 0.65f) {
                        val hp = p / 0.65f
                        val arc = sin(hp * PI.toFloat())
                        yarnOffsetX = -17f * arc
                        yarnOffsetY = -38f * arc
                        yarnRollDeg = hp * 260f
                        yarnThreadLoop = arc
                        headTiltDeg = sin(hp * 12f) * 8f
                        stretch = -0.06f * arc
                    } else {
                        val sh = (p - 0.65f) / 0.35f
                        headTiltDeg = sin(sh * 34f) * 18f * (1f - sh)
                        leftEarDeg = sin(sh * 34f) * 14f
                        rightEarDeg = -sin(sh * 34f) * 14f
                    }
                }
            }
        }

        FreeDayCompanionMood.ANNOYED_WARNING -> {
            // Furrowed brows, jitter, "!" particle, protective yarn tug
            val jitter = sin(state.idleTimeSec * 46f) * 1.4f
            bodyOffsetX = jitter
            leftEarDeg = -22f
            rightEarDeg = 22f
            eyeMode = 3
            rightPawToYarn = true
            yarnOffsetX = -6.5f
            tailPhase = sin(state.idleTimeSec * 8f) * 0.9f
        }

        FreeDayCompanionMood.TANTRUM -> {
            // Puffed cheeks, frustration squiggle, steam puffs, tail-bristle, ~25 deg turn away
            val dir = if (state.exitDirection >= 0f) -1f else 1f
            bodyRotationDeg = dir * 25f
            headTiltDeg = dir * 8f
            leftEarDeg = -28f
            rightEarDeg = 28f
            eyeMode = 2
            cheekPuff = 1f
            tailBristle = true
            tailPhase = sin(state.idleTimeSec * 12f) * 0.7f
            yarnOffsetX = -8f
        }

        FreeDayCompanionMood.OFF_SCREEN -> {
            // Tugs yarn ball and stalks off-screen
            val stride = sin(state.idleTimeSec * 14f)
            bodyOffsetY = -abs(stride) * 2.4f
            leftPawOffsetY = stride * 2.8f
            rightPawOffsetY = -stride * 2.8f
            leftEarDeg = -18f
            rightEarDeg = 18f
            eyeMode = 3
            rightPawToYarn = true
            yarnOffsetX = -7f
        }

        FreeDayCompanionMood.PEEKING -> Unit
    }

    val scaleY = (1f + stretch).coerceIn(0.75f, 1.32f)
    val scaleX = (1f / (1f + stretch * 0.85f)).coerceIn(0.76f, 1.32f)

    // Soft diffused ground shadow ellipse beneath paws and yarn ball (zero hard border)
    val shadowFade = (1f - (abs(state.offsetXFraction) - 0.65f).coerceAtLeast(0f) / 0.5f).coerceIn(0f, 1f)
    if (shadowFade > 0.01f) {
        val jumpShrink = (1f - abs(bodyOffsetY) / 48f).coerceIn(0.65f, 1f)
        val shadowCenterX = centerX + (bodyOffsetX + 6f) * unit
        val shadowCenterY = baseY + 35.5f * unit
        drawDiffusedGroundShadow(
            center = Offset(shadowCenterX, shadowCenterY),
            halfWidth = 36f * unit * jumpShrink,
            halfHeight = 6.2f * unit * jumpShrink,
            alpha = (if (palette.isDark) 0.28f else 0.20f) * shadowFade
        )
    }

    translate(left = centerX + bodyOffsetX * unit, top = baseY + bodyOffsetY * unit) {
        scale(scale = unit, pivot = Offset.Zero) {
            // Pivot squash & stretch at ground contact (0f, 34f)
            scale(scaleX = scaleX, scaleY = scaleY, pivot = Offset(0f, 34f)) {
                rotate(degrees = bodyRotationDeg, pivot = Offset(0f, 16f)) {
                    // 1. Articulated phase-lagged S-curve tail behind body
                    drawArticulatedTail(
                        palette = palette,
                        cache = cache,
                        tailPhase = tailPhase,
                        tailTipLag = tailTipLag,
                        bristled = tailBristle
                    )

                    // 2. Sitting kitty body + belly patch
                    drawOval(color = palette.coat, topLeft = Offset(-17f, 6f), size = Size(34f, 26.5f))
                    drawOval(color = palette.belly, topLeft = Offset(-9.5f, 11f), size = Size(19f, 19f))
                    drawOval(
                        color = palette.ink,
                        topLeft = Offset(-17f, 6f),
                        size = Size(34f, 26.5f),
                        style = STROKE_OUTLINE
                    )

                    // 3. Head, independent ears, whiskers, cheeks, eyes, brows, nose, mouth
                    rotate(degrees = headTiltDeg, pivot = Offset(0f, 4f)) {
                        drawCatHeadAndFace(
                            palette = palette,
                            cache = cache,
                            leftEarDeg = leftEarDeg,
                            rightEarDeg = rightEarDeg,
                            eyeMode = eyeMode,
                            blink = blink,
                            cheekPuff = cheekPuff
                        )
                    }

                    // 4. Front paws (supporting kneading / yarn tug / flopped curled paws)
                    val isFlopped = abs(bodyRotationDeg) > 100f
                    val pawLift = if (isFlopped) -4f else 0f
                    drawCatPaw(
                        topLeft = Offset(-11f, 25.5f + leftPawOffsetY + pawLift),
                        palette = palette
                    )
                    val rightPawX = if (rightPawToYarn) 9.5f else 2.5f
                    drawCatPaw(
                        topLeft = Offset(rightPawX, 25.5f + rightPawOffsetY + pawLift),
                        palette = palette
                    )
                }

                // 5. Yarn Ball Prop + Dynamic Bezier Trailing Thread
                drawYarnBallProp(
                    palette = palette,
                    cache = cache,
                    offsetX = yarnOffsetX,
                    offsetY = yarnOffsetY,
                    rollDeg = yarnRollDeg,
                    threadLoop = yarnThreadLoop
                )
            }

            // 6. Mood & Trick Particles (zero-allocation deterministic slots)
            drawCatParticles(state = state, palette = palette, cache = cache)
        }
    }
}

private fun DrawScope.drawDiffusedGroundShadow(
    center: Offset,
    halfWidth: Float,
    halfHeight: Float,
    alpha: Float
) {
    // Layered soft-alpha ovals for a ring-free diffused contact shadow
    for (layer in 0..2) {
        val expand = 1f + layer * 0.28f
        val layerAlpha = alpha * (0.48f - layer * 0.14f)
        if (layerAlpha > 0.005f) {
            drawOval(
                color = Color.Black.copy(alpha = layerAlpha),
                topLeft = Offset(center.x - halfWidth * expand, center.y - halfHeight * expand),
                size = Size(halfWidth * 2f * expand, halfHeight * 2f * expand)
            )
        }
    }
}

private fun DrawScope.drawArticulatedTail(
    palette: CatPalette,
    cache: CatRenderCache,
    tailPhase: Float,
    tailTipLag: Float,
    bristled: Boolean
) {
    val baseX = -13.0f
    val baseY = 23.5f
    val midX = -20.5f + tailPhase * 2.6f
    val midY = 17.5f - abs(tailPhase) * 2.0f
    val tipX = -24.5f + tailTipLag * 6.0f
    val tipY = if (bristled) -2f else 3.5f - tailTipLag * 2.2f

    cache.tailPath.reset()
    cache.tailPath.moveTo(baseX, baseY)
    cache.tailPath.cubicTo(
        baseX - 8.5f, baseY + 1.2f,
        midX - 3.5f, midY + 4.2f,
        tipX, tipY
    )

    if (bristled) {
        drawPath(path = cache.tailPath, color = palette.ink, style = STROKE_TAIL_BRISTLE)
        drawPath(path = cache.tailPath, color = palette.coatShade, style = STROKE_TAIL_COAT)
    } else {
        drawPath(path = cache.tailPath, color = palette.ink, style = STROKE_TAIL_INK)
        drawPath(path = cache.tailPath, color = palette.coat, style = STROKE_TAIL_COAT)
    }
}

private fun DrawScope.drawCatHeadAndFace(
    palette: CatPalette,
    cache: CatRenderCache,
    leftEarDeg: Float,
    rightEarDeg: Float,
    eyeMode: Int,
    blink: Float,
    cheekPuff: Float
) {
    // Left Ear (articulated independently for ear-flick & airplane-ears)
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

    // Right Ear (articulated independently)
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

    // Rounded cat head
    val cheekSpread = cheekPuff * 2.2f
    cache.headPath.reset()
    cache.headPath.moveTo(-18f, -7f)
    cache.headPath.cubicTo(-12f, -17f, 12f, -17f, 18f, -7f)
    cache.headPath.cubicTo(21f + cheekSpread, -2f, 21f + cheekSpread, 4f, 19.5f + cheekSpread, 7f)
    cache.headPath.cubicTo(17f, 15.5f, 9f, 18.5f, 0f, 18.5f)
    cache.headPath.cubicTo(-9f, 18.5f, -17f, 15.5f, -19.5f - cheekSpread, 7f)
    cache.headPath.cubicTo(-21f - cheekSpread, 4f, -21f - cheekSpread, -2f, -18f, -7f)
    cache.headPath.close()
    drawPath(cache.headPath, color = palette.coat)
    drawPath(cache.headPath, color = palette.ink, style = STROKE_OUTLINE)

    // Whiskers
    val whiskerColor = palette.ink.copy(alpha = 0.55f)
    drawLine(whiskerColor, Offset(-16.5f, 3.5f), Offset(-25.5f, 2f), strokeWidth = 1.35f, cap = StrokeCap.Round)
    drawLine(whiskerColor, Offset(-16.5f, 6.5f), Offset(-25.5f, 8f), strokeWidth = 1.35f, cap = StrokeCap.Round)
    drawLine(whiskerColor, Offset(16.5f, 3.5f), Offset(25.5f, 2f), strokeWidth = 1.35f, cap = StrokeCap.Round)
    drawLine(whiskerColor, Offset(16.5f, 6.5f), Offset(25.5f, 8f), strokeWidth = 1.35f, cap = StrokeCap.Round)

    // Cheek blush
    val blushColor = if (eyeMode == 2 || cheekPuff > 0f) {
        palette.warning.copy(alpha = 0.45f)
    } else {
        palette.earInner.copy(alpha = 0.48f)
    }
    drawOval(color = blushColor, topLeft = Offset(-15.5f, 4f), size = Size(6.2f + cheekPuff * 2f, 3.6f))
    drawOval(color = blushColor, topLeft = Offset(9.3f - cheekPuff * 2f, 4f), size = Size(6.2f + cheekPuff * 2f, 3.6f))

    // Eyes (neutral, blink, happy ^ ^, grumpy > <, furrowed)
    drawCatEyes(
        leftCenter = Offset(-8.2f, 0.2f),
        rightCenter = Offset(8.2f, 0.2f),
        palette = palette,
        cache = cache,
        eyeMode = eyeMode,
        blink = blink
    )

    // Tiny triangle nose
    cache.nosePath.reset()
    cache.nosePath.moveTo(-2.3f, 4.2f)
    cache.nosePath.lineTo(2.3f, 4.2f)
    cache.nosePath.lineTo(0f, 7f)
    cache.nosePath.close()
    drawPath(cache.nosePath, color = palette.earInner)
    drawPath(cache.nosePath, color = palette.ink, style = STROKE_NOSE)

    // Mouth ("w" cat smile or hiss/frown in warning/tantrum)
    cache.mouthPath.reset()
    if (eyeMode == 2 || eyeMode == 3) {
        cache.mouthPath.moveTo(-3.4f, 10.6f)
        cache.mouthPath.quadraticTo(0f, 8.2f, 3.4f, 10.6f)
    } else {
        cache.mouthPath.moveTo(-4.2f, 9.2f)
        cache.mouthPath.quadraticTo(-2.1f, 11.4f, 0f, 9.2f)
        cache.mouthPath.quadraticTo(2.1f, 11.4f, 4.2f, 9.2f)
    }
    drawPath(cache.mouthPath, color = palette.ink, style = STROKE_FEATURE)
}

private fun DrawScope.drawCatEyes(
    leftCenter: Offset,
    rightCenter: Offset,
    palette: CatPalette,
    cache: CatRenderCache,
    eyeMode: Int,
    blink: Float
) {
    when {
        eyeMode == 1 -> {
            // Happy ^ ^ purr-squint eyes
            cache.eyePath.reset()
            cache.eyePath.moveTo(leftCenter.x - 3.2f, leftCenter.y + 1f)
            cache.eyePath.quadraticTo(leftCenter.x, leftCenter.y - 3f, leftCenter.x + 3.2f, leftCenter.y + 1f)
            drawPath(cache.eyePath, color = palette.ink, style = STROKE_FEATURE)

            cache.eyePath.reset()
            cache.eyePath.moveTo(rightCenter.x - 3.2f, rightCenter.y + 1f)
            cache.eyePath.quadraticTo(rightCenter.x, rightCenter.y - 3f, rightCenter.x + 3.2f, rightCenter.y + 1f)
            drawPath(cache.eyePath, color = palette.ink, style = STROKE_FEATURE)
        }

        eyeMode == 2 -> {
            // Grumpy > < eyes
            cache.eyePath.reset()
            cache.eyePath.moveTo(leftCenter.x - 2.8f, leftCenter.y - 2.2f)
            cache.eyePath.lineTo(leftCenter.x + 2.2f, leftCenter.y)
            cache.eyePath.lineTo(leftCenter.x - 2.8f, leftCenter.y + 2.2f)
            drawPath(cache.eyePath, color = palette.ink, style = STROKE_FEATURE)

            cache.eyePath.reset()
            cache.eyePath.moveTo(rightCenter.x + 2.8f, rightCenter.y - 2.2f)
            cache.eyePath.lineTo(rightCenter.x - 2.2f, rightCenter.y)
            cache.eyePath.lineTo(rightCenter.x + 2.8f, rightCenter.y + 2.2f)
            drawPath(cache.eyePath, color = palette.ink, style = STROKE_FEATURE)
        }

        blink > 0.72f -> {
            // Closed blink arc
            cache.eyePath.reset()
            cache.eyePath.moveTo(leftCenter.x - 3f, leftCenter.y + 0.4f)
            cache.eyePath.quadraticTo(leftCenter.x, leftCenter.y + 2.4f, leftCenter.x + 3f, leftCenter.y + 0.4f)
            drawPath(cache.eyePath, color = palette.ink, style = STROKE_FEATURE)

            cache.eyePath.reset()
            cache.eyePath.moveTo(rightCenter.x - 3f, rightCenter.y + 0.4f)
            cache.eyePath.quadraticTo(rightCenter.x, rightCenter.y + 2.4f, rightCenter.x + 3f, rightCenter.y + 0.4f)
            drawPath(cache.eyePath, color = palette.ink, style = STROKE_FEATURE)
        }

        else -> {
            // Neutral open eyes (with partial blink compression)
            val ry = (2.9f * (1f - blink * 0.75f)).coerceAtLeast(0.7f)
            drawOval(
                color = palette.ink,
                topLeft = Offset(leftCenter.x - 2.8f, leftCenter.y - ry),
                size = Size(5.6f, ry * 2f)
            )
            drawOval(
                color = palette.ink,
                topLeft = Offset(rightCenter.x - 2.8f, rightCenter.y - ry),
                size = Size(5.6f, ry * 2f)
            )
            if (ry > 1.5f) {
                drawCircle(Color.White, radius = 0.95f, center = Offset(leftCenter.x - 0.8f, leftCenter.y - 0.8f))
                drawCircle(Color.White, radius = 0.95f, center = Offset(rightCenter.x - 0.8f, rightCenter.y - 0.8f))
            }
            if (eyeMode == 3) {
                // Furrowed brows
                cache.browPath.reset()
                cache.browPath.moveTo(leftCenter.x - 3.6f, leftCenter.y - 4.4f)
                cache.browPath.lineTo(leftCenter.x + 2.6f, leftCenter.y - 2.4f)
                cache.browPath.moveTo(rightCenter.x + 3.6f, rightCenter.y - 4.4f)
                cache.browPath.lineTo(rightCenter.x - 2.6f, rightCenter.y - 2.4f)
                drawPath(cache.browPath, color = palette.ink, style = STROKE_FEATURE)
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
    threadLoop: Float
) {
    val yarnCenter = Offset(25.5f + offsetX, 24.5f + offsetY)
    val yarnRadius = 8.4f

    // Dynamic Bezier trailing thread (unrolls into a loop during Trick 1 pounce)
    cache.yarnThreadPath.reset()
    cache.yarnThreadPath.moveTo(yarnCenter.x - 4f, yarnCenter.y + 7f)
    if (threadLoop > 0.05f) {
        val loopLift = threadLoop * 12f
        cache.yarnThreadPath.cubicTo(
            yarnCenter.x - 10f, yarnCenter.y + 12f - loopLift,
            10f, 34f - loopLift * 1.1f,
            8f, 31f
        )
    } else {
        cache.yarnThreadPath.cubicTo(
            yarnCenter.x - 9f, yarnCenter.y + 10.5f,
            yarnCenter.x - 13f, yarnCenter.y + 6.5f,
            yarnCenter.x - 17f, yarnCenter.y + 8.5f
        )
    }
    drawPath(cache.yarnThreadPath, color = palette.yarnMain, style = STROKE_YARN_THREAD)

    rotate(degrees = rollDeg, pivot = yarnCenter) {
        cache.yarnClipPath.reset()
        cache.yarnClipPath.addOval(Rect(center = yarnCenter, radius = yarnRadius))
        clipPath(cache.yarnClipPath) {
            drawCircle(color = palette.yarnMain, radius = yarnRadius, center = yarnCenter)
            drawArc(
                color = palette.yarnHighlight,
                startAngle = 210f,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = Offset(yarnCenter.x - 10f, yarnCenter.y - 6f),
                size = Size(18f, 16f),
                style = STROKE_YARN_ARC
            )
            drawArc(
                color = palette.yarnHighlight.copy(alpha = 0.85f),
                startAngle = 20f,
                sweepAngle = 125f,
                useCenter = false,
                topLeft = Offset(yarnCenter.x - 7f, yarnCenter.y - 9f),
                size = Size(17f, 16f),
                style = STROKE_YARN_ARC
            )
            drawArc(
                color = palette.yarnHighlight.copy(alpha = 0.65f),
                startAngle = 110f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(yarnCenter.x - 8f, yarnCenter.y - 2f),
                size = Size(16f, 14f),
                style = STROKE_YARN_ARC
            )
        }
        drawCircle(
            color = palette.ink,
            radius = yarnRadius,
            center = yarnCenter,
            style = STROKE_PAW
        )
    }
}

private fun DrawScope.drawCatParticles(
    state: FreeDayCompanionFrameState,
    palette: CatPalette,
    cache: CatRenderCache
) {
    when (state.mood) {
        FreeDayCompanionMood.TRICK -> {
            if (state.activeTrickIndex % 7 == 1) {
                // 4 floating heart slots during paw-kneading
                for (i in 0 until 4) {
                    val phase = (state.trickProgress * 1.4f + i * 0.25f) % 1f
                    val alpha = sin(phase * PI.toFloat()).coerceIn(0f, 1f)
                    val hx = -18f + i * 12f + sin(phase * 6f + i) * 3f
                    val hy = -22f - phase * 24f
                    drawMiniHeart(
                        center = Offset(hx, hy),
                        size = 3.2f + (i % 2) * 0.8f,
                        color = palette.heart.copy(alpha = alpha * 0.9f),
                        cache = cache
                    )
                }
            }
        }

        FreeDayCompanionMood.ANNOYED_WARNING -> {
            // Exclamation "!" particle above head
            val bob = sin(state.idleTimeSec * 12f) * 2f
            val exX = 20f
            val exY = -28f + bob
            drawLine(
                color = palette.warning,
                start = Offset(exX, exY - 8f),
                end = Offset(exX, exY - 1.5f),
                strokeWidth = 2.6f,
                cap = StrokeCap.Round
            )
            drawCircle(color = palette.warning, radius = 1.4f, center = Offset(exX, exY + 2f))
        }

        FreeDayCompanionMood.TANTRUM -> {
            // Frustration squiggle + 4 steam puffs
            val sqX = 20f
            val sqY = -22f
            val pulse = 1f + sin(state.idleTimeSec * 14f) * 0.14f
            scale(scale = pulse, pivot = Offset(sqX, sqY)) {
                cache.particlePath.reset()
                cache.particlePath.moveTo(sqX - 4f, sqY - 1f)
                cache.particlePath.quadraticTo(sqX - 1f, sqY - 1f, sqX - 1f, sqY - 4f)
                cache.particlePath.moveTo(sqX + 4f, sqY - 1f)
                cache.particlePath.quadraticTo(sqX + 1f, sqY - 1f, sqX + 1f, sqY - 4f)
                cache.particlePath.moveTo(sqX - 4f, sqY + 1f)
                cache.particlePath.quadraticTo(sqX - 1f, sqY + 1f, sqX - 1f, sqY + 4f)
                cache.particlePath.moveTo(sqX + 4f, sqY + 1f)
                cache.particlePath.quadraticTo(sqX + 1f, sqY + 1f, sqX + 1f, sqY + 4f)
                drawPath(cache.particlePath, color = palette.warning, style = STROKE_PARTICLE)
            }
            for (i in 0 until 4) {
                val phase = (state.idleTimeSec * 0.9f + i * 0.25f) % 1f
                val alpha = sin(phase * PI.toFloat()).coerceIn(0f, 1f) * 0.55f
                val px = -20f + i * 13f + sin(phase * 5f + i) * 2.5f
                val py = -22f - phase * 18f
                drawCircle(
                    color = Color.White.copy(alpha = alpha),
                    radius = 2.2f + phase * 2.4f,
                    center = Offset(px, py)
                )
            }
        }

        FreeDayCompanionMood.IDLE -> {
            if (state.isCalmIdle) {
                // 3 tiny floating Zzzs in sunbeam
                for (i in 0 until 3) {
                    val phase = (state.idleTimeSec * 0.45f + i * 0.33f) % 1f
                    val alpha = sin(phase * PI.toFloat()).coerceIn(0f, 1f) * 0.78f
                    val zx = 16f + i * 6.5f + sin(phase * 4f) * 1.8f
                    val zy = -18f - phase * 24f
                    val zs = 2.6f + i * 0.5f
                    cache.particlePath.reset()
                    cache.particlePath.moveTo(zx - zs, zy - zs)
                    cache.particlePath.lineTo(zx + zs, zy - zs)
                    cache.particlePath.lineTo(zx - zs, zy + zs)
                    cache.particlePath.lineTo(zx + zs, zy + zs)
                    drawPath(
                        path = cache.particlePath,
                        color = palette.yarnHighlight.copy(alpha = alpha),
                        style = STROKE_PARTICLE
                    )
                }
            }
        }

        else -> Unit
    }
}

private fun DrawScope.drawMiniHeart(
    center: Offset,
    size: Float,
    color: Color,
    cache: CatRenderCache
) {
    cache.particlePath.reset()
    cache.particlePath.moveTo(center.x, center.y + size * 0.85f)
    cache.particlePath.cubicTo(
        center.x - size * 1.4f, center.y - size * 0.1f,
        center.x - size * 0.8f, center.y - size * 1.15f,
        center.x, center.y - size * 0.35f
    )
    cache.particlePath.cubicTo(
        center.x + size * 0.8f, center.y - size * 1.15f,
        center.x + size * 1.4f, center.y - size * 0.1f,
        center.x, center.y + size * 0.85f
    )
    cache.particlePath.close()
    drawPath(cache.particlePath, color = color)
}

private fun DrawScope.drawPeekingCat(
    state: FreeDayCompanionFrameState,
    palette: CatPalette,
    cache: CatRenderCache,
    unit: Float,
    w: Float,
    h: Float
) {
    // Peek back from exitDirection edge with ONE pointed ear + ONE paw gripping edge + ONE narrowed eye
    val fromRight = state.exitDirection >= 0f
    val edgeX = if (fromRight) w else 0f
    val mirrorX = if (fromRight) 1f else -1f
    val peekY = h * 0.54f + sin(state.idleTimeSec * 2.2f) * 1.5f * unit

    translate(left = edgeX, top = peekY) {
        scale(scaleX = unit * mirrorX, scaleY = unit, pivot = Offset.Zero) {
            // Partial head peeking from screen edge (x=0 is screen edge, negative x is inward)
            cache.headPath.reset()
            cache.headPath.moveTo(2f, -15f)
            cache.headPath.cubicTo(-13f, -15f, -19f, -6f, -19f, 3f)
            cache.headPath.cubicTo(-19f, 12f, -11f, 18f, 2f, 18f)
            cache.headPath.close()
            drawPath(cache.headPath, color = palette.coat)
            drawPath(cache.headPath, color = palette.ink, style = STROKE_OUTLINE)

            // ONE pointed ear
            cache.leftEarPath.reset()
            cache.leftEarPath.moveTo(-14f, -10f)
            cache.leftEarPath.lineTo(-16.5f, -25f)
            cache.leftEarPath.cubicTo(-16.5f, -26.8f, -14.2f, -27.4f, -12.6f, -26f)
            cache.leftEarPath.lineTo(-5f, -15f)
            cache.leftEarPath.close()
            drawPath(cache.leftEarPath, color = palette.coat)
            drawPath(cache.leftEarPath, color = palette.ink, style = STROKE_OUTLINE)

            cache.leftEarInnerPath.reset()
            cache.leftEarInnerPath.moveTo(-14f, -21.5f)
            cache.leftEarInnerPath.lineTo(-8.4f, -15.2f)
            cache.leftEarInnerPath.lineTo(-13.4f, -12.8f)
            cache.leftEarInnerPath.close()
            drawPath(cache.leftEarInnerPath, color = palette.earInner)

            // ONE narrowed suspicious eye
            val eyeX = -9.5f
            val eyeY = 0f
            val blink = state.blinkAmount.coerceIn(0f, 1f)
            if (blink > 0.72f) {
                drawLine(
                    color = palette.ink,
                    start = Offset(eyeX - 3.2f, eyeY),
                    end = Offset(eyeX + 3.2f, eyeY),
                    strokeWidth = 2f,
                    cap = StrokeCap.Round
                )
            } else {
                drawRoundRect(
                    color = palette.ink,
                    topLeft = Offset(eyeX - 3.2f, eyeY - 1.5f * (1f - blink * 0.6f)),
                    size = Size(6.4f, 3.0f * (1f - blink * 0.6f)),
                    cornerRadius = CornerRadius(1.5f, 1.5f)
                )
                drawCircle(Color.White, radius = 0.8f, center = Offset(eyeX - 1f, eyeY - 0.3f))
            }
            // Suspicious brow
            drawLine(
                color = palette.ink,
                start = Offset(eyeX - 4f, eyeY - 3.5f),
                end = Offset(eyeX + 3f, eyeY - 2.4f),
                strokeWidth = 1.8f,
                cap = StrokeCap.Round
            )

            // ONE paw gripping the screen edge
            drawOval(
                color = palette.coat,
                topLeft = Offset(-7.5f, 15.5f),
                size = Size(8.5f, 6.2f)
            )
            drawOval(
                color = palette.ink,
                topLeft = Offset(-7.5f, 15.5f),
                size = Size(8.5f, 6.2f),
                style = STROKE_PAW
            )
        }
    }
}
