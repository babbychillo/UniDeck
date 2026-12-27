package com.unideck.app

import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.data.prefs.GradeCutoffs
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.domain.AttendanceHealth
import com.unideck.app.domain.GradeLetter
import org.junit.Assert.assertEquals
import org.junit.Test

class AcademicCalculatorEdgeCasesTest {

    @Test
    fun attendanceZeroTotalClassesReturnsNoneHealth() {
        val stats = AcademicCalculator.computeAttendanceStats(
            logs = listOf(
                AttendanceLogEntity(id = 1, courseId = 1, dateEpochDay = 20100, status = AttendanceStatus.CANCELLED)
            ),
            thresholdPercent = 75
        )
        assertEquals(0, stats.totalCounted)
        assertEquals(1, stats.cancelled)
        assertEquals(0.0, stats.percentage, 0.001)
        assertEquals(AttendanceHealth.NONE, stats.health)
        assertEquals(0, stats.safeBunks)
        assertEquals(0, stats.classesNeeded)
        assertEquals("No classes logged yet", stats.statusHint)
    }

    @Test
    fun attendanceExactThresholdHasZeroSafeBunksAndMarginHealth() {
        val logs = listOf(
            AttendanceLogEntity(id = 1, courseId = 1, dateEpochDay = 20100, status = AttendanceStatus.PRESENT),
            AttendanceLogEntity(id = 2, courseId = 1, dateEpochDay = 20101, status = AttendanceStatus.PRESENT),
            AttendanceLogEntity(id = 3, courseId = 1, dateEpochDay = 20102, status = AttendanceStatus.PRESENT),
            AttendanceLogEntity(id = 4, courseId = 1, dateEpochDay = 20103, status = AttendanceStatus.ABSENT)
        )
        val stats = AcademicCalculator.computeAttendanceStats(logs, thresholdPercent = 75)
        assertEquals(4, stats.totalCounted)
        assertEquals(75.0, stats.percentage, 0.001)
        assertEquals(AttendanceHealth.MARGIN, stats.health)
        assertEquals(0, stats.safeBunks)
        assertEquals(0, stats.classesNeeded)
        assertEquals("On the edge - don't miss the next class", stats.statusHint)
    }

    @Test
    fun attendanceHundredPercentCalculatesSafeBunkBuffer() {
        val logs = (1L..8L).map { idx ->
            AttendanceLogEntity(id = idx, courseId = 1, dateEpochDay = 20100 + idx, status = AttendanceStatus.PRESENT)
        }
        val stats = AcademicCalculator.computeAttendanceStats(logs, thresholdPercent = 75)
        assertEquals(100.0, stats.percentage, 0.001)
        assertEquals(AttendanceHealth.SAFE, stats.health)
        assertEquals(2, stats.safeBunks) // 8 / 10 = 80% >= 75%, 8 / 11 = 72.7% < 75%
        assertEquals("Can safely miss 2 classes", stats.statusHint)
    }

    @Test
    fun attendanceRecoveryCountWhenBelowThreshold() {
        val logs = listOf(
            AttendanceLogEntity(id = 1, courseId = 1, dateEpochDay = 20100, status = AttendanceStatus.PRESENT),
            AttendanceLogEntity(id = 2, courseId = 1, dateEpochDay = 20101, status = AttendanceStatus.PRESENT),
            AttendanceLogEntity(id = 3, courseId = 1, dateEpochDay = 20102, status = AttendanceStatus.ABSENT),
            AttendanceLogEntity(id = 4, courseId = 1, dateEpochDay = 20103, status = AttendanceStatus.ABSENT)
        )
        val stats = AcademicCalculator.computeAttendanceStats(logs, thresholdPercent = 75)
        assertEquals(50.0, stats.percentage, 0.001)
        assertEquals(AttendanceHealth.DANGER, stats.health)
        assertEquals(0, stats.safeBunks)
        assertEquals(4, stats.classesNeeded) // (2 + 4) / (4 + 4) = 6 / 8 = 75%
        assertEquals("Attend next 4 classes for 75%", stats.statusHint)
    }

