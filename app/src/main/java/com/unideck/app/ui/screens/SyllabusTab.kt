package com.unideck.app.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timelapse
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlin.math.sin
import kotlin.random.Random
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unideck.app.ui.components.ClearImeFocusOnDispose
import com.unideck.app.ui.components.SheetImeContainer
import com.unideck.app.ui.components.bringIntoViewOnFocusWithMargin
import com.unideck.app.backup.BackupManager
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.domain.SyllabusCodec
import com.unideck.app.domain.SyllabusExamTag
import com.unideck.app.domain.SyllabusMasteryState
import com.unideck.app.domain.SyllabusModule
import com.unideck.app.domain.SyllabusProgressCalculator
import com.unideck.app.domain.SyllabusProgressMode
import com.unideck.app.domain.SyllabusProgressResult
import com.unideck.app.domain.SyllabusTopic
import com.unideck.app.ui.components.isValidSpotlightBounds
import com.unideck.app.ui.components.rememberUniDeckHaptics
import com.unideck.app.ui.components.safeSegment
import com.unideck.app.ui.components.spotlightScrimColor
import com.unideck.app.ui.theme.LocalUniDeckColors
import com.unideck.app.ui.theme.TABULAR_NUMS
import kotlinx.coroutines.launch
import java.util.UUID

enum class SyllabusScopeFilter(val label: String, val tag: SyllabusExamTag?) {
    ALL("All", null),
    MID_SEM("Mid-Sem", SyllabusExamTag.MID_SEM),
    END_SEM("End-Sem", SyllabusExamTag.END_SEM),
    QUIZ_1("Quiz I", SyllabusExamTag.QUIZ_1),
    QUIZ_2("Quiz II", SyllabusExamTag.QUIZ_2),
    ASSIGNMENT("Assignment", SyllabusExamTag.ASSIGNMENT),
    VIVA_LAB("Viva / Lab", SyllabusExamTag.VIVA_LAB)
}

class SyllabusTabController(
    var showAddEditSheet: Boolean = false,
    var editingModule: SyllabusModule? = null,
    var showPasteParseSheet: Boolean = false,
    var pendingPdfModuleId: String? = null
)

@Composable
fun rememberSyllabusTabController(): SyllabusTabStateHolder {
    return remember { SyllabusTabStateHolder() }
}

class SyllabusTabStateHolder {
    var scopeFilter by mutableStateOf(SyllabusScopeFilter.ALL)
    var cramMode by mutableStateOf(false)
    var expandedModuleIds by mutableStateOf<Set<String>>(emptySet())
    var collapsedModuleIds by mutableStateOf<Set<String>>(emptySet())
    var showAddEditSheet by mutableStateOf(false)
    var editingModule by mutableStateOf<SyllabusModule?>(null)
    var showPasteParseSheet by mutableStateOf(false)
    var pendingPdfModuleId by mutableStateOf<String?>(null)
    var recentlyCompletedModuleId by mutableStateOf<String?>(null)
    var courseMasteryConfettiBurstId by mutableStateOf(0)

    fun isExpanded(moduleId: String, index: Int): Boolean {
        if (moduleId in collapsedModuleIds) return false
        if (moduleId in expandedModuleIds) return true
        return index == 0
    }

    fun toggleExpanded(moduleId: String, currentlyExpanded: Boolean) {
        if (currentlyExpanded) {
            expandedModuleIds = expandedModuleIds - moduleId
            collapsedModuleIds = collapsedModuleIds + moduleId
        } else {
            collapsedModuleIds = collapsedModuleIds - moduleId
            expandedModuleIds = expandedModuleIds + moduleId
        }
    }
}

