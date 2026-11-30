package com.unideck.app.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.unideck.app.MainActivity
import com.unideck.app.R
import com.unideck.app.data.prefs.UserPreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Month
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

object BirthdayNotificationScheduler {

    const val CHANNEL_BIRTHDAY_WISHES = "birthday_wishes"
    const val EXTRA_OPEN_BIRTHDAY_TODAY = "extra_open_birthday_today"

    private const val BIRTHDAY_ALARM_REQUEST_CODE = 4201
    private const val BIRTHDAY_NOTIFICATION_ID = 4202

    fun createNotificationChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_BIRTHDAY_WISHES,
            "Birthday Wishes",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "12:01 AM personalized birthday greeting from UniDeck"
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }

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
     * Computes the exact epoch milliseconds for the next upcoming birthday at 00:01 (12:01 AM) local time.
     * When [forceNextYear] is true (used right after the 12:01 AM receiver fires), schedules for next year.
     */
    fun computeNextBirthdayTriggerMillis(
        birthMonth: Int,
        birthDay: Int,
        now: LocalDateTime = LocalDateTime.now(),
        zone: ZoneId = ZoneId.systemDefault(),
        forceNextYear: Boolean = false
    ): Long {
        val safeMonth = birthMonth.coerceIn(1, 12)
        var targetYear = if (forceNextYear) now.year + 1 else now.year
        var clampedDay = birthDay.coerceIn(1, YearMonth.of(targetYear, safeMonth).lengthOfMonth())
        var target = LocalDateTime.of(targetYear, safeMonth, clampedDay, 0, 1, 0)
        if (!target.isAfter(now)) {
            targetYear += 1
            clampedDay = birthDay.coerceIn(1, YearMonth.of(targetYear, safeMonth).lengthOfMonth())
            target = LocalDateTime.of(targetYear, safeMonth, clampedDay, 0, 1, 0)
        }
        return target.atZone(zone).toInstant().toEpochMilli()
    }

    /**
     * Returns a clean (title, body) pair for the user's birthday wish.
     * Drops the comma/name cleanly when [userName] is blank.
     */
    fun buildBirthdayMessage(userName: String): Pair<String, String> {
        val trimmed = userName.trim()
        val greetingPrefix = if (trimmed.isNotEmpty()) "Happy Birthday, $trimmed!" else "Happy Birthday!"
        return "$greetingPrefix \uD83C\uDF89" to
            "Wishing you a fantastic year ahead with great grades, smooth semesters, and zero attendance stress!"
    }

    suspend fun scheduleFromPreferences(context: Context) = withContext(Dispatchers.IO) {
        val prefs = UserPreferencesRepository(context).getPreferencesSync()
        scheduleBirthdayAlarm(
            context = context,
            birthMonth = prefs.birthMonth,
            birthDay = prefs.birthDay
        )
    }

    fun scheduleBirthdayAlarm(
        context: Context,
        birthMonth: Int?,
        birthDay: Int?,
        forceNextYear: Boolean = false
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        cancelBirthdayAlarm(context)

        val month = birthMonth?.takeIf { it in 1..12 } ?: return
        val day = birthDay?.takeIf { it in 1..31 } ?: return

        createNotificationChannel(context)
        val triggerMillis = computeNextBirthdayTriggerMillis(
            birthMonth = month,
            birthDay = day,
            forceNextYear = forceNextYear
        )

        val intent = Intent(context, BirthdayNotificationReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            BIRTHDAY_ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canUseExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        if (canUseExact) {
            runCatching {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerMillis,
                    pendingIntent
                )
            }.onFailure {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerMillis,
                    pendingIntent
                )
            }
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerMillis,
                pendingIntent
            )
        }
    }

    fun cancelBirthdayAlarm(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, BirthdayNotificationReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            BIRTHDAY_ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun postBirthdayNotification(
        context: Context,
        userName: String
    ) {
        if (!ReminderScheduler.hasNotificationPermission(context)) return
        createNotificationChannel(context)

        val (title, body) = buildBirthdayMessage(userName)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_BIRTHDAY_TODAY, true)
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            BIRTHDAY_NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_BIRTHDAY_WISHES)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)

        runCatching {
            NotificationManagerCompat.from(context).notify(BIRTHDAY_NOTIFICATION_ID, builder.build())
        }
    }
}