    @Test
    fun theoryAndLabMarkSplitsAndGradeCutoffs() {
        val cutoffs = GradeCutoffs()
        val theory = CourseEntity(
            id = 1,
            semesterId = 1,
            code = "CS201",
            name = "Data Structures",
            credits = 4.0,
            isLab = false,
            midSem = 20f,
            quiz1 = 8f,
            quiz2 = 9f,
            assignment = 5f,
            endSem = 42f
        )
        val lab = CourseEntity(
            id = 2,
            semesterId = 1,
            code = "CS202L",
            name = "DS Lab",
            credits = 2.0,
            isLab = true,
            midSem = 54f,
            endSem = 36f
        )

        val theorySummary = AcademicCalculator.summarizeCourseScore(theory, cutoffs)
        assertEquals(42f, theorySummary.internalEarned, 0.01f)
        assertEquals(50f, theorySummary.internalMax, 0.01f)
        assertEquals(42f, theorySummary.endSemEarned, 0.01f)
        assertEquals(50f, theorySummary.endSemMax, 0.01f)
        assertEquals(84f, theorySummary.totalPercentage, 0.01f)
        assertEquals(GradeLetter.A, theorySummary.resolvedGrade)

        val labSummary = AcademicCalculator.summarizeCourseScore(lab, cutoffs)
        assertEquals(54f, labSummary.internalEarned, 0.01f)
        assertEquals(60f, labSummary.internalMax, 0.01f)
        assertEquals(36f, labSummary.endSemEarned, 0.01f)
        assertEquals(40f, labSummary.endSemMax, 0.01f)
        assertEquals(90f, labSummary.totalPercentage, 0.01f)
        assertEquals(GradeLetter.A_PLUS, labSummary.resolvedGrade)
    }

    @Test
    fun sgpaAndCgpaHandleZeroCreditsAndCustomGradeOverrides() {
        val cutoffs = GradeCutoffs()
        val zeroCreditOnly = listOf(
            CourseEntity(id = 1, semesterId = 1, code = "AUD101", name = "Seminar", credits = 0.0, midSem = 25f, endSem = 50f)
        )
        assertEquals(0.0, AcademicCalculator.computeSgpa(zeroCreditOnly, cutoffs), 0.001)

        val sem1 = SemesterEntity(id = 1, name = "Sem 1")
        val sem2 = SemesterEntity(id = 2, name = "Sem 2", isCurrent = true)
        val c1 = CourseEntity(
            id = 1, semesterId = 1, code = "MA101", name = "Calculus", credits = 4.0,
            midSem = 20f, quiz1 = 8f, quiz2 = 8f, assignment = 4f, endSem = 40f // 80 -> A (9 pts)
        )
        val c2 = CourseEntity(
            id = 2, semesterId = 1, code = "PH101", name = "Physics", credits = 2.0,
            relativeGradingEnabled = true,
            customGradeOverride = "A+" // 10 pts override
        )
        val cZero = CourseEntity(
            id = 3, semesterId = 1, code = "NC101", name = "Sports", credits = 0.0,
            midSem = 10f, endSem = 10f // 0 weight
        )
        val c3 = CourseEntity(
            id = 4, semesterId = 2, code = "CS101", name = "Programming", credits = 3.0,
            midSem = 18f, quiz1 = 7f, quiz2 = 7f, assignment = 4f, endSem = 35f // 71 -> B (8 pts)
        )

        val trajectory = AcademicCalculator.computeSemesterTrajectory(
            semesters = listOf(sem1, sem2),
            allCourses = listOf(c1, c2, cZero, c3),
            cutoffs = cutoffs,
            activeSemesterId = sem2.id
        )
        assertEquals(2, trajectory.size)
        // Sem 1 SGPA = (4*9 + 2*10) / 6 = 56/6 = 9.3333
        assertEquals(9.3333, trajectory[0].sgpa, 0.001)
        assertEquals(9.3333, trajectory[0].cumulativeCgpa, 0.001)
        // Sem 2 SGPA = 8.0; Cumulative CGPA = (56 + 3*8) / 9 = 80/9 = 8.8889
        assertEquals(8.0, trajectory[1].sgpa, 0.001)
        assertEquals(8.8889, trajectory[1].cumulativeCgpa, 0.001)

        // What-if override on active semester
        val whatIfSgpa = AcademicCalculator.computeSgpa(
            courses = listOf(c3),
            cutoffs = cutoffs,
            whatIfOverrides = mapOf(c3.id to GradeLetter.A_PLUS)
        )
        assertEquals(10.0, whatIfSgpa, 0.001)
    }

