package com.unideck.app.ui.companions.freeday

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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

val FOX_STORY_BEATS = listOf(
    "Holiday break! Curled up and off the clock.",
    "Scouted every lecture hall - all quiet out there.",
    "Holiday break! Out of the den for now.",
    "Clean math today: zero classes and maximum cozy.",
    "Ears on standby. Go enjoy a real break!"
)

val FOX_WARNING_CAPTION = "Easy - watch the ears!"
val FOX_TANTRUM_CAPTION = "Hey! Too many pokes!"
val FOX_PEEK_CAPTION = "Coast clear yet?"

private enum class FoxEyeMode {
    NEUTRAL,
    HAPPY,
    GRUMPY,
    DROWSY,
    PEEK
}

private enum class FoxMouthMode {
    SMILE,
    OPEN_HAPPY,
    GRUMPY,
    PUFFED,
    DROWSY
}

private data class FoxPalette(
    val coat: Color,
    val coatShade: Color,
    val earTip: Color,
    val earInner: Color,
    val cream: Color,
    val blush: Color,
    val ink: Color,
    val warning: Color,
    val sparkle: Color,
    val shadowColor: Color,
    val isDark: Boolean
)

private class FoxDrawCache {
    val tailPath = Path()
    val leftEarPath = Path()
    val leftEarInnerPath = Path()
    val rightEarPath = Path()
    val rightEarInnerPath = Path()
    val headPath = Path()
    val cheekFluffPath = Path()
    val bodyPath = Path()
    val chestTuftPath = Path()
    val nosePath = Path()
    val mouthPath = Path()
    val browPath = Path()
    val eyePath = Path()
    val squigglePath = Path()
    val starPath = Path()

    var cachedSize: Size = Size.Zero
    var shadowBrush: Brush? = null

    fun ensureBrushes(size: Size, shadowColor: Color) {
        if (size == cachedSize && shadowBrush != null) return
        cachedSize = size
        shadowBrush = Brush.radialGradient(
            colors = listOf(
                shadowColor.copy(alpha = 0.24f),
                shadowColor.copy(alpha = 0.07f),
                Color.Transparent
            ),
            center = Offset.Zero,
            radius = 1f
        )
    }
}

/**
 * Streamlined, backdrop-free Free Day stage canvas for the Fox companion.
 * Single fox silhouette aligned with UniDeck's Red Fox / Fennec Fox app icon aesthetic,
 * normalized to ~76.dp scale with crisp contrast on light, dark, and AMOLED Cobalt themes.
 */
@Composable
fun FoxFreeDayCompanionCanvas(
    state: FreeDayCompanionFrameState,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f
    val palette = remember(cs.primary, cs.tertiary, cs.error, isDark) {
        FoxPalette(
            coat = if (isDark) Color(0xFFF28E42) else Color(0xFFEC8438),
            coatShade = if (isDark) Color(0xFFD26B28) else Color(0xFFC85F1E),
            earTip = if (isDark) Color(0xFF6A4430) else Color(0xFF472C1E),
            earInner = Color(0xFFF6C8AE),
            cream = Color(0xFFFFF6EC),
            blush = lerp(Color(0xFFF49A9A), cs.tertiary, 0.14f),
            ink = Color(0xFF231610),
            warning = cs.error,
            sparkle = lerp(Color(0xFFFFD8A8), cs.primary, 0.20f),
            shadowColor = if (isDark) Color(0xFF06090F) else Color(0xFF2E1E12),
            isDark = isDark
        )
    }
    val cache = remember { FoxDrawCache() }

    // Direct transparent Canvas: single fox companion + subtle contact shadow only
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .semantics {
                role = Role.Button
                contentDescription = "Fox free day companion"
            }
            .pointerInput(onTap) {
                detectTapGestures(onTap = { onTap() })
            }
    ) {
        cache.ensureBrushes(size, palette.shadowColor)
        drawFoxStageForeground(state = state, palette = palette, cache = cache)
    }
}

