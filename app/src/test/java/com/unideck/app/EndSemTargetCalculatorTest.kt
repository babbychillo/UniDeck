package com.unideck.app

import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.withCustomScheme
import com.unideck.app.data.prefs.AssessmentCategory
import com.unideck.app.data.prefs.AssessmentComponent
import com.unideck.app.data.prefs.CourseGradingConfig
import com.unideck.app.data.prefs.GradeCutoffs
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.domain.GradeLetter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EndSemTargetCalculatorTest {

    private val defaultCutoffs = GradeCutoffs() // A+ = 90, A = 80, B = 70, C = 60, D = 50, E = 40

    private fun theoryCourse(
        midSem: Float = 0f,
        quiz1: Float = 0f,
        quiz2: Float = 0f,
        assignment: Float = 0f,
        endSem: Float = 0f,
        relativeGrading: Boolean = false
    ) = CourseEntity(
        id = 1L,
        semesterId = 1L,
        code = "CS101",
        name = "Algorithms",
        credits = 4.0,
        isLab = false,
        midSem = midSem,
        quiz1 = quiz1,
        quiz2 = quiz2,
        assignment = assignment,
        endSem = endSem,
        relativeGradingEnabled = relativeGrading
    )

    @Test
    fun theoryAllInternalsFilledComputesExactEndSemRequirement() {
        val course = theoryCourse(midSem = 24f, quiz1 = 10f, quiz2 = 10f, assignment = 5f, endSem = 0f)
        val summary = AcademicCalculator.summarizeCourseScore(course, defaultCutoffs)

        assertTrue(summary.allInternalsEntered)
        assertFalse(summary.hasEndSemEntered)
        assertTrue(summary.canShowEndSemTarget)
        assertEquals(41, summary.endSemRequiredByGrade[GradeLetter.A_PLUS])
        assertEquals("Need 41/50 in End-Sem for A+", summary.formatEndSemTargetMessage(GradeLetter.A_PLUS))
        assertEquals("Need 31/50 in End-Sem for A", summary.formatEndSemTargetMessage(GradeLetter.A))
        assertEquals("41/50", summary.targetMatrix[GradeLetter.A_PLUS])
    }

    @Test
    fun boundary89Vs90AndHalfUpRounding() {
        // 49.0 + 40 = 89.0 (A, not A+); 49.0 + 41 = 90.0 (A+)
        val needExact = AcademicCalculator.computeMinEndSemMarksNeeded(
            internalEarned = 49.0f,
            endSemMax = 50.0f,
            totalCap = 100.0f,
            targetCutoff = 90
        )
        assertEquals(41, needExact)

        // 49.5 + 40 = 89.5 -> rounds half-up to 90 (A+)
        val needHalfUp = AcademicCalculator.computeMinEndSemMarksNeeded(
            internalEarned = 49.5f,
            endSemMax = 50.0f,
            totalCap = 100.0f,
            targetCutoff = 90
        )
        assertEquals(40, needHalfUp)

        // Confirm gradeForScore boundary directly
        assertEquals(GradeLetter.A, AcademicCalculator.gradeForScore(89.0f, defaultCutoffs))
        assertEquals(GradeLetter.A_PLUS, AcademicCalculator.gradeForScore(90.0f, defaultCutoffs))
    }

    @Test
    fun unreachableHigherGradeReportsNotReachable() {
        val course = theoryCourse(midSem = 19f, quiz1 = 8f, quiz2 = 8f, assignment = 4f, endSem = 0f) // 39/50
        val summary = AcademicCalculator.summarizeCourseScore(course, defaultCutoffs)

        assertTrue(summary.canShowEndSemTarget)
        assertNull(summary.endSemRequiredByGrade[GradeLetter.A_PLUS])
        assertEquals("Not reachable for A+", summary.formatEndSemTargetMessage(GradeLetter.A_PLUS))
        assertEquals("Maxed", summary.targetMatrix[GradeLetter.A_PLUS])
        assertEquals("Need 41/50 in End-Sem for A", summary.formatEndSemTargetMessage(GradeLetter.A))
    }

    @Test
    fun missingTeacherMarksHidesEndSemExpectationCompletely() {
        // User entered midSem, quiz1, quiz2, but missed teacher's 5 assignment marks
        val course = theoryCourse(midSem = 24f, quiz1 = 10f, quiz2 = 10f, assignment = 0f, endSem = 0f)
        val summary = AcademicCalculator.summarizeCourseScore(course, defaultCutoffs)

        assertFalse(summary.allInternalsEntered)
        assertFalse(summary.canShowEndSemTarget)
        assertNull(summary.formatEndSemTargetMessage(GradeLetter.A_PLUS))
        assertEquals("", summary.endSemNeededForAPlus)
    }

    @Test
    fun enteredEndSemHidesTargetSelector() {
        val course = theoryCourse(midSem = 24f, quiz1 = 10f, quiz2 = 10f, assignment = 5f, endSem = 42f)
        val summary = AcademicCalculator.summarizeCourseScore(course, defaultCutoffs)

        assertTrue(summary.hasEndSemEntered)
        assertFalse(summary.canShowEndSemTarget)
        assertNull(summary.formatEndSemTargetMessage(GradeLetter.A_PLUS))
        assertEquals("Final grade: A+ achieved (91%)", summary.endSemNeededForAPlus)
    }

    @Test
    fun labSixtyFortySchemeUsesCorrectEndSemMax() {
        val lab = CourseEntity(
            id = 2L,
            semesterId = 1L,
            code = "CS101L",
            name = "Algorithms Lab",
            credits = 2.0,
            isLab = true,
            midSem = 52f,
            endSem = 0f
        )
        val summary = AcademicCalculator.summarizeCourseScore(lab, defaultCutoffs)

        assertTrue(summary.canShowEndSemTarget)
        assertEquals(38, summary.endSemRequiredByGrade[GradeLetter.A_PLUS])
        assertEquals("Need 38/40 in End-Sem for A+", summary.formatEndSemTargetMessage(GradeLetter.A_PLUS))
    }

    @Test
    fun customSchemeCalculatesScaledEndSemRequirement() {
        val customComponents = listOf(
            AssessmentComponent(id = "mid_sem", label = "Mid-Sem", maxMarks = 20.0, category = AssessmentCategory.MID_INT),
            AssessmentComponent(id = "quiz_1", label = "Quiz", maxMarks = 10.0, category = AssessmentCategory.QUIZ),
            AssessmentComponent(id = "end_sem", label = "End-Sem", maxMarks = 20.0, category = AssessmentCategory.END_SEM)
        )
        val course = theoryCourse(midSem = 18f, quiz1 = 8f, endSem = 0f)
            .withCustomScheme(customComponents)
        val summary = AcademicCalculator.summarizeCourseScore(course, defaultCutoffs)

        assertTrue(summary.canShowEndSemTarget)
        // Total = 50, A+ cutoff 90% = 45/50. With 26 earned, need 19/20 in End-Sem.
        assertEquals(19, summary.endSemRequiredByGrade[GradeLetter.A_PLUS])
        assertEquals("Need 19/20 in End-Sem for A+", summary.formatEndSemTargetMessage(GradeLetter.A_PLUS))
    }

    @Test
    fun auditAndRelativeGradingCoursesHandleGracefully() {
        val course = theoryCourse(midSem = 24f, quiz1 = 10f, quiz2 = 10f, assignment = 5f, endSem = 0f)
        val auditSummary = AcademicCalculator.summarizeCourseScore(
            course = course,
            cutoffs = defaultCutoffs,
            gradingConfig = CourseGradingConfig(isAuditOrPassFail = true)
        )
        assertFalse(auditSummary.canShowEndSemTarget)
        assertEquals("Audit / Pass-Fail course", auditSummary.endSemNeededForAPlus)

        val relativeSummary = AcademicCalculator.summarizeCourseScore(
            course = course.copy(relativeGradingEnabled = true),
            cutoffs = defaultCutoffs
        )
        assertFalse(relativeSummary.canShowEndSemTarget)
        assertTrue(relativeSummary.endSemNeededForAPlus.startsWith("Relative grading active"))
    }
}
