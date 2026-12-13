package com.unideck.app

import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.ComponentType
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.domain.AcademicCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AttendanceTargetOverrideTest {

    private fun course(id: Long, isLab: Boolean = false) = CourseEntity(
        id = id,
        semesterId = 1L,
        code = "CS10$id",
        name = "Course $id",
        isLab = isLab
    )

    @Test
    fun fallsBackToGlobalWhenNoOverrideApplies() {
        val prefs = UserPreferences(minAttendanceThreshold = 75)
        val c = course(1, isLab = false)
        assertEquals(75, prefs.effectiveMinAttendanceForCourse(c))
        assertFalse(prefs.hasMinAttendanceOverride(c))
    }

    @Test
    fun componentOverrideAppliesAndPicksStrictestWhenMultipleExist() {
        val prefs = UserPreferences(
            minAttendanceThreshold = 75,
            lectureMinAttendance = 75,
            labMinAttendance = 80,
            tutorialMinAttendance = 85
        )
        val labCourse = course(1, isLab = true)
        assertEquals(80, prefs.effectiveMinAttendanceForCourse(labCourse))
        assertTrue(prefs.hasMinAttendanceOverride(labCourse))

        val mixedCourse = course(2, isLab = false)
        assertEquals(
            85,
            prefs.effectiveMinAttendanceForCourse(
                mixedCourse,
                setOf(ComponentType.LECTURE, ComponentType.LAB, ComponentType.TUTORIAL)
            )
        )
    }

    @Test
    fun courseOverrideCompetesWithComponentOverrideUsingStrictest() {
        val prefs = UserPreferences(
            minAttendanceThreshold = 75,
            labMinAttendance = 80,
            courseMinAttendanceOverrides = mapOf(1L to 90, 2L to 70)
        )
        assertEquals(90, prefs.effectiveMinAttendanceForCourse(course(1, isLab = true)))
        assertEquals(80, prefs.effectiveMinAttendanceForCourse(course(2, isLab = true)))
    }

    @Test
    fun safeMissMathRespectsLabOverride() {
        val day = LocalDate.of(2026, 11, 1).toEpochDay()
        // 8 present out of 10 = 80.0%
        val logs = (1..8).map {
            AttendanceLogEntity(id = it.toLong(), courseId = 1L, dateEpochDay = day + it, status = AttendanceStatus.PRESENT)
        } + (9..10).map {
            AttendanceLogEntity(id = it.toLong(), courseId = 1L, dateEpochDay = day + it, status = AttendanceStatus.ABSENT)
        }
        val atGlobal75 = AcademicCalculator.computeAttendanceStats(logs, thresholdPercent = 75)
        val atLab80 = AcademicCalculator.computeAttendanceStats(logs, thresholdPercent = 80)

        assertEquals(0, atGlobal75.safeBunks) // floor(8/0.75 - 10) = floor(0.66) = 0
        assertEquals(0, atLab80.safeBunks)
        assertTrue(atLab80.percentage >= 80.0)

        val atStrict85 = AcademicCalculator.computeAttendanceStats(logs, thresholdPercent = 85)
        assertEquals(4, atStrict85.classesNeeded) // ceil((8.5 - 8) / 0.15) = 4
    }
}