private fun DrawScope.drawFoxStageForeground(
    state: FreeDayCompanionFrameState,
    palette: FoxPalette,
    cache: FoxDrawCache
) {
    val w = size.width
    val h = size.height
    if (w <= 1f || h <= 1f) return

    val u = (76.dp.toPx() / 72f).coerceAtLeast(0.5f)
    val stageCenterX = w * 0.5f + state.offsetXFraction * (w * 0.44f)
    val groundY = h * 0.81f

    if (state.mood == FreeDayCompanionMood.PEEKING) {
        drawPeekingFox(
            state = state,
            palette = palette,
            cache = cache,
            centerY = h * 0.54f,
            u = u
        )
        return
    }

    val t = state.idleTimeSec
    val tp = state.trickProgress.coerceIn(0f, 1f)

    // Kinematics (12 principles)
    var bodyX = 0f
    var bodyY = 0f
    var bodyTiltDeg = 0f
    var headTiltDeg = sin(t * 1.15f) * 1.8f
    var stretch = sin(t * 1.8f) * 0.02f
    var leftEarDeg = sin(t * 1.55f) * 2.2f
    var rightEarDeg = sin(t * 1.55f - 0.5f) * 2.2f
    var tailSwayDeg = sin(t * 2.2f - 0.65f) * 5.5f
    var tailCurl = 0f
    var tailBristle = false
    var turnAwayScaleX = 1f
    var eyeMode = FoxEyeMode.NEUTRAL
    var mouthMode = FoxMouthMode.SMILE
    var cheekPuff = 0f
    var leftPawLift = 0f
    var rightPawLift = 0f
    var noseTwitch = 0f
    var showStars = false
    var showExclamation = false
    var showTantrumFx = false

    when (state.mood) {
        FreeDayCompanionMood.IDLE -> {
            bodyY = sin(t * 1.8f) * 1.1f * u
            tailSwayDeg = sin(t * 1.85f - 0.65f) * 6.0f
            noseTwitch = if (state.isCalmIdle) sin(t * 5.0f) * 0.7f * maxOf(0f, sin(t * 0.8f)) else 0f
        }

        FreeDayCompanionMood.TRICK -> {
            when (state.activeTrickIndex % 7) {
                0 -> {
                    // Trick 0: Playful Pounce Hop (crouch -> spring arc -> soft squash land)
                    when {
                        tp < 0.20f -> {
                            val c = tp / 0.20f
                            val e = sin(c * PI.toFloat() * 0.5f)
                            stretch = -0.18f * e
                            bodyY = 2.5f * u * e
                            leftEarDeg = -14f * e
                            rightEarDeg = 14f * e
                            tailSwayDeg = sin(c * 26f) * 9f
                        }
                        tp < 0.72f -> {
                            val air = (tp - 0.20f) / 0.52f
                            val arc = sin(air * PI.toFloat())
                            bodyY = -arc * 22f * u
                            stretch = 0.16f * arc
                            bodyTiltDeg = sin(air * 2f * PI.toFloat()) * 8f
                            leftEarDeg = -10f * arc
                            rightEarDeg = 10f * arc
                            leftPawLift = 4f * arc
                            rightPawLift = 4f * arc
                            tailSwayDeg = -14f * arc
                            eyeMode = FoxEyeMode.HAPPY
                            mouthMode = FoxMouthMode.OPEN_HAPPY
                        }
                        else -> {
                            val l = (tp - 0.72f) / 0.28f
                            val sq = sin(l * PI.toFloat())
                            stretch = -0.14f * sq
                            bodyY = 1.5f * u * sq
                        }
                    }
                }

                1 -> {
                    // Trick 1: Tail-Chase Spin (spins chasing fluffy tail tip -> dizzy stop)
                    when {
                        tp < 0.62f -> {
                            val sp = tp / 0.62f
                            bodyTiltDeg = sin(sp * 2f * PI.toFloat()) * 10f
                            turnAwayScaleX = cos(sp * 4f * PI.toFloat())
                            if (abs(turnAwayScaleX) < 0.20f) {
                                turnAwayScaleX = if (turnAwayScaleX >= 0f) 0.20f else -0.20f
                            }
                            bodyY = -sin(sp * PI.toFloat()) * 6f * u
                            tailSwayDeg = sin(sp * 18f) * 18f
                            headTiltDeg = 16f
                            eyeMode = FoxEyeMode.HAPPY
                        }
                        else -> {
                            val wob = (tp - 0.62f) / 0.38f
                            headTiltDeg = sin(wob * 16f) * 12f * (1f - wob)
                            eyeMode = FoxEyeMode.DROWSY
                            mouthMode = FoxMouthMode.PUFFED
                            showStars = true
                        }
                    }
                }

                2 -> {
                    // Trick 2: Curious Head-Tilt & Ear Radar (iconic fox tilt + perked ears)
                    val env = sin(tp * PI.toFloat())
                    headTiltDeg = 20f * env
                    leftEarDeg = sin(tp * 4f * PI.toFloat()) * 16f
                    rightEarDeg = cos(tp * 4f * PI.toFloat()) * 16f
                    stretch = 0.06f * env
                    noseTwitch = sin(tp * 34f) * 1.4f * env
                    tailSwayDeg = sin(tp * 12f) * 10f
                }

                3 -> {
                    // Trick 3: Cozy Den Curl (tucks low, tail wraps forward, drowsy happy blink)
                    val curl = sin(tp * PI.toFloat()).coerceIn(0f, 1f)
                    val smooth = curl * curl * (3f - 2f * curl)
                    stretch = -0.18f * smooth
                    bodyY = 4.2f * u * smooth
                    tailCurl = smooth
                    tailSwayDeg = -18f * smooth
                    leftEarDeg = -12f * smooth
                    rightEarDeg = 12f * smooth
                    eyeMode = if (smooth > 0.45f) FoxEyeMode.DROWSY else FoxEyeMode.NEUTRAL
                    mouthMode = if (smooth > 0.45f) FoxMouthMode.DROWSY else FoxMouthMode.SMILE
                }

                4 -> {
                    // Trick 4: Happy Fox Yip & Paw Bounce (two crisp joyful hops)
                    val wave = abs(sin(tp * 2f * PI.toFloat()))
                    bodyY = -wave * 11f * u
                    stretch = -0.10f * (1f - wave) + wave * 0.09f
                    leftPawLift = maxOf(0f, sin(tp * 4f * PI.toFloat())) * 3.5f
                    rightPawLift = maxOf(0f, -sin(tp * 4f * PI.toFloat())) * 3.5f
                    tailSwayDeg = sin(tp * 16f) * 14f
                    eyeMode = FoxEyeMode.HAPPY
                    mouthMode = FoxMouthMode.OPEN_HAPPY
                }

                5 -> {
                    // Trick 5: Fox Sneeze (inhale curl -> sharp achoo pop -> ear shake)
                    when {
                        tp < 0.35f -> {
                            val inh = tp / 0.35f
                            stretch = -0.09f * inh
                            headTiltDeg = -12f * inh
                            leftEarDeg = -10f * inh
                            rightEarDeg = 10f * inh
                        }
                        tp < 0.62f -> {
                            val snz = (tp - 0.35f) / 0.27f
                            val burst = sin(snz * PI.toFloat())
                            stretch = 0.14f * burst
                            headTiltDeg = 18f * burst
                            bodyY = -6f * u * burst
                            eyeMode = FoxEyeMode.GRUMPY
                            mouthMode = FoxMouthMode.OPEN_HAPPY
                        }
                        else -> {
                            val sh = (tp - 0.62f) / 0.38f
                            headTiltDeg = sin(sh * 30f) * 12f * (1f - sh)
                            leftEarDeg = sin(sh * 30f) * 16f * (1f - sh)
                            rightEarDeg = -sin(sh * 30f) * 16f * (1f - sh)
                        }
                    }
                }

                else -> {
                    // Trick 6: Proud Tail-Sweep Bow (big graceful bow with tail flourish)
                    val bow = sin(tp * PI.toFloat())
                    stretch = -0.10f * bow
                    bodyTiltDeg = 10f * bow
                    headTiltDeg = -8f * bow
                    tailSwayDeg = sin(tp * 10f) * 16f
                    eyeMode = if (bow > 0.35f) FoxEyeMode.HAPPY else FoxEyeMode.NEUTRAL
                }
            }
        }

        FreeDayCompanionMood.ANNOYED_WARNING -> {
            // Ears swept back, micro-jitter, furrowed brows, exclamation
            bodyX = sin(t * 44f) * 1.6f * u
            leftEarDeg = -24f
            rightEarDeg = 24f
            stretch = -0.04f
            tailSwayDeg = sin(t * 14f) * 6f
            eyeMode = FoxEyeMode.GRUMPY
            mouthMode = FoxMouthMode.GRUMPY
            showExclamation = true
        }

        FreeDayCompanionMood.TANTRUM -> {
            // Puffed cheeks, bristled tail, stomp, ~22 deg turn away
            val stomp = abs(sin(t * 18f))
            bodyX = sin(t * 48f) * 2.0f * u
            bodyY = -stomp * 3.5f * u
            bodyTiltDeg = (if (state.exitDirection >= 0f) -1f else 1f) * 18f
            headTiltDeg = (if (state.exitDirection >= 0f) -1f else 1f) * 6f
            leftEarDeg = -28f
            rightEarDeg = 28f
            tailBristle = true
            tailSwayDeg = sin(t * 20f) * 12f
            stretch = -0.04f + stomp * 0.06f
            eyeMode = FoxEyeMode.GRUMPY
            mouthMode = FoxMouthMode.PUFFED
            cheekPuff = 1f
            showTantrumFx = true
        }

        FreeDayCompanionMood.OFF_SCREEN -> {
            // Quick fox trot off-screen
            val stride = sin(t * 16f)
            bodyY = -abs(stride) * 3.5f * u
            bodyTiltDeg = (if (state.exitDirection >= 0f) 1f else -1f) * 14f
            leftEarDeg = -18f
            rightEarDeg = 18f
            leftPawLift = stride * 3.0f
            rightPawLift = -stride * 3.0f
            tailSwayDeg = -22f
            eyeMode = FoxEyeMode.GRUMPY
            mouthMode = FoxMouthMode.PUFFED
            cheekPuff = 0.7f
        }

        FreeDayCompanionMood.PEEKING -> Unit
    }

    val pivotX = stageCenterX + bodyX
    val scaleY = (1f + stretch).coerceIn(0.75f, 1.28f)
    val scaleX = (1f / (1f + stretch * 0.85f)).coerceIn(0.75f, 1.28f) * turnAwayScaleX

    // Soft diffused ground shadow ellipse beneath paws and tail (zero hard ring/border)
    val liftRatio = (-bodyY / (28f * u)).coerceIn(0f, 1f)
    drawFoxGroundShadow(
        cache = cache,
        centerX = pivotX - 2f * u,
        centerY = groundY + 2.5f * u,
        radiusX = (32f - liftRatio * 8f) * u,
        radiusY = (6.0f - liftRatio * 1.4f) * u
    )

    // Draw articulated Fox centered vertically around the same bounding box as Cat & Penguin
    translate(left = pivotX, top = groundY + bodyY) {
        scale(scaleX = scaleX, scaleY = scaleY, pivot = Offset.Zero) {
            rotate(degrees = bodyTiltDeg, pivot = Offset(0f, -14f * u)) {
                // 1. Fluffy attached tail with cream tip (behind body, swings forward when curled)
                drawFoxTail(
                    cache = cache,
                    palette = palette,
                    swayDeg = tailSwayDeg,
                    curlAmount = tailCurl,
                    bristled = tailBristle,
                    u = u
                )

                // 2. Sitting fox body + cream chest fluff
                drawFoxBody(
                    cache = cache,
                    palette = palette,
                    leftPawLift = leftPawLift,
                    rightPawLift = rightPawLift,
                    u = u
                )

                // 3. Expressive Fox head (matching Red Fox / Fennec Fox app icons)
                rotate(degrees = headTiltDeg, pivot = Offset(0f, -24f * u)) {
                    drawFoxHead(
                        cache = cache,
                        palette = palette,
                        leftEarDeg = leftEarDeg,
                        rightEarDeg = rightEarDeg,
                        eyeMode = eyeMode,
                        mouthMode = mouthMode,
                        blinkAmount = state.blinkAmount,
                        cheekPuff = cheekPuff,
                        noseTwitch = noseTwitch,
                        u = u
                    )
                }
            }
        }
    }

    // Minimal fixed-slot mood/trick overlays
    if (showStars) {
        drawFoxOrbitingStars(
            cache = cache,
            palette = palette,
            centerX = pivotX,
            centerY = groundY - 62f * u,
            progress = tp,
            u = u
        )
    }

    if (showExclamation) {
        drawFoxExclamation(
            color = palette.warning,
            x = pivotX + 22f * u,
            y = groundY - 62f * u + sin(t * 14f) * 2f * u,
            u = u
        )
    }

    if (showTantrumFx) {
        drawFoxTantrumFx(
            cache = cache,
            palette = palette,
            originX = pivotX,
            originY = groundY - 58f * u,
            timeSec = t,
            u = u
        )
    }
}

