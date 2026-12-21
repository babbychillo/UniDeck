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
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
import com.unideck.app.ui.components.rememberUniDeckHaptics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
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
    onDeletePaper: (ExamPaperEntity) -> Unit,
    onOpenPyqViewer: (PyqFileEntity) -> Unit,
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
                    text = "Stored only on this device · excluded from .unideck backups",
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
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(36.dp)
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

@Composable
private fun PyqFileCard(
    entity: PyqFileEntity,
    isReadOnly: Boolean,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val isPdf = entity.fileType.equals("PDF", ignoreCase = true)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpen)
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
            if (!isReadOnly) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(36.dp)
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
    var rawText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ExamPaperCategory?>(null) }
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
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
                .verticalScroll(rememberScrollState()),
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
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ExamPaperCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = {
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
            if (livePreviewPaper != null && suggestedCategory != null && suggestedCategory != selectedCategory) {
                val detectedMarks = ExamPaperCodec.formatMark(livePreviewPaper.resolvedMaxMarks())
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cs.secondaryContainer.copy(alpha = 0.7f),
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
                            text = "$detectedMarks marks detected · Suggested: ${suggestedCategory.label}",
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
                                }
                                .testTag("exams_apply_suggested_tag_btn")
                        ) {
                            Text(
                                text = "Switch to ${suggestedCategory.label}",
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
                modifier = Modifier.fillMaxWidth()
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
                            fallbackCategory = selectedCategory ?: ExamPaperCategory.OTHER,
                            fallbackYear = yearTag
                        ).onSuccess { parsed ->
                            onSaveParsed(parsed)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamPaperEstimatorSheet(
    entity: ExamPaperEntity,
    isReadOnly: Boolean,
    onDismiss: () -> Unit,
    onSave: (ExamPaperEntity) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initialPaper = remember(entity.contentJson) { ExamPaperCodec.decode(entity.contentJson) }
    var workingPaper by remember(entity.id, entity.contentJson) { mutableStateOf(initialPaper) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow,
        tonalElevation = 0.dp,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        val paper = workingPaper
        if (paper == null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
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

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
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
                        color = cs.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cs.primaryContainer
                ) {
                    Text(
                        text = "~${ExamPaperCodec.formatMark(estimatedTotal)} / ${ExamPaperCodec.formatMark(maxTotal)}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = EXAMS_TABULAR_NUMS
                        ),
                        color = cs.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))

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
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cs.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Q${q.number} · ${ExamPaperCodec.formatMark(q.maxMarks)} marks" +
                                            if (q.isOrQuestion()) " (OR — best branch counts)" else "",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFeatureSettings = EXAMS_TABULAR_NUMS
                                        ),
                                        color = cs.primary
                                    )
                                    Text(
                                        text = q.text,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurface
                                    )
                                }
                                if (q.parts.isEmpty()) {
                                    var inputText by remember(q.id) {
                                        mutableStateOf(q.expectedMarks?.let { ExamPaperCodec.formatMark(it) }.orEmpty())
                                    }
                                    OutlinedTextField(
                                        value = inputText,
                                        onValueChange = { raw ->
                                            val filtered = raw.filter { it.isDigit() || it == '.' }.take(5)
                                            inputText = filtered
                                            val clamped = ExamPaperCodec.clampMarks(filtered, q.maxMarks)
                                            workingPaper = paper.copy(
                                                questions = paper.questions.map { item ->
                                                    if (item.id == q.id) item.copy(expectedMarks = clamped) else item
                                                }
                                            )
                                        },
                                        enabled = !isReadOnly,
                                        label = { Text("/${ExamPaperCodec.formatMark(q.maxMarks)}") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        textStyle = MaterialTheme.typography.bodySmall.copy(
                                            fontFeatureSettings = EXAMS_TABULAR_NUMS
                                        ),
                                        modifier = Modifier.width(86.dp)
                                    )
                                }
                            }

                            if (q.parts.isNotEmpty()) {
                                q.parts.forEach { part ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                                        OutlinedTextField(
                                            value = partText,
                                            onValueChange = { raw ->
                                                val filtered = raw.filter { it.isDigit() || it == '.' }.take(5)
                                                partText = filtered
                                                val clamped = ExamPaperCodec.clampMarks(filtered, part.maxMarks)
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
                                            },
                                            enabled = !isReadOnly,
                                            label = { Text("/${ExamPaperCodec.formatMark(part.maxMarks)}") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            textStyle = MaterialTheme.typography.bodySmall.copy(
                                                fontFeatureSettings = EXAMS_TABULAR_NUMS
                                            ),
                                            modifier = Modifier.width(86.dp)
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
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = yearTag,
                    onValueChange = { yearTag = it.take(12) },
                    label = { Text("Year (optional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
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
fun PyqViewerDialog(
    entity: PyqFileEntity,
    file: File,
    onDismiss: () -> Unit
) {
    val isImage = entity.fileType.equals("IMAGE", ignoreCase = true)
    var pageIndex by remember(file) { mutableIntStateOf(0) }
    var pageCount by remember(file) { mutableIntStateOf(1) }
    var rotationTurns by remember(file) { mutableIntStateOf(0) }
    var renderedBitmap by remember(file) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember(file) { mutableStateOf(true) }
    var renderError by remember(file) { mutableStateOf(false) }

    var scale by remember(file, pageIndex) { mutableFloatStateOf(1f) }
    var offsetX by remember(file, pageIndex) { mutableFloatStateOf(0f) }
    var offsetY by remember(file, pageIndex) { mutableFloatStateOf(0f) }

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
                    IconButton(onClick = { rotationTurns = (rotationTurns + 1) % 4 }) {
                        Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = "Rotate", tint = Color.White)
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .pointerInput(file, pageIndex) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (scale * zoom).coerceIn(1f, 5f)
                                scale = nextScale
                                if (nextScale > 1f) {
                                    offsetX += pan.x
                                    offsetY += pan.y
                                } else {
                                    offsetX = 0f
                                    offsetY = 0f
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
                                    scaleX = scale
                                    scaleY = scale
                                    translationX = offsetX
                                    translationY = offsetY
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
