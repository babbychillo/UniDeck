package com.unideck.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.ExamDateEntity
import com.unideck.app.data.local.ExamType
import com.unideck.app.data.local.formatDateRange
import com.unideck.app.domain.UpcomingExamCountdown
import com.unideck.app.ui.theme.TABULAR_NUMS
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val EXAM_SHEET_DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy")

/**
 * Compact pill-shaped Exam Countdown Chip for the Today header.
 * Visible only when 1..14 days remain before the next Mid-Sem or End-Sem exam,
 * using tertiaryContainer at rest and shifting subtly to errorContainer at <= 3 days.
 */
@Composable
fun ExamCountdownChip(
    countdown: UpcomingExamCountdown?,
    onClick: (ExamDateEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberUniDeckHaptics()
    var lastVisibleCountdown by remember { mutableStateOf(countdown) }
    if (countdown != null) {
        lastVisibleCountdown = countdown
    }

    AnimatedVisibility(
        visible = countdown != null,
        enter = fadeIn(tween(durationMillis = 150, easing = FastOutSlowInEasing)) +
            scaleIn(initialScale = 0.88f, animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)),
        exit = fadeOut(tween(durationMillis = 150, easing = FastOutSlowInEasing)) +
            scaleOut(targetScale = 0.88f, animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)),
        modifier = modifier
    ) {
        val active = countdown ?: lastVisibleCountdown ?: return@AnimatedVisibility
        val containerColor = if (active.isUrgent) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.tertiaryContainer
        }
        val contentColor = if (active.isUrgent) {
            MaterialTheme.colorScheme.onErrorContainer
        } else {
            MaterialTheme.colorScheme.onTertiaryContainer
        }
        val chipShape = RoundedCornerShape(50)

        Surface(
            shape = chipShape,
            color = containerColor,
            modifier = Modifier
                .clip(chipShape)
                .clickable {
                    haptics.tick()
                    onClick(active.exam)
                }
                .testTag("exam_countdown_chip")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = if (active.isUrgent) Icons.Filled.Timer else Icons.Filled.EventNote,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = active.chipText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = TABULAR_NUMS,
                        letterSpacing = 0.1.sp
                    ),
                    color = contentColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Material 3 Exam Banner shown on any active Mid-Sem / End-Sem exam day.
 */
@Composable
fun ExamDayBannerCard(
    exam: ExamDateEntity,
    isReadOnly: Boolean,
    onEdit: () -> Unit,
    onRemove: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()

    val cheerMessage = remember(exam.id, exam.type) {
        when (exam.examType) {
            ExamType.END_SEM -> "Give your finals your best shot."
            ExamType.MID_SEM -> "Regular classes are paused for exams."
            ExamType.OTHER -> "Regular classes are paused for this event."
        }
    }
    val isOther = exam.examType == ExamType.OTHER
    val bannerContainerColor = if (isOther) {
        cs.secondaryContainer.copy(alpha = 0.78f)
    } else {
        cs.tertiaryContainer.copy(alpha = 0.78f)
    }
    val badgeColor = if (isOther) cs.secondary else cs.tertiary
    val onBadgeColor = if (isOther) cs.onSecondary else cs.onTertiary
    val onBannerColor = if (isOther) cs.onSecondaryContainer else cs.onTertiaryContainer
    val typeBadgeLabel = when (exam.examType) {
        ExamType.MID_SEM -> "Mid-Sem Exam"
        ExamType.END_SEM -> "End-Sem Exam"
        ExamType.OTHER -> "Exam / Event"
    }
    val subjectTitle = exam.label.trim().ifBlank {
        if (isOther) exam.examType.displayLabel else "No subject specified"
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = bannerContainerColor,
        modifier = modifier
            .fillMaxWidth()
            .testTag("exam_day_banner")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = badgeColor,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.EventNote,
                            contentDescription = typeBadgeLabel,
                            tint = onBadgeColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = badgeColor,
                        modifier = Modifier.testTag("exam_banner_type_badge")
                    ) {
                        Text(
                            text = typeBadgeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.5.sp,
                                letterSpacing = 0.3.sp
                            ),
                            color = onBadgeColor,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = subjectTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = onBannerColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = exam.formatDateRange(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = onBannerColor.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = onBannerColor.copy(alpha = 0.10f)
                    ) {
                        Text(
                            text = cheerMessage,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = onBannerColor.copy(alpha = 0.90f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (!isReadOnly) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            haptics.tick()
                            onEdit()
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("exam_banner_edit_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = null,
                            tint = onBannerColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Edit / Manage",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = onBannerColor
                        )
                    }
                }
            }
        }
    }
}

