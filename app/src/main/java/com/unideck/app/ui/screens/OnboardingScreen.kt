package com.unideck.app.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.data.prefs.ThemeMode
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.domain.AttendanceHealth
import com.unideck.app.domain.PercentageFormatter
import com.unideck.app.notifications.ReminderScheduler
import com.unideck.app.ui.components.AnimalCompanionSpecies
import com.unideck.app.ui.components.excludeFromDragBack
import com.unideck.app.ui.components.AnimalCompanionView
import com.unideck.app.ui.components.AttendancePillOrder
import com.unideck.app.ui.components.CircularAttendanceRing
import com.unideck.app.ui.components.CompanionMood
import com.unideck.app.ui.components.ExpressiveSegmentedPillGroup
import com.unideck.app.ui.components.ExpressiveSwitch
import com.unideck.app.ui.components.UniDeckDatePickerDialog
import com.unideck.app.ui.components.attendanceActiveColors
import com.unideck.app.ui.components.bringIntoViewOnFocusWithMargin
import com.unideck.app.ui.components.healthColor
import com.unideck.app.ui.components.rememberUniDeckHaptics
import com.unideck.app.ui.theme.LocalUniDeckColors
import com.unideck.app.ui.theme.TABULAR_NUMS
import com.unideck.app.ui.theme.UniDeckFontOptions
import com.unideck.app.ui.theme.UniDeckPalettes
import com.unideck.app.ui.theme.resolveUniDeckFontOption
import com.unideck.app.ui.theme.resolveUniDeckPalette
import com.unideck.app.ui.theme.uniDeckFontScale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private const val ONBOARDING_STAGE_COUNT = 7
private val OnboardingDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy")

