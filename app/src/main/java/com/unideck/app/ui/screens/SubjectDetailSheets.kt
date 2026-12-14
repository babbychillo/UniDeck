package com.unideck.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.unideck.app.data.local.ComponentType
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.ui.RemainingClassOccurrence
import com.unideck.app.ui.RemainingClassStatus
import com.unideck.app.ui.SubjectRemainingProjection
import com.unideck.app.ui.components.excludeFromDragBack
import com.unideck.app.ui.theme.LocalUniDeckColors
import com.unideck.app.ui.theme.TABULAR_NUMS
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RemainingClassesModalBottomSheet(
    projection: SubjectRemainingProjection,
    today: LocalDate,
    use24HourFormat: Boolean,
    dateFormatter: DateTimeFormatter,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedFilter by remember { mutableStateOf(RemainingClassesFilter.ALL) }

    val occurrences = projection.occurrences
    val scheduledCount = remember(occurrences) {
        occurrences.count { it.status == RemainingClassStatus.SCHEDULED }
    }
    val excludedCount = remember(occurrences) {
        occurrences.count { it.status != RemainingClassStatus.SCHEDULED }
    }
    val filteredOccurrences = remember(occurrences, selectedFilter) {
        when (selectedFilter) {
            RemainingClassesFilter.ALL -> occurrences
            RemainingClassesFilter.SCHEDULED -> occurrences.filter { it.status == RemainingClassStatus.SCHEDULED }
            RemainingClassesFilter.EXCLUDED -> occurrences.filter { it.status != RemainingClassStatus.SCHEDULED }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow,
        tonalElevation = 0.dp,
        contentWindowInsets = { WindowInsets.statusBars },
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Remaining Classes",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = cs.onSurface
                )
                val summaryText = buildString {
                    append("${projection.remainingClasses} active")
                    if (excludedCount > 0) {
                        append(" • $excludedCount excluded by holidays/exams")
                    } else if (!projection.hasSemesterEndDate) {
                        append(" • Set semester end date")
                    }
                }
                Text(
                    text = summaryText,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = TABULAR_NUMS),
                    color = cs.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.excludeFromDragBack("subject_detail_remaining_filters")
            ) {
                item(key = "filter_all") {
                    FilterChip(
                        selected = selectedFilter == RemainingClassesFilter.ALL,
                        onClick = { selectedFilter = RemainingClassesFilter.ALL },
                        label = { Text("All (${occurrences.size})", maxLines = 1, softWrap = false) }
                    )
                }
                item(key = "filter_scheduled") {
                    FilterChip(
                        selected = selectedFilter == RemainingClassesFilter.SCHEDULED,
                        onClick = { selectedFilter = RemainingClassesFilter.SCHEDULED },
                        label = { Text("Scheduled ($scheduledCount)", maxLines = 1, softWrap = false) }
                    )
                }
                item(key = "filter_excluded") {
                    FilterChip(
                        selected = selectedFilter == RemainingClassesFilter.EXCLUDED,
                        onClick = { selectedFilter = RemainingClassesFilter.EXCLUDED },
                        label = { Text("Holidays & Cancelled ($excludedCount)", maxLines = 1, softWrap = false) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (filteredOccurrences.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when {
                            !projection.hasSemesterEndDate -> "Set a semester end date to view remaining classes."
                            projection.isSemesterEndedOrCompleted -> "This semester has already ended."
                            selectedFilter == RemainingClassesFilter.EXCLUDED -> "No holiday, exam, or cancelled classes ahead."
                            else -> "No remaining classes scheduled for this subject."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(
                        items = filteredOccurrences,
                        key = { idx, occ -> "${occ.epochDay}_${occ.startTime}_${occ.componentType}_${occ.status}_$idx" }
                    ) { idx, occ ->
                        RemainingOccurrenceRow(
                            occurrence = occ,
                            today = today,
                            use24HourFormat = use24HourFormat,
                            dateFormatter = dateFormatter,
                            index = idx,
                            count = filteredOccurrences.size
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RemainingOccurrenceRow(
    occurrence: RemainingClassOccurrence,
    today: LocalDate,
    use24HourFormat: Boolean,
    dateFormatter: DateTimeFormatter,
    index: Int,
    count: Int
) {
    val cs = MaterialTheme.colorScheme
    val date = remember(occurrence.epochDay) { LocalDate.ofEpochDay(occurrence.epochDay) }
    val daysUntil = ChronoUnit.DAYS.between(today, date).toInt().coerceAtLeast(0)
    val isScheduled = occurrence.status == RemainingClassStatus.SCHEDULED

    val (compBg, compFg) = when (occurrence.componentType.uppercase()) {
        ComponentType.LAB -> cs.tertiaryContainer to cs.onTertiaryContainer
        ComponentType.TUTORIAL -> cs.secondaryContainer to cs.onSecondaryContainer
        else -> cs.primaryContainer.copy(alpha = 0.75f) to cs.onPrimaryContainer
    }

    val (statusLabel, statusBg, statusFg) = when (occurrence.status) {
        RemainingClassStatus.SCHEDULED -> {
            val rel = when (daysUntil) {
                0 -> "Today"
                1 -> "Tomorrow"
                else -> "In ${daysUntil}d"
            }
            val colors = when (daysUntil) {
                0 -> cs.primaryContainer to cs.onPrimaryContainer
                1 -> cs.secondaryContainer to cs.onSecondaryContainer
                else -> cs.surfaceContainerHigh to cs.onSurfaceVariant
            }
            Triple(rel, colors.first, colors.second)
        }
        RemainingClassStatus.HOLIDAY -> {
            val label = occurrence.holidayLabel?.takeIf { it.isNotBlank() }?.let { "Holiday: $it" } ?: "Holiday"
            Triple(label, cs.tertiaryContainer.copy(alpha = 0.72f), cs.onTertiaryContainer)
        }
        RemainingClassStatus.EXAM_BREAK -> {
            Triple("Exam Break", cs.secondaryContainer.copy(alpha = 0.75f), cs.onSecondaryContainer)
        }
        RemainingClassStatus.CANCELLED -> {
            Triple("Cancelled", cs.errorContainer.copy(alpha = 0.75f), cs.onErrorContainer)
        }
    }

    val ext = LocalUniDeckColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isScheduled) ext.cardSurface else cs.surfaceContainer.copy(alpha = 0.72f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = cs.surfaceContainerHigh
                    ) {
                        Text(
                            text = date.format(dateFormatter),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = TABULAR_NUMS,
                                textDecoration = if (isScheduled) TextDecoration.None else TextDecoration.LineThrough
                            ),
                            color = if (isScheduled) cs.onSurface else cs.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = statusBg
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = TABULAR_NUMS
                            ),
                            color = statusFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isScheduled) compBg else compBg.copy(alpha = 0.55f)
                ) {
                    Text(
                        text = occurrence.componentType,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (isScheduled) compFg else compFg.copy(alpha = 0.75f),
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = null,
                        tint = if (isScheduled) cs.primary else cs.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${AcademicCalculator.formatMinutes(occurrence.startTime, use24HourFormat)} – ${AcademicCalculator.formatMinutes(occurrence.endTime, use24HourFormat)}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = TABULAR_NUMS,
                            textDecoration = if (isScheduled) TextDecoration.None else TextDecoration.LineThrough
                        ),
                        color = if (isScheduled) cs.onSurface else cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (occurrence.room.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = occurrence.room,
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}
