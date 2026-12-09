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
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.unideck.app.widget.core.UniDeckGlanceTheme
import com.unideck.app.widget.core.UniDeckWidgetRepository
import com.unideck.app.widget.core.UniDeckWidgetSnapshot
import com.unideck.app.widget.core.WidgetDestination
import com.unideck.app.widget.core.WidgetExpressiveGraphics
import com.unideck.app.widget.core.WidgetStateKeys
import com.unideck.app.widget.core.WidgetSubjectExamRadarState
import com.unideck.app.widget.core.openAppDestinationAction
import com.unideck.app.widget.core.openSubjectDetailAction
import com.unideck.app.widget.core.resolveColorArgb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

class SubjectExamRadarWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    companion object {
        private val COMPACT_2X2 = DpSize(140.dp, 140.dp)
        private val EXPANDED_2X2 = DpSize(180.dp, 180.dp)
    }

    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(COMPACT_2X2, EXPANDED_2X2))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefsState = currentState<Preferences>()
            val lastUpdatedMs = prefsState[WidgetStateKeys.LAST_UPDATED_MS] ?: 0L
            val currentEpochDay = LocalDate.now().toEpochDay()
            val snapshot by produceState<UniDeckWidgetSnapshot?>(
                initialValue = null,
                key1 = lastUpdatedMs,
                key2 = currentEpochDay
            ) {
                value = withContext(Dispatchers.IO) {
                    UniDeckWidgetRepository.loadSnapshot(context)
                }
            }
            val currentSnapshot = snapshot
            if (currentSnapshot != null) {
                key(lastUpdatedMs, currentEpochDay) {
                    UniDeckGlanceTheme(context = context, preferences = currentSnapshot.preferences) {
                        SubjectExamRadarContent(context = context, snapshot = currentSnapshot)
                    }
                }
            }
        }
    }
}

@Composable
private fun SubjectExamRadarContent(
    context: Context,
    snapshot: UniDeckWidgetSnapshot
) {
    val radar = snapshot.subjectExamRadar ?: WidgetSubjectExamRadarState(
        courseId = null,
        headline = "No exams",
        countdownText = "Tap to set dates",
        subLabel = "",
        progress = 0f,
        hasSubjectExam = false,
        hasSemesterExamDates = false
    )

    val bgColorArgb = resolveColorArgb(GlanceTheme.colors.primaryContainer)
    val activeColorArgb = resolveColorArgb(GlanceTheme.colors.primary)
    val trackColorArgb = ColorUtils.setAlphaComponent(activeColorArgb, 89)
    val onContainerArgb = resolveColorArgb(GlanceTheme.colors.onPrimaryContainer)
    val countdownColor = Color(ColorUtils.setAlphaComponent(onContainerArgb, 217))
    val subLabelColor = Color(ColorUtils.setAlphaComponent(onContainerArgb, 179))

    val radarBitmap = WidgetExpressiveGraphics.renderExamRadarBitmap(
        sizePx = 440,
        progress = if (radar.hasSubjectExam) radar.progress else 0f,
        backgroundColor = bgColorArgb,
        activeColor = activeColorArgb,
        trackColor = trackColorArgb,
        waveCount = 14
    )

    val tapAction = when {
        radar.hasSubjectExam && radar.courseId != null ->
            openSubjectDetailAction(context, radar.courseId)
        radar.hasSemesterExamDates ->
            openAppDestinationAction(context, WidgetDestination.COURSES)
        else ->
            openAppDestinationAction(context, WidgetDestination.ACADEMIC_SETTINGS)
    }

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .clickable(tapAction),
        contentAlignment = Alignment.Center
    ) {
        Image(
            provider = ImageProvider(radarBitmap),
            contentDescription = "${radar.headline} ${radar.countdownText}",
            contentScale = ContentScale.Fit,
            modifier = GlanceModifier.fillMaxSize()
        )

        Column(
            modifier = GlanceModifier.padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = radar.headline,
                style = TextStyle(
                    color = GlanceTheme.colors.onPrimaryContainer,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                ),
                maxLines = 1
            )

            Spacer(modifier = GlanceModifier.height(2.dp))

            Text(
                text = radar.countdownText,
                style = TextStyle(
                    color = DayNightColorProvider(day = countdownColor, night = countdownColor),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                ),
                maxLines = 1
            )

            if (radar.subLabel.isNotBlank()) {
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = radar.subLabel,
                    style = TextStyle(
                        color = DayNightColorProvider(day = subLabelColor, night = subLabelColor),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Normal,
                        textAlign = TextAlign.Center
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

class SubjectExamRadarWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SubjectExamRadarWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        ExamRadarWidgetScheduler.scheduleMidnightRefreshAsync(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        ExamRadarWidgetScheduler.scheduleMidnightRefreshAsync(context)
    }
}
