package com.unideck.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.displayShortName
import com.unideck.app.data.prefs.AcademicTaskItem
import com.unideck.app.data.prefs.PlannerItemType
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.ui.theme.LocalUniDeckColors
import com.unideck.app.ui.theme.TABULAR_NUMS
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Compact Today card displaying upcoming planner items due in the next 7 days,
 * with countdown chips, done toggles, and quick actions to open the full list or add an item.
 */
@Composable
fun UpcomingPlannerTodayCard(
    tasks: List<AcademicTaskItem>,
    today: LocalDate,
    onToggleDone: (AcademicTaskItem) -> Unit,
    onOpenList: () -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalUniDeckColors.current
    val todayEpoch = today.toEpochDay()
    val upcoming = remember(tasks, todayEpoch) {
        tasks.filter { !it.completed && it.dueEpochDay != null && it.dueEpochDay in todayEpoch..(todayEpoch + 7L) }
            .sortedWith(compareBy<AcademicTaskItem> { it.dueEpochDay ?: Long.MAX_VALUE }.thenBy { it.dueTimeMinutes ?: Int.MAX_VALUE })
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ext.cardSurface,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Planner • Next 7 days",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = cs.onSurface
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onOpenList) {
                        Text(if (tasks.isEmpty()) "Manage" else "View all (${tasks.size})", maxLines = 1)
                    }
                    IconButton(onClick = onAddClick, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Add planner item",
                            tint = cs.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            if (upcoming.isEmpty()) {
                Text(
                    text = "Nothing due in the next 7 days.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            } else {
                upcoming.take(4).forEach { item ->
                    val countdown = item.countdownLabel(todayEpoch)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onToggleDone(item) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = item.completed,
                            onCheckedChange = { onToggleDone(item) },
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append(PlannerItemType.displayLabel(item.itemType))
                                    if (item.courseCode.isNotBlank()) append(" • ${item.courseCode}")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (countdown != null) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (countdown == "Today" || countdown.contains("overdue")) {
                                    ext.absentFill
                                } else {
                                    cs.secondaryContainer
                                }
                            ) {
                                Text(
                                    text = countdown,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFeatureSettings = TABULAR_NUMS
                                    ),
                                    color = if (countdown == "Today" || countdown.contains("overdue")) {
                                        ext.danger
                                    } else {
                                        cs.onSecondaryContainer
                                    },
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full filterable Planner list & inline editor dialog.
 */
@Composable
fun PlannerListDialog(
    semesterId: Long,
    courses: List<CourseEntity>,
    tasks: List<AcademicTaskItem>,
    use24Hour: Boolean,
    initialEditorOpen: Boolean = false,
    initialEditorType: String = PlannerItemType.ASSIGNMENT,
    onDismiss: () -> Unit,
    onUpdateTasks: (List<AcademicTaskItem>) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val todayEpoch = remember { LocalDate.now().toEpochDay() }
    val dateFmt = remember { DateTimeFormatter.ofPattern("MMM d, yyyy") }
    var filterKey by remember { mutableStateOf("ALL") } // ALL, EXAM, ASSIGNMENT, LAB_RECORD, CUSTOM, DONE
    var showEditor by remember { mutableStateOf(initialEditorOpen) }

    var draftTitle by remember { mutableStateOf("") }
    var draftType by remember { mutableStateOf(initialEditorType) }
    var draftCourseCode by remember { mutableStateOf(courses.firstOrNull()?.code.orEmpty()) }
    var draftDueEpoch by remember { mutableStateOf<Long?>(todayEpoch + 1L) }
    var draftDueTime by remember { mutableStateOf<Int?>(null) }
    var draftRem1d by remember { mutableStateOf(true) }
    var draftRemMorning by remember { mutableStateOf(true) }
    var pickingDate by remember { mutableStateOf(false) }
    var pickingTime by remember { mutableStateOf(false) }

    if (pickingDate) {
        UniDeckDatePickerDialog(
            initialEpochDay = draftDueEpoch ?: todayEpoch,
            onDismiss = { pickingDate = false },
            onDateSelected = {
                draftDueEpoch = it
                pickingDate = false
            }
        )
    }
    if (pickingTime) {
        UniDeckTimePickerDialog(
            title = "Select time",
            initialMinutes = draftDueTime ?: (10 * 60),
            is24Hour = use24Hour,
            onDismiss = { pickingTime = false },
            onConfirm = { mins ->
                draftDueTime = mins
                pickingTime = false
            }
        )
    }

    val filtered = remember(tasks, filterKey) {
        when (filterKey) {
            "ALL" -> tasks.sortedWith(compareBy<AcademicTaskItem> { it.completed }.thenBy { it.dueEpochDay ?: Long.MAX_VALUE })
            "DONE" -> tasks.filter { it.completed }
            else -> tasks.filter { it.itemType.equals(filterKey, ignoreCase = true) }
                .sortedWith(compareBy<AcademicTaskItem> { it.completed }.thenBy { it.dueEpochDay ?: Long.MAX_VALUE })
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (showEditor) "New Planner Item" else "Planner",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold)
                )
                if (!showEditor) {
                    TextButton(onClick = {
                        draftTitle = ""
                        draftType = initialEditorType
                        draftDueEpoch = todayEpoch + 1L
                        draftDueTime = null
                        draftRem1d = true
                        draftRemMorning = true
                        showEditor = true
                    }) {
                        Text("+ Add")
                    }
                }
            }
        },
        text = {
            if (showEditor) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draftTitle,
                        onValueChange = { draftTitle = it },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(PlannerItemType.all) { t ->
                            FilterChip(
                                selected = draftType == t,
                                onClick = { draftType = t },
                                label = { Text(PlannerItemType.displayLabel(t), maxLines = 1) }
                            )
                        }
                    }
                    if (courses.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(courses) { c ->
                                FilterChip(
                                    selected = draftCourseCode == c.code,
                                    onClick = { draftCourseCode = c.code },
                                    label = { Text(c.displayShortName(), maxLines = 1) }
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { pickingDate = true }, modifier = Modifier.weight(1f)) {
                            Text(draftDueEpoch?.let { LocalDate.ofEpochDay(it).format(dateFmt) } ?: "Set date", maxLines = 1)
                        }
                        OutlinedButton(onClick = { pickingTime = true }, modifier = Modifier.weight(1f)) {
                            Text(draftDueTime?.let { AcademicCalculator.formatMinutes(it, use24Hour) } ?: "Time (opt)", maxLines = 1)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Remind 1 day before", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = draftRem1d, onCheckedChange = { draftRem1d = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Remind morning-of", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = draftRemMorning, onCheckedChange = { draftRemMorning = it })
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(
                            listOf(
                                "ALL" to "All",
                                PlannerItemType.EXAM to "Exam",
                                PlannerItemType.ASSIGNMENT to "Assignment",
                                PlannerItemType.LAB_RECORD to "Lab",
                                PlannerItemType.CUSTOM to "Custom",
                                "DONE" to "Done"
                            )
                        ) { (key, label) ->
                            FilterChip(
                                selected = filterKey == key,
                                onClick = { filterKey = key },
                                label = { Text(label, maxLines = 1) }
                            )
                        }
                    }
                    if (filtered.isEmpty()) {
                        Text(
                            text = "No planner items match this filter.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(filtered, key = { it.id }) { item ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = cs.surfaceContainerHigh,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = item.completed,
                                            onCheckedChange = { checked ->
                                                onUpdateTasks(tasks.map { if (it.id == item.id) it.copy(completed = checked) else it })
                                            }
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.title,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    textDecoration = if (item.completed) TextDecoration.LineThrough else null
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = buildString {
                                                    append(PlannerItemType.displayLabel(item.itemType))
                                                    if (item.courseCode.isNotBlank()) append(" • ${item.courseCode}")
                                                    item.countdownLabel(todayEpoch)?.let { append(" • $it") }
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = cs.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(
                                            onClick = { onUpdateTasks(tasks.filterNot { it.id == item.id }) },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                Icons.Filled.DeleteOutline,
                                                contentDescription = "Delete planner item",
                                                tint = cs.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (showEditor) {
                Button(
                    onClick = {
                        val trimmed = draftTitle.trim()
                        if (trimmed.isNotEmpty()) {
                            val newItem = AcademicTaskItem(
                                id = System.currentTimeMillis(),
                                semesterId = semesterId,
                                title = trimmed,
                                completed = false,
                                dueEpochDay = draftDueEpoch,
                                itemType = draftType,
                                courseCode = draftCourseCode,
                                dueTimeMinutes = draftDueTime,
                                reminderOneDayBefore = draftRem1d,
                                reminderMorningOf = draftRemMorning
                            )
                            onUpdateTasks(tasks + newItem)
                            showEditor = false
                        }
                    },
                    enabled = draftTitle.isNotBlank()
                ) {
                    Text("Save")
                }
            } else {
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        },
        dismissButton = {
            if (showEditor) {
                TextButton(onClick = { showEditor = false }) { Text("Back") }
            }
        }
    )
}
