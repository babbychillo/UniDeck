package com.unideck.app

import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.ui.screens.resolveHeatmapAnchorDate
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

class HeatmapAnchorDateTest {

    @Test
    fun `completed semester anchors to latest recorded attendance date`() {
        val today = LocalDate.of(2026, 12, 17)
        val latestLog = LocalDate.of(2026, 4, 22)
        val semEnd = LocalDate.of(2026, 5, 10)
        val logs = listOf(
            AttendanceLogEntity(id = 1L, courseId = 1L, dateEpochDay = LocalDate.of(2026, 2, 10).toEpochDay(), status = AttendanceStatus.PRESENT),
            AttendanceLogEntity(id = 2L, courseId = 1L, dateEpochDay = latestLog.toEpochDay(), status = AttendanceStatus.ABSENT)
        )

        val anchor = resolveHeatmapAnchorDate(
            logs = logs,
            today = today,
            isSemesterCompleted = true,
            semesterEndEpochDay = semEnd.toEpochDay()
        )
        assertEquals(latestLog, anchor)

        val startMonday = anchor.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(11)
        val gridEndSunday = startMonday.plusWeeks(11).plusDays(6)
        assertEquals(DayOfWeek.MONDAY, startMonday.dayOfWeek)
        assertEquals(DayOfWeek.SUNDAY, gridEndSunday.dayOfWeek)
    }

    @Test
    fun `completed semester with no logs falls back to semester end date`() {
        val today = LocalDate.of(2026, 12, 17)
        val semEnd = LocalDate.of(2026, 5, 10)

        val anchor = resolveHeatmapAnchorDate(
            logs = emptyList(),
            today = today,
            isSemesterCompleted = true,
            semesterEndEpochDay = semEnd.toEpochDay()
        )
        assertEquals(semEnd, anchor)
    }

    @Test
    fun `uncompleted semester with only historical logs anchors to latest log`() {
        val today = LocalDate.of(2026, 12, 17)
        val latestLog = LocalDate.of(2026, 5, 2)
        val logs = listOf(
            AttendanceLogEntity(id = 1L, courseId = 1L, dateEpochDay = latestLog.toEpochDay(), status = AttendanceStatus.PRESENT)
        )

        val anchor = resolveHeatmapAnchorDate(
            logs = logs,
            today = today,
            isSemesterCompleted = false,
            semesterEndEpochDay = null
        )
        assertEquals(latestLog, anchor)
    }

    @Test
    fun `active ongoing semester anchors to today or capped semester end date`() {
        val today = LocalDate.of(2026, 12, 17)
        val recentLog = LocalDate.of(2026, 12, 15)
        val logs = listOf(
            AttendanceLogEntity(id = 1L, courseId = 1L, dateEpochDay = recentLog.toEpochDay(), status = AttendanceStatus.PRESENT)
        )

        val ongoingAnchor = resolveHeatmapAnchorDate(
            logs = logs,
            today = today,
            isSemesterCompleted = false,
            semesterEndEpochDay = LocalDate.of(2027, 1, 20).toEpochDay()
        )
        assertEquals(today, ongoingAnchor)

        val passedEnd = LocalDate.of(2026, 12, 10)
        val cappedAnchor = resolveHeatmapAnchorDate(
            logs = logs,
            today = today,
            isSemesterCompleted = false,
            semesterEndEpochDay = passedEnd.toEpochDay()
        )
        assertEquals(passedEnd, cappedAnchor)
    }
}
