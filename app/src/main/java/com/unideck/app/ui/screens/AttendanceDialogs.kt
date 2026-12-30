package com.unideck.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.ClassScheduleEntity
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.ExamDateEntity
import com.unideck.app.data.local.OneOffClassEntity
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.domain.PercentageFormatter
import com.unideck.app.ui.components.AnimalCompanionView
import com.unideck.app.ui.theme.TABULAR_NUMS
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun LeavePlannerDialog(
    courses: List<CourseEntity>,
    schedules: List<ClassScheduleEntity>,
    allLogs: List<AttendanceLogEntity>,
    thresholdPercent: Int,
    semesterStartEpochDay: Long?,
    semesterEndEpochDay: Long?,
    holidayEpochDays: Set<Long>,
    examDates: List<ExamDateEntity>,
    weekendDaySwaps: Map<Long, String> = emptyMap(),
    oneOffClasses: List<OneOffClassEntity> = emptyList(),
    initialStartDate: LocalDate = LocalDate.now().plusDays(1),
    initialLeaveDays: Int = 3,
    onDismiss: () -> Unit
) {
    var leaveDays by remember(initialStartDate, initialLeaveDays) { mutableIntStateOf(initialLeaveDays) }
    val startDate = initialStartDate
    val endDate = remember(startDate, leaveDays) { startDate.plusDays((leaveDays - 1).toLong().coerceAtLeast(0L)) }
    val impacts = remember(
        courses,
        schedules,
        allLogs,
        startDate,
        endDate,
        thresholdPercent,
        semesterStartEpochDay,
        semesterEndEpochDay,
        holidayEpochDays,
        examDates,
        weekendDaySwaps,
        oneOffClasses
    ) {
        AcademicCalculator.simulateMultiDayLeave(
            courses = courses,
            schedules = schedules,
            logs = allLogs,
            startDate = startDate,
            endDate = endDate,
            thresholdPercent = thresholdPercent,
            semesterStartEpochDay = semesterStartEpochDay,
            semesterEndEpochDay = semesterEndEpochDay,
            holidayEpochDays = holidayEpochDays,
            examDates = examDates,
            weekendDaySwaps = weekendDaySwaps,
            oneOffClasses = oneOffClasses
        )
    }
    val dateFmt = remember { DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Multi-Day Leave Simulator",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "If you take off $leaveDays ${if (leaveDays == 1) "day" else "days"} (${startDate.format(dateFmt)} – ${endDate.format(dateFmt)}):",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(1, 2, 3, 5, 7).forEach { days ->
                        FilterChip(
                            selected = leaveDays == days,
                            onClick = { leaveDays = days },
                            label = {
                                Text(
                                    text = "${days}d",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = TABULAR_NUMS
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        )
                    }
                }
                if (impacts.isEmpty()) {
                    Text(
                        text = "No scheduled classes fall in this range.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        impacts.forEach { impact ->
                            val bg = if (impact.dropsBelowTarget) {
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = bg,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = "${impact.course.code} (-${impact.missedClasses})",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (impact.dropsBelowTarget) {
                                            Text(
                                                text = "Attend ${impact.classesNeededAfter} after to recover",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${PercentageFormatter.formatInt(impact.beforePct)} → ${PercentageFormatter.formatInt(impact.afterPct)}",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFeatureSettings = TABULAR_NUMS
                                        ),
                                        color = if (impact.dropsBelowTarget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
        }
    )
}

@Composable
internal fun MascotNotificationNudgeCard(
    species: String,
    message: String,
    onEnable: () -> Unit,
    onLater: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cs.secondaryContainer.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("mascot_notification_nudge_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnimalCompanionView(
                species = species,
                interactive = false,
                showBackdrop = true,
                modifier = Modifier.size(54.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.onSecondaryContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onEnable,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(32.dp)
                            .testTag("mascot_nudge_enable")
                    ) {
                        Text(
                            text = "Enable",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    TextButton(
                        onClick = onLater,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(32.dp)
                            .testTag("mascot_nudge_later")
                    ) {
                        Text(
                            text = "Later",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSecondaryContainer.copy(alpha = 0.8f),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}