fun LazyListScope.syllabusTabItems(
    course: CourseEntity,
    modules: List<SyllabusModule>,
    state: SyllabusTabStateHolder,
    isReadOnly: Boolean,
    progressMode: SyllabusProgressMode = SyllabusProgressMode.EQUAL_MODULE,
    onUpdateModules: (List<SyllabusModule>) -> Unit,
    onShareAsText: () -> Unit,
    onAttachPdf: (String) -> Unit,
    onOpenPdf: (String) -> Unit,
    onAutoParseBoundsChanged: (Rect) -> Unit = {},
    onActionRowBoundsChanged: (Rect) -> Unit = {},
    onExamScopeBoundsChanged: (Rect) -> Unit = {},
    onCramModeBoundsChanged: (Rect) -> Unit = {},
    onCramModeTap: (() -> Unit)? = null
) {
    // 1. Top Action Row
    item(key = "syllabus_action_row") {
        SyllabusTopActionRow(
            hasModules = modules.isNotEmpty(),
            isReadOnly = isReadOnly,
            onAddModule = {
                state.editingModule = null
                state.showAddEditSheet = true
            },
            onPasteAndParse = {
                state.showPasteParseSheet = true
            },
            onShareAsText = onShareAsText,
            onAutoParseBoundsChanged = onAutoParseBoundsChanged,
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .onGloballyPositioned { coords ->
                    onActionRowBoundsChanged(coords.boundsInRoot())
                }
        )
    }

    // 2. Filter & Focus Row (Exam Scope + Cram Mode)
    if (modules.isNotEmpty()) {
        item(key = "syllabus_filter_row") {
            val showLateNightCramCaption = state.cramMode && isLateNightCramWindow()
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SyllabusFilterRow(
                    selectedScope = state.scopeFilter,
                    cramMode = state.cramMode,
                    onSelectScope = { state.scopeFilter = it },
                    onToggleCramMode = { onCramModeTap?.invoke() ?: run { state.cramMode = !state.cramMode } },
                    onExamScopeBoundsChanged = onExamScopeBoundsChanged,
                    onCramModeBoundsChanged = onCramModeBoundsChanged
                )
                AnimatedVisibility(
                    visible = showLateNightCramCaption,
                    enter = fadeIn(tween(220)) + expandVertically(tween(220)),
                    exit = fadeOut(tween(180)) + shrinkVertically(tween(180))
                ) {
                    Text(
                        text = "Late night grind. Drink some water.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                        modifier = Modifier
                            .padding(horizontal = 20.dp)
                            .testTag("syllabus_late_night_cram_caption")
                    )
                }
            }
        }
    }

    val filteredModules = modules.filter { module ->
        state.scopeFilter.tag == null || state.scopeFilter.tag in module.examTags
    }
    val progressResult = SyllabusProgressCalculator.calculate(
        modules = filteredModules,
        mode = progressMode
    )

    if (progressResult.totalModules > 0) {
        item(key = "syllabus_wavy_progress_strip") {
            val scopeLabel = if (state.scopeFilter == SyllabusScopeFilter.ALL) {
                "All Syllabus"
            } else {
                state.scopeFilter.label
            }
            SyllabusProgressStrip(
                scopeLabel = scopeLabel,
                result = progressResult,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }

    if (modules.isEmpty()) {
        item(key = "syllabus_empty_state") {
            SyllabusEmptyStateCard(
                courseName = course.name,
                isReadOnly = isReadOnly,
                onAddModule = {
                    state.editingModule = null
                    state.showAddEditSheet = true
                },
                onPasteAndParse = {
                    state.showPasteParseSheet = true
                },
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    } else if (filteredModules.isEmpty()) {
        item(key = "syllabus_filtered_empty") {
            val cs = MaterialTheme.colorScheme
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cs.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "No ${state.scopeFilter.label} modules",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface
                    )
                    Text(
                        text = "Switch back to All or tag a module with ${state.scopeFilter.label}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        }
    } else {
        items(
            items = filteredModules,
            key = { "syllabus_mod_${it.id}" },
            contentType = { "syllabus_module_card" }
        ) { module ->
            val modIndex = filteredModules.indexOf(module)
            val expanded = state.isExpanded(module.id, modIndex)
            SyllabusModuleCard(
                module = module,
                moduleIndex = modules.indexOf(module).coerceAtLeast(0),
                isExpanded = expanded,
                cramMode = state.cramMode,
                isReadOnly = isReadOnly,
                celebrateTrigger = state.recentlyCompletedModuleId == module.id,
                onToggleExpand = { state.toggleExpanded(module.id, expanded) },
                onEditModule = {
                    state.editingModule = module
                    state.showAddEditSheet = true
                },
                onAttachPdf = { onAttachPdf(module.id) },
                onOpenPdf = { uri -> onOpenPdf(uri) },
                onRemovePdf = {
                    onUpdateModules(
                        modules.map { if (it.id == module.id) it.copy(localPdfUri = null) else it }
                    )
                },
                onCycleTopicState = { topicId ->
                    val beforeMastered = module.topics.count { it.masteryState == SyllabusMasteryState.MASTERED }
                    val totalCourseTopics = modules.sumOf { it.topics.size }
                    val beforeCourseMastered = modules.sumOf { mod ->
                        mod.topics.count { it.masteryState == SyllabusMasteryState.MASTERED }
                    }
                    val updatedTopics = module.topics.map { topic ->
                        if (topic.id == topicId) {
                            topic.copy(masteryState = topic.masteryState.next())
                        } else {
                            topic
                        }
                    }
                    val afterMastered = updatedTopics.count { it.masteryState == SyllabusMasteryState.MASTERED }
                    if (updatedTopics.isNotEmpty() &&
                        beforeMastered < updatedTopics.size &&
                        afterMastered == updatedTopics.size
                    ) {
                        state.recentlyCompletedModuleId = module.id
                    }
                    val updatedModules = modules.map {
                        if (it.id == module.id) it.copy(topics = updatedTopics) else it
                    }
                    val afterCourseMastered = updatedModules.sumOf { mod ->
                        mod.topics.count { it.masteryState == SyllabusMasteryState.MASTERED }
                    }
                    if (totalCourseTopics > 0 &&
                        beforeCourseMastered < totalCourseTopics &&
                        afterCourseMastered == totalCourseTopics
                    ) {
                        state.courseMasteryConfettiBurstId += 1
                    }
                    onUpdateModules(updatedModules)
                },
                onToggleImportant = { topicId ->
                    val updatedTopics = module.topics.map { topic ->
                        if (topic.id == topicId) topic.copy(isImportant = !topic.isImportant) else topic
                    }
                    onUpdateModules(
                        modules.map { if (it.id == module.id) it.copy(topics = updatedTopics) else it }
                    )
                },
                onAddTopic = { text ->
                    val trimmed = text.trim()
                    if (trimmed.isNotEmpty()) {
                        val newTopic = SyllabusTopic(
                            id = UUID.randomUUID().toString(),
                            text = trimmed
                        )
                        onUpdateModules(
                            modules.map {
                                if (it.id == module.id) it.copy(topics = it.topics + newTopic) else it
                            }
                        )
                    }
                },
                onDeleteTopic = { topicId ->
                    onUpdateModules(
                        modules.map {
                            if (it.id == module.id) {
                                it.copy(topics = it.topics.filterNot { t -> t.id == topicId })
                            } else {
                                it
                            }
                        }
                    )
                },
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}

@Composable
fun SyllabusTabOverlays(
    course: CourseEntity,
    modules: List<SyllabusModule>,
    state: SyllabusTabStateHolder,
    snackbarHostState: SnackbarHostState?,
    onUpdateModules: (List<SyllabusModule>) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val targetModuleId = state.pendingPdfModuleId
        state.pendingPdfModuleId = null
        if (uri != null && targetModuleId != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onUpdateModules(
                modules.map { mod ->
                    if (mod.id == targetModuleId) mod.copy(localPdfUri = uri.toString()) else mod
                }
            )
        }
    }

    // Store launcher trigger via composition-local callback? No, we expose a helper or handle via state:
    LaunchedEffect(state.pendingPdfModuleId) {
        if (state.pendingPdfModuleId != null) {
            pdfPickerLauncher.launch(arrayOf("application/pdf"))
        }
    }

    if (state.showAddEditSheet) {
        AddEditSyllabusModuleSheet(
            existingModule = state.editingModule,
            nextModuleNumber = modules.size + 1,
            onDismiss = {
                state.showAddEditSheet = false
                state.editingModule = null
            },
            onSave = { saved ->
                val exists = modules.any { it.id == saved.id }
                val updated = if (exists) {
                    modules.map { if (it.id == saved.id) saved else it }
                } else {
                    modules + saved
                }
                state.collapsedModuleIds = state.collapsedModuleIds - saved.id
                state.expandedModuleIds = state.expandedModuleIds + saved.id
                onUpdateModules(updated)
                state.showAddEditSheet = false
                state.editingModule = null
            },
            onDelete = state.editingModule?.let { target ->
                {
                    onUpdateModules(modules.filterNot { it.id == target.id })
                    state.showAddEditSheet = false
                    state.editingModule = null
                }
            }
        )
    }

    if (state.showPasteParseSheet) {
        PasteAndParseSyllabusSheet(
            hasExistingModules = modules.isNotEmpty(),
            onDismiss = { state.showPasteParseSheet = false },
            onImport = { parsedModules, replaceExisting ->
                val updated = if (replaceExisting) parsedModules else modules + parsedModules
                val firstId = parsedModules.firstOrNull()?.id
                if (firstId != null) {
                    state.collapsedModuleIds = state.collapsedModuleIds - firstId
                    state.expandedModuleIds = state.expandedModuleIds + firstId
                }
                onUpdateModules(updated)
                state.showPasteParseSheet = false
                scope.launch {
                    snackbarHostState?.showSnackbar(
                        "Imported ${parsedModules.size} modules (${parsedModules.sumOf { it.topics.size }} topics)"
                    )
                }
            }
        )
    }
}

fun shareSyllabusPlainText(
    context: Context,
    course: CourseEntity,
    modules: List<SyllabusModule>,
    progressMode: SyllabusProgressMode = SyllabusProgressMode.EQUAL_MODULE
) {
    val plainText = SyllabusCodec.formatAsPlainText(course, modules, progressMode)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "${course.code} Syllabus")
        putExtra(Intent.EXTRA_TEXT, plainText)
    }
    context.startActivity(Intent.createChooser(intent, "Share Syllabus as Text"))
}

fun openLocalSyllabusPdf(
    context: Context,
    uriString: String,
    onError: (String) -> Unit
) {
    val uri = runCatching { Uri.parse(uriString) }.getOrNull()
    if (uri == null) {
        onError("Invalid PDF link")
        return
    }
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/pdf")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Open PDF"))
    }.onFailure {
        onError("No PDF viewer app found or permission expired")
    }
}

@Composable
private fun SyllabusTopActionRow(
    hasModules: Boolean,
    isReadOnly: Boolean,
    onAddModule: () -> Unit,
    onPasteAndParse: () -> Unit,
    onShareAsText: () -> Unit,
    onAutoParseBoundsChanged: (Rect) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()
    val actionShape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!isReadOnly) {
            FilledTonalButton(
                onClick = {
                    haptics.tick()
                    onAddModule()
                },
                shape = actionShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("syllabus_add_module_btn")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Add Module",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            FilledTonalButton(
                onClick = {
                    haptics.tick()
                    onPasteAndParse()
                },
                shape = actionShape,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = cs.tertiaryContainer,
                    contentColor = cs.onTertiaryContainer
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .onGloballyPositioned { coords ->
                        onAutoParseBoundsChanged(coords.boundsInRoot())
                    }
                    .testTag("syllabus_paste_parse_btn")
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Auto-Parse",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Surface(
            onClick = {
                haptics.tick()
                onShareAsText()
            },
            enabled = hasModules,
            shape = actionShape,
            color = if (hasModules) cs.surfaceContainerHigh else cs.surfaceContainerLow,
            modifier = (if (isReadOnly) Modifier.height(48.dp) else Modifier.size(48.dp))
                .testTag("syllabus_share_text_btn")
        ) {
            if (isReadOnly) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Share as Text",
                        tint = if (hasModules) cs.primary else cs.onSurfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Share as Text",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (hasModules) cs.onSurface else cs.onSurfaceVariant.copy(alpha = 0.45f),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Share as Text",
                        tint = if (hasModules) cs.primary else cs.onSurfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SyllabusFilterRow(
    selectedScope: SyllabusScopeFilter,
    cramMode: Boolean,
    onSelectScope: (SyllabusScopeFilter) -> Unit,
    onToggleCramMode: () -> Unit,
    onExamScopeBoundsChanged: (Rect) -> Unit = {},
    onCramModeBoundsChanged: (Rect) -> Unit = {}
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.onGloballyPositioned { coords ->
            onExamScopeBoundsChanged(coords.boundsInRoot())
        }
    ) {
        items(SyllabusScopeFilter.entries, key = { it.name }) { filter ->
            val selected = selectedScope == filter
            FilterChip(
                selected = selected,
                onClick = {
                    haptics.tick()
                    onSelectScope(filter)
                },
                label = {
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            )
        }
        item(key = "cram_mode_chip") {
            FilterChip(
                selected = cramMode,
                onClick = {
                    haptics.tick()
                    onToggleCramMode()
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = {
                    Text(
                        text = "Cram Mode",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (cramMode) FontWeight.ExtraBold else FontWeight.SemiBold
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = cs.errorContainer,
                    selectedLabelColor = cs.onErrorContainer,
                    selectedLeadingIconColor = cs.onErrorContainer
                ),
                modifier = Modifier
                    .onGloballyPositioned { coords ->
                        onCramModeBoundsChanged(coords.boundsInRoot())
                    }
                    .testTag("syllabus_cram_mode_chip")
            )
        }
    }
}

@Composable
fun SyllabusProgressStrip(
    scopeLabel: String,
    result: SyllabusProgressResult,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalUniDeckColors.current
    val accentColor by animateColorAsState(
        targetValue = if (result.isComplete) ext.safe else cs.primary,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "syllabus_progress_strip_color"
    )
    val moduleWord = if (result.totalModules == 1) "module" else "modules"
    val summaryText = "$scopeLabel - ${result.completedModules}/${result.totalModules} $moduleWord complete"

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (result.isComplete) {
                ext.safe.copy(alpha = 0.35f)
            } else {
                cs.outlineVariant.copy(alpha = 0.28f)
            }
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("syllabus_progress_strip")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = summaryText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = TABULAR_NUMS
                    ),
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                if (result.isComplete) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ext.safe.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Complete",
                                tint = ext.safe,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "100%",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = TABULAR_NUMS
                                ),
                                color = ext.safe,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                } else {
                    Text(
                        text = "${result.percent}%",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = accentColor,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            WavySyllabusProgressBar(
                progress = result.fraction,
                isComplete = result.isComplete,
                activeColor = accentColor
            )
        }
    }
}

@Composable
fun WavySyllabusProgressBar(
    progress: Float,
    isComplete: Boolean,
    modifier: Modifier = Modifier,
    activeColor: Color = if (isComplete) LocalUniDeckColors.current.safe else MaterialTheme.colorScheme.primary,
    trackColor: Color = activeColor.copy(alpha = 0.22f)
) {
    val context = LocalContext.current
    val clampedProgress = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clampedProgress,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "wavy_syllabus_progress"
    )
    val shouldWave = clampedProgress > 0f && !isComplete
    val targetAmplitudeDp = if (shouldWave) 3f else 0f
    val currentAmplitudeDp by animateFloatAsState(
        targetValue = targetAmplitudeDp,
        animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
        label = "wavy_syllabus_amplitude"
    )

    val animatorScale = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        }.getOrDefault(1f)
    }
    val reduceMotion = animatorScale == 0f
    val shouldAnimatePhase = shouldWave && !reduceMotion

    val phase = if (shouldAnimatePhase) {
        val infiniteTransition = rememberInfiniteTransition(label = "wavy_syllabus_phase_transition")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wavy_syllabus_phase"
        ).value
    } else {
        0f
    }

    val wavePath = remember { Path() }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(12.dp)
            .testTag("wavy_syllabus_progress_bar")
    ) {
        val strokeWidthPx = 3.5.dp.toPx()
        val halfStrokePx = strokeWidthPx / 2f
        val wavelengthPx = 34.dp.toPx()
        val stepPx = 2.dp.toPx().coerceAtLeast(1f)
        val gapPx = 6.dp.toPx()
        val stopDotRadiusPx = 2.dp.toPx() // 4.dp diameter
        val centerY = size.height / 2f
        val startX = halfStrokePx
        val endX = (size.width - halfStrokePx).coerceAtLeast(startX)
        val usableWidth = (endX - startX).coerceAtLeast(0f)

        if (usableWidth <= 0f) return@Canvas

        val amplitudePx = currentAmplitudeDp.dp.toPx()
            .coerceAtMost((size.height / 2f - halfStrokePx).coerceAtLeast(0f))
        val activeEndX = (startX + usableWidth * animatedProgress).coerceIn(startX, endX)

        // Draw active wavy segment
        if (animatedProgress > 0f && activeEndX > startX) {
            wavePath.reset()
            var x = startX
            val firstY = centerY + sin((x / wavelengthPx) * (2.0 * PI) + phase).toFloat() * amplitudePx
            wavePath.moveTo(x, firstY)
            while (x < activeEndX) {
                val nextX = (x + stepPx).coerceAtMost(activeEndX)
                val y = centerY + sin((nextX / wavelengthPx) * (2.0 * PI) + phase).toFloat() * amplitudePx
                wavePath.lineTo(nextX, y)
                x = nextX
            }
            drawPath(
                path = wavePath,
                color = activeColor,
                style = Stroke(
                    width = strokeWidthPx,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }

        // Draw flat remaining track with a 6.dp gap (if progress > 0)
        val trackStartX = if (animatedProgress > 0f) {
            (activeEndX + gapPx).coerceAtMost(endX)
        } else {
            startX
        }
        val trackEndX = if (!isComplete) {
            (endX - stopDotRadiusPx * 2f).coerceAtLeast(trackStartX)
        } else {
            endX
        }
        if (trackEndX > trackStartX + halfStrokePx) {
            drawLine(
                color = trackColor,
                start = Offset(trackStartX, centerY),
                end = Offset(trackEndX, centerY),
                strokeWidth = strokeWidthPx,
                cap = StrokeCap.Round
            )
        }

        // Stop indicator dot at the far right edge when not complete
        if (!isComplete) {
            drawCircle(
                color = activeColor,
                radius = stopDotRadiusPx,
                center = Offset(endX - stopDotRadiusPx, centerY)
            )
        }
    }
}

@Composable
private fun SyllabusEmptyStateCard(
    courseName: String,
    isReadOnly: Boolean,
    onAddModule: () -> Unit,
    onPasteAndParse: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.35f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = cs.primaryContainer,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.MenuBook,
                        contentDescription = null,
                        tint = cs.onPrimaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Text(
                text = "No syllabus added yet",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = cs.onSurface
            )
            Text(
                text = if (isReadOnly) {
                    "No syllabus modules were recorded for $courseName."
                } else {
                    "Add modules manually or paste your college syllabus text to auto-split into trackable topics."
                },
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
            if (!isReadOnly) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onAddModule,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Add Module", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onPasteAndParse,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Paste & Parse", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun SyllabusModuleCard(
    module: SyllabusModule,
    moduleIndex: Int,
    isExpanded: Boolean,
    cramMode: Boolean,
    isReadOnly: Boolean,
    celebrateTrigger: Boolean,
    onToggleExpand: () -> Unit,
    onEditModule: () -> Unit,
    onAttachPdf: () -> Unit,
    onOpenPdf: (String) -> Unit,
    onRemovePdf: () -> Unit,
    onCycleTopicState: (String) -> Unit,
    onToggleImportant: (String) -> Unit,
    onAddTopic: (String) -> Unit,
    onDeleteTopic: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalUniDeckColors.current
    val context = LocalContext.current
    val haptics = rememberUniDeckHaptics()

    val totalCount = module.topics.size
    val masteredCount = module.topics.count { it.masteryState == SyllabusMasteryState.MASTERED }
    val targetProgress = if (totalCount == 0) 0f else masteredCount.toFloat() / totalCount.toFloat()
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "module_progress_${module.id}"
    )

    val bounceScale = remember { Animatable(1f) }
    LaunchedEffect(celebrateTrigger, masteredCount, totalCount) {
        if (celebrateTrigger && totalCount > 0 && masteredCount == totalCount) {
            haptics.confirm()
            bounceScale.animateTo(
                targetValue = 1.035f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
            bounceScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
    }

    val isAllMastered = totalCount > 0 && masteredCount == totalCount
    val visibleTopics = remember(module.topics, cramMode) {
        val base = if (cramMode) {
            module.topics.filter { it.masteryState != SyllabusMasteryState.MASTERED }
        } else {
            module.topics
        }
        base.sortedByDescending { it.isImportant }
    }

    var newTopicText by remember(module.id) { mutableStateOf("") }
    var showInlineAddTopic by remember(module.id) { mutableStateOf(false) }

    val pdfDisplayName = remember(module.localPdfUri) {
        module.localPdfUri?.let { raw ->
            runCatching { BackupManager.resolveFileDisplayName(context, Uri.parse(raw)) }.getOrNull()
                ?: "Attached PDF"
        }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (isAllMastered) ext.safe.copy(alpha = 0.08f) else cs.surfaceContainerLow,
        border = BorderStroke(
            width = if (isAllMastered) 1.5.dp else 1.dp,
            color = if (isAllMastered) ext.safe.copy(alpha = 0.45f) else cs.outlineVariant.copy(alpha = 0.35f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = bounceScale.value
                scaleY = bounceScale.value
            }
            .testTag("syllabus_module_card_${module.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Module Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        haptics.tick()
                        onToggleExpand()
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Progress Ring
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(40.dp)
                ) {
                    CircularProgressIndicator(
                        progress = { 1f },
                        modifier = Modifier.size(40.dp),
                        color = cs.surfaceContainerHighest,
                        strokeWidth = 4.dp
                    )
                    CircularProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier.size(40.dp),
                        color = if (isAllMastered) ext.safe else cs.primary,
                        strokeWidth = 4.dp,
                        strokeCap = StrokeCap.Round
                    )
                    Text(
                        text = if (totalCount == 0) "M${moduleIndex + 1}" else "$masteredCount/$totalCount",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.sp,
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = if (isAllMastered) ext.safe else cs.onSurface
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = module.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = cs.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (module.examTags.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            module.examTags.forEach { tag ->
                                ExamTagPill(tag = tag)
                            }
                        }
                    }

                    val note = module.note?.trim()
                    if (!note.isNullOrBlank()) {
                        Text(
                            text = note,
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (pdfDisplayName != null && module.localPdfUri != null) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = cs.secondaryContainer.copy(alpha = 0.7f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    haptics.tick()
                                    onOpenPdf(module.localPdfUri)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PictureAsPdf,
                                    contentDescription = "Open PDF",
                                    tint = cs.onSecondaryContainer,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = pdfDisplayName,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onSecondaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (!isReadOnly) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Remove PDF",
                                        tint = cs.onSecondaryContainer.copy(alpha = 0.75f),
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clickable {
                                                haptics.tick()
                                                onRemovePdf()
                                            }
                                    )
                                }
                            }
                        }
                    }
                }

                if (!isReadOnly) {
                    IconButton(
                        onClick = {
                            haptics.tick()
                            onEditModule()
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Edit Module",
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                val chevronRotation by animateFloatAsState(
                    targetValue = if (isExpanded) 180f else 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "moduleChevronRotation"
                )
                Icon(
                    imageVector = Icons.Filled.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse" else "Expand",
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.graphicsLayer { rotationZ = chevronRotation }
                )
            }

            // Expanded Topics Section
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.25f))

                    if (visibleTopics.isEmpty()) {
                        Text(
                            text = if (cramMode && totalCount > 0) {
                                "All topics in this module are mastered!"
                            } else {
                                "No topics yet."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (cramMode && totalCount > 0) ext.safe else cs.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    } else {
                        Column(
                            modifier = Modifier.padding(vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            visibleTopics.forEach { topic ->
                                SyllabusTopicRow(
                                    topic = topic,
                                    isReadOnly = isReadOnly,
                                    onCycleState = {
                                        if (topic.masteryState == SyllabusMasteryState.IN_PROGRESS) {
                                            haptics.confirm()
                                        } else {
                                            haptics.tick()
                                        }
                                        onCycleTopicState(topic.id)
                                    },
                                    onToggleImportant = {
                                        haptics.tick()
                                        onToggleImportant(topic.id)
                                    },
                                    onDelete = {
                                        haptics.tick()
                                        onDeleteTopic(topic.id)
                                    }
                                )
                            }
                        }
                    }

                    if (!isReadOnly) {
                        if (showInlineAddTopic) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = newTopicText,
                                    onValueChange = { newTopicText = it },
                                    placeholder = { Text("Add topic...") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            if (newTopicText.isNotBlank()) {
                                                onAddTopic(newTopicText)
                                                newTopicText = ""
                                            }
                                        }
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .bringIntoViewOnFocusWithMargin(32.dp)
                                )
                                FilledTonalButton(
                                    onClick = {
                                        if (newTopicText.isNotBlank()) {
                                            haptics.tick()
                                            onAddTopic(newTopicText)
                                            newTopicText = ""
                                        } else {
                                            showInlineAddTopic = false
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(if (newTopicText.isNotBlank()) "Add" else "Done")
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = {
                                        haptics.tick()
                                        showInlineAddTopic = true
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Add topic", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                }

                                if (module.localPdfUri == null) {
                                    TextButton(
                                        onClick = {
                                            haptics.tick()
                                            onAttachPdf()
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AttachFile,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Attach PDF", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExamTagPill(tag: SyllabusExamTag) {
    val cs = MaterialTheme.colorScheme
    val (bg, fg) = when (tag) {
        SyllabusExamTag.MID_SEM -> cs.primaryContainer to cs.onPrimaryContainer
        SyllabusExamTag.END_SEM -> cs.tertiaryContainer to cs.onTertiaryContainer
        SyllabusExamTag.QUIZ_1 -> cs.secondaryContainer to cs.onSecondaryContainer
        SyllabusExamTag.QUIZ_2 -> cs.secondaryContainer.copy(alpha = 0.78f) to cs.onSecondaryContainer
        SyllabusExamTag.ASSIGNMENT -> cs.surfaceContainerHighest to cs.onSurface
        SyllabusExamTag.VIVA_LAB -> cs.primaryContainer.copy(alpha = 0.78f) to cs.onPrimaryContainer
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg
    ) {
        Text(
            text = tag.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 10.sp
            ),
            color = fg,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun SyllabusTopicRow(
    topic: SyllabusTopic,
    isReadOnly: Boolean,
    onCycleState: () -> Unit,
    onToggleImportant: () -> Unit,
    onDelete: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalUniDeckColors.current
    val amberAccent = Color(0xFFF59E0B)

    val rowBg by animateColorAsState(
        targetValue = when {
            topic.isImportant && topic.masteryState != SyllabusMasteryState.MASTERED ->
                amberAccent.copy(alpha = 0.08f)
            topic.masteryState == SyllabusMasteryState.IN_PROGRESS ->
                amberAccent.copy(alpha = 0.06f)
            else -> Color.Transparent
        },
        label = "topic_bg_${topic.id}"
    )

    val (stateIcon, stateTint) = when (topic.masteryState) {
        SyllabusMasteryState.NOT_STARTED -> Icons.Filled.RadioButtonUnchecked to cs.outline
        SyllabusMasteryState.IN_PROGRESS -> Icons.Filled.Timelapse to amberAccent
        SyllabusMasteryState.MASTERED -> Icons.Filled.CheckCircle to ext.safe
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(rowBg)
            .clickable(enabled = !isReadOnly) { onCycleState() }
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = stateIcon,
            contentDescription = topic.masteryState.label,
            tint = stateTint,
            modifier = Modifier.size(20.dp)
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = topic.text,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (topic.isImportant) FontWeight.Bold else FontWeight.Medium,
                    textDecoration = if (topic.masteryState == SyllabusMasteryState.MASTERED) {
                        TextDecoration.LineThrough
                    } else {
                        TextDecoration.None
                    }
                ),
                color = if (topic.masteryState == SyllabusMasteryState.MASTERED) {
                    cs.onSurfaceVariant.copy(alpha = 0.7f)
                } else {
                    cs.onSurface
                }
            )
            if (topic.masteryState == SyllabusMasteryState.IN_PROGRESS) {
                Text(
                    text = "In Progress",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    ),
                    color = amberAccent
                )
            }
        }

        if (!isReadOnly) {
            IconButton(
                onClick = onToggleImportant,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = if (topic.isImportant) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    contentDescription = if (topic.isImportant) "Remove priority" else "Mark important",
                    tint = if (topic.isImportant) amberAccent else cs.onSurfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(26.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Delete topic",
                    tint = cs.onSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.size(15.dp)
                )
            }
        } else if (topic.isImportant) {
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = "Important",
                tint = amberAccent,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddEditSyllabusModuleSheet(
    existingModule: SyllabusModule?,
    nextModuleNumber: Int,
    onDismiss: () -> Unit,
    onSave: (SyllabusModule) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(existingModule?.id) {
        mutableStateOf(existingModule?.title ?: "")
    }
    var examTags by remember(existingModule?.id) {
        mutableStateOf(existingModule?.examTags?.toSet() ?: emptySet())
    }
    var note by remember(existingModule?.id) {
        mutableStateOf(existingModule?.note ?: "")
    }
    var topicsText by remember(existingModule?.id) {
        mutableStateOf(
            existingModule?.topics?.joinToString("\n") { it.text }.orEmpty()
        )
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
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existingModule == null) "Add Module" else "Edit Module",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = cs.onSurface
                )
                if (onDelete != null) {
                    IconButton(onClick = {
                        haptics.tick()
                        onDelete()
                    }) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete Module",
                            tint = cs.error
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Module Title") },
                placeholder = { Text("e.g. Process Synchronization") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewOnFocusWithMargin(32.dp)
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Exam Scope (select all that apply)",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface
                    )
                    if (examTags.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                haptics.tick()
                                examTags = emptySet()
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text("Clear", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SyllabusExamTag.entries.forEach { tag ->
                        val selected = tag in examTags
                        FilterChip(
                            selected = selected,
                            onClick = {
                                haptics.tick()
                                examTags = if (selected) examTags - tag else examTags + tag
                            },
                            label = { Text(tag.label) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Quick 1-Line Note (optional)") },
                placeholder = { Text("e.g. Focus on Banker's Algorithm numericals") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewOnFocusWithMargin(32.dp)
            )

            OutlinedTextField(
                value = topicsText,
                onValueChange = { topicsText = it },
                label = { Text("Topics (one per line)") },
                placeholder = { Text("Mutex & Semaphores\nDeadlocks\nBanker's Algorithm") },
                minLines = 4,
                maxLines = 8,
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewOnFocusWithMargin(32.dp)
            )

            Button(
                onClick = {
                    haptics.confirm()
                    val cleanTitle = title.trim().ifBlank { "Module $nextModuleNumber" }
                    val existingByText = existingModule?.topics?.associateBy { it.text.trim().lowercase() }.orEmpty()
                    val newTopics = topicsText.lines()
                        .map { it.trim().trimStart('-', '•', '*', ' ') }
                        .filter { it.isNotEmpty() }
                        .map { line ->
                            existingByText[line.lowercase()]?.copy(text = line)
                                ?: SyllabusTopic(id = UUID.randomUUID().toString(), text = line)
                        }
                    val saved = SyllabusModule(
                        id = existingModule?.id ?: UUID.randomUUID().toString(),
                        title = cleanTitle,
                        examTags = SyllabusExamTag.entries.filter { it in examTags },
                        note = note.trim().takeIf { it.isNotEmpty() },
                        localPdfUri = existingModule?.localPdfUri,
                        topics = newTopics
                    )
                    onSave(saved)
                },
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    text = if (existingModule == null) "Save Module" else "Update Module",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                )
            }
            }
        }
    }
}

const val UNIDECK_AI_SYLLABUS_PROMPT = """Extract the course syllabus from my attached syllabus PDF, image, or notes. Return ONLY a single ```text code block in UniDeck's exact format, with NO text before or after it:

```text
[Module 1] Module Title Example
- Topic 1
- Topic 2
(Optional tags: Mid-Sem, End-Sem, Quiz I, Quiz II, Assignment, Viva / Lab)

[Module 2] Next Module Title
- Topic 1
- Topic 2
```

Rules:
- Preserve exact module numbering and concise topic lines starting with "- ".
- Do not invent topics that are not in the source material.
- Keep module titles clean and omit empty/filler lines."""

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PasteAndParseSyllabusSheet(
    hasExistingModules: Boolean,
    onDismiss: () -> Unit,
    onImport: (List<SyllabusModule>, replaceExisting: Boolean) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val haptics = rememberUniDeckHaptics()
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var rawText by remember { mutableStateOf("") }
    var replaceExisting by remember { mutableStateOf(false) }
    var promptCopied by remember { mutableStateOf(false) }
    var showPromptPreview by remember { mutableStateOf(false) }

    LaunchedEffect(promptCopied) {
        if (promptCopied) {
            delay(1800L)
            promptCopied = false
        }
    }

    val parsedPreview = remember(rawText) {
        SyllabusCodec.parseRawText(rawText)
    }
    val totalTopics = remember(parsedPreview) {
        parsedPreview.sumOf { it.topics.size }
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
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            Text(
                text = "Paste & Auto-Parse Syllabus",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = cs.onSurface
            )
            Text(
                text = "Supports UniDeck's [Module 1] Title / - Topic format as well as copied college syllabi (Module 1:, Unit I:, bullet lists).",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceContainer,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (promptCopied) "AI Prompt Copied" else "AI Prompt Helper",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = cs.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = {
                                haptics.tick()
                                showPromptPreview = !showPromptPreview
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("syllabus_toggle_ai_prompt_preview_btn")
                        ) {
                            Text(
                                text = if (showPromptPreview) "Hide" else "Preview",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                softWrap = false
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Icon(
                                imageVector = if (showPromptPreview) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = cs.surfaceContainerHigh,
                            modifier = Modifier.size(34.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(UNIDECK_AI_SYLLABUS_PROMPT))
                                    haptics.confirm()
                                    promptCopied = true
                                },
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("syllabus_copy_ai_prompt_btn")
                            ) {
                                AnimatedContent(
                                    targetState = promptCopied,
                                    transitionSpec = {
                                        (fadeIn(tween(150)) + scaleIn(initialScale = 0.8f)) togetherWith
                                            (fadeOut(tween(120)) + scaleOut(targetScale = 0.8f))
                                    },
                                    label = "syllabusPromptCopyIcon"
                                ) { isCopied ->
                                    Icon(
                                        imageVector = if (isCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                        contentDescription = if (isCopied) "Prompt copied" else "Copy AI syllabus prompt",
                                        tint = if (isCopied) cs.primary else cs.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = "Copy this prompt, run it on your syllabus PDF or image in any AI app, and paste the formatted text below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    AnimatedVisibility(visible = showPromptPreview) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = cs.surfaceContainerLowest,
                            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = UNIDECK_AI_SYLLABUS_PROMPT,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        lineHeight = 16.sp
                                    ),
                                    color = cs.onSurfaceVariant,
                                    textAlign = TextAlign.Start,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Syllabus text",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (rawText.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    haptics.tick()
                                    rawText = ""
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("syllabus_paste_clear_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear syllabus text",
                                    tint = cs.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                val pasted = runCatching { clipboard.getText()?.text }.getOrNull()
                                    ?.replace(Regex("[\\uFEFF\\u200B\\u200C\\u200D\\u2060]"), "")
                                if (!pasted.isNullOrBlank()) {
                                    haptics.tick()
                                    rawText = pasted
                                } else {
                                    android.widget.Toast.makeText(
                                        context,
                                        "Nothing to paste from clipboard",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("syllabus_paste_clipboard_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentPaste,
                                contentDescription = "Paste from clipboard",
                                tint = cs.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    label = { Text("Paste syllabus text here") },
                    placeholder = {
                        Text(
                            "[Module 1] Scheduling\n- FCFS & SJF\n- Round Robin\n\nUnit II: Memory Management\n• Paging & Segmentation"
                        )
                    },
                    minLines = 6,
                    maxLines = 12,
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocusWithMargin(32.dp)
                )
            }

            if (parsedPreview.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cs.primaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Detected ${parsedPreview.size} module(s) and $totalTopics topic(s).",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = cs.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            if (hasExistingModules) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !replaceExisting,
                        onClick = {
                            haptics.tick()
                            replaceExisting = false
                        },
                        label = { Text("Append to existing") }
                    )
                    FilterChip(
                        selected = replaceExisting,
                        onClick = {
                            haptics.tick()
                            replaceExisting = true
                        },
                        label = { Text("Replace existing") }
                    )
                }
            }

            Button(
                onClick = {
                    haptics.confirm()
                    onImport(parsedPreview, replaceExisting)
                },
                enabled = parsedPreview.isNotEmpty(),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    text = if (parsedPreview.isEmpty()) "Paste text to parse" else "Import ${parsedPreview.size} Module(s)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                )
            }
            }
        }
    }
}

private fun isLateNightCramWindow(now: LocalTime = LocalTime.now()): Boolean =
    !now.isBefore(LocalTime.of(2, 0)) && !now.isAfter(LocalTime.of(4, 30))

private enum class ConfettiBadgeShape {
    CLOVER, PENTAGON, STARBURST, CIRCLE
}

private data class ConfettiParticle(
    val startXFraction: Float,
    val velocityX: Float,
    val velocityY: Float,
    val gravity: Float,
    val sizeDp: Float,
    val initialRotation: Float,
    val rotationSpeed: Float,
    val shape: ConfettiBadgeShape,
    val colorSlot: Int
)

/**
 * Lightweight 1-shot (~1.4s) geometric confetti burst using UniDeck's badge shapes
 * (clovers, pentagons, starbursts, circles) tinted in active Material You colors.
 * Cleans itself up completely via [onFinished] so zero idle GPU/CPU overhead remains.
 */
@Composable
fun SyllabusGeometricConfettiOverlay(
    burstId: Int,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (burstId <= 0) return
    val cs = MaterialTheme.colorScheme
    val palette = remember(cs.primary, cs.secondary, cs.tertiary) {
        listOf(cs.primary, cs.secondary, cs.tertiary)
    }
    val particles = remember(burstId) {
        val rng = Random(burstId)
        val shapes = ConfettiBadgeShape.entries
        List(28) { idx ->
            val angle = rng.nextFloat() * PI.toFloat() * 0.9f + PI.toFloat() * 0.05f
            val speed = 0.35f + rng.nextFloat() * 0.55f
            ConfettiParticle(
                startXFraction = 0.2f + rng.nextFloat() * 0.6f,
                velocityX = cos(angle) * speed * (if (idx % 2 == 0) 1f else -1f),
                velocityY = -(0.55f + rng.nextFloat() * 0.55f),
                gravity = 1.35f + rng.nextFloat() * 0.45f,
                sizeDp = 9f + rng.nextFloat() * 7f,
                initialRotation = rng.nextFloat() * 360f,
                rotationSpeed = (rng.nextFloat() - 0.5f) * 420f,
                shape = shapes[idx % shapes.size],
                colorSlot = idx % 3
            )
        }
    }
    val progress = remember(burstId) { Animatable(0f) }
    val reusablePath = remember { Path() }

    LaunchedEffect(burstId) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1400, easing = FastOutSlowInEasing)
        )
        onFinished()
    }

    val t = progress.value
    val alpha = if (t < 0.72f) 1f else ((1f - t) / 0.28f).coerceIn(0f, 1f)

    Canvas(modifier = modifier) {
        if (alpha <= 0.01f) return@Canvas
        val w = size.width
        val h = size.height
        val originY = h * 0.36f
        for (p in particles) {
            val px = w * p.startXFraction + p.velocityX * w * 0.45f * t
            val py = originY + (p.velocityY * t + 0.5f * p.gravity * t * t) * h * 0.65f
            if (py < -40f || py > h + 40f) continue
            val radius = p.sizeDp.dp.toPx() * 0.5f
            val color = palette[p.colorSlot].copy(alpha = alpha * 0.92f)
            val rot = p.initialRotation + p.rotationSpeed * t
            val center = Offset(px, py)
            rotate(degrees = rot, pivot = center) {
                drawGeometricBadgeParticle(
                    shape = p.shape,
                    center = center,
                    radius = radius,
                    color = color,
                    path = reusablePath
                )
            }
        }
    }
}

private fun DrawScope.drawGeometricBadgeParticle(
    shape: ConfettiBadgeShape,
    center: Offset,
    radius: Float,
    color: Color,
    path: Path
) {
    when (shape) {
        ConfettiBadgeShape.CIRCLE -> {
            drawCircle(color = color, radius = radius, center = center)
        }
        ConfettiBadgeShape.CLOVER -> {
            val lobeOffset = radius * 0.45f
            val lobeRadius = radius * 0.55f
            drawCircle(color = color, radius = lobeRadius, center = Offset(center.x - lobeOffset, center.y))
            drawCircle(color = color, radius = lobeRadius, center = Offset(center.x + lobeOffset, center.y))
            drawCircle(color = color, radius = lobeRadius, center = Offset(center.x, center.y - lobeOffset))
            drawCircle(color = color, radius = lobeRadius, center = Offset(center.x, center.y + lobeOffset))
        }
        ConfettiBadgeShape.PENTAGON -> {
            buildRegularPolygonPath(path, center, radius, sides = 5, innerRadiusRatio = 1f)
            drawPath(path = path, color = color)
        }
        ConfettiBadgeShape.STARBURST -> {
            buildRegularPolygonPath(path, center, radius * 1.15f, sides = 16, innerRadiusRatio = 0.62f)
            drawPath(path = path, color = color)
        }
    }
}

private fun buildRegularPolygonPath(
    path: Path,
    center: Offset,
    outerRadius: Float,
    sides: Int,
    innerRadiusRatio: Float
) {
    path.reset()
    val step = (2.0 * PI) / sides
    val startAngle = -PI / 2.0
    for (i in 0 until sides) {
        val r = if (innerRadiusRatio < 0.99f && i % 2 == 1) outerRadius * innerRadiusRatio else outerRadius
        val angle = startAngle + i * step
        val x = center.x + (cos(angle) * r).toFloat()
        val y = center.y + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
}

@Composable
internal fun AutoParseSpotlightTutorialOverlay(
    buttonRectInLocal: Rect,
    step: Int,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    onFinish: () -> Unit,
    onTapHighlightedButton: () -> Unit
) {
    if (!buttonRectInLocal.isValidSpotlightBounds()) return
    BackHandler(onBack = onSkip)

    val cs = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val scrimColor = spotlightScrimColor(cs)

    val arrowDrawProgress = remember { Animatable(0f) }
    val bobOffset = remember { Animatable(0f) }
    LaunchedEffect(step) {
        arrowDrawProgress.snapTo(0f)
        arrowDrawProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
        )
        bobOffset.snapTo(0f)
        bobOffset.animateTo(
            targetValue = 6f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
        bobOffset.animateTo(
            targetValue = 0f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    var cardVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { cardVisible = true }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(scrimColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        val btnWidthDp = with(density) { buttonRectInLocal.width.toDp() }
        val btnHeightDp = with(density) { buttonRectInLocal.height.toDp() }
        val btnCenterX = buttonRectInLocal.left + buttonRectInLocal.width / 2f
        val btnBottomY = buttonRectInLocal.bottom

        val arrowColor = cs.primary
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cardHorizontalPadding = 20.dp.toPx()
            val cardWidth = (size.width - cardHorizontalPadding * 2f).coerceAtLeast(0f)
            val startX = (cardHorizontalPadding + cardWidth * 0.52f).coerceAtMost(btnCenterX - 18.dp.toPx())
            val startY = btnBottomY + 76.dp.toPx() + bobOffset.value
            val endX = btnCenterX
            val endY = btnBottomY + 10.dp.toPx()

            val dx = endX - startX
            val dy = startY - endY
            val cp1X = startX + dx * 0.72f
            val cp1Y = startY - dy * 0.16f
            val cp2X = endX - min(14.dp.toPx(), abs(dx) * 0.12f)
            val cp2Y = endY + dy * 0.52f

            val fullPath = Path().apply {
                moveTo(startX, startY)
                cubicTo(cp1X, cp1Y, cp2X, cp2Y, endX, endY)
            }
            val partialPath = Path()
            PathMeasure().apply {
                setPath(fullPath, false)
                safeSegment(arrowDrawProgress.value, partialPath)
            }
            val strokeStyle = Stroke(
                width = 3.5.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
            drawPath(
                path = partialPath,
                color = arrowColor,
                style = strokeStyle
            )
            if (arrowDrawProgress.value > 0.85f) {
                val headAlpha = ((arrowDrawProgress.value - 0.85f) / 0.15f).coerceIn(0f, 1f)
                val angle = atan2(endY - cp2Y, endX - cp2X)
                val wingLength = 12.dp.toPx()
                val wingSpread = Math.toRadians(35.0).toFloat()
                val leftX = endX - wingLength * cos(angle - wingSpread)
                val leftY = endY - wingLength * sin(angle - wingSpread)
                val rightX = endX - wingLength * cos(angle + wingSpread)
                val rightY = endY - wingLength * sin(angle + wingSpread)

                val headPath = Path().apply {
                    moveTo(leftX, leftY)
                    lineTo(endX, endY)
                    lineTo(rightX, rightY)
                }
                drawPath(
                    path = headPath,
                    color = arrowColor.copy(alpha = headAlpha),
                    style = strokeStyle
                )
            }
        }

        // Highlighted "Auto-Parse" button spotlight halo + crisp unblurred replica
        val btnShape = RoundedCornerShape(16.dp)
        val haloShape = RoundedCornerShape(20.dp)
        Surface(
            shape = haloShape,
            color = cs.primary.copy(alpha = 0.24f),
            border = BorderStroke(2.dp, cs.tertiaryContainer),
            modifier = Modifier
                .offset {
                    IntOffset(
                        (buttonRectInLocal.left - 4.dp.toPx()).roundToInt(),
                        (buttonRectInLocal.top - 4.dp.toPx()).roundToInt()
                    )
                }
                .size(width = btnWidthDp + 8.dp, height = btnHeightDp + 8.dp)
        ) {}

        Surface(
            shape = btnShape,
            color = cs.tertiaryContainer,
            modifier = Modifier
                .offset {
                    IntOffset(
                        buttonRectInLocal.left.roundToInt(),
                        buttonRectInLocal.top.roundToInt()
                    )
                }
                .size(width = btnWidthDp, height = btnHeightDp)
                .clip(btnShape)
                .clickable(onClick = onTapHighlightedButton)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = cs.onTertiaryContainer,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Auto-Parse",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = cs.onTertiaryContainer,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        val cardTopDp = with(density) { (btnBottomY + 84.dp.toPx()).toDp() }
        AnimatedVisibility(
            visible = cardVisible,
            enter = fadeIn(tween(240)) + scaleIn(
                initialScale = 0.92f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ),
            exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.94f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = cardTopDp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cs.surfaceContainerHigh,
                tonalElevation = 8.dp,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auto_parse_tutorial_card")
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (step == 0) "Auto-Parse Syllabus" else "Copy Prompt & Tag Exams",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = cs.onSurface
                        )
                        Surface(
                            shape = CircleShape,
                            color = cs.primaryContainer
                        ) {
                            Text(
                                text = "${step + 1} / 2",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = TABULAR_NUMS
                                ),
                                color = cs.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = step,
                        transitionSpec = {
                            fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                        },
                        label = "autoParseTutorialCopy"
                    ) { currentStep ->
                        Text(
                            text = if (currentStep == 0) {
                                "Skip typing modules by hand. Tap Auto-Parse to paste UniDeck's [Module 1] / - Topic format or raw college syllabi."
                            } else {
                                "Inside the sheet, copy the AI prompt for your PDF/image, paste the output, and tag modules for Mid-Sem, End-Sem, or Quizzes."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onSkip,
                            modifier = Modifier.testTag("auto_parse_tutorial_skip")
                        ) {
                            Text("Skip")
                        }
                        Button(
                            onClick = if (step == 0) onNext else onFinish,
                            shape = CircleShape,
                            modifier = Modifier.testTag(
                                if (step == 0) "auto_parse_tutorial_next" else "auto_parse_tutorial_got_it"
                            )
                        ) {
                            Text(if (step == 0) "Next" else "Got it")
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CramModeSpotlightTutorialOverlay(
    buttonRectInLocal: Rect,
    step: Int,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    onFinish: () -> Unit,
    onTapHighlightedButton: () -> Unit
) {
    if (!buttonRectInLocal.isValidSpotlightBounds()) return
    BackHandler(onBack = onSkip)

    val cs = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val scrimColor = spotlightScrimColor(cs)

    val arrowDrawProgress = remember { Animatable(0f) }
    val bobOffset = remember { Animatable(0f) }
    LaunchedEffect(step) {
        arrowDrawProgress.snapTo(0f)
        arrowDrawProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
        )
        bobOffset.snapTo(0f)
        bobOffset.animateTo(
            targetValue = 6f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
        bobOffset.animateTo(
            targetValue = 0f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    var cardVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { cardVisible = true }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(scrimColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        val btnWidthDp = with(density) { buttonRectInLocal.width.toDp() }
        val btnHeightDp = with(density) { buttonRectInLocal.height.toDp() }
        val btnCenterX = buttonRectInLocal.left + buttonRectInLocal.width / 2f
        val btnBottomY = buttonRectInLocal.bottom

        val arrowColor = cs.primary
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cardHorizontalPadding = 20.dp.toPx()
            val cardWidth = (size.width - cardHorizontalPadding * 2f).coerceAtLeast(0f)
            val startX = (cardHorizontalPadding + cardWidth * 0.52f).coerceAtMost(btnCenterX - 18.dp.toPx())
            val startY = btnBottomY + 76.dp.toPx() + bobOffset.value
            val endX = btnCenterX
            val endY = btnBottomY + 10.dp.toPx()

            val dx = endX - startX
            val dy = startY - endY
            val cp1X = startX + dx * 0.72f
            val cp1Y = startY - dy * 0.16f
            val cp2X = endX - min(14.dp.toPx(), abs(dx) * 0.12f)
            val cp2Y = endY + dy * 0.52f

            val fullPath = Path().apply {
                moveTo(startX, startY)
                cubicTo(cp1X, cp1Y, cp2X, cp2Y, endX, endY)
            }
            val partialPath = Path()
            PathMeasure().apply {
                setPath(fullPath, false)
                safeSegment(arrowDrawProgress.value, partialPath)
            }
            val strokeStyle = Stroke(
                width = 3.5.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
            drawPath(
                path = partialPath,
                color = arrowColor,
                style = strokeStyle
            )
            if (arrowDrawProgress.value > 0.85f) {
                val headAlpha = ((arrowDrawProgress.value - 0.85f) / 0.15f).coerceIn(0f, 1f)
                val angle = atan2(endY - cp2Y, endX - cp2X)
                val wingLength = 12.dp.toPx()
                val wingSpread = Math.toRadians(35.0).toFloat()
                val leftX = endX - wingLength * cos(angle - wingSpread)
                val leftY = endY - wingLength * sin(angle - wingSpread)
                val rightX = endX - wingLength * cos(angle + wingSpread)
                val rightY = endY - wingLength * sin(angle + wingSpread)

                val headPath = Path().apply {
                    moveTo(leftX, leftY)
                    lineTo(endX, endY)
                    lineTo(rightX, rightY)
                }
                drawPath(
                    path = headPath,
                    color = arrowColor.copy(alpha = headAlpha),
                    style = strokeStyle
                )
            }
        }

        // Highlighted "Cram Mode" toggle halo + crisp unblurred replica
        val chipShape = RoundedCornerShape(8.dp)
        val haloShape = RoundedCornerShape(12.dp)
        Surface(
            shape = haloShape,
            color = cs.primary.copy(alpha = 0.24f),
            border = BorderStroke(2.dp, cs.errorContainer),
            modifier = Modifier
                .offset {
                    IntOffset(
                        (buttonRectInLocal.left - 4.dp.toPx()).roundToInt(),
                        (buttonRectInLocal.top - 4.dp.toPx()).roundToInt()
                    )
                }
                .size(width = btnWidthDp + 8.dp, height = btnHeightDp + 8.dp)
        ) {}

        Surface(
            shape = chipShape,
            color = cs.surfaceContainerHigh,
            border = BorderStroke(1.dp, cs.outline),
            modifier = Modifier
                .offset {
                    IntOffset(
                        buttonRectInLocal.left.roundToInt(),
                        buttonRectInLocal.top.roundToInt()
                    )
                }
                .size(width = btnWidthDp, height = btnHeightDp)
                .clip(chipShape)
                .clickable(onClick = onTapHighlightedButton)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Bolt,
                    contentDescription = null,
                    tint = cs.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Cram Mode",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        val cardTopDp = with(density) { (btnBottomY + 84.dp.toPx()).toDp() }
        AnimatedVisibility(
            visible = cardVisible,
            enter = fadeIn(tween(240)) + scaleIn(
                initialScale = 0.92f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ),
            exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.94f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = cardTopDp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cs.surfaceContainerHigh,
                tonalElevation = 8.dp,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cram_mode_tutorial_card")
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (step == 0) "What Is Cram Mode?" else "Last-Minute Triage",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = cs.onSurface
                        )
                        Surface(
                            shape = CircleShape,
                            color = cs.primaryContainer
                        ) {
                            Text(
                                text = "${step + 1} / 2",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = TABULAR_NUMS
                                ),
                                color = cs.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = step,
                        transitionSpec = {
                            fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                        },
                        label = "cramModeTutorialCopy"
                    ) { currentStep ->
                        Text(
                            text = if (currentStep == 0) {
                                "Focuses your syllabus view on high-priority and unmastered exam topics so you aren't buried in low-weight notes."
                            } else {
                                "Pairs with your Exam Scope tags (Mid-Sem, End-Sem, Quiz I/II) for fast revision; late-night toggles still keep their quiet check-in."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onSkip,
                            modifier = Modifier.testTag("cram_mode_tutorial_skip")
                        ) {
                            Text("Skip")
                        }
                        Button(
                            onClick = if (step == 0) onNext else onFinish,
                            shape = CircleShape,
                            modifier = Modifier.testTag(
                                if (step == 0) "cram_mode_tutorial_next" else "cram_mode_tutorial_got_it"
                            )
                        ) {
                            Text(if (step == 0) "Next" else "Got it")
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SyllabusSpotlightTutorialOverlay(
    actionRowRectInLocal: Rect,
    examScopeRectInLocal: Rect?,
    cramModeRectInLocal: Rect?,
    step: Int,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    onFinish: () -> Unit
) {
    val activeSteps = buildList {
        if (actionRowRectInLocal.isValidSpotlightBounds()) add(0)
        if (examScopeRectInLocal.isValidSpotlightBounds()) add(1)
        if (cramModeRectInLocal.isValidSpotlightBounds()) add(2)
    }
    if (activeSteps.isEmpty()) return

    val currentStepIndex = step.coerceIn(0, activeSteps.lastIndex)
    val activeStep = activeSteps[currentStepIndex]
    val targetRect = when (activeStep) {
        0 -> actionRowRectInLocal
        1 -> examScopeRectInLocal ?: actionRowRectInLocal
        else -> cramModeRectInLocal ?: examScopeRectInLocal ?: actionRowRectInLocal
    }
    if (!targetRect.isValidSpotlightBounds()) return

    BackHandler(onBack = onSkip)

    val cs = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val scrimColor = spotlightScrimColor(cs)

    val arrowDrawProgress = remember { Animatable(0f) }
    val bobOffset = remember { Animatable(0f) }
    LaunchedEffect(activeStep) {
        arrowDrawProgress.snapTo(0f)
        arrowDrawProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
        )
        bobOffset.snapTo(0f)
        bobOffset.animateTo(
            targetValue = 6f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
        bobOffset.animateTo(
            targetValue = 0f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    var cardVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { cardVisible = true }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(scrimColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        val targetWidthDp = with(density) { targetRect.width.toDp() }
        val targetHeightDp = with(density) { targetRect.height.toDp() }
        val targetCenterX = targetRect.left + targetRect.width / 2f
        val targetBottomY = targetRect.bottom

        val arrowColor = cs.primary
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cardHorizontalPadding = 20.dp.toPx()
            val cardWidth = (size.width - cardHorizontalPadding * 2f).coerceAtLeast(0f)
            val startX = (cardHorizontalPadding + cardWidth * 0.52f).coerceAtMost(targetCenterX - 18.dp.toPx())
            val startY = targetBottomY + 76.dp.toPx() + bobOffset.value
            val endX = targetCenterX
            val endY = targetBottomY + 10.dp.toPx()

            val dx = endX - startX
            val dy = startY - endY
            val cp1X = startX + dx * 0.72f
            val cp1Y = startY - dy * 0.16f
            val cp2X = endX - min(14.dp.toPx(), abs(dx) * 0.12f)
            val cp2Y = endY + dy * 0.52f

            val fullPath = Path().apply {
                moveTo(startX, startY)
                cubicTo(cp1X, cp1Y, cp2X, cp2Y, endX, endY)
            }
            val partialPath = Path()
            PathMeasure().apply {
                setPath(fullPath, false)
                safeSegment(arrowDrawProgress.value, partialPath)
            }
            val strokeStyle = Stroke(
                width = 3.5.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
            drawPath(
                path = partialPath,
                color = arrowColor,
                style = strokeStyle
            )
            if (arrowDrawProgress.value > 0.85f) {
                val headAlpha = ((arrowDrawProgress.value - 0.85f) / 0.15f).coerceIn(0f, 1f)
                val angle = atan2(endY - cp2Y, endX - cp2X)
                val wingLength = 12.dp.toPx()
                val wingSpread = Math.toRadians(35.0).toFloat()
                val leftX = endX - wingLength * cos(angle - wingSpread)
                val leftY = endY - wingLength * sin(angle - wingSpread)
                val rightX = endX - wingLength * cos(angle + wingSpread)
                val rightY = endY - wingLength * sin(angle + wingSpread)

                val headPath = Path().apply {
                    moveTo(leftX, leftY)
                    lineTo(endX, endY)
                    lineTo(rightX, rightY)
                }
                drawPath(
                    path = headPath,
                    color = arrowColor.copy(alpha = headAlpha),
                    style = strokeStyle
                )
            }
        }

        // Spotlight halo + crisp unblurred replica for the active step
        val highlightShape = RoundedCornerShape(14.dp)
        val haloShape = RoundedCornerShape(18.dp)
        Surface(
            shape = haloShape,
            color = cs.primary.copy(alpha = 0.24f),
            border = BorderStroke(2.dp, cs.primaryContainer),
            modifier = Modifier
                .offset {
                    IntOffset(
                        (targetRect.left - 4.dp.toPx()).roundToInt(),
                        (targetRect.top - 4.dp.toPx()).roundToInt()
                    )
                }
                .size(width = targetWidthDp + 8.dp, height = targetHeightDp + 8.dp)
        ) {}

        Surface(
            shape = highlightShape,
            color = cs.surfaceContainerHigh,
            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.6f)),
            modifier = Modifier
                .offset {
                    IntOffset(
                        targetRect.left.roundToInt(),
                        targetRect.top.roundToInt()
                    )
                }
                .size(width = targetWidthDp, height = targetHeightDp)
        ) {
            when (activeStep) {
                0 -> {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = cs.secondaryContainer,
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    tint = cs.onSecondaryContainer,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Add Module",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onSecondaryContainer,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = cs.tertiaryContainer,
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = cs.onTertiaryContainer,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Auto-Parse",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onTertiaryContainer,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
                1 -> {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf("All", "Mid-Sem", "End-Sem", "Quiz I").forEachIndexed { idx, lbl ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (idx == 0) cs.secondaryContainer else cs.surfaceContainer,
                                border = if (idx == 0) null else BorderStroke(1.dp, cs.outlineVariant)
                            ) {
                                Text(
                                    text = lbl,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (idx == 0) FontWeight.ExtraBold else FontWeight.SemiBold
                                    ),
                                    color = if (idx == 0) cs.onSecondaryContainer else cs.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
                else -> {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Cram Mode",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        val cardTopDp = with(density) { (targetBottomY + 84.dp.toPx()).toDp() }
        AnimatedVisibility(
            visible = cardVisible,
            enter = fadeIn(tween(240)) + scaleIn(
                initialScale = 0.92f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ),
            exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.94f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = cardTopDp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cs.surfaceContainerHigh,
                tonalElevation = 8.dp,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("syllabus_tutorial_card")
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when (activeStep) {
                                0 -> "Build Your Syllabus"
                                1 -> "Multi-Select Exam Scope"
                                else -> "Meet Cram Mode"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = cs.onSurface
                        )
                        Surface(
                            shape = CircleShape,
                            color = cs.primaryContainer
                        ) {
                            Text(
                                text = "${currentStepIndex + 1} / ${activeSteps.size}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = TABULAR_NUMS
                                ),
                                color = cs.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = activeStep,
                        transitionSpec = {
                            fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                        },
                        label = "syllabusTutorialCopy"
                    ) { displayedStep ->
                        Text(
                            text = when (displayedStep) {
                                0 -> "Add modules manually or use Auto-Parse with the copyable AI prompt to paste structured topics offline."
                                1 -> "Tag modules across Mid-Sem, End-Sem, Quiz I, Quiz II, Assignment, and Viva / Lab so nothing slips."
                                else -> "Filters your syllabus to high-priority and unmastered exam topics for last-minute revision - and keeps a quiet check-in late at night."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onSkip,
                            modifier = Modifier.testTag("syllabus_tutorial_skip")
                        ) {
                            Text("Skip")
                        }
                        val hasNextStep = currentStepIndex < activeSteps.lastIndex
                        Button(
                            onClick = if (hasNextStep) onNext else onFinish,
                            shape = CircleShape,
                            modifier = Modifier.testTag(
                                if (hasNextStep) "syllabus_tutorial_next" else "syllabus_tutorial_got_it"
                            )
                        ) {
                            Text(if (hasNextStep) "Next" else "Got it")
                        }
                    }
                }
            }
        }
    }
}
