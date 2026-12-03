package com.unideck.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.Text
import com.unideck.app.R
import com.unideck.app.widget.core.MarkAllPresentTodayAction
import com.unideck.app.widget.core.UniDeckGlanceTheme
import com.unideck.app.widget.core.UniDeckWidgetRepository
import com.unideck.app.widget.core.WidgetDestination
import com.unideck.app.widget.core.openAppDestinationAction
import com.unideck.app.widget.core.widgetBoldStyle

class QuickActionDockWidget : GlanceAppWidget() {

    companion object {
        private val DOCK_4X1 = DpSize(250.dp, 48.dp)
    }

    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(DOCK_4X1))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = UniDeckWidgetRepository.loadSnapshot(context)
        provideContent {
            UniDeckGlanceTheme(context = context, preferences = snapshot.preferences) {
                QuickActionDockContent(context = context)
            }
        }
    }
}

@Composable
private fun QuickActionDockContent(context: Context) {
    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(28.dp)
            .background(GlanceTheme.colors.surface)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DockShortcutTile(
            iconRes = R.drawable.ic_widget_today,
            label = "Today",
            action = openAppDestinationAction(context, WidgetDestination.TODAY),
            modifier = GlanceModifier.defaultWeight()
        )
        Spacer(modifier = GlanceModifier.width(4.dp))
        DockShortcutTile(
            iconRes = R.drawable.ic_widget_courses,
            label = "Courses",
            action = openAppDestinationAction(context, WidgetDestination.COURSES),
            modifier = GlanceModifier.defaultWeight()
        )
        Spacer(modifier = GlanceModifier.width(4.dp))
        DockShortcutTile(
            iconRes = R.drawable.ic_widget_scores,
            label = "Scores",
            action = openAppDestinationAction(context, WidgetDestination.SCORES),
            modifier = GlanceModifier.defaultWeight()
        )
        Spacer(modifier = GlanceModifier.width(4.dp))
        DockShortcutTile(
            iconRes = R.drawable.ic_widget_timetable,
            label = "Timetable",
            action = openAppDestinationAction(context, WidgetDestination.TIMETABLE),
            modifier = GlanceModifier.defaultWeight()
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        // Highlighted rounded squircle All Pre button
        Box(
            modifier = GlanceModifier
                .fillMaxHeight()
                .cornerRadius(18.dp)
                .background(GlanceTheme.colors.primaryContainer)
                .clickable(actionRunCallback<MarkAllPresentTodayAction>())
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_check_all),
                    contentDescription = "All Pre",
                    colorFilter = ColorFilter.tint(GlanceTheme.colors.onPrimaryContainer),
                    modifier = GlanceModifier.size(16.dp)
                )
                Spacer(modifier = GlanceModifier.height(1.dp))
                Text(
                    text = "All Pre",
                    style = widgetBoldStyle(GlanceTheme.colors.onPrimaryContainer, 10.sp),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun DockShortcutTile(
    iconRes: Int,
    label: String,
    action: Action,
    modifier: GlanceModifier = GlanceModifier
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .cornerRadius(20.dp)
            .background(GlanceTheme.colors.secondaryContainer)
            .clickable(action)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                provider = ImageProvider(iconRes),
                contentDescription = label,
                colorFilter = ColorFilter.tint(GlanceTheme.colors.onSecondaryContainer),
                modifier = GlanceModifier.size(16.dp)
            )
            Spacer(modifier = GlanceModifier.height(1.dp))
            Text(
                text = label,
                style = widgetBoldStyle(GlanceTheme.colors.onSecondaryContainer, 9.sp),
                maxLines = 1
            )
        }
    }
}

class QuickActionDockWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuickActionDockWidget()
}
