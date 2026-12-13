package com.unideck.app.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.unideck.app.MainActivity
import com.unideck.app.R
import com.unideck.app.data.prefs.AcademicTaskItem
import com.unideck.app.data.prefs.PlannerItemType
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

object PlannerReminderScheduler {
    const val CHANNEL_ID = "planner_reminders"
    private const val EXTRA_TITLE = "extra_planner_title"
    private const val EXTRA_BODY = "extra_planner_body"
    private const val EXTRA_NOTIF_ID = "extra_planner_notif_id"
    private const val BASE_REQUEST_CODE = 51000

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Planner reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Reminders for upcoming exams, assignments, lab records, and custom planner items."
        }
        manager.createNotificationChannel(channel)
    }

    /**
     * Schedules 1-day-before (6:00 PM) and morning-of (7:30 AM) reminders for upcoming incomplete items.
     */
    fun scheduleAll(context: Context, tasks: List<AcademicTaskItem>) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val zone = ZoneId.systemDefault()
        val nowMs = System.currentTimeMillis()
        val todayEpoch = LocalDate.now().toEpochDay()

        tasks.filter { !it.completed && it.dueEpochDay != null && it.dueEpochDay >= todayEpoch }
            .take(25)
            .forEachIndexed { idx, item ->
                val dueDate = LocalDate.ofEpochDay(item.dueEpochDay!!)
                val typeLabel = PlannerItemType.displayLabel(item.itemType)
                val coursePart = item.courseCode.takeIf { it.isNotBlank() }?.let { "$it • " }.orEmpty()

                if (item.reminderOneDayBefore) {
                    val triggerMs = dueDate.minusDays(1)
                        .atTime(LocalTime.of(18, 0))
                        .atZone(zone)
                        .toInstant()
                        .toEpochMilli()
                    if (triggerMs > nowMs) {
                        scheduleOne(
                            context = context,
                            alarmManager = alarmManager,
                            requestCode = BASE_REQUEST_CODE + idx * 2,
                            triggerMs = triggerMs,
                            title = "Tomorrow: ${item.title}",
                            body = "$coursePart$typeLabel due tomorrow"
                        )
                    }
                }
                if (item.reminderMorningOf) {
                    val triggerMs = dueDate
                        .atTime(LocalTime.of(7, 30))
                        .atZone(zone)
                        .toInstant()
                        .toEpochMilli()
                    if (triggerMs > nowMs) {
                        scheduleOne(
                            context = context,
                            alarmManager = alarmManager,
                            requestCode = BASE_REQUEST_CODE + idx * 2 + 1,
                            triggerMs = triggerMs,
                            title = "Due today: ${item.title}",
                            body = "$coursePart$typeLabel due today"
                        )
                    }
                }
            }
    }

    private fun scheduleOne(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int,
        triggerMs: Long,
        title: String,
        body: String
    ) {
        val intent = Intent(context, PlannerReminderReceiver::class.java).apply {
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_NOTIF_ID, requestCode)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pending)
    }

    fun readTitle(intent: Intent?): String = intent?.getStringExtra(EXTRA_TITLE).orEmpty()
    fun readBody(intent: Intent?): String = intent?.getStringExtra(EXTRA_BODY).orEmpty()
    fun readNotifId(intent: Intent?): Int = intent?.getIntExtra(EXTRA_NOTIF_ID, BASE_REQUEST_CODE) ?: BASE_REQUEST_CODE
}

class PlannerReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (!SkipTomorrowAlertScheduler.hasNotificationPermission(context)) return
        PlannerReminderScheduler.ensureChannel(context)
        val title = PlannerReminderScheduler.readTitle(intent).ifBlank { "Upcoming planner item" }
        val body = PlannerReminderScheduler.readBody(intent)
        val notifId = PlannerReminderScheduler.readNotifId(intent)

        val openIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, PlannerReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()
        NotificationManagerCompat.from(context).notify(notifId, notification)
    }
}
