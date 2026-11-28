package com.unideck.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.unideck.app.data.prefs.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BirthdayNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = UserPreferencesRepository(appContext).getPreferencesSync()
                val month = prefs.birthMonth
                val day = prefs.birthDay
                if (month != null && day != null) {
                    BirthdayNotificationScheduler.postBirthdayNotification(
                        context = appContext,
                        companion = prefs.emptyStateCompanion,
                        userName = prefs.userName
                    )
                    BirthdayNotificationScheduler.scheduleBirthdayAlarm(
                        context = appContext,
                        birthMonth = month,
                        birthDay = day,
                        forceNextYear = true
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
