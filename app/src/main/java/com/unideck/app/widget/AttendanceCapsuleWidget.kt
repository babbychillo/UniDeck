package com.unideck.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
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
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.Text
import com.unideck.app.widget.core.CycleWidgetItemAction
import com.unideck.app.widget.core.UniDeckGlanceTheme
import com.unideck.app.widget.core.UniDeckWidgetRepository
import com.unideck.app.widget.core.UniDeckWidgetSnapshot
import com.unideck.app.widget.core.WidgetActionParams
import com.unideck.app.widget.core.WidgetExpressiveGraphics
import com.unideck.app.widget.core.WidgetStateKeys
import com.unideck.app.widget.core.resolveColorArgb
import com.unideck.app.widget.core.widgetBoldStyle
import com.unideck.app.widget.core.widgetMediumStyle

class AttendanceCapsuleWidget : GlanceAppWidget() {

    companion object {
        private val CAPSULE_2X1 = DpSize(110.dp, 48.dp)
    }

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(CAPSULE_2X1))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = UniDeckWidgetRepository.loadSnapshot(context)
        provideContent {
            val prefs = currentState<Preferences>()
            val modeIndex = (prefs[WidgetStateKeys.CAPSULE_MODE_INDEX] ?: 0) % 2
            UniDeckGlanceTheme(context = context, preferences = snapshot.preferences) {
                AttendanceCapsuleContent(snapshot = snapshot, modeIndex = modeIndex)
            }
        }
    }
}

@Composable
private fun AttendanceCapsuleContent(
    snapshot: UniDeckWidgetSnapshot,
    modeIndex: Int
) {
    val showLowest = modeIndex == 1 && snapshot.lowestCourse != null
    val percentInt: Int
    val percentText: String
    val labelText: String
    val subText: String
    val isBelowTarget: Boolean

    if (showLowest) {
        val lowest = snapshot.lowestCourse!!
        percentInt = if (lowest.total > 0) lowest.percentageRounded else 0
        percentText = if (lowest.total > 0) "${percentInt}%" else "--%"
        labelText = lowest.code
        subText = "Lowest • ${lowest.present}/${lowest.total}"
        isBelowTarget = lowest.total > 0 && !lowest.isAboveTarget
    } else {
        percentInt = snapshot.overallPercentageRounded
        percentText = if (snapshot.overallTotal > 0) "${percentInt}%" else "--%"
        labelText = "Overall"
        subText = "${snapshot.overallPresent}/${snapshot.overallTotal} • Tap"
        isBelowTarget = snapshot.overallTotal > 0 && percentInt < snapshot.attendanceTargetPercent
    }

    val fillProvider = if (isBelowTarget) GlanceTheme.colors.errorContainer else GlanceTheme.colors.primaryContainer
    val textProvider = if (isBelowTarget) GlanceTheme.colors.onErrorContainer else GlanceTheme.colors.onPrimaryContainer
    val trackArgb = resolveColorArgb(GlanceTheme.colors.surfaceVariant)
    val fillArgb = resolveColorArgb(fillProvider)
    val density = LocalContext.current.resources.displayMetrics.density

    val capsuleBitmap = WidgetExpressiveGraphics.renderCapsuleProgressBitmap(
        widthPx = (180f * density).toInt(),
        heightPx = (64f * density).toInt(),
        progress = (percentInt / 100f).coerceIn(0f, 1f),
        fillColor = fillArgb,
        trackColor = trackArgb,
        cornerRadiusPx = 32f * density
    )

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(28.dp)
            .background(GlanceTheme.colors.surfaceVariant)
            .clickable(
                actionRunCallback<CycleWidgetItemAction>(
                    actionParametersOf(
                        WidgetActionParams.STATE_KEY to WidgetStateKeys.CAPSULE_MODE_INDEX.name,
                        WidgetActionParams.DELTA to 1,
                        WidgetActionParams.MODULO to 2
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            provider = ImageProvider(capsuleBitmap),
            contentDescription = "Attendance fill",
            contentScale = ContentScale.FillBounds,
            modifier = GlanceModifier.fillMaxSize()
        )
        Row(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = percentText,
                style = widgetBoldStyle(textProvider, 26.sp),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.width(10.dp))
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = labelText,
                    style = widgetBoldStyle(GlanceTheme.colors.onSurface, 12.sp),
                    maxLines = 1
                )
                Text(
                    text = subText,
                    style = widgetMediumStyle(GlanceTheme.colors.onSurfaceVariant, 10.sp),
                    maxLines = 1
                )
            }
        }
    }
}

class AttendanceCapsuleWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AttendanceCapsuleWidget()
}