private fun DrawScope.drawFoxGroundShadow(
    cache: FoxDrawCache,
    centerX: Float,
    centerY: Float,
    radiusX: Float,
    radiusY: Float
) {
    val brush = cache.shadowBrush ?: return
    translate(left = centerX, top = centerY) {
        scale(scaleX = radiusX, scaleY = radiusY, pivot = Offset.Zero) {
            drawCircle(brush = brush, radius = 1f, center = Offset.Zero)
        }
    }
}

private fun DrawScope.drawFoxTail(
    cache: FoxDrawCache,
    palette: FoxPalette,
    swayDeg: Float,
    curlAmount: Float,
    bristled: Boolean,
    u: Float
) {
    val widthBoost = if (bristled) 1.18f else 1f
    val pivot = Offset(-10f * u, -8f * u)
    rotate(degrees = swayDeg, pivot = pivot) {
        scale(scaleX = widthBoost, scaleY = widthBoost, pivot = pivot) {
            val tail = cache.tailPath
            tail.reset()
            if (curlAmount > 0.35f) {
                // Cozier wrapped curl along the side
                tail.moveTo(-8f * u, -4f * u)
                tail.cubicTo(-26f * u, -2f * u, -30f * u, -18f * u, -20f * u, -22f * u)
                tail.cubicTo(-13f * u, -25f * u, -10f * u, -18f * u, -13f * u, -12f * u)
                tail.cubicTo(-15f * u, -8f * u, -12f * u, -1f * u, -6f * u, -1f * u)
                tail.close()
            } else {
                // Classic fluffy upturned fox tail
                tail.moveTo(-9f * u, -4f * u)
                tail.cubicTo(-27f * u, -1f * u, -35f * u, -16f * u, -29f * u, -30f * u)
                tail.cubicTo(-26f * u, -35f * u, -20f * u, -34f * u, -18f * u, -28f * u)
                tail.cubicTo(-14f * u, -19f * u, -13f * u, -12f * u, -7f * u, -9f * u)
                tail.close()
            }

            clipPath(tail) {
                drawPath(tail, color = palette.coat)
                // Soft russet underside shading
                drawOval(
                    color = palette.coatShade.copy(alpha = 0.42f),
                    topLeft = Offset(-36f * u, -14f * u),
                    size = Size(30f * u, 18f * u)
                )
                // Fluffy cream tail tip
                val tipCenter = if (curlAmount > 0.35f) Offset(-22f * u, -20f * u) else Offset(-27f * u, -29f * u)
                drawCircle(
                    color = palette.cream,
                    radius = 9.5f * u,
                    center = tipCenter
                )
            }
            drawPath(
                tail,
                color = palette.ink,
                style = Stroke(width = 2.2f * u, join = StrokeJoin.Round, cap = StrokeCap.Round)
            )
        }
    }
}

