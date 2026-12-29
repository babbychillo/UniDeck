package com.unideck.app.notifications

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.unideck.app.MainActivity
import com.unideck.app.R
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.ComponentType
import com.unideck.app.data.local.UniDeckDatabase
import com.unideck.app.data.prefs.UserPreferencesRepository
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.widget.AttendanceRingWidget
import com.unideck.app.widget.TodaysScheduleWidget
import com.unideck.app.widget.UniDeckWidgetUpdater
import com.unideck.app.widget.core.EXTRA_WIDGET_DESTINATION
import com.unideck.app.widget.core.UniDeckWidgetRepository
import com.unideck.app.widget.core.WidgetDestination
import com.unideck.app.widget.core.WidgetStateKeys
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Handles direct notification action taps (Cancelled / Absent / Present) for a specific
 * class occurrence, persists the attendance log via [UniDeckWidgetRepository], updates the
 * notification in-place with live Room stats before auto-dismissing, refreshes home widgets,
 * and reschedules the next reminder.
 */
class AttendanceNotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val safeIntent = intent ?: return
        val appContext = context.applicationContext
        val pendingResult = runCatching { goAsync() }.getOrNull()
        val exceptionHandler = CoroutineExceptionHandler { _, _ -> }

        CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler).launch {
            try {
                runCatching {
                    val courseId = safeIntent.getLongExtra(ReminderScheduler.EXTRA_COURSE_ID, -1L)
                    val epochDay = safeIntent.getLongExtra(ReminderScheduler.EXTRA_EPOCH_DAY, -1L)
                    val startTime = safeIntent.getIntExtra(ReminderScheduler.EXTRA_START_TIME, -1)
                    val endTime = safeIntent.getIntExtra(ReminderScheduler.EXTRA_END_TIME, -1)
                    val componentType = safeIntent.getStringExtra(ReminderScheduler.EXTRA_COMPONENT)
                        ?: ComponentType.LECTURE
                    val rawStatus = safeIntent.getStringExtra(ReminderScheduler.EXTRA_STATUS)
                    val notificationId = safeIntent.getIntExtra(ReminderScheduler.EXTRA_NOTIFICATION_ID, -1)

                    val validStatus = when (rawStatus) {
                        AttendanceStatus.PRESENT,
                        AttendanceStatus.ABSENT,
                        AttendanceStatus.CANCELLED -> rawStatus
                        else -> null
                    }

                    if (courseId > 0L && epochDay >= 0L && validStatus != null) {
                        UniDeckWidgetRepository.markClassAttendance(
                            context = appContext,
                            courseId = courseId,
                            dateEpochDay = epochDay,
                            componentType = componentType,
                            targetStatus = validStatus,
                            partStartTime = startTime.takeIf { it >= 0 },
                            partEndTime = endTime.takeIf { it >= 0 }
                        )

                        invalidateAttendanceWidgetStates(appContext)
                        UniDeckWidgetUpdater.updateAllNow(appContext)

                        if (notificationId != -1 && ReminderScheduler.hasNotificationPermission(appContext)) {
                            postLiveConfirmationUpdate(
                                appContext = appContext,
                                notificationId = notificationId,
                                courseId = courseId,
                                componentType = componentType,
                                markedStatus = validStatus
                            )
                        }
                        ReminderScheduler.scheduleNextReminder(context = appContext)
                    }

                    if (notificationId != -1) {
                        delay(CONFIRMATION_AUTO_DISMISS_MS)
                        runCatching {
                            NotificationManagerCompat.from(appContext).cancel(notificationId)
                        }
                        ReminderScheduler.cancelSummaryIfNoChildren(appContext)
                    }
                }
            } finally {
                runCatching { pendingResult?.finish() }
            }
        }
    }

    private suspend fun postLiveConfirmationUpdate(
        appContext: Context,
        notificationId: Int,
        courseId: Long,
        componentType: String,
        markedStatus: String
    ) {
        val dao = UniDeckDatabase.getInstance(appContext).uniDeckDao()
        val prefs = UserPreferencesRepository(appContext).getPreferencesSync()
        val course = dao.getAllCoursesSync().firstOrNull { it.id == courseId } ?: return
        val courseLogs = dao.getAllAttendanceLogsSync().filter { it.courseId == courseId }
        val target = prefs.minAttendanceThreshold
        val stats = AcademicCalculator.computeAttendanceStats(
            logs = courseLogs,
            thresholdPercent = target,
            initialAttended = course.initialAttended,
            initialTotal = course.initialTotal
        )

        val shortTitle = ClassNotificationFormatter.formatShortTitle(
            shortName = course.shortName,
            courseName = course.name,
            courseCode = course.code,
            component = componentType
        )
        val summaryLine = ClassNotificationFormatter.formatMarkedSummary(
            status = markedStatus,
            stats = stats,
            targetPercent = target
        )

        val openIntent = Intent(appContext, MainActivity::class.java).apply {
            putExtra(EXTRA_WIDGET_DESTINATION, WidgetDestination.TODAY.routeKey)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            appContext,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val updated = NotificationCompat.Builder(appContext, ReminderScheduler.CHANNEL_CLASS_REMINDERS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(shortTitle)
            .setContentText(summaryLine)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .setTimeoutAfter(CONFIRMATION_AUTO_DISMISS_MS)
            .setGroup(ReminderScheduler.GROUP_ATTENDANCE_REMINDERS)
            .setContentIntent(contentIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(appContext).notify(notificationId, updated)
        }
    }

    private companion object {
        const val CONFIRMATION_AUTO_DISMISS_MS = 2500L
    }

    private suspend fun invalidateAttendanceWidgetStates(context: Context) {
        val manager = GlanceAppWidgetManager(context)
        val now = System.currentTimeMillis()
        val targets = listOf(
            TodaysScheduleWidget::class.java,
            AttendanceRingWidget::class.java
        )
        for (widgetClass in targets) {
            val ids = runCatching { manager.getGlanceIds(widgetClass) }.getOrDefault(emptyList())
            for (id in ids) {
                runCatching {
                    updateAppWidgetState(
                        context = context,
                        definition = PreferencesGlanceStateDefinition,
                        glanceId = id
                    ) { prefs ->
                        prefs.toMutablePreferences().apply {
                            this[WidgetStateKeys.LAST_UPDATED_MS] = now
                        }
                    }
                }
            }
        }
    }
}
