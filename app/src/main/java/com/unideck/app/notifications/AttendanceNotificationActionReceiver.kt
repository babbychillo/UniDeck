package com.unideck.app.notifications

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.ComponentType
import com.unideck.app.widget.AttendanceRingWidget
import com.unideck.app.widget.TodaysScheduleWidget
import com.unideck.app.widget.UniDeckWidgetUpdater
import com.unideck.app.widget.core.UniDeckWidgetRepository
import com.unideck.app.widget.core.WidgetStateKeys
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Handles direct notification action taps (Cancelled / Absent / Present) for a specific
 * class occurrence, persists the attendance log via [UniDeckWidgetRepository], cancels only
 * that notification (and the group summary if empty), and immediately refreshes home widgets.
 */
class AttendanceNotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val pendingResult = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val courseId = intent.getLongExtra(ReminderScheduler.EXTRA_COURSE_ID, -1L)
                val epochDay = intent.getLongExtra(ReminderScheduler.EXTRA_EPOCH_DAY, -1L)
                val startTime = intent.getIntExtra(ReminderScheduler.EXTRA_START_TIME, -1)
                val endTime = intent.getIntExtra(ReminderScheduler.EXTRA_END_TIME, -1)
                val componentType = intent.getStringExtra(ReminderScheduler.EXTRA_COMPONENT)
                    ?: ComponentType.LECTURE
                val rawStatus = intent.getStringExtra(ReminderScheduler.EXTRA_STATUS)
                val notificationId = intent.getIntExtra(ReminderScheduler.EXTRA_NOTIFICATION_ID, -1)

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
                }

                if (notificationId != -1) {
                    runCatching {
                        NotificationManagerCompat.from(appContext).cancel(notificationId)
                    }
                    val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    if (nm != null) {
                        val remainingChildren = runCatching {
                            nm.activeNotifications.count { sbn ->
                                sbn.id != ReminderScheduler.ATTENDANCE_SUMMARY_NOTIFICATION_ID &&
                                    sbn.notification.group == ReminderScheduler.GROUP_ATTENDANCE_REMINDERS
                            }
                        }.getOrDefault(0)
                        if (remainingChildren == 0) {
                            runCatching {
                                nm.cancel(ReminderScheduler.ATTENDANCE_SUMMARY_NOTIFICATION_ID)
                            }
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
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
