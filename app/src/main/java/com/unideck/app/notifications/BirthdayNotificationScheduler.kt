package com.unideck.app.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.unideck.app.MainActivity
import com.unideck.app.R
import com.unideck.app.data.prefs.EmptyStateCompanion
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
            description = "12:01 AM personalized birthday greeting from your UniDeck buddy"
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
     * Returns the in-character (title, body) pair for the active animal companion.
     * Drops the comma/name cleanly when [userName] is blank.
     */
    fun buildBirthdayMessage(
        companion: EmptyStateCompanion,
        userName: String
    ): Pair<String, String> {
        val trimmed = userName.trim()
        val greetingPrefix = if (trimmed.isNotEmpty()) "Happy Birthday, $trimmed!" else "Happy Birthday!"
        return when (companion) {
            EmptyStateCompanion.CAT ->
                "$greetingPrefix \uD83D\uDC31\uD83C\uDF82" to
                    "Purring extra loud for you today. Hope your year is cozy, nap-filled, and 100% stress-free!"
            EmptyStateCompanion.SHEEP ->
                "$greetingPrefix \uD83D\uDC11\uD83C\uDF82" to
                    "Baa-rilliant day to celebrate you! Wishing you a soft, peaceful, and amazing year ahead!"
            EmptyStateCompanion.OWL ->
                "$greetingPrefix \uD83E\uDD89\uD83C\uDF82" to
                    "Hoo's turning a year wiser today? You! Wishing you sharp focus and an unforgettable year!"
            EmptyStateCompanion.FROG ->
                "$greetingPrefix \uD83D\uDC38\uD83C\uDF82" to
                    "Hoppy Birthday! Leaping into your new year with big wins and zero attendance stress!"
            EmptyStateCompanion.PENGUIN ->
                "$greetingPrefix \uD83D\uDC27\uD83C\uDF82" to
                    "Waddling over with the coolest birthday wishes for you. Have an awesome year ahead!"
            EmptyStateCompanion.BUNNY ->
                "$greetingPrefix \uD83D\uDC30\uD83C\uDF82" to
                    "Some-bunny is celebrating today! Wishing you tons of joy, energy, and great grades!"
            EmptyStateCompanion.BEE ->
                "$greetingPrefix \uD83D\uDC1D\uD83C\uDF82" to
                    "Buzzing by at 12:01 AM to wish you the sweetest birthday and a brilliant year ahead!"
            EmptyStateCompanion.DUCK ->
                "$greetingPrefix \uD83E\uDD86\uD83C\uDF82" to
                    "Quack-tastic day to celebrate you! Wishing you smooth sailing and a super fun year!"
        }
    }

    fun companionEmoji(companion: EmptyStateCompanion): String = when (companion) {
        EmptyStateCompanion.CAT -> "\uD83D\uDC31"
        EmptyStateCompanion.SHEEP -> "\uD83D\uDC11"
        EmptyStateCompanion.OWL -> "\uD83E\uDD89"
        EmptyStateCompanion.FROG -> "\uD83D\uDC38"
        EmptyStateCompanion.PENGUIN -> "\uD83D\uDC27"
        EmptyStateCompanion.BUNNY -> "\uD83D\uDC30"
        EmptyStateCompanion.BEE -> "\uD83D\uDC1D"
        EmptyStateCompanion.DUCK -> "\uD83E\uDD86"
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
        companion: EmptyStateCompanion,
        userName: String
    ) {
        if (!ReminderScheduler.hasNotificationPermission(context)) return
        createNotificationChannel(context)

        val (title, body) = buildBirthdayMessage(companion, userName)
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

        val largeIcon = runCatching { renderCompanionLargeIconBitmap(companion) }.getOrNull()

        val builder = NotificationCompat.Builder(context, CHANNEL_BIRTHDAY_WISHES)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)

        if (largeIcon != null) {
            builder.setLargeIcon(largeIcon)
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(BIRTHDAY_NOTIFICATION_ID, builder.build())
        }
    }

    private fun renderCompanionLargeIconBitmap(companion: EmptyStateCompanion): Bitmap {
        val sizePx = 192
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgColor = when (companion) {
            EmptyStateCompanion.CAT -> Color.parseColor("#2B2340")
            EmptyStateCompanion.SHEEP -> Color.parseColor("#1E3342")
            EmptyStateCompanion.OWL -> Color.parseColor("#2A281F")
            EmptyStateCompanion.FROG -> Color.parseColor("#163326")
            EmptyStateCompanion.PENGUIN -> Color.parseColor("#132D46")
            EmptyStateCompanion.BUNNY -> Color.parseColor("#3B2034")
            EmptyStateCompanion.BEE -> Color.parseColor("#382E12")
            EmptyStateCompanion.DUCK -> Color.parseColor("#17363B")
        }
        val ringColor = when (companion) {
            EmptyStateCompanion.CAT -> Color.parseColor("#A78BFA")
            EmptyStateCompanion.SHEEP -> Color.parseColor("#7DD3FC")
            EmptyStateCompanion.OWL -> Color.parseColor("#FBBF24")
            EmptyStateCompanion.FROG -> Color.parseColor("#34D399")
            EmptyStateCompanion.PENGUIN -> Color.parseColor("#60A5FA")
            EmptyStateCompanion.BUNNY -> Color.parseColor("#F472B6")
            EmptyStateCompanion.BEE -> Color.parseColor("#FACC15")
            EmptyStateCompanion.DUCK -> Color.parseColor("#2DD4BF")
        }

        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val radius = sizePx * 0.46f

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, radius, bgPaint)

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ringColor
            style = Paint.Style.STROKE
            strokeWidth = 8f
        }
        canvas.drawCircle(cx, cy, radius - 4f, ringPaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 92f
            textAlign = Paint.Align.CENTER
        }
        val emoji = companionEmoji(companion)
        val bounds = Rect()
        textPaint.getTextBounds(emoji, 0, emoji.length, bounds)
        val baseline = cy - bounds.exactCenterY()
        canvas.drawText(emoji, cx, baseline, textPaint)

        return bitmap
    }
}
