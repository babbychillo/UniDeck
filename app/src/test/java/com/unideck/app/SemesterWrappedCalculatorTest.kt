package com.unideck.app

import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.domain.SemesterWrappedCalculator
import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SemesterWrappedCalculatorTest {

    private val semester = SemesterEntity(id = 1L, name = "Sem 5", isCurrent = true)
    private val otherSemester = SemesterEntity(id = 2L, name = "Sem 4", isCurrent = false)

    @Test
    fun emptySemester_returnsCleanFallbacks() {
        val summary = SemesterWrappedCalculator.compute(
            semester = semester,
            allCourses = emptyList(),
            allLogs = emptyList(),
            thresholdPercent = 75,
            locale = Locale.US
        )

        assertFalse(summary.hasLogs)
        assertNull(summary.overallPercentage)
        assertEquals("--", summary.overallPercentageLabel)
        assertEquals(0, summary.bestStreak)
        assertNull(summary.mostMissedWeekday)
        assertEquals("None yet", summary.mostMissedWeekdayLabel)
        assertNull(summary.bestCourse)
        assertEquals("--", summary.bestCourseLabel)
        assertEquals(0, summary.attendedClasses)
        assertEquals(0, summary.totalCountedClasses)
        assertEquals("0 / 0 classes", summary.totalSummaryLabel)
    }

    @Test
    fun compute_calculatesAttendanceMetricsCorrectly_andIsolatesSemester() {
        val math = CourseEntity(id = 10L, semesterId = 1L, code = "MA301", name = "Linear Algebra", shortName = "LA")
        val dbms = CourseEntity(id = 11L, semesterId = 1L, code = "CS302", name = "Database Management Systems")
        val oldCourse = CourseEntity(id = 99L, semesterId = 2L, code = "CS101", name = "Intro CS")

        // Known dates: 2026-09-07 is Monday, 2026-09-08 is Tuesday, 2026-09-14 is Monday
        val mon1 = LocalDate.of(2026, 9, 7).toEpochDay()
        val tue1 = LocalDate.of(2026, 9, 8).toEpochDay()
        val wed1 = LocalDate.of(2026, 9, 9).toEpochDay()
        val mon2 = LocalDate.of(2026, 9, 14).toEpochDay()

        val logs = listOf(
            // Streak of 3 (cancelled in between must not break streak)
            AttendanceLogEntity(id = 1, courseId = 10L, dateEpochDay = mon1, status = AttendanceStatus.PRESENT),
            AttendanceLogEntity(id = 2, courseId = 10L, dateEpochDay = mon1, status = AttendanceStatus.CANCELLED),
            AttendanceLogEntity(id = 3, courseId = 11L, dateEpochDay = tue1, status = AttendanceStatus.PRESENT),
            AttendanceLogEntity(id = 4, courseId = 10L, dateEpochDay = wed1, status = "DUTY_LEAVE"), // legacy -> PRESENT
            // Two absences on Monday (most missed weekday = Monday)
            AttendanceLogEntity(id = 5, courseId = 11L, dateEpochDay = mon1, status = AttendanceStatus.ABSENT),
            AttendanceLogEntity(id = 6, courseId = 11L, dateEpochDay = mon2, status = AttendanceStatus.ABSENT),
            // One extra present for LA after absences -> LA is 3/3 (100.0%)
            AttendanceLogEntity(id = 7, courseId = 10L, dateEpochDay = mon2, status = AttendanceStatus.PRESENT),
            // Unrelated semester log must be ignored
            AttendanceLogEntity(id = 8, courseId = 99L, dateEpochDay = tue1, status = AttendanceStatus.ABSENT)
        )

        val summary = SemesterWrappedCalculator.compute(
            semester = semester,
            allCourses = listOf(math, dbms, oldCourse),
            allLogs = logs,
            thresholdPercent = 75,
            locale = Locale.US
        )

        assertTrue(summary.hasLogs)
        assertEquals(4, summary.attendedClasses)
        assertEquals(2, summary.absentClasses)
        assertEquals(1, summary.cancelledClasses)
        assertEquals(6, summary.totalCountedClasses)
        assertEquals("66.7%", summary.overallPercentageLabel)
        assertEquals("Monday", summary.mostMissedWeekday)
        assertEquals(2, summary.mostMissedWeekdayAbsences)
        assertEquals("LA", summary.bestCourse?.displayName)
        assertEquals("100.0%", summary.bestCourse?.percentageLabel)
        assertNotNull(summary.bestCourse)
        // Sorted chronologically:
        // mon1: P (1), C (skip), A (0)  -- note id=1 P, id=5 A (both customStartTime null, sorted by id)
        // tue1: P (1)
        // wed1: DUTY_LEAVE->P (2)
        // mon2: A (0), P (1)
        assertEquals(2, summary.bestStreak)
    }

    @Test
    fun noAbsences_returnsNoneYetWeekday() {
        val course = CourseEntity(id = 10L, semesterId = 1L, code = "CS301", name = "Operating Systems")
        val day = LocalDate.of(2026, 9, 10).toEpochDay()
        val logs = listOf(
            AttendanceLogEntity(id = 1, courseId = 10L, dateEpochDay = day, status = AttendanceStatus.PRESENT, customStartTime = 540),
            AttendanceLogEntity(id = 2, courseId = 10L, dateEpochDay = day, status = AttendanceStatus.PRESENT, customStartTime = 600),
            AttendanceLogEntity(id = 3, courseId = 10L, dateEpochDay = day, status = AttendanceStatus.PRESENT, customStartTime = 660)
        )

        val summary = SemesterWrappedCalculator.compute(
            semester = semester,
            allCourses = listOf(course),
            allLogs = logs,
            locale = Locale.US
        )

        assertEquals("100.0%", summary.overallPercentageLabel)
        assertEquals(3, summary.bestStreak)
        assertNull(summary.mostMissedWeekday)
        assertEquals("None yet", summary.mostMissedWeekdayLabel)
        assertEquals("OS", summary.bestCourse?.displayName)
    }

    @Test
    fun initialOffsets_areFoldedIntoOverallAndBestCourse() {
        val course = CourseEntity(
            id = 10L,
            semesterId = 1L,
            code = "EE201",
            name = "",
            initialAttended = 8,
            initialTotal = 10
        )

        val summary = SemesterWrappedCalculator.compute(
            semester = semester,
            allCourses = listOf(course),
            allLogs = emptyList(),
            locale = Locale.US
        )

        assertTrue(summary.hasLogs)
        assertEquals(8, summary.attendedClasses)
        assertEquals(10, summary.totalCountedClasses)
        assertEquals("80.0%", summary.overallPercentageLabel)
        assertEquals("EE201", summary.bestCourse?.displayName)
        assertEquals("80.0%", summary.bestCourse?.percentageLabel)
        assertNull(summary.mostMissedWeekday)
    }
}
