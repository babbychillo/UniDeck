package com.unideck.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unideck.app.backup.ShareCodeRelayClient
import com.unideck.app.data.local.ClassScheduleEntity
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.domain.parseSyllabus
import com.unideck.app.ui.components.ShareCodeDisplayRow
import com.unideck.app.ui.components.excludeFromDragBack
import com.unideck.app.ui.components.IconAnimationType
import com.unideck.app.ui.components.expressiveIconTap
import com.unideck.app.ui.components.rememberUniDeckHaptics
import com.unideck.app.ui.theme.TABULAR_NUMS
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

private enum class ShareTimetableMode(val label: String) {
    SINGLE("Single"),
    ALL("All"),
    SELECTED("Multi-Select")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareTimetableScreen(
    semesters: List<SemesterEntity>,
    activeSemesterId: Long?,
    allCourses: List<CourseEntity>,
    allSchedules: List<ClassScheduleEntity>,
    isSharingSemester: Boolean,
    calculateVaultSizeBytes: suspend (Set<Long>) -> Long = { 0L },
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onBack: () -> Unit,
    onShareSemesters: (List<Long>, Boolean, Boolean) -> Unit,
    onGenerateShareCodeJson: suspend (List<Long>, Boolean) -> Result<String> = { _, _ ->
        Result.failure(IllegalStateException("Share code export unavailable"))
    },
    onImportUniDeck: () -> Unit = {}
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val shortDateFormatter = remember { DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()) }

    var isGeneratingCode by remember { mutableStateOf(false) }
    var generatedShareCode by remember { mutableStateOf<String?>(null) }
    var shareCodeError by remember { mutableStateOf<String?>(null) }

    var selectedModeIndex by rememberSaveable { mutableIntStateOf(0) }
    val mode = ShareTimetableMode.entries[selectedModeIndex.coerceIn(0, ShareTimetableMode.entries.lastIndex)]

    val defaultSingleId = remember(semesters, activeSemesterId) {
        activeSemesterId?.takeIf { id -> semesters.any { it.id == id } }
            ?: semesters.firstOrNull()?.id
    }
    var singleSelectedId by rememberSaveable(defaultSingleId) { mutableStateOf(defaultSingleId) }
    var multiSelectedIds by remember(semesters) {
        mutableStateOf(
            listOfNotNull(defaultSingleId).toSet()
        )
    }

    LaunchedEffect(semesters) {
        val validIds = semesters.mapTo(HashSet()) { it.id }
        if (singleSelectedId !in validIds) {
            singleSelectedId = semesters.firstOrNull()?.id
        }
        multiSelectedIds = multiSelectedIds.intersect(validIds).ifEmpty {
            listOfNotNull(singleSelectedId).toSet()
        }
    }

    val targetSemesterIds: List<Long> = remember(mode, semesters, singleSelectedId, multiSelectedIds) {
        when (mode) {
            ShareTimetableMode.SINGLE -> listOfNotNull(singleSelectedId)
            ShareTimetableMode.ALL -> semesters.map { it.id }
            ShareTimetableMode.SELECTED -> semesters.filter { it.id in multiSelectedIds }.map { it.id }
        }
    }

    val targetIdSet = remember(targetSemesterIds) { targetSemesterIds.toSet() }
    val selectedCourseCount = remember(allCourses, targetIdSet) {
        allCourses.count { it.semesterId in targetIdSet }
    }
    val selectedSlotCount = remember(allSchedules, targetIdSet) {
        allSchedules.count { it.semesterId in targetIdSet }
    }
    val selectedSyllabusCount = remember(allCourses, targetIdSet) {
        allCourses.count { it.semesterId in targetIdSet && it.parseSyllabus().isNotEmpty() }
    }
    var includeSyllabi by rememberSaveable { mutableStateOf(true) }
    val effectiveIncludeSyllabi = includeSyllabi && selectedSyllabusCount > 0

