package com.unideck.app.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.unideck.app.widget.core.WidgetStateKeys
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Coordinates refreshes for the 3 Material 3 Expressive ("Bloom") Glance widgets.
 * Debounces burst updates from the app ViewModel and supports immediate updates
 * for interactive widget ActionCallbacks.
 */
object UniDeckWidgetUpdater {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val refreshMutex = Mutex()

    @Volatile
    private var pendingRefreshJob: Job? = null

    fun updateAll(context: Context) {
        val appContext = context.applicationContext
        pendingRefreshJob?.cancel()
        pendingRefreshJob = scope.launch {
            delay(400L)
            updateAllNow(appContext)
        }
    }

    suspend fun updateAllNow(context: Context) = refreshMutex.withLock {
        val appContext = context.applicationContext
        val manager = GlanceAppWidgetManager(appContext)
        val now = System.currentTimeMillis()
        val widgets: List<GlanceAppWidget> = listOf(
            TodaysScheduleWidget(),
            AttendanceRingWidget(),
            CourseBunkWidget(),
            ExamRadarWidget(),
            SubjectExamRadarWidget(),
            SgpaCardWidget(),
            LiveClassWidget()
        )
        for (widget in widgets) {
            runCatching {
                val ids = manager.getGlanceIds(widget::class.java)
                if (ids.isNotEmpty()) {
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
                    widget.updateAll(appContext)
                }
            }
        }
        runCatching { LiveClassWidgetScheduler.scheduleNextTick(appContext) }
        runCatching { ExamRadarWidgetScheduler.scheduleMidnightRefresh(appContext) }
    }
}
