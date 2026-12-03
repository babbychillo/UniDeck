package com.unideck.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalSize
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
import com.unideck.app.widget.core.WidgetScheduleClass
import com.unideck.app.widget.core.attendanceButtonColors
import com.unideck.app.widget.core.attendanceRowBackground
import com.unideck.app.widget.core.attendanceRowForeground
import com.unideck.app.widget.core.openAppDestinationAction
import com.unideck.app.widget.core.widgetBoldStyle
import com.unideck.app.widget.core.widgetMediumStyle

class TodaysScheduleWidget : GlanceAppWidget() {

    companion object {
        private val COMPACT_4X2 = DpSize(250.dp, 110.dp)
        private val TALL_4X3 = DpSize(250.dp, 210.dp)
    }

    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(COMPACT_4X2, TALL_4X3))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = UniDeckWidgetRepository.loadSnapshot(context)
        provideContent {
            UniDeckGlanceTheme(context = context, preferences = snapshot.preferences) {
                TodaysScheduleContent(context = context, snapshot = snapshot)
            }
        }
    }
}

@Composable
private fun TodaysScheduleContent(
    context: Context,
    snapshot: UniDeckWidgetSnapshot
) {
    val size = LocalSize.current
    val maxRows = if (size.height >= 190.dp) 4 else 2
    val classes = snapshot.todayClasses.take(maxRows)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(GlanceTheme.colors.surface)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .clickable(openAppDestinationAction(context, WidgetDestination.TODAY)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "Today's Schedule",
                    style = widgetBoldStyle(GlanceTheme.colors.onSurface, 14.sp),
                    maxLines = 1
                )
                Text(
                    text = "${snapshot.dayLabel} • ${snapshot.semesterName}",
                    style = widgetMediumStyle(GlanceTheme.colors.onSurfaceVariant, 11.sp),
                    maxLines = 1
                )
            }
            Box(
                modifier = GlanceModifier
                    .cornerRadius(12.dp)
                    .background(GlanceTheme.colors.primaryContainer)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                val countText = if (snapshot.todayClasses.isEmpty()) {
                    "Free"
                } else {
                    "${snapshot.todayClasses.size} ${if (snapshot.todayClasses.size == 1) "class" else "classes"}"
                }
                Text(
                    text = countText,
                    style = widgetBoldStyle(GlanceTheme.colors.onPrimaryContainer, 11.sp),
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        if (classes.isEmpty()) {
            val emptyTitle = when {
                snapshot.isHoliday -> snapshot.holidayName ?: "Holiday Today"
                snapshot.isExamDay -> "Exam Day"
                snapshot.isOutsideSemester -> "Outside Semester Dates"
                else -> "No Classes Scheduled Today"
            }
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
                    Text(
                        text = emptyTitle,
                        style = widgetBoldStyle(GlanceTheme.colors.onSurface, 13.sp),
                        maxLines = 1
                    )
                    Spacer(modifier = GlanceModifier.height(2.dp))
                    Text(
                        text = "Tap to open Today",
                        style = widgetMediumStyle(GlanceTheme.colors.onSurfaceVariant, 11.sp),
                        maxLines = 1
                    )
                }
            }
        } else {
            Column(modifier = GlanceModifier.fillMaxWidth()) {
                classes.forEachIndexed { index, item ->
                    ScheduleRowPill(context = context, item = item)
                    if (index < classes.lastIndex) {
                        Spacer(modifier = GlanceModifier.height(6.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleRowPill(
    context: Context,
    item: WidgetScheduleClass
) {
    val rowBg = attendanceRowBackground(item.attendanceStatus)
    val rowFg = attendanceRowForeground(item.attendanceStatus)

    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .cornerRadius(18.dp)
            .background(rowBg)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = GlanceModifier
                .defaultWeight()
                .clickable(openAppDestinationAction(context, WidgetDestination.TODAY))
        ) {
            Text(
                text = "${item.startLabel} • ${item.code}",
                style = widgetBoldStyle(rowFg, 12.sp),
                maxLines = 1
            )
            Text(
                text = item.name,
                style = widgetMediumStyle(rowFg, 11.sp),
                maxLines = 1
            )
        }
        Spacer(modifier = GlanceModifier.width(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            QuickStatusChip(label = "Can", targetStatus = AttendanceStatus.CANCELLED, item = item)
            Spacer(modifier = GlanceModifier.width(4.dp))
            QuickStatusChip(label = "Abs", targetStatus = AttendanceStatus.ABSENT, item = item)
            Spacer(modifier = GlanceModifier.width(4.dp))
            QuickStatusChip(label = "Pre", targetStatus = AttendanceStatus.PRESENT, item = item)
        }
    }
}

@Composable
private fun QuickStatusChip(
    label: String,
    targetStatus: String,
    item: WidgetScheduleClass
) {
    val (bg, fg) = attendanceButtonColors(buttonStatus = targetStatus, activeStatus = item.attendanceStatus)
    Box(
        modifier = GlanceModifier
            .cornerRadius(12.dp)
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
            .padding(horizontal = 8.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = widgetBoldStyle(fg, 10.sp),
            maxLines = 1
        )
    }
}

class TodaysScheduleWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodaysScheduleWidget()
}
