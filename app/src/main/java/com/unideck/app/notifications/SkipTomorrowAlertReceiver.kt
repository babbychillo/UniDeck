package com.unideck.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SkipTomorrowAlertReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                SkipTomorrowAlertScheduler.evaluateAndNotify(appContext)
                SkipTomorrowAlertScheduler.scheduleNextCheck(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
