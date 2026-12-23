package com.unideck.app.domain

data class PdfZoomTransform(
    val scale: Float,
    val offsetX: Float,
    val offsetY: Float
)

object PdfZoomMath {
    const val MIN_SCALE = 1f
    const val DOUBLE_TAP_SCALE = 2.5f
    const val MAX_SCALE = 4f
    const val ZOOM_RESET_THRESHOLD = 1.05f
    const val NEAR_FIT_SETTLE_THRESHOLD = 1.08f

    fun shouldSettleToFit(scale: Float): Boolean = scale < NEAR_FIT_SETTLE_THRESHOLD

    fun clampOffset(
        offsetX: Float,
        offsetY: Float,
        scale: Float,
        containerWidth: Float,
        containerHeight: Float
    ): Pair<Float, Float> {
        if (scale <= MIN_SCALE || containerWidth <= 0f || containerHeight <= 0f) {
            return 0f to 0f
        }
        val maxX = ((containerWidth * scale) - containerWidth).coerceAtLeast(0f) / 2f
        val maxY = ((containerHeight * scale) - containerHeight).coerceAtLeast(0f) / 2f
        val clampedX = offsetX.coerceIn(-maxX, maxX)
        val clampedY = offsetY.coerceIn(-maxY, maxY)
        return clampedX to clampedY
    }

    fun computeDoubleTapTarget(
        currentScale: Float,
        tapX: Float,
        tapY: Float,
        containerWidth: Float,
        containerHeight: Float,
        minScale: Float = MIN_SCALE,
        doubleTapScale: Float = DOUBLE_TAP_SCALE,
        maxScale: Float = MAX_SCALE
    ): PdfZoomTransform {
        if (currentScale > ZOOM_RESET_THRESHOLD) {
            return PdfZoomTransform(
                scale = minScale,
                offsetX = 0f,
                offsetY = 0f
            )
        }
        val targetScale = doubleTapScale.coerceIn(minScale, maxScale)
        if (containerWidth <= 0f || containerHeight <= 0f) {
            return PdfZoomTransform(
                scale = targetScale,
                offsetX = 0f,
                offsetY = 0f
            )
        }
        val centerX = containerWidth / 2f
        val centerY = containerHeight / 2f
        val focalDx = tapX - centerX
        val focalDy = tapY - centerY
        val rawOffsetX = -focalDx * (targetScale - 1f)
        val rawOffsetY = -focalDy * (targetScale - 1f)
        val (clampedX, clampedY) = clampOffset(
            offsetX = rawOffsetX,
            offsetY = rawOffsetY,
            scale = targetScale,
            containerWidth = containerWidth,
            containerHeight = containerHeight
        )
        return PdfZoomTransform(
            scale = targetScale,
            offsetX = clampedX,
            offsetY = clampedY
        )
    }

    fun applyTransform(
        current: PdfZoomTransform,
        zoomChange: Float,
        panX: Float,
        panY: Float,
        containerWidth: Float,
        containerHeight: Float,
        minScale: Float = MIN_SCALE,
        maxScale: Float = MAX_SCALE
    ): PdfZoomTransform {
        val nextScale = (current.scale * zoomChange).coerceIn(minScale, maxScale)
        if (nextScale <= minScale) {
            return PdfZoomTransform(scale = minScale, offsetX = 0f, offsetY = 0f)
        }
        val (clampedX, clampedY) = clampOffset(
            offsetX = current.offsetX + panX,
            offsetY = current.offsetY + panY,
            scale = nextScale,
            containerWidth = containerWidth,
            containerHeight = containerHeight
        )
        return PdfZoomTransform(
            scale = nextScale,
            offsetX = clampedX,
            offsetY = clampedY
        )
    }
}
