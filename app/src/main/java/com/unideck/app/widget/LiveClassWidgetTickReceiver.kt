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
 * Handles periodic 1-minute and class-boundary wakeups for [LiveClassWidget].
 */
class LiveClassWidgetTickReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val appContext = context.applicationContext
        val pendingResult = runCatching { goAsync() }.getOrNull()
        val exceptionHandler = CoroutineExceptionHandler { _, _ -> }

        CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler).launch {
            try {
                val manager = GlanceAppWidgetManager(appContext)
                val ids = runCatching {
                    manager.getGlanceIds(LiveClassWidget::class.java)
                }.getOrDefault(emptyList())

                if (ids.isEmpty()) {
                    LiveClassWidgetScheduler.cancelAll(appContext)
                    return@launch
                }

                val now = System.currentTimeMillis()
                val todayEpoch = java.time.LocalDate.now().toEpochDay()
                val statePrefs = appContext.getSharedPreferences("unideck_widget_tick_state", Context.MODE_PRIVATE)
                val lastEpoch = statePrefs.getLong("last_rendered_epoch_day", -1L)
                val dateRolledOver = lastEpoch != todayEpoch
                statePrefs.edit().putLong("last_rendered_epoch_day", todayEpoch).apply()

                for (id in ids) {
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
                if (dateRolledOver) {
                    runCatching { UniDeckWidgetUpdater.updateAllNow(appContext) }
                } else {
                    runCatching { LiveClassWidget().updateAll(appContext) }
                }
                runCatching { LiveClassWidgetScheduler.scheduleNextTick(appContext) }
            } catch (_: Throwable) {
                // Guard against transient post-reboot / cold-start widget errors
            } finally {
                runCatching { pendingResult?.finish() }
            }
        }
    }
}
