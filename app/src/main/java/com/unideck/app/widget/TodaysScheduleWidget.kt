package com.unideck.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.itemsIndexed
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
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.Text
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.domain.SubjectNameFormatter
import com.unideck.app.widget.core.LogClassAttendanceAction
import com.unideck.app.widget.core.SafeGlanceAppWidgetReceiver
import com.unideck.app.widget.core.UniDeckGlanceTheme
import com.unideck.app.widget.core.UniDeckWidgetNeutralPlaceholder
import com.unideck.app.widget.core.UniDeckWidgetRepository
import com.unideck.app.widget.core.UniDeckWidgetSnapshot
import com.unideck.app.widget.core.WidgetActionParams
import com.unideck.app.widget.core.WidgetDestination
import com.unideck.app.widget.core.WidgetScheduleClass
import com.unideck.app.widget.core.WidgetStateKeys
import com.unideck.app.widget.core.bloomAttendancePillColors
import com.unideck.app.widget.core.bloomAttendancePillLabel
import com.unideck.app.widget.core.openAppDestinationAction
import com.unideck.app.widget.core.widgetBoldStyle
import com.unideck.app.widget.core.widgetMediumStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.TextStyle as DateTextStyle
import java.util.Locale

class TodaysScheduleWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    companion object {
        private val COMPACT_4X2 = DpSize(250.dp, 110.dp)
        private val TALL_4X4 = DpSize(250.dp, 260.dp)
    }

    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(COMPACT_4X2, TALL_4X4))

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
                        TodaysScheduleContent(
                            context = context,
                            snapshot = currentSnapshot,
                            lastUpdatedMs = lastUpdatedMs
                        )
                    }
                }
            } else {
                UniDeckWidgetNeutralPlaceholder(context = context)
            }
        }
    }
}

