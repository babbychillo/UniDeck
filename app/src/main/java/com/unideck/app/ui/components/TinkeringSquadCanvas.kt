package com.unideck.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Native 60fps animated Jetpack Compose Canvas scene featuring UniDeck's four animal
 * mascots (Rabbit, Penguin, Cat, and Bee) actively tinkering with a colorful
 * interlocking gear machine.
 *
 * Uses Material 3 tonal highlights and vibrant workshop accents (amber/gold, violet,
 * teal, coral) with zero pitch-black (#000000) backgrounds.
 */
@Composable
fun TinkeringSquadCanvas(
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f

    val infiniteTransition = rememberInfiniteTransition(label = "tinkering_squad")

    // Interlocking gear rotations (meshed speeds in alternating directions)
    val mainGearAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "main_gear"
    )
    val topGearAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "top_gear"
    )
    val rightGearAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "right_gear"
    )
    val leftPinionAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "left_pinion"
    )

    // Bee sine-wave hover + rapid wing flutter + spark twinkle
    val beeWavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bee_wave"
    )
    val beeWingFlap by infiniteTransition.animateFloat(
        initialValue = -22f,
        targetValue = 22f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 150, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bee_wings"
    )
    val sparkPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spark_phase"
    )

    // Penguin bob & wrench turn
    val penguinBob by infiniteTransition.animateFloat(
        initialValue = -1.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "penguin_bob"
    )
    val wrenchSwing by infiniteTransition.animateFloat(
        initialValue = -18f,
        targetValue = 16f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wrench_swing"
    )

    // Cat tail sway, pawing/oiling motion, and occasional blink
    val catTailSway by infiniteTransition.animateFloat(
        initialValue = -10f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cat_tail"
    )
    val catPawMotion by infiniteTransition.animateFloat(
        initialValue = -7f,
        targetValue = 9f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cat_paw"
    )
    val catBlinkPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cat_blink"
    )

    // Rabbit ear twitch & screwdriver motion
    val rabbitEarTwitch by infiniteTransition.animateFloat(
        initialValue = -4.5f,
        targetValue = 4.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rabbit_ears"
    )
    val rabbitArmMotion by infiniteTransition.animateFloat(
        initialValue = -10f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rabbit_arm"
    )

    // Tonal workshop palette (zero #000000 backgrounds)
    val stageTop = if (isDark) {
        lerp(cs.surfaceContainerHigh, Color(0xFF1F2740), 0.55f)
    } else {
        lerp(cs.surfaceContainerLowest, Color(0xFFFFF8EC), 0.72f)
    }
    val stageBottom = if (isDark) {
        lerp(cs.primaryContainer, Color(0xFF26203E), 0.45f)
    } else {
        lerp(cs.primaryContainer, Color(0xFFE9F4FF), 0.58f)
    }
    val stageBorder = cs.outlineVariant.copy(alpha = if (isDark) 0.45f else 0.35f)
    val floorTint = if (isDark) {
        lerp(cs.secondaryContainer, Color(0xFF2C3452), 0.4f).copy(alpha = 0.55f)
    } else {
        lerp(cs.secondaryContainer, Color(0xFFE2EEFA), 0.5f).copy(alpha = 0.65f)
    }

    val amberGear = Color(0xFFFFB703)
    val tealGear = Color(0xFF14B8A6)
    val violetGear = Color(0xFF8B5CF6)
    val coralGear = Color(0xFFFF5A79)
    val machineShell = if (isDark) Color(0xFF2D3650) else Color(0xFFDAE4F4)
    val machinePanel = if (isDark) Color(0xFF394466) else Color(0xFFEEF3FC)
    val ink = Color(0xFF232634)

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .semantics {
                contentDescription = "UniDeck mascots Rabbit, Penguin, Cat, and Bee tinkering with colorful gears"
            }
    ) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas

        // Unified 240x160 virtual workshop stage centered in available bounds
        val virtualW = 240f
        val virtualH = 160f
        val uniformScale = minOf(size.width / virtualW, size.height / virtualH)
        val offsetX = (size.width - virtualW * uniformScale) / 2f
        val offsetY = (size.height - virtualH * uniformScale) / 2f

        translate(left = offsetX, top = offsetY) {
            scale(scaleX = uniformScale, scaleY = uniformScale, pivot = Offset.Zero) {
                // 1. Luminous Material 3 Tonal Backdrop Pill (never #000000)
                val stageRect = Rect(4f, 6f, 236f, 154f)
                val stageClip = Path().apply {
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            rect = stageRect,
                            cornerRadius = CornerRadius(28f, 28f)
                        )
                    )
                }
                clipPath(stageClip) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(stageTop, stageBottom),
                            startY = 6f,
                            endY = 154f
                        ),
                        topLeft = Offset(4f, 6f),
                        size = Size(232f, 148f),
                        cornerRadius = CornerRadius(28f, 28f)
                    )

                    // Subtle workshop aura circles
                    drawCircle(
                        color = amberGear.copy(alpha = if (isDark) 0.10f else 0.14f),
                        radius = 52f,
                        center = Offset(120f, 84f)
                    )
                    drawCircle(
                        color = violetGear.copy(alpha = if (isDark) 0.09f else 0.10f),
                        radius = 38f,
                        center = Offset(182f, 44f)
                    )

                    // Ground workbench platform
                    drawOval(
                        color = floorTint,
                        topLeft = Offset(18f, 124f),
                        size = Size(204f, 34f)
                    )
                }
                drawRoundRect(
                    color = stageBorder,
                    topLeft = Offset(4f, 6f),
                    size = Size(232f, 148f),
                    cornerRadius = CornerRadius(28f, 28f),
                    style = Stroke(width = 1.6f)
                )

                // 2. Central Mechanical Gear Machine
                drawWorkshopMachineBase(
                    shellColor = machineShell,
                    panelColor = machinePanel,
                    accentTeal = tealGear,
                    accentCoral = coralGear,
                    ink = ink
                )

                // Interlocking Gears (4 gears, alternating CW / CCW)
                // Gear 1: Left Pinion (Coral, CCW)
                drawMechanicalGear(
                    center = Offset(86f, 94f),
                    outerRadius = 15f,
                    innerRadius = 10.5f,
                    teeth = 8,
                    angleDegrees = leftPinionAngle,
                    fillColor = coralGear,
                    hubColor = Color(0xFFFFD6DF),
                    ink = ink
                )
                // Gear 2: Large Central Gear (Warm Amber/Gold, CW)
                drawMechanicalGear(
                    center = Offset(118f, 94f),
                    outerRadius = 25f,
                    innerRadius = 19.5f,
                    teeth = 12,
                    angleDegrees = mainGearAngle,
                    fillColor = amberGear,
                    hubColor = Color(0xFFFFF0B8),
                    ink = ink
                )
                // Gear 3: Top-Right Gear (Teal, CCW)
                drawMechanicalGear(
                    center = Offset(141f, 66f),
                    outerRadius = 16.5f,
                    innerRadius = 12f,
                    teeth = 9,
                    angleDegrees = topGearAngle,
                    fillColor = tealGear,
                    hubColor = Color(0xFFCCFBF1),
                    ink = ink
                )
                // Gear 4: Lower-Right Gear (Violet, CW)
                drawMechanicalGear(
                    center = Offset(152f, 102f),
                    outerRadius = 17.5f,
                    innerRadius = 12.8f,
                    teeth = 10,
                    angleDegrees = rightGearAngle,
                    fillColor = violetGear,
                    hubColor = Color(0xFFEDE9FE),
                    ink = ink
                )

                // 3. Penguin (Top-Center/Left on machine, wearing goggles & scarf, turning wrench on top gear)
                drawTinkeringPenguin(
                    bob = penguinBob,
                    wrenchAngle = wrenchSwing,
                    scarfPrimary = lerp(Color(0xFFE63946), cs.primary, 0.22f),
                    goggleRim = tealGear,
                    ink = ink
                )

                // 4. Rabbit (Left side, holding screwdriver with subtle arm & ear motion)
                drawTinkeringRabbit(
                    earTwitch = rabbitEarTwitch,
                    armMotion = rabbitArmMotion,
                    handleColor = coralGear,
                    earPink = lerp(Color(0xFFFFA8C5), cs.tertiary, 0.22f),
                    ink = ink,
                    isDark = isDark
                )

                // 5. Cat (Right side, pawing/oiling side gear with tail sway & eye blink)
                drawTinkeringCat(
                    tailSway = catTailSway,
                    pawMotion = catPawMotion,
                    isBlinking = catBlinkPhase > 0.93f,
                    catCoat = lerp(Color(0xFFFFC2D4), cs.primary, 0.18f),
                    catEarInner = lerp(Color(0xFFFF85A1), cs.tertiary, 0.25f),
                    oilCanColor = tealGear,
                    ink = ink
                )

                // 6. Bee (Hovering along a sine wave with rapidly fluttering wings & twinkling sparks)
                val beeX = 186f + cos(beeWavePhase) * 4.5f
                val beeY = 44f + sin(beeWavePhase * 2f) * 3.8f
                drawTinkeringBee(
                    center = Offset(beeX, beeY),
                    wingFlap = beeWingFlap,
                    ink = ink
                )

                // Twinkling workshop spark particles
                drawWorkshopSparks(
                    phase = sparkPhase,
                    amber = amberGear,
                    teal = tealGear,
                    violet = violetGear,
                    coral = coralGear
                )
            }
        }
    }
}

