package com.unideck.app

import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.ClassScheduleEntity
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.ExamDateEntity
import com.unideck.app.data.local.HolidayEntity
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.domain.SkipTomorrowEvaluator
import com.unideck.app.domain.SkipTomorrowSeverity
import com.unideck.app.domain.SkipTomorrowSuppressReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class SkipTomorrowEvaluatorTest {

    private val semStart = LocalDate.of(2026, 8, 3) // Monday
    private val semEnd = LocalDate.of(2026, 12, 18) // Friday
    private val activeSemester = SemesterEntity(
        id = 1L,
        name = "Fall 2026",
        isCurrent = true,
        startDateEpochDay = semStart.toEpochDay(),
        endDateEpochDay = semEnd.toEpochDay()
    )

    private val prefs = UserPreferences(minAttendanceThreshold = 75)

    private fun makeCourse(
        id: Long,
        code: String,
        initialAttended: Int = 0,
        initialTotal: Int = 0
    ) = CourseEntity(
        id = id,
        semesterId = 1L,
        name = "Course $code",
        code = code,
        initialAttended = initialAttended,
        initialTotal = initialTotal
    )

    @Test
    fun `suppresses when selectedDate is outside semester`() {
        val beforeStart = semStart.minusDays(2)
        val course = makeCourse(1L, "CS101", initialAttended = 8, initialTotal = 10)
        val slot = ClassScheduleEntity(
            id = 1L,
            semesterId = 1L,
            courseId = 1L,
            dayOfWeek = beforeStart.plusDays(1).dayOfWeek.value,
            startTime = 540,
            endTime = 600
        )

        val result = SkipTomorrowEvaluator.evaluate(
            activeSemester = activeSemester,
            courses = listOf(course),
            schedules = listOf(slot),
            oneOffClasses = emptyList(),
            allLogs = emptyList(),
            holidays = emptyList(),
            preferences = prefs,
            selectedDate = beforeStart,
            referenceToday = semStart
        )

        assertEquals(SkipTomorrowSuppressReason.OUTSIDE_SEMESTER, result.suppressReason)
        assertFalse(result.isVisible)
    }

    @Test
    fun `suppresses when targetDate is outside semester`() {
        val course = makeCourse(1L, "CS101", initialAttended = 8, initialTotal = 10)
        val slot = ClassScheduleEntity(
            id = 1L,
            semesterId = 1L,
            courseId = 1L,
            dayOfWeek = semEnd.plusDays(1).dayOfWeek.value,
            startTime = 540,
            endTime = 600
        )

        val result = SkipTomorrowEvaluator.evaluate(
            activeSemester = activeSemester,
            courses = listOf(course),
            schedules = listOf(slot),
            oneOffClasses = emptyList(),
            allLogs = emptyList(),
            holidays = emptyList(),
            preferences = prefs,
            selectedDate = semEnd,
            referenceToday = semEnd
        )

        assertEquals(SkipTomorrowSuppressReason.OUTSIDE_SEMESTER, result.suppressReason)
        assertFalse(result.isVisible)
    }

    @Test
    fun `suppresses on Saturday when Sunday has no classes`() {
        val saturday = LocalDate.of(2026, 9, 12)
        assertEquals(DayOfWeek.SATURDAY, saturday.dayOfWeek)
        val course = makeCourse(1L, "CS101", initialAttended = 8, initialTotal = 10)
        val mondaySlot = ClassScheduleEntity(
            id = 1L,
            semesterId = 1L,
            courseId = 1L,
            dayOfWeek = DayOfWeek.MONDAY.value,
            startTime = 540,
            endTime = 600
        )

        val result = SkipTomorrowEvaluator.evaluate(
            activeSemester = activeSemester,
            courses = listOf(course),
            schedules = listOf(mondaySlot),
            oneOffClasses = emptyList(),
            allLogs = emptyList(),
            holidays = emptyList(),
            preferences = prefs,
            selectedDate = saturday,
            referenceToday = saturday
        )

        assertEquals(SkipTomorrowSuppressReason.NO_CLASSES, result.suppressReason)
        assertFalse(result.isVisible)
    }

    @Test
    fun `suppresses on exam-only day`() {
        val selected = LocalDate.of(2026, 10, 5) // Monday
        val target = selected.plusDays(1) // Tuesday
        val course = makeCourse(1L, "CS101", initialAttended = 8, initialTotal = 10)
        val tuesdaySlot = ClassScheduleEntity(
            id = 1L,
            semesterId = 1L,
            courseId = 1L,
            dayOfWeek = DayOfWeek.TUESDAY.value,
            startTime = 540,
            endTime = 600
        )
        val exam = ExamDateEntity(
            id = 1L,
            semesterId = 1L,
            label = "Mid-Sem",
            startDateEpochDay = target.toEpochDay(),
            endDateEpochDay = target.toEpochDay()
        )

        val result = SkipTomorrowEvaluator.evaluate(
            activeSemester = activeSemester,
            courses = listOf(course),
            schedules = listOf(tuesdaySlot),
            oneOffClasses = emptyList(),
            allLogs = emptyList(),
            holidays = emptyList(),
            preferences = prefs,
            selectedDate = selected,
            referenceToday = selected,
            examDates = listOf(exam)
        )

        assertEquals(SkipTomorrowSuppressReason.EXAM_DAY, result.suppressReason)
        assertFalse(result.isVisible)
    }

    @Test
    fun `counts multi-slot lab and classifies danger, tight buffer, and safe severities`() {
        val selected = LocalDate.of(2026, 9, 14) // Monday
        val target = selected.plusDays(1) // Tuesday
        val referenceToday = LocalDate.of(2026, 9, 10)

        // Course 1: 3/4 = 75%, missing 2-slot lab -> 3/6 = 50% (DANGER, delta = -25.0)
        val dangerCourse = makeCourse(1L, "LAB1", initialAttended = 3, initialTotal = 4)
        // Course 2: 6/7 = 85.71%, missing 1 slot -> 6/8 = 75.0% (TIGHT_BUFFER: 0 safe skips left)
        val tightCourse = makeCourse(2L, "MAT2", initialAttended = 6, initialTotal = 7)
        // Course 3: 9/10 = 90%, missing 1 slot -> 9/11 = 81.81% (SAFE: 1 safe skip left)
        val safeCourse = makeCourse(3L, "PHY3", initialAttended = 9, initialTotal = 10)

        val schedules = listOf(
            ClassScheduleEntity(
                id = 1L,
                semesterId = 1L,
                courseId = 1L,
                dayOfWeek = DayOfWeek.TUESDAY.value,
                startTime = 540,
                endTime = 660,
                componentType = "Lab",
                weight = 2
            ),
            ClassScheduleEntity(
                id = 2L,
                semesterId = 1L,
                courseId = 2L,
                dayOfWeek = DayOfWeek.TUESDAY.value,
                startTime = 660,
                endTime = 720
            ),
            ClassScheduleEntity(
                id = 3L,
                semesterId = 1L,
                courseId = 3L,
                dayOfWeek = DayOfWeek.TUESDAY.value,
                startTime = 720,
                endTime = 780
            )
        )

        val dangerEval = SkipTomorrowEvaluator.evaluate(
            activeSemester = activeSemester,
            courses = listOf(dangerCourse, tightCourse, safeCourse),
            schedules = schedules,
            oneOffClasses = emptyList(),
            allLogs = emptyList(),
            holidays = emptyList(),
            preferences = prefs,
            selectedDate = selected,
            referenceToday = referenceToday
        )

        assertTrue(dangerEval.isVisible)
        assertFalse(dangerEval.isActualTomorrow)
        assertEquals(target, dangerEval.targetDate)
        assertEquals(4, dangerEval.totalScheduledClasses)
        assertEquals(SkipTomorrowSeverity.DANGER, dangerEval.severity)
        assertEquals(1, dangerEval.atRiskCourses.size)
        assertEquals(1, dangerEval.tightBufferCourses.size)
        assertEquals(-25.0, dangerEval.courseRisks.first().deltaPercent, 0.01)

        // Tight-buffer only
        val tightEval = SkipTomorrowEvaluator.evaluate(
            activeSemester = activeSemester,
            courses = listOf(tightCourse, safeCourse),
            schedules = schedules,
            oneOffClasses = emptyList(),
            allLogs = emptyList(),
            holidays = emptyList(),
            preferences = prefs,
            selectedDate = selected,
            referenceToday = selected
        )
        assertTrue(tightEval.isActualTomorrow)
        assertEquals(SkipTomorrowSeverity.TIGHT_BUFFER, tightEval.severity)

        // Safe only
        val safeEval = SkipTomorrowEvaluator.evaluate(
            activeSemester = activeSemester,
            courses = listOf(safeCourse),
            schedules = schedules,
            oneOffClasses = emptyList(),
            allLogs = emptyList(),
            holidays = emptyList(),
            preferences = prefs,
            selectedDate = selected,
            referenceToday = selected
        )
        assertEquals(SkipTomorrowSeverity.SAFE, safeEval.severity)
        assertEquals(1, safeEval.courseRisks.first().safeSkipsAfter)
    }

    @Test
    fun `excludes cancelled logs on targetDate`() {
        val selected = LocalDate.of(2026, 9, 14) // Monday
        val target = selected.plusDays(1) // Tuesday
        val course = makeCourse(1L, "CS101", initialAttended = 8, initialTotal = 10)
        val slot = ClassScheduleEntity(
            id = 1L,
            semesterId = 1L,
            courseId = 1L,
            dayOfWeek = DayOfWeek.TUESDAY.value,
            startTime = 540,
            endTime = 600
        )
        val cancelledLog = AttendanceLogEntity(
            id = 10L,
            courseId = 1L,
            dateEpochDay = target.toEpochDay(),
            status = AttendanceStatus.CANCELLED
        )

        val result = SkipTomorrowEvaluator.evaluate(
            activeSemester = activeSemester,
            courses = listOf(course),
            schedules = listOf(slot),
            oneOffClasses = emptyList(),
            allLogs = listOf(cancelledLog),
            holidays = emptyList(),
            preferences = prefs,
            selectedDate = selected,
            referenceToday = selected
        )

        assertEquals(SkipTomorrowSuppressReason.ALL_CANCELLED, result.suppressReason)
        assertFalse(result.isVisible)
    }

    @Test
    fun `computes exact safe skips and recovery counts for tricky float targets`() {
        val selected = LocalDate.of(2026, 9, 14) // Monday
        val tuesdaySlot = { courseId: Long, id: Long ->
            ClassScheduleEntity(
                id = id,
                semesterId = 1L,
                courseId = courseId,
                dayOfWeek = DayOfWeek.TUESDAY.value,
                startTime = 540,
                endTime = 600
            )
        }

        // 95% target trap: 19/18 impossible, use 19/19 -> missing 1 = 19/20 = 95.0% EXACT (0 safe skips after, NOT below!)
        val c95Exact = makeCourse(1L, "T95A", initialAttended = 19, initialTotal = 19)
        val eval95Exact = SkipTomorrowEvaluator.evaluate(
            activeSemester = activeSemester,
            courses = listOf(c95Exact),
            schedules = listOf(tuesdaySlot(1L, 1L)),
            oneOffClasses = emptyList(),
            allLogs = emptyList(),
            holidays = emptyList(),
            preferences = UserPreferences(minAttendanceThreshold = 95),
            selectedDate = selected,
            referenceToday = selected
        )
        assertFalse(eval95Exact.courseRisks.first().dropsBelowTarget)
        assertEquals(0, eval95Exact.courseRisks.first().safeSkipsAfter)
        assertTrue(eval95Exact.courseRisks.first().reachesZeroSafeSkips)

        // 95% target trap: 38/38 -> missing 1 = 38/39 = 97.44% -> exact safe skips after = 1 (38/40 = 95%)
        val c95Safe = makeCourse(2L, "T95B", initialAttended = 38, initialTotal = 38)
        val eval95Safe = SkipTomorrowEvaluator.evaluate(
            activeSemester = activeSemester,
            courses = listOf(c95Safe),
            schedules = listOf(tuesdaySlot(2L, 2L)),
            oneOffClasses = emptyList(),
            allLogs = emptyList(),
            holidays = emptyList(),
            preferences = UserPreferences(minAttendanceThreshold = 95),
            selectedDate = selected,
            referenceToday = selected
        )
        assertFalse(eval95Safe.courseRisks.first().dropsBelowTarget)
        assertEquals(1, eval95Safe.courseRisks.first().safeSkipsAfter)

        // 80% target trap: 5/9 -> missing 1 = 5/10 -> exact classesNeededAfter = 15 (IEEE-754 ceil gives 16!)
        val c80 = makeCourse(3L, "T80", initialAttended = 5, initialTotal = 9)
        val eval80 = SkipTomorrowEvaluator.evaluate(
            activeSemester = activeSemester,
            courses = listOf(c80),
            schedules = listOf(tuesdaySlot(3L, 3L)),
            oneOffClasses = emptyList(),
            allLogs = emptyList(),
            holidays = emptyList(),
            preferences = UserPreferences(minAttendanceThreshold = 80),
            selectedDate = selected,
            referenceToday = selected
        )
        assertTrue(eval80.courseRisks.first().dropsBelowTarget)
        assertEquals(15, eval80.courseRisks.first().classesNeededAfter)

        // 70% target boundary: 14/19 -> missing 1 = 14/20 = 70% exact (tight buffer, 0 safe skips left)
        // 65% target boundary: 13/19 -> missing 1 = 13/20 = 65% exact (tight buffer, 0 safe skips left)
        // 60% target boundary: 12/19 -> missing 1 = 12/20 = 60% exact (tight buffer, 0 safe skips left)
        // 85% target boundary: 17/19 -> missing 1 = 17/20 = 85% exact (tight buffer, 0 safe skips left)
        // 90% target boundary: 18/19 -> missing 1 = 18/20 = 90% exact (tight buffer, 0 safe skips left)
        val boundaryPairs = listOf(
            60 to 12,
            65 to 13,
            70 to 14,
            75 to 15,
            80 to 16,
            85 to 17,
            90 to 18,
            95 to 19
        )
        boundaryPairs.forEachIndexed { idx, (target, present) ->
            val course = makeCourse(100L + idx, "B$target", initialAttended = present, initialTotal = 19)
            val eval = SkipTomorrowEvaluator.evaluate(
                activeSemester = activeSemester,
                courses = listOf(course),
                schedules = listOf(tuesdaySlot(course.id, 100L + idx)),
                oneOffClasses = emptyList(),
                allLogs = emptyList(),
                holidays = emptyList(),
                preferences = UserPreferences(minAttendanceThreshold = target),
                selectedDate = selected,
                referenceToday = selected
            )
            val risk = eval.courseRisks.first()
            assertFalse("Expected $present/20 to meet $target%", risk.dropsBelowTarget)
            assertEquals("Expected 0 safe skips for $present/20 @ $target%", 0, risk.safeSkipsAfter)
            assertTrue("Expected tight buffer for $present/20 @ $target%", risk.reachesZeroSafeSkips)
        }
    }
}
