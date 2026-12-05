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
        assertEquals("On the edge — don't miss the next class", stats.statusHint)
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
}
