package com.unideck.app

import com.unideck.app.backup.BackupManager
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.data.prefs.GradeCutoffs
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.domain.GradeLetter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CourseScoreFieldsTest {

    private val defaultCutoffs = GradeCutoffs()

    @Test
    fun auditCourse_isExcludedFromSgpaAndEarnedPoints() {
        val semester = SemesterEntity(id = 1L, name = "Sem 1", isCurrent = true)
        val graded = CourseEntity(
            id = 1L,
            semesterId = 1L,
            code = "CS101",
            name = "Algorithms",
            credits = 4.0,
            midSem = 20f,
            quiz1 = 8f,
            quiz2 = 8f,
            assignment = 4f,
            endSem = 40f // 80 -> A (9.0 pts)
        )
        val audit = CourseEntity(
            id = 2L,
            semesterId = 1L,
            code = "HS101",
            name = "Ethics",
            credits = 2.0,
            isAudit = true,
            midSem = 10f,
            endSem = 10f
        )

        val sgpa = AcademicCalculator.computeSgpa(listOf(graded, audit), defaultCutoffs)
        assertEquals(GradeLetter.A.points.toDouble(), sgpa, 1e-9)

        val (earnedPoints, completedCredits) = AcademicCalculator.computeEarnedPointsAndCredits(
            semesters = listOf(semester),
            allCourses = listOf(graded, audit),
            cutoffs = defaultCutoffs
        )
        assertEquals(GradeLetter.A.points.toDouble() * 4.0, earnedPoints, 1e-9)
        assertEquals(4.0, completedCredits, 1e-9)
    }

    @Test
    fun relativeGrading_manualGradeOverridesComputedGrade() {
        val course = CourseEntity(
            id = 3L,
            semesterId = 1L,
            code = "MA201",
            name = "Linear Algebra",
            credits = 3.0,
            midSem = 10f,
            quiz1 = 5f,
            quiz2 = 5f,
            assignment = 2f,
            endSem = 20f,
            isRelativeGrading = true,
            manualGrade = "A+"
        )

        val summary = AcademicCalculator.summarizeCourseScore(course, defaultCutoffs)
        assertEquals(GradeLetter.A_PLUS, summary.resolvedGrade)
        assertFalse(summary.canShowEndSemTarget)
    }

    @Test
    fun courseBackupJson_roundTripsScoreFields_andDefaultsForLegacyBackups() {
        val course = CourseEntity(
            id = 4L,
            semesterId = 1L,
            code = "EE101",
            name = "Circuits",
            targetGrade = "A",
            isAudit = true,
            isRelativeGrading = true,
            manualGrade = "B"
        )
        val encoded = BackupManager.json.encodeToString(CourseEntity.serializer(), course)
        val decoded = BackupManager.json.decodeFromString(CourseEntity.serializer(), encoded)
        assertEquals("A", decoded.targetGrade)
        assertTrue(decoded.isAudit)
        assertTrue(decoded.isRelativeGrading)
        assertEquals("B", decoded.manualGrade)

        val legacyJson = """
            {
              "id": 4,
              "semesterId": 1,
              "code": "EE101",
              "name": "Circuits"
            }
        """.trimIndent()
        val legacyDecoded = BackupManager.json.decodeFromString(CourseEntity.serializer(), legacyJson)
        assertNull(legacyDecoded.targetGrade)
        assertFalse(legacyDecoded.isAudit)
        assertFalse(legacyDecoded.isRelativeGrading)
        assertNull(legacyDecoded.manualGrade)
    }
}
