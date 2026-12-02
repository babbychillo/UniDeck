package com.unideck.app.ui.screens

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.notifications.ReminderScheduler
import com.unideck.app.ui.components.UniDeckDatePickerDialog
import com.unideck.app.ui.components.attendanceActiveColors
import com.unideck.app.ui.components.rememberUniDeckHaptics
import com.unideck.app.ui.theme.LocalUniDeckColors
import com.unideck.app.ui.theme.TABULAR_NUMS
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private const val ONBOARDING_PAGE_COUNT = 3
private val OnboardingDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy")

@Composable
fun OnboardingScreen(
    preferences: UserPreferences,
    initialSemester: SemesterEntity?,
    isReplay: Boolean = false,
    onSaveProfile: (String, Int?, Int?) -> Unit,
    onConfigureInitialSemester: (name: String, startEpochDay: Long?, endEpochDay: Long?) -> Unit,
    onSetReminderLeadMinutes: (Int) -> Unit,
    onAutoBackupFolderSelected: (Uri) -> Unit,
    onImportBackup: () -> Unit,
    onFinish: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { ONBOARDING_PAGE_COUNT })

    var draftName by rememberSaveable { mutableStateOf(preferences.userName) }
    var draftBirthMonth by rememberSaveable { mutableStateOf(preferences.birthMonth) }
    var draftBirthDay by rememberSaveable { mutableStateOf(preferences.birthDay) }

    var semesterSeeded by rememberSaveable { mutableStateOf(initialSemester != null) }
    var draftSemesterName by rememberSaveable { mutableStateOf(initialSemester?.name ?: "Sem 1") }
    var draftStartEpochDay by rememberSaveable { mutableStateOf(initialSemester?.startDateEpochDay) }
    var draftEndEpochDay by rememberSaveable { mutableStateOf(initialSemester?.endDateEpochDay) }
    var semesterEdited by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(initialSemester?.id) {
        if (!semesterSeeded && initialSemester != null && !semesterEdited) {
            draftSemesterName = initialSemester.name
            draftStartEpochDay = initialSemester.startDateEpochDay
            draftEndEpochDay = initialSemester.endDateEpochDay
            semesterSeeded = true
        }
    }

    val saveStepOneDrafts: () -> Unit = {
        val cleanedName = draftName.trim()
        if (cleanedName != preferences.userName ||
            draftBirthMonth != preferences.birthMonth ||
            draftBirthDay != preferences.birthDay
        ) {
            onSaveProfile(cleanedName, draftBirthMonth, draftBirthDay)
        }
        val cleanedSemName = draftSemesterName.trim().ifEmpty { initialSemester?.name ?: "Sem 1" }
        val normalizedEnd = if (draftStartEpochDay != null && draftEndEpochDay != null && draftEndEpochDay!! < draftStartEpochDay!!) {
            draftStartEpochDay
        } else {
            draftEndEpochDay
        }
        val semChanged = semesterEdited ||
            (initialSemester != null && (
                cleanedSemName != initialSemester.name ||
                    draftStartEpochDay != initialSemester.startDateEpochDay ||
                    normalizedEnd != initialSemester.endDateEpochDay
                ))
        if (semChanged) {
            onConfigureInitialSemester(cleanedSemName, draftStartEpochDay, normalizedEnd)
            semesterEdited = false
        }
    }

    BackHandler(enabled = isReplay || pagerState.currentPage > 0) {
        if (pagerState.currentPage > 0) {
            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
        } else if (isReplay) {
            saveStepOneDrafts()
            onFinish()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = cs.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                // Top Row: Step counter pill + Skip / Close button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = cs.primaryContainer
                    ) {
                        Text(
                            text = "Step ${pagerState.currentPage + 1} of $ONBOARDING_PAGE_COUNT",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = TABULAR_NUMS
                            ),
                            color = cs.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }

                    TextButton(
                        onClick = {
                            haptics.tick()
                            saveStepOneDrafts()
                            onFinish()
                        },
                        modifier = Modifier.testTag("onboarding_skip_button")
                    ) {
                        Text(
                            text = if (isReplay) "Close" else "Skip",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("onboarding_pager"),
                    userScrollEnabled = true
                ) { page ->
                    val pageScroll = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(pageScroll)
                            .padding(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        when (page) {
                            0 -> OnboardingStepProfileAndSemester(
                                name = draftName,
                                onNameChange = { draftName = it.take(40) },
                                birthMonth = draftBirthMonth,
                                birthDay = draftBirthDay,
                                onBirthdateChange = { m, d ->
                                    draftBirthMonth = m
                                    draftBirthDay = d
                                },
                                semesterName = draftSemesterName,
                                onSemesterNameChange = {
                                    draftSemesterName = it.take(40)
                                    semesterEdited = true
                                },
                                startEpochDay = draftStartEpochDay,
                                endEpochDay = draftEndEpochDay,
                                onStartEpochDayChange = {
                                    draftStartEpochDay = it
                                    if (it != null && draftEndEpochDay != null && draftEndEpochDay!! < it) {
                                        draftEndEpochDay = it
                                    }
                                    semesterEdited = true
                                },
                                onEndEpochDayChange = {
                                    draftEndEpochDay = it
                                    semesterEdited = true
                                }
                            )

                            1 -> OnboardingStepRemindersAndBackup(
                                reminderLeadMinutes = preferences.reminderLeadMinutes,
                                autoBackupFolderName = preferences.autoBackupFolderName,
                                hasAutoBackupFolder = !preferences.autoBackupFolderUri.isNullOrBlank(),
                                onSetReminderLeadMinutes = { mins ->
                                    haptics.confirm()
                                    onSetReminderLeadMinutes(mins)
                                },
                                onFolderSelected = { uri ->
                                    haptics.confirm()
                                    onAutoBackupFolderSelected(uri)
                                },
                                onImportBackup = {
                                    haptics.tick()
                                    onImportBackup()
                                }
                            )

                            else -> OnboardingStepQuickControls()
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Bottom navigation bar: Back, Step dots, Next / Start Using UniDeck
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (pagerState.currentPage > 0) {
                        OutlinedButton(
                            onClick = {
                                haptics.tick()
                                scope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.testTag("onboarding_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Previous step",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Back", fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        Spacer(modifier = Modifier.width(84.dp))
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(ONBOARDING_PAGE_COUNT) { idx ->
                            val isSelected = idx == pagerState.currentPage
                            val width by animateDpAsState(
                                targetValue = if (isSelected) 24.dp else 8.dp,
                                animationSpec = tween(durationMillis = 180),
                                label = "dotWidth_$idx"
                            )
                            val dotColor by animateColorAsState(
                                targetValue = if (isSelected) cs.primary else cs.outlineVariant,
                                animationSpec = tween(durationMillis = 180),
                                label = "dotColor_$idx"
                            )
                            Box(
                                modifier = Modifier
                                    .height(8.dp)
                                    .width(width)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                        }
                    }

                    val isLastPage = pagerState.currentPage == ONBOARDING_PAGE_COUNT - 1
                    Button(
                        onClick = {
                            if (pagerState.currentPage == 0) {
                                saveStepOneDrafts()
                            }
                            if (isLastPage) {
                                haptics.confirm()
                                saveStepOneDrafts()
                                onFinish()
                            } else {
                                haptics.tick()
                                scope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag(
                            if (isLastPage) "onboarding_get_started_button" else "onboarding_next_button"
                        )
                    ) {
                        Text(
                            text = if (isLastPage) "Start Using UniDeck" else "Next",
                            fontWeight = FontWeight.Bold
                        )
                        if (!isLastPage) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Next step",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingStepHeader(
    title: String,
    subtitle: String
) {
    val cs = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = cs.onBackground
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant
        )
    }
}

@Composable
private fun OnboardingStepProfileAndSemester(
    name: String,
    onNameChange: (String) -> Unit,
    birthMonth: Int?,
    birthDay: Int?,
    onBirthdateChange: (Int?, Int?) -> Unit,
    semesterName: String,
    onSemesterNameChange: (String) -> Unit,
    startEpochDay: Long?,
    endEpochDay: Long?,
    onStartEpochDayChange: (Long?) -> Unit,
    onEndEpochDayChange: (Long?) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var pickingStartDate by remember { mutableStateOf(false) }
    var pickingEndDate by remember { mutableStateOf(false) }

    if (pickingStartDate) {
        UniDeckDatePickerDialog(
            initialEpochDay = startEpochDay ?: LocalDate.now().toEpochDay(),
            onDismiss = { pickingStartDate = false },
            onDateSelected = { picked ->
                onStartEpochDayChange(picked)
                pickingStartDate = false
            }
        )
    }

    if (pickingEndDate) {
        UniDeckDatePickerDialog(
            initialEpochDay = endEpochDay ?: startEpochDay ?: LocalDate.now().plusMonths(4).toEpochDay(),
            onDismiss = { pickingEndDate = false },
            onDateSelected = { picked ->
                onEndEpochDayChange(picked)
                pickingEndDate = false
            }
        )
    }

    OnboardingStepHeader(
        title = "Profile & First Semester",
        subtitle = "100% offline attendance, timetable, and GPA tracker. Personalize your profile and semester dates below."
    )

    // Profile Card
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = onNameChange,
                label = { Text("Name or nickname (optional)") },
                placeholder = { Text("e.g., Alex, Priya, Sam") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = cs.primary
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_name_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Cake,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Birthdate (optional)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.onSurface
                    )
                }
                if (birthMonth != null && birthDay != null) {
                    TextButton(
                        onClick = { onBirthdateChange(null, null) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.testTag("onboarding_clear_birthdate")
                    ) {
                        Text("Clear", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            BirthdateMonthDayPickerRow(
                birthMonth = birthMonth,
                birthDay = birthDay,
                onBirthdateChange = onBirthdateChange
            )

            Text(
                text = "Stored 100% locally for daily greetings and a birthday wish.",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
        }
    }

    // Inline First Semester Card
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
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
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.School,
                    contentDescription = null,
                    tint = cs.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "First Semester",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.onSurface
                )
            }

            OutlinedTextField(
                value = semesterName,
                onValueChange = onSemesterNameChange,
                label = { Text("Semester name") },
                placeholder = { Text("e.g., Sem 1, Fall 2026") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_semester_name_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DateTileButton(
                    label = "Start date",
                    epochDay = startEpochDay,
                    onClick = { pickingStartDate = true },
                    onClear = if (startEpochDay != null) {
                        { onStartEpochDayChange(null) }
                    } else {
                        null
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("onboarding_semester_start_date")
                )
                DateTileButton(
                    label = "End date",
                    epochDay = endEpochDay,
                    onClick = { pickingEndDate = true },
                    onClear = if (endEpochDay != null) {
                        { onEndEpochDayChange(null) }
                    } else {
                        null
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("onboarding_semester_end_date")
                )
            }

            Text(
                text = "Optional dates help UniDeck hide classes before the term starts or after it finishes.",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DateTileButton(
    label: String,
    epochDay: Long?,
    onClick: () -> Unit,
    onClear: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val formatted = remember(epochDay) {
        epochDay?.let { LocalDate.ofEpochDay(it).format(OnboardingDateFormatter) } ?: "Optional"
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cs.surfaceContainerHigh,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
                if (onClear != null) {
                    Text(
                        text = "Clear",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onClear)
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = if (epochDay != null) cs.primary else cs.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = formatted,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (epochDay != null) FontWeight.SemiBold else FontWeight.Normal,
                        fontFeatureSettings = TABULAR_NUMS
                    ),
                    color = if (epochDay != null) cs.onSurface else cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun BirthdateMonthDayPickerRow(
    birthMonth: Int?,
    birthDay: Int?,
    onBirthdateChange: (Int?, Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    var monthMenuExpanded by remember { mutableStateOf(false) }
    var dayMenuExpanded by remember { mutableStateOf(false) }

    val selectedMonth = birthMonth?.takeIf { it in 1..12 }
    val maxDayInMonth = remember(selectedMonth) {
        if (selectedMonth == null) 31 else YearMonth.of(2024, selectedMonth).lengthOfMonth()
    }
    val selectedDay = birthDay?.coerceIn(1, maxDayInMonth)

    val monthLabel = remember(selectedMonth) {
        selectedMonth?.let {
            Month.of(it).getDisplayName(TextStyle.FULL, Locale.getDefault())
        } ?: "Month"
    }
    val dayLabel = selectedDay?.toString() ?: "Day"

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(modifier = Modifier.weight(1.35f)) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cs.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { monthMenuExpanded = true }
                    .testTag("birthdate_month_selector")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = monthLabel,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (selectedMonth != null) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = if (selectedMonth != null) cs.onSurface else cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = "Select month",
                        tint = cs.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            DropdownMenu(
                expanded = monthMenuExpanded,
                onDismissRequest = { monthMenuExpanded = false }
            ) {
                for (m in 1..12) {
                    val mName = Month.of(m).getDisplayName(TextStyle.FULL, Locale.getDefault())
                    DropdownMenuItem(
                        text = { Text(mName) },
                        onClick = {
                            monthMenuExpanded = false
                            val nextMax = YearMonth.of(2024, m).lengthOfMonth()
                            val clampedDay = (selectedDay ?: 1).coerceAtMost(nextMax)
                            onBirthdateChange(m, clampedDay)
                        }
                    )
                }
            }
        }

        Box(modifier = Modifier.weight(0.85f)) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cs.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(enabled = selectedMonth != null) { dayMenuExpanded = true }
                    .testTag("birthdate_day_selector")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = dayLabel,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (selectedDay != null) FontWeight.SemiBold else FontWeight.Normal,
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = if (selectedDay != null) cs.onSurface else cs.onSurfaceVariant
                    )
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = "Select day",
                        tint = cs.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            DropdownMenu(
                expanded = dayMenuExpanded,
                onDismissRequest = { dayMenuExpanded = false }
            ) {
                for (d in 1..maxDayInMonth) {
                    DropdownMenuItem(
                        text = { Text(d.toString()) },
                        onClick = {
                            dayMenuExpanded = false
                            onBirthdateChange(selectedMonth ?: 1, d)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingStepRemindersAndBackup(
    reminderLeadMinutes: Int,
    autoBackupFolderName: String?,
    hasAutoBackupFolder: Boolean,
    onSetReminderLeadMinutes: (Int) -> Unit,
    onFolderSelected: (Uri) -> Unit,
    onImportBackup: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalUniDeckColors.current
    val context = LocalContext.current

    var hasPermission by remember { mutableStateOf(ReminderScheduler.hasNotificationPermission(context)) }
    var lastChosenLead by rememberSaveable {
        mutableIntStateOf(if (reminderLeadMinutes > 0) reminderLeadMinutes else 10)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted || ReminderScheduler.hasNotificationPermission(context)
        if (hasPermission && reminderLeadMinutes == 0) {
            onSetReminderLeadMinutes(lastChosenLead)
        }
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            onFolderSelected(uri)
        }
    }

    OnboardingStepHeader(
        title = "Reminders & Local Backup",
        subtitle = "Stay on time for lectures and keep automatic offline .unideck backups safe on your phone."
    )

    // Class Reminders Card
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (reminderLeadMinutes > 0) cs.primaryContainer else cs.surfaceContainerHigh,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = if (reminderLeadMinutes > 0) cs.onPrimaryContainer else cs.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Class reminders",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.onSurface
                    )
                    Text(
                        text = if (reminderLeadMinutes > 0) {
                            "Notify $reminderLeadMinutes min before each class"
                        } else {
                            "Off — enable anytime in Settings"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
                Switch(
                    checked = reminderLeadMinutes > 0,
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onSetReminderLeadMinutes(lastChosenLead)
                            }
                        } else {
                            onSetReminderLeadMinutes(0)
                        }
                    },
                    modifier = Modifier.testTag("onboarding_reminders_switch")
                )
            }

            if (reminderLeadMinutes > 0 || hasPermission) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(5, 10, 15).forEach { minutes ->
                        val selected = reminderLeadMinutes == minutes
                        FilterChip(
                            selected = selected,
                            onClick = {
                                lastChosenLead = minutes
                                if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onSetReminderLeadMinutes(minutes)
                                }
                            },
                            label = {
                                Text(
                                    text = "$minutes min",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFeatureSettings = TABULAR_NUMS
                                    )
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboarding_lead_${minutes}_min")
                        )
                    }
                }
            }

            if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                FilledTonalButton(
                    onClick = {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_enable_notifications_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Allow Notifications", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    // Local Auto-Backup Card
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (hasAutoBackupFolder) ext.presentFill else cs.secondaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (hasAutoBackupFolder) Icons.Rounded.CheckCircle else Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = if (hasAutoBackupFolder) ext.presentContent else cs.onSecondaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Daily local auto-backup",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.onSurface
                    )
                    Text(
                        text = if (hasAutoBackupFolder) {
                            "Folder: ${autoBackupFolderName ?: "Selected folder"}"
                        } else {
                            "Save daily .unideck snapshots to a folder you choose (optional)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            FilledTonalButton(
                onClick = { folderPickerLauncher.launch(null) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_select_backup_folder")
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (hasAutoBackupFolder) "Change Backup Folder" else "Choose Auto-Backup Folder",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    // Restore Existing Backup Card
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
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
                    imageVector = Icons.Rounded.Restore,
                    contentDescription = null,
                    tint = cs.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Switching devices or reinstalling?",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.onSurface
                    )
                    Text(
                        text = "Restore your semesters, timetable, attendance & marks from a .unideck or .json file.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
            OutlinedButton(
                onClick = onImportBackup,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_restore_backup_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Restore,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Restore Existing Backup", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun OnboardingStepQuickControls() {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()
    var sampleStatus by rememberSaveable { mutableStateOf(AttendanceStatus.PRESENT) }

    OnboardingStepHeader(
        title = "Quick Controls Overview",
        subtitle = "Everything you need for daily attendance, notes, holidays, and GPA tracking — right at your fingertips."
    )

    // Interactive Can / Abs / Pre pill preview card
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "One-tap Attendance Pills",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.onSurface
                    )
                    Text(
                        text = "Try tapping Can, Abs, or Pre — cancelled classes don't affect your percentage.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val canWeight by animateFloatAsState(
                    targetValue = if (sampleStatus == AttendanceStatus.CANCELLED) 1.12f else 0.94f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "demoPillWeight_Can"
                )
                val absWeight by animateFloatAsState(
                    targetValue = if (sampleStatus == AttendanceStatus.ABSENT) 1.12f else 0.94f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "demoPillWeight_Abs"
                )
                val preWeight by animateFloatAsState(
                    targetValue = if (sampleStatus == AttendanceStatus.PRESENT) 1.12f else 0.94f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "demoPillWeight_Pre"
                )

                val ext = LocalUniDeckColors.current
                val (canBg, canFg) = ext.attendanceActiveColors(AttendanceStatus.CANCELLED)
                val (absBg, absFg) = ext.attendanceActiveColors(AttendanceStatus.ABSENT)
                val (preBg, preFg) = ext.attendanceActiveColors(AttendanceStatus.PRESENT)

                QuickDemoPill(
                    label = "Can",
                    selected = sampleStatus == AttendanceStatus.CANCELLED,
                    selectedBg = canBg,
                    selectedFg = canFg,
                    onClick = {
                        haptics.forAttendanceStatus(AttendanceStatus.CANCELLED)
                        sampleStatus = AttendanceStatus.CANCELLED
                    },
                    modifier = Modifier
                        .weight(canWeight.coerceAtLeast(0.6f))
                        .testTag("onboarding_demo_can")
                )
                QuickDemoPill(
                    label = "Abs",
                    selected = sampleStatus == AttendanceStatus.ABSENT,
                    selectedBg = absBg,
                    selectedFg = absFg,
                    onClick = {
                        haptics.forAttendanceStatus(AttendanceStatus.ABSENT)
                        sampleStatus = AttendanceStatus.ABSENT
                    },
                    modifier = Modifier
                        .weight(absWeight.coerceAtLeast(0.6f))
                        .testTag("onboarding_demo_abs")
                )
                QuickDemoPill(
                    label = "Pre",
                    selected = sampleStatus == AttendanceStatus.PRESENT,
                    selectedBg = preBg,
                    selectedFg = preFg,
                    onClick = {
                        haptics.forAttendanceStatus(AttendanceStatus.PRESENT)
                        sampleStatus = AttendanceStatus.PRESENT
                    },
                    modifier = Modifier
                        .weight(preWeight.coerceAtLeast(0.6f))
                        .testTag("onboarding_demo_pre")
                )
            }
        }
    }

    QuickControlSummaryRow(
        icon = Icons.Rounded.DoneAll,
        title = "All Pre & Named Holidays",
        description = "Mark an entire day present in one tap, or label campus holidays so they never count against you."
    )

    QuickControlSummaryRow(
        icon = Icons.Rounded.StickyNote2,
        title = "Class Notes",
        description = "Attach quick lecture topics, room updates, or assignment reminders directly to any scheduled class."
    )

    QuickControlSummaryRow(
        icon = Icons.Rounded.TrendingUp,
        title = "SGPA / CGPA Calculator",
        description = "Track weighted marks, simulate What-If target grades, and view cumulative CGPA across semesters."
    )
}

@Composable
private fun QuickDemoPill(
    label: String,
    selected: Boolean,
    selectedBg: Color,
    selectedFg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val bg = if (selected) selectedBg else cs.surfaceContainerHigh
    val fg = if (selected) selectedFg else cs.onSurfaceVariant
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "demoPillScale_$label"
    )
    val cornerRadius by animateDpAsState(
        targetValue = when {
            isPressed -> 18.dp
            selected -> 24.dp
            else -> 14.dp
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "demoPillCorner_$label"
    )
    val pillShape = RoundedCornerShape(cornerRadius.coerceAtLeast(0.dp))

    Surface(
        shape = pillShape,
        color = bg,
        border = if (selected) {
            BorderStroke(1.5.dp, selectedFg.copy(alpha = 0.45f))
        } else {
            BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.55f))
        },
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier
            .height(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(pillShape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = fg
            )
        }
    }
}

@Composable
private fun QuickControlSummaryRow(
    icon: ImageVector,
    title: String,
    description: String
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = cs.primaryContainer,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = cs.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
        }
    }
}
