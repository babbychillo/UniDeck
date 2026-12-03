package com.unideck.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import com.unideck.app.R
import com.unideck.app.widget.core.CycleWidgetItemAction
import com.unideck.app.widget.core.UniDeckGlanceTheme
import com.unideck.app.widget.core.UniDeckWidgetRepository
import com.unideck.app.widget.core.UniDeckWidgetSnapshot
import com.unideck.app.widget.core.WidgetActionParams
import com.unideck.app.widget.core.WidgetDestination
import com.unideck.app.widget.core.WidgetExpressiveGraphics
import com.unideck.app.widget.core.WidgetStateKeys
import com.unideck.app.widget.core.openAppDestinationAction
import com.unideck.app.widget.core.resolveColorArgb
import com.unideck.app.widget.core.widgetBoldStyle
import com.unideck.app.widget.core.widgetMediumStyle

class BufferBadgeWidget : GlanceAppWidget() {

    companion object {
        private val SQUARE_2X2 = DpSize(110.dp, 110.dp)
    }

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(SQUARE_2X2))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = UniDeckWidgetRepository.loadSnapshot(context)
        provideContent {
            val prefs = currentState<Preferences>()
            val courseIdx = prefs[WidgetStateKeys.BUFFER_COURSE_INDEX] ?: 0
            UniDeckGlanceTheme(context = context, preferences = snapshot.preferences) {
                BufferBadgeContent(context = context, snapshot = snapshot, courseIndex = courseIdx)
            }
        }
    }
}

@Composable
private fun BufferBadgeContent(
    context: Context,
    snapshot: UniDeckWidgetSnapshot,
    courseIndex: Int
) {
    val courses = snapshot.courseAttendances
    val safeModulo = courses.size.coerceAtLeast(1)
    val selected = courses.getOrNull(((courseIndex % safeModulo) + safeModulo) % safeModulo)

    val isSafe = selected == null || selected.isAboveTarget
    val badgeBgProvider = if (isSafe) GlanceTheme.colors.primaryContainer else GlanceTheme.colors.errorContainer
    val badgeFgProvider = if (isSafe) GlanceTheme.colors.onPrimaryContainer else GlanceTheme.colors.onErrorContainer

    val density = LocalContext.current.resources.displayMetrics.density
    val scallopBitmap = WidgetExpressiveGraphics.renderScallopedBadgeBitmap(
        sizePx = (140f * density).toInt(),
        fillColor = resolveColorArgb(badgeBgProvider),
        lobes = 12
    )

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(26.dp)
            .background(GlanceTheme.colors.surface)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Scalloped center badge (tap opens Courses)
        Box(
            modifier = GlanceModifier
                .defaultWeight()
                .fillMaxWidth()
                .clickable(openAppDestinationAction(context, WidgetDestination.COURSES)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                provider = ImageProvider(scallopBitmap),
                contentDescription = "Buffer badge",
                modifier = GlanceModifier.size(94.dp)
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = GlanceModifier.padding(horizontal = 8.dp)
            ) {
                val primaryText = when {
                    selected == null -> "No data"
                    selected.total == 0 -> "No logs"
                    selected.isAboveTarget && selected.canSkipCount > 0 -> "Can skip"
                    selected.isAboveTarget -> "On edge"
                    else -> "Attend"
                }
                val countText = when {
                    selected == null || selected.total == 0 -> "--"
                    selected.isAboveTarget && selected.canSkipCount > 0 -> "${selected.canSkipCount}"
                    selected.isAboveTarget -> "0"
                    else -> "${selected.mustAttendCount}"
                }
                Text(
                    text = primaryText,
                    style = widgetBoldStyle(badgeFgProvider, 11.sp).copy(textAlign = TextAlign.Center),
                    maxLines = 1
                )
                Text(
                    text = countText,
                    style = widgetBoldStyle(badgeFgProvider, 22.sp).copy(textAlign = TextAlign.Center),
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(4.dp))

        // Bottom < COURSE % > cycler bar
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = GlanceModifier
                    .cornerRadius(12.dp)
                    .background(GlanceTheme.colors.surfaceVariant)
                    .clickable(
                        actionRunCallback<CycleWidgetItemAction>(
                            actionParametersOf(
                                WidgetActionParams.STATE_KEY to WidgetStateKeys.BUFFER_COURSE_INDEX.name,
                                WidgetActionParams.DELTA to -1,
                                WidgetActionParams.MODULO to safeModulo
                            )
                        )
                    )
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_chevron_left),
                    contentDescription = "Previous course",
                    colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurfaceVariant),
                    modifier = GlanceModifier.size(16.dp)
                )
            }
            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(openAppDestinationAction(context, WidgetDestination.COURSES)),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = selected?.code ?: "Courses",
                    style = widgetBoldStyle(GlanceTheme.colors.onSurface, 12.sp).copy(textAlign = TextAlign.Center),
                    maxLines = 1
                )
                val pctStr = if (selected != null && selected.total > 0) {
                    "${selected.percentageRounded}% • ${snapshot.attendanceTargetPercent}%"
                } else {
                    "Target ${snapshot.attendanceTargetPercent}%"
                }
                Text(
                    text = pctStr,
                    style = widgetMediumStyle(GlanceTheme.colors.onSurfaceVariant, 10.sp).copy(textAlign = TextAlign.Center),
                    maxLines = 1
                )
            }
            Box(
                modifier = GlanceModifier
                    .cornerRadius(12.dp)
                    .background(GlanceTheme.colors.surfaceVariant)
                    .clickable(
                        actionRunCallback<CycleWidgetItemAction>(
                            actionParametersOf(
                                WidgetActionParams.STATE_KEY to WidgetStateKeys.BUFFER_COURSE_INDEX.name,
                                WidgetActionParams.DELTA to 1,
                                WidgetActionParams.MODULO to safeModulo
                            )
                        )
                    )
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_chevron_right),
                    contentDescription = "Next course",
                    colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurfaceVariant),
                    modifier = GlanceModifier.size(16.dp)
                )
            }
        }
    }
}

class BufferBadgeWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BufferBadgeWidget()
}