    var selectedVaultSizeBytes by remember { mutableStateOf(0L) }
    LaunchedEffect(targetIdSet) {
        selectedVaultSizeBytes = if (targetIdSet.isEmpty()) 0L else calculateVaultSizeBytes(targetIdSet)
    }
    val hasSelectedVaultFiles = selectedVaultSizeBytes > 0L
    val formattedSelectedVaultSize = remember(selectedVaultSizeBytes) {
        com.unideck.app.backup.BackupManager.formatSizeLabel(selectedVaultSizeBytes)
    }
    var includeMedia by rememberSaveable { mutableStateOf(false) }
    val effectiveIncludeMedia = includeMedia && hasSelectedVaultFiles

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = cs.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Share Timetable",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                    )
                },
                navigationIcon = {
                    val backInteraction = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = {
                            haptics.tick()
                            onBack()
                        },
                        interactionSource = backInteraction,
                        modifier = Modifier.testTag("share_timetable_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            modifier = Modifier.expressiveIconTap(
                                type = IconAnimationType.BACK_NUDGE,
                                interactionSource = backInteraction
                            )
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = cs.background)
            )
        },
        bottomBar = {
            Surface(
                color = cs.background,
                tonalElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Button(
                        onClick = {
                            haptics.confirm()
                            if (targetSemesterIds.isNotEmpty()) {
                                onShareSemesters(targetSemesterIds, effectiveIncludeSyllabi, effectiveIncludeMedia)
                            }
                        },
                        enabled = targetSemesterIds.isNotEmpty() && !isSharingSemester,
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("share_timetable_action_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isSharingSemester) {
                                "Preparing share…"
                            } else {
                                when (mode) {
                                    ShareTimetableMode.SINGLE -> "Share Semester (.unideck)"
                                    ShareTimetableMode.ALL -> "Share All Semesters (.unideck)"
                                    ShareTimetableMode.SELECTED -> {
                                        val n = targetSemesterIds.size
                                        if (n == 1) "Share 1 Semester (.unideck)" else "Share $n Semesters (.unideck)"
                                    }
                                }
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "share_mode_card") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = cs.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Export Mode",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = cs.secondaryContainer
                            ) {
                                Text(
                                    text = "${targetSemesterIds.size} of ${semesters.size} sem · $selectedCourseCount courses",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = TABULAR_NUMS
                                    ),
                                    color = cs.onSecondaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        val modeTags = listOf(
                            "share_mode_single",
                            "share_mode_all",
                            "share_mode_selected"
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = cs.surfaceContainerHighest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .excludeFromDragBack("share_timetable_mode_pills")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                ShareTimetableMode.entries.forEachIndexed { idx, entryMode ->
                                    val selected = idx == selectedModeIndex
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) cs.primaryContainer else cs.surfaceContainerHighest,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                haptics.tick()
                                                selectedModeIndex = idx
                                            }
                                            .testTag(modeTags[idx])
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                                        ) {
                                            Text(
                                                text = entryMode.label,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                                                ),
                                                color = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = when (mode) {
                                ShareTimetableMode.SINGLE -> "Pick any individual semester to share standalone."
                                ShareTimetableMode.ALL -> "Export every semester as its own separate partition inside one .unideck bundle."
                                ShareTimetableMode.SELECTED -> "Choose multiple semesters to export separately inside one .unideck bundle."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            }

            if (semesters.isEmpty()) {
                item(key = "share_empty_semesters") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = cs.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No semesters available yet. Create a semester first to share its timetable.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                        )
                    }
                }
            } else {
                items(
                    items = semesters,
                    key = { it.id }
                ) { sem ->
                    val coursesCount = remember(allCourses, sem.id) {
                        allCourses.count { it.semesterId == sem.id }
                    }
                    val slotsCount = remember(allSchedules, sem.id) {
                        allSchedules.count { it.semesterId == sem.id }
                    }
                    val dateRangeText = remember(sem.startDateEpochDay, sem.endDateEpochDay) {
                        val start = sem.startDateEpochDay?.let { LocalDate.ofEpochDay(it).format(shortDateFormatter) }
                        val end = sem.endDateEpochDay?.let { LocalDate.ofEpochDay(it).format(shortDateFormatter) }
                        when {
                            start != null && end != null -> " · $start – $end"
                            start != null -> " · From $start"
                            end != null -> " · Until $end"
                            else -> ""
                        }
                    }
                    val isActiveSem = sem.id == activeSemesterId
                    val isSelected = when (mode) {
                        ShareTimetableMode.SINGLE -> sem.id == singleSelectedId
                        ShareTimetableMode.ALL -> true
                        ShareTimetableMode.SELECTED -> sem.id in multiSelectedIds
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isSelected) cs.primaryContainer.copy(alpha = 0.42f) else cs.surfaceContainerLow,
                        border = if (isSelected) {
                            BorderStroke(1.5.dp, cs.primary)
                        } else {
                            BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(enabled = mode != ShareTimetableMode.ALL) {
                                haptics.tick()
                                when (mode) {
                                    ShareTimetableMode.SINGLE -> singleSelectedId = sem.id
                                    ShareTimetableMode.SELECTED -> {
                                        multiSelectedIds = if (sem.id in multiSelectedIds) {
                                            multiSelectedIds - sem.id
                                        } else {
                                            multiSelectedIds + sem.id
                                        }
                                    }
                                    ShareTimetableMode.ALL -> Unit
                                }
                            }
                            .testTag("share_semester_row_${sem.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) cs.primaryContainer else cs.surfaceContainerHighest,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.CalendarMonth,
                                        contentDescription = null,
                                        tint = if (isSelected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = sem.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isActiveSem) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = cs.primaryContainer
                                        ) {
                                            Text(
                                                text = "ACTIVE",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    letterSpacing = 0.4.sp
                                                ),
                                                color = cs.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "$coursesCount courses · $slotsCount slots$dateRangeText",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TABULAR_NUMS),
                                    color = cs.onSurfaceVariant
                                )
                            }
                            when (mode) {
                                ShareTimetableMode.SINGLE -> RadioButton(
                                    selected = isSelected,
                                    onClick = {
                                        haptics.tick()
                                        singleSelectedId = sem.id
                                    }
                                )
                                ShareTimetableMode.SELECTED -> Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { checked ->
                                        haptics.tick()
                                        multiSelectedIds = if (checked) {
                                            multiSelectedIds + sem.id
                                        } else {
                                            multiSelectedIds - sem.id
                                        }
                                    }
                                )
                                ShareTimetableMode.ALL -> Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Included",
                                    tint = cs.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            item(key = "share_include_syllabi_card") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceContainerLow,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = selectedSyllabusCount > 0) {
                                haptics.tick()
                                includeSyllabi = !includeSyllabi
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MenuBook,
                            contentDescription = null,
                            tint = if (effectiveIncludeSyllabi) cs.primary else cs.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Include course syllabi",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurface
                            )
                            Text(
                                text = if (selectedSyllabusCount > 0) {
                                    "$selectedSyllabusCount course(s) have syllabi · personal PDFs & progress are stripped"
                                } else {
                                    "No courses in the selected semester(s) have a syllabus yet"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = effectiveIncludeSyllabi,
                            onCheckedChange = { checked ->
                                haptics.tick()
                                includeSyllabi = checked
                            },
                            enabled = selectedSyllabusCount > 0
                        )
                    }
                }
            }

            item(key = "share_include_media_card") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceContainerLow,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = hasSelectedVaultFiles) {
                                haptics.tick()
                                includeMedia = !includeMedia
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = null,
                            tint = if (effectiveIncludeMedia) cs.primary else cs.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (hasSelectedVaultFiles) {
                                    "Include Official Timetable & PYQs (~$formattedSelectedVaultSize)"
                                } else {
                                    "Include Official Timetable & PYQs"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurface
                            )
                            Text(
                                text = if (hasSelectedVaultFiles) {
                                    "Bundles timetables & PYQs into a self-contained Batch Starter Pack (.unideck)"
                                } else {
                                    "No local files to include"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = effectiveIncludeMedia,
                            onCheckedChange = { checked ->
                                haptics.tick()
                                includeMedia = checked
                            },
                            enabled = hasSelectedVaultFiles
                        )
                    }
                }
            }

            item(key = "share_code_generate_card") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = cs.surfaceContainerLow,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = cs.primaryContainer,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Key,
                                        contentDescription = null,
                                        tint = cs.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Generate 6-Character Code",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onSurface
                                )
                                Text(
                                    text = "Text-only semester share - expires in 24 hours (excludes PDFs)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }

                        val activeCode = generatedShareCode
                        if (activeCode != null) {
                            ShareCodeDisplayRow(code = activeCode)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Valid for 24 hours",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = cs.onSurfaceVariant
                                )
                                FilledTonalButton(
                                    onClick = {
                                        val formatted = ShareCodeRelayClient.formatShareCode(activeCode)
                                        clipboardManager.setText(AnnotatedString(formatted))
                                        haptics.confirm()
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Copied $formatted")
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("share_code_copy_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Copy Code",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }

                        val currentError = shareCodeError
                        if (currentError != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = cs.error,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = currentError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.error
                                )
                            }
                        }

                        FilledTonalButton(
                            onClick = {
                                if (targetSemesterIds.isEmpty() || isGeneratingCode) return@FilledTonalButton
                                haptics.tick()
                                isGeneratingCode = true
                                shareCodeError = null
                                scope.launch {
                                    val jsonResult = onGenerateShareCodeJson(
                                        targetSemesterIds,
                                        effectiveIncludeSyllabi
                                    )
                                    val uploadResult = jsonResult.fold(
                                        onSuccess = { jsonPayload ->
                                            ShareCodeRelayClient.uploadSharePayload(jsonPayload)
                                        },
                                        onFailure = { err ->
                                            Result.failure(err)
                                        }
                                    )
                                    uploadResult.onSuccess { response ->
                                        generatedShareCode = response.code
                                        haptics.confirm()
                                    }.onFailure { err ->
                                        shareCodeError = err.message ?: "Could not generate share code"
                                        haptics.reject()
                                    }
                                    isGeneratingCode = false
                                }
                            },
                            enabled = targetSemesterIds.isNotEmpty() && !isGeneratingCode,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("share_code_generate_button")
                        ) {
                            if (isGeneratingCode) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = cs.onSecondaryContainer
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Generating code...",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            } else {
                                Text(
                                    text = if (activeCode == null) "Generate 6-Character Code" else "Generate New Code",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }

            item(key = "share_privacy_card") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Shared .unideck files include courses, schedules, extra classes, exam dates, holidays, and parsed exam papers (personal expected marks stripped) - attendance logs, grades, and personal settings stay private on your device.",
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            }

            item(key = "import_timetable_card") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = cs.surfaceContainerLow,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Import Timetable",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface
                        )
                        Text(
                            text = "Import a classmate's .unideck file to add their courses, schedules, exam dates, and holidays.",
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                            color = cs.onSurfaceVariant
                        )
                        androidx.compose.material3.FilledTonalButton(
                            onClick = {
                                haptics.tick()
                                onImportUniDeck()
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("share_sheet_import_unideck_button")
                        ) {
                            Text(
                                text = "Import .unideck",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
    }
}
