package com.unideck.app.ui.components

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal fun DrawScope.drawPenguinScene(
    cs: ColorScheme,
    mood: CompanionMood,
    idlePhase: Float,
    fastPhase: Float,
    blinkClosed: Boolean,
    hop: Float,
    shake: Float,
    prop: Float,
    exit: Float,
    angerMix: Float,
    entryScale: Float,
    forceHappyEyes: Boolean = false
): CompanionFestiveAnchors {
    val w = size.width
    val h = size.height
    val u = minOf(w, h) * 0.22f
    val floeY = h * 0.78f
    val baseCx = w * 0.50f
    val sidePropAnchor = Offset(baseCx + u * 1.32f, floeY - u * 0.16f)

    // Subtle water shadow beneath ice floe
    drawOval(
        color = cs.surfaceVariant.copy(alpha = 0.45f),
        topLeft = Offset(baseCx - u * 2.45f, floeY + u * 0.08f),
        size = Size(u * 4.90f, u * 0.56f)
    )

    // Environmental Prop: Rounded-trapezoid ice floe (gently rocks, rocks harder on storm-off)
    val floeRock = sin(idlePhase * 1.15f) * 2.2f +
        (if (mood == CompanionMood.STORMED_OFF) sin(idlePhase * 3.2f) * (1.8f + prop * 4.5f) else prop * 2.8f)

    rotate(degrees = floeRock, pivot = Offset(baseCx, floeY)) {
        // Front vertical ice ledge
        val frontIce = Path().apply {
            moveTo(baseCx - u * 1.92f, floeY - u * 0.14f)
            lineTo(baseCx + u * 1.92f, floeY - u * 0.14f)
            lineTo(baseCx + u * 1.66f, floeY + u * 0.34f)
            lineTo(baseCx - u * 1.66f, floeY + u * 0.34f)
            close()
        }
        drawPath(
            path = frontIce,
            color = cs.primaryContainer,
            style = Stroke(width = u * 0.14f, join = StrokeJoin.Round)
        )
        drawPath(path = frontIce, color = cs.primaryContainer)

        // Top flat-ish trapezoid ice deck
        val topIce = Path().apply {
            moveTo(baseCx - u * 1.56f, floeY - u * 0.36f)
            lineTo(baseCx + u * 1.56f, floeY - u * 0.36f)
            lineTo(baseCx + u * 1.94f, floeY - u * 0.08f)
            lineTo(baseCx - u * 1.94f, floeY - u * 0.08f)
            close()
        }
        drawPath(
            path = topIce,
            color = cs.surfaceVariant,
            style = Stroke(width = u * 0.14f, join = StrokeJoin.Round)
        )
        drawPath(path = topIce, color = cs.surfaceVariant)

        // Subtle crisp ice facet highlight
        drawLine(
            color = cs.surface.copy(alpha = 0.55f),
            start = Offset(baseCx - u * 1.18f, floeY - u * 0.24f),
            end = Offset(baseCx + u * 0.65f, floeY - u * 0.24f),
            strokeWidth = u * 0.065f,
            cap = StrokeCap.Round
        )
    }

    if (exit >= 0.99f) {
        return CompanionFestiveAnchors(
            headTop = Offset(baseCx, floeY - u * 1.78f),
            bodyCenter = Offset(baseCx, floeY - u * 1.02f),
            sidePropBase = sidePropAnchor,
            unit = u,
            isAnimalVisible = false
        )
    }

    // Storm-off: drop smoothly onto belly and slide rapidly horizontally off-screen
    val bellyDrop = (exit * 3.0f).coerceIn(0f, 1f)
    val slideProgress = ((exit - 0.18f) / 0.82f).coerceIn(0f, 1f)
    val slideTx = slideProgress * slideProgress * (w * 0.96f)
    val slideDropY = bellyDrop * u * 0.36f

    val idleWaddle = if (mood == CompanionMood.IDLE) sin(idlePhase * 1.5f) * 4.8f else 0f
    val penguinCx = baseCx + shake * u * 0.17f + slideTx
    val penguinCy = floeY - u * 1.02f - hop * u * 0.72f + slideDropY
    val penguinRot = idleWaddle + bellyDrop * 86f

    val bodyColor = lerp(cs.primary, cs.error, angerMix)
    val bellyColor = lerp(cs.surface, cs.errorContainer, angerMix * 0.45f)
    val beakColor = cs.tertiary

    // Crisp slide speed streaks when zooming on belly
    if (slideProgress > 0.04f) {
        val streakAlpha = (1f - slideProgress).coerceIn(0.15f, 0.7f)
        drawLine(
            color = cs.primary.copy(alpha = streakAlpha),
            start = Offset(penguinCx - u * 1.15f, floeY - u * 0.26f),
            end = Offset(penguinCx - u * 1.95f, floeY - u * 0.26f),
            strokeWidth = u * 0.06f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = cs.primary.copy(alpha = streakAlpha * 0.7f),
            start = Offset(penguinCx - u * 1.0f, floeY - u * 0.44f),
            end = Offset(penguinCx - u * 1.62f, floeY - u * 0.44f),
            strokeWidth = u * 0.05f,
            cap = StrokeCap.Round
        )
    }

    withTransform({
        scale(entryScale, entryScale, pivot = Offset(penguinCx, floeY - u * 0.18f))
        rotate(degrees = penguinRot, pivot = Offset(penguinCx, penguinCy + u * 0.35f))
    }) {
        // Two small rounded feet
        val leftFootLift = if (mood == CompanionMood.IDLE) sin(idlePhase * 1.5f).coerceAtLeast(0f) * u * 0.08f else 0f
        val rightFootLift = if (mood == CompanionMood.IDLE) (-sin(idlePhase * 1.5f)).coerceAtLeast(0f) * u * 0.08f else 0f
        drawOval(
            color = beakColor,
            topLeft = Offset(penguinCx - u * 0.46f, penguinCy + u * 0.68f - leftFootLift),
            size = Size(u * 0.36f, u * 0.18f)
        )
        drawOval(
            color = beakColor,
            topLeft = Offset(penguinCx + u * 0.10f, penguinCy + u * 0.68f - rightFootLift),
            size = Size(u * 0.36f, u * 0.18f)
        )

        // Side flippers (wiggle gently at idle, rapid flap on playful hop, puff out when angry)
        val flipperAngle = when (mood) {
            CompanionMood.PLAYFUL -> 28f + sin(fastPhase * 2.4f) * 28f
            CompanionMood.ANGRY -> 42f + sin(fastPhase * 2.8f) * 8f
            CompanionMood.STORMED_OFF -> 24f + sin(fastPhase * 2f) * 14f
            CompanionMood.IDLE -> 12f + sin(idlePhase * 2.2f) * 6f
        }
        rotate(degrees = flipperAngle, pivot = Offset(penguinCx - u * 0.54f, penguinCy - u * 0.08f)) {
            drawOval(
                color = bodyColor,
                topLeft = Offset(penguinCx - u * 0.88f, penguinCy - u * 0.12f),
                size = Size(u * 0.38f, u * 0.78f)
            )
        }
        rotate(degrees = -flipperAngle, pivot = Offset(penguinCx + u * 0.54f, penguinCy - u * 0.08f)) {
            drawOval(
                color = bodyColor,
                topLeft = Offset(penguinCx + u * 0.50f, penguinCy - u * 0.12f),
                size = Size(u * 0.38f, u * 0.78f)
            )
        }

        // Main oval body
        val bw = u * 1.24f * (1f + angerMix * 0.08f)
        val bh = u * 1.62f
        drawOval(
            color = bodyColor,
            topLeft = Offset(penguinCx - bw / 2f, penguinCy - bh / 2f),
            size = Size(bw, bh)
        )

        // Contrasting bright belly oval
        drawOval(
            color = bellyColor,
            topLeft = Offset(penguinCx - bw * 0.34f, penguinCy - bh * 0.22f),
            size = Size(bw * 0.68f, bh * 0.68f)
        )

        // Eyes
        val eyeY = penguinCy - u * 0.34f
        val eyeDx = u * 0.23f
        when {
            mood == CompanionMood.PLAYFUL || forceHappyEyes -> {
                drawHappySquintEye(Offset(penguinCx - eyeDx, eyeY), u * 0.11f, cs.onPrimary, u * 0.075f)
                drawHappySquintEye(Offset(penguinCx + eyeDx, eyeY), u * 0.11f, cs.onPrimary, u * 0.075f)
            }
            blinkClosed && mood == CompanionMood.IDLE -> {
                drawLine(cs.onPrimary, Offset(penguinCx - eyeDx - u * 0.09f, eyeY), Offset(penguinCx - eyeDx + u * 0.09f, eyeY), u * 0.065f, StrokeCap.Round)
                drawLine(cs.onPrimary, Offset(penguinCx + eyeDx - u * 0.09f, eyeY), Offset(penguinCx + eyeDx + u * 0.09f, eyeY), u * 0.065f, StrokeCap.Round)
            }
            else -> {
                drawCircle(cs.surface, u * 0.135f, Offset(penguinCx - eyeDx, eyeY))
                drawCircle(cs.surface, u * 0.135f, Offset(penguinCx + eyeDx, eyeY))
                drawCircle(cs.onSurface, u * 0.075f, Offset(penguinCx - eyeDx, eyeY))
                drawCircle(cs.onSurface, u * 0.075f, Offset(penguinCx + eyeDx, eyeY))
                if (mood == CompanionMood.ANGRY) {
                    drawLine(cs.errorContainer, Offset(penguinCx - eyeDx - u * 0.14f, eyeY - u * 0.16f), Offset(penguinCx - eyeDx + u * 0.12f, eyeY - u * 0.05f), u * 0.085f, StrokeCap.Round)
                    drawLine(cs.errorContainer, Offset(penguinCx + eyeDx + u * 0.14f, eyeY - u * 0.16f), Offset(penguinCx + eyeDx - u * 0.12f, eyeY - u * 0.05f), u * 0.085f, StrokeCap.Round)
                }
            }
        }

        // Small triangle beak
        val beak = Path().apply {
            moveTo(penguinCx - u * 0.15f, eyeY + u * 0.12f)
            lineTo(penguinCx + u * 0.15f, eyeY + u * 0.12f)
            lineTo(penguinCx, eyeY + u * 0.34f)
            close()
        }
        drawPath(beak, beakColor)

        if (mood == CompanionMood.ANGRY) {
            drawAngerMark(Offset(penguinCx + u * 0.66f, penguinCy - u * 0.84f), u * 0.64f, cs.error)
        }
    }

    return CompanionFestiveAnchors(
        headTop = Offset(penguinCx, penguinCy - u * 0.78f),
        bodyCenter = Offset(penguinCx, penguinCy),
        sidePropBase = sidePropAnchor,
        unit = u,
        headPivot = Offset(penguinCx, penguinCy + u * 0.35f),
        headRotationDeg = penguinRot
    )
}

