package com.unideck.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.color.ColorProvider as DayNightColorProvider
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.unideck.app.widget.core.SafeGlanceAppWidgetReceiver
import com.unideck.app.widget.core.UniDeckGlanceTheme
import com.unideck.app.widget.core.UniDeckWidgetNeutralPlaceholder
import com.unideck.app.widget.core.UniDeckWidgetRepository
import com.unideck.app.widget.core.UniDeckWidgetSnapshot
import com.unideck.app.widget.core.WidgetDestination
import com.unideck.app.widget.core.WidgetExamRadarState
import com.unideck.app.widget.core.WidgetExpressiveGraphics
import com.unideck.app.widget.core.WidgetStateKeys
import com.unideck.app.widget.core.openAppDestinationAction
import com.unideck.app.widget.core.resolveColorArgb
import com.unideck.app.widget.core.widgetMediumStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

class ExamRadarWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    companion object {
        private val COMPACT_2X2 = DpSize(140.dp, 140.dp)
        private val EXPANDED_2X2 = DpSize(180.dp, 180.dp)
    }

    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(COMPACT_2X2, EXPANDED_2X2))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initialSnapshot = UniDeckWidgetRepository.loadSnapshotSafely(context)
        provideContent {
            val prefsState = currentState<Preferences>()
            val lastUpdatedMs = runCatching {
                prefsState[WidgetStateKeys.LAST_UPDATED_MS] ?: 0L
            }.getOrDefault(0L)
            val currentEpochDay = LocalDate.now().toEpochDay()
            val snapshot by produceState<UniDeckWidgetSnapshot?>(
                initialValue = initialSnapshot,
                key1 = lastUpdatedMs,
                key2 = currentEpochDay
            ) {
                if (lastUpdatedMs != 0L || value == null) {
                    val loaded = UniDeckWidgetRepository.loadSnapshotSafely(context)
                    if (loaded != null) {
                        value = loaded
                    }
                }
            }
            val currentSnapshot = snapshot
            if (currentSnapshot != null) {
                key(lastUpdatedMs, currentEpochDay) {
                    UniDeckGlanceTheme(context = context, preferences = currentSnapshot.preferences) {
                        ExamRadarContent(context = context, snapshot = currentSnapshot)
                    }
                }
            } else {
                UniDeckWidgetNeutralPlaceholder(context = context)
            }
        }
    }
}

@Composable
private fun ExamRadarContent(
    context: Context,
    snapshot: UniDeckWidgetSnapshot
) {
    val radar = snapshot.examRadar ?: WidgetExamRadarState(
        headline = "EXAMS",
        subtext = "Set dates",
        progress = 0f,
        hasDates = false
    )

    val bgColorArgb = resolveColorArgb(GlanceTheme.colors.primaryContainer)
    val activeColorArgb = resolveColorArgb(GlanceTheme.colors.primary)
    val trackColorArgb = ColorUtils.setAlphaComponent(activeColorArgb, 89)
    val onContainerArgb = resolveColorArgb(GlanceTheme.colors.onPrimaryContainer)
    val mutedSubtextColor = Color(ColorUtils.setAlphaComponent(onContainerArgb, 204))

    val radarBitmap = WidgetExpressiveGraphics.renderExamRadarBitmap(
        sizePx = 440,
        progress = if (radar.hasDates) radar.progress else 0f,
        backgroundColor = bgColorArgb,
        activeColor = activeColorArgb,
        trackColor = trackColorArgb,
        waveCount = 14
    )

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .clickable(openAppDestinationAction(context, WidgetDestination.ACADEMIC_SETTINGS)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            provider = ImageProvider(radarBitmap),
            contentDescription = "${radar.headline} ${radar.subtext}",
            contentScale = ContentScale.Fit,
            modifier = GlanceModifier.fillMaxSize()
        )

        Column(
            modifier = GlanceModifier.padding(horizontal = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = radar.headline,
                style = TextStyle(
                    color = GlanceTheme.colors.onPrimaryContainer,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )

            Spacer(modifier = GlanceModifier.height(2.dp))

            Text(
                text = radar.subtext,
                style = widgetMediumStyle(
                    color = DayNightColorProvider(day = mutedSubtextColor, night = mutedSubtextColor),
                    fontSize = 12.sp
                ),
                maxLines = 1
            )
        }
    }
}

class ExamRadarWidgetReceiver : SafeGlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ExamRadarWidget()

    override fun onEnabled(context: Context) {
        runCatching { super.onEnabled(context) }
        runCatching { ExamRadarWidgetScheduler.scheduleMidnightRefreshAsync(context) }
    }

    override fun onDisabled(context: Context) {
        runCatching { super.onDisabled(context) }
        runCatching { ExamRadarWidgetScheduler.cancel(context) }
    }
}
