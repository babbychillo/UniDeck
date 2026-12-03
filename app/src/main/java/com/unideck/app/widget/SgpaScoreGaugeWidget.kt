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
import java.util.Locale
import kotlin.math.roundToInt

class SgpaScoreGaugeWidget : GlanceAppWidget() {

    companion object {
        private val SQUARE_2X2 = DpSize(110.dp, 110.dp)
    }

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(SQUARE_2X2))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = UniDeckWidgetRepository.loadSnapshot(context)
        provideContent {
            val prefs = currentState<Preferences>()
            val modeIndex = (prefs[WidgetStateKeys.SGPA_MODE_INDEX] ?: 0) % 3
            UniDeckGlanceTheme(context = context, preferences = snapshot.preferences) {
                SgpaScoreGaugeContent(context = context, snapshot = snapshot, modeIndex = modeIndex)
            }
        }
    }
}

@Composable
private fun SgpaScoreGaugeContent(
    context: Context,
    snapshot: UniDeckWidgetSnapshot,
    modeIndex: Int
) {
    val valueText: String
    val labelText: String
    val subText: String
    val progress: Float

    when (modeIndex) {
        1 -> {
            val avg = snapshot.avgScorePercent
            valueText = avg?.let { "${it.roundToInt()}%" } ?: "--%"
            labelText = "Avg Score"
            subText = snapshot.semesterName
            progress = ((avg ?: 0.0) / 100.0).toFloat().coerceIn(0f, 1f)
        }
        2 -> {
            val best = snapshot.bestScoreCourse
            val low = snapshot.lowestScoreCourse
            valueText = best?.let { "${it.totalScore.roundToInt()}%" } ?: "--%"
            labelText = best?.let { "Top ${it.code}" } ?: "Courses"
            subText = low?.let { "Low ${it.code} ${it.totalScore.roundToInt()}%" } ?: "Tap to cycle"
            progress = ((best?.totalScore ?: 0f) / 100f).coerceIn(0f, 1f)
        }
        else -> {
            val sgpa = snapshot.estimatedSgpa
            valueText = sgpa?.let { String.format(Locale.US, "%.2f", it) } ?: "--"
            labelText = "Est. SGPA"
            subText = snapshot.semesterName
            progress = ((sgpa ?: 0.0) / 10.0).toFloat().coerceIn(0f, 1f)
        }
    }

    val density = LocalContext.current.resources.displayMetrics.density
    val ringBitmap = WidgetExpressiveGraphics.renderRadialArcGaugeBitmap(
        sizePx = (140f * density).toInt(),
        progress = progress,
        activeColor = resolveColorArgb(GlanceTheme.colors.primary),
        trackColor = resolveColorArgb(GlanceTheme.colors.surfaceVariant),
        strokeWidthPx = 11f * density
    )

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(26.dp)
            .background(GlanceTheme.colors.surface)
            .clickable(
                actionRunCallback<CycleWidgetItemAction>(
                    actionParametersOf(
                        WidgetActionParams.STATE_KEY to WidgetStateKeys.SGPA_MODE_INDEX.name,
                        WidgetActionParams.DELTA to 1,
                        WidgetActionParams.MODULO to 3
                    )
                )
            )
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = labelText,
                style = widgetBoldStyle(GlanceTheme.colors.primary, 11.sp),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight()
            )
            Box(
                modifier = GlanceModifier
                    .cornerRadius(10.dp)
                    .background(GlanceTheme.colors.secondaryContainer)
                    .clickable(openAppDestinationAction(context, WidgetDestination.SCORES))
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_scores),
                    contentDescription = "Open Scores",
                    colorFilter = ColorFilter.tint(GlanceTheme.colors.onSecondaryContainer),
                    modifier = GlanceModifier.size(14.dp)
                )
            }
        }

        Box(
            modifier = GlanceModifier.defaultWeight().fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Image(
                provider = ImageProvider(ringBitmap),
                contentDescription = labelText,
                modifier = GlanceModifier.size(92.dp)
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = valueText,
                    style = widgetBoldStyle(GlanceTheme.colors.onSurface, 20.sp).copy(textAlign = TextAlign.Center),
                    maxLines = 1
                )
                Text(
                    text = subText,
                    style = widgetMediumStyle(GlanceTheme.colors.onSurfaceVariant, 9.sp).copy(textAlign = TextAlign.Center),
                    maxLines = 1
                )
            }
        }
    }
}

class SgpaScoreGaugeWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SgpaScoreGaugeWidget()
}