internal fun DrawScope.drawBunnyScene(
    cs: ColorScheme,
    mood: CompanionMood,
    idlePhase: Float,
    fastPhase: Float,
    blinkClosed: Boolean,
    hop: Float,
    shake: Float,
    prop: Float,
    exit: Float,
    angerMix: Float,
    entryScale: Float,
    replaceSideProp: Boolean = false,
    forceHappyEyes: Boolean = false
): CompanionFestiveAnchors {
    val w = size.width
    val h = size.height
    val u = minOf(w, h) * 0.22f
    val groundY = h * 0.82f
    val baseCx = w * 0.44f
    val sidePropAnchor = Offset(baseCx + u * 1.48f, groundY)

    // Ground shadow ellipse
    drawOval(
        color = cs.surfaceVariant.copy(alpha = 0.55f),
        topLeft = Offset(baseCx - u * 1.45f, groundY - u * 0.14f),
        size = Size(u * 3.45f, u * 0.30f)
    )

    // Environmental Prop: Minimal geometric carrot (replaced on Diwali / Patriotic / Birthday)
    if (!replaceSideProp) {
        val carrotBaseX = baseCx + u * 1.46f + (if (mood == CompanionMood.PLAYFUL) prop * u * 0.22f else 0f)
        val carrotBaseY = groundY - u * 0.04f
        val carrotTilt = when (mood) {
            CompanionMood.PLAYFUL -> 18f + sin(prop * PI).toFloat() * 20f
            CompanionMood.STORMED_OFF -> 24f + prop * 16f
            else -> 22f + sin(idlePhase * 1.1f) * 2f
        }

        rotate(degrees = carrotTilt, pivot = Offset(carrotBaseX, carrotBaseY)) {
            // Two tiny geometric leaf strokes at top of carrot
            val leafStroke = Stroke(width = u * 0.08f, cap = StrokeCap.Round)
            val leafOrigin = Offset(carrotBaseX, carrotBaseY - u * 0.84f)
            drawLine(
                color = cs.secondary,
                start = leafOrigin,
                end = Offset(leafOrigin.x - u * 0.22f, leafOrigin.y - u * 0.28f),
                strokeWidth = leafStroke.width,
                cap = StrokeCap.Round
            )
            drawLine(
                color = cs.secondary,
                start = leafOrigin,
                end = Offset(leafOrigin.x + u * 0.22f, leafOrigin.y - u * 0.26f),
                strokeWidth = leafStroke.width,
                cap = StrokeCap.Round
            )

            // Tapered rounded geometric carrot body
            val carrotPath = Path().apply {
                moveTo(carrotBaseX - u * 0.26f, carrotBaseY - u * 0.80f)
                quadraticTo(carrotBaseX, carrotBaseY - u * 0.92f, carrotBaseX + u * 0.26f, carrotBaseY - u * 0.80f)
                lineTo(carrotBaseX + u * 0.05f, carrotBaseY - u * 0.04f)
                quadraticTo(carrotBaseX, carrotBaseY + u * 0.02f, carrotBaseX - u * 0.05f, carrotBaseY - u * 0.04f)
                close()
            }
            drawPath(carrotPath, cs.tertiary)
            // Minimal ridge lines
            drawLine(
                color = cs.tertiaryContainer.copy(alpha = 0.85f),
                start = Offset(carrotBaseX - u * 0.14f, carrotBaseY - u * 0.58f),
                end = Offset(carrotBaseX + u * 0.08f, carrotBaseY - u * 0.58f),
                strokeWidth = u * 0.048f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = cs.tertiaryContainer.copy(alpha = 0.85f),
                start = Offset(carrotBaseX - u * 0.08f, carrotBaseY - u * 0.36f),
                end = Offset(carrotBaseX + u * 0.10f, carrotBaseY - u * 0.36f),
                strokeWidth = u * 0.048f,
                cap = StrokeCap.Round
            )
        }
    }

    if (exit >= 0.99f) {
        return CompanionFestiveAnchors(
            headTop = Offset(baseCx, groundY - u * 1.22f),
            bodyCenter = Offset(baseCx, groundY - u * 0.64f),
            sidePropBase = sidePropAnchor,
            unit = u,
            isAnimalVisible = false
        )
    }

    // Storm-off: 3 fast high parabolic bounds off-screen
    val boundTx = exit * (w * 0.86f)
    val boundArc = if (exit > 0.01f) abs(sin(exit * 3.0 * PI)).toFloat() * u * 1.12f else 0f
    val thumpBounce = if (mood == CompanionMood.ANGRY) abs(sin(fastPhase * 1.8f)) * u * 0.12f else 0f

    val bunnyCx = baseCx + shake * u * 0.18f + boundTx
    val bunnyCy = groundY - u * 0.64f - hop * u * 1.05f - boundArc - thumpBounce
    val hopTilt = (if (exit > 0.01f) 10f else hop * 7f)

    val bodyColor = lerp(cs.primaryContainer, cs.error.copy(alpha = 0.34f), angerMix)
    val earOuterColor = lerp(cs.primary, cs.error, angerMix)
    val earInnerColor = lerp(cs.secondaryContainer, cs.errorContainer, angerMix)

    withTransform({
        scale(entryScale, entryScale, pivot = Offset(bunnyCx, groundY))
        rotate(degrees = hopTilt, pivot = Offset(bunnyCx, bunnyCy))
    }) {
        // Tiny cotton-ball tail on left rear
        drawCircle(
            color = cs.surface,
            radius = u * 0.24f,
            center = Offset(bunnyCx - u * 0.72f, bunnyCy + u * 0.20f)
        )
        drawCircle(
            color = earOuterColor.copy(alpha = 0.35f),
            radius = u * 0.24f,
            center = Offset(bunnyCx - u * 0.72f, bunnyCy + u * 0.20f),
            style = Stroke(width = u * 0.05f)
        )

        // Two tall oval ears
        val idleRightFlop = if (mood == CompanionMood.IDLE) {
            val flopWave = sin(idlePhase)
            if (flopWave > 0.45f) (flopWave - 0.45f) * 28f else 0f
        } else 0f

        val leftEarAngle = when (mood) {
            CompanionMood.ANGRY -> -62f
            CompanionMood.PLAYFUL -> -18f - hop * 22f
            CompanionMood.STORMED_OFF -> -34f - (boundArc / u) * 14f
            CompanionMood.IDLE -> -10f + sin(idlePhase * 1.2f) * 2.5f
        }
        val rightEarAngle = when (mood) {
            CompanionMood.ANGRY -> -46f
            CompanionMood.PLAYFUL -> 12f - hop * 24f
            CompanionMood.STORMED_OFF -> -20f - (boundArc / u) * 14f
            CompanionMood.IDLE -> 10f + idleRightFlop
        }

        // Left ear
        rotate(degrees = leftEarAngle, pivot = Offset(bunnyCx - u * 0.24f, bunnyCy - u * 0.52f)) {
            drawOval(
                color = earOuterColor,
                topLeft = Offset(bunnyCx - u * 0.42f, bunnyCy - u * 1.46f),
                size = Size(u * 0.36f, u * 0.98f)
            )
            drawOval(
                color = earInnerColor,
                topLeft = Offset(bunnyCx - u * 0.33f, bunnyCy - u * 1.32f),
                size = Size(u * 0.18f, u * 0.68f)
            )
        }
        // Right ear
        rotate(degrees = rightEarAngle, pivot = Offset(bunnyCx + u * 0.24f, bunnyCy - u * 0.52f)) {
            drawOval(
                color = earOuterColor,
                topLeft = Offset(bunnyCx + u * 0.06f, bunnyCy - u * 1.46f),
                size = Size(u * 0.36f, u * 0.98f)
            )
            drawOval(
                color = earInnerColor,
                topLeft = Offset(bunnyCx + u * 0.15f, bunnyCy - u * 1.32f),
                size = Size(u * 0.18f, u * 0.68f)
            )
        }

        // Round blob body
        val breath = sin(idlePhase * 1.3f) * 0.03f
        val bw = u * 1.44f * (1f + breath)
        val bh = u * 1.26f * (1f - breath * 0.6f)
        drawOval(
            color = bodyColor,
            topLeft = Offset(bunnyCx - bw / 2f, bunnyCy - bh / 2f),
            size = Size(bw, bh)
        )
        drawOval(
            color = earOuterColor.copy(alpha = 0.45f),
            topLeft = Offset(bunnyCx - bw / 2f, bunnyCy - bh / 2f),
            size = Size(bw, bh),
            style = Stroke(width = u * 0.055f)
        )

        // Small front paws
        drawOval(
            color = earOuterColor,
            topLeft = Offset(bunnyCx - u * 0.42f, bunnyCy + u * 0.46f),
            size = Size(u * 0.30f, u * 0.18f)
        )
        drawOval(
            color = earOuterColor,
            topLeft = Offset(bunnyCx + u * 0.14f, bunnyCy + u * 0.46f),
            size = Size(u * 0.30f, u * 0.18f)
        )

        // Eyes
        val eyeY = bunnyCy - u * 0.12f
        val eyeDx = u * 0.28f
        when {
            mood == CompanionMood.PLAYFUL || forceHappyEyes -> {
                drawHappySquintEye(Offset(bunnyCx - eyeDx, eyeY), u * 0.11f, cs.onSurface, u * 0.075f)
                drawHappySquintEye(Offset(bunnyCx + eyeDx, eyeY), u * 0.11f, cs.onSurface, u * 0.075f)
            }
            blinkClosed && mood == CompanionMood.IDLE -> {
                drawLine(cs.onSurface, Offset(bunnyCx - eyeDx - u * 0.09f, eyeY), Offset(bunnyCx - eyeDx + u * 0.09f, eyeY), u * 0.065f, StrokeCap.Round)
                drawLine(cs.onSurface, Offset(bunnyCx + eyeDx - u * 0.09f, eyeY), Offset(bunnyCx + eyeDx + u * 0.09f, eyeY), u * 0.065f, StrokeCap.Round)
            }
            else -> {
                drawCircle(cs.onSurface, u * 0.095f, Offset(bunnyCx - eyeDx, eyeY))
                drawCircle(cs.onSurface, u * 0.095f, Offset(bunnyCx + eyeDx, eyeY))
                if (mood == CompanionMood.ANGRY) {
                    drawLine(cs.error, Offset(bunnyCx - eyeDx - u * 0.15f, eyeY - u * 0.16f), Offset(bunnyCx - eyeDx + u * 0.12f, eyeY - u * 0.05f), u * 0.085f, StrokeCap.Round)
                    drawLine(cs.error, Offset(bunnyCx + eyeDx + u * 0.15f, eyeY - u * 0.16f), Offset(bunnyCx + eyeDx - u * 0.12f, eyeY - u * 0.05f), u * 0.085f, StrokeCap.Round)
                }
            }
        }

        // Twitching nose & gentle mouth
        val noseTwitchY = if (mood == CompanionMood.IDLE) sin(idlePhase * 4f) * u * 0.025f else 0f
        val noseCenter = Offset(bunnyCx, eyeY + u * 0.16f + noseTwitchY)
        drawOval(
            color = cs.tertiary,
            topLeft = Offset(noseCenter.x - u * 0.09f, noseCenter.y - u * 0.06f),
            size = Size(u * 0.18f, u * 0.12f)
        )
        if (mood == CompanionMood.ANGRY) {
            drawLine(
                color = cs.onSurface,
                start = Offset(bunnyCx - u * 0.13f, noseCenter.y + u * 0.16f),
                end = Offset(bunnyCx + u * 0.13f, noseCenter.y + u * 0.16f),
                strokeWidth = u * 0.06f,
                cap = StrokeCap.Round
            )
            drawAngerMark(Offset(bunnyCx + u * 0.72f, bunnyCy - u * 0.74f), u * 0.65f, cs.error)
        } else {
            val mouth = Path().apply {
                moveTo(bunnyCx - u * 0.14f, noseCenter.y + u * 0.12f)
                quadraticTo(bunnyCx - u * 0.06f, noseCenter.y + u * 0.21f, bunnyCx, noseCenter.y + u * 0.12f)
                quadraticTo(bunnyCx + u * 0.06f, noseCenter.y + u * 0.21f, bunnyCx + u * 0.14f, noseCenter.y + u * 0.12f)
            }
            drawPath(mouth, cs.onSurface.copy(alpha = 0.8f), style = Stroke(width = u * 0.055f, cap = StrokeCap.Round))
        }
    }

    return CompanionFestiveAnchors(
        headTop = Offset(bunnyCx, bunnyCy - u * 0.58f),
        bodyCenter = Offset(bunnyCx, bunnyCy),
        sidePropBase = sidePropAnchor,
        unit = u,
        headPivot = Offset(bunnyCx, bunnyCy),
        headRotationDeg = hopTilt
    )
}

