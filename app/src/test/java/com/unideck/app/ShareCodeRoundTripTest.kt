package com.unideck.app

import com.unideck.app.backup.BackupManager
import com.unideck.app.data.local.ClassScheduleEntity
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.ui.components.encodeQrBitMatrix
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareCodeRoundTripTest {

    @Test
    fun `encode and decode shared timetable code round-trips cleanly`() {
        val semester = SemesterEntity(id = 1L, name = "Spring 2026", startDateEpochDay = 20460L, endDateEpochDay = 20580L)
        val courses = listOf(
            CourseEntity(id = 10L, semesterId = 1L, code = "CS204", name = "Data Structures", credits = 4.0, professorName = "Dr. Rao"),
            CourseEntity(id = 11L, semesterId = 1L, code = "MA201", name = "Discrete Math", credits = 3.0, professorName = "Dr. Sen")
        )
        val schedules = listOf(
            ClassScheduleEntity(id = 100L, semesterId = 1L, courseId = 10L, dayOfWeek = 1, startTime = 540, endTime = 600, roomNumber = "B-204"),
            ClassScheduleEntity(id = 101L, semesterId = 1L, courseId = 11L, dayOfWeek = 3, startTime = 660, endTime = 720, roomNumber = "A-101")
        )

        val payload = BackupManager.buildSharedTimetablePayload(
            semester = semester,
            courses = courses,
            schedules = schedules
        )
        val code = BackupManager.encodeSharedTimetableCode(payload)
        assertTrue(code.startsWith(BackupManager.SHARE_CODE_PREFIX))

        val decoded = BackupManager.decodeSharedTimetableCode(code).getOrThrow()
        assertEquals("Spring 2026", decoded.payload.semester.name)
        assertEquals(2, decoded.payload.courses.size)
        assertEquals(2, decoded.payload.schedules.size)

        val matrix = encodeQrBitMatrix(code)
        assertNotNull(matrix)
        assertTrue(matrix!!.width > 20)

        // Verify backward compatibility with legacy v1 full-object UNIDECK1 JSON
        val legacyJson = BackupManager.encodeSharedTimetableJson(payload)
        val legacyDecoded = BackupManager.decodeSharedTimetableCode(legacyJson).getOrThrow()
        assertEquals("Spring 2026", legacyDecoded.payload.semester.name)
        assertEquals(2, legacyDecoded.payload.courses.size)
        assertEquals(2, legacyDecoded.payload.schedules.size)
    }
}
