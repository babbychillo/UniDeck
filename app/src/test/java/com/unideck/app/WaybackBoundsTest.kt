package com.unideck.app

import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.ui.UniDeckViewModel
import org.junit.Assert.assertEquals
import org.junit.Test

class WaybackBoundsTest {

    @Test
    fun resolveWaybackBounds_prefersExplicitSemesterStartAndEndDates() {
        val semester = SemesterEntity(
            id = 7L,
            name = "Sem 3",
            startDateEpochDay = 20000L,
            endDateEpochDay = 20120L
        )
        val logs = listOf(
            AttendanceLogEntity(
                id = 1L,
                courseId = 10L,
                dateEpochDay = 19950L,
                status = AttendanceStatus.PRESENT
            ),
            AttendanceLogEntity(
                id = 2L,
                courseId = 10L,
                dateEpochDay = 20200L,
                status = AttendanceStatus.ABSENT
            )
        )

        val bounds = UniDeckViewModel.resolveWaybackBounds(semester, logs, todayEpochDay = 20500L)
        assertEquals(20000L to 20120L, bounds)
        assertEquals(20000L, UniDeckViewModel.resolveWaybackStartEpochDay(semester, logs, todayEpochDay = 20500L))
    }

    @Test
    fun clampEpochDayToWaybackBounds_clampsStrictlyInsideSemester() {
        val semester = SemesterEntity(
            id = 7L,
            name = "Sem 3",
            startDateEpochDay = 20000L,
            endDateEpochDay = 20120L
        )

        assertEquals(20000L, UniDeckViewModel.clampEpochDayToWaybackBounds(19999L, semester))
        assertEquals(20060L, UniDeckViewModel.clampEpochDayToWaybackBounds(20060L, semester))
        assertEquals(20120L, UniDeckViewModel.clampEpochDayToWaybackBounds(20150L, semester))
    }

    @Test
    fun resolveWaybackBounds_fallsBackToLogSpanWhenDatesMissing() {
        val semester = SemesterEntity(
            id = 8L,
            name = "Legacy Sem",
            startDateEpochDay = null,
            endDateEpochDay = null
        )
        val logs = listOf(
            AttendanceLogEntity(id = 1L, courseId = 10L, dateEpochDay = 19010L, status = AttendanceStatus.PRESENT),
            AttendanceLogEntity(id = 2L, courseId = 10L, dateEpochDay = 19090L, status = AttendanceStatus.ABSENT)
        )

        val bounds = UniDeckViewModel.resolveWaybackBounds(semester, logs, todayEpochDay = 20500L)
        assertEquals(19010L to 19090L, bounds)
    }

    @Test
    fun resolveWaybackBounds_handlesEmptySemesterWithoutDates() {
        val semester = SemesterEntity(
            id = 9L,
            name = "Empty Sem",
            startDateEpochDay = null,
            endDateEpochDay = null
        )
        val bounds = UniDeckViewModel.resolveWaybackBounds(semester, emptyList(), todayEpochDay = 20500L)
        assertEquals(20500L to 20500L, bounds)
    }
}
