package com.unideck.app

import com.unideck.app.ui.components.shouldGradeBadgeShine
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GradeBadgeShineTest {

    @Test
    fun `A plus and A always shine regardless of targetGrade`() {
        assertTrue(shouldGradeBadgeShine("A+", null))
        assertTrue(shouldGradeBadgeShine("A", null))
        assertTrue(shouldGradeBadgeShine(" a+ ", "A+"))
        assertTrue(shouldGradeBadgeShine("a", "A+"))
        assertTrue(shouldGradeBadgeShine("A", "A_PLUS"))
        assertTrue(shouldGradeBadgeShine("A+", "B"))
        assertTrue(shouldGradeBadgeShine("A", "E"))
    }

    @Test
    fun `F and unrecognized grades never shine`() {
        assertFalse(shouldGradeBadgeShine("F", null))
        assertFalse(shouldGradeBadgeShine("F", "E"))
        assertFalse(shouldGradeBadgeShine(" f ", "B"))
        assertFalse(shouldGradeBadgeShine("--", null))
        assertFalse(shouldGradeBadgeShine("—", "E"))
        assertFalse(shouldGradeBadgeShine("", "B"))
        assertFalse(shouldGradeBadgeShine("X", "E"))
    }

    @Test
    fun `B C D E shine only when targetGrade is in B to E and met or exceeded`() {
        for (grade in listOf("B", "C", "D", "E")) {
            assertFalse(shouldGradeBadgeShine(grade, null))
            assertFalse(shouldGradeBadgeShine(grade, "A"))
            assertFalse(shouldGradeBadgeShine(grade, "A+"))
            assertFalse(shouldGradeBadgeShine(grade, "A_PLUS"))
            assertFalse(shouldGradeBadgeShine(grade, "F"))
        }

        assertTrue(shouldGradeBadgeShine("B", "B"))
        assertTrue(shouldGradeBadgeShine("B", "C"))
        assertTrue(shouldGradeBadgeShine("B", "E"))

        assertFalse(shouldGradeBadgeShine("C", "B"))
        assertTrue(shouldGradeBadgeShine("C", "C"))
        assertTrue(shouldGradeBadgeShine("C", "D"))

        assertFalse(shouldGradeBadgeShine("D", "C"))
        assertTrue(shouldGradeBadgeShine("D", "D"))
        assertTrue(shouldGradeBadgeShine("D", "E"))

        assertFalse(shouldGradeBadgeShine("E", "D"))
        assertTrue(shouldGradeBadgeShine("E", "E"))
        assertTrue(shouldGradeBadgeShine(" e ", " e "))
    }
}
