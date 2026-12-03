package com.unideck.app.widget.core

import android.content.Context
import android.content.Intent
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.unideck.app.MainActivity
import com.unideck.app.widget.AttendanceCapsuleWidget
import com.unideck.app.widget.BufferBadgeWidget
import com.unideck.app.widget.ExamCompanionWidget
import com.unideck.app.widget.SgpaScoreGaugeWidget
import com.unideck.app.widget.UniDeckWidgetUpdater

const val EXTRA_WIDGET_DESTINATION = "extra_widget_destination"

enum class WidgetDestination(val routeKey: String) {
    TODAY("today"),
    COURSES("courses"),
    SCORES("scores"),
    TIMETABLE("timetable");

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
}

object WidgetActionParams {
    val COURSE_ID = ActionParameters.Key<Long>("course_id")
    val DATE_EPOCH_DAY = ActionParameters.Key<Long>("date_epoch_day")
    val COMPONENT_TYPE = ActionParameters.Key<String>("component_type")
    val STATUS = ActionParameters.Key<String>("status")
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
        UniDeckWidgetRepository.markClassAttendance(
            context = context,
            courseId = courseId,
            dateEpochDay = epochDay,
            componentType = componentType,
            targetStatus = status
        )
        UniDeckWidgetUpdater.updateAllNow(context)
    }
}

class MarkAllPresentTodayAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        UniDeckWidgetRepository.markAllUnmarkedPresentToday(context)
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

        val manager = GlanceAppWidgetManager(context)
        when (keyName) {
            WidgetStateKeys.CAPSULE_MODE_INDEX.name -> {
                if (glanceId in manager.getGlanceIds(AttendanceCapsuleWidget::class.java)) {
                    AttendanceCapsuleWidget().update(context, glanceId)
                }
            }
            WidgetStateKeys.BUFFER_COURSE_INDEX.name -> {
                if (glanceId in manager.getGlanceIds(BufferBadgeWidget::class.java)) {
                    BufferBadgeWidget().update(context, glanceId)
                }
            }
            WidgetStateKeys.SGPA_MODE_INDEX.name -> {
                if (glanceId in manager.getGlanceIds(SgpaScoreGaugeWidget::class.java)) {
                    SgpaScoreGaugeWidget().update(context, glanceId)
                }
            }
            WidgetStateKeys.EXAM_INDEX.name -> {
                if (glanceId in manager.getGlanceIds(ExamCompanionWidget::class.java)) {
                    ExamCompanionWidget().update(context, glanceId)
                }
            }
            else -> UniDeckWidgetUpdater.updateAllNow(context)
        }
    }
}