private fun DrawScope.drawWorkshopMachineBase(
    shellColor: Color,
    panelColor: Color,
    accentTeal: Color,
    accentCoral: Color,
    ink: Color
) {
    // Machine feet
    drawRoundRect(
        color = ink.copy(alpha = 0.78f),
        topLeft = Offset(82f, 128f),
        size = Size(14f, 8f),
        cornerRadius = CornerRadius(3f, 3f)
    )
    drawRoundRect(
        color = ink.copy(alpha = 0.78f),
        topLeft = Offset(144f, 128f),
        size = Size(14f, 8f),
        cornerRadius = CornerRadius(3f, 3f)
    )

    // Main machine chassis behind the gears
    drawRoundRect(
        color = shellColor,
        topLeft = Offset(74f, 64f),
        size = Size(92f, 66f),
        cornerRadius = CornerRadius(14f, 14f)
    )
    drawRoundRect(
        color = ink,
        topLeft = Offset(74f, 64f),
        size = Size(92f, 66f),
        cornerRadius = CornerRadius(14f, 14f),
        style = Stroke(width = 2.0f)
    )

    // Inner recessed panel
    drawRoundRect(
        color = panelColor,
        topLeft = Offset(81f, 71f),
        size = Size(78f, 52f),
        cornerRadius = CornerRadius(10f, 10f)
    )

    // Exhaust chimney / gauge pipe on top-left of chassis
    drawRoundRect(
        color = accentTeal,
        topLeft = Offset(82f, 52f),
        size = Size(10f, 14f),
        cornerRadius = CornerRadius(3f, 3f)
    )
    drawRoundRect(
        color = ink,
        topLeft = Offset(82f, 52f),
        size = Size(10f, 14f),
        cornerRadius = CornerRadius(3f, 3f),
        style = Stroke(width = 1.8f)
    )

    // Tiny pressure gauge dial on chassis corner
    drawCircle(color = Color.White, radius = 5.5f, center = Offset(152f, 76f))
    drawCircle(color = ink, radius = 5.5f, center = Offset(152f, 76f), style = Stroke(width = 1.5f))
    drawLine(accentCoral, Offset(152f, 76f), Offset(155f, 73f), strokeWidth = 1.6f, cap = StrokeCap.Round)
}

