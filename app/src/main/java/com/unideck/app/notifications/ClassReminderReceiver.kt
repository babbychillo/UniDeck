package com.unideck.app.notifications

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.unideck.app.MainActivity
import com.unideck.app.R
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.ComponentType
import com.unideck.app.data.local.UniDeckDatabase
import com.unideck.app.data.prefs.UserPreferencesRepository
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.domain.PercentageFormatter
import com.unideck.app.widget.core.EXTRA_WIDGET_DESTINATION
import com.unideck.app.widget.core.WidgetDestination
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ClassReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val pendingResult = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                ReminderScheduler.createNotificationChannels(appContext)
                ReminderScheduler.cancelLiveOngoingClassNotification(appContext)

                val isTestReminder = intent.getBooleanExtra(ReminderScheduler.EXTRA_IS_TEST_REMINDER, false)
                val isDeadlineReminder = intent.getBooleanExtra(ReminderScheduler.EXTRA_IS_DEADLINE_REMINDER, false)
                val subject = intent.getStringExtra(ReminderScheduler.EXTRA_SUBJECT) ?: "Upcoming Class"
                val courseId = intent.getLongExtra(ReminderScheduler.EXTRA_COURSE_ID, -1L)
                val courseName = intent.getStringExtra(ReminderScheduler.EXTRA_COURSE_NAME)
                    ?.takeIf { it.isNotBlank() }
                    ?: subject.substringAfter("•", subject).trim()
                val epochDay = intent.getLongExtra(ReminderScheduler.EXTRA_EPOCH_DAY, -1L)
                val slotId = intent.getLongExtra(ReminderScheduler.EXTRA_SLOT_ID, -1L)
                val startTime = intent.getIntExtra(ReminderScheduler.EXTRA_START_TIME, -1)
                val endTime = intent.getIntExtra(ReminderScheduler.EXTRA_END_TIME, -1)
                val time = intent.getStringExtra(ReminderScheduler.EXTRA_TIME) ?: ""
                val room = intent.getStringExtra(ReminderScheduler.EXTRA_ROOM) ?: ""
                val professor = intent.getStringExtra(ReminderScheduler.EXTRA_PROFESSOR) ?: ""
                val component = intent.getStringExtra(ReminderScheduler.EXTRA_COMPONENT) ?: ComponentType.LECTURE
                val occurrenceKey = intent.getStringExtra(ReminderScheduler.EXTRA_OCCURRENCE_KEY)
                val triggerMillis = intent.getLongExtra(ReminderScheduler.EXTRA_TRIGGER_MILLIS, 0L)
                val classStartMillis = intent.getLongExtra(ReminderScheduler.EXTRA_CLASS_START_MILLIS, 0L)
                val classEndMillis = intent.getLongExtra(ReminderScheduler.EXTRA_CLASS_END_MILLIS, 0L)

                if (isTestReminder || isDeadlineReminder) {
                    if (ReminderScheduler.hasNotificationPermission(appContext)) {
                        val notifId = if (isDeadlineReminder) {
                            ReminderScheduler.DEADLINE_NOTIFICATION_ID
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
                    return@launch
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

                        val insightText = buildAttendanceInsight(
                            appContext = appContext,
                            courseId = courseId,
                            componentShortLabel = componentShortLabel(component),
                            fallbackTime = time,
                            fallbackRoom = room
                        )

                        postClassAttendanceNotification(
                            appContext = appContext,
                            notificationId = notificationId,
                            courseId = courseId,
                            courseName = courseName,
                            epochDay = epochDay,
                            slotId = slotId,
                            startTime = startTime,
                            endTime = endTime,
                            component = component,
                            professor = professor,
                            timeWindow = time,
                            insightText = insightText
                        )
                    }
                }

                ReminderScheduler.scheduleNextReminder(
                    context = appContext,
                    excludeOccurrenceKey = occurrenceKey
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun buildAttendanceInsight(
        appContext: Context,
        courseId: Long,
        componentShortLabel: String,
        fallbackTime: String,
        fallbackRoom: String
    ): String {
        if (courseId <= 0L) {
            return ReminderScheduler.formatReminderDetailLine(
                time = fallbackTime,
                room = fallbackRoom,
                professor = null
            )
        }
        val dao = UniDeckDatabase.getInstance(appContext).uniDeckDao()
        val prefs = UserPreferencesRepository(appContext).getPreferencesSync()
        val course = dao.getAllCoursesSync().firstOrNull { it.id == courseId }
            ?: return ReminderScheduler.formatReminderDetailLine(
                time = fallbackTime,
                room = fallbackRoom,
                professor = null
            )
        val logs = dao.getAllAttendanceLogsSync().filter { it.courseId == courseId }
        val target = prefs.minAttendanceThreshold
        val stats = AcademicCalculator.computeAttendanceStats(
            logs = logs,
            thresholdPercent = target,
            initialAttended = course.initialAttended,
            initialTotal = course.initialTotal
        )
        if (stats.totalCounted == 0) {
            return "First class • Mark attendance to start tracking"
        }
        val pct = PercentageFormatter.roundToInt(stats.present, stats.totalCounted)
        val bunkBudget = stats.safeBunks
        val mustAttend = stats.classesNeeded
        return when {
            bunkBudget > 0 ->
                "Can miss up to $bunkBudget $componentShortLabel(s) • Currently $pct%"
            pct >= target ->
                "Right on $target% — don't miss this one"
            mustAttend > 0 ->
                "Attend next $mustAttend class(es) to reach $target% • Currently $pct%"
            else ->
                "Currently $pct% (target $target%)"
        }
    }

    private fun componentShortLabel(component: String): String = when (component.uppercase()) {
        ComponentType.LECTURE -> "Lec"
        ComponentType.TUTORIAL -> "Tut"
        ComponentType.LAB -> "Lab"
        else -> component.lowercase().replaceFirstChar { it.uppercase() }
    }

    private fun postClassAttendanceNotification(
        appContext: Context,
        notificationId: Int,
        courseId: Long,
        courseName: String,
        epochDay: Long,
        slotId: Long,
        startTime: Int,
        endTime: Int,
        component: String,
        professor: String,
        timeWindow: String,
        insightText: String
    ) {
        if (!ReminderScheduler.hasNotificationPermission(appContext)) return

        val shortComp = componentShortLabel(component)
        val cleanProfessor = professor.trim().takeIf {
            it.isNotEmpty() && !it.equals("Instructor TBA", ignoreCase = true)
        }
        val professorSuffix = if (cleanProfessor != null) " by $cleanProfessor" else ""
        val title = "$courseName - $shortComp$professorSuffix"
        val subText = if (timeWindow.isNotBlank()) "Mark attendance • $timeWindow" else "Mark attendance"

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

        val builder = NotificationCompat.Builder(appContext, ReminderScheduler.CHANNEL_CLASS_REMINDERS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setSubText(subText)
            .setContentTitle(title)
            .setContentText(insightText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(insightText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setGroup(ReminderScheduler.GROUP_ATTENDANCE_REMINDERS)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setOngoing(false)

        if (courseId > 0L && epochDay >= 0L) {
            val actions = listOf(
                Triple(1, "Cancelled", AttendanceStatus.CANCELLED),
                Triple(2, "Absent", AttendanceStatus.ABSENT),
                Triple(3, "Present", AttendanceStatus.PRESENT)
            )
            actions.forEach { (actionOffset, label, status) ->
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
                val actionRequestCode = notificationId * 4 + actionOffset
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
