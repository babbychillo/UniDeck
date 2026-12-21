package com.unideck.app

import com.unideck.app.backup.BackupManager
import com.unideck.app.backup.PendingBackupImport
import com.unideck.app.data.local.ClassScheduleEntity
import com.unideck.app.data.local.ComponentType
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.ExamDateEntity
import com.unideck.app.data.local.ExamType
import com.unideck.app.data.local.HolidayEntity
import com.unideck.app.data.local.OneOffClassEntity
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.domain.SyllabusCodec
import com.unideck.app.domain.SyllabusExamTag
import com.unideck.app.domain.SyllabusModule
import com.unideck.app.domain.SyllabusTopic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MultiSemesterShareBundleTest {

    private val sem1 = SemesterEntity(
        id = 1L,
        name = "Sem 1",
        isCurrent = false,
        startDateEpochDay = 20000L,
        endDateEpochDay = 20120L
    )

    private val sem2 = SemesterEntity(
        id = 2L,
        name = "Sem 2",
        isCurrent = true,
        startDateEpochDay = 20150L,
        endDateEpochDay = 20270L
    )

    private val sampleSyllabusJson = SyllabusCodec.encode(
        listOf(
            SyllabusModule(
                id = "m1",
                title = "Module 1",
                examTags = listOf(SyllabusExamTag.MID_SEM),
                topics = listOf(SyllabusTopic(id = "t1", text = "Intro"))
            )
        )
    )

    private val courses = listOf(
        CourseEntity(
            id = 10L,
            semesterId = 1L,
            code = "CS101",
            name = "Intro to Computing",
            shortName = "IC",
            professorName = "Dr. A",
            instructor = "Dr. A",
            credits = 0.0,
            isLab = false,
            syllabusJson = sampleSyllabusJson
        ),
        CourseEntity(
            id = 20L,
            semesterId = 2L,
            code = "CS201",
            name = "Data Structures",
            shortName = "DSA",
            professorName = "Dr. B",
            instructor = "Dr. B",
            credits = 4.0,
            isLab = false,
            syllabusJson = null
        )
    )

    private val schedules = listOf(
        ClassScheduleEntity(
            id = 100L,
            courseId = 10L,
            semesterId = 1L,
            dayOfWeek = 1,
            startTime = 540,
            endTime = 600,
            roomNumber = "LH1",
            instructor = "Dr. A",
            componentType = ComponentType.LECTURE,
            weight = 1
        ),
        ClassScheduleEntity(
            id = 200L,
            courseId = 20L,
            semesterId = 2L,
            dayOfWeek = 3,
            startTime = 600,
            endTime = 660,
            roomNumber = "LH2",
            instructor = "Dr. B",
            componentType = ComponentType.LECTURE,
            weight = 1
        )
    )

    private val exams = listOf(
        ExamDateEntity(
            id = 300L,
            semesterId = 1L,
            startDateEpochDay = 20050L,
            endDateEpochDay = 20055L,
            type = ExamType.MID_SEM.name,
            label = "Sem 1 Mid"
        ),
        ExamDateEntity(
            id = 400L,
            semesterId = 2L,
            startDateEpochDay = 20200L,
            endDateEpochDay = 20205L,
            type = ExamType.END_SEM.name,
            label = "Sem 2 End"
        )
    )

    private val oneOffs = listOf(
        OneOffClassEntity(
            id = 500L,
            courseId = 10L,
            semesterId = 1L,
            dateEpochDay = 20010L,
            startTime = 780,
            endTime = 840,
            roomNumber = "R1",
            instructor = "TA 1",
            componentType = ComponentType.TUTORIAL,
            attendanceLogId = 999L,
            note = "Extra session"
        ),
        OneOffClassEntity(
            id = 600L,
            courseId = 20L,
            semesterId = 2L,
            dateEpochDay = 20160L,
            startTime = 840,
            endTime = 900,
            roomNumber = "R2",
            instructor = "Dr. B",
            componentType = ComponentType.LECTURE,
            attendanceLogId = null,
            note = "Make-up lecture"
        )
    )

    private val holidays = listOf(
        HolidayEntity(
            id = 700L,
            semesterId = 1L,
            dateEpochDay = 20020L,
            name = "Mid Break"
        ),
        // Global holiday stored under sem1's semesterId but falling within sem2's date range
        HolidayEntity(
            id = 701L,
            semesterId = 1L,
            dateEpochDay = 20180L,
            name = "Republic Day"
        ),
        HolidayEntity(
            id = 702L,
            semesterId = 2L,
            dateEpochDay = 20180L,
            name = " "
        )
    )

    @Test
    fun singleSemesterExport_remainsBackwardCompatible_andParsesAsTimetableShare() {
        val payload = BackupManager.buildSharedTimetablePayload(
            semester = sem1,
            courses = courses,
            schedules = schedules,
            examDates = exams,
            holidays = holidays,
            exportedAtEpochMs = 123456L,
            includeSyllabi = true
        )
        val encoded = BackupManager.encodeSharedTimetableJson(payload)
        val parsed = BackupManager.parseAndValidateImportJson(encoded).getOrThrow()

        assertTrue(parsed is PendingBackupImport.TimetableShare)
        val single = parsed as PendingBackupImport.TimetableShare
        assertEquals(2, single.payload.version)
        assertEquals("Sem 1", single.semesterName)
        assertEquals(1, single.courseCount)
        assertEquals(1, single.slotCount)
        assertEquals(1, single.examDateCount)
        assertEquals(2, single.holidayCount)
        assertEquals("Mid Break", single.payload.holidays[0].name)
        assertEquals(20020L, single.payload.holidays[0].dateEpochDay)
        assertEquals("Republic Day", single.payload.holidays[1].name)
        assertEquals(20180L, single.payload.holidays[1].dateEpochDay)
        assertEquals(1, single.syllabusCount)
        assertEquals(0.0, single.payload.courses.first().credits, 0.0)
        assertEquals("IC", single.payload.courses.first().shortName)
        assertEquals("Dr. A", single.payload.courses.first().instructor)
    }

    @Test
    fun legacyV2SingleSemesterJson_withoutOneOffClasses_parsesCleanly() {
        val legacyJson = """
            {
              "type": "TIMETABLE_SHARE",
              "version": 2,
              "semester": { "name": "Fall 2025" },
              "courses": [
                { "localId": 1, "code": "MA101", "name": "Calculus", "credits": 0.0 }
              ],
              "schedules": [
                { "courseLocalId": 1, "dayOfWeek": 1, "startTime": 540, "endTime": 600 }
              ],
              "examDates": []
            }
        """.trimIndent()

        val parsed = BackupManager.parseAndValidateImportJson(legacyJson).getOrThrow()
        assertTrue(parsed is PendingBackupImport.TimetableShare)
        val single = parsed as PendingBackupImport.TimetableShare
        assertEquals("Fall 2025", single.semesterName)
        assertEquals(1, single.courseCount)
        assertEquals(0, single.holidayCount)
        assertEquals(0.0, single.payload.courses.first().credits, 0.0)
        assertNull(single.payload.courses.first().shortName)
    }

    @Test
    fun multiSemesterExport_preservesSeparatePartitionsAndRoundTrips() {
        val payload = BackupManager.buildSharedMultiTimetablePayload(
            semesters = listOf(sem1, sem2),
            courses = courses,
            schedules = schedules,
            examDates = exams,
            oneOffClasses = oneOffs,
            holidays = holidays,
            bundleLabel = "All Semesters (2)",
            exportedAtEpochMs = 999999L,
            includeSyllabi = true
        )
        assertEquals(BackupManager.SCHEMA_VERSION_MULTI_TIMETABLE_SHARE, payload.schemaVersion)
        assertEquals(BackupManager.SCHEMA_VERSION_MULTI_TIMETABLE_SHARE, payload.version)

        val encoded = BackupManager.encodeSharedMultiTimetableJson(payload)
        val parsed = BackupManager.parseAndValidateImportJson(encoded).getOrThrow()

        assertTrue(parsed is PendingBackupImport.MultiTimetableShare)
        val multi = parsed as PendingBackupImport.MultiTimetableShare
        assertEquals(2, multi.semesterCount)
        assertEquals(2, multi.courseCount)
        assertEquals(2, multi.slotCount)
        assertEquals(2, multi.examDateCount)
        assertEquals(2, multi.oneOffCount)
        assertEquals(3, multi.holidayCount)
        assertEquals(1, multi.syllabusCount)
        assertEquals("All Semesters (2)", multi.bundleLabel)

        val first = multi.payload.semesters[0]
        assertEquals("Sem 1", first.semester.name)
        assertEquals(20000L, first.semester.startDateEpochDay)
        assertEquals(10L, first.courses.single().localId)
        assertEquals(10L, first.schedules.single().courseLocalId)
        assertEquals(10L, first.oneOffClasses.single().courseLocalId)
        assertEquals("Sem 1 Mid", first.examDates.single().label)
        assertEquals(2, first.holidayCount)
        assertEquals(1, first.syllabusCount)
        assertEquals(0.0, first.courses.single().credits, 0.0)
        assertEquals("IC", first.courses.single().shortName)
        assertEquals("Dr. A", first.courses.single().instructor)

        val second = multi.payload.semesters[1]
        assertEquals("Sem 2", second.semester.name)
        assertEquals(20150L, second.semester.startDateEpochDay)
        assertEquals(20L, second.courses.single().localId)
        assertEquals(20L, second.schedules.single().courseLocalId)
        assertEquals(20L, second.oneOffClasses.single().courseLocalId)
        assertEquals("Sem 2 End", second.examDates.single().label)
        assertEquals(1, second.holidayCount)
        assertEquals("Republic Day", second.holidays.single().name)
        assertEquals(20180L, second.holidays.single().dateEpochDay)
        assertEquals(0, second.syllabusCount)
        assertEquals("DSA", second.courses.single().shortName)
        assertEquals("Dr. B", second.courses.single().instructor)
    }

    @Test
    fun multiSemesterExport_stripsSyllabiWhenDisabled() {
        val payload = BackupManager.buildSharedMultiTimetablePayload(
            semesters = listOf(sem1, sem2),
            courses = courses,
            schedules = schedules,
            includeSyllabi = false
        )
        assertTrue(payload.semesters.all { bundle -> bundle.courses.all { it.syllabusModules.isEmpty() } })
    }

    @Test
    fun parseAndValidateImportJson_rejectsEmptyMultiSemesterBundle() {
        val emptyBundleJson = """
            {
              "type": "TIMETABLE_SHARE",
              "version": 3,
              "schemaVersion": 3,
              "semesters": []
            }
        """.trimIndent()
        assertTrue(BackupManager.parseAndValidateImportJson(emptyBundleJson).isFailure)
    }

    @Test
    fun parseAndValidateImportJson_rejectsUnnamedSemesterInMultiBundle() {
        val unnamedJson = """
            {
              "type": "TIMETABLE_SHARE",
              "version": 3,
              "schemaVersion": 3,
              "semesters": [
                { "semester": { "name": "   " }, "courses": [], "schedules": [] }
              ]
            }
        """.trimIndent()
        assertTrue(BackupManager.parseAndValidateImportJson(unnamedJson).isFailure)
    }
}