    @Test
    fun exactAttendanceMathAvoidsFloatingPointOffByOneForBinaryFloatTargets() {
        val trickyTargets = listOf(60, 65, 70, 75, 80, 85, 90, 95)

        // Specific known IEEE-754 traps:
        // 19 / 0.95 = 19.999999999999996 -> floor(0.9999999999999964) = 0, exact = 1 (19/20 = 95%)
        val stats95 = AcademicCalculator.computeAttendanceStats(
            logs = emptyList(),
            thresholdPercent = 95,
            initialAttended = 19,
            initialTotal = 19
        )
        assertEquals(1, stats95.safeBunks)
        assertEquals(0, stats95.classesNeeded)

        // (0.8 * 10 - 5) / (1.0 - 0.8) = 3.0 / 0.19999999999999996 = 15.000000000000004 -> ceil = 16, exact = 15
        val stats80 = AcademicCalculator.computeAttendanceStats(
            logs = emptyList(),
            thresholdPercent = 80,
            initialAttended = 5,
            initialTotal = 10
        )
        assertEquals(0, stats80.safeBunks)
        assertEquals(15, stats80.classesNeeded)

        // Exhaustive boundary check around exact target, 1 below, and 1 above across all tricky targets
        for (target in trickyTargets) {
            for (total in 1..60) {
                for (present in 0..total) {
                    val stats = AcademicCalculator.computeAttendanceStats(
                        logs = emptyList(),
                        thresholdPercent = target,
                        initialAttended = present,
                        initialTotal = total
                    )
                    val meets = present * 100 >= target * total
                    if (meets) {
                        assertEquals(0, stats.classesNeeded)
                        val k = stats.safeBunks
                        // k must be valid: present / (total + k) >= target / 100
                        assertEquals(
                            "safeBunks too high for $present/$total @ $target%: k=$k",
                            true,
                            present * 100 >= target * (total + k)
                        )
                        // k + 1 must fail: present / (total + k + 1) < target / 100
                        assertEquals(
                            "safeBunks too low for $present/$total @ $target%: k=$k",
                            true,
                            present * 100 < target * (total + k + 1)
                        )
                    } else {
                        assertEquals(0, stats.safeBunks)
                        val k = stats.classesNeeded
                        // k must be sufficient: (present + k) / (total + k) >= target / 100
                        assertEquals(
                            "classesNeeded too low for $present/$total @ $target%: k=$k",
                            true,
                            (present + k) * 100 >= target * (total + k)
                        )
                        // k - 1 must be insufficient: (present + k - 1) / (total + k - 1) < target / 100
                        assertEquals(
                            "classesNeeded too high for $present/$total @ $target%: k=$k",
                            true,
                            (present + k - 1) * 100 < target * (total + k - 1)
                        )
                    }
                }
            }
        }
    }

    @Test
    fun exactAttendanceMathHandlesHundredPercentAndFractionalTargets() {
        val perfectAt100 = AcademicCalculator.computeAttendanceStats(
            logs = emptyList(),
            thresholdPercent = 100,
            initialAttended = 10,
            initialTotal = 10
        )
        assertEquals(0, perfectAt100.safeBunks)
        assertEquals(0, perfectAt100.classesNeeded)
        assertEquals(AttendanceHealth.MARGIN, perfectAt100.health)

        val missedAt100 = AcademicCalculator.computeAttendanceStats(
            logs = emptyList(),
            thresholdPercent = 100,
            initialAttended = 9,
            initialTotal = 10
        )
        assertEquals(0, missedAt100.safeBunks)
        assertEquals(0, missedAt100.classesNeeded)
        assertEquals(AttendanceHealth.DANGER, missedAt100.health)

        // Fractional target 75.5%:
        // 151/200 = 75.5% exact -> 0 safe skips, 0 needed
        val targetFrac = java.math.BigDecimal("75.5")
        assertEquals(0, AcademicCalculator.computeSafeBunks(151, 200, targetFrac))
        assertEquals(0, AcademicCalculator.computeClassesNeeded(151, 200, targetFrac))
        // 151/199 = 75.879% -> can miss 1 (151/200 = 75.5%), cannot miss 2 (151/201 = 75.124%)
        assertEquals(1, AcademicCalculator.computeSafeBunks(151, 199, targetFrac))
        // 150/200 = 75.0% -> need 1 (151/201 = 75.124% < 75.5%) -> need 3 (153/203 = 75.369%) -> need 5 (155/205 = 75.609%)
        assertEquals(5, AcademicCalculator.computeClassesNeeded(150, 200, targetFrac))
        // 0 total classes
        assertEquals(0, AcademicCalculator.computeSafeBunks(0, 0, targetFrac))
        assertEquals(0, AcademicCalculator.computeClassesNeeded(0, 0, targetFrac))
    }

    @Test
    fun leaveImpactUsesExactRecoveryCountsForTrickyTargets() {
        val monday = java.time.LocalDate.of(2026, 9, 14)
        // Course starts at 5/9 (missing 1 -> 5/10 = 50% @ 80% target -> exact recovery is 15, not 16)
        val course = CourseEntity(
            id = 1L,
            semesterId = 1L,
            code = "CS301",
            name = "Operating Systems",
            initialAttended = 5,
            initialTotal = 9
        )
        val slot = com.unideck.app.data.local.ClassScheduleEntity(
            id = 1L,
            semesterId = 1L,
            courseId = 1L,
            dayOfWeek = monday.dayOfWeek.value,
            startTime = 540,
            endTime = 600
        )
        val impacts = AcademicCalculator.simulateMultiDayLeave(
            courses = listOf(course),
            schedules = listOf(slot),
            logs = emptyList(),
            startDate = monday,
            endDate = monday,
            thresholdPercent = 80,
            holidayEpochDays = emptySet(),
            semesterStartEpochDay = monday.minusDays(30).toEpochDay(),
            semesterEndEpochDay = monday.plusDays(30).toEpochDay()
        )
        assertEquals(1, impacts.size)
        assertEquals(15, impacts.first().classesNeededAfter)
    }
}