private fun DrawScope.drawMechanicalGear(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    teeth: Int,
    angleDegrees: Float,
    fillColor: Color,
    hubColor: Color,
    ink: Color
) {
    val safeTeeth = teeth.coerceAtLeast(4)
    val gearPath = Path()
    val step = (2.0 * PI) / safeTeeth
    val toothWidth = step * 0.24

    for (i in 0 until safeTeeth) {
        val baseAngle = i * step
        val a0 = baseAngle - toothWidth * 1.45
        val a1 = baseAngle - toothWidth
        val a2 = baseAngle + toothWidth
        val a3 = baseAngle + toothWidth * 1.45

        val p0 = Offset(center.x + (innerRadius * cos(a0)).toFloat(), center.y + (innerRadius * sin(a0)).toFloat())
        val p1 = Offset(center.x + (outerRadius * cos(a1)).toFloat(), center.y + (outerRadius * sin(a1)).toFloat())
        val p2 = Offset(center.x + (outerRadius * cos(a2)).toFloat(), center.y + (outerRadius * sin(a2)).toFloat())
        val p3 = Offset(center.x + (innerRadius * cos(a3)).toFloat(), center.y + (innerRadius * sin(a3)).toFloat())

        if (i == 0) {
            gearPath.moveTo(p0.x, p0.y)
        } else {
            gearPath.lineTo(p0.x, p0.y)
        }
        gearPath.lineTo(p1.x, p1.y)
        gearPath.lineTo(p2.x, p2.y)
        gearPath.lineTo(p3.x, p3.y)
    }
    gearPath.close()

    rotate(degrees = angleDegrees, pivot = center) {
        drawPath(path = gearPath, color = fillColor)
        drawPath(path = gearPath, color = ink, style = Stroke(width = 1.9f, join = StrokeJoin.Round))

        // Inner ring & spokes
        val ringRadius = innerRadius * 0.62f
        drawCircle(color = hubColor, radius = ringRadius, center = center)
        drawCircle(color = ink, radius = ringRadius, center = center, style = Stroke(width = 1.5f))

        for (s in 0 until 4) {
            val spokeAngle = s * (PI / 2.0)
            val end = Offset(
                center.x + (ringRadius * cos(spokeAngle)).toFloat(),
                center.y + (ringRadius * sin(spokeAngle)).toFloat()
            )
            drawLine(color = ink.copy(alpha = 0.65f), start = center, end = end, strokeWidth = 1.5f)
        }

        // Center bolt
        drawCircle(color = fillColor, radius = innerRadius * 0.24f, center = center)
        drawCircle(color = ink, radius = innerRadius * 0.24f, center = center, style = Stroke(width = 1.5f))
    }
}

