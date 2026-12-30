package com.unideck.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.prefs.AssessmentCategory
import com.unideck.app.data.prefs.AssessmentComponent
import com.unideck.app.data.prefs.MarkingSchemeDefaults
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.ui.theme.LocalUniDeckColors
import com.unideck.app.ui.theme.TABULAR_NUMS
import kotlin.math.abs

@Composable
fun AssessmentCategory.swatchColor(): Color {
    val cs = MaterialTheme.colorScheme
    val isDark = LocalUniDeckColors.current.isDark
    return when (this) {
        AssessmentCategory.MID_INT -> cs.primary
        AssessmentCategory.QUIZ -> cs.secondary
        AssessmentCategory.ASSIGNMENT_RECORD -> cs.tertiary
        AssessmentCategory.END_SEM -> if (isDark) {
            lerp(cs.primary, cs.primaryContainer, 0.42f)
        } else {
            cs.onPrimaryContainer
        }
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

private fun List<AssessmentComponent>.isValidScheme(): Boolean {
    if (isEmpty()) return false
    if (!all { it.label.isNotBlank() && it.maxMarks > 0.0 }) return false
    val total = sumOf { it.maxMarks.coerceAtLeast(0.0) }
    return abs(total - 100.0) < 0.001
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MarkingSchemeBottomSheet(
    initialTheoryComponents: List<AssessmentComponent> = emptyList(),
    initialLabComponents: List<AssessmentComponent> = emptyList(),
    initialTabIsLab: Boolean = false,
    onDismiss: () -> Unit,
    onSaveTheory: (List<AssessmentComponent>) -> Unit = {},
    onSaveLab: (List<AssessmentComponent>) -> Unit = {},
    targetCourse: CourseEntity? = null,
    initialCourseComponents: List<AssessmentComponent> = emptyList(),
    onSaveCourseScheme: ((List<AssessmentComponent>) -> Unit)? = null,
    onResetCourseScheme: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberUniDeckHaptics()
    val cs = MaterialTheme.colorScheme
    val isPerCourse = targetCourse != null

    var selectedTab by remember(initialTabIsLab) { mutableIntStateOf(if (initialTabIsLab) 1 else 0) }
    var resetVersion by remember { mutableIntStateOf(0) }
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
    var courseDraft by remember(targetCourse?.id, targetCourse?.isLab, initialCourseComponents) {
        val fallbackDefaults = if (targetCourse?.isLab == true) {
            MarkingSchemeDefaults.DEFAULT_LAB_COMPONENTS
        } else {
            MarkingSchemeDefaults.DEFAULT_THEORY_COMPONENTS
        }
        mutableStateOf(initialCourseComponents.ifEmpty { fallbackDefaults })
    }

    val activeList = when {
        isPerCourse -> courseDraft
        selectedTab == 0 -> theoryDraft
        else -> labDraft
    }
    fun updateActiveList(updated: List<AssessmentComponent>) {
        when {
            isPerCourse -> courseDraft = updated
            selectedTab == 0 -> theoryDraft = updated
            else -> labDraft = updated
        }
    }

    val internalMaxSum = activeList
        .filter { it.category != AssessmentCategory.END_SEM }
        .sumOf { it.maxMarks.coerceAtLeast(0.0) }
    val endSemMaxSum = activeList
        .filter { it.category == AssessmentCategory.END_SEM }
        .sumOf { it.maxMarks.coerceAtLeast(0.0) }
    val totalMaxSum = internalMaxSum + endSemMaxSum
    val activeTotalValid = abs(totalMaxSum - 100.0) < 0.001

    val otherTabName = if (selectedTab == 0) "Lab" else "Theory"
    val otherTabSum = if (selectedTab == 0) {
        labDraft.sumOf { it.maxMarks.coerceAtLeast(0.0) }
    } else {
        theoryDraft.sumOf { it.maxMarks.coerceAtLeast(0.0) }
    }
    val otherTabTotalValid = abs(otherTabSum - 100.0) < 0.001

    val isValid = if (isPerCourse) {
        courseDraft.isValidScheme()
    } else {
        theoryDraft.isValidScheme() && labDraft.isValidScheme()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow,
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
                    .testTag("marking_scheme_bottom_sheet"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isPerCourse) "Course Marking Scheme" else "Customize Marking Scheme",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = cs.onSurface
                )
                Text(
                    text = if (targetCourse != null) {
                        "${targetCourse.code} • ${targetCourse.name}"
                    } else {
                        "Edit assessment names, max marks, and categories for Theory or Lab courses."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }

            // Theory | Lab toggle (global template mode only)
            if (!isPerCourse) {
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
            }

            // Live Total Max Marks summary & strict 100-mark validation banner
            val bannerBg = if (activeTotalValid) cs.primaryContainer.copy(alpha = 0.72f) else cs.errorContainer
            val bannerFg = if (activeTotalValid) cs.onPrimaryContainer else cs.onErrorContainer
            val totalHeadline = when {
                activeTotalValid -> "Total: ${AcademicCalculator.formatMark(totalMaxSum.toFloat())} / 100 marks"
                totalMaxSum < 100.0 -> "Total: ${AcademicCalculator.formatMark(totalMaxSum.toFloat())} / 100 marks - add ${AcademicCalculator.formatMark((100.0 - totalMaxSum).toFloat())} more"
                else -> "Total: ${AcademicCalculator.formatMark(totalMaxSum.toFloat())} / 100 marks - remove ${AcademicCalculator.formatMark((totalMaxSum - 100.0).toFloat())}"
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = bannerBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("marking_scheme_total_badge")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = totalHeadline,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = bannerFg
                    )
                    Text(
                        text = "${AcademicCalculator.formatMark(internalMaxSum.toFloat())} Internal / ${AcademicCalculator.formatMark(endSemMaxSum.toFloat())} End-Sem",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = if (activeTotalValid) bannerFg.copy(alpha = 0.85f) else cs.error
                    )
                    if (!isPerCourse && activeTotalValid && !otherTabTotalValid) {
                        Text(
                            text = "$otherTabName tab must also total 100 marks",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = cs.error,
                            modifier = Modifier.testTag("marking_scheme_other_tab_hint")
                        )
                    }
                }
            }

            // Component editor cards
            activeList.forEachIndexed { idx, comp ->
                var maxText by remember(comp.id, selectedTab, activeList.size, targetCourse?.id, resetVersion) {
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
                                    .bringIntoViewOnFocusWithMargin(32.dp)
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
                                    .bringIntoViewOnFocusWithMargin(32.dp)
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
            val isLabContext = if (isPerCourse) targetCourse.isLab else selectedTab == 1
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
                            label = if (!isLabContext) "Quiz ${activeList.size + 1}" else "Viva",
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
                        if (isPerCourse) {
                            onResetCourseScheme?.invoke()
                            onDismiss()
                        } else {
                            val defaults = if (selectedTab == 0) {
                                MarkingSchemeDefaults.DEFAULT_THEORY_COMPONENTS
                            } else {
                                MarkingSchemeDefaults.DEFAULT_LAB_COMPONENTS
                            }
                            updateActiveList(defaults)
                            resetVersion++
                        }
                    },
                    modifier = Modifier.testTag("marking_scheme_reset_button")
                ) {
                    Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isPerCourse) "Reset to Default" else "Reset Default")
                }
            }

            Button(
                onClick = {
                    haptics.confirm()
                    if (isPerCourse) {
                        onSaveCourseScheme?.invoke(courseDraft)
                    } else {
                        onSaveTheory(theoryDraft)
                        onSaveLab(labDraft)
                    }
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
}