@Composable
fun OnboardingScreen(
    preferences: UserPreferences,
    initialSemester: SemesterEntity?,
    isReplay: Boolean = false,
    detectedBackupUri: Uri? = null,
    onRestoreDetectedBackup: (Uri) -> Unit = {},
    onSaveUserName: (String) -> Unit = {},
    onSelectCompanion: (String) -> Unit = {},
    onSetCompanionEnabled: (Boolean) -> Unit = {},
    onSetThemeMode: (ThemeMode) -> Unit = {},
    onSetAccentKey: (String) -> Unit = {},
    onSetDynamicMonet: (Boolean) -> Unit = {},
    onSetPaletteStyle: (String) -> Unit = {},
    onSetFontFamily: (String) -> Unit = {},
    onSetReminderLeadMinutes: (Int) -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onSetLiveClassNotificationEnabled: (Boolean) -> Unit = {},
    onAutoBackupFolderSelected: (Uri) -> Unit = {},
    onImportBackupClick: () -> Unit = {},
    onCompleteSetup: (
        semesterName: String,
        startEpochDay: Long?,
        endEpochDay: Long?,
        minAttendancePercent: Int,
        courseName: String,
        courseCode: String,
        initialStatus: String?
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onFinishReplay: () -> Unit = {}
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { ONBOARDING_STAGE_COUNT })

    var hasChosenCompanion by rememberSaveable(isReplay) { mutableStateOf(isReplay) }
    var noCompanionSelected by rememberSaveable { mutableStateOf(false) }
    var selectedCompanionKey by rememberSaveable(preferences.selectedCompanion) {
        mutableStateOf(AnimalCompanionSpecies.fromKey(preferences.selectedCompanion).key)
    }
    val canProceedFromStage1 = hasChosenCompanion || noCompanionSelected
    var draftName by rememberSaveable { mutableStateOf(preferences.userName) }

    var draftSemesterName by rememberSaveable { mutableStateOf(initialSemester?.name ?: "Sem 1") }
    var draftStartEpochDay by rememberSaveable { mutableStateOf(initialSemester?.startDateEpochDay) }
    var draftEndEpochDay by rememberSaveable { mutableStateOf(initialSemester?.endDateEpochDay) }
    var draftMinAttendance by rememberSaveable { mutableIntStateOf(75) }
    var draftCourseName by rememberSaveable { mutableStateOf("") }
    var draftCourseCode by rememberSaveable { mutableStateOf("") }
    var draftInitialStatus by rememberSaveable { mutableStateOf<String?>(null) }

    val activeStage = pagerState.targetPage.coerceIn(0, ONBOARDING_STAGE_COUNT - 1)
    val navigateToStage: (Int) -> Unit = { target ->
        val clamped = target.coerceIn(0, ONBOARDING_STAGE_COUNT - 1)
        val canNavigate = clamped == 0 || canProceedFromStage1
        if (canNavigate && clamped != pagerState.targetPage) {
            scope.launch {
                pagerState.animateScrollToPage(
                    page = clamped,
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = 380f)
                )
            }
        }
    }

    var activeTourItem by remember { mutableStateOf<BentoTourItem?>(null) }
    var lastDisplayedTourItem by remember { mutableStateOf<BentoTourItem?>(null) }
    if (activeTourItem != null) {
        lastDisplayedTourItem = activeTourItem
    }
    val isTourModalVisible = activeTourItem != null
    val supportsOsBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val tourBlurRadius by animateDpAsState(
        targetValue = if (isTourModalVisible && supportsOsBlur) 12.dp else 0.dp,
        animationSpec = tween(durationMillis = 220),
        label = "onboarding_tour_backdrop_blur"
    )
    val tourScrimAlpha by animateFloatAsState(
        targetValue = if (isTourModalVisible) {
            if (supportsOsBlur) 0.42f else 0.6f
        } else {
            0f
        },
        animationSpec = tween(durationMillis = 220),
        label = "onboarding_tour_backdrop_scrim"
    )

    BackHandler(enabled = isTourModalVisible || isReplay || activeStage > 0) {
        when {
            isTourModalVisible -> activeTourItem = null
            activeStage > 0 -> {
                haptics.tick()
                navigateToStage(activeStage - 1)
            }
            isReplay -> {
                haptics.tick()
                onFinishReplay()
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = cs.background
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (supportsOsBlur && tourBlurRadius > 0.dp) {
                        Modifier.blur(tourBlurRadius)
                    } else {
                        Modifier
                    }
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                // Top Bar: Stage indicator + conditional .unideck Restore + compact Skip action
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = cs.primaryContainer
                    ) {
                        Text(
                            text = "Stage ${activeStage + 1} of $ONBOARDING_STAGE_COUNT",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = TABULAR_NUMS
                            ),
                            color = cs.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (detectedBackupUri != null) {
                            Surface(
                                shape = CircleShape,
                                color = cs.secondaryContainer,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        haptics.tick()
                                        onRestoreDetectedBackup(detectedBackupUri)
                                    }
                                    .testTag("onboarding_restore_detected_backup")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Restore,
                                        contentDescription = "Restore .unideck backup",
                                        tint = cs.onSecondaryContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Restore .unideck",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = cs.onSecondaryContainer,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    haptics.tick()
                                    if (isReplay) {
                                        onFinishReplay()
                                    } else {
                                        if (!hasChosenCompanion) {
                                            onSetCompanionEnabled(false)
                                        }
                                        onSaveUserName(draftName.trim())
                                        onCompleteSetup(
                                            draftSemesterName.trim().ifBlank { "Sem 1" },
                                            draftStartEpochDay,
                                            draftEndEpochDay,
                                            draftMinAttendance,
                                            "",
                                            "",
                                            null
                                        )
                                    }
                                }
                                .padding(horizontal = 4.dp)
                                .testTag("onboarding_skip_button")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = cs.surfaceContainerHigh
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "Skip",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = cs.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = null,
                                        tint = cs.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                HorizontalPager(
                    state = pagerState,
                    flingBehavior = PagerDefaults.flingBehavior(state = pagerState),
                    userScrollEnabled = activeStage > 0 || canProceedFromStage1,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .excludeFromDragBack("onboarding_wizard_pager")
                ) { page ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clipToBounds()
                            .graphicsLayer {
                                val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                                    .absoluteValue
                                    .coerceIn(0f, 1f)
                                alpha = (1f - pageOffset * 1.35f).coerceIn(0f, 1f)
                                val s = 0.96f + 0.04f * (1f - pageOffset)
                                scaleX = s
                                scaleY = s
                            }
                    ) {
                    val pageScrollState = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(pageScrollState)
                            .padding(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        when (page) {
                            0 -> StageCompanionSelect(
                                selectedKey = selectedCompanionKey,
                                hasSelected = hasChosenCompanion,
                                noCompanion = noCompanionSelected,
                                onSelect = { speciesKey ->
                                    selectedCompanionKey = speciesKey
                                    hasChosenCompanion = true
                                    noCompanionSelected = false
                                    onSetCompanionEnabled(true)
                                    onSelectCompanion(speciesKey)
                                },
                                onToggleNoCompanion = { enabled ->
                                    noCompanionSelected = enabled
                                    if (enabled) {
                                        hasChosenCompanion = false
                                        onSetCompanionEnabled(false)
                                    } else {
                                        onSetCompanionEnabled(true)
                                    }
                                }
                            )

                            1 -> StageCharacterName(
                                speciesKey = selectedCompanionKey,
                                name = draftName,
                                onNameChange = { draftName = it }
                            )

                            2 -> StageThemeAndAccent(
                                preferences = preferences,
                                onSetThemeMode = onSetThemeMode,
                                onSetAccentKey = onSetAccentKey,
                                onSetDynamicMonet = onSetDynamicMonet,
                                onSetPaletteStyle = onSetPaletteStyle
                            )

                            3 -> StageFontSelection(
                                preferences = preferences,
                                isActivePage = pagerState.currentPage == 3 && !pagerState.isScrollInProgress,
                                scrollState = pageScrollState,
                                onSetFontFamily = onSetFontFamily
                            )

                            4 -> StageCompanionWalkthrough(
                                speciesKey = selectedCompanionKey,
                                userName = draftName.trim(),
                                hapticsEnabled = preferences.hapticsEnabled,
                                onOpenTourDetail = { activeTourItem = it }
                            )

                            5 -> StageBackupAndNotifications(
                                preferences = preferences,
                                onAutoBackupFolderSelected = onAutoBackupFolderSelected,
                                onSetReminderLeadMinutes = onSetReminderLeadMinutes
                            )

                            else -> StageInteractiveSemesterSetup(
                                speciesKey = selectedCompanionKey,
                                semesterName = draftSemesterName,
                                onSemesterNameChange = { draftSemesterName = it },
                                startEpochDay = draftStartEpochDay,
                                onStartEpochDayChange = { draftStartEpochDay = it },
                                endEpochDay = draftEndEpochDay,
                                onEndEpochDayChange = { draftEndEpochDay = it },
                                minAttendance = draftMinAttendance,
                                onMinAttendanceChange = { draftMinAttendance = it },
                                courseName = draftCourseName,
                                onCourseNameChange = { draftCourseName = it },
                                courseCode = draftCourseCode,
                                onCourseCodeChange = { draftCourseCode = it },
                                initialStatus = draftInitialStatus,
                                onInitialStatusChange = { draftInitialStatus = it },
                                onImportBackupClick = onImportBackupClick
                            )
                        }
                    }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Bottom Navigation: Back, Animated Dots, Next / Finish Setup (zero Skip button)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (activeStage > 0) {
                        OutlinedButton(
                            onClick = {
                                haptics.tick()
                                navigateToStage(activeStage - 1)
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.testTag("onboarding_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Previous stage",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Back", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Spacer(modifier = Modifier.width(84.dp))
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(ONBOARDING_STAGE_COUNT) { idx ->
                            val isSelected = idx == activeStage
                            val canTapDot = idx == 0 || canProceedFromStage1
                            val width by animateDpAsState(
                                targetValue = if (isSelected) 20.dp else 7.dp,
                                animationSpec = tween(durationMillis = 160),
                                label = "stageDotWidth_$idx"
                            )
                            val dotColor by animateColorAsState(
                                targetValue = if (isSelected) cs.primary else cs.outlineVariant,
                                animationSpec = tween(durationMillis = 160),
                                label = "stageDotColor_$idx"
                            )
                            Box(
                                modifier = Modifier
                                    .height(7.dp)
                                    .width(width)
                                    .clip(CircleShape)
                                    .background(dotColor)
                                    .clickable(enabled = canTapDot) {
                                        haptics.tick()
                                        navigateToStage(idx)
                                    }
                                    .testTag("onboarding_stage_dot_$idx")
                            )
                        }
                    }

                    val isLastStage = activeStage == ONBOARDING_STAGE_COUNT - 1
                    val canAdvance = activeStage != 0 || canProceedFromStage1
                    Button(
                        enabled = canAdvance,
                        onClick = {
                            if (activeStage == 1) {
                                onSaveUserName(draftName.trim())
                            }
                            if (isLastStage) {
                                haptics.confirm()
                                onSaveUserName(draftName.trim())
                                val normalizedEnd = if (
                                    draftStartEpochDay != null &&
                                    draftEndEpochDay != null &&
                                    draftEndEpochDay!! < draftStartEpochDay!!
                                ) {
                                    draftStartEpochDay
                                } else {
                                    draftEndEpochDay
                                }
                                onCompleteSetup(
                                    draftSemesterName.trim().ifBlank { "Sem 1" },
                                    draftStartEpochDay,
                                    normalizedEnd,
                                    draftMinAttendance,
                                    draftCourseName.trim(),
                                    draftCourseCode.trim(),
                                    draftInitialStatus
                                )
                            } else {
                                haptics.tick()
                                navigateToStage(activeStage + 1)
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag(
                            if (isLastStage) "onboarding_get_started_button" else "onboarding_next_button"
                        )
                    ) {
                        Text(
                            text = if (isLastStage) "Finish Setup" else "Next",
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (!isLastStage) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Next stage",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        if (tourScrimAlpha > 0.01f) {
            val scrimInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(cs.scrim.copy(alpha = tourScrimAlpha))
                    .clickable(
                        interactionSource = scrimInteraction,
                        indication = null
                    ) { activeTourItem = null }
                    .testTag("onboarding_tour_modal_scrim")
            )
        }

        AnimatedVisibility(
            visible = isTourModalVisible,
            enter = fadeIn(animationSpec = tween(durationMillis = 180)) +
                scaleIn(
                    initialScale = 0.86f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f)
                ),
            exit = fadeOut(animationSpec = tween(durationMillis = 140)) +
                scaleOut(
                    targetScale = 0.9f,
                    animationSpec = tween(durationMillis = 160)
                ),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp)
        ) {
            val detailItem = lastDisplayedTourItem ?: return@AnimatedVisibility
            BentoTourDetailModal(
                item = detailItem,
                onDismiss = {
                    haptics.tick()
                    activeTourItem = null
                }
            )
        }
        }
    }
}

@Composable
private fun BentoTourDetailModal(
    item: BentoTourItem,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainerHigh,
        border = BorderStroke(1.dp, cs.outlineVariant),
        shadowElevation = 10.dp,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 380.dp)
            .testTag("onboarding_tour_detail_modal_${item.key}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(cs.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = cs.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = cs.onSurface
                        )
                        Surface(
                            shape = CircleShape,
                            color = cs.secondaryContainer
                        ) {
                            Text(
                                text = item.badge,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("onboarding_tour_modal_close")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = cs.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item.details.forEach { bullet ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cs.surfaceContainerLow,
                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = bullet,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = cs.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                FilledTonalButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("onboarding_tour_modal_got_it")
                ) {
                    Text(
                        text = "Got it",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
private fun StageHeader(
    title: String,
    subtitle: String
) {
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = cs.onBackground
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant
        )
    }
}

@Composable
private fun StageCompanionSelect(
    selectedKey: String,
    hasSelected: Boolean,
    noCompanion: Boolean,
    onSelect: (String) -> Unit,
    onToggleNoCompanion: (Boolean) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()
    val companions = AnimalCompanionSpecies.entries

    StageHeader(
        title = "Pick a Study Buddy",
        subtitle = "Optional - change anytime."
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.alpha(if (noCompanion) 0.45f else 1f)
    ) {
        companions.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowItems.forEach { companion ->
                    val isSelected = !noCompanion && hasSelected && selectedKey == companion.key
                    val cardBg = if (isSelected) cs.primaryContainer else cs.surfaceContainerLow
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = cardBg,
                        border = if (isSelected) {
                            BorderStroke(2.dp, cs.primary)
                        } else {
                            BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.4f))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(132.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(enabled = !noCompanion) {
                                haptics.confirm()
                                onSelect(companion.key)
                            }
                            .testTag("onboarding_character_${companion.key}")
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = cs.primary,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(10.dp)
                                        .size(18.dp)
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp, vertical = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier.size(62.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AnimalCompanionView(
                                        species = companion.key,
                                        modifier = Modifier.fillMaxSize(),
                                        interactive = false,
                                        showBackdrop = false
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = companion.label,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (isSelected) cs.onPrimaryContainer else cs.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceContainer,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable {
                haptics.tick()
                onToggleNoCompanion(!noCompanion)
            }
            .testTag("onboarding_no_companion_row")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "No companion",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            ExpressiveSwitch(
                checked = noCompanion,
                onCheckedChange = { checked ->
                    haptics.tick()
                    onToggleNoCompanion(checked)
                },
                modifier = Modifier.testTag("onboarding_no_companion_switch")
            )
        }
    }
}

@Composable
private fun StageCharacterName(
    speciesKey: String,
    name: String,
    onNameChange: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val species = remember(speciesKey) { AnimalCompanionSpecies.fromKey(speciesKey) }
    val greetingPrompt = remember(species, name) {
        val trimmed = name.trim()
        if (trimmed.isNotEmpty()) {
            when (species) {
                AnimalCompanionSpecies.RABBIT -> "Hop-hop, $trimmed! Ready to keep your semester hopping smoothly!"
                AnimalCompanionSpecies.BEE -> "Bzzz, $trimmed! Sweet name - let's make this term golden!"
                AnimalCompanionSpecies.PENGUIN -> "Nice to meet you, $trimmed! We'll glide right through classes!"
                AnimalCompanionSpecies.CAT -> "Mrrrow, $trimmed! Cozy vibes ahead - let's get started!"
            }
        } else {
            when (species) {
                AnimalCompanionSpecies.RABBIT -> "Hop-hop! Nice to meet you - what should I call you?"
                AnimalCompanionSpecies.BEE -> "Bzzz! I'm buzzing to meet you - what's your name?"
                AnimalCompanionSpecies.PENGUIN -> "Waddle-hey! What should I call you, friend?"
                AnimalCompanionSpecies.CAT -> "Mrrrow~ Nice to meet you - what's your name?"
            }
        }
    }

    StageHeader(
        title = "Introduce Yourself",
        subtitle = "${species.label} wants to know who they're cheering for."
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainer,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AnimalCompanionView(
                species = species.key,
                modifier = Modifier.size(124.dp),
                interactive = true,
                showBackdrop = true
            )

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cs.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = greetingPrompt,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = cs.onPrimaryContainer,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }

            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 32) onNameChange(it) },
                label = { Text("Your name") },
                placeholder = { Text("e.g., Alex") },
                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewOnFocusWithMargin(32.dp)
                    .testTag("onboarding_name_input")
            )
        }
    }
}

@Composable
private fun StageThemeAndAccent(
    preferences: UserPreferences,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAccentKey: (String) -> Unit,
    onSetDynamicMonet: (Boolean) -> Unit,
    onSetPaletteStyle: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()
    val systemDark = isSystemInDarkTheme()
    val isDarkPreview = when (preferences.themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
    }
    val activePalette = remember(preferences.accentKey) {
        resolveUniDeckPalette(preferences.accentKey)
    }

    StageHeader(
        title = "Pick Your Style",
        subtitle = "Customize your theme, dynamic colors, and Material You palette."
    )

    // 1. Appearance Mode (System / Light / Dark)
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainer,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = when (preferences.themeMode) {
                            ThemeMode.SYSTEM -> Icons.Filled.BrightnessAuto
                            ThemeMode.LIGHT -> Icons.Filled.LightMode
                            ThemeMode.DARK -> Icons.Filled.DarkMode
                        },
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Appearance Mode",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = cs.onSurface
                    )
                }
                Text(
                    text = when (preferences.themeMode) {
                        ThemeMode.SYSTEM -> "System"
                        ThemeMode.LIGHT -> "Light"
                        ThemeMode.DARK -> "Dark"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = cs.primary
                )
            }

            val modes = listOf(
                ThemeMode.SYSTEM to "System",
                ThemeMode.LIGHT to "Light",
                ThemeMode.DARK to "Dark"
            )
            val selectedModeIndex = modes.indexOfFirst { it.first == preferences.themeMode }.coerceAtLeast(0)
            ExpressiveSegmentedPillGroup(
                items = modes.map { it.second },
                selectedIndex = selectedModeIndex,
                onSelect = { idx -> onSetThemeMode(modes[idx].first) },
                testTags = modes.map { "onboarding_theme_${it.first.name.lowercase()}" },
                showCheckmarkOnSelected = false,
                icons = listOf(
                    Icons.Filled.BrightnessAuto,
                    Icons.Filled.LightMode,
                    Icons.Filled.DarkMode
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Dark is easier on the eyes with sharper contrast.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                Surface(
                    shape = CircleShape,
                    color = cs.primaryContainer,
                    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.testTag("onboarding_dark_recommended_badge")
                ) {
                    Text(
                        text = "Dark · Recommended",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = cs.onPrimaryContainer,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }

    // 2. Dynamic Wallpaper Colors + 4-Quadrant Accent Swatches + Palette Style
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainer,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Dynamic Wallpaper Colors",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = cs.onSurface
                            )
                            Text(
                                text = "Match your Android Material You theme",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        ExpressiveSwitch(
                            checked = preferences.dynamicMonetEnabled,
                            onCheckedChange = onSetDynamicMonet,
                            modifier = Modifier.testTag("onboarding_dynamic_monet_switch")
                        )
                    }
                }
            }

            // Accent Swatches Section Header with active accent name readout
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (preferences.dynamicMonetEnabled) {
                            "Accent Swatches"
                        } else {
                            "Accent Swatches • ${activePalette.name}"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = cs.onSurface
                    )
                }
                if (preferences.dynamicMonetEnabled) {
                    Text(
                        text = "Dynamic",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurfaceVariant
                    )
                }
            }

            // Horizontal scrollable row of 4-quadrant circular Material You color wheels
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (preferences.dynamicMonetEnabled) 0.4f else 1f)
                    .excludeFromDragBack("onboarding_swatch_carousel")
                    .testTag("onboarding_swatch_carousel")
            ) {
                items(
                    items = UniDeckPalettes,
                    key = { it.key }
                ) { palette ->
                    val isSelected = !preferences.dynamicMonetEnabled && activePalette.key == palette.key
                    FourQuadrantTonalSwatch(
                        palette = palette,
                        isDark = isDarkPreview,
                        pureTheme = preferences.pitchBlackEnabled,
                        paletteStyle = preferences.paletteStyle,
                        selected = isSelected,
                        enabled = !preferences.dynamicMonetEnabled,
                        onClick = { onSetAccentKey(palette.key) }
                    )
                }
            }

            // Palette Style selector (Tonal Spot, Expressive, Vibrant)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Palette Style",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = cs.onSurface
                    )
                }
                val styles = listOf(
                    Triple("TonalSpot", "Tonal Spot", Icons.Filled.Palette),
                    Triple("Expressive", "Expressive", Icons.Filled.AutoAwesome),
                    Triple("Vibrant", "Vibrant", Icons.Filled.Bolt)
                )
                val activeStyleKey = if (preferences.paletteStyle == "Neutral") "Vibrant" else preferences.paletteStyle
                val selectedStyleIndex = styles.indexOfFirst { it.first == activeStyleKey }.coerceAtLeast(0)
                val styleListState = rememberLazyListState()
                LaunchedEffect(selectedStyleIndex) {
                    if (!styleListState.isScrollInProgress) {
                        val alreadyVisible = styleListState.layoutInfo.visibleItemsInfo.any { it.index == selectedStyleIndex }
                        if (!alreadyVisible) {
                            styleListState.animateScrollToItem(selectedStyleIndex)
                        }
                    }
                }
                LazyRow(
                    state = styleListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .excludeFromDragBack("onboarding_palette_style_row"),
                    contentPadding = PaddingValues(end = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(
                        items = styles,
                        key = { it.first }
                    ) { (styleKey, label, icon) ->
                        val isSelected = styleKey == activeStyleKey
                        val pillBg by animateColorAsState(
                            targetValue = if (isSelected) cs.primary else cs.surfaceContainerHigh,
                            animationSpec = tween(durationMillis = 170),
                            label = "paletteStyleBg_$styleKey"
                        )
                        val pillFg by animateColorAsState(
                            targetValue = if (isSelected) cs.onPrimary else cs.onSurface.copy(alpha = 0.85f),
                            animationSpec = tween(durationMillis = 170),
                            label = "paletteStyleFg_$styleKey"
                        )
                        Surface(
                            shape = CircleShape,
                            color = pillBg,
                            border = if (!isSelected) {
                                BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.8f))
                            } else {
                                null
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    haptics.tick()
                                    onSetPaletteStyle(styleKey)
                                }
                                .testTag("onboarding_palette_style_${styleKey.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = pillFg,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold
                                    ),
                                    color = pillFg,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private val OnboardingRecommendedPairingKeys: List<String> = listOf(
    "pairing_bricolage_inter",     // UniDeck Signature
    "pairing_sora_manrope",        // Neo Modern
    "pairing_familjen_instrument", // Editorial Grotesk
    "pairing_barlow_inter",        // Campus Condensed
    "pairing_space_geist"          // Tech Minimal
)

private val OnboardingSingleFontKeys: List<String> = listOf(
    "google_sans",
    "inter",
    "geist",
    "instrument_sans",
    "manrope",
    "bricolage_grotesque",
    "sora",
    "familjen_grotesk",
    "space_grotesk",
    "barlow_condensed"
)

@Composable
private fun StageFontSelection(
    preferences: UserPreferences,
    isActivePage: Boolean,
    scrollState: ScrollState,
    onSetFontFamily: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()
    val activeOption = remember(preferences.fontFamily) {
        resolveUniDeckFontOption(preferences.fontFamily)
    }
    val optionsByKey = remember { UniDeckFontOptions.associateBy { it.key } }
    val systemOption = remember(optionsByKey) {
        optionsByKey["system"] ?: UniDeckFontOptions.first()
    }
    val recommendedPairings = remember(optionsByKey) {
        OnboardingRecommendedPairingKeys.mapNotNull { optionsByKey[it] }
    }
    val singleFonts = remember(optionsByKey) {
        OnboardingSingleFontKeys.mapNotNull { optionsByKey[it] }
    }
    val singleFontKeySet = remember { OnboardingSingleFontKeys.toSet() }
    val currentFontKey by rememberUpdatedState(activeOption.key)
    val selectedBelowFoldRequester = remember { BringIntoViewRequester() }
    var didAutoScroll by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(isActivePage) {
        if (isActivePage && !didAutoScroll) {
            withFrameNanos { }
            if (currentFontKey in singleFontKeySet && !scrollState.isScrollInProgress) {
                selectedBelowFoldRequester.bringIntoView()
            }
            didAutoScroll = true
        }
    }

    StageHeader(
        title = "Choose Your Font",
        subtitle = "Pick a typography style with instant live preview."
    )

    // Live Font Preview Card
    val previewHeadingScale = uniDeckFontScale(activeOption.key, isHeading = true)
    val previewBodyScale = uniDeckFontScale(activeOption.key, isHeading = false)
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.primaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "LIVE PREVIEW - ${activeOption.label.uppercase()}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = activeOption.family,
                    fontSize = (11f * previewBodyScale).sp,
                    lineHeight = (14f * previewBodyScale).sp
                ),
                color = cs.onPrimaryContainer.copy(alpha = 0.8f)
            )
            Text(
                text = "CS 204 - Data Structures",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = activeOption.displayFamily,
                    fontSize = (18f * previewHeadingScale).sp,
                    lineHeight = (23f * previewHeadingScale).sp,
                    letterSpacing = (-0.25).sp,
                    fontFeatureSettings = TABULAR_NUMS
                ),
                color = cs.onPrimaryContainer
            )
            Text(
                text = "84.5% Attendance - 3 safe skips ahead",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Normal,
                    fontFamily = activeOption.family,
                    fontSize = (14f * previewBodyScale).sp,
                    lineHeight = (20f * previewBodyScale).sp,
                    fontFeatureSettings = TABULAR_NUMS
                ),
                color = cs.onPrimaryContainer
            )
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainer,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FontPickerOptionRow(
                option = systemOption,
                isSelected = systemOption.key == activeOption.key,
                compact = true,
                onClick = {
                    haptics.tick()
                    onSetFontFamily(systemOption.key)
                }
            )

            FontPickerSectionHeader(title = "Recommended Pairings")

            recommendedPairings.forEach { option ->
                FontPickerOptionRow(
                    option = option,
                    isSelected = option.key == activeOption.key,
                    onClick = {
                        haptics.tick()
                        onSetFontFamily(option.key)
                    }
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                color = cs.outlineVariant.copy(alpha = 0.35f)
            )

            FontPickerSectionHeader(title = "Single Fonts")

            singleFonts.forEach { option ->
                val isSelected = option.key == activeOption.key
                FontPickerOptionRow(
                    option = option,
                    isSelected = isSelected,
                    modifier = if (isSelected) {
                        Modifier.bringIntoViewRequester(selectedBelowFoldRequester)
                    } else {
                        Modifier
                    },
                    onClick = {
                        haptics.tick()
                        onSetFontFamily(option.key)
                    }
                )
            }
        }
    }
}

