package com.unideck.app.notifications

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.unideck.app.MainActivity
import com.unideck.app.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ClassReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                ReminderScheduler.createNotificationChannels(appContext)
                ReminderScheduler.cancelLiveOngoingClassNotification(appContext)

                val isTestReminder = intent.getBooleanExtra(ReminderScheduler.EXTRA_IS_TEST_REMINDER, false)
                val isDeadlineReminder = intent.getBooleanExtra(ReminderScheduler.EXTRA_IS_DEADLINE_REMINDER, false)
                val subject = intent.getStringExtra(ReminderScheduler.EXTRA_SUBJECT) ?: "Upcoming Class"
                val time = intent.getStringExtra(ReminderScheduler.EXTRA_TIME) ?: ""
                val room = intent.getStringExtra(ReminderScheduler.EXTRA_ROOM) ?: ""
                val professor = intent.getStringExtra(ReminderScheduler.EXTRA_PROFESSOR) ?: ""
                val component = intent.getStringExtra(ReminderScheduler.EXTRA_COMPONENT) ?: "LECTURE"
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
                        postReminderNotification(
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
                        val detailLine = ReminderScheduler.formatReminderDetailLine(
                            time = time,
                            room = room,
                            professor = professor
                        )
                        postReminderNotification(
                            appContext = appContext,
                            notificationId = ReminderScheduler.notificationIdForOccurrence(occurrenceKey),
                            title = "$subject ($component)",
                            detailLine = detailLine,
                            requestCode = (occurrenceKey ?: subject).hashCode()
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

    private fun postReminderNotification(
        appContext: Context,
        notificationId: Int,
        title: String,
        detailLine: String,
        requestCode: Int
    ) {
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

        runCatching {
            NotificationManagerCompat.from(appContext).notify(notificationId, builder.build())
        }
    }
}
