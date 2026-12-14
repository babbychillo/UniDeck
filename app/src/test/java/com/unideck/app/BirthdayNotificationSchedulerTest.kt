package com.unideck.app

import com.unideck.app.notifications.BirthdayNotificationScheduler
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BirthdayNotificationSchedulerTest {

    @Test
    fun isUserBirthday_matchesValidOneBasedMonths() {
        assertTrue(BirthdayNotificationScheduler.isUserBirthday(1, 1, LocalDate.of(2026, 1, 1)))
        assertTrue(BirthdayNotificationScheduler.isUserBirthday(12, 14, LocalDate.of(2026, 12, 14)))
        assertFalse(BirthdayNotificationScheduler.isUserBirthday(12, 14, LocalDate.of(2026, 11, 14)))
        // Out-of-range (e.g. 0-based January bug) must not match
        assertFalse(BirthdayNotificationScheduler.isUserBirthday(0, 14, LocalDate.of(2026, 1, 14)))
        assertFalse(BirthdayNotificationScheduler.isUserBirthday(13, 14, LocalDate.of(2026, 12, 14)))
        assertFalse(BirthdayNotificationScheduler.isUserBirthday(null, 14, LocalDate.of(2026, 12, 14)))
        assertFalse(BirthdayNotificationScheduler.isUserBirthday(12, null, LocalDate.of(2026, 12, 14)))
    }

    @Test
    fun isUserBirthday_handlesLeapDayFeb29() {
        // Leap year matches Feb 29 only
        assertTrue(BirthdayNotificationScheduler.isUserBirthday(2, 29, LocalDate.of(2024, 2, 29)))
        assertFalse(BirthdayNotificationScheduler.isUserBirthday(2, 29, LocalDate.of(2024, 2, 28)))
        // Non-leap year celebrates on Feb 28
        assertTrue(BirthdayNotificationScheduler.isUserBirthday(2, 29, LocalDate.of(2026, 2, 28)))
        assertFalse(BirthdayNotificationScheduler.isUserBirthday(2, 29, LocalDate.of(2026, 3, 1)))
    }

    @Test
    fun computeNextBirthdayDateTime_schedulesSameOrNextYearAt9AM() {
        val zone = ZoneId.of("UTC")

        // Before 9:00 AM on birthday -> schedules today at 9:00 AM
        val beforeMorning = LocalDateTime.of(2026, 12, 14, 7, 30)
        assertEquals(
            LocalDateTime.of(2026, 12, 14, 9, 0),
            BirthdayNotificationScheduler.computeNextBirthdayDateTime(12, 14, beforeMorning)
        )

        // After 9:00 AM on birthday -> schedules next year at 9:00 AM
        val afterMorning = LocalDateTime.of(2026, 12, 14, 13, 0)
        assertEquals(
            LocalDateTime.of(2027, 12, 14, 9, 0),
            BirthdayNotificationScheduler.computeNextBirthdayDateTime(12, 14, afterMorning)
        )

        // Upcoming later this year
        val earlierInYear = LocalDateTime.of(2026, 5, 1, 10, 0)
        assertEquals(
            LocalDateTime.of(2026, 12, 14, 9, 0),
            BirthdayNotificationScheduler.computeNextBirthdayDateTime(12, 14, earlierInYear)
        )

        // Leap day scheduling across leap and non-leap years
        assertEquals(
            LocalDateTime.of(2027, 2, 28, 9, 0),
            BirthdayNotificationScheduler.computeNextBirthdayDateTime(2, 29, LocalDateTime.of(2026, 3, 1, 0, 0))
        )
        assertEquals(
            LocalDateTime.of(2028, 2, 29, 9, 0),
            BirthdayNotificationScheduler.computeNextBirthdayDateTime(2, 29, LocalDateTime.of(2027, 3, 1, 0, 0))
        )

        // Cleared / invalid dates return null (cancels scheduled WorkManager work)
        assertNull(BirthdayNotificationScheduler.computeNextBirthdayDateTime(null, 14, beforeMorning))
        assertNull(BirthdayNotificationScheduler.computeNextBirthdayDateTime(12, null, beforeMorning))
        assertNull(BirthdayNotificationScheduler.computeNextBirthdayDateTime(0, 14, beforeMorning))
        assertNull(BirthdayNotificationScheduler.computeDelayMillis(null, null, beforeMorning, zone))

        val delay = BirthdayNotificationScheduler.computeDelayMillis(12, 14, beforeMorning, zone)
        assertNotNull(delay)
        assertEquals(90L * 60L * 1000L, delay)
    }

    @Test
    fun buildBirthdayMessage_handlesBlankAndNamedUsers() {
        val (namedTitle, namedBody) = BirthdayNotificationScheduler.buildBirthdayMessage("  Rahul  ")
        assertTrue(namedTitle.contains("Happy Birthday, Rahul!"))
        assertTrue(namedBody.isNotBlank())

        val (unnamedTitle, _) = BirthdayNotificationScheduler.buildBirthdayMessage("   ")
        assertTrue(unnamedTitle.startsWith("Happy Birthday!"))
        assertFalse(unnamedTitle.contains(","))
    }
}
