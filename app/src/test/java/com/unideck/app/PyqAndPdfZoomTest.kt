package com.unideck.app

import com.unideck.app.domain.PdfZoomMath
import com.unideck.app.domain.PdfZoomTransform
import com.unideck.app.domain.PyqEditValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PyqAndPdfZoomTest {

    // --- PYQ Edit Validation ---

    @Test
    fun pyqValidator_trimsWhitespaceAndAcceptsValidInput() {
        val result = PyqEditValidator.validate("  End-Sem 2026  ", " 2026 ")
        assertTrue(result.isValid)
        assertEquals("End-Sem 2026", result.sanitizedLabel)
        assertEquals("2026", result.sanitizedYearTag)
        assertNull(result.labelError)
        assertNull(result.yearError)
    }

    @Test
    fun pyqValidator_rejectsBlankTitle() {
        val result = PyqEditValidator.validate("   ", "2026")
        assertFalse(result.isValid)
        assertNotNull(result.labelError)
        assertNull(result.yearError)
    }

    @Test
    fun pyqValidator_acceptsBlankOptionalYearAndBoundaryYears() {
        assertTrue(PyqEditValidator.validate("Quiz I", "").isValid)
        assertTrue(PyqEditValidator.validate("Quiz I", "1990").isValid)
        assertTrue(PyqEditValidator.validate("Quiz I", "2100").isValid)
    }

    @Test
    fun pyqValidator_rejectsInvalidYear() {
        assertFalse(PyqEditValidator.validate("Mid-Sem", "1899").isValid)
        assertFalse(PyqEditValidator.validate("Mid-Sem", "2101").isValid)
        assertFalse(PyqEditValidator.validate("Mid-Sem", "24").isValid)
        assertFalse(PyqEditValidator.validate("Mid-Sem", "abcd").isValid)
    }

    @Test
    fun pyqValidator_detectsChangesAfterTrimming() {
        assertFalse(
            PyqEditValidator.hasChanges(
                originalLabel = "End-Sem 2026",
                originalYearTag = "2026",
                sanitizedLabel = "End-Sem 2026",
                sanitizedYearTag = "2026"
            )
        )
        assertTrue(
            PyqEditValidator.hasChanges(
                originalLabel = "End-Sem 2025",
                originalYearTag = "2025",
                sanitizedLabel = "End-Sem 2026",
                sanitizedYearTag = "2025"
            )
        )
    }

    // --- PDF Double-Tap Zoom Math ---

    @Test
    fun doubleTap_fromFit_zoomsTo2_5xAtCenterWithZeroOffset() {
        val target = PdfZoomMath.computeDoubleTapTarget(
            currentScale = 1f,
            tapX = 500f,
            tapY = 400f,
            containerWidth = 1000f,
            containerHeight = 800f
        )
        assertEquals(2.5f, target.scale, 0.0001f)
        assertEquals(0f, target.offsetX, 0.0001f)
        assertEquals(0f, target.offsetY, 0.0001f)
    }

    @Test
    fun doubleTap_whenZoomedIn_resetsTo1fAndZeroOffset() {
        val target = PdfZoomMath.computeDoubleTapTarget(
            currentScale = 1.06f,
            tapX = 200f,
            tapY = 150f,
            containerWidth = 1000f,
            containerHeight = 800f
        )
        assertEquals(1f, target.scale, 0.0001f)
        assertEquals(0f, target.offsetX, 0.0001f)
        assertEquals(0f, target.offsetY, 0.0001f)
    }

    @Test
    fun doubleTap_nearCorner_zoomsTowardFocalPointAndClampsWithinBounds() {
        val width = 1000f
        val height = 800f
        val target = PdfZoomMath.computeDoubleTapTarget(
            currentScale = 1f,
            tapX = 950f, // far right
            tapY = 50f,  // far top
            containerWidth = width,
            containerHeight = height
        )
        // maxX = (1000 * 2.5 - 1000) / 2 = 750
        // maxY = (800 * 2.5 - 800) / 2 = 600
        // rawX = -(950 - 500) * 1.5 = -675 (within bounds)
        // rawY = -(50 - 400) * 1.5 = +525 (within bounds)
        assertEquals(2.5f, target.scale, 0.0001f)
        assertEquals(-675f, target.offsetX, 0.001f)
        assertEquals(525f, target.offsetY, 0.001f)

        // Exact corner gets clamped tightly to edge bounds
        val corner = PdfZoomMath.computeDoubleTapTarget(
            currentScale = 1f,
            tapX = 0f,
            tapY = 0f,
            containerWidth = width,
            containerHeight = height
        )
        assertEquals(750f, corner.offsetX, 0.001f)
        assertEquals(600f, corner.offsetY, 0.001f)
    }

    @Test
    fun clampAndApplyTransform_preventOverScrollingAndRespectBounds() {
        val current = PdfZoomTransform(scale = 2f, offsetX = 0f, offsetY = 0f)
        // Container 1000x800 at 2x -> maxX = 500, maxY = 400
        val panned = PdfZoomMath.applyTransform(
            current = current,
            zoomChange = 1f,
            panX = 999f,
            panY = -999f,
            containerWidth = 1000f,
            containerHeight = 800f
        )
        assertEquals(2f, panned.scale, 0.0001f)
        assertEquals(500f, panned.offsetX, 0.0001f)
        assertEquals(-400f, panned.offsetY, 0.0001f)

        // Zooming below 1f resets cleanly to fit
        val reset = PdfZoomMath.applyTransform(
            current = panned,
            zoomChange = 0.2f,
            panX = 50f,
            panY = 50f,
            containerWidth = 1000f,
            containerHeight = 800f
        )
        assertEquals(1f, reset.scale, 0.0001f)
        assertEquals(0f, reset.offsetX, 0.0001f)
        assertEquals(0f, reset.offsetY, 0.0001f)
    }

    @Test
    fun doubleTap_fromZoomedScales_resetsTo1fAndZeroOffset() {
        for (scale in listOf(2.5f, 1.8f, 3.6f)) {
            val target = PdfZoomMath.computeDoubleTapTarget(
                currentScale = scale,
                tapX = 300f,
                tapY = 250f,
                containerWidth = 1000f,
                containerHeight = 800f
            )
            assertEquals(1f, target.scale, 0.0001f)
            assertEquals(0f, target.offsetX, 0.0001f)
            assertEquals(0f, target.offsetY, 0.0001f)
        }
    }

    @Test
    fun pinchScale_clampsBetweenMinAndMax_andNearFitSettleThreshold() {
        val base = PdfZoomTransform(scale = 1f, offsetX = 0f, offsetY = 0f)
        val tooSmall = PdfZoomMath.applyTransform(
            current = base,
            zoomChange = 0.5f,
            panX = 10f,
            panY = 10f,
            containerWidth = 1000f,
            containerHeight = 800f
        )
        assertEquals(1f, tooSmall.scale, 0.0001f)
        assertEquals(0f, tooSmall.offsetX, 0.0001f)
        assertEquals(0f, tooSmall.offsetY, 0.0001f)

        val tooLarge = PdfZoomMath.applyTransform(
            current = base,
            zoomChange = 5f,
            panX = 0f,
            panY = 0f,
            containerWidth = 1000f,
            containerHeight = 800f
        )
        assertEquals(4f, tooLarge.scale, 0.0001f)

        assertTrue(PdfZoomMath.shouldSettleToFit(1.00f))
        assertTrue(PdfZoomMath.shouldSettleToFit(1.07f))
        assertFalse(PdfZoomMath.shouldSettleToFit(1.08f))
        assertFalse(PdfZoomMath.shouldSettleToFit(2.5f))
    }
}
