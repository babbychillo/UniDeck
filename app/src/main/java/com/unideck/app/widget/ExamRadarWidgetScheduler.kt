package com.unideck.app.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidgetManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Battery-safe daily midnight scheduler for [ExamRadarWidget].
 * Schedules a single inexact/exact wakeup at the next local midnight only when at least one
 * [ExamRadarWidget] instance is pinned on the home screen.
 */
object ExamRadarWidgetScheduler {

    private const val MIDNIGHT_REQUEST_CODE = 5201
    private val scheduleMutex = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun scheduleMidnightRefreshAsync(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            scheduleMidnightRefresh(appContext)
        }
    }

    suspend fun scheduleMidnightRefresh(context: Context) = withContext(Dispatchers.IO) {
        scheduleMutex.withLock {
            val appContext = context.applicationContext
            val examRadarIds = runCatching {
                GlanceAppWidgetManager(appContext).getGlanceIds(ExamRadarWidget::class.java)
            }.getOrDefault(emptyList())
            val subjectRadarIds = runCatching {
                GlanceAppWidgetManager(appContext).getGlanceIds(SubjectExamRadarWidget::class.java)
            }.getOrDefault(emptyList())

            if (examRadarIds.isEmpty() && subjectRadarIds.isEmpty()) {
                cancel(appContext)
                return@withLock
            }

            val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
                ?: return@withLock

            val zone = ZoneId.systemDefault()
            val nextMidnightMillis = LocalDateTime.of(LocalDate.now(zone).plusDays(1), LocalTime.of(0, 1))
                .atZone(zone)
                .toInstant()
                .toEpochMilli()

            val pending = buildPendingIntent(appContext)
            alarmManager.cancel(pending)
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC, nextMidnightMillis, pending)
        }
    }

    fun cancel(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildPendingIntent(appContext))
    }

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ExamRadarMidnightReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            MIDNIGHT_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
