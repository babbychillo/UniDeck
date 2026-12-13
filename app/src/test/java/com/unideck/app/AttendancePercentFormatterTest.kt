package com.unideck.app

import com.unideck.app.domain.AttendancePercentFormatter
import org.junit.Assert.assertEquals
import org.junit.Test

class AttendancePercentFormatterTest {

    @Test
    fun roundHalfUpInt_matchesRequiredExactRatios() {
        assertEquals(89, AttendancePercentFormatter.roundHalfUpInt(275, 309))
        assertEquals(95, AttendancePercentFormatter.roundHalfUpInt(125, 132))
        assertEquals(89, AttendancePercentFormatter.roundHalfUpInt(307, 344))
        assertEquals(90, AttendancePercentFormatter.roundHalfUpInt(47, 52))
        assertEquals(94, AttendancePercentFormatter.roundHalfUpInt(16, 17))
    }

    @Test
    fun formatters_applyExplicitDecimalRules() {
        assertEquals("89%", AttendancePercentFormatter.formatRingPercent(275.0 * 100.0 / 309.0))
        assertEquals("89.00%", AttendancePercentFormatter.formatOverallPercent(275.0 * 100.0 / 309.0))
        assertEquals("94.7%", AttendancePercentFormatter.formatCoursePercent(125.0 * 100.0 / 132.0))
        assertEquals("--", AttendancePercentFormatter.formatRingPercent(0.0, hasData = false))
    }
}