private fun DrawScope.drawTinkeringPenguin(
    bob: Float,
    wrenchAngle: Float,
    scarfPrimary: Color,
    goggleRim: Color,
    ink: Color
) {
    val coatColor = Color(0xFF2B3648)
    val bellyColor = Color(0xFFFDFEFE)
    val beakOrange = Color(0xFFFF9F1C)
    val scarfStripe = Color(0xFFFFE066)
    val px = 114f
    val py = 46f + bob

    translate(left = px, top = py) {
        // Cozy penguin body perched on top of the machine
        val body = Path().apply {
            moveTo(-13f, 6f)
            cubicTo(-13f, -10f, -7f, -17f, 0f, -17f)
            cubicTo(7f, -17f, 13f, -10f, 13f, 6f)
            cubicTo(13f, 17f, 8f, 22f, 0f, 22f)
            cubicTo(-8f, 22f, -13f, 17f, -13f, 6f)
            close()
        }
        drawPath(body, color = coatColor)
        drawPath(body, color = ink, style = Stroke(width = 2.0f, join = StrokeJoin.Round))

        // White face & belly
        val belly = Path().apply {
            moveTo(-8.5f, 7f)
            cubicTo(-8.5f, -2f, -5.5f, -7f, 0f, -4f)
            cubicTo(5.5f, -7f, 8.5f, -2f, 8.5f, 7f)
            cubicTo(8.5f, 15f, 5.5f, 19.5f, 0f, 19.5f)
            cubicTo(-5.5f, 19.5f, -8.5f, 15f, -8.5f, 7f)
            close()
        }
        drawPath(belly, color = bellyColor)
        drawPath(belly, color = ink, style = Stroke(width = 1.6f))

        // Striped Scarf
        drawRoundRect(
            color = scarfPrimary,
            topLeft = Offset(-11f, 3.5f),
            size = Size(22f, 4.8f),
            cornerRadius = CornerRadius(2.4f, 2.4f)
        )
        drawLine(scarfStripe, Offset(-5f, 4.2f), Offset(-5f, 7.6f), strokeWidth = 1.8f)
        drawLine(scarfStripe, Offset(4f, 4.2f), Offset(4f, 7.6f), strokeWidth = 1.8f)
        drawRoundRect(
            color = ink,
            topLeft = Offset(-11f, 3.5f),
            size = Size(22f, 4.8f),
            cornerRadius = CornerRadius(2.4f, 2.4f),
            style = Stroke(width = 1.5f)
        )

        // Goggles strap & lenses
        drawLine(ink, Offset(-11.5f, -7.5f), Offset(11.5f, -7.5f), strokeWidth = 2.4f)
        drawCircle(color = goggleRim, radius = 4.6f, center = Offset(-4.5f, -7.5f))
        drawCircle(color = Color(0xFFBDF0FF), radius = 3.1f, center = Offset(-4.5f, -7.5f))
        drawCircle(color = ink, radius = 4.6f, center = Offset(-4.5f, -7.5f), style = Stroke(width = 1.6f))

        drawCircle(color = goggleRim, radius = 4.6f, center = Offset(4.5f, -7.5f))
        drawCircle(color = Color(0xFFBDF0FF), radius = 3.1f, center = Offset(4.5f, -7.5f))
        drawCircle(color = ink, radius = 4.6f, center = Offset(4.5f, -7.5f), style = Stroke(width = 1.6f))
        // Goggle lens glints
        drawCircle(color = Color.White, radius = 1.0f, center = Offset(-5.6f, -8.6f))
        drawCircle(color = Color.White, radius = 1.0f, center = Offset(3.4f, -8.6f))

        // Orange beak
        val beak = Path().apply {
            moveTo(-3.2f, -2.5f)
            lineTo(3.2f, -2.5f)
            lineTo(0f, 2.0f)
            close()
        }
        drawPath(beak, color = beakOrange)
        drawPath(beak, color = ink, style = Stroke(width = 1.4f, join = StrokeJoin.Round))

        // Left flipper resting
        drawOval(color = coatColor, topLeft = Offset(-16.5f, 6f), size = Size(6f, 11f))
        drawOval(color = ink, topLeft = Offset(-16.5f, 6f), size = Size(6f, 11f), style = Stroke(width = 1.6f))

        // Right flipper + animated wrench turning the top gear
        rotate(degrees = wrenchAngle, pivot = Offset(11f, 9f)) {
            // Silver wrench extending toward top gear (141, 66)
            drawLine(
                color = Color(0xFFDCE4F0),
                start = Offset(11f, 9f),
                end = Offset(25f, 17f),
                strokeWidth = 4.2f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = ink,
                start = Offset(11f, 9f),
                end = Offset(25f, 17f),
                strokeWidth = 1.5f,
                cap = StrokeCap.Round
            )
            // Wrench C-head
            drawArc(
                color = Color(0xFFDCE4F0),
                startAngle = 55f,
                sweepAngle = 250f,
                useCenter = false,
                topLeft = Offset(21.5f, 13.5f),
                size = Size(8f, 8f),
                style = Stroke(width = 2.8f, cap = StrokeCap.Round)
            )
            drawArc(
                color = ink,
                startAngle = 55f,
                sweepAngle = 250f,
                useCenter = false,
                topLeft = Offset(21.5f, 13.5f),
                size = Size(8f, 8f),
                style = Stroke(width = 1.2f, cap = StrokeCap.Round)
            )
            // Right flipper gripping wrench
            drawOval(color = coatColor, topLeft = Offset(9f, 5.5f), size = Size(7f, 9f))
            drawOval(color = ink, topLeft = Offset(9f, 5.5f), size = Size(7f, 9f), style = Stroke(width = 1.6f))
        }
    }
}

