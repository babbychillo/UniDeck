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
import com.unideck.app.data.local.UniDeckDatabase
import com.unideck.app.data.local.resolveLiveSemester
import com.unideck.app.data.prefs.UserPreferencesRepository
import com.unideck.app.domain.PercentageFormatter
import com.unideck.app.domain.SkipTomorrowEvaluator
import com.unideck.app.widget.core.EXTRA_WIDGET_DESTINATION
import com.unideck.app.widget.core.WidgetDestination
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object SkipTomorrowAlertScheduler {
    const val CHANNEL_SKIP_TOMORROW_ALERTS = "skip_tomorrow_alerts"
    private const val ALARM_REQUEST_CODE = 4301
    private const val NOTIFICATION_ID = 4302

    fun createNotificationChannel(context: Context) {
        val appContext = context.applicationContext
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_SKIP_TOMORROW_ALERTS,
            "Skip tomorrow? alerts",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Evening warning only when skipping tomorrow would drop a course below its target"
        }
        manager.createNotificationChannel(channel)
    }

    fun cancelScheduledCheck(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildAlarmPendingIntent(appContext)
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    suspend fun scheduleNextCheck(context: Context) = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        createNotificationChannel(appContext)
        val prefs = UserPreferencesRepository(appContext).getPreferencesSync()
        if (!prefs.skipTomorrowAlertEnabled) {
            cancelScheduledCheck(appContext)
            return@withContext
        }
        val activeSem = UniDeckDatabase.getInstance(appContext).uniDeckDao()
            .getAllSemestersSync()
            .resolveLiveSemester()
        if (activeSem == null || activeSem.id in prefs.completedSemesterIds) {
            cancelScheduledCheck(appContext)
            return@withContext
        }

        val minutes = prefs.skipTomorrowAlertMinutes.coerceIn(0, 1439)
        val targetTime = LocalTime.of(minutes / 60, minutes % 60)
        val now = LocalDateTime.now()
        var triggerDateTime = LocalDateTime.of(now.toLocalDate(), targetTime)
        if (!triggerDateTime.isAfter(now.plusSeconds(5))) {
            triggerDateTime = triggerDateTime.plusDays(1)
        }
        val triggerMillis = triggerDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildAlarmPendingIntent(appContext)

        val canUseExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        if (canUseExact) {
            runCatching {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
            }.onFailure {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
            }
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
        }
    }

    suspend fun evaluateAndNotify(context: Context) = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        createNotificationChannel(appContext)

        val prefs = UserPreferencesRepository(appContext).getPreferencesSync()
        if (!prefs.skipTomorrowAlertEnabled) return@withContext
        if (!ReminderScheduler.hasNotificationPermission(appContext)) return@withContext

        val db = UniDeckDatabase.getInstance(appContext)
        val dao = db.uniDeckDao()
        val today = LocalDate.now()
        val semesters = dao.getAllSemestersSync()
        val activeSemester = semesters.resolveLiveSemester(today.toEpochDay()) ?: run {
            cancelScheduledCheck(appContext)
            return@withContext
        }
        if (activeSemester.id in prefs.completedSemesterIds) {
            cancelScheduledCheck(appContext)
            return@withContext
        }

        val courses = dao.getCoursesBySemesterSync(activeSemester.id)
        val schedules = dao.getSchedulesBySemesterSync(activeSemester.id)
        val oneOffs = dao.getAllOneOffClassesSync()
        val logs = dao.getAllAttendanceLogsSync()
        val holidays = dao.getAllHolidaysSync()
        val examDates = dao.getExamDatesBySemesterSync(activeSemester.id)

        val evaluation = SkipTomorrowEvaluator.evaluate(
            activeSemester = activeSemester,
            courses = courses,
            schedules = schedules,
            oneOffClasses = oneOffs,
            allLogs = logs,
            holidays = holidays,
            preferences = prefs,
            selectedDate = today,
            referenceToday = today,
            examDates = examDates
        )

        if (!evaluation.shouldNotify) return@withContext

        val atRisk = evaluation.atRiskCourses
        val title = if (atRisk.size == 1) {
            "Skip tomorrow? ${atRisk.first().displayLabel} drops below ${atRisk.first().targetPercent}%"
        } else {
            "Skip tomorrow? ${atRisk.size} courses would drop below target"
        }

        val body = if (atRisk.size == 1) {
            val item = atRisk.first()
            "Missing tomorrow moves ${item.displayLabel} from ${PercentageFormatter.formatCourse(item.currentPercent)} to ${PercentageFormatter.formatCourse(item.projectedPercent)}."
        } else {
            atRisk.joinToString(" • ") { item ->
                "${item.displayLabel} → ${PercentageFormatter.formatCourse(item.projectedPercent)}"
            }
        }

        val openIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_WIDGET_DESTINATION, WidgetDestination.TODAY.name)
        }
        val contentIntent = PendingIntent.getActivity(
            appContext,
            NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(appContext, CHANNEL_SKIP_TOMORROW_ALERTS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID, notification)
        }
    }

    private fun buildAlarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, SkipTomorrowAlertReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
