package com.unideck.app.notifications

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

object BirthdayNotificationScheduler {

    /**
     * Checks whether [date] matches the user's saved birthday.
     * For Feb 29 birthdays on non-leap years, celebrates on Feb 28.
     */
    fun isUserBirthday(
        birthMonth: Int?,
        birthDay: Int?,
        date: LocalDate = LocalDate.now()
    ): Boolean {
        val month = birthMonth?.takeIf { it in 1..12 } ?: return false
        val day = birthDay?.takeIf { it in 1..31 } ?: return false
        val maxDayInYear = YearMonth.of(date.year, month).lengthOfMonth()
        val effectiveDay = day.coerceAtMost(maxDayInYear)
        return date.monthValue == month && date.dayOfMonth == effectiveDay
    }

    /**
     * Formats the time-based greeting shown on the Today header.
     * - On the user's birthday: returns `"Happy Birthday, <Name>! 🎉"` (or `"Happy Birthday! 🎉"` if name is blank).
     * - On regular days: returns null if [userName] is blank so nothing looks empty.
     */
    fun formatTimeGreeting(
        userName: String,
        birthMonth: Int?,
        birthDay: Int?,
        now: LocalDateTime = LocalDateTime.now()
    ): String? {
        val trimmed = userName.trim()
        if (isUserBirthday(birthMonth, birthDay, now.toLocalDate())) {
            return if (trimmed.isNotEmpty()) {
                "Happy Birthday, $trimmed! \uD83C\uDF89"
            } else {
                "Happy Birthday! \uD83C\uDF89"
            }
        }
        if (trimmed.isEmpty()) return null
        return when (now.hour) {
            in 5..11 -> "Good morning, $trimmed"
            in 12..16 -> "Good afternoon, $trimmed"
            in 17..20 -> "Good evening, $trimmed"
            in 21..22 -> "Good night, $trimmed"
            else -> "Still up, $trimmed?"
        }
    }

    fun formatBirthdateDisplay(birthMonth: Int?, birthDay: Int?): String? {
        val month = birthMonth?.takeIf { it in 1..12 } ?: return null
        val day = birthDay?.takeIf { it in 1..31 } ?: return null
        val maxDays = YearMonth.of(2024, month).lengthOfMonth() // 2024 leap year allows Feb 29
        val safeDay = day.coerceAtMost(maxDays)
        val monthName = Month.of(month).getDisplayName(TextStyle.FULL, Locale.getDefault())
        return "$monthName $safeDay"
    }

    /**
     * Returns a clean (title, body) pair for the user's in-app birthday banner.
     * Drops the comma/name cleanly when [userName] is blank.
     */
    fun buildBirthdayMessage(userName: String): Pair<String, String> {
        val trimmed = userName.trim()
        val greetingPrefix = if (trimmed.isNotEmpty()) "Happy Birthday, $trimmed!" else "Happy Birthday!"
        return "$greetingPrefix \uD83C\uDF89" to
            "Wishing you a fantastic year ahead with great grades, smooth semesters, and zero attendance stress!"
    }
}
