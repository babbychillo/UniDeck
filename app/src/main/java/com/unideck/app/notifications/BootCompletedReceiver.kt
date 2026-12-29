package com.unideck.app.notifications

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.unideck.app.data.prefs.UserPreferencesRepository
import com.unideck.app.widget.ExamRadarWidgetScheduler
import com.unideck.app.widget.LiveClassWidgetScheduler
import com.unideck.app.widget.UniDeckWidgetUpdater
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val isExactAlarmPermissionChanged = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        val isSupportedAction = action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_DATE_CHANGED ||
            isExactAlarmPermissionChanged
        if (!isSupportedAction) return

        val appContext = context.applicationContext
        val pendingResult = runCatching { goAsync() }.getOrNull()
        val exceptionHandler = CoroutineExceptionHandler { _, _ -> }
        CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler).launch {
            try {
                runCatching {
                    ReminderScheduler.cancelLiveOngoingClassNotification(appContext)
                    ReminderScheduler.createNotificationChannels(appContext)
                    ReminderScheduler.scheduleNextReminder(appContext)
                    SkipTomorrowAlertScheduler.createNotificationChannel(appContext)
                    SkipTomorrowAlertScheduler.scheduleNextCheck(appContext)
                    val prefs = runCatching {
                        UserPreferencesRepository(appContext).preferencesFlow.first()
                    }.getOrNull()
                    if (prefs?.birthMonth != null && prefs.birthDay != null) {
                        BirthdayNotificationScheduler.scheduleNextBirthday(
                            appContext,
                            prefs.birthMonth,
                            prefs.birthDay
                        )
                    } else {
                        BirthdayNotificationScheduler.cancelBirthdayNotification(appContext)
                    }
                    LiveClassWidgetScheduler.scheduleNextTick(appContext)
                    ExamRadarWidgetScheduler.scheduleMidnightRefresh(appContext)
                    if (action == Intent.ACTION_DATE_CHANGED ||
                        action == Intent.ACTION_TIME_CHANGED ||
                        action == Intent.ACTION_TIMEZONE_CHANGED
                    ) {
                        UniDeckWidgetUpdater.updateAllNow(appContext)
                    }
                }
            } finally {
                runCatching { pendingResult?.finish() }
            }
        }
    }
}