private fun DrawScope.drawTinkeringRabbit(
    earTwitch: Float,
    armMotion: Float,
    handleColor: Color,
    earPink: Color,
    ink: Color,
    isDark: Boolean
) {
    val furMain = if (isDark) Color(0xFFF6F2EC) else Color(0xFFFFFBF7)
    val furShade = if (isDark) Color(0xFFE3DBD2) else Color(0xFFF2E8DF)

    translate(left = 48f, top = 104f) {
        // Fluffy cotton tail
        drawCircle(color = furMain, radius = 5.2f, center = Offset(-15f, 16f))
        drawCircle(color = ink, radius = 5.2f, center = Offset(-15f, 16f), style = Stroke(width = 1.7f))

        // Long ears with subtle twitch
        rotate(degrees = -10f - earTwitch, pivot = Offset(-6f, -14f)) {
            drawOval(color = furMain, topLeft = Offset(-11f, -34f), size = Size(9.5f, 22f))
            drawOval(color = earPink, topLeft = Offset(-8.5f, -30f), size = Size(4.8f, 15f))
            drawOval(color = ink, topLeft = Offset(-11f, -34f), size = Size(9.5f, 22f), style = Stroke(width = 1.9f))
        }
        rotate(degrees = 8f + earTwitch, pivot = Offset(6f, -14f)) {
            drawOval(color = furMain, topLeft = Offset(1.5f, -34f), size = Size(9.5f, 22f))
            drawOval(color = earPink, topLeft = Offset(4f, -30f), size = Size(4.8f, 15f))
            drawOval(color = ink, topLeft = Offset(1.5f, -34f), size = Size(9.5f, 22f), style = Stroke(width = 1.9f))
        }

        // Sitting body
        drawOval(color = furMain, topLeft = Offset(-14f, 0f), size = Size(28f, 24f))
        drawOval(color = furShade, topLeft = Offset(-8f, 5f), size = Size(16f, 16f))
        drawOval(color = ink, topLeft = Offset(-14f, 0f), size = Size(28f, 24f), style = Stroke(width = 2.0f))

        // Rounded head
        drawOval(color = furMain, topLeft = Offset(-15f, -18f), size = Size(30f, 24f))
        drawOval(color = ink, topLeft = Offset(-15f, -18f), size = Size(30f, 24f), style = Stroke(width = 2.0f))

        // Eyes & cheeks
        drawCircle(color = earPink.copy(alpha = 0.65f), radius = 2.6f, center = Offset(-8.5f, -2f))
        drawCircle(color = earPink.copy(alpha = 0.65f), radius = 2.6f, center = Offset(8.5f, -2f))
        drawCircle(color = ink, radius = 2.3f, center = Offset(-5.5f, -6.5f))
        drawCircle(color = Color.White, radius = 0.8f, center = Offset(-6.2f, -7.3f))
        drawCircle(color = ink, radius = 2.3f, center = Offset(6.5f, -6.5f))
        drawCircle(color = Color.White, radius = 0.8f, center = Offset(5.8f, -7.3f))

        // Tiny pink nose
        val nose = Path().apply {
            moveTo(-1.2f, -3.5f)
            lineTo(2.4f, -3.5f)
            lineTo(0.6f, -1.2f)
            close()
        }
        drawPath(nose, color = earPink)

        // Arm & coral-handled screwdriver tinkering with left pinion gear
        rotate(degrees = armMotion, pivot = Offset(10f, 7f)) {
            // Screwdriver shaft
            drawLine(
                color = Color(0xFFDCE4F0),
                start = Offset(17f, 2f),
                end = Offset(30f, -6f),
                strokeWidth = 2.4f,
                cap = StrokeCap.Round
            )
            // Coral handle
            drawLine(
                color = handleColor,
                start = Offset(10f, 6.5f),
                end = Offset(18f, 1.5f),
                strokeWidth = 5.4f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = ink,
                start = Offset(10f, 6.5f),
                end = Offset(18f, 1.5f),
                strokeWidth = 1.5f,
                cap = StrokeCap.Round
            )
            // Paw
            drawOval(color = furMain, topLeft = Offset(7f, 4f), size = Size(8.5f, 6.5f))
            drawOval(color = ink, topLeft = Offset(7f, 4f), size = Size(8.5f, 6.5f), style = Stroke(width = 1.7f))
        }
    }
}

