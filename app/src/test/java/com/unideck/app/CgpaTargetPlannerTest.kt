package com.unideck.app

import com.unideck.app.domain.AcademicCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CgpaTargetPlannerTest {

    @Test
    fun maxReachableCgpa_defaultsToTenWhenTotalCreditsAreZero() {
        val result = AcademicCalculator.computeMaxReachableCgpa(
            earnedGradePoints = 0.0,
            completedCredits = 0.0,
            nextCredits = 0.0
        )
        assertEquals(10.0, result, 1e-9)
    }

    @Test
    fun sliderAtMaxReachable_requiresAtMostTenSgpa_andExactMaxRequiresTen() {
        val earnedPoints = 160.0 // e.g., 8.0 CGPA over 20 credits
        val completedCredits = 20.0
        val nextCredits = 20.0

        val exactMax = AcademicCalculator.computeMaxReachableCgpa(earnedPoints, completedCredits, nextCredits)
        assertEquals(9.0, exactMax, 1e-9)

        val requiredAtExactMax = AcademicCalculator.computeClampedRequiredNextSgpa(
            earnedGradePoints = earnedPoints,
            completedCredits = completedCredits,
            targetCgpa = exactMax,
            nextCredits = nextCredits
        )!!
        assertEquals(10.0, requiredAtExactMax, 1e-9)

        val flooredMax = AcademicCalculator.floorCgpaToTwoDecimals(exactMax)
        val requiredAtFlooredMax = AcademicCalculator.computeClampedRequiredNextSgpa(
            earnedGradePoints = earnedPoints,
            completedCredits = completedCredits,
            targetCgpa = flooredMax,
            nextCredits = nextCredits
        )!!
        assertTrue(requiredAtFlooredMax <= 10.0)
    }

    @Test
    fun loweringNextSemCredits_clampsTargetCgpaDownToNewMax() {
        val earnedPoints = 160.0
        val completedCredits = 20.0

        val maxWith24Cr = AcademicCalculator.floorCgpaToTwoDecimals(
            AcademicCalculator.computeMaxReachableCgpa(earnedPoints, completedCredits, 24.0)
        )
        val targetCgpa = maxWith24Cr // 9.09

        val maxWith10Cr = AcademicCalculator.floorCgpaToTwoDecimals(
            AcademicCalculator.computeMaxReachableCgpa(earnedPoints, completedCredits, 10.0)
        )
        assertTrue(maxWith10Cr < targetCgpa)

        val clampedTarget = targetCgpa.coerceAtMost(maxWith10Cr)
        assertEquals(maxWith10Cr, clampedTarget, 1e-9)

        val required = AcademicCalculator.computeClampedRequiredNextSgpa(
            earnedGradePoints = earnedPoints,
            completedCredits = completedCredits,
            targetCgpa = clampedTarget,
            nextCredits = 10.0
        )!!
        assertTrue(required in 0.0..10.0)
    }

    @Test
    fun alreadyMetTarget_clampsRequiredSgpaToZero() {
        val earnedPoints = 360.0 // 9.0 CGPA over 40 credits
        val completedCredits = 40.0
        val nextCredits = 20.0

        val required = AcademicCalculator.computeClampedRequiredNextSgpa(
            earnedGradePoints = earnedPoints,
            completedCredits = completedCredits,
            targetCgpa = 5.0,
            nextCredits = nextCredits
        )!!
        assertEquals(0.0, required, 1e-9)
    }
}