/**
 * Subtle dismissible celebratory banner displayed when the user finishes marking
 * their final class of the semester.
 */
@Composable
fun SemesterCompleteBanner(
    semesterName: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cs.primaryContainer.copy(alpha = 0.84f),
        modifier = modifier
            .fillMaxWidth()
            .testTag("semester_complete_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = cs.primary,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Celebration,
                        contentDescription = "Semester complete",
                        tint = cs.onPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Semester complete! \uD83C\uDF89",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = cs.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "You wrapped up every class in $semesterName. Time to celebrate!",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onPrimaryContainer.copy(alpha = 0.88f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = {
                    haptics.tick()
                    onDismiss()
                },
                modifier = Modifier
                    .size(34.dp)
                    .testTag("semester_complete_dismiss")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Dismiss celebration",
                    tint = cs.onPrimaryContainer,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

private fun courseExamLabel(course: CourseEntity): String =
    if (course.code.isNotBlank()) "${course.code} • ${course.name}" else course.name

private fun courseMatchesExamLabel(course: CourseEntity, rawLabel: String): Boolean {
    val trimmed = rawLabel.trim()
    if (trimmed.isEmpty()) return false
    val chipLabel = courseExamLabel(course)
    return trimmed.equals(chipLabel, ignoreCase = true) ||
        trimmed.equals(course.name.trim(), ignoreCase = true) ||
        (course.code.isNotBlank() && trimmed.equals(course.code.trim(), ignoreCase = true))
}

/**
 * Material 3 ModalBottomSheet for adding or editing a Mid-Sem / End-Sem / Others exam date or date range.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamDateBottomSheet(
    semesterId: Long,
    initialDateEpochDay: Long,
    existingExam: ExamDateEntity? = null,
    courses: List<CourseEntity> = emptyList(),
    existingExamDates: List<ExamDateEntity> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (ExamDateEntity) -> Unit,
    onDelete: ((ExamDateEntity) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberUniDeckHaptics()

    var selectedType by remember(existingExam) {
        mutableStateOf(existingExam?.examType ?: ExamType.MID_SEM)
    }
    var isDateRange by remember(existingExam) {
        mutableStateOf(
            if (existingExam != null) {
                existingExam.startDateEpochDay != existingExam.endDateEpochDay
            } else {
                false
            }
        )
    }
    var startEpochDay by remember(existingExam, initialDateEpochDay) {
        mutableLongStateOf(existingExam?.startDateEpochDay ?: initialDateEpochDay)
    }
    var endEpochDay by remember(existingExam, initialDateEpochDay) {
        mutableLongStateOf(existingExam?.endDateEpochDay ?: initialDateEpochDay)
    }
    var labelText by remember(existingExam) {
        mutableStateOf(existingExam?.label.orEmpty())
    }
    var subjectMenuExpanded by remember { mutableStateOf(false) }
    var pickingStartDate by remember { mutableStateOf(false) }
    var pickingEndDate by remember { mutableStateOf(false) }
    val semesterCourses = remember(courses, semesterId) {
        courses.filter { it.semesterId == semesterId }
    }
    val excludedCourseIdsByType = remember(existingExamDates, semesterCourses, semesterId, existingExam) {
        listOf(ExamType.MID_SEM, ExamType.END_SEM).associateWith { examType ->
            val scheduledExamsForType = existingExamDates.filter { exam ->
                exam.semesterId == semesterId &&
                    exam.examType == examType &&
                    (existingExam == null || exam.id != existingExam.id) &&
                    exam.label.isNotBlank()
            }
            semesterCourses
                .filter { course ->
                    scheduledExamsForType.any { exam -> courseMatchesExamLabel(course, exam.label) }
                }
                .map { it.id }
                .toSet()
        }
    }
    val currentExcludedIds = excludedCourseIdsByType[selectedType].orEmpty()
    val availableCourses = remember(semesterCourses, currentExcludedIds) {
        semesterCourses.filter { it.id !in currentExcludedIds }
    }
    val allSubjectsScheduled = semesterCourses.isNotEmpty() && availableCourses.isEmpty()

    if (pickingStartDate) {
        UniDeckDatePickerDialog(
            initialEpochDay = startEpochDay,
            onDismiss = { pickingStartDate = false },
            onDateSelected = { picked ->
                startEpochDay = picked
                if (!isDateRange || endEpochDay < picked) {
                    endEpochDay = picked
                }
                pickingStartDate = false
            }
        )
    }

    if (pickingEndDate) {
        UniDeckDatePickerDialog(
            initialEpochDay = endEpochDay.coerceAtLeast(startEpochDay),
            onDismiss = { pickingEndDate = false },
            onDateSelected = { picked ->
                endEpochDay = picked.coerceAtLeast(startEpochDay)
                pickingEndDate = false
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp,
        contentWindowInsets = { WindowInsets.statusBars },
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        ClearImeFocusOnDispose()
        SheetImeContainer {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .testTag("exam_date_bottom_sheet"),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (existingExam == null) "Schedule Exam" else "Edit Exam",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Regular classes & class reminders pause automatically during exam dates.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 1. Mid-Sem / End-Sem / Others segmented pill selector
            val examTypes = remember { listOf(ExamType.MID_SEM, ExamType.END_SEM, ExamType.OTHER) }
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("exam_type_segmented_row")
            ) {
                examTypes.forEachIndexed { idx, examType ->
                    SegmentedButton(
                        selected = selectedType == examType,
                        onClick = {
                            haptics.tick()
                            subjectMenuExpanded = false
                            if ((selectedType == ExamType.OTHER) != (examType == ExamType.OTHER)) {
                                labelText = ""
                            } else if (examType != ExamType.OTHER) {
                                val nextExcluded = excludedCourseIdsByType[examType].orEmpty()
                                val matchedCourse = semesterCourses.firstOrNull {
                                    courseMatchesExamLabel(it, labelText)
                                }
                                if (matchedCourse != null && matchedCourse.id in nextExcluded) {
                                    labelText = ""
                                }
                            }
                            selectedType = examType
                        },
                        shape = SegmentedButtonDefaults.itemShape(idx, examTypes.size),
                        label = {
                            Text(
                                text = examType.shortLabel,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selectedType == examType) FontWeight.ExtraBold else FontWeight.SemiBold
                                ),
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.testTag("exam_type_${examType.name.lowercase()}")
                    )
                }
            }

            // 2. Single Date vs Date Range toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = !isDateRange,
                    onClick = {
                        haptics.tick()
                        isDateRange = false
                        endEpochDay = startEpochDay
                    },
                    label = { Text("Single Date") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("exam_mode_single")
                )
                FilterChip(
                    selected = isDateRange,
                    onClick = {
                        haptics.tick()
                        isDateRange = true
                        if (endEpochDay <= startEpochDay) {
                            endEpochDay = startEpochDay + 4L
                        }
                    },
                    label = { Text("Date Range") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("exam_mode_range")
                )
            }

            // 3. Date selector cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExamDatePickerTile(
                    title = if (isDateRange) "Start Date" else "Exam Date",
                    epochDay = startEpochDay,
                    onClick = {
                        haptics.tick()
                        pickingStartDate = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("exam_start_date_picker")
                )
                if (isDateRange) {
                    ExamDatePickerTile(
                        title = "End Date",
                        epochDay = endEpochDay,
                        onClick = {
                            haptics.tick()
                            pickingEndDate = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("exam_end_date_picker")
                    )
                }
            }

            // 4. Dynamic subject dropdown (Mid-Sem / End-Sem) or custom label input (Others)
            AnimatedContent(
                targetState = selectedType == ExamType.OTHER,
                transitionSpec = {
                    (fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                        scaleIn(initialScale = 0.97f, animationSpec = tween(180, easing = FastOutSlowInEasing)))
                        .togetherWith(
                            fadeOut(tween(140, easing = FastOutSlowInEasing)) +
                                scaleOut(targetScale = 0.97f, animationSpec = tween(140, easing = FastOutSlowInEasing))
                        )
                },
                label = "examLabelOrSubjectInput"
            ) { isOthersSelected ->
                if (isOthersSelected) {
                    OutlinedTextField(
                        value = labelText,
                        onValueChange = { labelText = it.take(80) },
                        label = { Text("Event or Exam Name") },
                        placeholder = { Text("e.g. Viva, Practical, Project Defense") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewOnFocusWithMargin(32.dp)
                            .testTag("exam_label_input")
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("exam_subject_picker"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Subject (Optional)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (semesterCourses.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "No subjects in this semester yet - switch to Others to type a custom label",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                )
                            }
                        } else {
                            val selectedCourse = availableCourses.firstOrNull {
                                courseMatchesExamLabel(it, labelText)
                            }
                            val dropdownEnabled = !allSubjectsScheduled
                            val fieldDisplayValue = when {
                                allSubjectsScheduled -> "All subjects scheduled for ${selectedType.shortLabel}"
                                selectedCourse != null -> selectedCourse.name
                                else -> labelText
                            }

                            ExposedDropdownMenuBox(
                                expanded = subjectMenuExpanded && dropdownEnabled,
                                onExpandedChange = { shouldExpand ->
                                    if (dropdownEnabled) {
                                        subjectMenuExpanded = shouldExpand
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = fieldDisplayValue,
                                    onValueChange = {},
                                    readOnly = true,
                                    enabled = dropdownEnabled,
                                    singleLine = true,
                                    placeholder = { Text("Select a subject") },
                                    shape = RoundedCornerShape(14.dp),
                                    supportingText = if (
                                        dropdownEnabled &&
                                        selectedCourse != null &&
                                        selectedCourse.code.isNotBlank()
                                    ) {
                                        {
                                            Text(
                                                text = selectedCourse.code,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                    trailingIcon = {
                                        ExposedDropdownMenuDefaults.TrailingIcon(
                                            expanded = subjectMenuExpanded && dropdownEnabled
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(
                                            ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                            enabled = dropdownEnabled
                                        )
                                        .testTag("exam_subject_dropdown")
                                )

                                ExposedDropdownMenu(
                                    expanded = subjectMenuExpanded && dropdownEnabled,
                                    onDismissRequest = { subjectMenuExpanded = false },
                                    shape = RoundedCornerShape(16.dp),
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    tonalElevation = 0.dp,
                                    shadowElevation = 4.dp,
                                    modifier = Modifier.heightIn(max = 260.dp)
                                ) {
                                    if (labelText.isNotBlank()) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = "No specific subject (General)",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            onClick = {
                                                haptics.tick()
                                                labelText = ""
                                                subjectMenuExpanded = false
                                            },
                                            contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                                            modifier = Modifier.testTag("exam_subject_option_clear")
                                        )
                                    }
                                    availableCourses.forEach { course ->
                                        val isSelected = selectedCourse?.id == course.id
                                        DropdownMenuItem(
                                            text = {
                                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(
                                                        text = course.name,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                        color = if (isSelected) {
                                                            MaterialTheme.colorScheme.primary
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurface
                                                        },
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (course.code.isNotBlank()) {
                                                        Text(
                                                            text = course.code,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            },
                                            onClick = {
                                                haptics.tick()
                                                labelText = courseExamLabel(course).take(80)
                                                subjectMenuExpanded = false
                                            },
                                            contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                                            modifier = Modifier
                                                .background(
                                                    if (isSelected) {
                                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                                    } else {
                                                        Color.Transparent
                                                    }
                                                )
                                                .testTag("exam_subject_option_${course.id}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Save / Delete Actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (existingExam != null && onDelete != null) {
                    OutlinedButton(
                        onClick = {
                            haptics.reject()
                            onDelete(existingExam)
                            onDismiss()
                        },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("exam_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Remove", color = MaterialTheme.colorScheme.error)
                    }
                }
                Button(
                    onClick = {
                        haptics.confirm()
                        val resolvedEnd = if (isDateRange) maxOf(startEpochDay, endEpochDay) else startEpochDay
                        val entity = ExamDateEntity(
                            id = existingExam?.id ?: 0L,
                            semesterId = existingExam?.semesterId ?: semesterId,
                            startDateEpochDay = startEpochDay,
                            endDateEpochDay = resolvedEnd,
                            type = selectedType.name,
                            label = labelText.trim()
                        )
                        onSave(entity)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("exam_save_button")
                ) {
                    Text(
                        text = if (existingExam == null) "Save Exam Dates" else "Update Exam Dates",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                    )
                }
            }
            }
        }
    }
}

@Composable
private fun ExamDatePickerTile(
    title: String,
    epochDay: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val formatted = remember(epochDay) {
        LocalDate.ofEpochDay(epochDay).format(EXAM_SHEET_DATE_FMT)
    }
    val shape = RoundedCornerShape(16.dp)
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(16.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = formatted,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = TABULAR_NUMS
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
