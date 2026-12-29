package com.unideck.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.ExamPaperEntity
import com.unideck.app.data.local.PyqFileEntity
import com.unideck.app.data.local.scoreForComponent
import com.unideck.app.domain.ExamPaperCategory
import com.unideck.app.domain.ExamPaperCodec
import com.unideck.app.domain.ParsedExamPaper
import com.unideck.app.domain.PdfZoomMath
import com.unideck.app.domain.PdfZoomTransform
import com.unideck.app.domain.PyqEditValidator
import com.unideck.app.domain.sanitizeAndClampMarksInput
import com.unideck.app.ui.components.ClearImeFocusOnDispose
import com.unideck.app.ui.components.SheetImeContainer
import com.unideck.app.ui.components.bringIntoViewOnFocusWithMargin
import com.unideck.app.ui.components.rememberUniDeckHaptics
import com.unideck.app.ui.theme.BarlowCondensedFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val EXAMS_TABULAR_NUMS = "tnum"

/**
 * Flat LazyListScope extension for the `Exams` tab inside Course Detail (no nested vertical scrolls).
 */
fun LazyListScope.examsTabItems(
    course: CourseEntity,
    examPapers: List<ExamPaperEntity>,
    pyqFiles: List<PyqFileEntity>,
    isReadOnly: Boolean,
    onOpenPasteSheet: () -> Unit,
    onImportPyqClick: () -> Unit,
    onOpenPaperEstimator: (ExamPaperEntity) -> Unit,
    onEditPaper: (ExamPaperEntity) -> Unit = {},
    onDeletePaper: (ExamPaperEntity) -> Unit,
    onOpenPyqViewer: (PyqFileEntity) -> Unit,
    onEditPyq: (PyqFileEntity) -> Unit = {},
    onSavePyqToDevice: (PyqFileEntity) -> Unit = {},
    onDeletePyq: (PyqFileEntity) -> Unit
) {
    item(key = "exams_actions_row") {
        val cs = MaterialTheme.colorScheme
        val haptics = rememberUniDeckHaptics()
        val actionShape = RoundedCornerShape(14.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilledTonalButton(
                onClick = {
                    haptics.tick()
                    onImportPyqClick()
                },
                enabled = !isReadOnly,
                shape = actionShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("exams_import_pyq_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Import PYQ",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            FilledTonalButton(
                onClick = {
                    haptics.tick()
                    onOpenPasteSheet()
                },
                enabled = !isReadOnly,
                shape = actionShape,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = cs.tertiaryContainer,
                    contentColor = cs.onTertiaryContainer
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("exams_auto_parse_button")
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
    }

    // Section A: AI-Parsed Papers & Score Estimator
    item(key = "exams_parsed_header") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Parsed Papers & Estimator",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${examPapers.size}",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = EXAMS_TABULAR_NUMS
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (examPapers.isEmpty()) {
        item(key = "exams_parsed_empty") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "No parsed papers yet",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tap Auto-Parse to copy the AI prompt and paste extracted exam questions to estimate your score.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    } else {
        items(
            items = examPapers,
            key = { "exam_paper_${it.id}" }
        ) { entity ->
            ExamPaperCard(
                course = course,
                entity = entity,
                isReadOnly = isReadOnly,
                onClick = { onOpenPaperEstimator(entity) },
                onEdit = { onEditPaper(entity) },
                onDelete = { onDeletePaper(entity) },
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }

    // Section B: Local PYQ Vault (Excluded from .unideck backups)
    item(key = "exams_pyq_header") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Local PYQ Vault",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Stored on this device - optional in .unideck backups",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "${pyqFiles.size}",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = EXAMS_TABULAR_NUMS
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (pyqFiles.isEmpty()) {
        item(key = "exams_pyq_empty") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = "Import PDF, JPG, or PNG past papers to view them offline anytime.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    } else {
        items(
            items = pyqFiles,
            key = { "pyq_file_${it.id}" }
        ) { pyq ->
            PyqFileCard(
                entity = pyq,
                isReadOnly = isReadOnly,
                onOpen = { onOpenPyqViewer(pyq) },
                onLongPressEdit = { onEditPyq(pyq) },
                onSaveToDevice = { onSavePyqToDevice(pyq) },
                onDelete = { onDeletePyq(pyq) },
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}

@Composable
private fun ExamPaperCard(
    course: CourseEntity,
    entity: ExamPaperEntity,
    isReadOnly: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit = {},
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val parsed = remember(entity.contentJson) { ExamPaperCodec.decode(entity.contentJson) }
    val category = remember(entity.category) { ExamPaperCategory.fromStorage(entity.category) }
    val hasExpected = parsed?.hasAnyExpectedMarks() == true
    val estimated = remember(parsed) { parsed?.computeEstimatedMarks() ?: 0f }
    val maxMarks = parsed?.resolvedMaxMarks() ?: entity.maxMarks
    val matchedComponentId = category.componentIds.firstOrNull()
    val actualScore = remember(course, matchedComponentId) {
        if (matchedComponentId != null) course.scoreForComponent(matchedComponentId) else 0f
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("exam_paper_card_${entity.id}")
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
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = entity.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = cs.secondaryContainer
                    ) {
                        Text(
                            text = category.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            maxLines = 1
                        )
                    }
                    if (entity.yearTag.isNotBlank()) {
                        Text(
                            text = entity.yearTag,
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = EXAMS_TABULAR_NUMS),
                            color = cs.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = "${parsed?.questions?.size ?: 0} Qs",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = EXAMS_TABULAR_NUMS),
                        color = cs.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                if (hasExpected && actualScore > 0f && matchedComponentId != null) {
                    Text(
                        text = "Guessed ${ExamPaperCodec.formatMark(estimated)} · Actual ${ExamPaperCodec.formatMark(actualScore)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = EXAMS_TABULAR_NUMS
                        ),
                        color = cs.primary,
                        maxLines = 1
                    )
                }
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = if (hasExpected) {
                        "~${ExamPaperCodec.formatMark(estimated)} / ${ExamPaperCodec.formatMark(maxMarks)}"
                    } else {
                        "Max ${ExamPaperCodec.formatMark(maxMarks)}"
                    },
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = EXAMS_TABULAR_NUMS
                    ),
                    color = if (hasExpected) cs.primary else cs.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = if (hasExpected) "On hold" else "Tap to score",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 1
                )
            }
            if (!isReadOnly) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("exam_paper_edit_${entity.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit paper",
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Delete paper",
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PyqFileCard(
    entity: PyqFileEntity,
    isReadOnly: Boolean,
    onOpen: () -> Unit,
    onLongPressEdit: () -> Unit = {},
    onSaveToDevice: () -> Unit = {},
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()
    val isPdf = entity.fileType.equals("PDF", ignoreCase = true)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onOpen,
                onLongClick = if (!isReadOnly) {
                    {
                        haptics.tick()
                        onLongPressEdit()
                    }
                } else {
                    null
                },
                onLongClickLabel = if (!isReadOnly) "Edit PYQ details" else null
            )
            .testTag("pyq_file_card_${entity.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isPdf) Icons.Filled.Description else Icons.Filled.Image,
                contentDescription = null,
                tint = cs.primary,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entity.label,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = buildList {
                    add(if (isPdf) "PDF" else "Image")
                    if (entity.yearTag.isNotBlank()) add(entity.yearTag)
                }.joinToString(" · ")
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = EXAMS_TABULAR_NUMS),
                    color = cs.onSurfaceVariant,
                    maxLines = 1
                )
            }
            IconButton(
                onClick = onSaveToDevice,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("pyq_save_to_device_${entity.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = "Save to device",
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            if (!isReadOnly) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Delete PYQ",
                        tint = cs.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PasteExamPaperSheet(
    componentMaxMarks: Map<ExamPaperCategory, Float> = emptyMap(),
    onDismiss: () -> Unit,
    onSaveParsed: (ParsedExamPaper) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val haptics = rememberUniDeckHaptics()
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scrollState = rememberScrollState()
    val tagScrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    var rawText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ExamPaperCategory?>(null) }
    var hasManualCategoryOverride by remember { mutableStateOf(false) }
    var autoAppliedCategory by remember { mutableStateOf<ExamPaperCategory?>(null) }
    var yearTag by remember { mutableStateOf("") }
    var parseError by remember { mutableStateOf<String?>(null) }
    var promptCopied by remember { mutableStateOf(false) }
    var showPromptPreview by remember { mutableStateOf(false) }

    LaunchedEffect(promptCopied) {
        if (promptCopied) {
            delay(1800L)
            promptCopied = false
        }
    }

    val livePreviewPaper = remember(rawText) {
        if (rawText.isBlank()) null else ExamPaperCodec.parse(rawText).getOrNull()
    }
    val suggestedCategory = remember(livePreviewPaper, componentMaxMarks) {
        livePreviewPaper?.let { ExamPaperCodec.suggestCategory(it, componentMaxMarks) }
    }

    LaunchedEffect(suggestedCategory, hasManualCategoryOverride) {
        if (!hasManualCategoryOverride) {
            selectedCategory = suggestedCategory
            autoAppliedCategory = suggestedCategory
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
        ClearImeFocusOnDispose()
        SheetImeContainer {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            Text(
                text = "Paste & Auto-Parse Exam",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = cs.onSurface
            )

            // AI Prompt Helper card (matches SyllabusTab.kt)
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
                            modifier = Modifier.testTag("exams_toggle_ai_prompt_preview_btn")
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
                                    clipboard.setText(AnnotatedString(ExamPaperCodec.AI_EXTRACTION_PROMPT))
                                    haptics.confirm()
                                    promptCopied = true
                                },
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("exams_copy_ai_prompt_btn")
                            ) {
                                AnimatedContent(
                                    targetState = promptCopied,
                                    transitionSpec = {
                                        (fadeIn(tween(150)) + scaleIn(initialScale = 0.8f)) togetherWith
                                            (fadeOut(tween(120)) + scaleOut(targetScale = 0.8f))
                                    },
                                    label = "examPromptCopyIcon"
                                ) { isCopied ->
                                    Icon(
                                        imageVector = if (isCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                        contentDescription = if (isCopied) "Prompt copied" else "Copy AI exam prompt",
                                        tint = if (isCopied) cs.primary else cs.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = "Copy this prompt, run it on your exam PDF or photo in any AI app, and paste the formatted text below.",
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
                                    text = ExamPaperCodec.AI_EXTRACTION_PROMPT,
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
                        text = "Extracted exam paper",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (rawText.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    haptics.tick()
                                    rawText = ""
                                    parseError = null
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("exams_paste_clear_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear exam paper text",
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
                                    parseError = null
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
                                .testTag("exams_paste_clipboard_button")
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
                    onValueChange = {
                        rawText = it
                        parseError = null
                    },
                    label = { Text("Paste exam paper text here") },
                    placeholder = { Text("[Exam] Mid-Sem 2026 | Max: 25\n[Q1 | 5] ...") },
                    minLines = 6,
                    maxLines = 10,
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocusWithMargin(32.dp)
                        .testTag("exams_paste_input")
                )
            }
            Text(
                text = "Link to category",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = cs.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(tagScrollState),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ExamPaperCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = {
                            hasManualCategoryOverride = true
                            selectedCategory = if (selectedCategory == cat) null else cat
                        },
                        label = {
                            Text(
                                text = cat.label,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    )
                }
            }
            if (livePreviewPaper != null && autoAppliedCategory != null && !hasManualCategoryOverride) {
                val detectedMarks = ExamPaperCodec.formatMark(livePreviewPaper.resolvedMaxMarks())
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cs.secondaryContainer.copy(alpha = 0.72f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("exams_suggested_tag_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$detectedMarks marks - ${autoAppliedCategory!!.label} detected & applied",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = EXAMS_TABULAR_NUMS
                            ),
                            color = cs.onSecondaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = cs.surfaceContainerLowest,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    haptics.tick()
                                    scope.launch {
                                        tagScrollState.animateScrollTo(0)
                                    }
                                    hasManualCategoryOverride = true
                                }
                                .testTag("exams_change_applied_tag_btn")
                        ) {
                            Text(
                                text = "Change",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = cs.primary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            } else if (livePreviewPaper != null && suggestedCategory != null && suggestedCategory != selectedCategory) {
                val detectedMarks = ExamPaperCodec.formatMark(livePreviewPaper.resolvedMaxMarks())
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cs.secondaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("exams_suggested_tag_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$detectedMarks marks - Suggested: ${suggestedCategory.label}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = EXAMS_TABULAR_NUMS
                            ),
                            color = cs.onSecondaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = cs.primary,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    haptics.tick()
                                    selectedCategory = suggestedCategory
                                    autoAppliedCategory = suggestedCategory
                                    hasManualCategoryOverride = false
                                }
                                .testTag("exams_apply_suggested_tag_btn")
                        ) {
                            Text(
                                text = "Use ${suggestedCategory.label}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = cs.onPrimary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
            OutlinedTextField(
                value = yearTag,
                onValueChange = { yearTag = it.take(12) },
                label = { Text("Year tag (optional, e.g. 2026)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewOnFocusWithMargin(32.dp)
            )
            if (parseError != null) {
                Text(
                    text = parseError!!,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.error
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        ExamPaperCodec.parse(
                            rawInput = rawText,
                            fallbackCategory = selectedCategory ?: suggestedCategory ?: ExamPaperCategory.OTHER,
                            fallbackYear = yearTag
                        ).onSuccess { parsed ->
                            val resolvedCategory = if (hasManualCategoryOverride) {
                                selectedCategory ?: ExamPaperCategory.OTHER
                            } else {
                                ExamPaperCodec.resolveCategoryWithAutoApply(
                                    paper = parsed,
                                    componentMaxMarks = componentMaxMarks,
                                    manualCategory = selectedCategory
                                )
                            }
                            onSaveParsed(parsed.copy(category = resolvedCategory))
                        }.onFailure { err ->
                            parseError = err.localizedMessage ?: "Could not parse exam paper"
                        }
                    },
                    modifier = Modifier.testTag("exams_parse_save_button")
                ) {
                    Text("Parse & Save")
                }
            }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditExamPaperSheet(
    entity: ExamPaperEntity,
    onDismiss: () -> Unit,
    onSaveEdited: (ExamPaperEntity) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val previousPaper = remember(entity.contentJson) { ExamPaperCodec.decode(entity.contentJson) }
    var title by remember(entity.id) { mutableStateOf(entity.title) }
    var selectedCategory by remember(entity.id) { mutableStateOf(ExamPaperCategory.fromStorage(entity.category)) }
    var yearTag by remember(entity.id) { mutableStateOf(entity.yearTag) }
    var rawText by remember(entity.id, entity.contentJson) {
        mutableStateOf(previousPaper?.let { ExamPaperCodec.serializeToRawText(it) }.orEmpty())
    }
    var parseError by remember { mutableStateOf<String?>(null) }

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
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            Text(
                text = "Edit Exam Paper",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = cs.onSurface
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(80) },
                label = { Text("Paper title") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewOnFocusWithMargin(32.dp)
                    .testTag("exams_edit_title_input")
            )

            Text(
                text = "Exam tag",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = cs.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ExamPaperCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = {
                            haptics.tick()
                            selectedCategory = cat
                        },
                        label = {
                            Text(
                                text = cat.label,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    )
                }
            }

            OutlinedTextField(
                value = yearTag,
                onValueChange = { yearTag = it.take(12) },
                label = { Text("Year tag (optional, e.g. 2026)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewOnFocusWithMargin(32.dp)
            )

            OutlinedTextField(
                value = rawText,
                onValueChange = {
                    rawText = it
                    parseError = null
                },
                label = { Text("Formatted exam paper") },
                minLines = 7,
                maxLines = 14,
                textStyle = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewOnFocusWithMargin(32.dp)
                    .testTag("exams_edit_raw_input")
            )

            Text(
                text = "Matching expected marks (e.g., Q1, Q3(a)) are preserved and clamped to any updated max marks.",
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant
            )

            if (parseError != null) {
                Text(
                    text = parseError!!,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        ExamPaperCodec.parse(
                            rawInput = rawText,
                            fallbackCategory = selectedCategory,
                            fallbackYear = yearTag
                        ).onSuccess { parsed ->
                            val cleanTitle = title.trim().ifBlank { parsed.title }
                            val withMeta = parsed.copy(
                                title = cleanTitle,
                                category = selectedCategory,
                                year = yearTag.trim().ifBlank { parsed.year }
                            )
                            val merged = if (previousPaper != null) {
                                ExamPaperCodec.preserveExpectedMarks(previousPaper, withMeta)
                            } else {
                                withMeta
                            }
                            onSaveEdited(
                                entity.copy(
                                    title = merged.title,
                                    category = merged.category.name,
                                    yearTag = merged.year,
                                    maxMarks = merged.resolvedMaxMarks(),
                                    contentJson = ExamPaperCodec.encode(merged),
                                    updatedAtEpochMs = System.currentTimeMillis()
                                )
                            )
                        }.onFailure { err ->
                            parseError = err.localizedMessage ?: "Could not parse edited exam paper"
                        }
                    },
                    modifier = Modifier.testTag("exams_edit_save_button")
                ) {
                    Text("Save Changes")
                }
            }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamPaperEstimatorSheet(
    entity: ExamPaperEntity,
    isReadOnly: Boolean,
    onDismiss: () -> Unit,
    onEditPaper: () -> Unit = {},
    onSave: (ExamPaperEntity) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()
    val focusManager = LocalFocusManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initialPaper = remember(entity.contentJson) { ExamPaperCodec.decode(entity.contentJson) }
    var workingPaper by remember(entity.id, entity.contentJson) { mutableStateOf(initialPaper) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow,
        tonalElevation = 0.dp,
        contentWindowInsets = { WindowInsets.statusBars },
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        ClearImeFocusOnDispose()
        val paper = workingPaper
        if (paper == null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Could not read this paper", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onDismiss) { Text("Close") }
            }
            return@ModalBottomSheet
        }

        val estimatedTotal = paper.computeEstimatedMarks()
        val maxTotal = paper.resolvedMaxMarks()
        val hasEnteredAnyMarks = estimatedTotal > 0f || paper.hasAnyExpectedMarks()

        // Ordered focus keys across all mark inputs for seamless keyboard Next -> Done flow
        val inputKeys = remember(paper.questions) {
            buildList {
                for (q in paper.questions) {
                    if (q.parts.isEmpty()) {
                        add("q:${q.id}")
                    } else {
                        for (part in q.parts) {
                            add("p:${q.id}:${part.id}")
                        }
                    }
                }
            }
        }
        val focusRequesters = remember(inputKeys) {
            inputKeys.associateWith { FocusRequester() }
        }

        SheetImeContainer {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = paper.title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Expected marks stay on hold until applied in Scores",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!isReadOnly) {
                    IconButton(
                        onClick = {
                            haptics.tick()
                            onEditPaper()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("exams_estimator_edit_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit exam paper",
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (hasEnteredAnyMarks) cs.primaryContainer else cs.surfaceContainerHigh
                ) {
                    Text(
                        text = "~${ExamPaperCodec.formatMark(estimatedTotal)} / ${ExamPaperCodec.formatMark(maxTotal)}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = EXAMS_TABULAR_NUMS
                        ),
                        color = if (hasEnteredAnyMarks) cs.onPrimaryContainer else cs.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(
                    items = paper.questions,
                    key = { it.id }
                ) { q ->
                    val qSubtotal = q.estimatedMarks()
                    val qHasMarks = qSubtotal > 0f || q.hasAnyExpectedMarks()
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cs.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Prominent Q header + live subtotal pill
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "Q${q.number}",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = BarlowCondensedFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = EXAMS_TABULAR_NUMS
                                        ),
                                        color = cs.primary
                                    )
                                    if (q.isOrQuestion()) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = cs.tertiaryContainer
                                        ) {
                                            Text(
                                                text = "OR - best counts",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = cs.onTertiaryContainer,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (q.parts.isEmpty()) {
                                        val inputKey = "q:${q.id}"
                                        val inputIndex = inputKeys.indexOf(inputKey)
                                        val isLastInput = inputIndex == inputKeys.lastIndex
                                        val nextKey = if (!isLastInput && inputIndex >= 0) inputKeys[inputIndex + 1] else null
                                        var inputText by remember(q.id) {
                                            mutableStateOf(q.expectedMarks?.let { ExamPaperCodec.formatMark(it) }.orEmpty())
                                        }
                                        ExamMarkInputBox(
                                            value = inputText,
                                            maxMarks = q.maxMarks,
                                            enabled = !isReadOnly,
                                            imeAction = if (isLastInput) ImeAction.Done else ImeAction.Next,
                                            focusRequester = focusRequesters[inputKey],
                                            onNext = {
                                                if (nextKey != null) {
                                                    focusRequesters[nextKey]?.requestFocus()
                                                } else {
                                                    focusManager.clearFocus()
                                                }
                                            },
                                            onDone = { focusManager.clearFocus() },
                                            onValueChange = { sanitized ->
                                                inputText = sanitized
                                                val clamped = ExamPaperCodec.clampMarks(sanitized, q.maxMarks)
                                                workingPaper = paper.copy(
                                                    questions = paper.questions.map { item ->
                                                        if (item.id == q.id) item.copy(expectedMarks = clamped) else item
                                                    }
                                                )
                                            }
                                        )
                                    } else {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (qHasMarks) cs.primaryContainer else cs.surfaceContainer
                                        ) {
                                            Text(
                                                text = "${ExamPaperCodec.formatMark(qSubtotal)} / ${ExamPaperCodec.formatMark(q.maxMarks)}",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFeatureSettings = EXAMS_TABULAR_NUMS
                                                ),
                                                color = if (qHasMarks) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Only show main prompt text when non-blank (avoid empty/invented topic clutter)
                            if (q.text.isNotBlank()) {
                                Text(
                                    text = q.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurface
                                )
                            }

                            // Collapsible [Case] study block
                            if (!q.caseText.isNullOrBlank()) {
                                var caseExpanded by remember(q.id) { mutableStateOf(false) }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = cs.surfaceContainer,
                                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.25f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Case Study",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = cs.primary
                                        )
                                        Text(
                                            text = q.caseText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant,
                                            maxLines = if (caseExpanded) Int.MAX_VALUE else 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (caseExpanded) "Show less" else "Read case",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = cs.primary,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable {
                                                    haptics.tick()
                                                    caseExpanded = !caseExpanded
                                                }
                                                .padding(vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            if (q.parts.isNotEmpty()) {
                                q.parts.forEachIndexed { partIdx, part ->
                                    if (partIdx > 0) {
                                        HorizontalDivider(
                                            color = cs.onSurface.copy(alpha = 0.10f),
                                            modifier = Modifier.padding(vertical = 2.dp)
                                        )
                                    }
                                    val inputKey = "p:${q.id}:${part.id}"
                                    val inputIndex = inputKeys.indexOf(inputKey)
                                    val isLastInput = inputIndex == inputKeys.lastIndex
                                    val nextKey = if (!isLastInput && inputIndex >= 0) inputKeys[inputIndex + 1] else null
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "(${part.label}) ${part.text}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        var partText by remember(part.id) {
                                            mutableStateOf(part.expectedMarks?.let { ExamPaperCodec.formatMark(it) }.orEmpty())
                                        }
                                        ExamMarkInputBox(
                                            value = partText,
                                            maxMarks = part.maxMarks,
                                            enabled = !isReadOnly,
                                            imeAction = if (isLastInput) ImeAction.Done else ImeAction.Next,
                                            focusRequester = focusRequesters[inputKey],
                                            onNext = {
                                                if (nextKey != null) {
                                                    focusRequesters[nextKey]?.requestFocus()
                                                } else {
                                                    focusManager.clearFocus()
                                                }
                                            },
                                            onDone = { focusManager.clearFocus() },
                                            onValueChange = { sanitized ->
                                                partText = sanitized
                                                val clamped = ExamPaperCodec.clampMarks(sanitized, part.maxMarks)
                                                workingPaper = paper.copy(
                                                    questions = paper.questions.map { item ->
                                                        if (item.id == q.id) {
                                                            item.copy(
                                                                parts = item.parts.map { p ->
                                                                    if (p.id == part.id) p.copy(expectedMarks = clamped) else p
                                                                }
                                                            )
                                                        } else {
                                                            item
                                                        }
                                                    }
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) { Text("Close") }
                if (!isReadOnly) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onSave(
                                entity.copy(
                                    maxMarks = paper.resolvedMaxMarks(),
                                    contentJson = ExamPaperCodec.encode(paper),
                                    updatedAtEpochMs = System.currentTimeMillis()
                                )
                            )
                        }
                    ) {
                        Text("Save Estimate")
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun ExamMarkInputBox(
    value: String,
    maxMarks: Float,
    enabled: Boolean,
    onValueChange: (String) -> Unit,
    imeAction: ImeAction = ImeAction.Next,
    focusRequester: FocusRequester? = null,
    onNext: () -> Unit = {},
    onDone: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val hapticFeedback = LocalHapticFeedback.current
    var isFocused by remember { mutableStateOf(false) }
    var fieldValue by remember {
        mutableStateOf(TextFieldValue(text = value, selection = TextRange(value.length)))
    }
    LaunchedEffect(value, isFocused) {
        if (!isFocused && fieldValue.text != value) {
            fieldValue = TextFieldValue(text = value, selection = TextRange(value.length))
        }
    }
    val borderColor = when {
        !enabled -> cs.outlineVariant.copy(alpha = 0.5f)
        isFocused -> cs.primary
        else -> cs.outlineVariant
    }
    val containerColor = if (enabled) cs.surfaceContainerLowest else cs.surfaceContainerLow

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(width = if (isFocused) 1.5.dp else 1.dp, color = borderColor),
        modifier = modifier
            .width(76.dp)
            .height(46.dp)
            .bringIntoViewOnFocusWithMargin(32.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterEnd
            ) {
                if (fieldValue.text.isEmpty()) {
                    Text(
                        text = "0",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFeatureSettings = EXAMS_TABULAR_NUMS,
                            textAlign = TextAlign.End
                        ),
                        color = cs.onSurfaceVariant.copy(alpha = 0.5f),
                        maxLines = 1
                    )
                }
                BasicTextField(
                    value = fieldValue,
                    onValueChange = { incoming ->
                        val sanitized = sanitizeAndClampMarksInput(incoming.text, maxMarks.toDouble())
                        val rawNumeric = incoming.text.filter { it.isDigit() || it == '.' }.toDoubleOrNull()
                        val wasClamped = maxMarks > 0f && rawNumeric != null && rawNumeric > maxMarks.toDouble() + 1e-9
                        val newSelection = if (wasClamped || sanitized != incoming.text) {
                            TextRange(sanitized.length)
                        } else {
                            TextRange(
                                incoming.selection.start.coerceIn(0, sanitized.length),
                                incoming.selection.end.coerceIn(0, sanitized.length)
                            )
                        }
                        if (wasClamped) {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        fieldValue = incoming.copy(text = sanitized, selection = newSelection)
                        onValueChange(sanitized)
                    },
                    enabled = enabled,
                    singleLine = true,
                    cursorBrush = SolidColor(cs.primary),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = imeAction
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { onNext() },
                        onDone = { onDone() }
                    ),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = if (enabled) cs.onSurface else cs.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = EXAMS_TABULAR_NUMS,
                        textAlign = TextAlign.End
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                        .onFocusChanged { isFocused = it.isFocused }
                )
            }
            Text(
                text = "/${ExamPaperCodec.formatMark(maxMarks)}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFeatureSettings = EXAMS_TABULAR_NUMS,
                    fontWeight = FontWeight.Medium
                ),
                color = cs.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(start = 2.dp)
            )
        }
    }
}

@Composable
fun ImportPyqDialog(
    onDismiss: () -> Unit,
    onPickFile: (label: String, yearTag: String, uri: Uri) -> Unit
) {
    var label by remember { mutableStateOf("") }
    var yearTag by remember { mutableStateOf("") }
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onPickFile(label, yearTag, uri)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Import PYQ File",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Supports PDF, JPG, JPEG, or PNG. Stored privately on your device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it.take(40) },
                    label = { Text("Label (e.g. End-Sem 2024)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocusWithMargin(32.dp)
                )
                OutlinedTextField(
                    value = yearTag,
                    onValueChange = { yearTag = it.take(12) },
                    label = { Text("Year (optional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocusWithMargin(32.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    launcher.launch(arrayOf("application/pdf", "image/jpeg", "image/png"))
                }
            ) {
                Text("Choose File")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun EditPyqDialog(
    entity: PyqFileEntity,
    fileSizeBytes: Long? = null,
    onDismiss: () -> Unit,
    onSave: (updatedLabel: String, updatedYearTag: String) -> Unit
) {
    var label by remember(entity.id) { mutableStateOf(entity.label) }
    var yearTag by remember(entity.id) { mutableStateOf(entity.yearTag) }
    val validation = remember(label, yearTag) {
        PyqEditValidator.validate(label = label, yearTag = yearTag)
    }
    val hasChanges = remember(entity.label, entity.yearTag, validation) {
        PyqEditValidator.hasChanges(
            originalLabel = entity.label,
            originalYearTag = entity.yearTag,
            sanitizedLabel = validation.sanitizedLabel,
            sanitizedYearTag = validation.sanitizedYearTag
        )
    }
    val fileMetaCaption = remember(entity.fileType, entity.fileName, fileSizeBytes) {
        buildList {
            add(if (entity.fileType.equals("PDF", ignoreCase = true)) "PDF" else "Image")
            if (entity.fileName.isNotBlank()) add(entity.fileName)
            if (fileSizeBytes != null && fileSizeBytes > 0L) {
                val kb = fileSizeBytes / 1024.0
                val formatted = if (kb >= 1024.0) {
                    String.format(java.util.Locale.US, "%.1f MB", kb / 1024.0)
                } else {
                    String.format(java.util.Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
                }
                add(formatted)
            }
        }.joinToString(" · ")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Edit PYQ",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it.take(PyqEditValidator.MAX_LABEL_LENGTH) },
                    label = { Text("Label / Title") },
                    singleLine = true,
                    isError = validation.labelError != null,
                    supportingText = validation.labelError?.let { err -> { Text(err) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocusWithMargin(32.dp)
                        .testTag("edit_pyq_label_input")
                )
                OutlinedTextField(
                    value = yearTag,
                    onValueChange = { input ->
                        yearTag = input.filter { it.isDigit() }.take(PyqEditValidator.MAX_YEAR_LENGTH)
                    },
                    label = { Text("Year (optional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = validation.yearError != null,
                    supportingText = validation.yearError?.let { err -> { Text(err) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocusWithMargin(32.dp)
                        .testTag("edit_pyq_year_input")
                )
                Text(
                    text = fileMetaCaption,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = EXAMS_TABULAR_NUMS),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (!validation.isValid) return@Button
                    if (!hasChanges) {
                        onDismiss()
                    } else {
                        onSave(validation.sanitizedLabel, validation.sanitizedYearTag)
                    }
                },
                enabled = validation.isValid,
                modifier = Modifier.testTag("edit_pyq_save_button")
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
fun PyqViewerDialog(
    entity: PyqFileEntity,
    file: File,
    onSaveToDevice: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val isImage = entity.fileType.equals("IMAGE", ignoreCase = true)
    var pageIndex by remember(file) { mutableIntStateOf(0) }
    var pageCount by remember(file) { mutableIntStateOf(1) }
    var rotationTurns by remember(file) { mutableIntStateOf(0) }
    var renderedBitmap by remember(file) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember(file) { mutableStateOf(true) }
    var renderError by remember(file) { mutableStateOf(false) }

    val zoomScope = rememberCoroutineScope()
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    val latestContainerSize by rememberUpdatedState(containerSize)
    val scaleAnim = remember { Animatable(PdfZoomMath.MIN_SCALE) }
    val offsetXAnim = remember { Animatable(0f) }
    val offsetYAnim = remember { Animatable(0f) }
    val zoomJobHolder = remember { object { var job: Job? = null } }

    fun cancelActiveZoom() {
        zoomJobHolder.job?.cancel()
        zoomJobHolder.job = null
    }

    fun animateZoomTo(target: PdfZoomTransform, durationMillis: Int = 260) {
        cancelActiveZoom()
        zoomJobHolder.job = zoomScope.launch {
            val animSpec = tween<Float>(
                durationMillis = durationMillis,
                easing = FastOutSlowInEasing
            )
            launch { scaleAnim.animateTo(target.scale, animSpec) }
            launch { offsetXAnim.animateTo(target.offsetX, animSpec) }
            launch { offsetYAnim.animateTo(target.offsetY, animSpec) }
        }
    }

    fun snapZoomTo(target: PdfZoomTransform) {
        cancelActiveZoom()
        zoomJobHolder.job = zoomScope.launch {
            scaleAnim.snapTo(target.scale)
            offsetXAnim.snapTo(target.offsetX)
            offsetYAnim.snapTo(target.offsetY)
        }
    }

    val resetZoomImmediate: () -> Unit = {
        snapZoomTo(PdfZoomTransform(scale = PdfZoomMath.MIN_SCALE, offsetX = 0f, offsetY = 0f))
    }

    LaunchedEffect(file, pageIndex, rotationTurns) {
        cancelActiveZoom()
        scaleAnim.snapTo(PdfZoomMath.MIN_SCALE)
        offsetXAnim.snapTo(0f)
        offsetYAnim.snapTo(0f)
    }

    DisposableEffect(renderedBitmap) {
        val current = renderedBitmap
        onDispose {
            if (current != null && !current.isRecycled) {
                current.recycle()
            }
        }
    }

    LaunchedEffect(file, pageIndex, rotationTurns, isImage) {
        isLoading = true
        renderError = false
        val result = withContext(Dispatchers.IO) {
            runCatching {
                if (!file.exists() || file.length() <= 0L) return@runCatching null
                if (isImage) {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(file.absolutePath, bounds)
                    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
                    var sampleSize = 1
                    val maxDim = 2048
                    while (bounds.outWidth / sampleSize > maxDim || bounds.outHeight / sampleSize > maxDim) {
                        sampleSize *= 2
                    }
                    val rawBmp = try {
                        BitmapFactory.decodeFile(
                            file.absolutePath,
                            BitmapFactory.Options().apply { inSampleSize = sampleSize }
                        )
                    } catch (_: OutOfMemoryError) {
                        BitmapFactory.decodeFile(
                            file.absolutePath,
                            BitmapFactory.Options().apply { inSampleSize = sampleSize * 2 }
                        )
                    } ?: return@runCatching null
                    val finalBmp = if (rotationTurns % 4 != 0) {
                        val matrix = Matrix().apply { postRotate((rotationTurns % 4) * 90f) }
                        val rotated = Bitmap.createBitmap(rawBmp, 0, 0, rawBmp.width, rawBmp.height, matrix, true)
                        if (rotated !== rawBmp) rawBmp.recycle()
                        rotated
                    } else {
                        rawBmp
                    }
                    1 to finalBmp
                } else {
                    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                        PdfRenderer(pfd).use { renderer ->
                            val count = renderer.pageCount.coerceAtLeast(1)
                            val safePage = pageIndex.coerceIn(0, count - 1)
                            val rawBmp = renderer.openPage(safePage).use { page ->
                                val maxDim = 2048f
                                val targetScale = (maxDim / maxOf(page.width, page.height).coerceAtLeast(1)).coerceIn(1.2f, 2.5f)
                                val bmpWidth = (page.width * targetScale).toInt().coerceIn(1, 2048)
                                val bmpHeight = (page.height * targetScale).toInt().coerceIn(1, 2048)
                                val bitmap = Bitmap.createBitmap(bmpWidth, bmpHeight, Bitmap.Config.ARGB_8888)
                                bitmap.eraseColor(android.graphics.Color.WHITE)
                                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                bitmap
                            }
                            val finalBmp = if (rotationTurns % 4 != 0) {
                                val matrix = Matrix().apply { postRotate((rotationTurns % 4) * 90f) }
                                val rotated = Bitmap.createBitmap(rawBmp, 0, 0, rawBmp.width, rawBmp.height, matrix, true)
                                if (rotated !== rawBmp) rawBmp.recycle()
                                rotated
                            } else {
                                rawBmp
                            }
                            count to finalBmp
                        }
                    }
                }
            }.getOrNull()
        }
        isLoading = false
        if (result != null) {
            pageCount = result.first
            renderedBitmap = result.second
            renderError = false
        } else {
            renderError = true
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color.Black,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                    }
                    Text(
                        text = entity.label,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row {
                        if (onSaveToDevice != null) {
                            IconButton(
                                onClick = onSaveToDevice,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Download,
                                    contentDescription = "Save to device",
                                    tint = Color.White
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                rotationTurns = (rotationTurns + 1) % 4
                                resetZoomImmediate()
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = "Rotate", tint = Color.White)
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .onSizeChanged { containerSize = it }
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = { tapOffset ->
                                    val size = latestContainerSize
                                    val target = PdfZoomMath.computeDoubleTapTarget(
                                        currentScale = scaleAnim.value,
                                        tapX = tapOffset.x,
                                        tapY = tapOffset.y,
                                        containerWidth = size.width.toFloat(),
                                        containerHeight = size.height.toFloat()
                                    )
                                    animateZoomTo(target, durationMillis = 260)
                                }
                            )
                        }
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                var didPinchInGesture = false
                                do {
                                    val event = awaitPointerEvent()
                                    val pressedCount = event.changes.count { it.pressed }
                                    val zoomChange = event.calculateZoom()
                                    val panChange = event.calculatePan()
                                    val isMultiTouch = pressedCount > 1 || event.changes.size > 1
                                    val isPinching = isMultiTouch || kotlin.math.abs(zoomChange - 1f) > 0.01f
                                    if (isPinching || didPinchInGesture || scaleAnim.value > PdfZoomMath.ZOOM_RESET_THRESHOLD) {
                                        if (isPinching) {
                                            didPinchInGesture = true
                                        }
                                        cancelActiveZoom()
                                        val size = latestContainerSize
                                        val next = PdfZoomMath.applyTransform(
                                            current = PdfZoomTransform(
                                                scale = scaleAnim.value,
                                                offsetX = offsetXAnim.value,
                                                offsetY = offsetYAnim.value
                                            ),
                                            zoomChange = zoomChange,
                                            panX = panChange.x,
                                            panY = panChange.y,
                                            containerWidth = size.width.toFloat(),
                                            containerHeight = size.height.toFloat()
                                        )
                                        snapZoomTo(next)
                                        event.changes.forEach { it.consume() }
                                    }
                                } while (event.changes.any { it.pressed })

                                if (didPinchInGesture &&
                                    scaleAnim.value > PdfZoomMath.MIN_SCALE &&
                                    PdfZoomMath.shouldSettleToFit(scaleAnim.value)
                                ) {
                                    animateZoomTo(
                                        PdfZoomTransform(
                                            scale = PdfZoomMath.MIN_SCALE,
                                            offsetX = 0f,
                                            offsetY = 0f
                                        ),
                                        durationMillis = 200
                                    )
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isLoading -> CircularProgressIndicator(color = Color.White)
                        renderError || renderedBitmap == null -> Text(
                            text = "Could not render this file.",
                            color = Color.White
                        )
                        else -> Image(
                            bitmap = renderedBitmap!!.asImageBitmap(),
                            contentDescription = entity.label,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = scaleAnim.value
                                    scaleY = scaleAnim.value
                                    translationX = offsetXAnim.value
                                    translationY = offsetYAnim.value
                                }
                        )
                    }
                }

                if (!isImage && pageCount > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { if (pageIndex > 0) pageIndex -= 1 },
                            enabled = pageIndex > 0
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous", tint = Color.White)
                        }
                        Text(
                            text = "${pageIndex + 1} / $pageCount",
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = EXAMS_TABULAR_NUMS),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        IconButton(
                            onClick = { if (pageIndex < pageCount - 1) pageIndex += 1 },
                            enabled = pageIndex < pageCount - 1
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next", tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}

fun copyExamExtractionPrompt(context: Context) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText("UniDeck Exam Prompt", ExamPaperCodec.AI_EXTRACTION_PROMPT))
}
