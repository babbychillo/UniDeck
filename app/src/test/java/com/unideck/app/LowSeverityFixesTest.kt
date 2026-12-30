package com.unideck.app

import com.unideck.app.backup.BackupManager
import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.ClassScheduleEntity
import com.unideck.app.data.local.ComponentType
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.OneOffClassEntity
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.domain.SkipTomorrowEvaluator
import com.unideck.app.domain.SkipTomorrowSuppressReason
import com.unideck.app.notifications.ReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class LowSeverityFixesTest {

    private val zone: ZoneId = ZoneId.of("UTC")

    @Test
    fun `30-day break schedules window re-evaluation wakeup instead of stalling permanently`() {
        val today = LocalDate.of(2026, 12, 1)
        val sem = SemesterEntity(
            id = 1L, name = "Winter Sem", isCurrent = true,
            startDateEpochDay = today.toEpochDay(),
            endDateEpochDay = today.plusDays(90).toEpochDay()
        )
        val nowMillis = LocalDateTime.of(today, LocalTime.of(10, 0)).atZone(zone).toInstant().toEpochMilli()
        val reeval = ReminderScheduler.computeReminderWindowReevalTriggerMillis(
            semester = sem,
            nowMillis = nowMillis,
            zone = zone,
            windowDays = 30
        )
        assertNotNull(reeval)
        val reevalDate = java.time.Instant.ofEpochMilli(reeval!!).atZone(zone).toLocalDate()
        assertEquals(today.plusDays(29), reevalDate)

        // Ended semester does not schedule re-eval wakeup
        val endedSem = sem.copy(endDateEpochDay = today.minusDays(1).toEpochDay())
        assertNull(ReminderScheduler.computeReminderWindowReevalTriggerMillis(endedSem, nowMillis, zone))
    }

    @Test
    fun `same-course and simultaneous classes get unique composite IDs and scoped dismissal`() {
        val day = LocalDate.of(2026, 12, 7).toEpochDay()

        // Same course, two different sessions on the same day
        val morningNotif = ReminderScheduler.notificationIdForClass(courseId = 1L, epochDay = day, slotId = 10L, startTime = 540)
        val afternoonNotif = ReminderScheduler.notificationIdForClass(courseId = 1L, epochDay = day, slotId = 11L, startTime = 840)
        val morningReq = ReminderScheduler.classAlarmRequestCode(slotOrExtraId = 10L, epochDay = day, startTimeMinutes = 540)
        val afternoonReq = ReminderScheduler.classAlarmRequestCode(slotOrExtraId = 11L, epochDay = day, startTimeMinutes = 840)
        assertFalse(morningNotif == afternoonNotif)
        assertFalse(morningReq == afternoonReq)

        // Marking morning session dismisses ONLY morning, leaving afternoon intact
        assertTrue(
            ReminderScheduler.shouldCancelNotificationForSession(
                notifCourseId = 1L, notifEpochDay = day, notifSlotId = 10L, notifStartTime = 540,
                courseId = 1L, epochDay = day, slotId = 10L, startTime = 540
            )
        )
        assertFalse(
            ReminderScheduler.shouldCancelNotificationForSession(
                notifCourseId = 1L, notifEpochDay = day, notifSlotId = 11L, notifStartTime = 840,
                courseId = 1L, epochDay = day, slotId = 10L, startTime = 540
            )
        )

        // Two simultaneous classes at the exact same start time both appear in the batch with distinct request codes
        val today = LocalDate.of(2026, 12, 7)
        val sem = SemesterEntity(
            id = 1L, name = "Sem 1", isCurrent = true,
            startDateEpochDay = today.minusDays(2).toEpochDay(),
            endDateEpochDay = today.plusDays(30).toEpochDay()
        )
        val c1 = CourseEntity(id = 1L, semesterId = 1L, code = "CS101", name = "DSA")
        val c2 = CourseEntity(id = 2L, semesterId = 1L, code = "MA101", name = "Linear Algebra")
        val s1 = ClassScheduleEntity(
            id = 100L, courseId = 1L, semesterId = 1L,
            dayOfWeek = today.dayOfWeek.value, startTime = 10 * 60, endTime = 11 * 60
        )
        val s2 = ClassScheduleEntity(
            id = 200L, courseId = 2L, semesterId = 1L,
            dayOfWeek = today.dayOfWeek.value, startTime = 10 * 60, endTime = 11 * 60
        )
        val nowMillis = LocalDateTime.of(today, LocalTime.of(9, 0)).atZone(zone).toInstant().toEpochMilli()
        val batch = ReminderScheduler.computeNextReminderBatch(
            semester = sem,
            schedules = listOf(s1, s2),
            coursesById = mapOf(1L to c1, 2L to c2),
            examDates = emptyList(),
            leadMinutes = 10,
            nowMillis = nowMillis,
            zone = zone
        )
        assertEquals(2, batch.size)
        val req1 = ReminderScheduler.classAlarmRequestCode(batch[0].schedule.id, batch[0].epochDay, batch[0].schedule.startTime)
        val req2 = ReminderScheduler.classAlarmRequestCode(batch[1].schedule.id, batch[1].epochDay, batch[1].schedule.startTime)
        assertFalse(req1 == req2)
    }

    @Test
    fun `skip tomorrow does not double-count pre-marked recurring or extra classes`() {
        val today = LocalDate.of(2026, 12, 7) // Monday
        val tomorrow = today.plusDays(1)
        val sem = SemesterEntity(
            id = 1L, name = "Sem 1", isCurrent = true,
            startDateEpochDay = today.minusDays(20).toEpochDay(),
            endDateEpochDay = today.plusDays(60).toEpochDay()
        )
        val course = CourseEntity(
            id = 1L, semesterId = 1L, code = "CS101", name = "DSA",
            initialAttended = 7, initialTotal = 10, attendanceTargetPercent = 75
        )
        val slot = ClassScheduleEntity(
            id = 10L, courseId = 1L, semesterId = 1L,
            dayOfWeek = tomorrow.dayOfWeek.value, startTime = 540, endTime = 600,
            componentType = ComponentType.LECTURE
        )
        val preMarkedPresent = AttendanceLogEntity(
            id = 50L, courseId = 1L, dateEpochDay = tomorrow.toEpochDay(),
            status = AttendanceStatus.PRESENT, componentType = ComponentType.LECTURE,
            isManualEntry = false
        )
        val preMarkedExtra = OneOffClassEntity(
            id = 60L, courseId = 1L, semesterId = 1L,
            dateEpochDay = tomorrow.toEpochDay(), startTime = 660, endTime = 720,
            attendanceLogId = 51L
        )
        val eval = SkipTomorrowEvaluator.evaluate(
            activeSemester = sem,
            courses = listOf(course),
            schedules = listOf(slot),
            oneOffClasses = listOf(preMarkedExtra),
            allLogs = listOf(preMarkedPresent),
            holidays = emptyList(),
            preferences = UserPreferences(minAttendanceThreshold = 75),
            selectedDate = today,
            referenceToday = today
        )
        assertFalse(eval.shouldNotify)
        assertEquals(SkipTomorrowSuppressReason.NO_CLASSES, eval.suppressReason)
    }

    @Test
    fun `older backup never reverts newer course edits even when local timestamp is unknown or newer`() {
        val localCourse = CourseEntity(
            id = 1L, semesterId = 1L, code = "CS401", name = "Distributed Systems (Updated)",
            professorName = "Dr. Latest", instructor = "Dr. Latest",
            credits = 4.0, midSem = 23f, quiz1 = 9f, targetGrade = "A+",
            attendanceTargetPercent = 85, initialAttended = 12, initialTotal = 14,
            customScoresJson = "{\"mid_sem\":23.0,\"quiz_1\":9.0}"
        )
        val olderBackupCourse = CourseEntity(
            id = 9L, semesterId = 9L, code = "CS401", name = "Old Dist Sys",
            professorName = "Dr. Old", instructor = "Dr. Old",
            credits = 3.0, midSem = 15f, quiz1 = 5f, targetGrade = "B",
            attendanceTargetPercent = 75, initialAttended = 2, initialTotal = 4,
            customScoresJson = "{\"mid_sem\":15.0,\"quiz_1\":5.0,\"quiz_2\":7.0}"
        )

        // Unknown local timestamp -> conservative non-reversion
        assertFalse(BackupManager.shouldPreferIncomingMetadata(backupExportedAtMs = 1_000L, localLastAutoBackupMs = null))
        // Older backup timestamp -> non-reversion
        assertFalse(BackupManager.shouldPreferIncomingMetadata(backupExportedAtMs = 1_000L, localLastAutoBackupMs = 2_000L))

        val merged = BackupManager.mergeCourseEntity(
            local = localCourse,
            incoming = olderBackupCourse,
            preferIncomingMetadata = false
        )
        assertEquals("Distributed Systems (Updated)", merged.name)
        assertEquals("Dr. Latest", merged.professorName)
        assertEquals(4.0, merged.credits, 0.0001)
        assertEquals(23f, merged.midSem, 0.0001f)
        assertEquals(9f, merged.quiz1, 0.0001f)
        assertEquals("A+", merged.targetGrade)
        assertEquals(85, merged.attendanceTargetPercent)
        assertEquals(12, merged.initialAttended)
        assertEquals(14, merged.initialTotal)
        // Missing non-duplicate score entry from backup is merged cleanly without overwriting existing keys
        assertTrue(merged.customScoresJson.contains("\"quiz_2\":7.0"))
        assertTrue(merged.customScoresJson.contains("\"mid_sem\":23.0"))
    }
}
