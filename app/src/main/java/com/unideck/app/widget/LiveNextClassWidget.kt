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
import androidx.glance.action.actionParametersOf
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
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.Text
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.widget.core.LogClassAttendanceAction
import com.unideck.app.widget.core.UniDeckGlanceTheme
import com.unideck.app.widget.core.UniDeckWidgetRepository
import com.unideck.app.widget.core.UniDeckWidgetSnapshot
import com.unideck.app.widget.core.WidgetActionParams
import com.unideck.app.widget.core.WidgetDestination
import com.unideck.app.widget.core.WidgetExpressiveGraphics
import com.unideck.app.widget.core.WidgetScheduleClass
import com.unideck.app.widget.core.attendanceButtonColors
import com.unideck.app.widget.core.openAppDestinationAction
import com.unideck.app.widget.core.resolveColorArgb
import com.unideck.app.widget.core.widgetBoldStyle
import com.unideck.app.widget.core.widgetMediumStyle

class LiveNextClassWidget : GlanceAppWidget() {

    companion object {
        private val DEFAULT_4X2 = DpSize(250.dp, 110.dp)
    }

    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(DEFAULT_4X2))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = UniDeckWidgetRepository.loadSnapshot(context)
        provideContent {
            UniDeckGlanceTheme(context = context, preferences = snapshot.preferences) {
                LiveNextClassContent(context = context, snapshot = snapshot)
            }
        }
    }
}

@Composable
private fun LiveNextClassContent(
    context: Context,
    snapshot: UniDeckWidgetSnapshot
) {
    val active = snapshot.liveOrNextClass
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(GlanceTheme.colors.surface)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        if (active == null) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(18.dp)
                    .background(GlanceTheme.colors.surfaceVariant)
                    .clickable(openAppDestinationAction(context, WidgetDestination.TODAY))
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val headline = when {
                        snapshot.isHoliday -> snapshot.holidayName ?: "Holiday Today"
                        snapshot.isExamDay -> "Exam Day"
                        snapshot.todayClasses.isNotEmpty() -> "All Classes Done Today"
                        else -> "No More Classes Today"
                    }
                    Text(
                        text = headline,
                        style = widgetBoldStyle(GlanceTheme.colors.onSurface, 14.sp),
                        maxLines = 1
                    )
                    Spacer(modifier = GlanceModifier.height(3.dp))
                    Text(
                        text = "${snapshot.dayLabel} • Tap to open Today",
                        style = widgetMediumStyle(GlanceTheme.colors.onSurfaceVariant, 11.sp),
                        maxLines = 1
                    )
                }
            }
            return@Column
        }

        // Header row: status pill + course code + time left pill
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .clickable(openAppDestinationAction(context, WidgetDestination.TODAY)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = GlanceModifier
                    .cornerRadius(12.dp)
                    .background(
                        if (active.isLive) GlanceTheme.colors.primaryContainer
                        else GlanceTheme.colors.secondaryContainer
                    )
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = if (active.isLive) "LIVE" else "UP NEXT",
                    style = widgetBoldStyle(
                        if (active.isLive) GlanceTheme.colors.onPrimaryContainer
                        else GlanceTheme.colors.onSecondaryContainer,
                        10.sp
                    ),
                    maxLines = 1
                )
            }
            Spacer(modifier = GlanceModifier.width(8.dp))
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "${active.code} • ${active.name}",
                    style = widgetBoldStyle(GlanceTheme.colors.onSurface, 13.sp),
                    maxLines = 1
                )
                val subtitle = buildString {
                    if (active.faculty.isNotBlank()) {
                        append(active.faculty)
                        append(" • ")
                    }
                    append(active.timeRange)
                    if (active.room.isNotBlank()) {
                        append(" • ")
                        append(active.room)
                    }
                }
                Text(
                    text = subtitle,
                    style = widgetMediumStyle(GlanceTheme.colors.onSurfaceVariant, 11.sp),
                    maxLines = 1
                )
            }
            Spacer(modifier = GlanceModifier.width(6.dp))
            Box(
                modifier = GlanceModifier
                    .cornerRadius(12.dp)
                    .background(GlanceTheme.colors.tertiaryContainer)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                val timeLabel = if (active.isLive) {
                    "${active.minutesRemaining}m left"
                } else {
                    formatUntilStart(active.minutesUntilStart)
                }
                Text(
                    text = timeLabel,
                    style = widgetBoldStyle(GlanceTheme.colors.onTertiaryContainer, 11.sp),
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        // Wavy progress bar
        val density = LocalContext.current.resources.displayMetrics.density
        val activeArgb = resolveColorArgb(GlanceTheme.colors.primary)
        val trackArgb = resolveColorArgb(GlanceTheme.colors.surfaceVariant)
        val thumbArgb = resolveColorArgb(GlanceTheme.colors.primary)
        val waveBitmap = WidgetExpressiveGraphics.renderWavyProgressBitmap(
            widthPx = (240f * density).toInt(),
            heightPx = (20f * density).toInt(),
            progress = active.progressFraction,
            activeColor = activeArgb,
            trackColor = trackArgb,
            thumbColor = thumbArgb,
            density = density
        )
        Image(
            provider = ImageProvider(waveBitmap),
            contentDescription = "Class progress",
            modifier = GlanceModifier
                .fillMaxWidth()
                .height(20.dp)
        )

        Spacer(modifier = GlanceModifier.height(8.dp))

        // Interactive Can / Abs / Pre action row
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiveActionButton(
                label = "Can",
                targetStatus = AttendanceStatus.CANCELLED,
                item = active,
                modifier = GlanceModifier.defaultWeight()
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            LiveActionButton(
                label = "Abs",
                targetStatus = AttendanceStatus.ABSENT,
                item = active,
                modifier = GlanceModifier.defaultWeight()
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            LiveActionButton(
                label = "Pre",
                targetStatus = AttendanceStatus.PRESENT,
                item = active,
                modifier = GlanceModifier.defaultWeight()
            )
        }
    }
}

@Composable
private fun LiveActionButton(
    label: String,
    targetStatus: String,
    item: WidgetScheduleClass,
    modifier: GlanceModifier = GlanceModifier
) {
    val isSelected = item.attendanceStatus != null &&
        AttendanceStatus.normalize(item.attendanceStatus) == AttendanceStatus.normalize(targetStatus)
    val (bg, fg) = if (isSelected) {
        attendanceButtonColors(buttonStatus = targetStatus, activeStatus = item.attendanceStatus)
    } else {
        GlanceTheme.colors.surfaceVariant to GlanceTheme.colors.onSurface
    }
    Box(
        modifier = modifier
            .cornerRadius(14.dp)
            .background(bg)
            .clickable(
                actionRunCallback<LogClassAttendanceAction>(
                    actionParametersOf(
                        WidgetActionParams.COURSE_ID to item.courseId,
                        WidgetActionParams.DATE_EPOCH_DAY to item.dateEpochDay,
                        WidgetActionParams.COMPONENT_TYPE to item.componentType,
                        WidgetActionParams.STATUS to targetStatus
                    )
                )
            )
            .padding(vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = widgetBoldStyle(fg, 12.sp),
            maxLines = 1
        )
    }
}

private fun formatUntilStart(minutes: Int): String = when {
    minutes <= 0 -> "Now"
    minutes < 60 -> "In ${minutes}m"
    else -> {
        val h = minutes / 60
        val m = minutes % 60
        if (m == 0) "In ${h}h" else "In ${h}h ${m}m"
    }
}

class LiveNextClassWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LiveNextClassWidget()
}
