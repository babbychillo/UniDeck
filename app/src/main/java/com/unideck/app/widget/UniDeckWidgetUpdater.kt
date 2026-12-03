package com.unideck.app.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Coordinates refreshes for all 7 Material You Glance widgets.
 * Debounces burst updates from the app ViewModel and supports immediate updates
 * for interactive widget ActionCallbacks.
 */
object UniDeckWidgetUpdater {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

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

    suspend fun updateAllNow(context: Context) {
        val appContext = context.applicationContext
        val manager = GlanceAppWidgetManager(appContext)
        val widgets: List<GlanceAppWidget> = listOf(
            TodaysScheduleWidget(),
            LiveNextClassWidget(),
            QuickActionDockWidget(),
            AttendanceCapsuleWidget(),
            BufferBadgeWidget(),
            SgpaScoreGaugeWidget(),
            ExamCompanionWidget()
        )
        for (widget in widgets) {
            runCatching {
                if (manager.getGlanceIds(widget::class.java).isNotEmpty()) {
                    widget.updateAll(appContext)
                }
            }
        }
    }
}
