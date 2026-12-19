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
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.itemsIndexed
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider as DayNightColorProvider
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
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.Text
import com.unideck.app.domain.PercentageFormatter
import com.unideck.app.widget.core.SafeGlanceAppWidgetReceiver
import com.unideck.app.widget.core.UniDeckGlanceTheme
import com.unideck.app.widget.core.UniDeckWidgetNeutralPlaceholder
import com.unideck.app.widget.core.UniDeckWidgetRepository
import com.unideck.app.widget.core.UniDeckWidgetSnapshot
import com.unideck.app.widget.core.WidgetCourseAttendance
import com.unideck.app.widget.core.WidgetDestination
import com.unideck.app.widget.core.WidgetStateKeys
import com.unideck.app.widget.core.openAppDestinationAction
import com.unideck.app.widget.core.openSubjectDetailAction
import com.unideck.app.widget.core.widgetBoldStyle
import com.unideck.app.widget.core.widgetMediumStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

class CourseBunkWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    companion object {
        private val COMPACT_4X2 = DpSize(250.dp, 110.dp)
        private val MEDIUM_4X3 = DpSize(250.dp, 180.dp)
        private val TALL_4X4 = DpSize(250.dp, 260.dp)
    }

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(COMPACT_4X2, MEDIUM_4X3, TALL_4X4)
    )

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
                        CourseBunkContent(context = context, snapshot = currentSnapshot)
                    }
                }
            } else {
                UniDeckWidgetNeutralPlaceholder(context = context)
            }
        }
    }
}

