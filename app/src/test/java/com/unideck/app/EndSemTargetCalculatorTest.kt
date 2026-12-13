package com.unideck.app

import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.prefs.GradeCutoffs
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.domain.GradeLetter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EndSemTargetCalculatorTest {

    private fun theoryCourse(
        midSem: Float = 0f,
        quiz1: Float = 0f,
        quiz2: Float = 0f,
        assignment: Float = 0f,
        endSem: Float = 0f,
        relative: Boolean = false
    ) = CourseEntity(
        id = 1L,
        semesterId = 1L,
        code = "CS201",
        name = "Algorithms",
        isLab = false,
        midSem = midSem,
        quiz1 = quiz1,
        quiz2 = quiz2,
        assignment = assignment,
        endSem = endSem,
        relativeGradingEnabled = relative
    )

    @Test
    fun hiddenWhenAnyInternalComponentMissing() {
        // Missing assignment (teacher 5 marks)
        val c = theoryCourse(midSem = 22f, quiz1 = 9f, quiz2 = 8f, assignment = 0f, endSem = 0f)
        val res = AcademicCalculator.computeEndSemRequirement(c, GradeLetter.A_PLUS, GradeCutoffs())
        assertEquals(AcademicCalculator.EndSemRequirement.Hidden, res)
    }

    @Test
    fun hiddenWhenEndSemAlreadyEntered() {
        val c = theoryCourse(midSem = 22f, quiz1 = 9f, quiz2 = 8f, assignment = 5f, endSem = 45f)
        val res = AcademicCalculator.computeEndSemRequirement(c, GradeLetter.A_PLUS, GradeCutoffs())
        assertEquals(AcademicCalculator.EndSemRequirement.Hidden, res)
    }

    @Test
    fun hiddenForAuditAndRelativeGradingCourses() {
        val c = theoryCourse(midSem = 22f, quiz1 = 9f, quiz2 = 8f, assignment = 5f, endSem = 0f)
        assertEquals(
            AcademicCalculator.EndSemRequirement.Hidden,
            AcademicCalculator.computeEndSemRequirement(c, GradeLetter.A_PLUS, GradeCutoffs(), isAuditOrPassFail = true)
        )
        assertEquals(
            AcademicCalculator.EndSemRequirement.Hidden,
            AcademicCalculator.computeEndSemRequirement(c.copy(relativeGradingEnabled = true), GradeLetter.A_PLUS, GradeCutoffs())
        )
    }

    @Test
    fun computesExactBoundaryMarks_89vs90() {
        // Internal = 22 + 9 + 8 + 5 = 44 / 50. End-Sem max = 50.
        // 44 + 45 = 89.0 (NOT A+), 44 + 46 = 90.0 (A+)
        val c = theoryCourse(midSem = 22f, quiz1 = 9f, quiz2 = 8f, assignment = 5f, endSem = 0f)
        val res = AcademicCalculator.computeEndSemRequirement(c, GradeLetter.A_PLUS, GradeCutoffs())
        assertTrue(res is AcademicCalculator.EndSemRequirement.Needed)
        val needed = res as AcademicCalculator.EndSemRequirement.Needed
        assertEquals(46, needed.requiredMarks)
        assertEquals(50, needed.maxMarks)
        assertEquals(GradeLetter.A_PLUS, needed.targetGrade)
    }

    @Test
    fun labCourse60_40AndNotReachableCase() {
        val lab = CourseEntity(
            id = 2L,
            semesterId = 1L,
            code = "CS202L",
            name = "OS Lab",
            isLab = true,
            midSem = 45f, // internal 45/60
            endSem = 0f
        )
        val aPlus = AcademicCalculator.computeEndSemRequirement(lab, GradeLetter.A_PLUS, GradeCutoffs())
        assertTrue(aPlus is AcademicCalculator.EndSemRequirement.NotReachable)

        val aGrade = AcademicCalculator.computeEndSemRequirement(lab, GradeLetter.A, GradeCutoffs())
        assertTrue(aGrade is AcademicCalculator.EndSemRequirement.Needed)
        val neededA = aGrade as AcademicCalculator.EndSemRequirement.Needed
        assertEquals(35, neededA.requiredMarks)
        assertEquals(40, neededA.maxMarks)
    }
}
