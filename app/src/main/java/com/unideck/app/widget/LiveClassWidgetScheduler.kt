package com.unideck.app.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.glance.appwidget.GlanceAppWidgetManager
import com.unideck.app.widget.core.UniDeckWidgetRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Battery-safe scheduler for [LiveClassWidget].
 * Schedules 60-second ticks only while a class is live or within 60 minutes of the next class,
 * plus exact boundary wakeups at class start/end. Sleeps overnight with zero minute ticks.
 */
object LiveClassWidgetScheduler {

    private const val TICK_REQUEST_CODE = 5101
    private const val BOUNDARY_REQUEST_CODE = 5102
    private val scheduleMutex = Mutex()

    fun canScheduleExactAlarms(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            am?.canScheduleExactAlarms() == true
        } else {
            true
        }
    }

    suspend fun scheduleNextTick(context: Context) = withContext(Dispatchers.IO) {
        scheduleMutex.withLock {
            val appContext = context.applicationContext
            val glanceIds = runCatching {
                GlanceAppWidgetManager(appContext).getGlanceIds(LiveClassWidget::class.java)
            }.getOrDefault(emptyList())

            if (glanceIds.isEmpty()) {
                cancelAll(appContext)
                return@withLock
            }

            val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
                ?: return@withLock
            cancelAlarm(appContext, alarmManager, TICK_REQUEST_CODE)
            cancelAlarm(appContext, alarmManager, BOUNDARY_REQUEST_CODE)

            val snapshot = runCatching { UniDeckWidgetRepository.loadSnapshot(appContext) }.getOrNull()
            val nowMillis = System.currentTimeMillis()
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)

            val liveClass = snapshot?.todayClasses?.firstOrNull { it.isLive }
            val nextClass = snapshot?.todayClasses?.firstOrNull { it.isUpcoming }

            when {
                liveClass != null -> {
                    // Schedule next minute boundary (~60s out) and exact class-end wakeup
                    val nextMinuteMillis = (nowMillis / 60_000L + 1L) * 60_000L
                    scheduleAlarm(appContext, alarmManager, nextMinuteMillis, TICK_REQUEST_CODE)
                    val endMillis = epochMillisForMinutes(today, liveClass.endMinutes, zone)
                    if (endMillis > nowMillis) {
                        scheduleAlarm(appContext, alarmManager, endMillis, BOUNDARY_REQUEST_CODE)
                    }
                }
                nextClass != null && nextClass.minutesUntilStart <= 60 -> {
                    // Within 60 min of next class: tick every minute + exact class-start wakeup
                    val nextMinuteMillis = (nowMillis / 60_000L + 1L) * 60_000L
                    scheduleAlarm(appContext, alarmManager, nextMinuteMillis, TICK_REQUEST_CODE)
                    val startMillis = epochMillisForMinutes(today, nextClass.startMinutes, zone)
                    if (startMillis > nowMillis) {
                        scheduleAlarm(appContext, alarmManager, startMillis, BOUNDARY_REQUEST_CODE)
                    }
                }
                nextClass != null -> {
                    // More than 60 min away: single wakeup 60 min before class start (zero minute ticks)
                    val startMillis = epochMillisForMinutes(today, nextClass.startMinutes, zone)
                    val wakeMillis = maxOf(nowMillis + 60_000L, startMillis - 60L * 60_000L)
                    scheduleAlarm(appContext, alarmManager, wakeMillis, BOUNDARY_REQUEST_CODE)
                }
                else -> {
                    // No more classes today: wake shortly after local midnight (00:00:05) so Today
                    // widgets roll over immediately to the new date without overnight minute ticks.
                    val localMidnight = LocalDateTime.of(today.plusDays(1), LocalTime.of(0, 0, 5))
                        .atZone(zone)
                        .toInstant()
                        .toEpochMilli()
                    scheduleAlarm(appContext, alarmManager, localMidnight, BOUNDARY_REQUEST_CODE)
                }
            }
        }
    }

    fun cancelAll(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        cancelAlarm(appContext, alarmManager, TICK_REQUEST_CODE)
        cancelAlarm(appContext, alarmManager, BOUNDARY_REQUEST_CODE)
    }

    private fun epochMillisForMinutes(
        date: LocalDate,
        minutesFromMidnight: Int,
        zone: ZoneId
    ): Long {
        val safeMinutes = minutesFromMidnight.coerceIn(0, 1440)
        val dt = if (safeMinutes == 1440) {
            LocalDateTime.of(date.plusDays(1), LocalTime.MIDNIGHT)
        } else {
            LocalDateTime.of(date, LocalTime.of(safeMinutes / 60, safeMinutes % 60))
        }
        return dt.atZone(zone).toInstant().toEpochMilli()
    }

    private fun scheduleAlarm(
        context: Context,
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        requestCode: Int
    ) {
        val intent = Intent(context, LiveClassWidgetTickReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (canScheduleExactAlarms(context)) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } catch (_: SecurityException) {
                runCatching {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                }
            }
        } else {
            runCatching {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        }
    }

    private fun cancelAlarm(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int
    ) {
        val intent = Intent(context, LiveClassWidgetTickReceiver::class.java)
        val existing = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existing != null) {
            runCatching { alarmManager.cancel(existing) }
            runCatching { existing.cancel() }
        }
    }
}
