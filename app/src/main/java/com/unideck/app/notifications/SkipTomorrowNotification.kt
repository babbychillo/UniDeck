package com.unideck.app.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.unideck.app.MainActivity
import com.unideck.app.R
import com.unideck.app.data.local.UniDeckDatabase
import com.unideck.app.data.prefs.UserPreferencesRepository
import com.unideck.app.domain.AcademicCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

object SkipTomorrowAlertScheduler {
    const val CHANNEL_ID = "skip_tomorrow_alerts"
    private const val REQUEST_CODE = 42077
    const val NOTIFICATION_ID = 42078

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Skip tomorrow? forecast",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Evening heads-up when skipping tomorrow's classes would drop a course below its target."
        }
        manager.createNotificationChannel(channel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun schedule(context: Context, enabled: Boolean, minutesOfDay: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, SkipTomorrowAlertReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pending)
        if (!enabled) return

        ensureChannel(context)
        val now = ZonedDateTime.now()
        val hour = (minutesOfDay / 60).coerceIn(0, 23)
        val minute = (minutesOfDay % 60).coerceIn(0, 59)
        var trigger = now.with(LocalTime.of(hour, minute, 0))
        if (!trigger.isAfter(now)) {
            trigger = trigger.plusDays(1)
        }
        val triggerMs = trigger.toInstant().toEpochMilli()
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pending)
    }
}

class SkipTomorrowAlertReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = UserPreferencesRepository(context).getPreferencesSync()
                // Reschedule for tomorrow evening regardless of whether today fired a notification
                SkipTomorrowAlertScheduler.schedule(
                    context = context,
                    enabled = prefs.skipTomorrowAlertEnabled,
                    minutesOfDay = prefs.skipTomorrowAlertMinutes
                )
                if (!prefs.skipTomorrowAlertEnabled) return@launch
                if (!SkipTomorrowAlertScheduler.hasNotificationPermission(context)) return@launch

                val db = UniDeckDatabase.getInstance(context).uniDeckDao()
                val semesters = db.observeSemesters().first()
                val active = semesters.firstOrNull { it.isCurrent } ?: semesters.lastOrNull() ?: return@launch
                if (active.id in prefs.completedSemesterIds) return@launch

                val courses = db.observeCoursesBySemester(active.id).first()
                val schedules = db.observeSchedulesBySemester(active.id).first()
                val logs = db.observeAllAttendanceLogs().first()
                val holidays = db.observeHolidaysBySemester(active.id).first()
                val exams = db.observeExamDatesBySemester(active.id).first()

                val forecast = AcademicCalculator.computeSkipTomorrowForecast(
                    courses = courses,
                    schedules = schedules,
                    allLogs = logs,
                    targetDate = LocalDate.now().plusDays(1),
                    semesterStartEpochDay = active.startDateEpochDay,
                    semesterEndEpochDay = active.endDateEpochDay,
                    holidayEpochDays = holidays.mapTo(HashSet()) { it.dateEpochDay },
                    examDates = exams,
                    weekendDaySwaps = prefs.weekendDaySwaps,
                    statusRules = prefs.attendanceStatusRules,
                    thresholdProvider = { course, compTypes ->
                        prefs.effectiveMinAttendanceForCourse(course, compTypes)
                    }
                )
                if (forecast.isHolidayOrExam || forecast.riskyImpacts.isEmpty()) return@launch

                SkipTomorrowAlertScheduler.ensureChannel(context)
                val openIntent = PendingIntent.getActivity(
                    context,
                    0,
                    Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val body = forecast.riskyImpacts.joinToString(" • ") {
                    "${it.course.code}: ${"%.1f".format(it.afterSkipPct)}% (min ${it.targetThreshold}%)"
                }
                val notification = NotificationCompat.Builder(context, SkipTomorrowAlertScheduler.CHANNEL_ID)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle(forecast.headline())
                    .setContentText(body)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                    .setAutoCancel(true)
                    .setContentIntent(openIntent)
                    .build()

                NotificationManagerCompat.from(context)
                    .notify(SkipTomorrowAlertScheduler.NOTIFICATION_ID, notification)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