internal fun DrawScope.drawBeeScene(
    cs: ColorScheme,
    mood: CompanionMood,
    idlePhase: Float,
    fastPhase: Float,
    blinkClosed: Boolean,
    hop: Float,
    shake: Float,
    prop: Float,
    exit: Float,
    angerMix: Float,
    entryScale: Float,
    replaceSideProp: Boolean = false,
    forceHappyEyes: Boolean = false
): CompanionFestiveAnchors {
    val w = size.width
    val h = size.height
    val u = minOf(w, h) * 0.22f
    val groundY = h * 0.84f
    val flowerBaseX = w * 0.62f
    val beeHomeX = w * 0.40f
    val beeHomeY = h * 0.48f
    val sidePropAnchor = Offset(flowerBaseX, groundY)

    // Subtle ground oval under flower / side prop
    drawOval(
        color = cs.surfaceVariant.copy(alpha = 0.48f),
        topLeft = Offset(flowerBaseX - u * 0.75f, groundY - u * 0.10f),
        size = Size(u * 1.50f, u * 0.22f)
    )

    // Environmental Prop: Simple 5-petal circle flower (replaced on Diwali / Patriotic / Birthday)
    if (!replaceSideProp) {
        val flowerSway = sin(idlePhase * 1.3f) * 5f +
            (if (mood == CompanionMood.PLAYFUL || mood == CompanionMood.STORMED_OFF) sin(fastPhase * 1.6f) * prop * 12f else 0f)
        val flowerHead = Offset(flowerBaseX, groundY - u * 1.15f)

        rotate(degrees = flowerSway, pivot = Offset(flowerBaseX, groundY)) {
            // Curved stem
            val stemPath = Path().apply {
                moveTo(flowerBaseX, groundY)
                quadraticTo(flowerBaseX - u * 0.12f, groundY - u * 0.56f, flowerHead.x, flowerHead.y)
            }
            drawPath(
                path = stemPath,
                color = cs.secondary,
                style = Stroke(width = u * 0.10f, cap = StrokeCap.Round)
            )
            // Small side leaf
            rotate(degrees = -30f, pivot = Offset(flowerBaseX - u * 0.05f, groundY - u * 0.46f)) {
                drawOval(
                    color = cs.secondary,
                    topLeft = Offset(flowerBaseX - u * 0.46f, groundY - u * 0.58f),
                    size = Size(u * 0.44f, u * 0.20f)
                )
            }
            // 5 circular petals around center
            val petalOrbit = u * 0.30f
            val petalR = u * 0.23f
            for (i in 0 until 5) {
                val angle = (i * 72.0 - 90.0) * PI / 180.0
                val px = flowerHead.x + cos(angle).toFloat() * petalOrbit
                val py = flowerHead.y + sin(angle).toFloat() * petalOrbit
                drawCircle(color = cs.primaryContainer, radius = petalR, center = Offset(px, py))
                drawCircle(
                    color = cs.secondary.copy(alpha = 0.4f),
                    radius = petalR,
                    center = Offset(px, py),
                    style = Stroke(width = u * 0.04f)
                )
            }
            // Bright center dot
            drawCircle(color = cs.tertiary, radius = u * 0.22f, center = flowerHead)
        }
    }

    if (exit >= 0.99f) {
        return CompanionFestiveAnchors(
            headTop = Offset(beeHomeX + u * 0.24f, beeHomeY - u * 0.44f),
            bodyCenter = Offset(beeHomeX, beeHomeY),
            sidePropBase = sidePropAnchor,
            unit = u,
            isAnimalVisible = false
        )
    }

    // Idle figure-8 hover, Playful excited loop-de-loop spin, Angry tight buzz-vibrate, Storm-off diagonal high-speed zip!
    val figure8X = if (mood == CompanionMood.IDLE) sin(idlePhase) * u * 0.30f else 0f
    val figure8Y = if (mood == CompanionMood.IDLE) sin(idlePhase * 2f) * u * 0.22f else 0f

    val loopAngle = prop * (2.0 * PI).toFloat()
    val loopX = if (mood == CompanionMood.PLAYFUL) sin(loopAngle) * u * 0.95f else 0f
    val loopY = if (mood == CompanionMood.PLAYFUL) (1f - cos(loopAngle)) * -u * 0.62f - hop * u * 0.28f else 0f

    val angryBuzzX = if (mood == CompanionMood.ANGRY) sin(fastPhase * 4.5f) * u * 0.14f + shake * u * 0.14f else 0f
    val angryBuzzY = if (mood == CompanionMood.ANGRY) cos(fastPhase * 5.2f) * u * 0.11f else 0f

    val zipProgress = exit * exit
    val zipTx = zipProgress * (w * 0.92f)
    val zipTy = -zipProgress * (h * 0.92f)

    val beeCx = beeHomeX + figure8X + loopX + angryBuzzX + zipTx
    val beeCy = beeHomeY + figure8Y + loopY + angryBuzzY + zipTy

    val beeRot = when {
        exit > 0.01f -> -30f
        mood == CompanionMood.PLAYFUL -> (prop * 360f) % 360f
        mood == CompanionMood.ANGRY -> sin(fastPhase * 3.5f) * 8f
        else -> cos(idlePhase) * 6f
    }

    // Diagonal zip speed streaks when storming off
    if (exit > 0.05f) {
        val alpha = (1f - exit).coerceIn(0.15f, 0.72f)
        drawLine(
            color = cs.primary.copy(alpha = alpha),
            start = Offset(beeCx - u * 0.65f, beeCy + u * 0.45f),
            end = Offset(beeCx - u * 1.45f, beeCy + u * 1.00f),
            strokeWidth = u * 0.06f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = cs.primary.copy(alpha = alpha * 0.65f),
            start = Offset(beeCx - u * 0.55f, beeCy + u * 0.20f),
            end = Offset(beeCx - u * 1.20f, beeCy + u * 0.65f),
            strokeWidth = u * 0.045f,
            cap = StrokeCap.Round
        )
    }

    val bodyColor = lerp(cs.primary, cs.error, angerMix)
    val stripeColor = cs.onSurface.copy(alpha = 0.88f)
    val wingColor = cs.surfaceVariant.copy(alpha = 0.76f)
    val wingStrokeColor = cs.onSurfaceVariant.copy(alpha = 0.45f)

    withTransform({
        scale(entryScale, entryScale, pivot = Offset(beeCx, beeCy))
        rotate(degrees = beeRot, pivot = Offset(beeCx, beeCy))
    }) {
        // Rapidly fluttering translucent oval wings on top
        val wingFlap = sin(fastPhase * if (mood == CompanionMood.ANGRY || exit > 0.01f) 5.5f else 3.2f) * 26f
        rotate(degrees = -22f - wingFlap, pivot = Offset(beeCx - u * 0.14f, beeCy - u * 0.34f)) {
            drawOval(
                color = wingColor,
                topLeft = Offset(beeCx - u * 0.46f, beeCy - u * 0.96f),
                size = Size(u * 0.44f, u * 0.66f)
            )
            drawOval(
                color = wingStrokeColor,
                topLeft = Offset(beeCx - u * 0.46f, beeCy - u * 0.96f),
                size = Size(u * 0.44f, u * 0.66f),
                style = Stroke(width = u * 0.04f)
            )
        }
        rotate(degrees = 18f + wingFlap, pivot = Offset(beeCx + u * 0.08f, beeCy - u * 0.34f)) {
            drawOval(
                color = wingColor,
                topLeft = Offset(beeCx - u * 0.08f, beeCy - u * 0.92f),
                size = Size(u * 0.40f, u * 0.62f)
            )
            drawOval(
                color = wingStrokeColor,
                topLeft = Offset(beeCx - u * 0.08f, beeCy - u * 0.92f),
                size = Size(u * 0.40f, u * 0.62f),
                style = Stroke(width = u * 0.04f)
            )
        }

        // Tiny rear stinger triangle
        val stinger = Path().apply {
            moveTo(beeCx - u * 0.64f, beeCy - u * 0.10f)
            lineTo(beeCx - u * 0.64f, beeCy + u * 0.10f)
            lineTo(beeCx - u * 0.86f, beeCy)
            close()
        }
        drawPath(stinger, stripeColor)

        // Horizontal oval body
        val bw = u * 1.38f
        val bh = u * 0.94f
        drawOval(
            color = bodyColor,
            topLeft = Offset(beeCx - bw / 2f, beeCy - bh / 2f),
            size = Size(bw, bh)
        )

        // Two clean vertical curved stripes (onSurface)
        drawRoundRect(
            color = stripeColor,
            topLeft = Offset(beeCx - u * 0.36f, beeCy - bh * 0.45f),
            size = Size(u * 0.18f, bh * 0.90f),
            cornerRadius = CornerRadius(u * 0.09f, u * 0.09f)
        )
        drawRoundRect(
            color = stripeColor,
            topLeft = Offset(beeCx - u * 0.04f, beeCy - bh * 0.48f),
            size = Size(u * 0.18f, bh * 0.96f),
            cornerRadius = CornerRadius(u * 0.09f, u * 0.09f)
        )

        // Small antennae at front
        drawLine(
            color = stripeColor,
            start = Offset(beeCx + u * 0.44f, beeCy - u * 0.34f),
            end = Offset(beeCx + u * 0.62f, beeCy - u * 0.58f),
            strokeWidth = u * 0.055f,
            cap = StrokeCap.Round
        )
        drawCircle(stripeColor, u * 0.06f, Offset(beeCx + u * 0.62f, beeCy - u * 0.58f))

        // Face on right side of oval
        val eyeCenter = Offset(beeCx + u * 0.36f, beeCy - u * 0.08f)
        when {
            mood == CompanionMood.PLAYFUL || forceHappyEyes -> {
                drawHappySquintEye(eyeCenter, u * 0.11f, cs.onPrimary, u * 0.075f)
            }
            blinkClosed && mood == CompanionMood.IDLE -> {
                drawLine(cs.onPrimary, Offset(eyeCenter.x - u * 0.09f, eyeCenter.y), Offset(eyeCenter.x + u * 0.09f, eyeCenter.y), u * 0.065f, StrokeCap.Round)
            }
            else -> {
                drawCircle(cs.surface, u * 0.12f, eyeCenter)
                drawCircle(cs.onSurface, u * 0.065f, Offset(eyeCenter.x + u * 0.02f, eyeCenter.y))
                if (mood == CompanionMood.ANGRY) {
                    drawLine(
                        color = cs.errorContainer,
                        start = Offset(eyeCenter.x - u * 0.12f, eyeCenter.y - u * 0.16f),
                        end = Offset(eyeCenter.x + u * 0.14f, eyeCenter.y - u * 0.06f),
                        strokeWidth = u * 0.08f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
        // Subtle smile / frown
        val mouth = Path().apply {
            if (mood == CompanionMood.ANGRY) {
                moveTo(beeCx + u * 0.32f, beeCy + u * 0.18f)
                quadraticTo(beeCx + u * 0.44f, beeCy + u * 0.10f, beeCx + u * 0.54f, beeCy + u * 0.18f)
            } else {
                moveTo(beeCx + u * 0.32f, beeCy + u * 0.14f)
                quadraticTo(beeCx + u * 0.44f, beeCy + u * 0.24f, beeCx + u * 0.54f, beeCy + u * 0.14f)
            }
        }
        drawPath(mouth, cs.onPrimary, style = Stroke(width = u * 0.055f, cap = StrokeCap.Round))

        if (mood == CompanionMood.ANGRY) {
            drawAngerMark(Offset(beeCx + u * 0.72f, beeCy - u * 0.78f), u * 0.62f, cs.error)
        }
    }

    return CompanionFestiveAnchors(
        headTop = Offset(beeCx + u * 0.24f, beeCy - u * 0.44f),
        bodyCenter = Offset(beeCx, beeCy),
        sidePropBase = sidePropAnchor,
        unit = u,
        headPivot = Offset(beeCx, beeCy),
        headRotationDeg = beeRot
    )
}

internal fun DrawScope.drawDuckScene(
    cs: ColorScheme,
    mood: CompanionMood,
    idlePhase: Float,
    ripplePhase: Float,
    fastPhase: Float,
    blinkClosed: Boolean,
    hop: Float,
    shake: Float,
    prop: Float,
    exit: Float,
    angerMix: Float,
    entryScale: Float,
    forceHappyEyes: Boolean = false
): CompanionFestiveAnchors {
    val w = size.width
    val h = size.height
    val u = minOf(w, h) * 0.22f
    val puddleY = h * 0.78f
    val baseCx = w * 0.50f
    val sidePropAnchor = Offset(baseCx + u * 1.62f, puddleY - u * 0.04f)

    // Environmental Prop: Minimal water puddle with animated ripples (stays visible after storm-off!)
    drawOval(
        color = cs.surfaceVariant.copy(alpha = 0.65f),
        topLeft = Offset(baseCx - u * 2.48f, puddleY - u * 0.50f),
        size = Size(u * 4.96f, u * 1.00f)
    )

    val rippleColor = if (mood == CompanionMood.ANGRY) cs.error else cs.primary
    val activeRipple = if (mood == CompanionMood.ANGRY) (ripplePhase * 2.2f) % 1f else ripplePhase
    listOf(activeRipple, (activeRipple + 0.5f) % 1f).forEach { r ->
        val rw = u * (2.0f + r * 2.5f)
        val rh = u * (0.42f + r * 0.50f)
        drawOval(
            color = rippleColor.copy(alpha = (1f - r) * 0.36f),
            topLeft = Offset(baseCx - rw / 2f, puddleY - rh / 2f),
            size = Size(rw, rh),
            style = Stroke(width = u * 0.055f)
        )
    }

    // Fresh splash ripple ring on playful bounce or storm-off skim!
    if (prop > 0.02f) {
        val sp = 1f - prop
        val sw = u * (1.7f + sp * 2.5f)
        val sh = u * (0.38f + sp * 0.52f)
        drawOval(
            color = cs.primary.copy(alpha = prop * 0.64f),
            topLeft = Offset(baseCx - sw / 2f, puddleY - sh / 2f),
            size = Size(sw, sh),
            style = Stroke(width = u * 0.08f)
        )
    }

    if (exit >= 0.99f) {
        return CompanionFestiveAnchors(
            headTop = Offset(baseCx + u * 0.46f, puddleY - u * 1.44f),
            bodyCenter = Offset(baseCx, puddleY - u * 0.42f),
            sidePropBase = sidePropAnchor,
            unit = u,
            isAnimalVisible = false
        )
    }

    // Storm-off: flap furiously and skim/zoom horizontally across the water
    val skimTx = exit * exit * (w * 0.94f)
    val skimBob = if (exit > 0.01f) abs(sin(fastPhase * 2.8f)) * u * 0.18f else 0f
    val idleBob = if (mood == CompanionMood.IDLE) sin(idlePhase * 1.4f) * u * 0.08f else 0f
    val idleRock = if (mood == CompanionMood.IDLE) sin(idlePhase * 1.4f) * 3.0f else 0f

    val duckCx = baseCx + shake * u * 0.18f + skimTx
    val duckCy = puddleY - u * 0.42f + idleBob - hop * u * 0.68f - skimBob
    val duckRot = idleRock + (if (exit > 0.01f) -10f else 0f)

    val bodyColor = lerp(cs.primaryContainer, cs.error.copy(alpha = 0.34f), angerMix)
    val headColor = lerp(cs.primary, cs.error, angerMix)
    val wingColor = lerp(cs.secondary, cs.error, angerMix * 0.85f)
    val billColor = cs.tertiary

    // Water skim wake lines when zooming off-screen
    if (exit > 0.05f) {
        val wakeAlpha = (1f - exit).coerceIn(0.15f, 0.72f)
        drawLine(
            color = cs.primary.copy(alpha = wakeAlpha),
            start = Offset(duckCx - u * 0.92f, puddleY - u * 0.06f),
            end = Offset(duckCx - u * 1.75f, puddleY - u * 0.06f),
            strokeWidth = u * 0.06f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = cs.primary.copy(alpha = wakeAlpha),
            radius = u * 0.07f,
            center = Offset(duckCx - u * 1.15f, puddleY - u * 0.34f)
        )
        drawCircle(
            color = cs.primary.copy(alpha = wakeAlpha * 0.75f),
            radius = u * 0.05f,
            center = Offset(duckCx - u * 1.45f, puddleY - u * 0.24f)
        )
    }

    withTransform({
        scale(entryScale, entryScale, pivot = Offset(duckCx, puddleY - u * 0.08f))
        rotate(degrees = duckRot, pivot = Offset(duckCx, duckCy))
    }) {
        // Upturned cute tail tip with occasional idle wiggle
        val tailWiggle = if (mood == CompanionMood.IDLE && sin(idlePhase * 2f) > 0.5f) {
            sin(fastPhase * 2f) * 12f
        } else 0f
        rotate(degrees = tailWiggle, pivot = Offset(duckCx - u * 0.72f, duckCy - u * 0.04f)) {
            val tailPath = Path().apply {
                moveTo(duckCx - u * 0.60f, duckCy - u * 0.14f)
                lineTo(duckCx - u * 1.04f, duckCy - u * 0.42f)
                lineTo(duckCx - u * 0.84f, duckCy + u * 0.16f)
                close()
            }
            drawPath(tailPath, headColor)
        }

        // Oval floating body
        drawOval(
            color = bodyColor,
            topLeft = Offset(duckCx - u * 0.86f, duckCy - u * 0.38f),
            size = Size(u * 1.64f, u * 0.84f)
        )
        drawOval(
            color = headColor.copy(alpha = 0.45f),
            topLeft = Offset(duckCx - u * 0.86f, duckCy - u * 0.38f),
            size = Size(u * 1.64f, u * 0.84f),
            style = Stroke(width = u * 0.055f)
        )

        // Wing arc on side (flaps happily on tap, flaps furiously on storm-off)
        val wingFlapAngle = when {
            exit > 0.01f -> -28f + sin(fastPhase * 5.0f) * 34f
            mood == CompanionMood.PLAYFUL -> -22f + sin(fastPhase * 2.6f) * 26f
            mood == CompanionMood.ANGRY -> -16f + sin(fastPhase * 3.0f) * 12f
            else -> sin(idlePhase * 1.4f) * 4f
        }
        rotate(degrees = wingFlapAngle, pivot = Offset(duckCx - u * 0.10f, duckCy - u * 0.06f)) {
            drawOval(
                color = wingColor,
                topLeft = Offset(duckCx - u * 0.44f, duckCy - u * 0.18f),
                size = Size(u * 0.82f, u * 0.44f)
            )
        }

        // Round head perched forward-top
        val headCenter = Offset(duckCx + u * 0.46f, duckCy - u * 0.58f)
        val headR = u * 0.46f

        // Bill (opens slightly for angry quack-shake!)
        val quackOpen = if (mood == CompanionMood.ANGRY) abs(sin(fastPhase * 2.6f)) * u * 0.10f else 0f
        drawRoundRect(
            color = billColor,
            topLeft = Offset(headCenter.x + headR * 0.72f, headCenter.y - u * 0.08f - quackOpen * 0.5f),
            size = Size(u * 0.42f, u * 0.15f),
            cornerRadius = CornerRadius(u * 0.08f, u * 0.08f)
        )
        drawRoundRect(
            color = billColor.copy(alpha = 0.88f),
            topLeft = Offset(headCenter.x + headR * 0.68f, headCenter.y + u * 0.04f + quackOpen * 0.5f),
            size = Size(u * 0.36f, u * 0.12f),
            cornerRadius = CornerRadius(u * 0.06f, u * 0.06f)
        )

        drawCircle(color = headColor, radius = headR, center = headCenter)

        // Eye on head
        val eyeCenter = Offset(headCenter.x + u * 0.12f, headCenter.y - u * 0.06f)
        when {
            mood == CompanionMood.PLAYFUL || forceHappyEyes -> {
                drawHappySquintEye(eyeCenter, u * 0.11f, cs.onPrimary, u * 0.075f)
            }
            blinkClosed && mood == CompanionMood.IDLE -> {
                drawLine(cs.onPrimary, Offset(eyeCenter.x - u * 0.09f, eyeCenter.y), Offset(eyeCenter.x + u * 0.09f, eyeCenter.y), u * 0.065f, StrokeCap.Round)
            }
            else -> {
                drawCircle(cs.surface, u * 0.12f, eyeCenter)
                drawCircle(cs.onSurface, u * 0.065f, Offset(eyeCenter.x + u * 0.02f, eyeCenter.y))
                if (mood == CompanionMood.ANGRY) {
                    drawLine(
                        color = cs.errorContainer,
                        start = Offset(eyeCenter.x - u * 0.14f, eyeCenter.y - u * 0.17f),
                        end = Offset(eyeCenter.x + u * 0.14f, eyeCenter.y - u * 0.05f),
                        strokeWidth = u * 0.085f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        if (mood == CompanionMood.ANGRY) {
            drawAngerMark(Offset(headCenter.x + u * 0.52f, headCenter.y - u * 0.56f), u * 0.64f, cs.error)
        }
    }

    val duckHeadCenter = Offset(duckCx + u * 0.46f, duckCy - u * 0.58f)
    return CompanionFestiveAnchors(
        headTop = Offset(duckHeadCenter.x, duckHeadCenter.y - u * 0.43f),
        bodyCenter = Offset(duckCx, duckCy),
        sidePropBase = sidePropAnchor,
        unit = u,
        headPivot = Offset(duckCx, duckCy),
        headRotationDeg = duckRot
    )
}
