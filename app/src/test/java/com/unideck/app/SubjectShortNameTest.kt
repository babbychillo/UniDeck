package com.unideck.app

import com.unideck.app.backup.BackupManager
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.domain.SubjectNameFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SubjectShortNameTest {

    @Test
    fun resolveDisplayShortName_prefersTrimmedCustomShortName() {
        val result = SubjectNameFormatter.resolveDisplayShortName(
            shortName = "  OS  ",
            courseName = "Operating Systems and Architecture",
            fallbackCode = "CS301"
        )
        assertEquals("OS", result)
    }

    @Test
    fun resolveDisplayShortName_fallsBackToAutoShortNameWhenBlankOrNull() {
        val expected = SubjectNameFormatter.toShortName("Database Management Systems")

        assertEquals(
            expected,
            SubjectNameFormatter.resolveDisplayShortName(
                shortName = null,
                courseName = "Database Management Systems",
                fallbackCode = "CS302"
            )
        )
        assertEquals(
            expected,
            SubjectNameFormatter.resolveDisplayShortName(
                shortName = "   ",
                courseName = "Database Management Systems",
                fallbackCode = "CS302"
            )
        )
    }

    @Test
    fun resolveDisplayShortName_fallsBackToCodeWhenNamesAreBlank() {
        val result = SubjectNameFormatter.resolveDisplayShortName(
            shortName = " ",
            courseName = "",
            fallbackCode = "CS401"
        )
        assertEquals("CS401", result)
    }

    @Test
    fun courseBackupJson_roundTripsShortName_andDefaultsToNullForLegacyJson() {
        val course = CourseEntity(
            id = 1L,
            semesterId = 2L,
            code = "CS301",
            name = "Operating Systems",
            shortName = "OS"
        )
        val encoded = BackupManager.json.encodeToString(CourseEntity.serializer(), course)
        val decoded = BackupManager.json.decodeFromString(CourseEntity.serializer(), encoded)
        assertEquals("OS", decoded.shortName)

        val legacyJson = """
            {
              "id": 1,
              "semesterId": 2,
              "code": "CS301",
              "name": "Operating Systems"
            }
        """.trimIndent()
        val legacyDecoded = BackupManager.json.decodeFromString(CourseEntity.serializer(), legacyJson)
        assertNull(legacyDecoded.shortName)
    }
}