private fun DrawScope.drawFoxBody(
    cache: FoxDrawCache,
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
    // Cream chest fluff
    val chest = cache.chestTuftPath
    chest.reset()
    chest.moveTo(-8.5f * u, -21f * u)
    chest.cubicTo(-11f * u, -12f * u, -7f * u, -3f * u, 0f, -2f * u)
    chest.cubicTo(7f * u, -3f * u, 11f * u, -12f * u, 8.5f * u, -21f * u)
    chest.close()
    drawPath(chest, color = palette.cream)
    drawPath(
        body,
        color = palette.ink,
        style = Stroke(width = 2.2f * u, join = StrokeJoin.Round)
    )

    // Front dark-espresso tipped fox paws (matching cute fox markings)
    drawOval(
        color = palette.earTip,
        topLeft = Offset(-10.5f * u, (-5.5f - leftPawLift) * u),
        size = Size(8.0f * u, 5.8f * u)
    )
    drawOval(
        color = palette.ink,
        topLeft = Offset(-10.5f * u, (-5.5f - leftPawLift) * u),
        size = Size(8.0f * u, 5.8f * u),
        style = Stroke(width = 1.9f * u)
    )
    drawOval(
        color = palette.earTip,
        topLeft = Offset(2.5f * u, (-5.5f - rightPawLift) * u),
        size = Size(8.0f * u, 5.8f * u)
    )
    drawOval(
        color = palette.ink,
        topLeft = Offset(2.5f * u, (-5.5f - rightPawLift) * u),
        size = Size(8.0f * u, 5.8f * u),
        style = Stroke(width = 1.9f * u)
    )
}

