package com.unideck.app

import com.unideck.app.backup.BackupManager
import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.ClassScheduleEntity
import com.unideck.app.data.local.ComponentType
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.OneOffClassEntity
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.data.local.withUpdatedComponentScore
import com.unideck.app.data.prefs.GradeCutoffs
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.domain.ExamPaperCodec
import com.unideck.app.domain.timetableimport.AiTimetableImportParser
import com.unideck.app.notifications.ReminderScheduler
import com.unideck.app.ui.RemainingClassStatus
import com.unideck.app.ui.UniDeckViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class MediumSeverityFixesTest {

    @Test
    fun `remaining classes and skip budget exclude future cancelled classes while keeping them visible`() {
        val today = LocalDate.of(2026, 12, 7) // Monday
        val nextMonday = today.plusDays(7) // Dec 14
        val sem = SemesterEntity(
            id = 1L, name = "Sem 1", isCurrent = true,
            startDateEpochDay = today.toEpochDay(),
            endDateEpochDay = nextMonday.toEpochDay()
        )
        val course = CourseEntity(
            id = 1L, semesterId = 1L, code = "CS101", name = "DSA",
            initialAttended = 8, initialTotal = 10
        )
        val slot = ClassScheduleEntity(
            id = 10L, courseId = 1L, semesterId = 1L,
            dayOfWeek = today.dayOfWeek.value, startTime = 540, endTime = 600
        )
        val futureCancelled = AttendanceLogEntity(
            id = 100L, courseId = 1L, dateEpochDay = nextMonday.toEpochDay(),
            status = AttendanceStatus.CANCELLED, componentType = ComponentType.LECTURE,
            isManualEntry = false, customStartTime = 540, customEndTime = 600
        )

        val projection = UniDeckViewModel.computeSubjectRemainingProjection(
            course = course,
            semester = sem,
            courseSchedules = listOf(slot),
            courseLogs = listOf(futureCancelled),
            thresholdPercent = 75,
            todayEpochDay = today.toEpochDay()
        )
        // Only today's class remains (future cancelled class excluded from math)
        assertEquals(1, projection.remainingClasses)
        // Cancelled class MUST remain visible in occurrences with CANCELLED status
        assertTrue(
            projection.occurrences.any {
                it.epochDay == nextMonday.toEpochDay() && it.status == RemainingClassStatus.CANCELLED
            }
        )
    }

    @Test
    fun `leave simulator accounts for extra classes and excludes pre-cancelled classes`() {
        val mon = LocalDate.of(2026, 12, 7)
        val tue = mon.plusDays(1)
        val course = CourseEntity(
            id = 1L, semesterId = 1L, code = "CS101", name = "DSA",
            initialAttended = 8, initialTotal = 10
        )
        val monSlot = ClassScheduleEntity(
            id = 10L, courseId = 1L, semesterId = 1L,
            dayOfWeek = mon.dayOfWeek.value, startTime = 540, endTime = 600
        )
        val tueSlot = ClassScheduleEntity(
            id = 11L, courseId = 1L, semesterId = 1L,
            dayOfWeek = tue.dayOfWeek.value, startTime = 540, endTime = 600
        )
        val monCancelled = AttendanceLogEntity(
            id = 1L, courseId = 1L, dateEpochDay = mon.toEpochDay(),
            status = AttendanceStatus.CANCELLED, componentType = ComponentType.LECTURE,
            isManualEntry = false
        )
        val tueExtra = OneOffClassEntity(
            id = 20L, courseId = 1L, semesterId = 1L,
            dateEpochDay = tue.toEpochDay(), startTime = 660, endTime = 720,
            componentType = ComponentType.LECTURE
        )

        val impacts = AcademicCalculator.simulateMultiDayLeave(
            courses = listOf(course),
            schedules = listOf(monSlot, tueSlot),
            logs = listOf(monCancelled),
            startDate = mon,
            endDate = tue,
            thresholdPercent = 75,
            semesterStartEpochDay = mon.minusDays(10).toEpochDay(),
            semesterEndEpochDay = tue.plusDays(10).toEpochDay(),
            oneOffClasses = listOf(tueExtra)
        )
        // Monday cancelled (0) + Tuesday regular (1) + Tuesday extra (1) = 2 missed classes
        assertEquals(2, impacts.single().missedClasses)
    }

    @Test
    fun `explicit zero score is treated as entered rather than missing`() {
        val unmarked = CourseEntity(
            id = 1L, semesterId = 1L, code = "CS101", name = "DSA"
        )
        val explicitZero = unmarked
            .withUpdatedComponentScore("mid_sem", 0f)
            .withUpdatedComponentScore("quiz_1", 0f)
            .withUpdatedComponentScore("quiz_2", 0f)
            .withUpdatedComponentScore("assignment", 0f)
            .withUpdatedComponentScore("end_sem", 0f)

        val cutoffs = GradeCutoffs()
        val unmarkedSummary = AcademicCalculator.summarizeCourseScore(unmarked, cutoffs)
        val zeroSummary = AcademicCalculator.summarizeCourseScore(explicitZero, cutoffs)

        assertFalse(unmarkedSummary.hasAnyComponentEntered)
        assertFalse(unmarkedSummary.allInternalsEntered)
        assertFalse(unmarkedSummary.hasEndSemEntered)
        assertEquals(100, unmarkedSummary.remainingMaxPercent)

        assertTrue(zeroSummary.hasAnyComponentEntered)
        assertTrue(zeroSummary.allInternalsEntered)
        assertTrue(zeroSummary.hasEndSemEntered)
        assertEquals(0, zeroSummary.remainingMaxPercent)
    }

    @Test
    fun `extra class reminder is scheduled when earlier than regular schedule`() {
        val zone = ZoneId.of("UTC")
        val today = LocalDate.of(2026, 12, 7) // Monday
        val sem = SemesterEntity(
            id = 1L, name = "Sem 1", isCurrent = true,
            startDateEpochDay = today.minusDays(5).toEpochDay(),
            endDateEpochDay = today.plusDays(30).toEpochDay()
        )
        val course = CourseEntity(id = 1L, semesterId = 1L, code = "CS101", name = "DSA")
        val lateRegular = ClassScheduleEntity(
            id = 10L, courseId = 1L, semesterId = 1L,
            dayOfWeek = today.dayOfWeek.value, startTime = 14 * 60, endTime = 15 * 60
        )
        val earlyExtra = OneOffClassEntity(
            id = 99L, courseId = 1L, semesterId = 1L,
            dateEpochDay = today.toEpochDay(), startTime = 10 * 60, endTime = 11 * 60
        )
        val nowMillis = LocalDateTime.of(today, java.time.LocalTime.of(9, 0))
            .atZone(zone).toInstant().toEpochMilli()
        val expectedExtraTrigger = LocalDateTime.of(today, java.time.LocalTime.of(9, 50))
            .atZone(zone).toInstant().toEpochMilli()

        val target = ReminderScheduler.computeNextReminderOccurrence(
            semester = sem,
            schedules = listOf(lateRegular),
            coursesById = mapOf(1L to course),
            examDates = emptyList(),
            leadMinutes = 10,
            nowMillis = nowMillis,
            zone = zone,
            oneOffClasses = listOf(earlyExtra)
        )
        assertNotNull(target)
        assertEquals(expectedExtraTrigger, target!!.triggerMillis)
        assertTrue(target.occurrenceKey.startsWith("extra_99_"))
    }

    @Test
    fun `ai timetable parser reports structured warnings instead of silently dropping entries`() {
        val raw = """
            {
              "semesterName": "Fall 2026",
              "courses": [
                { "code": "CS101", "title": "Intro" },
                { "code": "", "title": "" }
              ],
              "slots": [
                { "courseCode": "CS101", "day": "Monday", "startTime": "09:00", "endTime": "10:00" },
                { "courseCode": "CS101", "day": "Funday", "startTime": "09:00", "endTime": "10:00" },
                { "courseCode": "CS101", "day": "Tuesday", "startTime": "11:00", "endTime": "10:00" },
                { "courseCode": "CS999", "day": "Wednesday", "startTime": "10:00", "endTime": "11:00" }
              ]
            }
        """.trimIndent()

        val parsed = AiTimetableImportParser.parse(raw).getOrThrow()
        assertEquals(2, parsed.slots.size)
        assertTrue(parsed.warnings.any { it.contains("missing both code and title", ignoreCase = true) })
        assertTrue(parsed.warnings.any { it.contains("Funday") })
        assertTrue(parsed.warnings.any { it.contains("after startTime", ignoreCase = true) })
        assertTrue(parsed.warnings.any { it.contains("CS999") })
    }

    @Test
    fun `exam paper parser stitches wrapped continuation lines instead of dropping text`() {
        val raw = """
            [Exam] End-Sem 2026 | Max: 20
            [Q1 | 20] Explain the core differences
            between processes and threads in modern OS kernels.
            [Case] A distributed service experienced cascading timeouts
            across three availability zones during peak traffic.
            - (a) Diagnose the root cause of the retry storm
            and explain exponential backoff | 10
            - (b) Propose circuit-breaker thresholds | 10
        """.trimIndent()

        val paper = ExamPaperCodec.parse(raw).getOrThrow()
        val q1 = paper.questions.single()
        assertTrue(q1.text.contains("processes and threads"))
        assertNotNull(q1.caseText)
        assertTrue(q1.caseText!!.contains("three availability zones"))
        assertEquals(2, q1.parts.size)
        assertTrue(q1.parts[0].text.contains("exponential backoff"))
        assertEquals(10f, q1.parts[0].maxMarks, 0.001f)
    }

    @Test
    fun `daily backup rotation enforces retention across mixed extensions and SAF duplicate suffixes`() {
        val files = listOf(
            "unideck_backup_2026-12-25.json",
            "unideck_backup_2026-12-26.unideck",
            "unideck_backup_2026-12-27.json",
            "unideck_backup_2026-12-28.unideck",
            "unideck_backup_2026-12-28 (1).json",
            "unideck_backup_2026-12-29.unideck",
            "unideck_backup_2026-12-30.json",
            "unrelated_notes.pdf"
        )
        val toDelete = BackupManager.selectFilesToDelete(files, maxKeep = 3)
        // Keeps 2026-12-30.json, 2026-12-29.unideck, 2026-12-28.unideck (prefers .unideck over .json on same day)
        assertEquals(4, toDelete.size)
        assertTrue(toDelete.contains("unideck_backup_2026-12-28 (1).json"))
        assertTrue(toDelete.contains("unideck_backup_2026-12-27.json"))
        assertTrue(toDelete.contains("unideck_backup_2026-12-26.unideck"))
        assertTrue(toDelete.contains("unideck_backup_2026-12-25.json"))
        assertFalse(toDelete.contains("unrelated_notes.pdf"))
        assertFalse(toDelete.contains("unideck_backup_2026-12-30.json"))
        assertFalse(toDelete.contains("unideck_backup_2026-12-29.unideck"))
        assertFalse(toDelete.contains("unideck_backup_2026-12-28.unideck"))
    }
}
