package com.unideck.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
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
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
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
import java.time.LocalDate
import java.time.format.TextStyle as DateTextStyle
import java.util.Locale

class AcademicBentoWidget : GlanceAppWidget() {

    companion object {
        private val BENTO_4X4 = DpSize(250.dp, 250.dp)
    }

    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(BENTO_4X4))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = UniDeckWidgetRepository.loadSnapshot(context)
        provideContent {
            UniDeckGlanceTheme(context = context, preferences = snapshot.preferences) {
                AcademicBentoContent(context = context, snapshot = snapshot)
            }
        }
    }
}

@Composable
private fun AcademicBentoContent(
    context: Context,
    snapshot: UniDeckWidgetSnapshot
) {
    val today = LocalDate.ofEpochDay(snapshot.todayEpochDay)
    val weekdayName = today.dayOfWeek.getDisplayName(DateTextStyle.FULL, Locale.getDefault())
    val hasAttendance = snapshot.overallTotal > 0
    val pctInt = snapshot.overallPercentageRounded
    val pctText = if (hasAttendance) "$pctInt%" else "--%"
    val isBelow = hasAttendance && pctInt < snapshot.attendanceTargetPercent

    val stats = AcademicCalculator.computeAttendanceStats(
        logs = emptyList(),
        thresholdPercent = snapshot.attendanceTargetPercent,
        initialAttended = snapshot.overallPresent,
        initialTotal = snapshot.overallTotal
    )
    val statusText = when {
        !hasAttendance -> "No logs"
        stats.classesNeeded > 0 -> "Attend ${stats.classesNeeded}"
        else -> "+${stats.safeBunks} safe"
    }

    val activeColor = resolveColorArgb(
        if (isBelow) GlanceTheme.colors.error else GlanceTheme.colors.primary
    )
    val trackColor = ColorUtils.setAlphaComponent(activeColor, 64)
    val density = LocalContext.current.resources.displayMetrics.density
    val ringSizePx = (74f * density).toInt()
    val wavyRingBitmap = WidgetExpressiveGraphics.renderWavyScallopedRingBitmap(
        sizePx = ringSizePx,
        progress = if (hasAttendance) (pctInt / 100f).coerceIn(0f, 1f) else 0f,
        activeColor = activeColor,
        trackColor = trackColor,
        strokeWidthPx = 6f * density,
        waveCount = 12
    )

    val hasMarks = snapshot.estimatedSgpa != null && snapshot.estimatedSgpa > 0.0
    val sgpaText = if (hasMarks) String.format(Locale.US, "%.2f", snapshot.estimatedSgpa) else "No marks yet"
    val avgText = if (hasMarks) {
        snapshot.avgScorePercent?.let { "${it.toInt()}% avg" } ?: "Tap for scores"
    } else {
        "Add exam scores"
    }

    val upNextClasses = snapshot.todayClasses
        .filter { it.isLive || it.isUpcoming }
        .take(3)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(28.dp)
            .background(GlanceTheme.colors.primaryContainer)
            .padding(14.dp)
    ) {
        // Top row: Oversized bold date/day
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .clickable(openAppDestinationAction(context, WidgetDestination.TODAY))
                .padding(horizontal = 2.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${today.dayOfMonth}",
                style = widgetBoldStyle(GlanceTheme.colors.primary, 22.sp),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.width(8.dp))
            Text(
                text = "$weekdayName • ${snapshot.semesterName}",
                style = widgetBoldStyle(GlanceTheme.colors.onPrimaryContainer, 14.sp),
                modifier = GlanceModifier.defaultWeight(),
                maxLines = 1
            )
        }

        Spacer(modifier = GlanceModifier.height(10.dp))

        // Middle row: Two equal rounded squircle cards
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            // Left: Wavy scalloped Attendance ring + %
            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .cornerRadius(22.dp)
                    .background(GlanceTheme.colors.surface)
                    .clickable(openAppDestinationAction(context, WidgetDestination.COURSES))
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = GlanceModifier.size(64.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        provider = ImageProvider(wavyRingBitmap),
                        contentDescription = "Attendance $pctText",
                        modifier = GlanceModifier.size(64.dp)
                    )
                    Text(
                        text = pctText,
                        style = widgetBoldStyle(GlanceTheme.colors.onSurface, 15.sp),
                        maxLines = 1
                    )
                }
                Spacer(modifier = GlanceModifier.height(6.dp))
                Text(
                    text = "Attendance",
                    style = widgetBoldStyle(GlanceTheme.colors.onSurface, 12.sp),
                    maxLines = 1
                )
                Text(
                    text = statusText,
                    style = widgetMediumStyle(
                        if (isBelow) GlanceTheme.colors.error else GlanceTheme.colors.primary,
                        11.sp
                    ),
                    maxLines = 1
                )
            }

            Spacer(modifier = GlanceModifier.width(10.dp))

            // Right: Oversized Est. SGPA
            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .cornerRadius(22.dp)
                    .background(GlanceTheme.colors.surface)
                    .clickable(openAppDestinationAction(context, WidgetDestination.SCORES))
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = GlanceModifier.size(64.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = sgpaText,
                        style = widgetBoldStyle(
                            if (hasMarks) GlanceTheme.colors.primary else GlanceTheme.colors.onSurfaceVariant,
                            if (hasMarks) 26.sp else 13.sp
                        ),
                        maxLines = 2
                    )
                }
                Spacer(modifier = GlanceModifier.height(6.dp))
                Text(
                    text = "Est. SGPA",
                    style = widgetBoldStyle(GlanceTheme.colors.onSurface, 12.sp),
                    maxLines = 1
                )
                Text(
                    text = avgText,
                    style = widgetMediumStyle(GlanceTheme.colors.onSurfaceVariant, 11.sp),
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(10.dp))

        // Bottom "Up next" compact rounded card
        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .defaultWeight()
                .cornerRadius(22.dp)
                .background(GlanceTheme.colors.surface)
                .clickable(openAppDestinationAction(context, WidgetDestination.TODAY))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Alignment.CenterVertically
        ) {
            Text(
                text = "Up next",
                style = widgetBoldStyle(GlanceTheme.colors.primary, 12.sp),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.height(4.dp))
            if (upNextClasses.isEmpty()) {
                val emptyMsg = when {
                    snapshot.isHoliday -> snapshot.holidayName?.ifBlank { "Holiday Today" } ?: "Holiday Today"
                    snapshot.isExamDay -> "Exam Day"
                    snapshot.isOutsideSemester -> "Outside Semester Dates"
                    snapshot.todayClasses.isEmpty() -> "No classes today"
                    else -> "All done for today"
                }
                Text(
                    text = emptyMsg,
                    style = widgetMediumStyle(GlanceTheme.colors.onSurfaceVariant, 12.sp),
                    maxLines = 1
                )
            } else {
                upNextClasses.forEachIndexed { idx, cls ->
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = GlanceModifier
                                .cornerRadius(8.dp)
                                .background(
                                    if (cls.isLive) GlanceTheme.colors.primary else GlanceTheme.colors.secondaryContainer
                                )
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cls.startLabel,
                                style = widgetBoldStyle(
                                    if (cls.isLive) GlanceTheme.colors.onPrimary else GlanceTheme.colors.onSecondaryContainer,
                                    10.sp
                                ),
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = GlanceModifier.width(8.dp))
                        Text(
                            text = cls.name,
                            style = widgetBoldStyle(GlanceTheme.colors.onSurface, 12.sp),
                            modifier = GlanceModifier.defaultWeight(),
                            maxLines = 1
                        )
                        if (cls.room.isNotBlank()) {
                            Spacer(modifier = GlanceModifier.width(6.dp))
                            Text(
                                text = cls.room,
                                style = widgetMediumStyle(GlanceTheme.colors.onSurfaceVariant, 11.sp),
                                maxLines = 1
                            )
                        }
                    }
                    if (idx < upNextClasses.lastIndex) {
                        Spacer(modifier = GlanceModifier.height(4.dp))
                    }
                }
            }
        }
    }
}

class AcademicBentoWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AcademicBentoWidget()
}
