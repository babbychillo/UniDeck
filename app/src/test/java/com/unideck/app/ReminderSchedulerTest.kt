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
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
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
                startDateEpochDay = thursday.toEpochDay(),
                endDateEpochDay = thursday.toEpochDay(),
                type = ExamType.END_SEM.name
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

    @Test
    fun shouldFireReminderSuppressesClassTimeInProgressEndedStaleAndDuplicateDeliveries() {
        val classStart = LocalDateTime.of(2026, 12, 3, 9, 0, 0).atZone(zone).toInstant().toEpochMilli()
        val classEnd = LocalDateTime.of(2026, 12, 3, 10, 0, 0).atZone(zone).toInstant().toEpochMilli()
        val trigger = classStart - 10 * 60_000L // 08:50:00

        // Exact 10-minute advance trigger, small early jitter (-200ms), and minor Doze jitter (+30s) fire
        assertTrue(ReminderScheduler.shouldFireReminder(trigger, classStart, classEnd, trigger, alreadyFired = false))
        assertTrue(ReminderScheduler.shouldFireReminder(trigger, classStart, classEnd, trigger - 200L, alreadyFired = false))
        assertTrue(ReminderScheduler.shouldFireReminder(trigger, classStart, classEnd, trigger + 30_000L, alreadyFired = false))

        // At class start time (T+0) -> MUST be suppressed
        assertFalse(ReminderScheduler.shouldFireReminder(trigger, classStart, classEnd, classStart, alreadyFired = false))

        // While class is already in progress (T+15m) -> MUST be suppressed
        assertFalse(
            ReminderScheduler.shouldFireReminder(
                trigger,
                classStart,
                classEnd,
                classStart + 15 * 60_000L,
                alreadyFired = false
            )
        )

        // After class ended -> MUST be suppressed
        assertFalse(
            ReminderScheduler.shouldFireReminder(
                trigger,
                classStart,
                classEnd,
                classEnd + 60_000L,
                alreadyFired = false
            )
        )

        // Severely delayed / stale delivery just before T+0 (08:59:30) -> MUST be suppressed
        assertFalse(
            ReminderScheduler.shouldFireReminder(
                trigger,
                classStart,
                classEnd,
                classStart - 30_000L,
                alreadyFired = false
            )
        )

        // Duplicate delivery or missing timestamps -> MUST be suppressed
        assertFalse(ReminderScheduler.shouldFireReminder(trigger, classStart, classEnd, trigger, alreadyFired = true))
        assertFalse(ReminderScheduler.shouldFireReminder(0L, classStart, classEnd, trigger, alreadyFired = false))
        assertFalse(ReminderScheduler.shouldFireReminder(trigger, 0L, classEnd, trigger, alreadyFired = false))
    }

    @Test
    fun formatReminderDetailLineOmitsBlankRoomAndRoomTbaPlaceholders() {
        assertEquals(
            "09:00 – 10:00",
            ReminderScheduler.formatReminderDetailLine(
                time = "09:00 – 10:00",
                room = "",
                professor = ""
            )
        )
        assertEquals(
            "09:00 – 10:00 • Dr. Rao",
            ReminderScheduler.formatReminderDetailLine(
                time = "09:00 – 10:00",
                room = null,
                professor = "Dr. Rao"
            )
        )
        assertEquals(
            "09:00 – 10:00 • Dr. Rao",
            ReminderScheduler.formatReminderDetailLine(
                time = "09:00 – 10:00",
                room = "Room TBA",
                professor = "Dr. Rao"
            )
        )
        assertEquals(
            "09:00 – 10:00 • LH-102 • Dr. Rao",
            ReminderScheduler.formatReminderDetailLine(
                time = "09:00 – 10:00",
                room = "LH-102",
                professor = "Dr. Rao"
            )
        )
        val noTba = ReminderScheduler.formatReminderDetailLine(
            time = "09:00 – 10:00",
            room = "   ",
            professor = "Instructor TBA"
        )
        assertFalse(noTba.contains("TBA", ignoreCase = true))
        assertEquals("09:00 – 10:00", noTba)
    }

    @Test
    fun schedulesFirstClassWhenSemesterStartsMoreThanSevenDaysAhead() {
        val today = LocalDate.of(2026, 12, 3)
        val semStart = today.plusDays(14) // Dec 17 (Thursday)
        val sem = SemesterEntity(
            id = 1L,
            name = "Spring 2027",
            isCurrent = true,
            startDateEpochDay = semStart.toEpochDay(),
            endDateEpochDay = semStart.plusDays(90).toEpochDay()
        )
        val course = CourseEntity(id = 10L, semesterId = 1L, code = "CS301", name = "OS")
        val slot = ClassScheduleEntity(
            id = 100L,
            courseId = 10L,
            semesterId = 1L,
            dayOfWeek = semStart.dayOfWeek.value,
            startTime = 9 * 60,
            endTime = 10 * 60
        )
        val nowMillis = LocalDateTime.of(2026, 12, 3, 8, 0, 0).atZone(zone).toInstant().toEpochMilli()
        val expectedTrigger = LocalDateTime.of(2026, 12, 17, 8, 50, 0).atZone(zone).toInstant().toEpochMilli()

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
        assertEquals(expectedTrigger, result!!.triggerMillis)
    }

    @Test
    fun honorsWeekendSwapsAndSkipsVacationRanges() {
        val friday = LocalDate.of(2026, 12, 4)
        val saturday = LocalDate.of(2026, 12, 5)
        val monday = LocalDate.of(2026, 12, 7)
        val nextMonday = LocalDate.of(2026, 12, 14)

        val sem = SemesterEntity(
            id = 1L,
            name = "Fall 2026",
            isCurrent = true,
            startDateEpochDay = friday.toEpochDay(),
            endDateEpochDay = nextMonday.toEpochDay()
        )
        val course = CourseEntity(id = 10L, semesterId = 1L, code = "CS201", name = "Algorithms")
        val mondaySlot = ClassScheduleEntity(
            id = 100L,
            courseId = 10L,
            semesterId = 1L,
            dayOfWeek = DayOfWeek.MONDAY.value,
            startTime = 9 * 60,
            endTime = 10 * 60
        )

        val nowMillis = LocalDateTime.of(2026, 12, 4, 8, 0, 0).atZone(zone).toInstant().toEpochMilli()
        val swappedSatTrigger = LocalDateTime.of(2026, 12, 5, 8, 50, 0).atZone(zone).toInstant().toEpochMilli()
        val swaps = mapOf(saturday.toEpochDay() to DayOfWeek.MONDAY.name)

        // Saturday swapped to Monday triggers Monday's 09:00 class reminder at 08:50 on Saturday
        val swappedResult = ReminderScheduler.computeNextReminderOccurrence(
            semester = sem,
            schedules = listOf(mondaySlot),
            coursesById = mapOf(course.id to course),
            examDates = emptyList(),
            leadMinutes = 10,
            nowMillis = nowMillis,
            zone = zone,
            weekendDaySwaps = swaps
        )
        assertNotNull(swappedResult)
        assertEquals(swappedSatTrigger, swappedResult!!.triggerMillis)

        // When Saturday + Monday Dec 7 are inside a vacation range, skips both and schedules Dec 14
        val vacationDays = setOf(
            saturday.toEpochDay(),
            LocalDate.of(2026, 12, 6).toEpochDay(),
            monday.toEpochDay()
        )
        val nextMondayTrigger = LocalDateTime.of(2026, 12, 14, 8, 50, 0).atZone(zone).toInstant().toEpochMilli()
        val afterVacation = ReminderScheduler.computeNextReminderOccurrence(
            semester = sem,
            schedules = listOf(mondaySlot),
            coursesById = mapOf(course.id to course),
            examDates = emptyList(),
            leadMinutes = 10,
            nowMillis = nowMillis,
            zone = zone,
            holidayEpochDays = vacationDays,
            weekendDaySwaps = swaps
        )
        assertNotNull(afterVacation)
        assertEquals(nextMondayTrigger, afterVacation!!.triggerMillis)
    }

    @Test
    fun schedulesExamDayAndBackToBackSameDayExamAlertsIndependently() {
        val today = LocalDate.of(2026, 12, 10)
        val tomorrow = today.plusDays(1)
        val todayMorningBefore7 = LocalDateTime.of(today, java.time.LocalTime.of(6, 15))
            .atZone(zone)
            .toInstant()
            .toEpochMilli()

        val exams = listOf(
            ExamDateEntity(
                id = 1L,
                semesterId = 1L,
                startDateEpochDay = today.toEpochDay(),
                endDateEpochDay = today.toEpochDay(),
                type = "MID_SEM",
                label = "Math Mid-Sem"
            ),
            ExamDateEntity(
                id = 2L,
                semesterId = 1L,
                startDateEpochDay = today.toEpochDay(),
                endDateEpochDay = today.toEpochDay(),
                type = "MID_SEM",
                label = "Physics Mid-Sem"
            ),
            ExamDateEntity(
                id = 3L,
                semesterId = 1L,
                startDateEpochDay = tomorrow.toEpochDay(),
                endDateEpochDay = tomorrow.toEpochDay(),
                type = "END_SEM",
                label = "CS End-Sem"
            )
        )

        val alerts = ReminderScheduler.computeUpcomingExamAlerts(
            examDates = exams,
            nowMillis = todayMorningBefore7,
            zone = zone
        )
        assertEquals(3, alerts.size)
        // Both same-day exams must schedule at 07:00 today with distinct request/show/notification IDs
        val todayAlert1 = alerts.single { it.examId == 1L }
        val todayAlert2 = alerts.single { it.examId == 2L }
        assertTrue(todayAlert1.isExamDay)
        assertTrue(todayAlert2.isExamDay)
        assertFalse(todayAlert1.requestCode == todayAlert2.requestCode)
        assertFalse(todayAlert1.showRequestCode == todayAlert2.showRequestCode)
        assertFalse(todayAlert1.notificationId == todayAlert2.notificationId)
        assertFalse(todayAlert1.subtitle.contains("\u2014"))

        // Tomorrow's exam schedules day-before 08:00 (still in future at 06:15 today)
        val tomorrowAlert = alerts.single { it.examId == 3L }
        assertFalse(tomorrowAlert.isExamDay)

        // At 09:00 today, day-before 08:00 for tomorrow's exam already passed, so it MUST fall forward
        // to the exam-day 07:00 alert instead of silently skipping the exam.
        val todayLateMorning = LocalDateTime.of(today, java.time.LocalTime.of(9, 0))
            .atZone(zone)
            .toInstant()
            .toEpochMilli()
        val afterNine = ReminderScheduler.computeUpcomingExamAlerts(
            examDates = exams,
            nowMillis = todayLateMorning,
            zone = zone
        )
        assertEquals(1, afterNine.size)
        assertEquals(3L, afterNine.single().examId)
        assertTrue(afterNine.single().isExamDay)
    }
}