private fun DrawScope.drawFoxHead(
    cache: FoxDrawCache,
    palette: FoxPalette,
    leftEarDeg: Float,
    rightEarDeg: Float,
    eyeMode: FoxEyeMode,
    mouthMode: FoxMouthMode,
    blinkAmount: Float,
    cheekPuff: Float,
    noseTwitch: Float,
    u: Float
) {
    // Left Ear (perky triangular fox ear with dark tip)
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
            // Dark brown fox ear tip
            drawRect(
                color = palette.earTip,
                topLeft = Offset(-22f * u, -60f * u),
                size = Size(19f * u, 11.5f * u)
            )
        }
        drawPath(le, color = palette.ink, style = Stroke(width = 2.2f * u, join = StrokeJoin.Round))

        val li = cache.leftEarInnerPath
        li.reset()
        li.moveTo(-16.2f * u, -40.5f * u)
        li.lineTo(-15.8f * u, -51.5f * u)
        li.lineTo(-8.8f * u, -43.0f * u)
        li.close()
        drawPath(li, color = palette.earInner)
    }

    // Right Ear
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
            drawRect(
                color = palette.earTip,
                topLeft = Offset(3f * u, -60f * u),
                size = Size(19f * u, 11.5f * u)
            )
        }
        drawPath(re, color = palette.ink, style = Stroke(width = 2.2f * u, join = StrokeJoin.Round))

        val ri = cache.rightEarInnerPath
        ri.reset()
        ri.moveTo(16.2f * u, -40.5f * u)
        ri.lineTo(15.8f * u, -51.5f * u)
        ri.lineTo(8.8f * u, -43.0f * u)
        ri.close()
        drawPath(ri, color = palette.earInner)
    }

    // Rounded cheek-fluff fox head silhouette
    val cheekSpread = cheekPuff * 2.2f
    val head = cache.headPath
    head.reset()
    head.moveTo(0f, -47f * u)
    head.cubicTo(12f * u, -47f * u, 19.5f * u, -40f * u, (20.5f + cheekSpread) * u, -31.5f * u)
    head.lineTo((23.0f + cheekSpread) * u, -29.0f * u) // crisp cheek tuft
    head.cubicTo((21.5f + cheekSpread) * u, -22.5f * u, 12f * u, -17.5f * u, 0f, -17.5f * u)
    head.cubicTo(-12f * u, -17.5f * u, (-21.5f - cheekSpread) * u, -22.5f * u, (-23.0f - cheekSpread) * u, -29.0f * u)
    head.lineTo((-20.5f - cheekSpread) * u, -31.5f * u)
    head.cubicTo(-19.5f * u, -40f * u, -12f * u, -47f * u, 0f, -47f * u)
    head.close()

    clipPath(head) {
        drawPath(head, color = palette.coat)
        // Creamy-white cheek ruff & muzzle mask (iconic Red Fox / Fennec Fox silhouette)
        val mask = cache.cheekFluffPath
        mask.reset()
        mask.moveTo((-24f - cheekSpread) * u, -29f * u)
        mask.cubicTo(-15f * u, -32.5f * u, -7.5f * u, -29.5f * u, 0f, -33.5f * u)
        mask.cubicTo(7.5f * u, -29.5f * u, 15f * u, -32.5f * u, (24f + cheekSpread) * u, -29f * u)
        mask.lineTo((24f + cheekSpread) * u, -15f * u)
        mask.lineTo((-24f - cheekSpread) * u, -15f * u)
        mask.close()
        drawPath(mask, color = palette.cream)
    }
    drawPath(head, color = palette.ink, style = Stroke(width = 2.3f * u, join = StrokeJoin.Round))

    // Subtle cream brow pips matching ic_app_fox.webp
    drawOval(
        color = palette.cream,
        topLeft = Offset(-10.8f * u, -40.2f * u),
        size = Size(4.4f * u, 2.5f * u)
    )
    drawOval(
        color = palette.cream,
        topLeft = Offset(6.4f * u, -40.2f * u),
        size = Size(4.4f * u, 2.5f * u)
    )

    // Rosy cheeks (puffed during tantrum)
    val cheekColor = if (cheekPuff > 0.25f) {
        palette.warning.copy(alpha = 0.50f)
    } else {
        palette.blush.copy(alpha = 0.60f)
    }
    val cheekW = (6.2f + cheekPuff * 2.0f) * u
    drawOval(color = cheekColor, topLeft = Offset(-16.8f * u, -27.8f * u), size = Size(cheekW, 3.8f * u))
    drawOval(color = cheekColor, topLeft = Offset(10.6f * u - cheekPuff * 2.0f * u, -27.8f * u), size = Size(cheekW, 3.8f * u))

    // Eyes
    drawFoxEyes(
        cache = cache,
        palette = palette,
        leftCenter = Offset(-8.4f * u, -32.2f * u),
        rightCenter = Offset(8.4f * u, -32.2f * u),
        radius = 3.0f * u,
        blinkAmount = blinkAmount,
        eyeMode = eyeMode,
        u = u
    )

    // Rounded dark nose
    val nx = noseTwitch * u
    val nose = cache.nosePath
    nose.reset()
    nose.moveTo(-2.8f * u + nx, -27.8f * u)
    nose.cubicTo(-2.8f * u + nx, -29.2f * u, 2.8f * u + nx, -29.2f * u, 2.8f * u + nx, -27.8f * u)
    nose.cubicTo(2.8f * u + nx, -26.0f * u, 0.8f * u + nx, -24.8f * u, nx, -24.8f * u)
    nose.cubicTo(-0.8f * u + nx, -24.8f * u, -2.8f * u + nx, -26.0f * u, -2.8f * u + nx, -27.8f * u)
    nose.close()
    drawPath(nose, color = palette.ink)
    drawCircle(color = Color.White.copy(alpha = 0.55f), radius = 0.8f * u, center = Offset(-0.9f * u + nx, -27.8f * u))

    // Mouth
    drawFoxMouth(cache = cache, palette = palette, centerX = nx, y = -23.0f * u, mouthMode = mouthMode, u = u)
}

