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
        ReminderScheduler.createNotificationChannels(appContext)
        ReminderScheduler.cancelLiveOngoingClassNotification(appContext)

        val subject = intent.getStringExtra(ReminderScheduler.EXTRA_SUBJECT) ?: "Upcoming Class"
        val time = intent.getStringExtra(ReminderScheduler.EXTRA_TIME) ?: ""
        val room = intent.getStringExtra(ReminderScheduler.EXTRA_ROOM) ?: ""
        val professor = intent.getStringExtra(ReminderScheduler.EXTRA_PROFESSOR) ?: ""
        val component = intent.getStringExtra(ReminderScheduler.EXTRA_COMPONENT) ?: "LECTURE"
        val occurrenceKey = intent.getStringExtra(ReminderScheduler.EXTRA_OCCURRENCE_KEY)
        val triggerMillis = intent.getLongExtra(ReminderScheduler.EXTRA_TRIGGER_MILLIS, 0L)
        val classStartMillis = intent.getLongExtra(ReminderScheduler.EXTRA_CLASS_START_MILLIS, 0L)
        val classEndMillis = intent.getLongExtra(ReminderScheduler.EXTRA_CLASS_END_MILLIS, 0L)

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
                val openIntent = Intent(appContext, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val pendingIntent = PendingIntent.getActivity(
                    appContext,
                    (occurrenceKey ?: subject).hashCode(),
                    openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val detailLine = ReminderScheduler.formatReminderDetailLine(
                    time = time,
                    room = room,
                    professor = professor
                )

                val builder = NotificationCompat.Builder(appContext, ReminderScheduler.CHANNEL_CLASS_REMINDERS)
                    .setSmallIcon(R.drawable.ic_launcher_foreground)
                    .setContentTitle("$subject ($component)")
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
                    NotificationManagerCompat.from(appContext).notify(
                        ReminderScheduler.notificationIdForOccurrence(occurrenceKey),
                        builder.build()
                    )
                }
            }
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                ReminderScheduler.scheduleNextReminder(
                    context = appContext,
                    excludeOccurrenceKey = occurrenceKey
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
