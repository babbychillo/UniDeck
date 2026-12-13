package com.unideck.app

import com.unideck.app.widget.core.WidgetNextClassInfo
import com.unideck.app.widget.core.formatDoneNextClassText
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetNextClassFormatterTest {

    @Test
    fun formatsMultiDayNextClassAfterDone() {
        val next = WidgetNextClassInfo(
            courseId = 1L,
            code = "HRM",
            name = "Human Resource Management",
            dateEpochDay = 20000L,
            startMinutes = 9 * 60,
            startLabel = "09:00",
            dayShortLabel = "Mon",
            daysAhead = 2
        )
        assertEquals("Done - next: Mon 09:00 HRM (in 2d)", formatDoneNextClassText(next))
    }

    @Test
    fun formatsTomorrowNextClassAfterDone() {
        val next = WidgetNextClassInfo(
            courseId = 2L,
            code = "SDM",
            name = "Software Design",
            dateEpochDay = 20001L,
            startMinutes = 10 * 60,
            startLabel = "10:00",
            dayShortLabel = "Tue",
            daysAhead = 1
        )
        assertEquals("Done - next: Tomorrow 10:00 SDM", formatDoneNextClassText(next))
    }

    @Test
    fun fallsBackToShortNameWhenCodeIsBlank() {
        val next = WidgetNextClassInfo(
            courseId = 3L,
            code = "",
            name = "Human Resource Management",
            dateEpochDay = 20002L,
            startMinutes = 9 * 60,
            startLabel = "09:00",
            dayShortLabel = "Mon",
            daysAhead = 2
        )
        assertEquals("Done - next: Mon 09:00 HRM (in 2d)", formatDoneNextClassText(next))
    }

    @Test
    fun returnsStaticFallbackWhenNoUpcomingClass() {
        assertEquals("Done for today", formatDoneNextClassText(null))
    }
}
