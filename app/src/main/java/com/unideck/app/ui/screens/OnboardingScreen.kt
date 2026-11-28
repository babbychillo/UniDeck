package com.unideck.app.ui.screens

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Widgets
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.prefs.EmptyStateCompanion
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.notifications.BirthdayNotificationScheduler
import com.unideck.app.notifications.ReminderScheduler
import com.unideck.app.ui.components.CompanionMiniIcon
import com.unideck.app.ui.components.CompanionStageHost
import com.unideck.app.ui.components.rememberUniDeckHaptics
import com.unideck.app.ui.theme.LocalUniDeckColors
import com.unideck.app.ui.theme.TABULAR_NUMS
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

private const val ONBOARDING_PAGE_COUNT = 7

@Composable
fun OnboardingScreen(
    preferences: UserPreferences,
    isReplay: Boolean = false,
    onSelectCompanion: (EmptyStateCompanion) -> Unit,
    onSaveProfile: (String, Int?, Int?) -> Unit,
    onSetReminderLeadMinutes: (Int) -> Unit,
    onAutoBackupFolderSelected: (Uri) -> Unit,
    onFinish: (openNewSemester: Boolean) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalUniDeckColors.current
    val haptics = rememberUniDeckHaptics()
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { ONBOARDING_PAGE_COUNT })

    var draftName by rememberSaveable { mutableStateOf(preferences.userName) }
    var draftBirthMonth by rememberSaveable { mutableStateOf(preferences.birthMonth) }
    var draftBirthDay by rememberSaveable { mutableStateOf(preferences.birthDay) }
    var buddyReactionPulse by remember { mutableIntStateOf(0) }

    BackHandler(enabled = isReplay) {
        onFinish(false)
    }

    // Trigger a happy buddy hop/wiggle/sparkle on every page turn
    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage > 0) {
            buddyReactionPulse++
        }
    }

    val saveDraftProfileIfEdited: () -> Unit = {
        val cleaned = draftName.trim()
        if (cleaned != preferences.userName ||
            draftBirthMonth != preferences.birthMonth ||
            draftBirthDay != preferences.birthDay
        ) {
            onSaveProfile(cleaned, draftBirthMonth, draftBirthDay)
        }
    }

    val speechBubbleText = remember(pagerState.currentPage, draftName, preferences.emptyStateCompanion) {
        val name = draftName.trim()
        when (pagerState.currentPage) {
            0 -> "Hi! I'm your ${preferences.emptyStateCompanion.displayName} buddy — pick who hangs out with you!"
            1 -> if (name.isNotEmpty()) {
                "Nice to meet you, $name!"
            } else {
                "What should I call you? (Optional)"
            }
            2 -> if (name.isNotEmpty()) {
                "Want a nudge before class, $name?"
            } else {
                "Want a gentle nudge before class starts?"
            }
            3 -> "Keep automatic .unideck backups safe on your device."
            4 -> "Organize semesters, credits & home widgets."
            5 -> "Try tapping Can, Abs, or Pre below!"
            else -> if (name.isNotEmpty()) {
                "You're all set, $name! Ready to start?"
            } else {
                "You're all set! Ready to explore UniDeck?"
            }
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
                    .padding(horizontal = 24.dp, vertical = 8.dp)
            ) {
                // Top Row: Step counter pill + Skip button on every step
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = cs.surfaceContainerHigh
                    ) {
                        Text(
                            text = "${pagerState.currentPage + 1} / $ONBOARDING_PAGE_COUNT",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = TABULAR_NUMS
                            ),
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }

                    TextButton(
                        onClick = {
                            haptics.tick()
                            saveDraftProfileIfEdited()
                            onFinish(false)
                        },
                        modifier = Modifier.testTag("onboarding_skip_button")
                    ) {
                        Text(
                            text = if (isReplay) "Close" else "Skip",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = cs.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Upper Live Companion Host Stage (compact pure Canvas 60fps+)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ext.cardSurface,
                    border = if (ext.isPitchBlack) {
                        BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.4f))
                    } else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CompanionStageHost(
                            companion = preferences.emptyStateCompanion,
                            reactionTrigger = buddyReactionPulse,
                            isBirthdayMode = BirthdayNotificationScheduler.isUserBirthday(
                                draftBirthMonth,
                                draftBirthDay
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp)
                                .testTag("onboarding_companion_stage")
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        // Live reactive speech bubble
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = cs.secondaryContainer.copy(alpha = 0.85f)
                        ) {
                            AnimatedContent(
                                targetState = speechBubbleText,
                                transitionSpec = {
                                    fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                                },
                                label = "buddySpeechBubble"
                            ) { bubble ->
                                Text(
                                    text = bubble,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = cs.onSecondaryContainer,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 7-Step HorizontalPager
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
                            .padding(bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (page) {
                            0 -> OnboardingStepWelcomeAndBuddy(
                                selectedCompanion = preferences.emptyStateCompanion,
                                onSelectCompanion = { picked ->
                                    haptics.confirm()
                                    onSelectCompanion(picked)
                                    buddyReactionPulse++
                                }
                            )
                            1 -> OnboardingStepProfile(
                                name = draftName,
                                onNameChange = { draftName = it.take(40) },
                                birthMonth = draftBirthMonth,
                                birthDay = draftBirthDay,
                                onBirthdateChange = { m, d ->
                                    draftBirthMonth = m
                                    draftBirthDay = d
                                    if (m != null && d != null) buddyReactionPulse++
                                }
                            )
                            2 -> OnboardingStepNotifications(
                                reminderLeadMinutes = preferences.reminderLeadMinutes,
                                onSetReminderLeadMinutes = { mins ->
                                    haptics.confirm()
                                    onSetReminderLeadMinutes(mins)
                                    buddyReactionPulse++
                                }
                            )
                            3 -> OnboardingStepBackupFolder(
                                folderName = preferences.autoBackupFolderName,
                                hasFolder = !preferences.autoBackupFolderUri.isNullOrBlank(),
                                onFolderSelected = { uri ->
                                    haptics.confirm()
                                    onAutoBackupFolderSelected(uri)
                                    buddyReactionPulse++
                                }
                            )
                            4 -> OnboardingStepSemestersTimetable()
                            5 -> OnboardingStepDailyAttendanceDemo(
                                onDemoPillTap = { buddyReactionPulse++ }
                            )
                            else -> OnboardingStepWrapUp(
                                isReplay = isReplay,
                                onAddFirstSemester = {
                                    haptics.confirm()
                                    saveDraftProfileIfEdited()
                                    onFinish(true)
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Bottom Navigation Controls: Pill Indicators + Back / Next / Get Started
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
                                if (pagerState.currentPage == 1) saveDraftProfileIfEdited()
                                scope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.testTag("onboarding_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Previous step",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Back", fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        Spacer(modifier = Modifier.width(84.dp))
                    }

                    // Animated Material 3 expanding pill page indicators
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(ONBOARDING_PAGE_COUNT) { idx ->
                            val isSelected = idx == pagerState.currentPage
                            val width by animateDpAsState(
                                targetValue = if (isSelected) 22.dp else 7.dp,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                label = "dotWidth_$idx"
                            )
                            val dotColor by animateColorAsState(
                                targetValue = if (isSelected) cs.primary else cs.outlineVariant.copy(alpha = 0.65f),
                                animationSpec = tween(180),
                                label = "dotColor_$idx"
                            )
                            Box(
                                modifier = Modifier
                                    .height(7.dp)
                                    .width(width)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                        }
                    }

                    val isLastPage = pagerState.currentPage == ONBOARDING_PAGE_COUNT - 1
                    Button(
                        onClick = {
                            if (pagerState.currentPage == 1) {
                                saveDraftProfileIfEdited()
                            }
                            if (isLastPage) {
                                haptics.confirm()
                                saveDraftProfileIfEdited()
                                onFinish(false)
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
                            text = if (isLastPage) "Get Started" else "Next",
                            fontWeight = FontWeight.Bold
                        )
                        if (!isLastPage) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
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
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
            color = cs.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun OnboardingStepWelcomeAndBuddy(
    selectedCompanion: EmptyStateCompanion,
    onSelectCompanion: (EmptyStateCompanion) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalUniDeckColors.current

    Column(modifier = Modifier.fillMaxWidth()) {
        OnboardingStepHeader(
            title = "Welcome to UniDeck",
            subtitle = "100% offline attendance, timetable & GPA planner — your data stays privately on your device."
        )

        Text(
            text = "Pick your study buddy",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
            color = cs.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_buddy_picker")
        ) {
            items(
                items = EmptyStateCompanion.entries,
                key = { it.name }
            ) { buddy ->
                val isSelected = buddy == selectedCompanion
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) cs.primaryContainer else ext.cardSurface,
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) cs.primary else cs.outlineVariant.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .widthIn(min = 80.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectCompanion(buddy) }
                        .testTag("onboarding_buddy_${buddy.name.lowercase()}")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CompanionMiniIcon(
                            companion = buddy,
                            selected = isSelected,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = buddy.displayName,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (isSelected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingStepProfile(
    name: String,
    onNameChange: (String) -> Unit,
    birthMonth: Int?,
    birthDay: Int?,
    onBirthdateChange: (Int?, Int?) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalUniDeckColors.current

    Column(modifier = Modifier.fillMaxWidth()) {
        OnboardingStepHeader(
            title = "Make It Yours",
            subtitle = "Add your name for personal daily greetings (and your birthday if you'd like)."
        )

        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            label = { Text("Name or nickname (optional)") },
            placeholder = { Text("e.g., Alex, John, Sam") },
            leadingIcon = {
                Icon(imageVector = Icons.Filled.Person, contentDescription = null)
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_name_input")
        )

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ext.cardSurface,
            border = if (ext.isPitchBlack) BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.4f)) else null,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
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
                            imageVector = Icons.Filled.Cake,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Birthdate (optional)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
                    text = "Optional — stored privately on your device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun BirthdateMonthDayPickerRow(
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
                        imageVector = Icons.Filled.ExpandMore,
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
                        imageVector = Icons.Filled.ExpandMore,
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
private fun OnboardingStepNotifications(
    reminderLeadMinutes: Int,
    onSetReminderLeadMinutes: (Int) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalUniDeckColors.current
    val context = LocalContext.current
    var hasPermission by remember { mutableStateOf(ReminderScheduler.hasNotificationPermission(context)) }
    var lastChosenLead by rememberSaveable { mutableIntStateOf(if (reminderLeadMinutes > 0) reminderLeadMinutes else 10) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted || ReminderScheduler.hasNotificationPermission(context)
        if (hasPermission && reminderLeadMinutes == 0) {
            onSetReminderLeadMinutes(lastChosenLead)
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        OnboardingStepHeader(
            title = "Notifications & Reminders",
            subtitle = "Get timely local alerts before classes start and low-attendance warnings."
        )

        // Interactive Notification Permission Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ext.cardSurface,
            border = if (ext.isPitchBlack) BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.4f)) else null,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (hasPermission) ext.presentContent.copy(alpha = 0.18f) else cs.primaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (hasPermission) Icons.Filled.CheckCircle else Icons.Filled.NotificationsActive,
                                contentDescription = null,
                                tint = if (hasPermission) ext.presentContent else cs.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (hasPermission) "Notifications enabled" else "App Notifications",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (hasPermission) {
                                "Ready for class reminders & alerts"
                            } else {
                                "Allow local notifications on Android 13+"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (!hasPermission) {
                    FilledTonalButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                hasPermission = true
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_enable_notifications_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Enable App Notifications", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Class Reminders Quick Toggle + Lead Time Selector
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ext.cardSurface,
            border = if (ext.isPitchBlack) BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.4f)) else null,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Class Reminders",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (reminderLeadMinutes > 0) {
                                "Alert $reminderLeadMinutes min before each class"
                            } else {
                                "Currently off"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Switch(
                        checked = reminderLeadMinutes > 0,
                        onCheckedChange = { enabled ->
                            if (!enabled) {
                                onSetReminderLeadMinutes(0)
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPermission) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onSetReminderLeadMinutes(lastChosenLead)
                            }
                        },
                        modifier = Modifier.testTag("onboarding_class_reminders_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(5, 10, 15).forEach { mins ->
                        val selected = reminderLeadMinutes == mins
                        FilterChip(
                            selected = selected,
                            onClick = {
                                lastChosenLead = mins
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPermission) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onSetReminderLeadMinutes(mins)
                                }
                            },
                            label = {
                                Text(
                                    text = "$mins min",
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboarding_lead_${mins}m")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingStepBackupFolder(
    folderName: String?,
    hasFolder: Boolean,
    onFolderSelected: (Uri) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalUniDeckColors.current

    val folderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            onFolderSelected(treeUri)
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        OnboardingStepHeader(
            title = "Backup Folder",
            subtitle = "Save automatic local .unideck backups in any folder on your device."
        )

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ext.cardSurface,
            border = if (ext.isPitchBlack) BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.4f)) else null,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (hasFolder) ext.presentContent.copy(alpha = 0.18f) else cs.secondaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (hasFolder) Icons.Filled.CheckCircle else Icons.Filled.FolderOpen,
                                contentDescription = null,
                                tint = if (hasFolder) ext.presentContent else cs.onSecondaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (hasFolder) (folderName ?: "Folder selected") else "No backup folder selected",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (hasFolder) {
                                "Daily Auto-Backup is ready in this folder."
                            } else {
                                "Optional — you can also set this later in Settings."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                FilledTonalButton(
                    onClick = { folderLauncher.launch(null) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_select_backup_folder_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.FolderOpen,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (hasFolder) "Change Backup Folder" else "Select Backup Folder",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingStepSemestersTimetable() {
    Column(modifier = Modifier.fillMaxWidth()) {
        OnboardingStepHeader(
            title = "Semesters & Timetable",
            subtitle = "Everything stays neatly organized per semester with zero clutter."
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OnboardingBentoCard(
                icon = Icons.Filled.School,
                title = "Multi-Semester",
                body = "Switch or archive semesters with exact start & end dates.",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            OnboardingBentoCard(
                icon = Icons.Filled.Assessment,
                title = "Decimal Credits",
                body = "Add 1.5 or 2.5 credit courses with custom attendance targets.",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OnboardingBentoCard(
                icon = Icons.Filled.CalendarMonth,
                title = "Weekly Timetable",
                body = "Map lectures & labs once to auto-fill your Today view.",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            OnboardingBentoCard(
                icon = Icons.Filled.Widgets,
                title = "Home Widgets",
                body = "Glance at your next class and snapshot on your home screen.",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun OnboardingStepDailyAttendanceDemo(
    onDemoPillTap: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalUniDeckColors.current
    val haptics = rememberUniDeckHaptics()
    var demoStatus by remember { mutableStateOf<String?>(null) }

    val statusPills = remember {
        listOf(
            AttendanceStatus.CANCELLED to "Can",
            AttendanceStatus.ABSENT to "Abs",
            AttendanceStatus.PRESENT to "Pre"
        )
    }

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

    Column(modifier = Modifier.fillMaxWidth()) {
        OnboardingStepHeader(
            title = "Daily Attendance & Notes",
            subtitle = "Tap any pill below to feel the haptics and push-away motion."
        )

        // Mini Interactive Timeline Card Preview
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ext.cardSurface,
            border = if (ext.isPitchBlack) BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)) else null,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "CS201 • Data Structures",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "09:00 AM – 10:00 AM • Room LH-3",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = cs.secondaryContainer
                    ) {
                        Text(
                            text = when (demoStatus) {
                                AttendanceStatus.PRESENT -> "Marked Pre"
                                AttendanceStatus.ABSENT -> "Marked Abs"
                                AttendanceStatus.CANCELLED -> "Marked Can"
                                else -> "Tap a pill"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // Exact same expressive push-away pills as Today timeline
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    statusPills.forEachIndexed { idx, (statusKey, label) ->
                        val isSelected = demoStatus == statusKey
                        val isPressed = pressedStates[idx]
                        val isFocused = focusIdx == idx
                        val showSemantic = isSelected || isPressed

                        val semanticBg = when (statusKey) {
                            AttendanceStatus.PRESENT -> ext.presentContent
                            AttendanceStatus.ABSENT -> ext.absentContent
                            else -> ext.cancelledSelected
                        }
                        val semanticFg = when (statusKey) {
                            AttendanceStatus.PRESENT -> if (ext.isDark) Color(0xFF032112) else Color.White
                            else -> Color.White
                        }

                        val targetWeight = when {
                            focusIdx == null -> 1f
                            isFocused -> 1.24f
                            else -> 0.88f
                        }
                        val animatedWeight by animateFloatAsState(
                            targetValue = targetWeight,
                            animationSpec = spring(
                                dampingRatio = 0.56f,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "demoWeight_$statusKey"
                        )
                        val animatedScaleY by animateFloatAsState(
                            targetValue = if (isFocused) 1.05f else 1f,
                            animationSpec = spring(
                                dampingRatio = 0.6f,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "demoScaleY_$statusKey"
                        )
                        val bgColor by animateColorAsState(
                            targetValue = if (showSemantic) semanticBg else cs.surfaceContainerHigh,
                            animationSpec = tween(160, easing = FastOutSlowInEasing),
                            label = "demoBg_$statusKey"
                        )
                        val fgColor by animateColorAsState(
                            targetValue = if (showSemantic) semanticFg else cs.onSurfaceVariant,
                            animationSpec = tween(160, easing = FastOutSlowInEasing),
                            label = "demoFg_$statusKey"
                        )

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = bgColor,
                            modifier = Modifier
                                .weight(animatedWeight)
                                .height(38.dp)
                                .graphicsLayer { scaleY = animatedScaleY }
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(
                                    interactionSource = interactionSources[idx],
                                    indication = null
                                ) {
                                    if (statusKey == AttendanceStatus.ABSENT) {
                                        haptics.reject()
                                    } else {
                                        haptics.confirm()
                                    }
                                    pulseIdx = idx
                                    pulseTick++
                                    demoStatus = if (demoStatus == statusKey) null else statusKey
                                    onDemoPillTap()
                                }
                                .testTag("onboarding_demo_pill_${label.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    ),
                                    color = fgColor
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OnboardingFeatureTile(
            icon = Icons.Filled.DoneAll,
            title = "All Pre & Holidays",
            body = "Mark a day Present in one tap or log named holidays with Undo."
        )
        Spacer(modifier = Modifier.height(10.dp))
        OnboardingFeatureTile(
            icon = Icons.Filled.StickyNote2,
            title = "Class Notes",
            body = "Save reminders or quiz topics on any class card anytime."
        )
    }
}

@Composable
private fun OnboardingStepWrapUp(
    isReplay: Boolean,
    onAddFirstSemester: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        OnboardingStepHeader(
            title = "Bunk Math, Scores & Themes",
            subtitle = "Everything else you need to cruise through the semester."
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OnboardingBentoCard(
                icon = Icons.Filled.TrendingUp,
                title = "Bunk & Recovery",
                body = "Live safe-bunk counts and classes needed to hit target.",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            OnboardingBentoCard(
                icon = Icons.Filled.Assessment,
                title = "Scores & SGPA",
                body = "Log internals & run What-If SGPA/CGPA simulations.",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OnboardingBentoCard(
                icon = Icons.Filled.Share,
                title = "Share Timetable",
                body = "Send a clean semester timetable with zero personal data.",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            OnboardingBentoCard(
                icon = Icons.Filled.Palette,
                title = "Themes & Icons",
                body = "Dynamic Material You colors, dark themes & 30+ app icons.",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        if (!isReplay) {
            Spacer(modifier = Modifier.height(18.dp))
            FilledTonalButton(
                onClick = onAddFirstSemester,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_add_first_semester_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Celebration,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add First Semester", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun OnboardingFeatureTile(
    icon: ImageVector,
    title: String,
    body: String
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalUniDeckColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ext.cardSurface,
        border = if (ext.isPitchBlack) BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.4f)) else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = cs.primaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun OnboardingBentoCard(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalUniDeckColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ext.cardSurface,
        border = if (ext.isPitchBlack) BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.4f)) else null,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = cs.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
