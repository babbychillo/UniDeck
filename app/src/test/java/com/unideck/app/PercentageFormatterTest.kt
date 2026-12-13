package com.unideck.app

import com.unideck.app.domain.PercentageFormatter
import org.junit.Assert.assertEquals
import org.junit.Test

class PercentageFormatterTest {

    @Test
    fun roundToIntUsesHalfUpOnExactRatios() {
        assertEquals(89, PercentageFormatter.roundToInt(275, 309)) // 88.99676% -> 89
        assertEquals(95, PercentageFormatter.roundToInt(125, 132)) // 94.69697% -> 95
        assertEquals(89, PercentageFormatter.roundToInt(307, 344)) // 89.24419% -> 89
        assertEquals(90, PercentageFormatter.roundToInt(47, 52))   // 90.38462% -> 90
        assertEquals(94, PercentageFormatter.roundToInt(16, 17))   // 94.11765% -> 94
    }

    @Test
    fun formatIntMatchesRoundedExactRatio() {
        assertEquals("89%", PercentageFormatter.formatInt(275, 309))
        assertEquals("95%", PercentageFormatter.formatInt(125, 132))
        assertEquals("89%", PercentageFormatter.formatInt(307, 344))
        assertEquals("90%", PercentageFormatter.formatInt(47, 52))
        assertEquals("94%", PercentageFormatter.formatInt(16, 17))
    }

    @Test
    fun doubleOverloadMatchesExactRatios() {
        assertEquals(89, PercentageFormatter.roundToInt((275 * 100.0) / 309))
        assertEquals(95, PercentageFormatter.roundToInt((125 * 100.0) / 132))
        assertEquals(89, PercentageFormatter.roundToInt((307 * 100.0) / 344))
        assertEquals(90, PercentageFormatter.roundToInt((47 * 100.0) / 52))
        assertEquals(94, PercentageFormatter.roundToInt((16 * 100.0) / 17))
    }

    @Test
    fun overallDisplaysUseTwoDecimalsWithHalfUp() {
        assertEquals("89.00%", PercentageFormatter.formatOverall(275, 309))
        assertEquals("94.70%", PercentageFormatter.formatOverall(125, 132))
        assertEquals("89.24%", PercentageFormatter.formatOverall(307, 344))
        assertEquals("90.38%", PercentageFormatter.formatOverall(47, 52))
        assertEquals("94.12%", PercentageFormatter.formatOverall(16, 17))
    }

    @Test
    fun courseDisplaysUseOneDecimalWithHalfUp() {
        assertEquals("89.0%", PercentageFormatter.formatCourse(275, 309))
        assertEquals("94.7%", PercentageFormatter.formatCourse(125, 132))
        assertEquals("89.2%", PercentageFormatter.formatCourse(307, 344))
        assertEquals("90.4%", PercentageFormatter.formatCourse(47, 52))
        assertEquals("94.1%", PercentageFormatter.formatCourse(16, 17))
    }

    @Test
    fun splitCoursePartsNeverTruncatesCarryOver() {
        assertEquals("89" to ".0%", PercentageFormatter.splitCourseParts(275, 309))
        assertEquals("94" to ".7%", PercentageFormatter.splitCourseParts(125, 132))
        assertEquals("89" to ".2%", PercentageFormatter.splitCourseParts(307, 344))
        assertEquals("90" to ".4%", PercentageFormatter.splitCourseParts(47, 52))
        assertEquals("94" to ".1%", PercentageFormatter.splitCourseParts(16, 17))
    }

    @Test
    fun exactHalfBoundariesRoundUp() {
        assertEquals(1, PercentageFormatter.roundToInt(1, 200))   // 0.5% -> 1
        assertEquals(2, PercentageFormatter.roundToInt(3, 200))   // 1.5% -> 2
        assertEquals(75, PercentageFormatter.roundToInt(3, 4))    // 75.0% -> 75
        assertEquals(89, PercentageFormatter.roundToInt(88.5))
        assertEquals(95, PercentageFormatter.roundToInt(94.5f))
        assertEquals(50, PercentageFormatter.roundFractionToInt(0.495f))
    }

    @Test
    fun zeroAndNonFiniteInputsAreSafe() {
        assertEquals(0, PercentageFormatter.roundToInt(0, 0))
        assertEquals("0%", PercentageFormatter.formatInt(0, 0))
        assertEquals("0.00%", PercentageFormatter.formatOverall(0, 0))
        assertEquals("0.0%", PercentageFormatter.formatCourse(0, 0))
        assertEquals(0, PercentageFormatter.roundToInt(Double.NaN))
        assertEquals(0, PercentageFormatter.roundToInt(Double.POSITIVE_INFINITY))
        assertEquals(0, PercentageFormatter.roundToInt(Float.NaN))
        assertEquals("0.00%", PercentageFormatter.formatOverall(Double.NaN))
        assertEquals("0.0%", PercentageFormatter.formatCourse(Double.NEGATIVE_INFINITY))
        assertEquals(0f, PercentageFormatter.progressFraction(0, 0), 0.0001f)
        assertEquals(1f, PercentageFormatter.progressFraction(10, 5), 0.0001f)
        assertEquals(0f, PercentageFormatter.progressFraction(-1, 5), 0.0001f)
    }
}
