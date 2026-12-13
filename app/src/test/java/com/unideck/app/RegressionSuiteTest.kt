package com.unideck.app

import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.AttendanceStatusRule
import com.unideck.app.data.local.AttendanceStatusRules
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.prefs.GradeCutoffs
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.domain.AttendancePercentFormatter
import com.unideck.app.domain.GradeLetter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RegressionSuiteTest {

    @Test
    fun safeMissMaths_matchesRequiredCases() {
        val s1 = AcademicCalculator.computeAttendanceStats(
            logs = emptyList(),
            thresholdPercent = 75,
            initialAttended = 47,
            initialTotal = 52
        )
        assertEquals(10, s1.safeBunks) // floor(47/0.75 - 52) = floor(10.666) = 10

        val s2 = AcademicCalculator.computeAttendanceStats(
            logs = emptyList(),
            thresholdPercent = 75,
            initialAttended = 17,
            initialTotal = 18
        )
        assertEquals(4, s2.safeBunks) // floor(17/0.75 - 18) = floor(4.666) = 4
    }

    @Test
    fun maxPossibleProjection_55of56Equals98_2Percent() {
        val pct = (55.0 * 100.0) / 56.0
        assertEquals("98.2%", AttendancePercentFormatter.formatCoursePercent(pct))
        assertEquals(98, AttendancePercentFormatter.roundHalfUpInt(55, 56))
    }

    @Test
    fun sgpa_semIV_equals9_38() {
        // Grades: A(9), A(9), A+(10), A(9), A(9), A+(10), A+(10)
        // Credits: 3, 3, 3, 4, 3, 3, 2 -> total 21 credits, weighted sum 197 -> 9.38095 -> 9.38
        val pairs = listOf(
            GradeLetter.A to 3.0,
            GradeLetter.A to 3.0,
            GradeLetter.A_PLUS to 3.0,
            GradeLetter.A to 4.0,
            GradeLetter.A to 3.0,
            GradeLetter.A_PLUS to 3.0,
            GradeLetter.A_PLUS to 2.0
        )
        val courses = pairs.mapIndexed { idx, (grade, credits) ->
            CourseEntity(
                id = (idx + 1).toLong(),
                semesterId = 4L,
                code = "C${idx + 1}",
                name = "Course ${idx + 1}",
                credits = credits,
                relativeGradingEnabled = true,
                customGradeOverride = grade.label
            )
        }
        val sgpa = AcademicCalculator.computeSgpa(courses, GradeCutoffs())
        assertEquals(9.38, sgpa, 0.005)
    }

    @Test
    fun gradeCutoffs_boundaryRounding_89_99vs90_00() {
        val cutoffs = GradeCutoffs(aPlusMin = 90, aMin = 80)
        // University half-up rounding: 89.99 rounds to 90 -> A+, 89.49 rounds to 89 -> A
        assertEquals(GradeLetter.A_PLUS, AcademicCalculator.gradeForScore(89.99f, cutoffs))
        assertEquals(GradeLetter.A_PLUS, AcademicCalculator.gradeForScore(90.00f, cutoffs))
        assertEquals(GradeLetter.A, AcademicCalculator.gradeForScore(89.49f, cutoffs))
    }

    @Test
    fun leaveRulesAndPerCourseTargets_integrateCleanly() {
        val day = LocalDate.of(2026, 11, 2).toEpochDay()
        val course = CourseEntity(id = 1L, semesterId = 1L, code = "CS301L", name = "Lab", isLab = true)
        val prefs = UserPreferences(
            minAttendanceThreshold = 75,
            labMinAttendance = 80,
            attendanceStatusRules = AttendanceStatusRules(
                medicalLeave = AttendanceStatusRule.EXCLUDED,
                dutyLeave = AttendanceStatusRule.COUNTS_AS_PRESENT
            )
        )
        val target = prefs.effectiveMinAttendanceForCourse(course)
        assertEquals(80, target)

        val logs = listOf(
            AttendanceLogEntity(id = 1, courseId = 1, dateEpochDay = day, status = AttendanceStatus.PRESENT),
            AttendanceLogEntity(id = 2, courseId = 1, dateEpochDay = day + 1, status = AttendanceStatus.DUTY_LEAVE),
            AttendanceLogEntity(id = 3, courseId = 1, dateEpochDay = day + 2, status = AttendanceStatus.MEDICAL_LEAVE),
            AttendanceLogEntity(id = 4, courseId = 1, dateEpochDay = day + 3, status = AttendanceStatus.ABSENT)
        )
        val stats = AcademicCalculator.computeAttendanceStats(
            logs = logs,
            thresholdPercent = target,
            statusRules = prefs.attendanceStatusRules
        )
        assertEquals(2, stats.present)
        assertEquals(1, stats.absent)
        assertEquals(1, stats.cancelled)
        assertTrue(stats.percentage < target)
    }

    @Test
    fun marksNeeded_endSemTarget_matchesBoundary() {
        val c = CourseEntity(
            id = 1L,
            semesterId = 1L,
            code = "MN212",
            name = "Course",
            isLab = false,
            midSem = 22f,
            quiz1 = 9f,
            quiz2 = 8f,
            assignment = 5f, // internal = 44/50
            endSem = 0f
        )
        val req = AcademicCalculator.computeEndSemRequirement(c, GradeLetter.A_PLUS, GradeCutoffs())
        assertTrue(req is AcademicCalculator.EndSemRequirement.Needed)
        assertEquals(46, (req as AcademicCalculator.EndSemRequirement.Needed).requiredMarks)
    }
}
