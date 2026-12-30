package com.unideck.app.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.unideck.app.MainActivity
import com.unideck.app.R
import com.unideck.app.data.prefs.UserPreferencesRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.first

/**
 * 100% offline WorkManager worker that posts a local birthday notification
 * when today matches the user's saved birthdate, then schedules next year's run.
 */
class BirthdayNotificationWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = UserPreferencesRepository(applicationContext).preferencesFlow.first()
        val month = prefs.birthMonth
        val day = prefs.birthDay
        if (month == null || day == null) {
            return Result.success()
        }

        if (BirthdayNotificationScheduler.isUserBirthday(month, day, LocalDate.now())) {
            postBirthdayNotification(prefs.userName)
            BirthdayNotificationScheduler.markBirthdayNotifiedForYear(applicationContext)
        }

        // Always chain the next occurrence so the notification repeats yearly offline.
        BirthdayNotificationScheduler.scheduleNextBirthday(
            context = applicationContext,
            birthMonth = month,
            birthDay = day
        )
        return Result.success()
    }

    private fun postBirthdayNotification(userName: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        BirthdayNotificationScheduler.createNotificationChannel(applicationContext)
        val (title, body) = BirthdayNotificationScheduler.buildBirthdayMessage(userName)
        val launchIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            BirthdayNotificationScheduler.NOTIFICATION_ID,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(
            applicationContext,
            BirthdayNotificationScheduler.CHANNEL_ID
        )
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(applicationContext)
                .notify(BirthdayNotificationScheduler.NOTIFICATION_ID, notification)
        }
    }
}
