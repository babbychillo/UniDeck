package com.unideck.app

import com.unideck.app.domain.sanitizeAndClampMarksInput
import org.junit.Assert.assertEquals
import org.junit.Test

class MarksInputSanitizerTest {

    @Test
    fun overflow_liveClampsToFormattedMaxMarks() {
        assertEquals("25", sanitizeAndClampMarksInput("36", 25.0))
        assertEquals("10", sanitizeAndClampMarksInput("999", 10.0))
        assertEquals("25", sanitizeAndClampMarksInput("25.5", 25.0))
        assertEquals("25", sanitizeAndClampMarksInput("36.", 25.0))
    }

    @Test
    fun validWholeAndPartialDecimalInputs_arePreserved() {
        assertEquals("24", sanitizeAndClampMarksInput("24", 25.0))
        assertEquals("24.5", sanitizeAndClampMarksInput("24.5", 25.0))
        assertEquals("24.", sanitizeAndClampMarksInput("24.", 25.0))
        assertEquals("0.", sanitizeAndClampMarksInput("0.", 25.0))
        assertEquals(".", sanitizeAndClampMarksInput(".", 25.0))
        assertEquals("", sanitizeAndClampMarksInput("", 25.0))
        assertEquals("12.34", sanitizeAndClampMarksInput("12.345", 25.0))
    }

    @Test
    fun fractionalMaxMarks_keepsDecimalWhenClamping() {
        assertEquals("12.5", sanitizeAndClampMarksInput("12.8", 12.5))
        assertEquals("12.5", sanitizeAndClampMarksInput("99", 12.5))
        assertEquals("7.25", sanitizeAndClampMarksInput("7.5", 7.25))
    }

    @Test
    fun invalidCharactersAndDuplicateDots_areSanitized() {
        assertEquals("12.3", sanitizeAndClampMarksInput("12..3", 25.0))
        assertEquals("12", sanitizeAndClampMarksInput("12a", 25.0))
        assertEquals("12.34", sanitizeAndClampMarksInput("12.3.4", 25.0))
        assertEquals("", sanitizeAndClampMarksInput("abc", 25.0))
    }
}
