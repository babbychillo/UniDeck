package com.unideck.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider as DayNightColorProvider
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
import com.unideck.app.widget.core.UniDeckGlanceTheme
import com.unideck.app.widget.core.UniDeckWidgetRepository
import com.unideck.app.widget.core.UniDeckWidgetSnapshot
import com.unideck.app.widget.core.WidgetCalendarDay
import com.unideck.app.widget.core.WidgetDestination
import com.unideck.app.widget.core.openAppDestinationAction
import com.unideck.app.widget.core.widgetBoldStyle
import com.unideck.app.widget.core.widgetMediumStyle
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class TwoWeekCalendarWidget : GlanceAppWidget() {

    companion object {
        private val CALENDAR_4X2 = DpSize(250.dp, 120.dp)
    }

    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(CALENDAR_4X2))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = UniDeckWidgetRepository.loadSnapshot(context)
        provideContent {
            UniDeckGlanceTheme(context = context, preferences = snapshot.preferences) {
                TwoWeekCalendarContent(context = context, snapshot = snapshot)
            }
        }
    }
}

@Composable
private fun TwoWeekCalendarContent(
    context: Context,
    snapshot: UniDeckWidgetSnapshot
) {
    val today = LocalDate.ofEpochDay(snapshot.todayEpochDay)
    val monthTitle = today.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
    val days = snapshot.twoWeekDays
    val week1 = days.take(7)
    val week2 = days.drop(7).take(7)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(28.dp)
            .background(GlanceTheme.colors.primaryContainer)
            .clickable(openAppDestinationAction(context, WidgetDestination.TODAY))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = monthTitle,
                style = widgetBoldStyle(GlanceTheme.colors.onPrimaryContainer, 13.sp),
                modifier = GlanceModifier.defaultWeight(),
                maxLines = 1
            )
            Box(
                modifier = GlanceModifier
                    .cornerRadius(10.dp)
                    .background(GlanceTheme.colors.surface)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = snapshot.semesterName,
                    style = widgetBoldStyle(GlanceTheme.colors.onSurface, 10.sp),
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(6.dp))

        // Day-of-week header
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            week1.forEach { day ->
                Box(
                    modifier = GlanceModifier.defaultWeight(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = day.dayOfWeekShort,
                        style = widgetMediumStyle(
                            if (day.isToday) GlanceTheme.colors.primary else GlanceTheme.colors.onPrimaryContainer,
                            10.sp
                        ),
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = GlanceModifier.height(4.dp))

        CalendarWeekRow(days = week1)
        Spacer(modifier = GlanceModifier.height(4.dp))
        CalendarWeekRow(days = week2)
    }
}

@Composable
private fun CalendarWeekRow(days: List<WidgetCalendarDay>) {
    val examDotColor = DayNightColorProvider(day = Color(0xFFDC2626), night = Color(0xFFF87171))
    val holidayDotColor = DayNightColorProvider(day = Color(0xFFD97706), night = Color(0xFFFBBF24))
    val loggedDotColor = DayNightColorProvider(day = Color(0xFF16A34A), night = Color(0xFF4ADE80))

    Row(modifier = GlanceModifier.fillMaxWidth()) {
        days.forEachIndexed { idx, day ->
            if (idx > 0) {
                Spacer(modifier = GlanceModifier.width(3.dp))
            }
            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .cornerRadius(12.dp)
                    .background(
                        when {
                            day.isToday -> GlanceTheme.colors.primary
                            day.isHoliday -> GlanceTheme.colors.tertiaryContainer
                            else -> GlanceTheme.colors.surface
                        }
                    )
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = day.dayOfMonth.toString(),
                    style = widgetBoldStyle(
                        when {
                            day.isToday -> GlanceTheme.colors.onPrimary
                            day.isHoliday -> GlanceTheme.colors.onTertiaryContainer
                            day.isOutsideSemester -> GlanceTheme.colors.outline
                            else -> GlanceTheme.colors.onSurface
                        },
                        12.sp
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                Row(
                    modifier = GlanceModifier.height(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (day.hasExam) {
                        Box(
                            modifier = GlanceModifier
                                .size(4.dp)
                                .cornerRadius(2.dp)
                                .background(
                                    if (day.isToday) GlanceTheme.colors.onPrimary else examDotColor
                                )
                        ) {}
                    }
                    if (day.isHoliday) {
                        if (day.hasExam) Spacer(modifier = GlanceModifier.width(2.dp))
                        Box(
                            modifier = GlanceModifier
                                .size(4.dp)
                                .cornerRadius(2.dp)
                                .background(
                                    if (day.isToday) GlanceTheme.colors.onPrimary else holidayDotColor
                                )
                        ) {}
                    }
                    if (day.hasLoggedClass) {
                        if (day.hasExam || day.isHoliday) Spacer(modifier = GlanceModifier.width(2.dp))
                        Box(
                            modifier = GlanceModifier
                                .size(4.dp)
                                .cornerRadius(2.dp)
                                .background(
                                    if (day.isToday) GlanceTheme.colors.onPrimary else loggedDotColor
                                )
                        ) {}
                    }
                }
            }
        }
    }
}

class TwoWeekCalendarWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TwoWeekCalendarWidget()
}
