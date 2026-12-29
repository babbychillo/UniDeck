package com.unideck.app.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.unideck.app.widget.core.WidgetStateKeys
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Refreshes [ExamRadarWidget] at local midnight so countdown labels stay accurate.
 */
class ExamRadarMidnightReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val appContext = context.applicationContext
        val pendingResult = runCatching { goAsync() }.getOrNull()
        val exceptionHandler = CoroutineExceptionHandler { _, _ -> }

        CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler).launch {
            try {
                val manager = GlanceAppWidgetManager(appContext)
                val examIds = runCatching {
                    manager.getGlanceIds(ExamRadarWidget::class.java)
                }.getOrDefault(emptyList())

                if (examIds.isEmpty()) {
                    ExamRadarWidgetScheduler.cancel(appContext)
                    return@launch
                }

                val now = System.currentTimeMillis()
                for (id in examIds) {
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
                runCatching { ExamRadarWidget().updateAll(appContext) }
                runCatching { ExamRadarWidgetScheduler.scheduleMidnightRefresh(appContext) }
            } catch (_: Throwable) {
                // Guard against transient post-reboot / cold-start widget errors
            } finally {
                runCatching { pendingResult?.finish() }
            }
        }
    }
}
