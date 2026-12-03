package com.unideck.app

import com.unideck.app.data.local.ClassScheduleEntity
import com.unideck.app.data.local.ComponentType
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.ExamDateEntity
import com.unideck.app.data.local.ExamType
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.notifications.ReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class ReminderSchedulerTest {

    private val zone: ZoneId = ZoneId.of("UTC")

    @Test
    fun defaultPreferencesUseTenMinuteLeadAndDisableLiveClassSystemNotification() {
        val prefs = UserPreferences()
        assertEquals(10, prefs.reminderLeadMinutes)
        assertFalse(prefs.liveClassNotificationEnabled)
    }

    @Test
    fun reminderTriggersExactlyTenMinutesBeforeClassStart() {
        val date = LocalDate.of(2026, 12, 3) // Thursday (dayOfWeek = 4)
        val sem = SemesterEntity(id = 1L, name = "Fall 2026", isCurrent = true)
        val course = CourseEntity(id = 10L, semesterId = 1L, code = "CS201", name = "Algorithms")
        val slot = ClassScheduleEntity(
            id = 100L,
            courseId = 10L,
            semesterId = 1L,
            dayOfWeek = date.dayOfWeek.value,
            startTime = 9 * 60, // 09:00
            endTime = 10 * 60,
            roomNumber = "LH-1",
            componentType = ComponentType.LECTURE
        )

        val nowMillis = LocalDateTime.of(2026, 12, 3, 8, 0, 0).atZone(zone).toInstant().toEpochMilli()
        val expectedClassStartMillis = LocalDateTime.of(2026, 12, 3, 9, 0, 0).atZone(zone).toInstant().toEpochMilli()
        val expectedTriggerMillis = expectedClassStartMillis - 10 * 60_000L

        val result = ReminderScheduler.computeNextReminderOccurrence(
            semester = sem,
            schedules = listOf(slot),
            coursesById = mapOf(course.id to course),
            examDates = emptyList(),
            leadMinutes = 10,
            nowMillis = nowMillis,
            zone = zone
        )

        assertNotNull(result)
        assertEquals(expectedClassStartMillis, result!!.classStartMillis)
        assertEquals(expectedTriggerMillis, result.triggerMillis)
        assertEquals(10 * 60_000L, result.classStartMillis - result.triggerMillis)
    }

    @Test
    fun reminderRespectsCustomLeadTimeAndDisabledZeroLead() {
        val date = LocalDate.of(2026, 12, 3)
        val sem = SemesterEntity(id = 1L, name = "Fall 2026", isCurrent = true)
        val course = CourseEntity(id = 10L, semesterId = 1L, code = "CS201", name = "Algorithms")
        val slot = ClassScheduleEntity(
            id = 100L,
            courseId = 10L,
            semesterId = 1L,
            dayOfWeek = date.dayOfWeek.value,
            startTime = 9 * 60,
            endTime = 10 * 60
        )
        val nowMillis = LocalDateTime.of(2026, 12, 3, 8, 0, 0).atZone(zone).toInstant().toEpochMilli()
        val classStartMillis = LocalDateTime.of(2026, 12, 3, 9, 0, 0).atZone(zone).toInstant().toEpochMilli()

        val fifteenMin = ReminderScheduler.computeNextReminderOccurrence(
            semester = sem,
            schedules = listOf(slot),
            coursesById = mapOf(course.id to course),
            examDates = emptyList(),
            leadMinutes = 15,
            nowMillis = nowMillis,
            zone = zone
        )
        assertNotNull(fifteenMin)
        assertEquals(classStartMillis - 15 * 60_000L, fifteenMin!!.triggerMillis)

        val disabled = ReminderScheduler.computeNextReminderOccurrence(
            semester = sem,
            schedules = listOf(slot),
            coursesById = mapOf(course.id to course),
            examDates = emptyList(),
            leadMinutes = 0,
            nowMillis = nowMillis,
            zone = zone
        )
        assertNull(disabled)
    }

    @Test
    fun pastLeadTriggerNeverClampsToNowOrShiftsToClassStartTime() {
        val thursday = LocalDate.of(2026, 12, 3)
        val sem = SemesterEntity(id = 1L, name = "Fall 2026", isCurrent = true)
        val course = CourseEntity(id = 10L, semesterId = 1L, code = "CS201", name = "Algorithms")
        val slot = ClassScheduleEntity(
            id = 100L,
            courseId = 10L,
            semesterId = 1L,
            dayOfWeek = thursday.dayOfWeek.value,
            startTime = 9 * 60, // 09:00
            endTime = 10 * 60
        )

        // At 08:55:00, 08:50:00 lead trigger is in the past even though 09:00:00 class hasn't started yet.
        // Must NOT clamp to 08:55:00 and must NOT shift to 09:00:00 (T+0); must schedule next week's Thursday.
        val fiveMinsBeforeStart = LocalDateTime.of(2026, 12, 3, 8, 55, 0).atZone(zone).toInstant().toEpochMilli()
        val nextWeekStart = LocalDateTime.of(2026, 12, 10, 9, 0, 0).atZone(zone).toInstant().toEpochMilli()

        val result = ReminderScheduler.computeNextReminderOccurrence(
            semester = sem,
            schedules = listOf(slot),
            coursesById = mapOf(course.id to course),
            examDates = emptyList(),
            leadMinutes = 10,
            nowMillis = fiveMinsBeforeStart,
            zone = zone
        )

        assertNotNull(result)
        assertEquals(nextWeekStart - 10 * 60_000L, result!!.triggerMillis)
    }

    @Test
    fun schedulesReminderEvenWhenFewSecondsBeforeTriggerAndExcludesFiredOccurrence() {
        val date = LocalDate.of(2026, 12, 3)
        val sem = SemesterEntity(id = 1L, name = "Fall 2026", isCurrent = true)
        val course = CourseEntity(id = 10L, semesterId = 1L, code = "CS201", name = "Algorithms")
        val morningSlot = ClassScheduleEntity(
            id = 100L,
            courseId = 10L,
            semesterId = 1L,
            dayOfWeek = date.dayOfWeek.value,
            startTime = 9 * 60,
            endTime = 10 * 60
        )
        val afternoonSlot = ClassScheduleEntity(
            id = 101L,
            courseId = 10L,
            semesterId = 1L,
            dayOfWeek = date.dayOfWeek.value,
            startTime = 14 * 60,
            endTime = 15 * 60
        )

        // 5 seconds before 08:50:00 trigger -> should still schedule 08:50:00
        val nowJustBeforeTrigger = LocalDateTime.of(2026, 12, 3, 8, 49, 55).atZone(zone).toInstant().toEpochMilli()
        val first = ReminderScheduler.computeNextReminderOccurrence(
            semester = sem,
            schedules = listOf(morningSlot, afternoonSlot),
            coursesById = mapOf(course.id to course),
            examDates = emptyList(),
            leadMinutes = 10,
            nowMillis = nowJustBeforeTrigger,
            zone = zone
        )
        assertNotNull(first)
        assertEquals(100L, first!!.schedule.id)

        // If alarm fires 200ms early and reschedules with occurrenceKey excluded, must advance to afternoon slot
        val earlyFireMillis = first.triggerMillis - 200L
        val second = ReminderScheduler.computeNextReminderOccurrence(
            semester = sem,
            schedules = listOf(morningSlot, afternoonSlot),
            coursesById = mapOf(course.id to course),
            examDates = emptyList(),
            leadMinutes = 10,
            nowMillis = earlyFireMillis,
            zone = zone,
            excludedOccurrenceKeys = setOf(first.occurrenceKey)
        )
        assertNotNull(second)
        assertEquals(101L, second!!.schedule.id)
    }

    @Test
    fun skipsExamDatesCompletedSemestersAndPastSemesterEnd() {
        val thursday = LocalDate.of(2026, 12, 3)
        val nextThursday = thursday.plusWeeks(1)
        val sem = SemesterEntity(
            id = 1L,
            name = "Fall 2026",
            isCurrent = true,
            startDateEpochDay = thursday.toEpochDay(),
            endDateEpochDay = nextThursday.toEpochDay()
        )
        val course = CourseEntity(id = 10L, semesterId = 1L, code = "CS201", name = "Algorithms")
        val slot = ClassScheduleEntity(
            id = 100L,
            courseId = 10L,
            semesterId = 1L,
            dayOfWeek = thursday.dayOfWeek.value,
            startTime = 9 * 60,
            endTime = 10 * 60
        )
        val examDates = listOf(
            ExamDateEntity(
                id = 1L,
                semesterId = 1L,
                examType = ExamType.END_SEM,
                startDateEpochDay = thursday.toEpochDay(),
                endDateEpochDay = thursday.toEpochDay()
            )
        )
        val nowMillis = LocalDateTime.of(2026, 12, 3, 8, 0, 0).atZone(zone).toInstant().toEpochMilli()

        val afterExam = ReminderScheduler.computeNextReminderOccurrence(
            semester = sem,
            schedules = listOf(slot),
            coursesById = mapOf(course.id to course),
            examDates = examDates,
            leadMinutes = 10,
            nowMillis = nowMillis,
            zone = zone
        )
        assertNotNull(afterExam)
        val expectedNextWeekTrigger = LocalDateTime.of(2026, 12, 10, 8, 50, 0).atZone(zone).toInstant().toEpochMilli()
        assertEquals(expectedNextWeekTrigger, afterExam!!.triggerMillis)

        val completed = ReminderScheduler.computeNextReminderOccurrence(
            semester = sem,
            schedules = listOf(slot),
            coursesById = mapOf(course.id to course),
            examDates = emptyList(),
            leadMinutes = 10,
            nowMillis = nowMillis,
            zone = zone,
            completedSemesterIds = setOf(1L)
        )
        assertNull(completed)
    }

    @Test
    fun skipsMarkedHolidaysAndSchedulesNextNonHolidayClass() {
        val thursday = LocalDate.of(2026, 12, 3)
        val nextThursday = thursday.plusWeeks(1)
        val sem = SemesterEntity(
            id = 1L,
            name = "Fall 2026",
            isCurrent = true,
            startDateEpochDay = thursday.toEpochDay(),
            endDateEpochDay = nextThursday.toEpochDay()
        )
        val course = CourseEntity(id = 10L, semesterId = 1L, code = "CS201", name = "Algorithms")
        val slot = ClassScheduleEntity(
            id = 100L,
            courseId = 10L,
            semesterId = 1L,
            dayOfWeek = thursday.dayOfWeek.value,
            startTime = 9 * 60,
            endTime = 10 * 60
        )
        val nowMillis = LocalDateTime.of(2026, 12, 3, 8, 0, 0).atZone(zone).toInstant().toEpochMilli()

        val afterHoliday = ReminderScheduler.computeNextReminderOccurrence(
            semester = sem,
            schedules = listOf(slot),
            coursesById = mapOf(course.id to course),
            examDates = emptyList(),
            leadMinutes = 10,
            nowMillis = nowMillis,
            zone = zone,
            holidayEpochDays = setOf(thursday.toEpochDay())
        )
        assertNotNull(afterHoliday)
        val expectedNextWeekTrigger = LocalDateTime.of(2026, 12, 10, 8, 50, 0).atZone(zone).toInstant().toEpochMilli()
        assertEquals(expectedNextWeekTrigger, afterHoliday!!.triggerMillis)

        val allHolidays = ReminderScheduler.computeNextReminderOccurrence(
            semester = sem,
            schedules = listOf(slot),
            coursesById = mapOf(course.id to course),
            examDates = emptyList(),
            leadMinutes = 10,
            nowMillis = nowMillis,
            zone = zone,
            holidayEpochDays = setOf(thursday.toEpochDay(), nextThursday.toEpochDay())
        )
        assertNull(allHolidays)
    }
}
