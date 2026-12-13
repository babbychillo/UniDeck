package com.unideck.app

import com.unideck.app.data.local.ComponentType
import com.unideck.app.domain.TimetableImportParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimetableImportParserTest {

    @Test
    fun parseCsv_parsesTemplateRowsAndIgnoresHeaderAndInvalidRows() {
        val csv = """
            day,start_time,end_time,course_code,room,type
            Mon,09:00,10:00,cs301,LH-101,LECTURE
            Tue,2:00 PM,4:00 PM,CS302L,Lab-3,LAB
            Wednesday,11:00,12:00,MA201,Room-204,TUTORIAL
            BadDay,09:00,10:00,XX101,R1,LECTURE
            Fri,12:00,11:00,XX102,R2,LECTURE
        """.trimIndent()

        val slots = TimetableImportParser.parseCsv(csv)
        assertEquals(3, slots.size)

        assertEquals(1, slots[0].dayOfWeek)
        assertEquals(9 * 60, slots[0].startTime)
        assertEquals(10 * 60, slots[0].endTime)
        assertEquals("CS301", slots[0].courseCode)
        assertEquals("LH-101", slots[0].roomNumber)
        assertEquals(ComponentType.LECTURE, slots[0].componentType)

        assertEquals(2, slots[1].dayOfWeek)
        assertEquals(14 * 60, slots[1].startTime)
        assertEquals(16 * 60, slots[1].endTime)
        assertEquals("CS302L", slots[1].courseCode)
        assertEquals(ComponentType.LAB, slots[1].componentType)

        assertEquals(3, slots[2].dayOfWeek)
        assertEquals(ComponentType.TUTORIAL, slots[2].componentType)
    }

    @Test
    fun parseOcrText_extractsDayTimeCourseRoomAndType() {
        val ocr = """
            Monday
            09:00 - 10:00 CS301 LH-101
            Tuesday
            14:00 - 16:00 CS302L Lab-2 Practical
        """.trimIndent()

        val slots = TimetableImportParser.parseOcrText(ocr)
        assertEquals(2, slots.size)
        assertEquals(1, slots[0].dayOfWeek)
        assertEquals("CS301", slots[0].courseCode)
        assertEquals("LH-101", slots[0].roomNumber)
        assertEquals(ComponentType.LECTURE, slots[0].componentType)

        assertEquals(2, slots[1].dayOfWeek)
        assertEquals("CS302L", slots[1].courseCode)
        assertEquals(ComponentType.LAB, slots[1].componentType)
    }

    @Test
    fun sampleCsvTemplate_roundTripsCleanly() {
        val parsed = TimetableImportParser.parseCsv(TimetableImportParser.sampleCsvTemplate())
        assertTrue(parsed.size == 3)
    }
}
