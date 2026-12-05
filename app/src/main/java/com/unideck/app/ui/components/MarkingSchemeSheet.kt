package com.unideck.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.unideck.app.data.prefs.AssessmentCategory
import com.unideck.app.data.prefs.AssessmentComponent
import com.unideck.app.data.prefs.MarkingSchemeDefaults
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.ui.theme.TABULAR_NUMS

@Composable
fun AssessmentCategory.swatchColor(): Color {
    val cs = MaterialTheme.colorScheme
    return when (this) {
        AssessmentCategory.MID_INT -> cs.primary
        AssessmentCategory.QUIZ -> cs.secondary
        AssessmentCategory.ASSIGNMENT_RECORD -> cs.tertiary
        AssessmentCategory.END_SEM -> cs.inversePrimary
    }
}

@Composable
fun AssessmentCategory.shortTitle(): String = when (this) {
    AssessmentCategory.MID_INT -> "Mid / Int"
    AssessmentCategory.QUIZ -> "Quiz"
    AssessmentCategory.ASSIGNMENT_RECORD -> "Assign"
    AssessmentCategory.END_SEM -> "End-Sem"
}

/**
 * Formats a Theory/Lab marking scheme summary badge (e.g. "Theory 50/50" or "Theory 40/60" or "Lab 100").
 */
