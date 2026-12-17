package com.unideck.app.ui.screens

import android.content.ClipData
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unideck.app.data.local.ClassScheduleEntity
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.ui.components.ThemedQrCodeBox
import com.unideck.app.ui.components.createThemedQrShareUri
import com.unideck.app.ui.components.decodeQrFromUri
import com.unideck.app.ui.components.excludeFromDragBack
import com.unideck.app.ui.components.IconAnimationType
import com.unideck.app.ui.components.expressiveIconTap
import com.unideck.app.ui.components.rememberUniDeckHaptics
import com.unideck.app.ui.theme.TABULAR_NUMS
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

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
    onShareSemesters: (List<Long>) -> Unit,
    onGenerateShareCode: suspend (List<Long>) -> Result<String> = {
        Result.failure(IllegalStateException("Share code unavailable"))
    },
    onImportShareCode: (String) -> Boolean = { false }
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val shortDateFormatter = remember { DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()) }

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

    var generatedShareCode by remember { mutableStateOf<String?>(null) }
    var showImportCodeDialog by remember { mutableStateOf(false) }

    LaunchedEffect(targetSemesterIds, allCourses, allSchedules) {
        generatedShareCode = if (targetSemesterIds.isNotEmpty()) {
            onGenerateShareCode(targetSemesterIds).getOrNull()
        } else {
            null
        }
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
                colors = TopAppBarDefaults.topAppBarColors(containerColor = cs.background),
                actions = {
                    TextButton(
                        onClick = {
                            haptics.tick()
                            showImportCodeDialog = true
                        },
                        modifier = Modifier.testTag("import_share_code_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.QrCodeScanner,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Import Code",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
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
                                onShareSemesters(targetSemesterIds)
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

            val currentShareCode = generatedShareCode
            if (currentShareCode != null) {
                item(key = "share_qr_code_card") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = cs.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Offline Code & QR",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = cs.primaryContainer
                                ) {
                                    Text(
                                        text = "100% Offline",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = cs.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            ThemedQrCodeBox(
                                content = currentShareCode,
                                modifier = Modifier
                                    .size(216.dp)
                                    .testTag("themed_share_qr_box")
                            )

                            Text(
                                text = "Classmates can scan or import this QR image or paste the copied code to get all courses and timetable slots.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        haptics.confirm()
                                        clipboard.setText(AnnotatedString(currentShareCode))
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Share code copied")
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("copy_share_code_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Copy Code",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        haptics.confirm()
                                        scope.launch {
                                            val qrUri = createThemedQrShareUri(
                                                context = context,
                                                content = currentShareCode,
                                                filePrefix = semesters.firstOrNull { it.id in targetIdSet }?.name ?: "unideck",
                                                backgroundColor = cs.surfaceContainerLowest,
                                                moduleColor = cs.onSurface,
                                                eyeColor = cs.primary
                                            )
                                            if (qrUri != null) {
                                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "image/png"
                                                    putExtra(Intent.EXTRA_STREAM, qrUri)
                                                    putExtra(Intent.EXTRA_TEXT, currentShareCode)
                                                    clipData = ClipData.newRawUri("UniDeck QR", qrUri)
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                }
                                                runCatching {
                                                    context.startActivity(Intent.createChooser(sendIntent, "Share Timetable QR"))
                                                }
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("share_qr_image_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.QrCode2,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Share QR",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1
                                    )
                                }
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
                            text = "Shared .unideck files include only courses, schedules, and exam dates — attendance logs, marks, and personal settings stay private on your device.",
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showImportCodeDialog) {
        var codeInput by remember { mutableStateOf("") }
        var decodeError by remember { mutableStateOf<String?>(null) }
        val qrImagePicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.GetContent()
        ) { uri ->
            if (uri != null) {
                scope.launch {
                    val decoded = decodeQrFromUri(context, uri)
                    if (decoded == null) {
                        decodeError = "No QR code found in that image"
                    } else if (onImportShareCode(decoded)) {
                        showImportCodeDialog = false
                    } else {
                        decodeError = "QR code is not a valid UniDeck timetable"
                    }
                }
            }
        }

        AlertDialog(
            onDismissRequest = { showImportCodeDialog = false },
            title = {
                Text(
                    text = "Import Timetable Code",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Paste a UniDeck share code (UNIDECK1:...) or pick a shared QR image from your gallery.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = {
                            codeInput = it
                            decodeError = null
                        },
                        label = { Text("Share code") },
                        placeholder = { Text("UNIDECK1:...") },
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("import_share_code_input")
                    )
                    if (decodeError != null) {
                        Text(
                            text = decodeError!!,
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.error
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            haptics.tick()
                            qrImagePicker.launch("image/*")
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pick_qr_image_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Image,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Pick QR Image from Gallery",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.confirm()
                        if (onImportShareCode(codeInput)) {
                            showImportCodeDialog = false
                        } else {
                            decodeError = "Invalid UniDeck share code"
                        }
                    },
                    enabled = codeInput.isNotBlank(),
                    modifier = Modifier.testTag("confirm_import_share_code_button")
                ) {
                    Text("Import")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportCodeDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
