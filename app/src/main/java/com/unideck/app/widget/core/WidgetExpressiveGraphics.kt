package com.unideck.app.widget.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Lightweight, anti-aliased Bitmap renderers for Material 3 Expressive Glance widget visuals
 * using resolved GlanceTheme dynamic color tokens.
 */
object WidgetExpressiveGraphics {

    fun renderWavyProgressBitmap(
        widthPx: Int,
        heightPx: Int,
        progress: Float,
        activeColor: Int,
        trackColor: Int,
        thumbColor: Int,
        density: Float
    ): Bitmap {
        val w = widthPx.coerceAtLeast(120)
        val h = heightPx.coerceAtLeast(28)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val safeProgress = progress.coerceIn(0f, 1f)
        val lineStrokeWidth = (3.4f * density).coerceIn(4f, h * 0.28f)
        val thumbHalfW = (2.2f * density).coerceAtLeast(3f)
        val thumbHalfH = (h * 0.34f).coerceAtLeast(lineStrokeWidth * 1.4f)
        val padX = thumbHalfW + lineStrokeWidth
        val usableW = (w - padX * 2f).coerceAtLeast(16f)
        val centerY = h / 2f
        val activeEndX = padX + usableW * safeProgress
        val amplitude = ((h - lineStrokeWidth * 2f) * 0.24f).coerceAtLeast(2.5f)
        val wavelength = (18f * density).coerceAtLeast(28f)

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = trackColor
            style = Paint.Style.STROKE
            strokeWidth = lineStrokeWidth
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        val activePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = activeColor
            style = Paint.Style.STROKE
            strokeWidth = lineStrokeWidth
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        val thumbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = thumbColor
            style = Paint.Style.FILL
        }

        // Remaining flat rounded track
        val trackStartX = (activeEndX + thumbHalfW * 1.6f).coerceAtMost(w - padX)
        if (trackStartX < w - padX) {
            canvas.drawLine(trackStartX, centerY, w - padX, centerY, trackPaint)
        }

        // Active smooth sine wave using fine cubic-interpolated sampling
        val activeLen = activeEndX - padX
        if (activeLen > 2f) {
            val path = Path()
            val stepPx = 2f
            val steps = (activeLen / stepPx).toInt().coerceAtLeast(8)
            val dx = activeLen / steps
            fun waveY(x: Float): Float {
                val theta = ((x - padX) / wavelength) * (2.0 * PI)
                return centerY + (sin(theta) * amplitude).toFloat()
            }
            fun waveSlope(x: Float): Float {
                val k = (2.0 * PI) / wavelength
                val theta = (x - padX) * k
                return (cos(theta) * amplitude * k).toFloat()
            }
            path.moveTo(padX, waveY(padX))
            for (i in 0 until steps) {
                val x0 = padX + i * dx
                val x1 = if (i == steps - 1) activeEndX else padX + (i + 1) * dx
                val segDx = x1 - x0
                val y0 = waveY(x0)
                val y1 = waveY(x1)
                val m0 = waveSlope(x0)
                val m1 = waveSlope(x1)
                path.cubicTo(
                    x0 + segDx / 3f, y0 + m0 * segDx / 3f,
                    x1 - segDx / 3f, y1 - m1 * segDx / 3f,
                    x1, y1
                )
            }
            canvas.drawPath(path, activePaint)
        }