@Composable
private fun CourseBunkContent(
    context: Context,
    snapshot: UniDeckWidgetSnapshot
) {
    val widgetHeight = LocalSize.current.height
    val isCompact = widgetHeight < 160.dp
    val target = snapshot.attendanceTargetPercent

    val sortedCourses = snapshot.courseAttendances.sortedWith(
        compareBy<WidgetCourseAttendance>(
            { course ->
                when {
                    course.total > 0 && !course.isAboveTarget -> 0
                    course.total > 0 -> 1
                    else -> 2
                }
            },
            { course -> course.percentage - target },
            { course -> course.code.lowercase(Locale.getDefault()) }
        )
    )

    val loggedCourses = sortedCourses.filter { it.total > 0 }
    val atRiskCount = loggedCourses.count { !it.isAboveTarget }
    val safeCount = loggedCourses.size - atRiskCount

    val statusText = when {
        sortedCourses.isEmpty() -> "No courses"
        loggedCourses.isEmpty() -> "${sortedCourses.size} courses"
        atRiskCount > 0 -> "$atRiskCount at risk"
        else -> "$safeCount/${loggedCourses.size} safe"
    }

    val statusBgColor = when {
        atRiskCount > 0 -> DayNightColorProvider(
            day = Color(0xFFFEE2E2),
            night = Color(0xFF3B1818)
        )
        loggedCourses.isNotEmpty() -> DayNightColorProvider(
            day = Color(0xFFDCFCE7),
            night = Color(0xFF143322)
        )
        else -> GlanceTheme.colors.surface
    }
    val statusTextColor = when {
        atRiskCount > 0 -> DayNightColorProvider(
            day = Color(0xFFB91C1C),
            night = Color(0xFFFCA5A5)
        )
        loggedCourses.isNotEmpty() -> DayNightColorProvider(
            day = Color(0xFF15803D),
            night = Color(0xFF4ADE80)
        )
        else -> GlanceTheme.colors.onSurfaceVariant
    }

    val semesterPill = snapshot.semesterName.trim().takeIf { it.isNotBlank() && it != "UniDeck" }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(28.dp)
            .background(GlanceTheme.colors.primaryContainer)
            .padding(horizontal = 12.dp, vertical = if (isCompact) 10.dp else 12.dp)
    ) {
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .clickable(openAppDestinationAction(context, WidgetDestination.COURSES)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier.defaultWeight(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Bunk Board",
                    style = widgetBoldStyle(GlanceTheme.colors.onPrimaryContainer, 14.sp),
                    maxLines = 1
                )
                if (semesterPill != null) {
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    Box(
                        modifier = GlanceModifier
                            .cornerRadius(10.dp)
                            .background(GlanceTheme.colors.surface)
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = semesterPill,
                            style = widgetMediumStyle(GlanceTheme.colors.onSurfaceVariant, 10.sp),
                            maxLines = 1
                        )
                    }
                }
            }

            if (snapshot.hasEnteredScores && snapshot.estimatedSgpa != null) {
                Box(
                    modifier = GlanceModifier
                        .cornerRadius(10.dp)
                        .background(GlanceTheme.colors.surface)
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = String.format(Locale.US, "SGPA %.2f", snapshot.estimatedSgpa),
                        style = widgetBoldStyle(GlanceTheme.colors.primary, 10.sp),
                        maxLines = 1
                    )
                }
                Spacer(modifier = GlanceModifier.width(5.dp))
            }

            Box(
                modifier = GlanceModifier
                    .cornerRadius(10.dp)
                    .background(statusBgColor)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = statusText,
                    style = widgetBoldStyle(statusTextColor, 10.sp),
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(if (isCompact) 6.dp else 8.dp))

        if (sortedCourses.isEmpty()) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(18.dp)
                    .background(GlanceTheme.colors.surface)
                    .clickable(openAppDestinationAction(context, WidgetDestination.COURSES))
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Add courses to track safe bunks",
                    style = widgetMediumStyle(GlanceTheme.colors.onSurfaceVariant, 12.sp),
                    maxLines = 2
                )
            }
        } else {
            val rows = sortedCourses.chunked(2)
            val rowSpacing = if (isCompact) 5.dp else 6.dp
            LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                itemsIndexed(rows) { index, pair ->
                    Column(modifier = GlanceModifier.fillMaxWidth()) {
                        Row(
                            modifier = GlanceModifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CourseBunkTile(
                                context = context,
                                course = pair[0],
                                isCompact = isCompact,
                                modifier = GlanceModifier.defaultWeight()
                            )
                            Spacer(modifier = GlanceModifier.width(6.dp))
                            if (pair.size > 1) {
                                CourseBunkTile(
                                    context = context,
                                    course = pair[1],
                                    isCompact = isCompact,
                                    modifier = GlanceModifier.defaultWeight()
                                )
                            } else {
                                Spacer(modifier = GlanceModifier.defaultWeight())
                            }
                        }
                        if (index < rows.lastIndex) {
                            Spacer(modifier = GlanceModifier.height(rowSpacing))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CourseBunkTile(
    context: Context,
    course: WidgetCourseAttendance,
    isCompact: Boolean,
    modifier: GlanceModifier
) {
    val dotColor = when {
        course.total == 0 -> DayNightColorProvider(
            day = Color(0xFF94A3B8),
            night = Color(0xFF64748B)
        )
        !course.isAboveTarget -> DayNightColorProvider(
            day = Color(0xFFDC2626),
            night = Color(0xFFEF4444)
        )
        course.canSkipCount == 0 -> DayNightColorProvider(
            day = Color(0xFFD97706),
            night = Color(0xFFF59E0B)
        )
        else -> DayNightColorProvider(
            day = Color(0xFF16A34A),
            night = Color(0xFF22C55E)
        )
    }

    val tagText = when {
        course.total == 0 -> "No logs"
        course.mustAttendCount > 0 -> "Need ${course.mustAttendCount}"
        course.canSkipCount > 0 -> "+${course.canSkipCount} skip"
        else -> "0 left"
    }

    val tagColor = when {
        course.total == 0 -> GlanceTheme.colors.onSurfaceVariant
        course.mustAttendCount > 0 -> DayNightColorProvider(
            day = Color(0xFFB91C1C),
            night = Color(0xFFFCA5A5)
        )
        course.canSkipCount == 0 -> DayNightColorProvider(
            day = Color(0xFFB45309),
            night = Color(0xFFFCD34D)
        )
        else -> DayNightColorProvider(
            day = Color(0xFF15803D),
            night = Color(0xFF4ADE80)
        )
    }

    val pctText = if (course.total > 0) {
        PercentageFormatter.formatInt(course.present, course.total)
    } else {
        "--%"
    }

    Column(
        modifier = modifier
            .cornerRadius(16.dp)
            .background(GlanceTheme.colors.surface)
            .clickable(openSubjectDetailAction(context, course.courseId))
            .padding(horizontal = 9.dp, vertical = if (isCompact) 5.dp else 7.dp)
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = course.code,
                style = widgetBoldStyle(GlanceTheme.colors.onSurface, 12.sp),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight()
            )
            Spacer(modifier = GlanceModifier.width(4.dp))
            Box(
                modifier = GlanceModifier
                    .size(7.dp)
                    .cornerRadius(4.dp)
                    .background(dotColor)
            ) {}
        }

        Spacer(modifier = GlanceModifier.height(1.dp))

        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = pctText,
                style = widgetBoldStyle(GlanceTheme.colors.onSurface, 11.sp),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.width(5.dp))
            Text(
                text = tagText,
                style = widgetMediumStyle(tagColor, 10.sp),
                maxLines = 1
            )
        }
    }
}

class CourseBunkWidgetReceiver : SafeGlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CourseBunkWidget()
}
