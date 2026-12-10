package com.unideck.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.unideck.app.data.local.ClassScheduleEntity
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.ui.components.excludeFromDragBack
import com.unideck.app.ui.components.IconAnimationType
import com.unideck.app.ui.components.expressiveIconTap
import com.unideck.app.ui.components.rememberUniDeckHaptics
import com.unideck.app.ui.theme.LocalUniDeckColors
import com.unideck.app.ui.theme.TABULAR_NUMS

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
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onBack: () -> Unit,
    onShareSemesters: (List<Long>) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalUniDeckColors.current
    val haptics = rememberUniDeckHaptics()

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
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            haptics.confirm()
                            if (targetSemesterIds.isNotEmpty()) {
                                onShareSemesters(targetSemesterIds)
                            }
                        },
                        enabled = targetSemesterIds.isNotEmpty() && !isSharingSemester,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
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
                                    ShareTimetableMode.ALL -> "Share All ${semesters.size} Semesters"
                                    ShareTimetableMode.SELECTED -> "Share ${targetSemesterIds.size} Selected"
                                }
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val uniformTileShape = RoundedCornerShape(16.dp)
            item(key = "share_mode_card") {
                Surface(
                    shape = uniformTileShape,
                    color = ext.cardSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Export Mode",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                shape = uniformTileShape,
                                color = cs.secondaryContainer
                            ) {
                                Text(
                                    text = "${targetSemesterIds.size} of ${semesters.size} sem • $selectedCourseCount courses",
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

                        val modeTags = listOf(
                            "share_mode_single",
                            "share_mode_all",
                            "share_mode_selected"
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                                .excludeFromDragBack("share_timetable_mode_pills"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ShareTimetableMode.entries.forEachIndexed { idx, entryMode ->
                                val selected = idx == selectedModeIndex
                                Surface(
                                    shape = uniformTileShape,
                                    color = if (selected) cs.primaryContainer else cs.surfaceContainerHigh,
                                    border = if (selected) {
                                        BorderStroke(1.5.dp, cs.primary.copy(alpha = 0.65f))
                                    } else {
                                        BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.35f))
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .heightIn(min = 56.dp)
                                        .clip(uniformTileShape)
                                        .clickable {
                                            haptics.tick()
                                            selectedModeIndex = idx
                                        }
                                        .testTag(modeTags[idx])
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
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

                        Text(
                            text = when (mode) {
                                ShareTimetableMode.SINGLE -> "Pick any individual semester to share standalone."
                                ShareTimetableMode.ALL -> "Bundle every semester's courses & weekly timetable into one export."
                                ShareTimetableMode.SELECTED -> "Choose any custom subset of semesters to combine and share."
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
                        shape = uniformTileShape,
                        color = ext.cardSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No semesters available yet. Create a semester first to share its timetable.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            } else {
                val semesterRows = semesters.chunked(2)
                items(
                    items = semesterRows,
                    key = { row -> row.joinToString("_") { it.id.toString() } }
                ) { rowSemesters ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowSemesters.forEach { sem ->
                            val coursesCount = remember(allCourses, sem.id) {
                                allCourses.count { it.semesterId == sem.id }
                            }
                            val slotsCount = remember(allSchedules, sem.id) {
                                allSchedules.count { it.semesterId == sem.id }
                            }
                            val isSelected = when (mode) {
                                ShareTimetableMode.SINGLE -> sem.id == singleSelectedId
                                ShareTimetableMode.ALL -> true
                                ShareTimetableMode.SELECTED -> sem.id in multiSelectedIds
                            }
                            Surface(
                                shape = uniformTileShape,
                                color = if (isSelected) cs.primaryContainer.copy(alpha = 0.35f) else ext.cardSurface,
                                border = if (isSelected) {
                                    BorderStroke(1.5.dp, cs.primary.copy(alpha = 0.65f))
                                } else {
                                    BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.35f))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .heightIn(min = 56.dp)
                                    .clip(uniformTileShape)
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
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = uniformTileShape,
                                        color = if (isSelected) cs.primaryContainer else cs.surfaceContainerHigh,
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.CalendarMonth,
                                                contentDescription = null,
                                                tint = if (isSelected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = sem.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = cs.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "$coursesCount courses • $slotsCount slots",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = TABULAR_NUMS),
                                            color = cs.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    when (mode) {
                                        ShareTimetableMode.SINGLE -> RadioButton(
                                            selected = isSelected,
                                            onClick = {
                                                haptics.tick()
                                                singleSelectedId = sem.id
                                            },
                                            modifier = Modifier.size(20.dp)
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
                                            },
                                            modifier = Modifier.size(20.dp)
                                        )
                                        ShareTimetableMode.ALL -> Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = "Included",
                                            tint = cs.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                        if (rowSemesters.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            item(key = "share_privacy_card") {
                Surface(
                    shape = uniformTileShape,
                    color = cs.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Shared .unideck files include only courses, schedules, and exam dates — attendance logs, marks, and personal settings stay private on your device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
