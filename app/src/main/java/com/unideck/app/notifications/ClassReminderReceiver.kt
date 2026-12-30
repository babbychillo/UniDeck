package com.unideck.app.notifications

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.unideck.app.MainActivity
import com.unideck.app.R
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.ComponentType
import com.unideck.app.data.local.UniDeckDatabase
import com.unideck.app.data.prefs.UserPreferencesRepository
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.widget.core.EXTRA_WIDGET_DESTINATION
import com.unideck.app.widget.core.WidgetDestination
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Objects

class ClassReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val safeIntent = intent ?: return
        val appContext = context.applicationContext
        val pendingResult = runCatching { goAsync() }.getOrNull()
        val exceptionHandler = CoroutineExceptionHandler { _, _ -> }

        CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler).launch {
            try {
                runCatching {
                    ReminderScheduler.createNotificationChannels(appContext)
                    ReminderScheduler.cancelLiveOngoingClassNotification(appContext)

                    val isTestReminder = safeIntent.getBooleanExtra(ReminderScheduler.EXTRA_IS_TEST_REMINDER, false)
                    val isDeadlineReminder = safeIntent.getBooleanExtra(ReminderScheduler.EXTRA_IS_DEADLINE_REMINDER, false)
                    val isReevalWakeup = safeIntent.getBooleanExtra(ReminderScheduler.EXTRA_IS_REEVAL_WAKEUP, false)
                    if (isReevalWakeup) {
                        ReminderScheduler.scheduleNextReminder(context = appContext)
                        return@runCatching
                    }
                    val subject = safeIntent.getStringExtra(ReminderScheduler.EXTRA_SUBJECT) ?: "Upcoming Class"
                    val courseId = safeIntent.getLongExtra(ReminderScheduler.EXTRA_COURSE_ID, -1L)
                    val courseName = safeIntent.getStringExtra(ReminderScheduler.EXTRA_COURSE_NAME)
                        ?.takeIf { it.isNotBlank() }
                        ?: subject.substringAfter("•", subject).trim()
                    val epochDay = safeIntent.getLongExtra(ReminderScheduler.EXTRA_EPOCH_DAY, -1L)
                    val slotId = safeIntent.getLongExtra(ReminderScheduler.EXTRA_SLOT_ID, -1L)
                    val startTime = safeIntent.getIntExtra(ReminderScheduler.EXTRA_START_TIME, -1)
                    val endTime = safeIntent.getIntExtra(ReminderScheduler.EXTRA_END_TIME, -1)
                    val time = safeIntent.getStringExtra(ReminderScheduler.EXTRA_TIME) ?: ""
                    val room = safeIntent.getStringExtra(ReminderScheduler.EXTRA_ROOM) ?: ""
                    val professor = safeIntent.getStringExtra(ReminderScheduler.EXTRA_PROFESSOR) ?: ""
                    val component = safeIntent.getStringExtra(ReminderScheduler.EXTRA_COMPONENT) ?: ComponentType.LECTURE
                    val occurrenceKey = safeIntent.getStringExtra(ReminderScheduler.EXTRA_OCCURRENCE_KEY)
                    val triggerMillis = safeIntent.getLongExtra(ReminderScheduler.EXTRA_TRIGGER_MILLIS, 0L)
                    val classStartMillis = safeIntent.getLongExtra(ReminderScheduler.EXTRA_CLASS_START_MILLIS, 0L)
                    val classEndMillis = safeIntent.getLongExtra(ReminderScheduler.EXTRA_CLASS_END_MILLIS, 0L)

                    if (isTestReminder || isDeadlineReminder) {
                        if (ReminderScheduler.hasNotificationPermission(appContext)) {
                            val explicitNotifId = safeIntent.getIntExtra(ReminderScheduler.EXTRA_NOTIFICATION_ID, -1)
                            val notifId = if (isDeadlineReminder) {
                                if (explicitNotifId > 0) explicitNotifId else ReminderScheduler.DEADLINE_NOTIFICATION_ID
                            } else {
                                ReminderScheduler.TEST_NOTIFICATION_ID
                            }
                            postSimpleReminderNotification(
                                appContext = appContext,
                                notificationId = notifId,
                                title = subject,
                                detailLine = ReminderScheduler.formatReminderDetailLine(
                                    time = time,
                                    room = room,
                                    professor = professor
                                ),
                                requestCode = notifId
                            )
                        }
                        if (isDeadlineReminder) {
                            ReminderScheduler.scheduleNextReminder(context = appContext)
                        }
                        return@runCatching
                    }

                    val nowMillis = System.currentTimeMillis()
                    val alreadyFired = occurrenceKey != null &&
                        ReminderScheduler.isOccurrenceRecentlyFired(appContext, occurrenceKey, nowMillis)
                    val shouldFire = ReminderScheduler.shouldFireReminder(
                        triggerMillis = triggerMillis,
                        classStartMillis = classStartMillis,
                        classEndMillis = classEndMillis,
                        nowMillis = nowMillis,
                        alreadyFired = alreadyFired
                    )

                    if (shouldFire) {
                        if (occurrenceKey != null) {
                            ReminderScheduler.markOccurrenceFired(
                                context = appContext,
                                occurrenceKey = occurrenceKey,
                                triggerMillis = triggerMillis
                            )
                        }

                        if (ReminderScheduler.hasNotificationPermission(appContext)) {
                            val notificationId = if (courseId > 0L && epochDay >= 0L) {
                                ReminderScheduler.notificationIdForClass(
                                    courseId = courseId,
                                    epochDay = epochDay,
                                    slotId = slotId,
                                    startTime = startTime
                                )
                            } else {
                                ReminderScheduler.notificationIdForOccurrence(occurrenceKey)
                            }

                            val formatted = buildNotificationContentFromRoom(
                                appContext = appContext,
                                courseId = courseId,
                                courseName = courseName,
                                epochDay = epochDay,
                                startTime = startTime,
                                endTime = endTime,
                                component = component,
                                professor = professor,
                                timeWindow = time,
                                room = room
                            )

                            if (formatted != null) {
                                postClassAttendanceNotification(
                                    appContext = appContext,
                                    notificationId = notificationId,
                                    courseId = courseId,
                                    epochDay = epochDay,
                                    slotId = slotId,
                                    startTime = startTime,
                                    endTime = endTime,
                                    component = component,
                                    formatted = formatted
                                )
                            }
                        }
                    }

                    ReminderScheduler.scheduleNextReminder(
                        context = appContext,
                        excludeOccurrenceKey = occurrenceKey
                    )
                }
            } finally {
                runCatching { pendingResult?.finish() }
            }
        }
    }

    private suspend fun buildNotificationContentFromRoom(
        appContext: Context,
        courseId: Long,
        courseName: String,
        epochDay: Long,
        startTime: Int,
        endTime: Int,
        component: String,
        professor: String,
        timeWindow: String,
        room: String
    ): FormattedClassNotification? {
        val prefs = UserPreferencesRepository(appContext).getPreferencesSync()
        val target = prefs.minAttendanceThreshold
        if (courseId <= 0L) {
            val emptyStats = AcademicCalculator.computeAttendanceStats(emptyList(), target)
            return ClassNotificationFormatter.buildNotificationContent(
                shortName = null,
                courseName = courseName,
                courseCode = "",
                component = component,
                professor = professor,
                startTime = startTime,
                use24Hour = prefs.use24HourFormat,
                timeWindow = timeWindow,
                room = room,
                stats = emptyStats,
                targetPercent = target
            )
        }

        val dao = UniDeckDatabase.getInstance(appContext).uniDeckDao()
        val course = dao.getAllCoursesSync().firstOrNull { it.id == courseId }
        val allLogs = dao.getAllAttendanceLogsSync()
        val courseLogs = allLogs.filter { it.courseId == courseId }

        if (epochDay >= 0L) {
            val alreadyMarked = courseLogs.any { log ->
                log.dateEpochDay == epochDay &&
                    log.componentType.equals(component, ignoreCase = true) &&
                    !log.isManualEntry &&
                    (
                        (startTime >= 0 && log.customStartTime == startTime && (endTime < 0 || log.customEndTime == endTime)) ||
                            (log.customStartTime == null && log.customEndTime == null)
                        )
            }
            if (alreadyMarked) {
                return null
            }
        }

        val stats = AcademicCalculator.computeAttendanceStats(
            logs = courseLogs,
            thresholdPercent = target,
            initialAttended = course?.initialAttended ?: 0,
            initialTotal = course?.initialTotal ?: 0
        )

        return ClassNotificationFormatter.buildNotificationContent(
            shortName = course?.shortName,
            courseName = course?.name ?: courseName,
            courseCode = course?.code.orEmpty(),
            component = component,
            professor = professor,
            startTime = startTime,
            use24Hour = prefs.use24HourFormat,
            timeWindow = timeWindow,
            room = room,
            stats = stats,
            targetPercent = target
        )
    }

    private fun postClassAttendanceNotification(
        appContext: Context,
        notificationId: Int,
        courseId: Long,
        epochDay: Long,
        slotId: Long,
        startTime: Int,
        endTime: Int,
        component: String,
        formatted: FormattedClassNotification
    ) {
        if (!ReminderScheduler.hasNotificationPermission(appContext)) return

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

        val notifExtras = Bundle().apply {
            putLong(ReminderScheduler.EXTRA_COURSE_ID, courseId)
            putLong(ReminderScheduler.EXTRA_EPOCH_DAY, epochDay)
            putInt(ReminderScheduler.EXTRA_START_TIME, startTime)
            putInt(ReminderScheduler.EXTRA_END_TIME, endTime)
            putString(ReminderScheduler.EXTRA_COMPONENT, component)
        }

        val builder = NotificationCompat.Builder(appContext, ReminderScheduler.CHANNEL_CLASS_REMINDERS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setSubText(formatted.subText)
            .setContentTitle(formatted.title)
            .setContentText(formatted.contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(formatted.bigText))
            .addExtras(notifExtras)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setGroup(ReminderScheduler.GROUP_ATTENDANCE_REMINDERS)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setOngoing(false)

        if (courseId > 0L && epochDay >= 0L) {
            val actions = listOf(
                "Cancelled" to AttendanceStatus.CANCELLED,
                "Absent" to AttendanceStatus.ABSENT,
                "Present" to AttendanceStatus.PRESENT
            )
            actions.forEach { (label, status) ->
                val actionIntent = Intent(appContext, AttendanceNotificationActionReceiver::class.java).apply {
                    action = "com.unideck.app.action.MARK_ATTENDANCE_$status"
                    putExtra(ReminderScheduler.EXTRA_COURSE_ID, courseId)
                    putExtra(ReminderScheduler.EXTRA_EPOCH_DAY, epochDay)
                    putExtra(ReminderScheduler.EXTRA_SLOT_ID, slotId)
                    putExtra(ReminderScheduler.EXTRA_START_TIME, startTime)
                    putExtra(ReminderScheduler.EXTRA_END_TIME, endTime)
                    putExtra(ReminderScheduler.EXTRA_COMPONENT, component)
                    putExtra(ReminderScheduler.EXTRA_STATUS, status)
                    putExtra(ReminderScheduler.EXTRA_NOTIFICATION_ID, notificationId)
                }
                val actionRequestCode = Objects.hash(courseId, epochDay, slotId, startTime, status) and 0x7FFFFFFF
                val actionPendingIntent = PendingIntent.getBroadcast(
                    appContext,
                    actionRequestCode,
                    actionIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder.addAction(0, label, actionPendingIntent)
            }
        }

        val summaryNotification = NotificationCompat.Builder(appContext, ReminderScheduler.CHANNEL_CLASS_REMINDERS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("UniDeck")
            .setContentText("Pending attendance reminders")
            .setGroup(ReminderScheduler.GROUP_ATTENDANCE_REMINDERS)
            .setGroupSummary(true)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        val manager = NotificationManagerCompat.from(appContext)
        try {
            manager.notify(notificationId, builder.build())
            manager.notify(ReminderScheduler.ATTENDANCE_SUMMARY_NOTIFICATION_ID, summaryNotification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently
        }
    }

    private fun postSimpleReminderNotification(
        appContext: Context,
        notificationId: Int,
        title: String,
        detailLine: String,
        requestCode: Int
    ) {
        if (!ReminderScheduler.hasNotificationPermission(appContext)) return
        val openIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            requestCode,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(appContext, ReminderScheduler.CHANNEL_CLASS_REMINDERS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setOngoing(false)

        if (detailLine.isNotEmpty()) {
            builder
                .setContentText(detailLine)
                .setStyle(NotificationCompat.BigTextStyle().bigText(detailLine))
        }

        try {
            NotificationManagerCompat.from(appContext).notify(notificationId, builder.build())
        } catch (_: SecurityException) {
            // Permission revoked concurrently
        }
    }
}
