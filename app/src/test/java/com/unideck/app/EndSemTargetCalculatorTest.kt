package com.unideck.app

import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.withCustomScheme
import com.unideck.app.data.prefs.AssessmentCategory
import com.unideck.app.data.prefs.AssessmentComponent
import com.unideck.app.data.prefs.CourseGradingConfig
import com.unideck.app.data.prefs.GradeCutoffs
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.domain.GradeLetter
import com.unideck.app.ui.screens.isValidScoreInput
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
        assertTrue(summary.isAllComponentsFilled)
        assertFalse(summary.canShowEndSemTarget)
        assertNull(summary.formatEndSemTargetMessage(GradeLetter.A_PLUS))
        assertEquals("Final grade: A+ (91%)", summary.endSemNeededForAPlus)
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

    @Test
    fun targetGradeReadoutShowsOnlyTargetWhenBlankAndMarksNeededWhenPartial() {
        // State 1: 0 components entered -> Target only
        val blank = theoryCourse()
        val blankSummary = AcademicCalculator.summarizeCourseScore(blank, defaultCutoffs)
        assertFalse(blankSummary.hasAnyComponentEntered)
        assertFalse(blankSummary.isAllComponentsFilled)
        assertEquals("Target: A+", blankSummary.formatTargetGradeReadout(GradeLetter.A_PLUS, defaultCutoffs))
        assertEquals("Target: A", blankSummary.formatTargetGradeReadout(GradeLetter.A, defaultCutoffs))
        assertEquals("Target: B", blankSummary.formatTargetGradeReadout(GradeLetter.B, defaultCutoffs))
        assertEquals("Target: C", blankSummary.formatTargetGradeReadout(GradeLetter.C, defaultCutoffs))
        assertEquals("Target: D", blankSummary.formatTargetGradeReadout(GradeLetter.D, defaultCutoffs))

        // State 4: Mid-Sem 20/25 filled, others blank -> remaining max = 75, max possible = 95
        val partialReachable = theoryCourse(midSem = 20f)
        val partialSummary = AcademicCalculator.summarizeCourseScore(partialReachable, defaultCutoffs)
        assertTrue(partialSummary.hasAnyComponentEntered)
        assertFalse(partialSummary.isAllComponentsFilled)
        assertEquals("70 marks needed for A+", partialSummary.formatTargetGradeReadout(GradeLetter.A_PLUS, defaultCutoffs))
        assertEquals("60 marks needed for A", partialSummary.formatTargetGradeReadout(GradeLetter.A, defaultCutoffs))

        // State 4: Mid-Sem 10/25 filled, others blank -> remaining max = 75, max possible = 85 (A+ unreachable)
        val partialUnreachable = theoryCourse(midSem = 10f)
        val unreachableSummary = AcademicCalculator.summarizeCourseScore(partialUnreachable, defaultCutoffs)
        assertEquals("Not reachable for A+", unreachableSummary.formatTargetGradeReadout(GradeLetter.A_PLUS, defaultCutoffs))
        assertEquals("70 marks needed for A", unreachableSummary.formatTargetGradeReadout(GradeLetter.A, defaultCutoffs))

        // State 4: End-Sem entered while an internal component is still blank -> NEVER show final grade
        val endSemOnly = theoryCourse(midSem = 24f, quiz1 = 10f, quiz2 = 10f, assignment = 0f, endSem = 41f)
        val endSemOnlySummary = AcademicCalculator.summarizeCourseScore(endSemOnly, defaultCutoffs)
        assertTrue(endSemOnlySummary.hasEndSemEntered)
        assertFalse(endSemOnlySummary.allInternalsEntered)
        assertFalse(endSemOnlySummary.isAllComponentsFilled)
        assertEquals("5 marks needed for A+", endSemOnlySummary.formatTargetGradeReadout(GradeLetter.A_PLUS, defaultCutoffs))
    }

    @Test
    fun targetGradeReadoutShowsEndSemRequirementInState3AndFinalInState2() {
        // State 3: all internals filled and End-Sem blank
        val allInternalsFilled = theoryCourse(midSem = 24f, quiz1 = 10f, quiz2 = 10f, assignment = 5f, endSem = 0f)
        val filledSummary = AcademicCalculator.summarizeCourseScore(allInternalsFilled, defaultCutoffs)
        assertTrue(filledSummary.allInternalsEntered)
        assertFalse(filledSummary.hasEndSemEntered)
        assertFalse(filledSummary.isAllComponentsFilled)
        assertEquals("Need 41/50 in End-Sem for A+", filledSummary.formatTargetGradeReadout(GradeLetter.A_PLUS, defaultCutoffs))
        assertEquals("Need 21/50 in End-Sem for B", filledSummary.formatTargetGradeReadout(GradeLetter.B, defaultCutoffs))

        // State 3: full internals (50/50) already meets D (cutoff 50)
        val fullInternals = theoryCourse(midSem = 25f, quiz1 = 10f, quiz2 = 10f, assignment = 5f, endSem = 0f)
        val fullInternalsSummary = AcademicCalculator.summarizeCourseScore(fullInternals, defaultCutoffs)
        assertEquals("Target already met in End-Sem", fullInternalsSummary.formatTargetGradeReadout(GradeLetter.D, defaultCutoffs))

        // State 4: one internal still missing
        val oneMissing = theoryCourse(midSem = 24f, quiz1 = 10f, quiz2 = 10f, assignment = 0f, endSem = 0f)
        val oneMissingSummary = AcademicCalculator.summarizeCourseScore(oneMissing, defaultCutoffs)
        assertEquals("46 marks needed for A+", oneMissingSummary.formatTargetGradeReadout(GradeLetter.A_PLUS, defaultCutoffs))

        // State 3: Lab with internal filled and End-Sem blank
        val labFilled = CourseEntity(
            id = 2L,
            semesterId = 1L,
            code = "CS101L",
            name = "Algorithms Lab",
            credits = 2.0,
            isLab = true,
            midSem = 52f,
            endSem = 0f
        )
        val labSummary = AcademicCalculator.summarizeCourseScore(labFilled, defaultCutoffs)
        assertEquals("Need 38/40 in End-Sem for A+", labSummary.formatTargetGradeReadout(GradeLetter.A_PLUS, defaultCutoffs))

        // State 2: Finalized (all internals + End-Sem entered) -> final grade message
        val finalized = theoryCourse(midSem = 24f, quiz1 = 10f, quiz2 = 10f, assignment = 5f, endSem = 42f)
        val finalizedSummary = AcademicCalculator.summarizeCourseScore(finalized, defaultCutoffs)
        assertTrue(finalizedSummary.isAllComponentsFilled)
        assertEquals("Final grade: A+ (91%)", finalizedSummary.formatTargetGradeReadout(GradeLetter.A_PLUS, defaultCutoffs))
    }

    @Test
    fun labSixtyFortyFollowsAllFourStatesAndUnreachableTargets() {
        fun labCourse(internal: Float = 0f, endSem: Float = 0f) = CourseEntity(
            id = 10L,
            semesterId = 1L,
            code = "CS101L",
            name = "Algorithms Lab",
            credits = 2.0,
            isLab = true,
            midSem = internal,
            endSem = endSem
        )

        // State 1: 0 components entered -> Target only
        val blank = AcademicCalculator.summarizeCourseScore(labCourse(), defaultCutoffs)
        assertFalse(blank.hasAnyComponentEntered)
        assertFalse(blank.isAllComponentsFilled)
        assertEquals("Target: A+", blank.formatTargetGradeReadout(GradeLetter.A_PLUS, defaultCutoffs))

        // State 2: both internal + End-Sem Lab filled -> Final grade
        val complete = AcademicCalculator.summarizeCourseScore(labCourse(internal = 54f, endSem = 37f), defaultCutoffs)
        assertTrue(complete.hasAnyComponentEntered)
        assertTrue(complete.isAllComponentsFilled)
        assertEquals("Final grade: A+ (91%)", complete.formatTargetGradeReadout(GradeLetter.A_PLUS, defaultCutoffs))

        // State 3: internal filled, End-Sem Lab blank -> End-Sem requirement / met / unreachable
        val state3Reachable = AcademicCalculator.summarizeCourseScore(labCourse(internal = 52f, endSem = 0f), defaultCutoffs)
        assertTrue(state3Reachable.allInternalsEntered)
        assertFalse(state3Reachable.hasEndSemEntered)
        assertEquals("Need 38/40 in End-Sem for A+", state3Reachable.formatTargetGradeReadout(GradeLetter.A_PLUS, defaultCutoffs))
        assertEquals("Target already met in End-Sem", state3Reachable.formatTargetGradeReadout(GradeLetter.D, defaultCutoffs))

        val state3Unreachable = AcademicCalculator.summarizeCourseScore(labCourse(internal = 45f, endSem = 0f), defaultCutoffs)
        assertEquals("Not reachable for A+", state3Unreachable.formatTargetGradeReadout(GradeLetter.A_PLUS, defaultCutoffs))

        // State 4: End-Sem Lab filled while internal lab field is still blank -> NEVER final grade
        val state4EndSemOnly = AcademicCalculator.summarizeCourseScore(labCourse(internal = 0f, endSem = 35f), defaultCutoffs)
        assertTrue(state4EndSemOnly.hasEndSemEntered)
        assertFalse(state4EndSemOnly.allInternalsEntered)
        assertFalse(state4EndSemOnly.isAllComponentsFilled)
        assertEquals("55 marks needed for A+", state4EndSemOnly.formatTargetGradeReadout(GradeLetter.A_PLUS, defaultCutoffs))

        val state4EndSemUnreachable = AcademicCalculator.summarizeCourseScore(labCourse(internal = 0f, endSem = 20f), defaultCutoffs)
        assertEquals("Not reachable for A+", state4EndSemUnreachable.formatTargetGradeReadout(GradeLetter.A_PLUS, defaultCutoffs))
    }

    @Test
    fun synchronousScoreInputGuardrailEnforcesMaxAndDecimalRules() {
        // Valid entries for Theory (25, 50) and Lab (60, 40)
        assertTrue(isValidScoreInput("", 60f))
        assertTrue(isValidScoreInput("0", 60f))
        assertTrue(isValidScoreInput("59.5", 60f))
        assertTrue(isValidScoreInput("60", 60f))
        assertTrue(isValidScoreInput("40.0", 40f))
        assertTrue(isValidScoreInput("24.5", 25f))

        // Reject over-max, negative, >1 decimal place, non-numeric, and leading dot
        assertFalse(isValidScoreInput("60.1", 60f))
        assertFalse(isValidScoreInput("10999999", 10f))
        assertFalse(isValidScoreInput("50555555", 50f))
        assertFalse(isValidScoreInput("-5", 40f))
        assertFalse(isValidScoreInput("12.34", 40f))
        assertFalse(isValidScoreInput("12a", 40f))
        assertFalse(isValidScoreInput(".5", 40f))
    }
}
