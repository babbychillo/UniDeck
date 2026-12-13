package com.unideck.app.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.unideck.app.widget.core.WidgetStateKeys
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Refreshes [ExamRadarWidget] at local midnight so countdown labels stay accurate.
 */
class ExamRadarMidnightReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val pendingResult = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val manager = GlanceAppWidgetManager(appContext)
                val examIds = runCatching {
                    manager.getGlanceIds(ExamRadarWidget::class.java)
                }.getOrDefault(emptyList())
                val subjectIds = runCatching {
                    manager.getGlanceIds(SubjectExamRadarWidget::class.java)
                }.getOrDefault(emptyList())

                if (examIds.isEmpty() && subjectIds.isEmpty()) {
                    ExamRadarWidgetScheduler.cancel(appContext)
                    return@launch
                }

                val now = System.currentTimeMillis()
                for (id in examIds + subjectIds) {
                    runCatching {
                        updateAppWidgetState(
                            context = appContext,
                            definition = PreferencesGlanceStateDefinition,
                            glanceId = id
                        ) { prefs ->
                            prefs.toMutablePreferences().apply {
                                this[WidgetStateKeys.LAST_UPDATED_MS] = now
                            }
                        }
                    }
                }
                if (examIds.isNotEmpty()) ExamRadarWidget().updateAll(appContext)
                if (subjectIds.isNotEmpty()) SubjectExamRadarWidget().updateAll(appContext)
                UniDeckWidgetUpdater.updateAllNow(appContext)
                ExamRadarWidgetScheduler.scheduleMidnightRefresh(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
