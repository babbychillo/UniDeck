package com.unideck.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.Text
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.widget.core.UniDeckGlanceTheme
import com.unideck.app.widget.core.UniDeckWidgetRepository
import com.unideck.app.widget.core.UniDeckWidgetSnapshot
import com.unideck.app.widget.core.WidgetDestination
import com.unideck.app.widget.core.WidgetExpressiveGraphics
import com.unideck.app.widget.core.openAppDestinationAction
import com.unideck.app.widget.core.resolveColorArgb
import com.unideck.app.widget.core.widgetBoldStyle
import com.unideck.app.widget.core.widgetMediumStyle

class AttendanceRingWidget : GlanceAppWidget() {

    companion object {
        private val RING_2X2 = DpSize(120.dp, 120.dp)
    }

    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(RING_2X2))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = UniDeckWidgetRepository.loadSnapshot(context)
        provideContent {
            UniDeckGlanceTheme(context = context, preferences = snapshot.preferences) {
                AttendanceRingContent(context = context, snapshot = snapshot)
            }
        }
    }
}

@Composable
private fun AttendanceRingContent(
    context: Context,
    snapshot: UniDeckWidgetSnapshot
) {
    val hasData = snapshot.overallTotal > 0
    val percentInt = snapshot.overallPercentageRounded
    val percentText = if (hasData) "$percentInt%" else "--%"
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
    val trackColor = resolveColorArgb(GlanceTheme.colors.surfaceVariant)
    val badgeBgColor = resolveColorArgb(
        if (isBelow) GlanceTheme.colors.errorContainer else GlanceTheme.colors.primaryContainer
    )
    val density = LocalContext.current.resources.displayMetrics.density
    val ringSizePx = (92f * density).toInt()

    val badgeBitmap = WidgetExpressiveGraphics.renderScallopedBadgeBitmap(
        sizePx = ringSizePx,
        fillColor = badgeBgColor,
        lobes = 10,
        depthFraction = 0.06f
    )
    val ringBitmap = WidgetExpressiveGraphics.renderRadialArcGaugeBitmap(
        sizePx = ringSizePx,
        progress = if (hasData) (percentInt / 100f).coerceIn(0f, 1f) else 0f,
        activeColor = activeColor,
        trackColor = trackColor,
        strokeWidthPx = 8f * density,
        startAngle = -90f,
        sweepMax = 360f
    )

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(GlanceTheme.colors.surface)
            .clickable(openAppDestinationAction(context, WidgetDestination.COURSES))
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = GlanceModifier.size(86.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                provider = ImageProvider(badgeBitmap),
                contentDescription = null,
                modifier = GlanceModifier.size(86.dp)
            )
            Image(
                provider = ImageProvider(ringBitmap),
                contentDescription = "Overall attendance $percentText",
                modifier = GlanceModifier.size(86.dp)
            )
            Text(
                text = percentText,
                style = widgetBoldStyle(
                    if (isBelow) GlanceTheme.colors.onErrorContainer else GlanceTheme.colors.onPrimaryContainer,
                    20.sp
                ),
                maxLines = 1
            )
        }

        Spacer(modifier = GlanceModifier.height(6.dp))

        Box(
            modifier = GlanceModifier
                .cornerRadius(10.dp)
                .background(if (isBelow) GlanceTheme.colors.errorContainer else GlanceTheme.colors.secondaryContainer)
                .padding(horizontal = 8.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = statusText,
                style = widgetBoldStyle(
                    if (isBelow) GlanceTheme.colors.onErrorContainer else GlanceTheme.colors.onSecondaryContainer,
                    11.sp
                ),
                maxLines = 1
            )
        }

        Spacer(modifier = GlanceModifier.height(3.dp))

        Text(
            text = snapshot.semesterName,
            style = widgetMediumStyle(GlanceTheme.colors.onSurfaceVariant, 10.sp),
            maxLines = 1
        )
    }
}

class AttendanceRingWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AttendanceRingWidget()
}
