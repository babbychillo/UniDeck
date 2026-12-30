package com.unideck.app.widget.core

import android.content.Context
import android.content.Intent
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.unideck.app.MainActivity
import com.unideck.app.widget.AttendanceRingWidget
import com.unideck.app.widget.CourseBunkWidget
import com.unideck.app.widget.TodaysScheduleWidget
import com.unideck.app.widget.UniDeckWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withContext

const val EXTRA_WIDGET_DESTINATION = "extra_widget_destination"
const val EXTRA_WIDGET_COURSE_ID = "extra_widget_course_id"

enum class WidgetDestination(val routeKey: String) {
    TODAY("today"),
    COURSES("courses"),
    SCORES("scores"),
    TIMETABLE("timetable"),
    ADD_EXTRA_CLASS("add_extra_class"),
    SUBJECT_DETAIL("SUBJECT_DETAIL"),
    ACADEMIC_SETTINGS("academic_settings");

    companion object {
        fun fromKey(raw: String?): WidgetDestination? =
            entries.firstOrNull { it.routeKey.equals(raw?.trim(), ignoreCase = true) }
    }
}

object WidgetStateKeys {
    val CAPSULE_MODE_INDEX = intPreferencesKey("widget_capsule_mode_idx")
    val BUFFER_COURSE_INDEX = intPreferencesKey("widget_buffer_course_idx")
    val SGPA_MODE_INDEX = intPreferencesKey("widget_sgpa_mode_idx")
    val EXAM_INDEX = intPreferencesKey("widget_exam_idx")
    val LAST_UPDATED_MS = longPreferencesKey("last_updated_ms")
}

object WidgetActionParams {
    val COURSE_ID = ActionParameters.Key<Long>("course_id")
    val DATE_EPOCH_DAY = ActionParameters.Key<Long>("date_epoch_day")
    val COMPONENT_TYPE = ActionParameters.Key<String>("component_type")
    val STATUS = ActionParameters.Key<String>("status")
    val START_MINUTES = ActionParameters.Key<Int>("start_minutes")
    val END_MINUTES = ActionParameters.Key<Int>("end_minutes")
    val STATE_KEY = ActionParameters.Key<String>("state_key")
    val DELTA = ActionParameters.Key<Int>("delta")
    val MODULO = ActionParameters.Key<Int>("modulo")
}

fun openAppDestinationAction(context: Context, destination: WidgetDestination): Action {
    val intent = Intent(context, MainActivity::class.java).apply {
        putExtra(EXTRA_WIDGET_DESTINATION, destination.routeKey)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_SINGLE_TOP
    }
    return actionStartActivity(intent)
}

fun openSubjectDetailAction(context: Context, courseId: Long): Action {
    val intent = Intent(context, MainActivity::class.java).apply {
        putExtra(EXTRA_WIDGET_DESTINATION, WidgetDestination.SUBJECT_DETAIL.routeKey)
        putExtra(EXTRA_WIDGET_COURSE_ID, courseId)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_SINGLE_TOP
    }
    return actionStartActivity(intent)
}

private suspend fun invalidateAttendanceWidgetStates(context: Context) {
    val appContext = context.applicationContext
    val manager = GlanceAppWidgetManager(appContext)
    val now = System.currentTimeMillis()
    val targets = listOf(
        TodaysScheduleWidget::class.java,
        AttendanceRingWidget::class.java,
        CourseBunkWidget::class.java
    )
    for (widgetClass in targets) {
        val ids = runCatching { manager.getGlanceIds(widgetClass) }.getOrDefault(emptyList())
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
    }
}

class LogClassAttendanceAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val courseId = parameters[WidgetActionParams.COURSE_ID] ?: return
        val epochDay = parameters[WidgetActionParams.DATE_EPOCH_DAY] ?: return
        val componentType = parameters[WidgetActionParams.COMPONENT_TYPE] ?: return
        val status = parameters[WidgetActionParams.STATUS] ?: return
        val startMinutes = parameters[WidgetActionParams.START_MINUTES]
        val endMinutes = parameters[WidgetActionParams.END_MINUTES]
        withContext(Dispatchers.IO) {
            UniDeckWidgetRepository.markClassAttendance(
                context = context,
                courseId = courseId,
                dateEpochDay = epochDay,
                componentType = componentType,
                targetStatus = status,
                partStartTime = startMinutes,
                partEndTime = endMinutes
            )
            com.unideck.app.notifications.ReminderScheduler.cancelActiveClassNotifications(
                context = context,
                courseId = courseId,
                epochDay = epochDay,
                startTime = startMinutes
            )
            com.unideck.app.notifications.ReminderScheduler.scheduleNextReminder(context)
        }
        supervisorScope {
            invalidateAttendanceWidgetStates(context)
            runCatching { TodaysScheduleWidget().update(context.applicationContext, glanceId) }
            UniDeckWidgetUpdater.updateAllNow(context)
        }
    }
}

class MarkAllPresentTodayAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        UniDeckWidgetRepository.markAllUnmarkedPresentToday(context)
        invalidateAttendanceWidgetStates(context)
        runCatching { TodaysScheduleWidget().update(context.applicationContext, glanceId) }
        UniDeckWidgetUpdater.updateAllNow(context)
    }
}

class CycleWidgetItemAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val keyName = parameters[WidgetActionParams.STATE_KEY] ?: return
        val delta = parameters[WidgetActionParams.DELTA] ?: 1
        val modulo = (parameters[WidgetActionParams.MODULO] ?: 1).coerceAtLeast(1)
        val prefKey = intPreferencesKey(keyName)

        updateAppWidgetState(
            context = context,
            definition = PreferencesGlanceStateDefinition,
            glanceId = glanceId
        ) { prefs ->
            val current = prefs[prefKey] ?: 0
            val next = ((current + delta) % modulo + modulo) % modulo
            prefs.toMutablePreferences().apply {
                this[prefKey] = next
            }
        }

        UniDeckWidgetUpdater.updateAllNow(context)
    }
}
