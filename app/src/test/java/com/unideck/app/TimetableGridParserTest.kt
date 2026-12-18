package com.unideck.app

import android.graphics.RectF
import com.unideck.app.data.local.ComponentType
import com.unideck.app.domain.timetableimport.ExtractedDocument
import com.unideck.app.domain.timetableimport.ImportSourceType
import com.unideck.app.domain.timetableimport.TextToken
import com.unideck.app.domain.timetableimport.TimetableGridParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TimetableGridParserTest {

    @Test
    fun `parses time ranges with mixed separators and OCR quirks`() {
        assertEquals(8 * 60 to 8 * 60 + 50, TimetableGridParser.parseTimeRange("08:00-08.50"))
        assertEquals(9 * 60 to 9 * 60 + 50, TimetableGridParser.parseTimeRange("9.00 - 9:50"))
        assertEquals(8 * 60 to 8 * 60 + 50, TimetableGridParser.parseTimeRange("O8:00–O8:50"))
        assertEquals(13 * 60 to 13 * 60 + 50, TimetableGridParser.parseTimeRange("1:00 - 1:50"))
    }

    @Test
    fun `extracts grid slots, ignores lunch, heals OCR code, and anchors to legend`() {
        val tokens = listOf(
            // Global room in header
            TextToken("Room No. FR1", RectF(50f, 10f, 200f, 30f)),
            // Time column headers
            TextToken("08:00-08.50", RectF(120f, 50f, 220f, 70f)),
            TextToken("09:00-09:50", RectF(240f, 50f, 340f, 70f)),
            TextToken("LUNCH-BREAK", RectF(360f, 50f, 460f, 70f)),
            TextToken("1:00 - 1:50", RectF(480f, 50f, 580f, 70f)),

            // Day rows
            TextToken("Mon", RectF(20f, 100f, 80f, 120f)),
            TextToken("Tue", RectF(20f, 150f, 80f, 170f)),

            // Monday cells
            TextToken("CS2O1", RectF(125f, 95f, 210f, 110f)),
            TextToken("IIBA", RectF(125f, 112f, 210f, 126f)),
            TextToken("MA102", RectF(245f, 100f, 330f, 120f)),
            TextToken("LUNCH", RectF(365f, 100f, 450f, 120f)),
            TextToken("CS201 Lab", RectF(485f, 100f, 575f, 120f)),

            // Tuesday cell with 1-char fuzzy typo CS202 -> CS201? No, let's test CS209 -> CS201 or MA103 -> MA102
            TextToken("MA103", RectF(245f, 150f, 330f, 170f)),

            // Bottom legend
            TextToken("CS201 Introduction to Business Analytics 4.0 Dr. Sharma", RectF(30f, 260f, 500f, 280f)),
            TextToken("MA102 Linear Algebra 0", RectF(30f, 290f, 400f, 310f))
        )

        val result = TimetableGridParser.parse(
            ExtractedDocument(
                tokens = tokens,
                sourceType = ImportSourceType.IMAGE_OCR,
                pageCount = 1
            )
        )

        assertEquals("FR1", result.globalRoom)
        assertEquals(2, result.courses.size)

        val csCourse = result.courses.firstOrNull { it.code == "CS201" }
        assertNotNull(csCourse)
        assertEquals("Introduction to Business Analytics", csCourse?.name)
        assertEquals("Dr. Sharma", csCourse?.professorName)

        val maCourse = result.courses.firstOrNull { it.code == "MA102" }
        assertNotNull(maCourse)
        assertEquals(0.0, maCourse?.credits ?: -1.0, 0.01)
        assertTrue(maCourse?.needsReview == true) // 0-credit course flagged

        // Lunch ignored, 4 valid slots remain
        assertEquals(4, result.slots.size)
        assertTrue(result.slots.any { it.courseCode == "CS201" && it.componentType == ComponentType.LAB })
        assertTrue(result.slots.any { it.dayOfWeek == 2 && it.courseCode == "MA102" && it.needsReview })
    }
}
