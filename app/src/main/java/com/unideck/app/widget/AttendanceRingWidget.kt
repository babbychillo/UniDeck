package com.unideck.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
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
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.Text
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.domain.PercentageFormatter
import com.unideck.app.widget.core.SafeGlanceAppWidgetReceiver
import com.unideck.app.widget.core.UniDeckGlanceTheme
import com.unideck.app.widget.core.UniDeckWidgetNeutralPlaceholder
import com.unideck.app.widget.core.UniDeckWidgetRepository
import com.unideck.app.widget.core.UniDeckWidgetSnapshot
import com.unideck.app.widget.core.WidgetDestination
import com.unideck.app.widget.core.WidgetExpressiveGraphics
import com.unideck.app.widget.core.WidgetStateKeys
import com.unideck.app.widget.core.openAppDestinationAction
import com.unideck.app.widget.core.resolveColorArgb
import com.unideck.app.widget.core.widgetBoldStyle
import com.unideck.app.widget.core.widgetMediumStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

class AttendanceRingWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    companion object {
        private val RING_2X2 = DpSize(120.dp, 120.dp)
    }

    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(RING_2X2))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initialSnapshot = UniDeckWidgetRepository.loadSnapshotSafely(context)
        provideContent {
            val prefsState = currentState<Preferences>()
            val lastUpdatedMs = runCatching {
                prefsState[WidgetStateKeys.LAST_UPDATED_MS] ?: 0L
            }.getOrDefault(0L)
            val snapshot by produceState<UniDeckWidgetSnapshot?>(initialValue = initialSnapshot, key1 = lastUpdatedMs) {
                if (lastUpdatedMs != 0L || value == null) {
                    val loaded = UniDeckWidgetRepository.loadSnapshotSafely(context)
                    if (loaded != null) {
                        value = loaded
                    }
                }
            }
            val currentSnapshot = snapshot
            if (currentSnapshot != null) {
                key(lastUpdatedMs) {
                    UniDeckGlanceTheme(context = context, preferences = currentSnapshot.preferences) {
                        AttendanceRingContent(context = context, snapshot = currentSnapshot)
                    }
                }
            } else {
                UniDeckWidgetNeutralPlaceholder(context = context)
            }
        }
    }
}

@Composable
private fun AttendanceRingContent(
    context: Context,
    snapshot: UniDeckWidgetSnapshot
) {
    val headerLabel = snapshot.semesterName
        .trim()
        .takeIf { it.isNotBlank() }
        ?.let { "$it • Overall" }
        ?: "Overall"

    val hasData = snapshot.overallTotal > 0
    val percentInt = if (hasData) {
        PercentageFormatter.roundToInt(snapshot.overallPresent, snapshot.overallTotal)
    } else {
        0
    }
    val percentText = if (hasData) {
        PercentageFormatter.formatInt(snapshot.overallPresent, snapshot.overallTotal)
    } else {
        "--%"
    }
    val target = snapshot.attendanceTargetPercent
    val isBelow = hasData && percentInt < target

    val stats = AcademicCalculator.computeAttendanceStats(
        logs = emptyList(),
        thresholdPercent = target,
        initialAttended = snapshot.overallPresent,
        initialTotal = snapshot.overallTotal
    )
    val statusText = when {
        !hasData -> "No logs yet"
        stats.classesNeeded > 0 -> "Attend ${stats.classesNeeded}"
        else -> "+${stats.safeBunks} safe"
    }

    val activeColor = resolveColorArgb(
        if (isBelow) GlanceTheme.colors.error else GlanceTheme.colors.primary
    )
    val trackColor = ColorUtils.setAlphaComponent(activeColor, 64)
    val density = LocalContext.current.resources.displayMetrics.density
    val ringSizePx = (104f * density).toInt()

    val wavyRingBitmap = WidgetExpressiveGraphics.renderWavyScallopedRingBitmap(
        sizePx = ringSizePx,
        progress = if (hasData) {
            PercentageFormatter.progressFraction(snapshot.overallPresent, snapshot.overallTotal)
        } else {
            0f
        },
        activeColor = activeColor,
        trackColor = trackColor,
        strokeWidthPx = 7.5f * density,
        waveCount = 12
    )

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(28.dp)
            .background(if (isBelow) GlanceTheme.colors.errorContainer else GlanceTheme.colors.primaryContainer)
            .clickable(openAppDestinationAction(context, WidgetDestination.COURSES))
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = headerLabel,
            style = widgetMediumStyle(
                if (isBelow) GlanceTheme.colors.onErrorContainer else GlanceTheme.colors.onPrimaryContainer,
                10.sp
            ),
            maxLines = 1
        )

        Spacer(modifier = GlanceModifier.height(2.dp))

        Box(
            modifier = GlanceModifier.size(88.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                provider = ImageProvider(wavyRingBitmap),
                contentDescription = "Overall attendance $percentText",
                modifier = GlanceModifier.size(88.dp)
            )
            Text(
                text = percentText,
                style = widgetBoldStyle(
                    if (isBelow) GlanceTheme.colors.onErrorContainer else GlanceTheme.colors.onPrimaryContainer,
                    28.sp
                ),
                maxLines = 1
            )
        }

        Spacer(modifier = GlanceModifier.height(2.dp))

        Box(
            modifier = GlanceModifier
                .cornerRadius(12.dp)
                .background(GlanceTheme.colors.surface)
                .padding(horizontal = 9.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = statusText,
                style = widgetBoldStyle(
                    if (isBelow) GlanceTheme.colors.error else GlanceTheme.colors.primary,
                    11.sp
                ),
                maxLines = 1
            )
        }
    }
}

class AttendanceRingWidgetReceiver : SafeGlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AttendanceRingWidget()
}