private fun DrawScope.drawTinkeringCat(
    tailSway: Float,
    pawMotion: Float,
    isBlinking: Boolean,
    catCoat: Color,
    catEarInner: Color,
    oilCanColor: Color,
    ink: Color
) {
    val catBelly = Color(0xFFFFF5F8)

    translate(left = 192f, top = 104f) {
        // Gentle swaying tail on right
        rotate(degrees = tailSway, pivot = Offset(12f, 15f)) {
            val tailPath = Path().apply {
                moveTo(11f, 16f)
                cubicTo(22f, 15f, 25f, 3f, 19f, -4f)
            }
            drawPath(tailPath, color = ink, style = Stroke(width = 7.0f, cap = StrokeCap.Round))
            drawPath(tailPath, color = catCoat, style = Stroke(width = 3.8f, cap = StrokeCap.Round))
        }

        // Sitting body
        drawOval(color = catCoat, topLeft = Offset(-13f, 1f), size = Size(26f, 22f))
        drawOval(color = catBelly, topLeft = Offset(-7.5f, 5.5f), size = Size(15f, 15f))
        drawOval(color = ink, topLeft = Offset(-13f, 1f), size = Size(26f, 22f), style = Stroke(width = 2.0f))

        // Pointed-ear head
        val head = Path().apply {
            moveTo(-13.5f, -7f)
            lineTo(-13.5f, -20f)
            lineTo(-5.5f, -14.5f)
            cubicTo(-2f, -15.2f, 2f, -15.2f, 5.5f, -14.5f)
            lineTo(13.5f, -20f)
            lineTo(13.5f, -7f)
            cubicTo(15f, -1f, 10f, 5f, 0f, 5f)
            cubicTo(-10f, 5f, -15f, -1f, -13.5f, -7f)
            close()
        }
        drawPath(head, color = catCoat)
        drawPath(head, color = ink, style = Stroke(width = 2.0f, join = StrokeJoin.Round))

        // Inner ears
        val leftInner = Path().apply {
            moveTo(-11f, -17f)
            lineTo(-7f, -13.2f)
            lineTo(-11f, -11f)
            close()
        }
        val rightInner = Path().apply {
            moveTo(11f, -17f)
            lineTo(7f, -13.2f)
            lineTo(11f, -11f)
            close()
        }
        drawPath(leftInner, color = catEarInner)
        drawPath(rightInner, color = catEarInner)

        // Whiskers
        val whisker = ink.copy(alpha = 0.55f)
        drawLine(whisker, Offset(-11f, -3f), Offset(-18f, -4f), strokeWidth = 1.2f, cap = StrokeCap.Round)
        drawLine(whisker, Offset(-11f, -0.5f), Offset(-18f, 0.5f), strokeWidth = 1.2f, cap = StrokeCap.Round)
        drawLine(whisker, Offset(11f, -3f), Offset(18f, -4f), strokeWidth = 1.2f, cap = StrokeCap.Round)
        drawLine(whisker, Offset(11f, -0.5f), Offset(18f, 0.5f), strokeWidth = 1.2f, cap = StrokeCap.Round)

        // Eyes with occasional blink
        if (isBlinking) {
            drawLine(ink, Offset(-8.5f, -6f), Offset(-3.5f, -6f), strokeWidth = 1.9f, cap = StrokeCap.Round)
            drawLine(ink, Offset(3.5f, -6f), Offset(8.5f, -6f), strokeWidth = 1.9f, cap = StrokeCap.Round)
        } else {
            drawCircle(color = ink, radius = 2.2f, center = Offset(-6f, -6f))
            drawCircle(color = Color.White, radius = 0.8f, center = Offset(-6.7f, -6.8f))
            drawCircle(color = ink, radius = 2.2f, center = Offset(6f, -6f))
            drawCircle(color = Color.White, radius = 0.8f, center = Offset(5.3f, -6.8f))
        }

        // Blush & nose
        drawCircle(color = catEarInner.copy(alpha = 0.6f), radius = 2.3f, center = Offset(-9.2f, -2.2f))
        drawCircle(color = catEarInner.copy(alpha = 0.6f), radius = 2.3f, center = Offset(9.2f, -2.2f))
        val nose = Path().apply {
            moveTo(-1.8f, -3.0f)
            lineTo(1.8f, -3.0f)
            lineTo(0f, -1.0f)
            close()
        }
        drawPath(nose, color = catEarInner)

        // Left paw holding oil can & oiling the side gear
        rotate(degrees = pawMotion, pivot = Offset(-10f, 8f)) {
            // Oil can spout pointing toward violet gear
            drawLine(
                color = Color(0xFFFFB703),
                start = Offset(-19f, 5f),
                end = Offset(-28f, 1f),
                strokeWidth = 2.0f,
                cap = StrokeCap.Round
            )
            // Tiny golden oil drop
            drawCircle(color = Color(0xFFFFB703), radius = 1.6f, center = Offset(-30f, 3.5f))
            // Oil can body
            drawOval(color = oilCanColor, topLeft = Offset(-21f, 3f), size = Size(9f, 8f))
            drawOval(color = ink, topLeft = Offset(-21f, 3f), size = Size(9f, 8f), style = Stroke(width = 1.6f))
            // Cat paw
            drawOval(color = catCoat, topLeft = Offset(-14.5f, 5f), size = Size(8f, 6f))
            drawOval(color = ink, topLeft = Offset(-14.5f, 5f), size = Size(8f, 6f), style = Stroke(width = 1.7f))
        }
    }
}

