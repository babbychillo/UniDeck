package com.unideck.app.widget.core

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.unideck.app.widget.UniDeckWidgetUpdater

/**
 * Defensive base [GlanceAppWidgetReceiver] that shields launcher IPC calls
 * (`onUpdate`, `onReceive`, `onRestored`) from transient post-reboot or cold-start
 * Room/DataStore exceptions, and schedules a non-blocking widget refresh once ready.
 */
abstract class SafeGlanceAppWidgetReceiver : GlanceAppWidgetReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        runCatching { super.onReceive(context, intent) }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        runCatching { super.onUpdate(context, appWidgetManager, appWidgetIds) }
        runCatching { UniDeckWidgetUpdater.updateAll(context.applicationContext) }
    }

    override fun onEnabled(context: Context) {
        runCatching { super.onEnabled(context) }
    }

    override fun onDisabled(context: Context) {
        runCatching { super.onDisabled(context) }
    }

    override fun onRestored(
        context: Context,
        oldWidgetIds: IntArray?,
        newWidgetIds: IntArray?
    ) {
        runCatching { super.onRestored(context, oldWidgetIds, newWidgetIds) }
        runCatching { UniDeckWidgetUpdater.updateAll(context.applicationContext) }
    }
}
