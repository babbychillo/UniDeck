package com.unideck.app

import com.unideck.app.data.local.ComponentType
import com.unideck.app.domain.timetableimport.AiTimetableImportParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AiTimetableImportParserTest {

    @Test
    fun `parses fenced JSON with conversational text, trailing commas, and missing course`() {
        val raw = """
            Sure! Here is your extracted timetable:
            ```json
            {
              "semesterName": "Sem III",
              "courses": [
                {
                  "code": "MN25201",
                  "title": "Personality Development",
                  "shortName": "PD",
                  "credits": 3,
                  "type": "THEORY",
                },
              ],
              "slots": [
                {
                  "day": "Monday",
                  "startTime": "8.50",
                  "endTime": "09:40",
                  "courseCode": "MN25201",
                  "room": "FR1",
                  "component": "LECTURE",
                },
                {
                  "day": "TUE",
                  "startTime": "14:00",
                  "endTime": "16:00",
                  "courseCode": "CS2099",
                  "room": "",
                  "component": "LAB",
                },
              ],
            }
            ```
            Let me know if you need anything else!
        """.trimIndent()

        val result = AiTimetableImportParser.parse(raw).getOrThrow()
        assertEquals("Sem III", result.suggestedSemesterName)
        assertEquals(2, result.courses.size)
        assertEquals(2, result.slots.size)

        val autoCourse = result.courses.first { it.code == "CS2099" }
        assertTrue(autoCourse.needsReview)
        assertTrue(autoCourse.isLab)

        val monSlot = result.slots.first { it.dayOfWeek == 1 }
        assertEquals(8 * 60 + 50, monSlot.startTime)
        assertEquals(9 * 60 + 40, monSlot.endTime)
        assertEquals(ComponentType.LECTURE, monSlot.componentType)
    }

    @Test
    fun `preserves zero credit courses, shortName, and instructor on courses and slots`() {
        val raw = """
            ```json
            {
              "semesterName": "Semester 4",
              "courses": [
                {
                  "code": "SUB101",
                  "title": "Course Title Example",
                  "shortName": "CTE",
                  "instructor": "Prof. A. Example",
                  "credits": 0,
                  "type": "THEORY"
                }
              ],
              "slots": [
                {
                  "day": "MONDAY",
                  "startTime": "09:00",
                  "endTime": "09:50",
                  "courseCode": "SUB101",
                  "room": "R101",
                  "instructor": "Prof. B. Override",
                  "component": "LECTURE"
                }
              ]
            }
            ```
        """.trimIndent()

        val result = AiTimetableImportParser.parse(raw).getOrThrow()
        assertEquals(1, result.courses.size)
        val course = result.courses.first()
        assertEquals(0.0, course.credits, 0.001)
        assertEquals("CTE", course.shortName)
        assertEquals("Prof. A. Example", course.instructor)
        assertTrue(!course.needsReview)

        val slot = result.slots.first()
        assertEquals("Prof. B. Override", slot.instructor)
    }

    @Test
    fun `returns failure on invalid non-json input`() {
        val res = AiTimetableImportParser.parse("Hello, I couldn't read that image.")
        assertTrue(res.isFailure)
    }
}