private fun DrawScope.drawTinkeringBee(
    center: Offset,
    wingFlap: Float,
    ink: Color
) {
    val beeGold = Color(0xFFFFD43B)
    val beeShade = Color(0xFFF5B700)
    val wingTint = Color(0xFFE3F7FF)
    val blush = Color(0xFFFF85A1)

    translate(left = center.x, top = center.y) {
        // Rapidly fluttering translucent wings
        rotate(degrees = -18f - wingFlap, pivot = Offset(-2f, -6f)) {
            drawOval(color = wingTint.copy(alpha = 0.88f), topLeft = Offset(-10f, -18f), size = Size(10f, 13f))
            drawOval(color = ink, topLeft = Offset(-10f, -18f), size = Size(10f, 13f), style = Stroke(width = 1.6f))
        }
        rotate(degrees = 18f + wingFlap, pivot = Offset(4f, -6f)) {
            drawOval(color = wingTint.copy(alpha = 0.88f), topLeft = Offset(0f, -18f), size = Size(10f, 13f))
            drawOval(color = ink, topLeft = Offset(0f, -18f), size = Size(10f, 13f), style = Stroke(width = 1.6f))
        }

        // Tiny stinger
        val stinger = Path().apply {
            moveTo(11f, -1f)
            lineTo(15.5f, 1f)
            lineTo(11f, 3f)
            close()
        }
        drawPath(stinger, color = ink)

        // Striped golden bee body
        val bodyRect = Rect(-12f, -7f, 12f, 9f)
        val bodyClip = Path().apply { addOval(bodyRect) }
        clipPath(bodyClip) {
            drawOval(color = beeGold, topLeft = bodyRect.topLeft, size = bodyRect.size)
            drawOval(color = beeShade.copy(alpha = 0.45f), topLeft = Offset(-12f, 2f), size = Size(24f, 8f))
            drawRect(color = ink, topLeft = Offset(0f, -8f), size = Size(3.6f, 18f))
            drawRect(color = ink, topLeft = Offset(6.2f, -8f), size = Size(3.6f, 18f))
        }
        drawOval(color = ink, topLeft = bodyRect.topLeft, size = bodyRect.size, style = Stroke(width = 1.8f))

        // Eyes & blush
        drawCircle(color = ink, radius = 1.7f, center = Offset(-7.2f, 0.2f))
        drawCircle(color = Color.White, radius = 0.6f, center = Offset(-7.7f, -0.3f))
        drawCircle(color = ink, radius = 1.7f, center = Offset(-2.6f, 0.2f))
        drawCircle(color = Color.White, radius = 0.6f, center = Offset(-3.1f, -0.3f))
        drawCircle(color = blush.copy(alpha = 0.75f), radius = 1.7f, center = Offset(-8.5f, 3.6f))
    }
}

private fun DrawScope.drawWorkshopSparks(
    phase: Float,
    amber: Color,
    teal: Color,
    violet: Color,
    coral: Color
) {
    val sparks = listOf(
        Triple(Offset(162f, 44f), amber, 0f),
        Triple(Offset(204f, 64f), teal, 1.4f),
        Triple(Offset(64f, 48f), violet, 2.5f),
        Triple(Offset(146f, 34f), coral, 3.8f),
        Triple(Offset(86f, 34f), amber, 4.9f)
    )
    sparks.forEach { (pos, color, offset) ->
        val pulse = 0.5f + 0.5f * sin(phase + offset)
        val radius = 2.2f + pulse * 2.2f
        val alpha = 0.35f + pulse * 0.60f
        drawFourPointSparkle(
            center = pos,
            radius = radius,
            color = color.copy(alpha = alpha)
        )
    }
}

private fun DrawScope.drawFourPointSparkle(
    center: Offset,
    radius: Float,
    color: Color
) {
    val inner = radius * 0.32f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path = path, color = color)
}
