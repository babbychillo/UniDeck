package com.unideck.app.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.Month
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale
import java.util.concurrent.TimeUnit

object BirthdayNotificationScheduler {

    const val UNIQUE_WORK_NAME = "unideck_birthday_notification"
    const val CHANNEL_ID = "birthday_notifications"
    const val NOTIFICATION_ID = 4210

    // Internal local-time delivery hour (never surfaced in UI copy).
    private val DELIVERY_TIME: LocalTime = LocalTime.of(9, 0)
    private const val PREFS_NAME = "unideck_birthday_state"
    private const val KEY_LAST_NOTIFIED_YEAR = "last_notified_year"

    /**
     * Checks whether [date] matches the user's saved birthday (`1..12` month, `1..31` day).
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
     * Computes the next birthday trigger [LocalDateTime] at internal local delivery time.
     * Handles Feb 29 birthdays gracefully by using Feb 28 in non-leap years.
     * Returns null when [birthMonth] or [birthDay] is missing or out of valid range.
     */
    fun computeNextBirthdayDateTime(
        birthMonth: Int?,
        birthDay: Int?,
        now: LocalDateTime = LocalDateTime.now()
    ): LocalDateTime? {
        val month = birthMonth?.takeIf { it in 1..12 } ?: return null
        val day = birthDay?.takeIf { it in 1..31 } ?: return null

        val thisYearMaxDay = YearMonth.of(now.year, month).lengthOfMonth()
        val thisYearCandidate = LocalDateTime.of(
            LocalDate.of(now.year, month, day.coerceAtMost(thisYearMaxDay)),
            DELIVERY_TIME
        )
        if (thisYearCandidate.isAfter(now)) {
            return thisYearCandidate
        }

        val nextYear = now.year + 1
        val nextYearMaxDay = YearMonth.of(nextYear, month).lengthOfMonth()
        return LocalDateTime.of(
            LocalDate.of(nextYear, month, day.coerceAtMost(nextYearMaxDay)),
            DELIVERY_TIME
        )
    }

    /**
     * Handles late-boot / timezone-change / time-set on the user's birthday itself:
     * if today is their birthday, 09:00 has already passed, and this year has not yet been
     * notified, returns a short immediate catch-up delay instead of skipping to next year.
     */
    fun shouldFireLateBirthdayCatchUp(
        context: Context,
        birthMonth: Int?,
        birthDay: Int?,
        now: LocalDateTime = LocalDateTime.now()
    ): Boolean {
        if (!isUserBirthday(birthMonth, birthDay, now.toLocalDate())) return false
        if (now.toLocalTime().isBefore(DELIVERY_TIME)) return false
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastYear = prefs.getInt(KEY_LAST_NOTIFIED_YEAR, -1)
        return lastYear < now.year
    }

    fun markBirthdayNotifiedForYear(context: Context, year: Int = LocalDate.now().year) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_LAST_NOTIFIED_YEAR, year).apply()
    }

    /**
     * Computes the positive millisecond delay from [now] until the next birthday notification,
     * or null when no valid birthdate is configured.
     */
    fun computeDelayMillis(
        birthMonth: Int?,
        birthDay: Int?,
        now: LocalDateTime = LocalDateTime.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long? {
        val target = computeNextBirthdayDateTime(birthMonth, birthDay, now) ?: return null
        val nowMillis = now.atZone(zoneId).toInstant().toEpochMilli()
        val targetMillis = target.atZone(zoneId).toInstant().toEpochMilli()
        return (targetMillis - nowMillis).coerceAtLeast(1_000L)
    }

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Birthday Wishes",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Offline local birthday wish notifications"
        }
        manager.createNotificationChannel(channel)
    }

    /**
     * Schedules the next offline local birthday notification via WorkManager,
     * or cancels any pending work when no valid birthdate is set.
     */
    fun scheduleNextBirthday(
        context: Context,
        birthMonth: Int?,
        birthDay: Int?
    ) {
        val appContext = context.applicationContext
        val now = LocalDateTime.now()
        val delayMillis = if (shouldFireLateBirthdayCatchUp(appContext, birthMonth, birthDay, now)) {
            markBirthdayNotifiedForYear(appContext, now.year)
            5_000L
        } else {
            computeDelayMillis(birthMonth, birthDay, now)
        }
        if (delayMillis == null) {
            cancelBirthdayNotification(appContext)
            return
        }
        createNotificationChannel(appContext)
        val request = OneTimeWorkRequestBuilder<BirthdayNotificationWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .build()
        runCatching {
            WorkManager.getInstance(appContext).enqueueUniqueWork(
                UNIQUE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }

    /**
     * Cancels any scheduled offline birthday WorkManager job and clears any active notification.
     */
    fun cancelBirthdayNotification(context: Context) {
        val appContext = context.applicationContext
        runCatching {
            WorkManager.getInstance(appContext).cancelUniqueWork(UNIQUE_WORK_NAME)
        }
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        runCatching { manager?.cancel(NOTIFICATION_ID) }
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
     * Returns a clean (title, body) pair for the user's in-app birthday banner and notification.
     * Drops the comma/name cleanly when [userName] is blank.
     */
    fun buildBirthdayMessage(userName: String): Pair<String, String> {
        val trimmed = userName.trim()
        val greetingPrefix = if (trimmed.isNotEmpty()) "Happy Birthday, $trimmed!" else "Happy Birthday!"
        return "$greetingPrefix \uD83C\uDF89" to
            "Wishing you a great year ahead with strong grades and smooth semesters."
    }
}