@Composable
private fun FontPickerSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge.copy(
            fontWeight = FontWeight.ExtraBold
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 0.dp)
    )
}

@Composable
private fun FontPickerOptionRow(
    option: com.unideck.app.ui.theme.UniDeckFontOption,
    isSelected: Boolean,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val cornerRadius = if (compact) 14.dp else 16.dp
    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = if (isSelected) cs.secondaryContainer else cs.surfaceContainerHigh,
        border = if (isSelected) BorderStroke(1.5.dp, cs.primary) else null,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(cornerRadius))
            .clickable(onClick = onClick)
            .testTag("onboarding_font_${option.key}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = if (compact) 9.dp else 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.FontDownload,
                    contentDescription = null,
                    tint = if (isSelected) cs.onSecondaryContainer else cs.onSurfaceVariant,
                    modifier = Modifier.size(if (compact) 16.dp else 18.dp)
                )
                val optionScale = uniDeckFontScale(option.key, isHeading = false)
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
                            fontFamily = option.displayFamily,
                            fontSize = ((if (compact) 13.5f else 14.5f) * optionScale).sp,
                            lineHeight = ((if (compact) 17.5f else 19f) * optionScale).sp
                        ),
                        color = if (isSelected) cs.onSecondaryContainer else cs.onSurface
                    )
                    val subtitleText = option.pairingLabel?.let { "$it - ${option.subtitle}" }
                        ?: option.subtitle
                    if (subtitleText.isNotBlank()) {
                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Normal,
                                fontFamily = option.family,
                                fontSize = (11.5f * optionScale).sp,
                                lineHeight = (15f * optionScale).sp
                            ),
                            color = if (isSelected) {
                                cs.onSecondaryContainer.copy(alpha = 0.8f)
                            } else {
                                cs.onSurfaceVariant
                            }
                        )
                    }
                }
            }
            if (isSelected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Selected",
                    tint = cs.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

private data class BentoTourItem(
    val key: String,
    val title: String,
    val badge: String,
    val icon: ImageVector,
    val summary: String,
    val details: List<String>
)

@Composable
private fun StageCompanionWalkthrough(
    speciesKey: String,
    userName: String,
    hapticsEnabled: Boolean,
    onOpenTourDetail: (BentoTourItem) -> Unit = {}
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalUniDeckColors.current
    val haptics = rememberUniDeckHaptics()
    val species = remember(speciesKey) { AnimalCompanionSpecies.fromKey(speciesKey) }
    val namePrefix = if (userName.isNotBlank()) "$userName, " else ""

    // Guided step-by-step state: 0 -> tap Pre, 1 -> tap Abs, 2 -> tap Can, 3 -> complete (free play)
    var tutorialStep by rememberSaveable { mutableIntStateOf(0) }
    var selectedStatus by rememberSaveable { mutableStateOf<String?>(null) }
    var buddyMood by remember { mutableStateOf(CompanionMood.IDLE) }

    val tutorialLogs = remember(selectedStatus) {
        if (selectedStatus != null) {
            listOf(
                AttendanceLogEntity(
                    courseId = 0L,
                    dateEpochDay = 0L,
                    status = selectedStatus!!
                )
            )
        } else {
            emptyList()
        }
    }
    val stats = remember(tutorialLogs) {
        AcademicCalculator.computeAttendanceStats(
            logs = tutorialLogs,
            thresholdPercent = 75,
            initialAttended = 4,
            initialTotal = 5
        )
    }

    val buddyBounce by animateFloatAsState(
        targetValue = when (selectedStatus) {
            AttendanceStatus.PRESENT -> 1.06f
            AttendanceStatus.ABSENT -> 0.96f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tourBuddyBounce"
    )

    val (coachStepLabel, coachMessage) = remember(tutorialStep, selectedStatus, species, namePrefix, stats) {
        if (buddyMood == CompanionMood.ANGRY) {
            "Whoa!" to "Careful with the pokes! Tap Pre, Abs, or Can below to test the card."
        } else {
            when (tutorialStep) {
                0 -> "Step 1 of 3 • Tap Pre" to
                    "${namePrefix}tap Pre (Present) on Environmental Science to log a class and boost your 75% buffer!"
                1 -> "Step 2 of 3 • Tap Abs" to
                    "Nice! Now tap Abs (Absent) to see how skipping shifts your stats and recovery count."
                2 -> "Step 3 of 3 • Tap Can" to
                    "Got it! Now tap Can (Cancelled) - cancelled classes never hurt your attendance."
                else -> "Tutorial Complete!" to when (selectedStatus) {
                    AttendanceStatus.PRESENT -> "Awesome! ${stats.present}/${stats.totalCounted} (${PercentageFormatter.formatInt(stats.present, stats.totalCounted)}) - safe above 75%. Keep experimenting!"
                    AttendanceStatus.ABSENT -> "Oof! ${stats.present}/${stats.totalCounted} (${PercentageFormatter.formatInt(stats.present, stats.totalCounted)}) - ${stats.classesNeeded} class needed to recover."
                    AttendanceStatus.CANCELLED -> "Class cancelled! Stays at ${stats.present}/${stats.totalCounted} (${PercentageFormatter.formatInt(stats.present, stats.totalCounted)}) with zero penalty."
                    else -> "Try tapping Pre, Abs, or Can anytime to see live attendance updates!"
                }
            }
        }
    }

    val bentoItems = remember {
        listOf(
            BentoTourItem(
                key = "buffer_targets",
                title = "Buffer & Targets",
                badge = "Attendance Engine",
                icon = Icons.Rounded.TrendingUp,
                summary = "Know safe skips or classes needed.",
                details = listOf(
                    "Tracks each course against your target threshold (default 75%).",
                    "Computes exact safe-skip buffer and classes needed to recover when below target.",
                    "Includes Skip Tomorrow forecasts, Multi-Day Leave Simulator, and 12-week heatmap analytics."
                )
            ),
            BentoTourItem(
                key = "scores_sgpa",
                title = "Scores & SGPA",
                badge = "Academic Calculator",
                icon = Icons.Rounded.School,
                summary = "Track exams & what-if grades.",
                details = listOf(
                    "Supports Theory (50/50) & Lab (60/40) schemes or custom component weights per course.",
                    "Calculates credit-weighted SGPA/CGPA and exact marks needed for your target grade.",
                    "Includes interactive What-If score sliders before finals."
                )
            ),
            BentoTourItem(
                key = "timetable",
                title = "Timetable",
                badge = "Weekly Schedule",
                icon = Icons.Rounded.Schedule,
                summary = "Weekly slots, notes & holidays.",
                details = listOf(
                    "Manages Mon–Sun recurring slots, multi-hour labs (2x/3x), rooms, and one-off extra classes.",
                    "Attach class notes directly to sessions and mark holidays or Mid-Sem / End-Sem exam windows.",
                    "Syncs automatically with home-screen widgets and smart class reminders."
                )
            ),
            BentoTourItem(
                key = "offline_first",
                title = "Offline-First",
                badge = "100% Private",
                icon = Icons.Rounded.Security,
                summary = "100% private on your device.",
                details = listOf(
                    "All attendance, scores, and notes live locally in Room & DataStore - zero accounts or tracking.",
                    "Export or restore full semesters anytime using portable .unideck and .json backups.",
                    "Share clean, zero-personal-data timetable files with classmates."
                )
            )
        )
    }

    StageHeader(
        title = "Your UniDeck Tour",
        subtitle = "${species.label} coaches you through logging a class."
    )

    // Part A: Study Buddy Coach + Interactive Attendance Tutorial Card
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainer,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Study Buddy + Live Coaching Bubble
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .graphicsLayer {
                            scaleX = buddyBounce
                            scaleY = buddyBounce
                        },
                    contentAlignment = Alignment.Center
                ) {
                    AnimalCompanionView(
                        species = species.key,
                        modifier = Modifier.fillMaxSize(),
                        interactive = true,
                        showBackdrop = true,
                        hapticsEnabled = hapticsEnabled,
                        onMoodChange = { buddyMood = it }
                    )
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = when {
                        buddyMood == CompanionMood.ANGRY -> cs.errorContainer
                        selectedStatus == AttendanceStatus.ABSENT -> ext.absentFill
                        selectedStatus == AttendanceStatus.PRESENT -> ext.presentFill
                        else -> cs.primaryContainer
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    val bubbleFg = when {
                        buddyMood == CompanionMood.ANGRY -> cs.onErrorContainer
                        selectedStatus == AttendanceStatus.ABSENT -> ext.absentContent
                        selectedStatus == AttendanceStatus.PRESENT -> ext.presentContent
                        else -> cs.onPrimaryContainer
                    }
                    AnimatedContent(
                        targetState = coachStepLabel to coachMessage,
                        transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(100)) },
                        label = "tour_coach_bubble"
                    ) { (stepLabel, msg) ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = stepLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = bubbleFg.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(end = 4.dp)
                            )
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = bubbleFg
                            )
                        }
                    }
                }
            }

            // Interactive Attendance Tutorial Card (Environmental Science • Dr. Doom)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ext.cardSurface,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_tour_attendance_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Top Row: Leading Icon + Environmental Science / EVS101 • Dr. Doom + CircularAttendanceRing
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(cs.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = null,
                                tint = cs.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Environmental Science",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 16.sp,
                                    lineHeight = 20.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "EVS101 • Dr. Doom",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        CircularAttendanceRing(
                            percentage = stats.percentage,
                            health = stats.health,
                            hasData = stats.totalCounted > 0,
                            size = 44.dp,
                            strokeWidth = 4.5.dp,
                            present = stats.present,
                            total = stats.totalCounted
                        )
                    }

                    // Live Stats + 75% Buffer Status Pill
                    val bunkPillBg = when {
                        selectedStatus == AttendanceStatus.CANCELLED -> ext.cancelledFill.copy(alpha = 0.72f)
                        stats.health == AttendanceHealth.DANGER -> ext.absentFill.copy(alpha = 0.65f)
                        stats.health == AttendanceHealth.MARGIN -> ext.margin.copy(alpha = 0.14f)
                        else -> ext.presentFill.copy(alpha = 0.65f)
                    }
                    val bunkTextColor = when {
                        selectedStatus == AttendanceStatus.CANCELLED -> ext.cancelledContent
                        else -> healthColor(stats.health)
                    }
                    val bufferSummary = when {
                        selectedStatus == AttendanceStatus.CANCELLED ->
                            "${stats.present}/${stats.totalCounted} attended • Cancelled (excluded)"
                        stats.health == AttendanceHealth.DANGER ->
                            "${stats.present}/${stats.totalCounted} attended • Need ${stats.classesNeeded} to hit 75%"
                        stats.safeBunks > 0 ->
                            "${stats.present}/${stats.totalCounted} attended • Safe (${stats.safeBunks} skip buffer)"
                        else ->
                            "${stats.present}/${stats.totalCounted} attended • On 75% target edge"
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = bunkPillBg,
                        modifier = Modifier.testTag("onboarding_tour_buffer_pill")
                    ) {
                        Text(
                            text = bufferSummary,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = TABULAR_NUMS
                            ),
                            color = bunkTextColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    // Interactive Can / Abs / Pre Material You Buttons with exact AttendanceScreen spring/push animations
                    val statusPills = AttendancePillOrder
                    val neutralBg = cs.surfaceContainerHigh
                    val neutralFg = cs.onSurfaceVariant

                    val interactionSources = remember { List(3) { MutableInteractionSource() } }
                    val pressed0 by interactionSources[0].collectIsPressedAsState()
                    val pressed1 by interactionSources[1].collectIsPressedAsState()
                    val pressed2 by interactionSources[2].collectIsPressedAsState()
                    val pressedStates = listOf(pressed0, pressed1, pressed2)
                    val pressedIdx = pressedStates.indexOfFirst { it }.takeIf { it >= 0 }

                    var pulseIdx by remember { mutableStateOf<Int?>(null) }
                    var pulseTick by remember { mutableIntStateOf(0) }
                    LaunchedEffect(pulseTick) {
                        if (pulseIdx != null) {
                            delay(260L)
                            pulseIdx = null
                        }
                    }
                    val focusIdx = pressedIdx ?: pulseIdx

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        statusPills.forEachIndexed { idx, (statusKey, label) ->
                            val isSelected = selectedStatus == statusKey
                            val isPressed = pressedStates[idx]
                            val isFocused = focusIdx == idx
                            val showSemantic = isSelected || isPressed

                            val (semanticSolidBg, semanticSolidFg) = ext.attendanceActiveColors(statusKey)
                            val semanticTintBg = when (statusKey) {
                                AttendanceStatus.PRESENT -> ext.presentFill
                                AttendanceStatus.ABSENT -> ext.absentFill
                                else -> ext.cancelledFill
                            }
                            val semanticTintFg = when (statusKey) {
                                AttendanceStatus.PRESENT -> ext.presentContent
                                AttendanceStatus.ABSENT -> ext.absentContent
                                else -> ext.cancelledContent
                            }

                            val pillBg = when {
                                isSelected -> semanticSolidBg
                                isPressed -> semanticTintBg
                                else -> neutralBg
                            }
                            val pillFg = when {
                                isSelected -> semanticSolidFg
                                isPressed -> semanticTintFg
                                else -> neutralFg
                            }
                            val targetWeight = when {
                                isFocused -> 1.14f
                                focusIdx != null -> 0.93f
                                else -> 1f
                            }
                            val pillWeight by animateFloatAsState(
                                targetValue = targetWeight,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                label = "tourPillWeight"
                            )
                            val targetNudge = when {
                                focusIdx == null || isFocused -> 0.dp
                                idx < focusIdx -> (-3.5).dp
                                else -> 3.5.dp
                            }
                            val pillNudgeState = animateDpAsState(
                                targetValue = targetNudge,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                label = "tourPillNudge"
                            )
                            val pillScaleState = animateFloatAsState(
                                targetValue = if (isPressed) 0.96f else 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                label = "tourPillScale"
                            )
                            val pillRadius by animateDpAsState(
                                targetValue = if (showSemantic || isFocused) 18.dp else 14.dp,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                label = "tourPillRadius"
                            )
                            val pillShape = RoundedCornerShape(pillRadius.coerceAtLeast(0.dp))

                            Surface(
                                shape = pillShape,
                                color = pillBg,
                                border = if (!showSemantic) {
                                    BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f))
                                } else {
                                    null
                                },
                                shadowElevation = if (isSelected) 2.dp else 0.dp,
                                modifier = Modifier
                                    .weight(pillWeight.coerceAtLeast(0.6f))
                                    .height(36.dp)
                                    .graphicsLayer {
                                        val s = pillScaleState.value
                                        scaleX = s
                                        scaleY = s
                                        translationX = pillNudgeState.value.toPx()
                                    }
                                    .clip(pillShape)
                                    .clickable(
                                        interactionSource = interactionSources[idx],
                                        indication = LocalIndication.current,
                                        onClick = {
                                            pulseIdx = idx
                                            pulseTick++
                                            haptics.forAttendanceStatus(statusKey)
                                            selectedStatus = statusKey
                                            when {
                                                tutorialStep == 0 && statusKey == AttendanceStatus.PRESENT -> tutorialStep = 1
                                                tutorialStep == 1 && statusKey == AttendanceStatus.ABSENT -> tutorialStep = 2
                                                tutorialStep == 2 && statusKey == AttendanceStatus.CANCELLED -> tutorialStep = 3
                                            }
                                        }
                                    )
                                    .testTag("onboarding_tour_${label.lowercase()}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
                                            fontSize = 13.sp
                                        ),
                                        color = pillFg,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Part B: "Everything Else Inside" Compact 2x2 Material You Mini-Bento Grid
    Text(
        text = "Everything Else Inside",
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
        color = cs.onBackground
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        bentoItems.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = cs.surfaceContainer,
                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable {
                                haptics.tick()
                                onOpenTourDetail(item)
                            }
                            .testTag("onboarding_bento_${item.key}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(cs.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = cs.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun hasPostNotificationsPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }
}

private fun openOnboardingNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    }
    runCatching { context.startActivity(intent) }.onFailure {
        val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
        runCatching { context.startActivity(fallback) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StageBackupAndNotifications(
    preferences: UserPreferences,
    onAutoBackupFolderSelected: (Uri) -> Unit,
    onSetReminderLeadMinutes: (Int) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            onAutoBackupFolderSelected(uri)
        }
    }

    var hasNotifPermission by remember { mutableStateOf(hasPostNotificationsPermission(context)) }
    var showPermissionDeniedHint by remember { mutableStateOf(false) }
    var pendingLeadMinutes by remember { mutableIntStateOf(if (preferences.reminderLeadMinutes > 0) preferences.reminderLeadMinutes else 10) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = hasPostNotificationsPermission(context)
                hasNotifPermission = granted
                if (granted) {
                    showPermissionDeniedHint = false
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        if (granted) {
            showPermissionDeniedHint = false
            onSetReminderLeadMinutes(pendingLeadMinutes)
        } else {
            showPermissionDeniedHint = true
            onSetReminderLeadMinutes(0)
        }
    }

    val remindersEnabled = preferences.reminderLeadMinutes > 0 && hasNotifPermission

    StageHeader(
        title = "Backups & Reminders",
        subtitle = "Keep automatic local .unideck snapshots and timely class alerts."
    )

    // Auto-Backup Card
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainer,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    tint = cs.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Local .unideck Auto-Backup",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = cs.onSurface
                    )
                    Text(
                        text = if (preferences.autoBackupEnabled && !preferences.autoBackupFolderName.isNullOrBlank()) {
                            "Saving to ${preferences.autoBackupFolderName}"
                        } else {
                            "Choose a local folder for rolling .unideck backups"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = cs.secondaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Tip: Create a dedicated new folder (e.g., \"UniDeck Backups\") in the picker so your snapshots stay tidy.",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
            FilledTonalButton(
                onClick = {
                    haptics.tick()
                    folderPickerLauncher.launch(null)
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (preferences.autoBackupEnabled) "Change Backup Folder" else "Choose Backup Folder",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    // Class Notifications & Reminders Card
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainer,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = cs.primary
                    )
                    Column {
                        Text(
                            text = "Enable Class Reminders",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = cs.onSurface
                        )
                        Text(
                            text = if (remindersEnabled) {
                                "Offline alert ${preferences.reminderLeadMinutes}m before class"
                            } else {
                                "Get offline alerts before scheduled classes"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                ExpressiveSwitch(
                    checked = remindersEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            val targetMinutes = if (pendingLeadMinutes > 0) pendingLeadMinutes else 10
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !hasPostNotificationsPermission(context)
                            ) {
                                pendingLeadMinutes = targetMinutes
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                showPermissionDeniedHint = false
                                onSetReminderLeadMinutes(targetMinutes)
                            }
                        } else {
                            onSetReminderLeadMinutes(0)
                        }
                    },
                    modifier = Modifier.testTag("onboarding_reminders_master_switch")
                )
            }

            AnimatedVisibility(visible = showPermissionDeniedHint && !hasNotifPermission) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cs.errorContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Notification permission denied. Enable it in system settings for class alerts.",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = cs.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(
                            onClick = {
                                haptics.tick()
                                openOnboardingNotificationSettings(context)
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("onboarding_open_notification_settings")
                        ) {
                            Text(
                                text = "Open Settings",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = remindersEnabled) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Lead Time",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurfaceVariant
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(5 to "5m", 10 to "10m", 15 to "15m", 30 to "30m").forEach { (mins, label) ->
                            val selected = preferences.reminderLeadMinutes == mins
                            Surface(
                                shape = CircleShape,
                                color = if (selected) cs.primaryContainer else cs.surfaceContainerHigh,
                                border = if (selected) BorderStroke(1.5.dp, cs.primary) else null,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        haptics.tick()
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            !ReminderScheduler.hasNotificationPermission(context)
                                        ) {
                                            pendingLeadMinutes = mins
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            onSetReminderLeadMinutes(mins)
                                        }
                                    }
                                    .testTag("onboarding_reminder_${label}")
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                                    ),
                                    color = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StageInteractiveSemesterSetup(
    speciesKey: String,
    semesterName: String,
    onSemesterNameChange: (String) -> Unit,
    startEpochDay: Long?,
    onStartEpochDayChange: (Long?) -> Unit,
    endEpochDay: Long?,
    onEndEpochDayChange: (Long?) -> Unit,
    minAttendance: Int,
    onMinAttendanceChange: (Int) -> Unit,
    courseName: String,
    onCourseNameChange: (String) -> Unit,
    courseCode: String,
    onCourseCodeChange: (String) -> Unit,
    initialStatus: String?,
    onInitialStatusChange: (String?) -> Unit,
    onImportBackupClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalUniDeckColors.current
    val haptics = rememberUniDeckHaptics()
    val species = remember(speciesKey) { AnimalCompanionSpecies.fromKey(speciesKey) }

    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

    if (showStartPicker) {
        UniDeckDatePickerDialog(
            initialEpochDay = startEpochDay ?: LocalDate.now().toEpochDay(),
            onDismiss = { showStartPicker = false },
            onDateSelected = { picked ->
                onStartEpochDayChange(picked)
                showStartPicker = false
            }
        )
    }
    if (showEndPicker) {
        UniDeckDatePickerDialog(
            initialEpochDay = endEpochDay ?: startEpochDay ?: LocalDate.now().plusMonths(4).toEpochDay(),
            onDismiss = { showEndPicker = false },
            onDateSelected = { picked ->
                onEndEpochDayChange(picked)
                showEndPicker = false
            }
        )
    }

    StageHeader(
        title = "First Semester & Class",
        subtitle = "${species.label} is ready - set your target (75% default) and log your first class."
    )

    // Semester & Optional Dates + 75% Default Target Card
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainer,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = semesterName,
                onValueChange = { if (it.length <= 28) onSemesterNameChange(it) },
                label = { Text("Semester Name") },
                placeholder = { Text("Sem 1") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewOnFocusWithMargin(32.dp)
                    .testTag("onboarding_semester_name_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Attendance Target",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = cs.onSurface
                    )
                    Text(
                        text = "Default 75%",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = {
                            if (minAttendance > 50) {
                                haptics.tick()
                                onMinAttendanceChange((minAttendance - 5).coerceAtLeast(50))
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease target")
                    }
                    Surface(
                        shape = CircleShape,
                        color = cs.primaryContainer
                    ) {
                        Text(
                            text = "$minAttendance%",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = TABULAR_NUMS
                            ),
                            color = cs.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            if (minAttendance < 95) {
                                haptics.tick()
                                onMinAttendanceChange((minAttendance + 5).coerceAtMost(95))
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase target")
                    }
                }
            }

            Text(
                text = "Semester Dates (Optional)",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = cs.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        haptics.tick()
                        showStartPicker = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = startEpochDay?.let { LocalDate.ofEpochDay(it).format(OnboardingDateFormatter) } ?: "Start (Optional)",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                OutlinedButton(
                    onClick = {
                        haptics.tick()
                        showEndPicker = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = endEpochDay?.let { LocalDate.ofEpochDay(it).format(OnboardingDateFormatter) } ?: "End (Optional)",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            if (startEpochDay != null || endEpochDay != null) {
                TextButton(
                    onClick = {
                        haptics.tick()
                        onStartEpochDayChange(null)
                        onEndEpochDayChange(null)
                    },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Clear dates")
                }
            }
        }
    }

    // Add First Class & Initial Can / Abs / Pre Attendance Card
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainer,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                Text(
                    text = "Add First Class (Optional)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = cs.onSurface
                )
            }

            OutlinedTextField(
                value = courseName,
                onValueChange = { if (it.length <= 48) onCourseNameChange(it) },
                label = { Text("Course Name") },
                placeholder = { Text("e.g., Data Structures") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewOnFocusWithMargin(32.dp)
                    .testTag("onboarding_course_name_input")
            )

            OutlinedTextField(
                value = courseCode,
                onValueChange = { if (it.length <= 16) onCourseCodeChange(it) },
                label = { Text("Course Code (Optional)") },
                placeholder = { Text("e.g., CS 204") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewOnFocusWithMargin(32.dp)
                    .testTag("onboarding_course_code_input")
            )

            if (courseName.isNotBlank()) {
                Text(
                    text = "Log Today's First Attendance",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AttendancePillOrder.forEach { (statusKey, label) ->
                        val isSelected = initialStatus == statusKey
                        val (activeBg, activeFg) = ext.attendanceActiveColors(statusKey)
                        Surface(
                            shape = RoundedCornerShape(if (isSelected) 18.dp else 14.dp),
                            color = if (isSelected) activeBg else cs.surfaceContainerHigh,
                            border = if (!isSelected) BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)) else null,
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(if (isSelected) 18.dp else 14.dp))
                                .clickable {
                                    haptics.forAttendanceStatus(statusKey)
                                    onInitialStatusChange(if (isSelected) null else statusKey)
                                }
                                .testTag("onboarding_first_status_${label.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold
                                    ),
                                    color = if (isSelected) activeFg else cs.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Secondary Returning-User Backup Import Action
    OutlinedButton(
        onClick = {
            haptics.tick()
            onImportBackupClick()
        },
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("onboarding_import_backup_button")
    ) {
        Icon(
            imageVector = Icons.Rounded.Restore,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "Already have a backup? Import .unideck / .json",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