fun formatSchemeBadgeLabel(
    prefix: String,
    components: List<AssessmentComponent>
): String {
    val active = components.filter { it.maxMarks > 0.0 }
    if (active.isEmpty()) return prefix
    val internalSum = active.filter { it.category != AssessmentCategory.END_SEM }.sumOf { it.maxMarks }
    val endSemSum = active.filter { it.category == AssessmentCategory.END_SEM }.sumOf { it.maxMarks }
    val totalSum = internalSum + endSemSum
    return if (endSemSum > 0.0 && internalSum > 0.0) {
        "$prefix ${AcademicCalculator.formatMark(internalSum.toFloat())}/${AcademicCalculator.formatMark(endSemSum.toFloat())}"
    } else {
        "$prefix ${AcademicCalculator.formatMark(totalSum.toFloat())}"
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MarkingSchemeBottomSheet(
    initialTheoryComponents: List<AssessmentComponent>,
    initialLabComponents: List<AssessmentComponent>,
    initialTabIsLab: Boolean = false,
    onDismiss: () -> Unit,
    onSaveTheory: (List<AssessmentComponent>) -> Unit,
    onSaveLab: (List<AssessmentComponent>) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberUniDeckHaptics()
    val cs = MaterialTheme.colorScheme

    var selectedTab by remember(initialTabIsLab) { mutableIntStateOf(if (initialTabIsLab) 1 else 0) }
    var theoryDraft by remember(initialTheoryComponents) {
        mutableStateOf(
            initialTheoryComponents.ifEmpty { MarkingSchemeDefaults.DEFAULT_THEORY_COMPONENTS }
        )
    }
    var labDraft by remember(initialLabComponents) {
        mutableStateOf(
            initialLabComponents.ifEmpty { MarkingSchemeDefaults.DEFAULT_LAB_COMPONENTS }
        )
    }

    val activeList = if (selectedTab == 0) theoryDraft else labDraft
    fun updateActiveList(updated: List<AssessmentComponent>) {
        if (selectedTab == 0) theoryDraft = updated else labDraft = updated
    }

    val internalMaxSum = activeList
        .filter { it.category != AssessmentCategory.END_SEM }
        .sumOf { it.maxMarks.coerceAtLeast(0.0) }
    val endSemMaxSum = activeList
        .filter { it.category == AssessmentCategory.END_SEM }
        .sumOf { it.maxMarks.coerceAtLeast(0.0) }
    val totalMaxSum = internalMaxSum + endSemMaxSum
    val isValid = theoryDraft.isNotEmpty() &&
        labDraft.isNotEmpty() &&
        theoryDraft.all { it.label.isNotBlank() && it.maxMarks > 0.0 } &&
        labDraft.all { it.label.isNotBlank() && it.maxMarks > 0.0 }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow,
        tonalElevation = 0.dp,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("marking_scheme_bottom_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Customize Marking Scheme",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = cs.onSurface
                )
                Text(
                    text = "Edit assessment names, max marks, and categories for Theory or Lab courses.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }

            // Theory | Lab toggle
            val tabs = listOf("Theory", "Lab")
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("marking_scheme_type_toggle")
            ) {
                tabs.forEachIndexed { idx, title ->
                    SegmentedButton(
                        selected = selectedTab == idx,
                        onClick = {
                            haptics.tick()
                            selectedTab = idx
                        },
                        shape = SegmentedButtonDefaults.itemShape(idx, tabs.size),
                        label = {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selectedTab == idx) FontWeight.ExtraBold else FontWeight.SemiBold
                                )
                            )
                        },
                        modifier = Modifier.testTag("marking_scheme_tab_${title.lowercase()}")
                    )
                }
            }

            // Live Total Max Marks summary badge
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cs.primaryContainer.copy(alpha = 0.72f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("marking_scheme_total_badge")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Total: ${AcademicCalculator.formatMark(totalMaxSum.toFloat())} marks",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = cs.onPrimaryContainer
                    )
                    Text(
                        text = "${AcademicCalculator.formatMark(internalMaxSum.toFloat())} Internal / ${AcademicCalculator.formatMark(endSemMaxSum.toFloat())} End-Sem",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = cs.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
            }

            // Component editor cards
            activeList.forEachIndexed { idx, comp ->
                var maxText by remember(comp.id, selectedTab, activeList.size) {
                    mutableStateOf(AcademicCalculator.formatMark(comp.maxMarks.toFloat()))
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("marking_component_card_${comp.id}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = comp.label,
                                onValueChange = { newLabel ->
                                    val copy = activeList.toMutableList()
                                    copy[idx] = comp.copy(label = newLabel.take(28))
                                    updateActiveList(copy)
                                },
                                label = { Text("Component Name") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1.6f)
                                    .testTag("marking_component_label_$idx")
                            )
                            OutlinedTextField(
                                value = maxText,
                                onValueChange = { raw ->
                                    val cleaned = raw.filter { it.isDigit() || it == '.' }
                                    maxText = cleaned
                                    val parsed = cleaned.toDoubleOrNull()
                                    val copy = activeList.toMutableList()
                                    copy[idx] = comp.copy(maxMarks = (parsed ?: 0.0).coerceAtLeast(0.0))
                                    updateActiveList(copy)
                                },
                                label = { Text("Max") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TABULAR_NUMS),
                                modifier = Modifier
                                    .weight(0.8f)
                                    .testTag("marking_component_max_$idx")
                            )
                            IconButton(
                                onClick = {
                                    haptics.reject()
                                    if (activeList.size > 1) {
                                        updateActiveList(activeList.filterIndexed { i, _ -> i != idx })
                                    }
                                },
                                enabled = activeList.size > 1,
                                modifier = Modifier.testTag("marking_component_delete_$idx")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Delete component",
                                    tint = if (activeList.size > 1) cs.error else cs.onSurfaceVariant.copy(alpha = 0.35f)
                                )
                            }
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AssessmentCategory.entries.forEach { category ->
                                val selected = comp.category == category
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        haptics.tick()
                                        val copy = activeList.toMutableList()
                                        copy[idx] = comp.copy(category = category)
                                        updateActiveList(copy)
                                    },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(category.swatchColor())
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = category.shortTitle(),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Add + Reset actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        haptics.tick()
                        val newComp = AssessmentComponent(
                            id = "custom_${System.currentTimeMillis()}_${activeList.size}",
                            label = if (selectedTab == 0) "Quiz ${activeList.size + 1}" else "Viva",
                            maxMarks = 10.0,
                            category = AssessmentCategory.QUIZ
                        )
                        updateActiveList(activeList + newComp)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("marking_scheme_add_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Component", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                TextButton(
                    onClick = {
                        haptics.tick()
                        val defaults = if (selectedTab == 0) {
                            MarkingSchemeDefaults.DEFAULT_THEORY_COMPONENTS
                        } else {
                            MarkingSchemeDefaults.DEFAULT_LAB_COMPONENTS
                        }
                        updateActiveList(defaults)
                    },
                    modifier = Modifier.testTag("marking_scheme_reset_button")
                ) {
                    Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reset Default")
                }
            }

            Button(
                onClick = {
                    haptics.confirm()
                    onSaveTheory(theoryDraft)
                    onSaveLab(labDraft)
                    onDismiss()
                },
                enabled = isValid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("marking_scheme_save_button")
            ) {
                Text(
                    text = "Save Marking Scheme",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