@Composable
private fun TodaysScheduleContent(
    context: Context,
    snapshot: UniDeckWidgetSnapshot,
    lastUpdatedMs: Long
) {
    val today = LocalDate.ofEpochDay(snapshot.todayEpochDay)
    val dayNumber = today.dayOfMonth.toString()
    val weekdayName = today.dayOfWeek.getDisplayName(DateTextStyle.FULL, Locale.getDefault())
    val classes = snapshot.todayClasses

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(28.dp)
            .background(GlanceTheme.colors.primaryContainer)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .clickable(openAppDestinationAction(context, WidgetDestination.TODAY)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier.defaultWeight(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = dayNumber,
                    style = widgetBoldStyle(GlanceTheme.colors.primary, 20.sp),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.width(6.dp))
                Text(
                    text = "$weekdayName • ${snapshot.semesterName}",
                    style = widgetBoldStyle(GlanceTheme.colors.onPrimaryContainer, 13.sp),
                    maxLines = 1
                )
            }
            Spacer(modifier = GlanceModifier.width(6.dp))
            Box(
                modifier = GlanceModifier
                    .cornerRadius(12.dp)
                    .background(GlanceTheme.colors.surface)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                val countText = if (classes.isEmpty()) {
                    "Free"
                } else {
                    "${classes.size} ${if (classes.size == 1) "class" else "classes"}"
                }
                Text(
                    text = countText,
                    style = widgetBoldStyle(GlanceTheme.colors.onSurface, 11.sp),
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        if (classes.isEmpty()) {
            val emptyTitle = when {
                snapshot.isHoliday -> snapshot.holidayName?.ifBlank { "Holiday Today" } ?: "Holiday Today"
                snapshot.isExamDay -> "Exam Day"
                snapshot.isOutsideSemester -> "Outside Semester Dates"
                else -> "No Classes Scheduled Today"
            }
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(22.dp)
                    .background(GlanceTheme.colors.surface)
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
            val nextUpcoming = classes.firstOrNull { it.isUpcoming }
                ?: classes.firstOrNull { it.isLive }
            val markedCount = classes.count { it.attendanceStatus != null }
            val footerText = if (nextUpcoming != null) {
                val nextShort = nextUpcoming.shortName?.trim()?.takeIf { it.isNotEmpty() }
                    ?: nextUpcoming.code.ifBlank { SubjectNameFormatter.toShortName(nextUpcoming.name) }
                if (nextUpcoming.isLive) {
                    "Live now: $nextShort • ${nextUpcoming.minutesRemaining}m left"
                } else {
                    "Next class: $nextShort at ${nextUpcoming.startLabel}"
                }
            } else {
                "$markedCount/${classes.size} marked today"
            }

            LazyColumn(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight()
            ) {
                itemsIndexed(classes) { index, item ->
                    val rowUniqueKey = "${item.scheduleId}_${item.oneOffId ?: -1L}_${item.courseId}_${item.dateEpochDay}_${item.startMinutes}_${item.endMinutes}"
                    key(rowUniqueKey, item.attendanceStatus, lastUpdatedMs) {
                        Column(modifier = GlanceModifier.fillMaxWidth()) {
                            ScheduleRowPill(
                                context = context,
                                item = item,
                                rowUniqueKey = rowUniqueKey,
                                lastUpdatedMs = lastUpdatedMs
                            )
                            if (index < classes.lastIndex) {
                                Spacer(modifier = GlanceModifier.height(6.dp))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .cornerRadius(12.dp)
                    .background(GlanceTheme.colors.surface)
                    .clickable(openAppDestinationAction(context, WidgetDestination.TODAY))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = footerText,
                    style = widgetMediumStyle(GlanceTheme.colors.onSurfaceVariant, 11.sp),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ScheduleRowPill(
    context: Context,
    item: WidgetScheduleClass,
    rowUniqueKey: String,
    lastUpdatedMs: Long
) {
    val timePillBg = if (item.isLive) {
        GlanceTheme.colors.primary
    } else {
        GlanceTheme.colors.secondaryContainer
    }
    val timePillFg = if (item.isLive) {
        GlanceTheme.colors.onPrimary
    } else {
        GlanceTheme.colors.onSecondaryContainer
    }

    val shortLabel = item.shortName?.trim()?.takeIf { it.isNotEmpty() }
        ?: item.code.ifBlank { SubjectNameFormatter.toShortName(item.name) }
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .cornerRadius(22.dp)
            .background(GlanceTheme.colors.surface)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = GlanceModifier
                .defaultWeight()
                .clickable(openAppDestinationAction(context, WidgetDestination.TODAY)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = GlanceModifier
                    .cornerRadius(10.dp)
                    .background(timePillBg)
                    .padding(horizontal = 7.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = item.startLabel,
                    style = widgetBoldStyle(timePillFg, 11.sp),
                    maxLines = 1
                )
            }
            Spacer(modifier = GlanceModifier.width(7.dp))
            Text(
                text = shortLabel,
                style = widgetBoldStyle(GlanceTheme.colors.onSurface, 12.sp),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight()
            )
        }
        Spacer(modifier = GlanceModifier.width(6.dp))
        key(rowUniqueKey, item.attendanceStatus, lastUpdatedMs) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                QuickStatusChip(targetStatus = AttendanceStatus.CANCELLED, item = item)
                Spacer(modifier = GlanceModifier.width(4.dp))
                QuickStatusChip(targetStatus = AttendanceStatus.ABSENT, item = item)
                Spacer(modifier = GlanceModifier.width(4.dp))
                QuickStatusChip(targetStatus = AttendanceStatus.PRESENT, item = item)
            }
        }
    }
}

@Composable
private fun QuickStatusChip(
    targetStatus: String,
    item: WidgetScheduleClass
) {
    val (bg, fg) = bloomAttendancePillColors(
        buttonStatus = targetStatus,
        activeStatus = item.attendanceStatus
    )
    val label = bloomAttendancePillLabel(
        buttonStatus = targetStatus,
        activeStatus = item.attendanceStatus
    )
    Box(
        modifier = GlanceModifier
            .cornerRadius(14.dp)
            .background(bg)
            .clickable(
                actionRunCallback<LogClassAttendanceAction>(
                    actionParametersOf(
                        WidgetActionParams.COURSE_ID to item.courseId,
                        WidgetActionParams.DATE_EPOCH_DAY to item.dateEpochDay,
                        WidgetActionParams.COMPONENT_TYPE to item.componentType,
                        WidgetActionParams.STATUS to targetStatus,
                        WidgetActionParams.START_MINUTES to item.startMinutes,
                        WidgetActionParams.END_MINUTES to item.endMinutes
                    )
                )
            )
            .padding(horizontal = 9.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = widgetBoldStyle(fg, 11.sp),
            maxLines = 1
        )
    }
}

class TodaysScheduleWidgetReceiver : SafeGlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodaysScheduleWidget()
}