private fun DrawScope.drawFoxEyes(
    cache: FoxDrawCache,
    palette: FoxPalette,
    leftCenter: Offset,
    rightCenter: Offset,
    radius: Float,
    blinkAmount: Float,
    eyeMode: FoxEyeMode,
    u: Float
) {
    val blink = blinkAmount.coerceIn(0f, 1f)
    when (eyeMode) {
        FoxEyeMode.HAPPY -> {
            for (c in 0..1) {
                val center = if (c == 0) leftCenter else rightCenter
                cache.eyePath.reset()
                cache.eyePath.moveTo(center.x - radius * 1.1f, center.y + radius * 0.35f)
                cache.eyePath.quadraticTo(center.x, center.y - radius * 1.25f, center.x + radius * 1.1f, center.y + radius * 0.35f)
                drawPath(cache.eyePath, color = palette.ink, style = Stroke(width = 2.1f * u, cap = StrokeCap.Round))
            }
        }

        FoxEyeMode.DROWSY -> {
            for (c in 0..1) {
                val center = if (c == 0) leftCenter else rightCenter
                cache.eyePath.reset()
                cache.eyePath.moveTo(center.x - radius, center.y + 0.5f * u)
                cache.eyePath.quadraticTo(center.x, center.y + 2.4f * u, center.x + radius, center.y + 0.5f * u)
                drawPath(cache.eyePath, color = palette.ink, style = Stroke(width = 2.0f * u, cap = StrokeCap.Round))
            }
        }

        FoxEyeMode.GRUMPY -> {
            cache.browPath.reset()
            cache.browPath.moveTo(leftCenter.x - radius, leftCenter.y - radius * 0.7f)
            cache.browPath.lineTo(leftCenter.x + radius * 0.85f, leftCenter.y)
            cache.browPath.lineTo(leftCenter.x - radius, leftCenter.y + radius * 0.7f)
            cache.browPath.moveTo(rightCenter.x + radius, rightCenter.y - radius * 0.7f)
            cache.browPath.lineTo(rightCenter.x - radius * 0.85f, rightCenter.y)
            cache.browPath.lineTo(rightCenter.x + radius, rightCenter.y + radius * 0.7f)
            drawPath(
                cache.browPath,
                color = palette.ink,
                style = Stroke(width = 2.1f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        FoxEyeMode.NEUTRAL, FoxEyeMode.PEEK -> {
            val openScale = (1f - blink * 0.88f).coerceIn(0.12f, 1f)
            if (blink > 0.76f) {
                for (c in 0..1) {
                    val center = if (c == 0) leftCenter else rightCenter
                    drawLine(
                        color = palette.ink,
                        start = Offset(center.x - radius, center.y),
                        end = Offset(center.x + radius, center.y),
                        strokeWidth = 2.0f * u,
                        cap = StrokeCap.Round
                    )
                }
            } else {
                for (c in 0..1) {
                    val center = if (c == 0) leftCenter else rightCenter
                    scale(scaleX = 1f, scaleY = openScale, pivot = center) {
                        drawCircle(color = palette.ink, radius = radius, center = center)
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

private fun DrawScope.drawFoxMouth(
    cache: FoxDrawCache,
    palette: FoxPalette,
    centerX: Float,
    y: Float,
    mouthMode: FoxMouthMode,
    u: Float
) {
    when (mouthMode) {
        FoxMouthMode.SMILE -> {
            cache.mouthPath.reset()
            cache.mouthPath.moveTo(centerX - 4.0f * u, y)
            cache.mouthPath.quadraticTo(centerX - 2.0f * u, y + 2.4f * u, centerX, y - 0.8f * u)
            cache.mouthPath.quadraticTo(centerX + 2.0f * u, y + 2.4f * u, centerX + 4.0f * u, y)
            drawPath(
                cache.mouthPath,
                color = palette.ink,
                style = Stroke(width = 1.85f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        FoxMouthMode.OPEN_HAPPY -> {
            cache.mouthPath.reset()
            cache.mouthPath.moveTo(centerX - 3.6f * u, y - 0.6f * u)
            cache.mouthPath.quadraticTo(centerX, y + 4.6f * u, centerX + 3.6f * u, y - 0.6f * u)
            cache.mouthPath.close()
            drawPath(cache.mouthPath, color = palette.ink)
        }

        FoxMouthMode.GRUMPY -> {
            cache.mouthPath.reset()
            cache.mouthPath.moveTo(centerX - 3.4f * u, y + 2.0f * u)
            cache.mouthPath.quadraticTo(centerX, y - 1.4f * u, centerX + 3.4f * u, y + 2.0f * u)
            drawPath(
                cache.mouthPath,
                color = palette.ink,
                style = Stroke(width = 1.9f * u, cap = StrokeCap.Round)
            )
        }

        FoxMouthMode.PUFFED -> {
            drawLine(
                color = palette.ink,
                start = Offset(centerX - 2.8f * u, y + 0.8f * u),
                end = Offset(centerX + 2.8f * u, y + 0.8f * u),
                strokeWidth = 1.9f * u,
                cap = StrokeCap.Round
            )
        }

        FoxMouthMode.DROWSY -> {
            drawCircle(color = palette.ink, radius = 1.3f * u, center = Offset(centerX, y + 0.9f * u))
        }
    }
}

private fun DrawScope.drawPeekingFox(
    state: FreeDayCompanionFrameState,
    palette: FoxPalette,
    cache: FoxDrawCache,
    centerY: Float,
    u: Float
) {
    val fromRight = state.exitDirection >= 0f
    val edgeX = if (fromRight) size.width else 0f
    val dir = if (fromRight) -1f else 1f
    val bob = sin(state.idleTimeSec * 2.2f) * 1.8f * u

    translate(left = edgeX, top = centerY + bob) {
        scale(scaleX = dir, scaleY = 1f, pivot = Offset.Zero) {
            // One tall pointed fox ear peeking out
            val ear = cache.leftEarPath
            ear.reset()
            ear.moveTo(0f, -12f * u)
            ear.lineTo(6f * u, -34f * u)
            ear.lineTo(15f * u, -14f * u)
            ear.close()
            clipPath(ear) {
                drawPath(ear, color = palette.coat)
                drawRect(color = palette.earTip, topLeft = Offset(0f, -35f * u), size = Size(16f * u, 11f * u))
            }
            drawPath(ear, color = palette.ink, style = Stroke(width = 2.1f * u, join = StrokeJoin.Round))

            // Half-head peeking in from edge
            drawOval(color = palette.coat, topLeft = Offset(-16f * u, -16f * u), size = Size(34f * u, 30f * u))
            drawOval(color = palette.cream, topLeft = Offset(-12f * u, -1f * u), size = Size(28f * u, 15f * u))
            drawOval(
                color = palette.ink,
                topLeft = Offset(-16f * u, -16f * u),
                size = Size(34f * u, 30f * u),
                style = Stroke(width = 2.2f * u)
            )

            // One suspicious eye
            val eyeCenter = Offset(8.5f * u, -2f * u)
            drawCircle(color = palette.ink, radius = 3.0f * u, center = eyeCenter)
            drawCircle(color = Color.White, radius = 1.0f * u, center = Offset(eyeCenter.x - 0.8f * u, eyeCenter.y - 0.8f * u))
            drawLine(
                color = palette.ink,
                start = Offset(eyeCenter.x - 4.0f * u, eyeCenter.y - 4.5f * u),
                end = Offset(eyeCenter.x + 3.5f * u, eyeCenter.y - 2.4f * u),
                strokeWidth = 2.1f * u,
                cap = StrokeCap.Round
            )
            drawOval(color = palette.blush.copy(alpha = 0.6f), topLeft = Offset(6.5f * u, 3.0f * u), size = Size(5.6f * u, 3.2f * u))
        }
    }
}

private fun DrawScope.drawFoxOrbitingStars(
    cache: FoxDrawCache,
    palette: FoxPalette,
    centerX: Float,
    centerY: Float,
    progress: Float,
    u: Float
) {
    val alpha = sin(progress * PI.toFloat()).coerceIn(0f, 1f)
    for (i in 0 until 3) {
        val angle = progress * 4f * PI.toFloat() + i * (2f * PI.toFloat() / 3f)
        val sx = centerX + cos(angle) * 16f * u
        val sy = centerY + sin(angle) * 5.2f * u
        val r = 3.6f * u
        val inner = r * 0.38f
        val star = cache.starPath
        star.reset()
        star.moveTo(sx, sy - r)
        star.lineTo(sx + inner, sy - inner)
        star.lineTo(sx + r, sy)
        star.lineTo(sx + inner, sy + inner)
        star.lineTo(sx, sy + r)
        star.lineTo(sx - inner, sy + inner)
        star.lineTo(sx - r, sy)
        star.lineTo(sx - inner, sy - inner)
        star.close()
        drawPath(star, color = palette.sparkle.copy(alpha = alpha))
        drawPath(star, color = palette.ink.copy(alpha = alpha * 0.65f), style = Stroke(width = 0.9f * u, join = StrokeJoin.Round))
    }
}

private fun DrawScope.drawFoxExclamation(
    color: Color,
    x: Float,
    y: Float,
    u: Float
) {
    drawLine(
        color = color,
        start = Offset(x, y - 9f * u),
        end = Offset(x, y - 2.5f * u),
        strokeWidth = 2.8f * u,
        cap = StrokeCap.Round
    )
    drawCircle(color = color, radius = 1.6f * u, center = Offset(x, y + 1.2f * u))
}

private fun DrawScope.drawFoxTantrumFx(
    cache: FoxDrawCache,
    palette: FoxPalette,
    originX: Float,
    originY: Float,
    timeSec: Float,
    u: Float
) {
    val sx = originX + 18f * u
    val sy = originY - 3f * u
    cache.squigglePath.reset()
    cache.squigglePath.moveTo(sx - 4f * u, sy)
    cache.squigglePath.lineTo(sx - 1f * u, sy - 4f * u)
    cache.squigglePath.lineTo(sx + 2f * u, sy + 1f * u)
    cache.squigglePath.lineTo(sx + 5f * u, sy - 3f * u)
    drawPath(
        cache.squigglePath,
        color = palette.warning,
        style = Stroke(width = 2.0f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    for (i in 0 until 3) {
        val phase = (timeSec * 1.8f + i * 0.33f) % 1f
        val px = originX - (10f + i * 7f) * u - phase * 6f * u
        val py = originY - phase * 14f * u
        val alpha = (1f - phase) * 0.62f
        drawCircle(
            color = Color.White.copy(alpha = alpha),
            radius = (2.4f + phase * 2.2f) * u,
            center = Offset(px, py)
        )
    }
}
