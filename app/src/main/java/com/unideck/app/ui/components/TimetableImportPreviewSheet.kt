package com.unideck.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unideck.app.data.local.ComponentType
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.domain.SubjectNameFormatter
import com.unideck.app.domain.timetableimport.ImportedCourseDraft
import com.unideck.app.domain.timetableimport.ImportedSlotDraft
import com.unideck.app.domain.timetableimport.TimetableImportResult
import com.unideck.app.ui.theme.TABULAR_NUMS

private val AMBER_BADGE_BG = Color(0xFFF59E0B).copy(alpha = 0.16f)
private val AMBER_BADGE_FG = Color(0xFFD97706)

private val DAY_LABELS = mapOf(
    1 to "Monday",
    2 to "Tuesday",
    3 to "Wednesday",
    4 to "Thursday",
    5 to "Friday",
    6 to "Saturday",
    7 to "Sunday"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimetableImportPreviewSheet(
    result: TimetableImportResult,
    currentSemesterName: String,
    use24Hour: Boolean,
    isImporting: Boolean,
    onDismiss: () -> Unit,
    onImportIntoCurrentSemester: (List<ImportedCourseDraft>, List<ImportedSlotDraft>) -> Unit,
    onCreateNewSemesterAndImport: (String, List<ImportedCourseDraft>, List<ImportedSlotDraft>) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var courses by remember(result) { mutableStateOf(result.courses) }
    var slots by remember(result) { mutableStateOf(result.slots) }
    var selectedTab by remember { mutableIntStateOf(0) }

    var editingCourse by remember { mutableStateOf<ImportedCourseDraft?>(null) }
    var editingSlot by remember { mutableStateOf<ImportedSlotDraft?>(null) }
    var showNewSemesterDialog by remember { mutableStateOf(false) }

    val includedCourseIds = remember(courses) {
        courses.filter { it.included }.mapTo(HashSet()) { it.id }
    }
    val activeSlots = remember(slots, includedCourseIds) {
        slots.filter { it.courseDraftId in includedCourseIds }
    }
    val reviewCount = remember(courses, activeSlots) {
        courses.count { it.included && it.needsReview } + activeSlots.count { it.needsReview }
    }

    if (editingCourse != null) {
        CourseDraftEditorDialog(
            initial = editingCourse!!,
            onDismiss = { editingCourse = null },
            onSave = { updated ->
                courses = courses.map { if (it.id == updated.id) updated else it }
                slots = slots.map { slot ->
                    if (slot.courseDraftId == updated.id) {
                        slot.copy(courseCode = updated.code, courseName = updated.name)
                    } else {
                        slot
                    }
                }
                editingCourse = null
            }
        )
    }

    if (editingSlot != null) {
        SlotDraftEditorDialog(
            initial = editingSlot!!,
            courses = courses,
            use24Hour = use24Hour,
            onDismiss = { editingSlot = null },
            onSave = { updated ->
                slots = slots.map { if (it.id == updated.id) updated else it }
                editingSlot = null
            }
        )
    }

    if (showNewSemesterDialog) {
        var semName by remember(result) {
            mutableStateOf(result.suggestedSemesterName?.takeIf { it.isNotBlank() } ?: "Imported Semester")
        }
        AlertDialog(
            onDismissRequest = { showNewSemesterDialog = false },
            title = { Text("Create New Semester", style = MaterialTheme.typography.titleLarge) },
            text = {
                OutlinedTextField(
                    value = semName,
                    onValueChange = { semName = it },
                    label = { Text("Semester Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocusWithMargin(32.dp)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.confirm()
                        showNewSemesterDialog = false
                        onCreateNewSemesterAndImport(
                            semName.trim().ifEmpty { "Imported Semester" },
                            courses.filter { it.included },
                            activeSlots
                        )
                    }
                ) {
                    Text("Create & Import")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewSemesterDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surface,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .navigationBarsPadding()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Timetable Import Preview",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = cs.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${result.sourceType.label} · ${includedCourseIds.size} courses · ${activeSlots.size} slots",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = TABULAR_NUMS),
                        color = cs.onSurfaceVariant
                    )
                }
                if (reviewCount > 0) {
                    AmberCheckBadge(label = "$reviewCount Check")
                    Spacer(modifier = Modifier.width(6.dp))
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close preview")
                }
            }

            // Segmented Tabs
            ExpressiveSegmentedPillGroup(
                items = listOf(
                    "Detected Courses (${courses.size})",
                    "Weekly Slots (${activeSlots.size})"
                ),
                selectedIndex = selectedTab,
                onSelect = {
                    haptics.tick()
                    selectedTab = it
                },
                testTags = listOf("import_preview_tab_courses", "import_preview_tab_slots"),
                showCheckmarkOnSelected = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )

            // Body
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (result.warnings.isNotEmpty()) {
                    item(key = "warnings_banner") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = AMBER_BADGE_BG,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.WarningAmber,
                                    contentDescription = null,
                                    tint = AMBER_BADGE_FG,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = result.warnings.joinToString(" "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurface
                                )
                            }
                        }
                    }
                }

                if (selectedTab == 0) {
                    if (courses.isEmpty()) {
                        item(key = "empty_courses") {
                            EmptyImportCard("No courses were detected in the pasted JSON.")
                        }
                    } else {
                        items(items = courses, key = { it.id }) { course ->
                            CourseDraftCard(
                                course = course,
                                onToggleIncluded = { checked ->
                                    haptics.tick()
                                    courses = courses.map {
                                        if (it.id == course.id) it.copy(included = checked) else it
                                    }
                                },
                                onEdit = {
                                    haptics.tick()
                                    editingCourse = course
                                }
                            )
                        }
                    }
                } else {
                    if (activeSlots.isEmpty()) {
                        item(key = "empty_slots") {
                            EmptyImportCard("No weekly slots detected for the selected courses.")
                        }
                    } else {
                        val grouped = activeSlots
                            .sortedWith(compareBy<ImportedSlotDraft> { it.dayOfWeek }.thenBy { it.startTime })
                            .groupBy { it.dayOfWeek }

                        grouped.forEach { (dayInt, daySlots) ->
                            item(key = "day_header_$dayInt") {
                                Text(
                                    text = DAY_LABELS[dayInt] ?: "Day $dayInt",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = cs.primary,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp, start = 4.dp)
                                )
                            }
                            items(items = daySlots, key = { it.id }) { slot ->
                                SlotDraftCard(
                                    slot = slot,
                                    use24Hour = use24Hour,
                                    onEdit = {
                                        haptics.tick()
                                        editingSlot = slot
                                    },
                                    onDelete = {
                                        haptics.tick()
                                        slots = slots.filterNot { it.id == slot.id }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))

            // Bottom Actions
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        haptics.confirm()
                        onImportIntoCurrentSemester(
                            courses.filter { it.included },
                            activeSlots
                        )
                    },
                    enabled = !isImporting && includedCourseIds.isNotEmpty(),
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("import_into_current_semester_btn")
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isImporting) "Importing…" else "Import into $currentSemesterName",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                FilledTonalButton(
                    onClick = {
                        haptics.tick()
                        showNewSemesterDialog = true
                    },
                    enabled = !isImporting && includedCourseIds.isNotEmpty(),
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("import_create_new_semester_btn")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Create New Semester",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
private fun AmberCheckBadge(label: String = "Check") {
    Surface(
        shape = RoundedCornerShape(50),
        color = AMBER_BADGE_BG,
        border = BorderStroke(1.dp, AMBER_BADGE_FG.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.WarningAmber,
                contentDescription = null,
                tint = AMBER_BADGE_FG,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = AMBER_BADGE_FG
            )
        }
    }
}

@Composable
private fun CourseDraftCard(
    course: ImportedCourseDraft,
    onToggleIncluded: (Boolean) -> Unit,
    onEdit: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (course.included) cs.surfaceContainerLow else cs.surfaceContainerLowest,
        border = BorderStroke(
            width = 1.dp,
            color = if (course.needsReview && course.included) {
                AMBER_BADGE_FG.copy(alpha = 0.45f)
            } else {
                cs.outlineVariant.copy(alpha = 0.4f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onEdit)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = cs.primaryContainer
                    ) {
                        Text(
                            text = course.code,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = TABULAR_NUMS
                            ),
                            color = cs.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    if (course.shortName.isNotBlank() && !course.shortName.equals(course.code, ignoreCase = true)) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = cs.tertiaryContainer
                        ) {
                            Text(
                                text = course.shortName,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = cs.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Text(
                        text = "${course.credits} Cr",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = TABULAR_NUMS),
                        color = cs.onSurfaceVariant
                    )
                    if (course.isLab) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = cs.secondaryContainer
                        ) {
                            Text(
                                text = "LAB",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                    if (course.needsReview) {
                        AmberCheckBadge()
                    }
                }
                Text(
                    text = course.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (course.included) cs.onSurface else cs.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val courseInstructor = course.instructor.ifBlank { course.professorName }
                if (courseInstructor.isNotBlank()) {
                    Text(
                        text = courseInstructor,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (course.needsReview && course.reviewReasons.isNotEmpty()) {
                    Text(
                        text = course.reviewReasons.joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = AMBER_BADGE_FG
                    )
                }
            }

            IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = "Edit course",
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            Switch(
                checked = course.included,
                onCheckedChange = onToggleIncluded
            )
        }
    }
}

@Composable
private fun SlotDraftCard(
    slot: ImportedSlotDraft,
    use24Hour: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val timeLabel = remember(slot.startTime, slot.endTime, use24Hour) {
        "${AcademicCalculator.formatMinutes(slot.startTime, use24Hour)} – ${AcademicCalculator.formatMinutes(slot.endTime, use24Hour)}"
    }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (slot.needsReview) AMBER_BADGE_FG.copy(alpha = 0.45f) else cs.outlineVariant.copy(alpha = 0.35f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onEdit)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = cs.primary
                    )
                    if (slot.roomNumber.isNotBlank()) {
                        Text(
                            text = "· ${slot.roomNumber}",
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.onSurfaceVariant
                        )
                    }
                    if (slot.needsReview) {
                        AmberCheckBadge()
                    }
                }
                Text(
                    text = "${slot.courseCode} - ${slot.courseName}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (slot.instructor.isNotBlank()) {
                    Text(
                        text = slot.instructor,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (slot.needsReview && slot.reviewReasons.isNotEmpty()) {
                    Text(
                        text = slot.reviewReasons.joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = AMBER_BADGE_FG
                    )
                }
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Delete slot",
                    tint = cs.error,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyImportCard(message: String) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.padding(20.dp), contentAlignment = Alignment.Center) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CourseDraftEditorDialog(
    initial: ImportedCourseDraft,
    onDismiss: () -> Unit,
    onSave: (ImportedCourseDraft) -> Unit
) {
    var code by remember { mutableStateOf(initial.code) }
    var name by remember { mutableStateOf(initial.name) }
    var shortName by remember { mutableStateOf(initial.shortName) }
    var creditsText by remember { mutableStateOf(initial.credits.toString()) }
    var professor by remember { mutableStateOf(initial.instructor.ifBlank { initial.professorName }) }
    var isLab by remember { mutableStateOf(initial.isLab) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Course", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase() },
                    label = { Text("Course Code") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocusWithMargin(32.dp)
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Course Title") },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocusWithMargin(32.dp)
                )
                OutlinedTextField(
                    value = shortName,
                    onValueChange = { shortName = it },
                    label = { Text("Short Name (Badge)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocusWithMargin(32.dp)
                )
                OutlinedTextField(
                    value = creditsText,
                    onValueChange = { creditsText = it },
                    label = { Text("Credits") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocusWithMargin(32.dp)
                )
                OutlinedTextField(
                    value = professor,
                    onValueChange = { professor = it },
                    label = { Text("Instructor (Optional)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocusWithMargin(32.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Lab / Practical course", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isLab, onCheckedChange = { isLab = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = name.trim().ifBlank { code.trim() }
                    val cleanCode = code.trim().ifBlank { initial.code }
                    val parsedCredits = creditsText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: initial.credits
                    onSave(
                        initial.copy(
                            code = cleanCode,
                            name = cleanName,
                            shortName = shortName.trim().ifBlank {
                                SubjectNameFormatter.toShortName(cleanName).ifBlank { cleanCode }
                            },
                            credits = parsedCredits,
                            professorName = professor.trim(),
                            instructor = professor.trim(),
                            isLab = isLab,
                            needsReview = false,
                            reviewReasons = emptyList()
                        )
                    )
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun SlotDraftEditorDialog(
    initial: ImportedSlotDraft,
    courses: List<ImportedCourseDraft>,
    use24Hour: Boolean,
    onDismiss: () -> Unit,
    onSave: (ImportedSlotDraft) -> Unit
) {
    var selectedDay by remember { mutableIntStateOf(initial.dayOfWeek) }
    var startTime by remember { mutableIntStateOf(initial.startTime) }
    var endTime by remember { mutableIntStateOf(initial.endTime) }
    var room by remember { mutableStateOf(initial.roomNumber) }
    var instructor by remember { mutableStateOf(initial.instructor) }
    var componentType by remember { mutableStateOf(initial.componentType) }
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

    if (showStartPicker) {
        UniDeckTimePickerDialog(
            title = "Start Time",
            initialMinutes = startTime,
            is24Hour = use24Hour,
            onDismiss = { showStartPicker = false },
            onConfirm = { picked ->
                startTime = picked
                if (endTime <= startTime) endTime = (startTime + 50).coerceAtMost(23 * 60 + 55)
                showStartPicker = false
            }
        )
    }

    if (showEndPicker) {
        UniDeckTimePickerDialog(
            title = "End Time",
            initialMinutes = endTime,
            is24Hour = use24Hour,
            referenceStartMinutes = startTime,
            onDismiss = { showEndPicker = false },
            onConfirm = { picked ->
                if (picked > startTime) endTime = picked
                showEndPicker = false
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Slot (${initial.courseCode})", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(1 to "M", 2 to "T", 3 to "W", 4 to "T", 5 to "F", 6 to "S").forEach { (d, lbl) ->
                        FilterChip(
                            selected = selectedDay == d,
                            onClick = { selectedDay = d },
                            label = { Text(lbl, fontSize = 12.sp) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TimePickerPill(
                        label = "Start",
                        formattedTime = AcademicCalculator.formatMinutes(startTime, use24Hour),
                        onClick = { showStartPicker = true },
                        modifier = Modifier.weight(1f)
                    )
                    TimePickerPill(
                        label = "End",
                        formattedTime = AcademicCalculator.formatMinutes(endTime, use24Hour),
                        onClick = { showEndPicker = true },
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = room,
                    onValueChange = { room = it },
                    label = { Text("Room / Venue") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocusWithMargin(32.dp)
                )
                OutlinedTextField(
                    value = instructor,
                    onValueChange = { instructor = it },
                    label = { Text("Instructor (Optional)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocusWithMargin(32.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ComponentType.all.forEach { type ->
                        FilterChip(
                            selected = componentType == type,
                            onClick = { componentType = type },
                            label = { Text(type.lowercase().replaceFirstChar { it.uppercase() }, fontSize = 11.sp) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            dayOfWeek = selectedDay,
                            startTime = startTime,
                            endTime = endTime,
                            roomNumber = room.trim(),
                            instructor = instructor.trim(),
                            componentType = componentType,
                            needsReview = false,
                            reviewReasons = emptyList()
                        )
                    )
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