        // Vertical pill thumb
        val thumbRect = RectF(
            activeEndX - thumbHalfW,
            centerY - thumbHalfH,
            activeEndX + thumbHalfW,
            centerY + thumbHalfH
        )
        canvas.drawRoundRect(thumbRect, thumbHalfW, thumbHalfW, thumbPaint)
        return bitmap
    }

    fun renderScallopedBadgeBitmap(
        sizePx: Int,
        fillColor: Int,
        strokeColor: Int = 0,
        lobes: Int = 12,
        depthFraction: Float = 0.085f
    ): Bitmap {
        val size = sizePx.coerceAtLeast(96)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val cx = size / 2f
        val cy = size / 2f
        val pad = size * 0.03f
        val baseRadius = (min(size, size) / 2f - pad) * (1f - depthFraction * 0.5f)
        val amp = baseRadius * depthFraction

        val path = Path()
        val samples = lobes * 16
        for (i in 0..samples) {
            val angle = (2.0 * PI * i) / samples
            val r = baseRadius + amp * cos(lobes * angle).toFloat()
            val x = cx + (r * cos(angle)).toFloat()
            val y = cy + (r * sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColor
            style = Paint.Style.FILL
        }
        canvas.drawPath(path, fillPaint)

        if (strokeColor != 0) {
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = strokeColor
                style = Paint.Style.STROKE
                strokeWidth = (size * 0.02f).coerceAtLeast(2f)
            }
            canvas.drawPath(path, strokePaint)
        }
        return bitmap
    }

    fun renderRadialArcGaugeBitmap(
        sizePx: Int,
        progress: Float,
        activeColor: Int,
        trackColor: Int,
        strokeWidthPx: Float,
        startAngle: Float = 135f,
        sweepMax: Float = 270f
    ): Bitmap {
        val size = sizePx.coerceAtLeast(96)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val stroke = strokeWidthPx.coerceIn(6f, size * 0.14f)
        val inset = stroke / 2f + size * 0.04f
        val oval = RectF(inset, inset, size - inset, size - inset)

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = trackColor
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
        }
        val activePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = activeColor
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
        }

        canvas.drawArc(oval, startAngle, sweepMax, false, trackPaint)
        val clamped = progress.coerceIn(0f, 1f)
        if (clamped > 0.005f) {
            canvas.drawArc(oval, startAngle, sweepMax * clamped, false, activePaint)
        }
        return bitmap
    }

    /**
     * Renders a Material 3 Expressive ("Bloom") scalloped/wavy progress ring using a
     * sine-modulated polar curve: r(theta) = baseRadius + amplitude * sin(waveCount * theta).
     */
    fun renderWavyScallopedRingBitmap(
        sizePx: Int,
        progress: Float,
        activeColor: Int,
        trackColor: Int = androidx.core.graphics.ColorUtils.setAlphaComponent(activeColor, 64),
        strokeWidthPx: Float,
        waveCount: Int = 12
    ): Bitmap {
        val size = sizePx.coerceIn(96, 512)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val stroke = strokeWidthPx.coerceIn(6f, size * 0.14f)
        val cx = size / 2f
        val cy = size / 2f
        val outerPad = stroke / 2f + size * 0.03f
        // Account for wave amplitude (5.5% of baseRadius) so outer peaks never clip
        val baseRadius = ((size / 2f - outerPad) / 1.055f).coerceAtLeast(12f)
        val amplitude = baseRadius * 0.055f
        val waves = waveCount.coerceAtLeast(1)

        fun buildWavyPath(startDeg: Float, sweepDeg: Float, closeLoop: Boolean): Path {
            val path = Path()
            val totalSteps = sweepDeg.toInt().coerceAtLeast(1)
            for (step in 0..totalSteps) {
                val deg = startDeg + (sweepDeg * step / totalSteps.toFloat())
                val theta = Math.toRadians(deg.toDouble())
                val r = baseRadius + amplitude * sin(waves * theta).toFloat()
                val x = cx + r * cos(theta).toFloat()
                val y = cy + r * sin(theta).toFloat()
                if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            if (closeLoop) path.close()
            return path
        }

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = trackColor
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val activePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = activeColor
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        canvas.drawPath(buildWavyPath(startDeg = -90f, sweepDeg = 360f, closeLoop = true), trackPaint)

        val clamped = progress.coerceIn(0f, 1f)
        if (clamped > 0.005f) {
            val sweep = 360f * clamped
            canvas.drawPath(
                buildWavyPath(startDeg = -90f, sweepDeg = sweep, closeLoop = clamped >= 0.999f),
                activePaint
            )
        }
        return bitmap
    }

    /**
     * Renders a true 1:1 circular Exam Radar badge with a tonal circle background,
     * a concentric wavy progress arc (~70% diameter), and a thinner smooth remaining track.
     */
    fun renderExamRadarBitmap(
        sizePx: Int = 440,
        progress: Float,
        backgroundColor: Int,
        activeColor: Int,
        trackColor: Int = androidx.core.graphics.ColorUtils.setAlphaComponent(activeColor, 89),
        waveCount: Int = 14
    ): Bitmap {
        val size = sizePx.coerceIn(120, 512)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val cx = size / 2f
        val cy = size / 2f
        val outerRadius = size / 2f - size * 0.02f

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = backgroundColor
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, outerRadius, bgPaint)

        val baseRadius = outerRadius * 0.72f
        val amplitude = baseRadius * 0.048f
        val activeStroke = (size * 0.030f).coerceIn(6f, size * 0.055f)
        val trackStroke = (activeStroke * 0.45f).coerceAtLeast(3f)
        val waves = waveCount.coerceAtLeast(1)

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = trackColor
            style = Paint.Style.STROKE
            strokeWidth = trackStroke
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val activePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = activeColor
            style = Paint.Style.STROKE
            strokeWidth = activeStroke
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        val trackRect = RectF(
            cx - baseRadius,
            cy - baseRadius,
            cx + baseRadius,
            cy + baseRadius
        )

        val clamped = progress.coerceIn(0f, 1f)
        if (clamped <= 0.005f) {
            canvas.drawArc(trackRect, -90f, 360f, false, trackPaint)
            return bitmap
        }

        val sweep = 360f * clamped
        val path = Path()
        val totalSteps = (sweep * 1.5f).toInt().coerceAtLeast(8)
        for (step in 0..totalSteps) {
            val deg = -90f + (sweep * step / totalSteps.toFloat())
            val theta = Math.toRadians(deg.toDouble())
            val r = baseRadius + amplitude * sin(waves * theta).toFloat()
            val x = cx + r * cos(theta).toFloat()
            val y = cy + r * sin(theta).toFloat()
            if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        if (clamped >= 0.995f) {
            path.close()
        }

        val gapDeg = 7f
        val remainingSweep = 360f - sweep - gapDeg * 2f
        if (clamped < 0.995f && remainingSweep > 4f) {
            canvas.drawArc(trackRect, -90f + sweep + gapDeg, remainingSweep, false, trackPaint)
        }

        canvas.drawPath(path, activePaint)
        return bitmap
    }

    fun renderCapsuleProgressBitmap(
        widthPx: Int,
        heightPx: Int,
        progress: Float,
        fillColor: Int,
        trackColor: Int,
        cornerRadiusPx: Float
    ): Bitmap {
        val w = widthPx.coerceAtLeast(120)
        val h = heightPx.coerceAtLeast(48)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val radius = cornerRadiusPx.coerceIn(8f, h / 2f)
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = trackColor
            style = Paint.Style.FILL
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColor
            style = Paint.Style.FILL
        }

        val fullRect = RectF(0f, 0f, w.toFloat(), h.toFloat())
        canvas.drawRoundRect(fullRect, radius, radius, trackPaint)

        val clamped = progress.coerceIn(0f, 1f)
        if (clamped > 0.01f) {
            val fillW = (w * clamped).coerceAtLeast(radius * 2f).coerceAtMost(w.toFloat())
            val clipPath = Path().apply { addRoundRect(fullRect, radius, radius, Path.Direction.CW) }
            canvas.save()
            canvas.clipPath(clipPath)
            canvas.drawRoundRect(RectF(0f, 0f, fillW, h.toFloat()), radius, radius, fillPaint)
            canvas.restore()
        }
        return bitmap
    }

    fun renderCompanionDrawableBitmap(
        context: Context,
        @DrawableRes drawableResId: Int,
        sizePx: Int,
        contentScale: Float = 1.42f
    ): Bitmap {
        val size = sizePx.coerceAtLeast(144)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val drawable = ContextCompat.getDrawable(context, drawableResId) ?: return bitmap
        val canvas = Canvas(bitmap)
        val cx = size / 2f
        val cy = size / 2f
        canvas.save()
        canvas.scale(contentScale, contentScale, cx, cy)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(canvas)
        canvas.restore()
        return bitmap
    }

    fun renderCompanionIllustrationBitmap(
        sizePx: Int,
        species: String,
        bodyColor: Int,
        accentColor: Int,
        detailColor: Int
    ): Bitmap {
        val size = sizePx.coerceAtLeast(96)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val cx = size / 2f
        val cy = size / 2f
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bodyColor
            style = Paint.Style.FILL
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.FILL
        }
        val detailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = detailColor
            style = Paint.Style.FILL
        }

        when (species.trim().lowercase(Locale.ROOT)) {
            "fox" -> {
                // Pointed fox ears
                val leftEar = Path().apply {
                    moveTo(cx - size * 0.28f, cy - size * 0.04f)
                    lineTo(cx - size * 0.26f, cy - size * 0.36f)
                    lineTo(cx - size * 0.06f, cy - size * 0.16f)
                    close()
                }
                val rightEar = Path().apply {
                    moveTo(cx + size * 0.28f, cy - size * 0.04f)
                    lineTo(cx + size * 0.26f, cy - size * 0.36f)
                    lineTo(cx + size * 0.06f, cy - size * 0.16f)
                    close()
                }
                canvas.drawPath(leftEar, bodyPaint)
                canvas.drawPath(rightEar, bodyPaint)
                // Head
                canvas.drawOval(RectF(cx - size * 0.32f, cy - size * 0.20f, cx + size * 0.32f, cy + size * 0.28f), bodyPaint)
                // Cream muzzle / cheeks
                canvas.drawOval(RectF(cx - size * 0.26f, cy + size * 0.02f, cx + size * 0.26f, cy + size * 0.27f), accentPaint)
                // Eyes + nose
                canvas.drawCircle(cx - size * 0.11f, cy - size * 0.01f, size * 0.038f, detailPaint)
                canvas.drawCircle(cx + size * 0.11f, cy - size * 0.01f, size * 0.038f, detailPaint)
                canvas.drawCircle(cx, cy + size * 0.09f, size * 0.032f, detailPaint)
            }
            "penguin" -> {
                // Head & body
                canvas.drawOval(RectF(cx - size * 0.30f, cy - size * 0.30f, cx + size * 0.30f, cy + size * 0.34f), bodyPaint)
                // Belly patch
                canvas.drawOval(RectF(cx - size * 0.18f, cy - size * 0.04f, cx + size * 0.18f, cy + size * 0.28f), accentPaint)
                // Eyes
                canvas.drawCircle(cx - size * 0.10f, cy - size * 0.10f, size * 0.038f, detailPaint)
                canvas.drawCircle(cx + size * 0.10f, cy - size * 0.10f, size * 0.038f, detailPaint)
                // Beak
                val beak = Path().apply {
                    moveTo(cx - size * 0.06f, cy - size * 0.02f)
                    lineTo(cx + size * 0.06f, cy - size * 0.02f)
                    lineTo(cx, cy + size * 0.05f)
                    close()
                }
                canvas.drawPath(beak, detailPaint)
            }
            "cat" -> {
                // Pointed ears
                val leftEar = Path().apply {
                    moveTo(cx - size * 0.28f, cy - size * 0.05f)
                    lineTo(cx - size * 0.26f, cy - size * 0.36f)
                    lineTo(cx - size * 0.06f, cy - size * 0.18f)
                    close()
                }
                val rightEar = Path().apply {
                    moveTo(cx + size * 0.28f, cy - size * 0.05f)
                    lineTo(cx + size * 0.26f, cy - size * 0.36f)
                    lineTo(cx + size * 0.06f, cy - size * 0.18f)
                    close()
                }
                canvas.drawPath(leftEar, accentPaint)
                canvas.drawPath(rightEar, accentPaint)
                // Face
                canvas.drawOval(RectF(cx - size * 0.30f, cy - size * 0.22f, cx + size * 0.30f, cy + size * 0.30f), bodyPaint)
                // Eyes + nose
                canvas.drawCircle(cx - size * 0.11f, cy + size * 0.01f, size * 0.038f, detailPaint)
                canvas.drawCircle(cx + size * 0.11f, cy + size * 0.01f, size * 0.038f, detailPaint)
                canvas.drawCircle(cx, cy + size * 0.09f, size * 0.028f, detailPaint)
            }
            else -> {
                // Rabbit (default)
                canvas.drawOval(RectF(cx - size * 0.20f, cy - size * 0.40f, cx - size * 0.04f, cy - size * 0.04f), bodyPaint)
                canvas.drawOval(RectF(cx + size * 0.04f, cy - size * 0.40f, cx + size * 0.20f, cy - size * 0.04f), bodyPaint)
                canvas.drawOval(RectF(cx - size * 0.15f, cy - size * 0.34f, cx - size * 0.08f, cy - size * 0.10f), accentPaint)
                canvas.drawOval(RectF(cx + size * 0.08f, cy - size * 0.34f, cx + size * 0.15f, cy - size * 0.10f), accentPaint)
                canvas.drawOval(RectF(cx - size * 0.29f, cy - size * 0.14f, cx + size * 0.29f, cy + size * 0.34f), bodyPaint)
                canvas.drawCircle(cx - size * 0.10f, cy + size * 0.06f, size * 0.038f, detailPaint)
                canvas.drawCircle(cx + size * 0.10f, cy + size * 0.06f, size * 0.038f, detailPaint)
                canvas.drawCircle(cx, cy + size * 0.14f, size * 0.028f, accentPaint)
            }
        }
        return bitmap
    }

    /**
     * Renders a single-line metric using Android Paint with OpenType tabular numerals (`tnum`)
     * so Glance RemoteViews display non-jumping aligned digits.
     */
    fun renderTabularGpaTextBitmap(
        text: String,
        textColor: Int,
        textSizePx: Float
    ): Bitmap {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = textSizePx
            typeface = android.graphics.Typeface.create(
                android.graphics.Typeface.DEFAULT,
                android.graphics.Typeface.BOLD
            )
            fontFeatureSettings = "tnum"
        }
        val textWidth = paint.measureText(text).coerceAtLeast(1f)
        val fm = paint.fontMetrics
        val textHeight = (fm.descent - fm.ascent).coerceAtLeast(1f)
        val padX = (textSizePx * 0.04f).coerceAtLeast(2f)
        val width = (textWidth + padX * 2f).toInt().coerceAtLeast(1)
        val height = textHeight.toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawText(text, padX, -fm.ascent, paint)
        return bitmap
    }

    /**
     * Renders a clean horizontal GPA progress track (0..10 scale) with an optional target milestone tick.
     */
    fun renderGpaTargetBarBitmap(
        widthPx: Int,
        heightPx: Int,
        progress: Float,
        targetFraction: Float?,
        activeColor: Int,
        trackColor: Int,
        markerColor: Int
    ): Bitmap {
        val w = widthPx.coerceAtLeast(80)
        val h = heightPx.coerceAtLeast(12)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val barH = (h * 0.56f).coerceAtLeast(6f)
        val top = (h - barH) / 2f
        val radius = barH / 2f

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = trackColor
            style = Paint.Style.FILL
        }
        val activePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = activeColor
            style = Paint.Style.FILL
        }

        val trackRect = RectF(0f, top, w.toFloat(), top + barH)
        canvas.drawRoundRect(trackRect, radius, radius, trackPaint)

        val safeProgress = progress.coerceIn(0f, 1f)
        if (safeProgress > 0f) {
            val fillW = (w * safeProgress).coerceAtLeast(barH)
            val fillRect = RectF(0f, top, fillW.coerceAtMost(w.toFloat()), top + barH)
            canvas.drawRoundRect(fillRect, radius, radius, activePaint)
        }

        if (targetFraction != null) {
            val safeTarget = targetFraction.coerceIn(0f, 1f)
            val markerW = (barH * 0.34f).coerceAtLeast(3f)
            val cx = (w * safeTarget).coerceIn(markerW, w - markerW)
            val markerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = markerColor
                style = Paint.Style.FILL
            }
            val markerRect = RectF(cx - markerW / 2f, 0f, cx + markerW / 2f, h.toFloat())
            canvas.drawRoundRect(markerRect, markerW / 2f, markerW / 2f, markerPaint)
        }

        return bitmap
    }
}
