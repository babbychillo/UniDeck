package com.unideck.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.data.local.formatDateRange
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.ui.theme.LocalUniDeckColors
import com.unideck.app.ui.theme.TABULAR_NUMS
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * Material 3 Expressive Hybrid Time Picker Dialog.
 * Opens in a snapped Clock-app-style vertical drum/wheel picker & presets view by default
 * with a one-tap toggle to a polished Radial Clock Dial, keeping the selected time synchronized.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun UniDeckTimePickerDialog(
    title: String,
    initialMinutes: Int,
    is24Hour: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (minutesFromMidnight: Int) -> Unit,
    referenceStartMinutes: Int? = null
) {
    val safeInitial = initialMinutes.coerceIn(0, 1439)
    var selectedMinutes by remember(safeInitial) { mutableIntStateOf(safeInitial) }
    var useDialMode by remember { mutableStateOf(false) }
    val haptics = rememberUniDeckHaptics()
    val cs = MaterialTheme.colorScheme

    val pickerColors = TimePickerDefaults.colors(
        clockDialColor = cs.surfaceContainerHighest,
        selectorColor = cs.primary,
        containerColor = cs.surfaceContainerHigh,
        periodSelectorBorderColor = cs.outline,
        periodSelectorSelectedContainerColor = cs.primaryContainer,
        periodSelectorSelectedContentColor = cs.onPrimaryContainer,
        periodSelectorUnselectedContainerColor = cs.surfaceContainer,
        periodSelectorUnselectedContentColor = cs.onSurfaceVariant,
        timeSelectorSelectedContainerColor = cs.primaryContainer,
        timeSelectorSelectedContentColor = cs.onPrimaryContainer,
        timeSelectorUnselectedContainerColor = cs.surfaceContainerHighest,
        timeSelectorUnselectedContentColor = cs.onSurface
    )

    val quickDurations = remember {
        listOf(
            50 to "+50m",
            60 to "+1h",
            90 to "+1h 30m",
            120 to "+2h"
        )
    }
    val startSlotPresets = remember {
        listOf(8 * 60, 9 * 60, 10 * 60, 11 * 60, 12 * 60, 13 * 60 + 30, 14 * 60 + 30, 15 * 60 + 30)
    }
    val endSlotPresets = remember {
        listOf(9 * 60, 10 * 60, 11 * 60, 12 * 60, 13 * 60 + 30, 14 * 60 + 30)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = cs.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("unideck_time_picker_dialog")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header: Title + Stepper/Dial Mode Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface
                    )
                    IconButton(
                        onClick = {
                            haptics.tick()
                            useDialMode = !useDialMode
                        },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(cs.surfaceContainerHighest)
                            .testTag("time_picker_mode_toggle")
                    ) {
                        Icon(
                            imageVector = if (useDialMode) Icons.Filled.Keyboard else Icons.Filled.Schedule,
                            contentDescription = if (useDialMode) "Switch to wheel picker" else "Switch to clock dial",
                            tint = cs.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                AnimatedContent(
                    targetState = useDialMode,
                    transitionSpec = {
                        fadeIn(tween(180, easing = FastOutSlowInEasing)) togetherWith
                            fadeOut(tween(140, easing = FastOutSlowInEasing))
                    },
                    label = "timePickerModeContent"
                ) { dialActive ->
                    if (!dialActive) {
                        // Mode 1: Snapped Drum/Wheel Picker & Presets
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            WheelDrumClock(
                                totalMinutes = selectedMinutes,
                                is24Hour = is24Hour,
                                onMinutesChange = { updated ->
                                    selectedMinutes = updated.coerceIn(0, 1439)
                                }
                            )

                            if (referenceStartMinutes != null) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Quick durations",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = cs.onSurfaceVariant
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        quickDurations.forEach { (durMins, label) ->
                                            val target = (referenceStartMinutes + durMins).coerceIn(0, 1439)
                                            TimePresetChip(
                                                label = label,
                                                selected = selectedMinutes == target,
                                                onClick = {
                                                    haptics.tick()
                                                    selectedMinutes = target
                                                }
                                            )
                                        }
                                    }

                                    Text(
                                        text = "Standard slots",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = cs.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        endSlotPresets.forEach { slotMins ->
                                            TimePresetChip(
                                                label = AcademicCalculator.formatMinutes(slotMins, is24Hour),
                                                selected = selectedMinutes == slotMins,
                                                onClick = {
                                                    haptics.tick()
                                                    selectedMinutes = slotMins
                                                }
                                            )
                                        }
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Standard class slots",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = cs.onSurfaceVariant
                                    )
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        startSlotPresets.forEach { slotMins ->
                                            TimePresetChip(
                                                label = AcademicCalculator.formatMinutes(slotMins, is24Hour),
                                                selected = selectedMinutes == slotMins,
                                                onClick = {
                                                    haptics.tick()
                                                    selectedMinutes = slotMins
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Mode 2: Polished Radial Dial View
                        val dialState = rememberTimePickerState(
                            initialHour = selectedMinutes / 60,
                            initialMinute = selectedMinutes % 60,
                            is24Hour = is24Hour
                        )
                        LaunchedEffect(dialState.hour, dialState.minute) {
                            selectedMinutes = (dialState.hour * 60 + dialState.minute).coerceIn(0, 1439)
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TimePicker(
                                state = dialState,
                                colors = pickerColors
                            )
                            if (referenceStartMinutes != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    quickDurations.forEach { (durMins, label) ->
                                        val target = (referenceStartMinutes + durMins).coerceIn(0, 1439)
                                        TimePresetChip(
                                            label = label,
                                            selected = selectedMinutes == target,
                                            onClick = {
                                                haptics.tick()
                                                selectedMinutes = target
                                                dialState.hour = target / 60
                                                dialState.minute = target % 60
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Bottom Action Row: Tonal Cancel + Filled Pill OK
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            haptics.tick()
                            onDismiss()
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("time_picker_cancel")
                    ) {
                        Text(
                            text = "Cancel",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    Button(
                        onClick = {
                            haptics.confirm()
                            onConfirm(selectedMinutes)
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("time_picker_confirm")
                    ) {
                        Text(
                            text = "OK",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WheelDrumClock(
    totalMinutes: Int,
    is24Hour: Boolean,
    onMinutesChange: (Int) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()
    val hour24 = (totalMinutes / 60).coerceIn(0, 23)
    val minute = (totalMinutes % 60).coerceIn(0, 59)
    val isPm = hour24 >= 12
    val displayHour = if (is24Hour) {
        hour24
    } else {
        (hour24 % 12).let { if (it == 0) 12 else it }
    }

    val hourItems = remember(is24Hour) {
        if (is24Hour) (0..23).map { "%02d".format(it) }
        else (1..12).map { "%02d".format(it) }
    }
    val minuteItems = remember { (0..59).map { "%02d".format(it) } }
    val periodItems = remember { listOf("AM", "PM") }

    val selectedHourIndex = if (is24Hour) hour24 else (displayHour - 1).coerceIn(0, 11)
    val selectedMinuteIndex = minute
    val selectedPeriodIndex = if (isPm) 1 else 0

    val itemHeight = 42.dp
    val visibleRows = 5
    val wheelHeight = itemHeight * visibleRows

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Column headers aligned above the wheels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = "H",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                ),
                color = cs.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(76.dp)
            )
            Spacer(modifier = Modifier.width(18.dp))
            Text(
                text = "M",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                ),
                color = cs.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(76.dp)
            )
            if (!is24Hour) {
                Spacer(modifier = Modifier.width(12.dp))
                Spacer(modifier = Modifier.width(64.dp))
            }
        }

        // Wheels container with continuous tonal center highlight band
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(wheelHeight),
            contentAlignment = Alignment.Center
        ) {
            // Subtle tonal center highlight band
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemHeight + 6.dp)
                    .padding(horizontal = 8.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(cs.primaryContainer.copy(alpha = 0.28f))
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                WheelPickerColumn(
                    items = hourItems,
                    selectedIndex = selectedHourIndex,
                    onSelectedIndexChange = { newIdx ->
                        val nextHour24 = if (is24Hour) {
                            newIdx.coerceIn(0, 23)
                        } else {
                            val h12 = (newIdx + 1).coerceIn(1, 12)
                            when {
                                isPm && h12 == 12 -> 12
                                isPm -> h12 + 12
                                h12 == 12 -> 0
                                else -> h12
                            }
                        }
                        if (nextHour24 != hour24) {
                            haptics.tick()
                            onMinutesChange(nextHour24 * 60 + minute)
                        }
                    },
                    itemHeight = itemHeight,
                    visibleRows = visibleRows,
                    modifier = Modifier
                        .width(76.dp)
                        .testTag("wheel_picker_hour")
                )

                Text(
                    text = ":",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = TABULAR_NUMS
                    ),
                    color = cs.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(18.dp)
                )

                WheelPickerColumn(
                    items = minuteItems,
                    selectedIndex = selectedMinuteIndex,
                    onSelectedIndexChange = { newIdx ->
                        val nextMin = newIdx.coerceIn(0, 59)
                        if (nextMin != minute) {
                            haptics.tick()
                            onMinutesChange(hour24 * 60 + nextMin)
                        }
                    },
                    itemHeight = itemHeight,
                    visibleRows = visibleRows,
                    modifier = Modifier
                        .width(76.dp)
                        .testTag("wheel_picker_minute")
                )

                if (!is24Hour) {
                    Spacer(modifier = Modifier.width(12.dp))
                    WheelPickerColumn(
                        items = periodItems,
                        selectedIndex = selectedPeriodIndex,
                        onSelectedIndexChange = { newIdx ->
                            val nextPm = newIdx == 1
                            if (nextPm != isPm) {
                                haptics.tick()
                                val nextHour24 = if (nextPm) (hour24 % 12) + 12 else (hour24 % 12)
                                onMinutesChange(nextHour24 * 60 + minute)
                            }
                        },
                        itemHeight = itemHeight,
                        visibleRows = visibleRows,
                        isPeriodWheel = true,
                        modifier = Modifier
                            .width(64.dp)
                            .testTag("wheel_picker_period")
                    )
                }
            }
        }
    }
}

/**
 * Reusable snapped vertical drum/wheel scroll picker built with [LazyColumn] and
 * [rememberSnapFlingBehavior]. Applies smooth alpha, scale, and X-rotation falloff
 * away from the center slot via [graphicsLayer] for zero-recomposition scrolling.
 */
@Composable
fun WheelPickerColumn(
    items: List<String>,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    itemHeight: Dp = 42.dp,
    visibleRows: Int = 5,
    isPeriodWheel: Boolean = false
) {
    val safeRows = if (visibleRows % 2 == 0) visibleRows + 1 else visibleRows.coerceAtLeast(3)
    val halfVisible = safeRows / 2
    val safeSelected = selectedIndex.coerceIn(0, (items.lastIndex).coerceAtLeast(0))

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = safeSelected)
    val flingBehavior = rememberSnapFlingBehavior(
        lazyListState = listState,
        snapPosition = SnapPosition.Center
    )
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val itemHeightPx = with(density) { itemHeight.toPx() }
    val cs = MaterialTheme.colorScheme

    val latestOnSelectedIndexChange by rememberUpdatedState(onSelectedIndexChange)
    val latestSelectedIndex by rememberUpdatedState(safeSelected)

    var lastProgrammaticTarget by remember { mutableIntStateOf(safeSelected) }
    var isProgrammaticScroll by remember { mutableStateOf(false) }

    // Sync wheel when external state (e.g., preset chip tap) updates selectedIndex
    LaunchedEffect(safeSelected) {
        if (safeSelected != lastProgrammaticTarget || listState.firstVisibleItemIndex != safeSelected || listState.firstVisibleItemScrollOffset != 0) {
            lastProgrammaticTarget = safeSelected
            if (!listState.isScrollInProgress) {
                isProgrammaticScroll = true
                try {
                    listState.animateScrollToItem(safeSelected)
                } finally {
                    isProgrammaticScroll = false
                }
            }
        }
    }

    // Track the item closest to the vertical center and report user-driven changes
    LaunchedEffect(listState, items.size) {
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val visibleItems = layoutInfo.visibleItemsInfo
            if (visibleItems.isEmpty()) {
                latestSelectedIndex
            } else {
                val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2f
                visibleItems.minByOrNull { info ->
                    abs((info.offset + info.size / 2f) - viewportCenter)
                }?.index ?: latestSelectedIndex
            }
        }
            .distinctUntilChanged()
            .collect { centerIndex ->
                if (!isProgrammaticScroll &&
                    centerIndex in items.indices &&
                    centerIndex != latestSelectedIndex &&
                    listState.isScrollInProgress
                ) {
                    lastProgrammaticTarget = centerIndex
                    latestOnSelectedIndexChange(centerIndex)
                }
            }
    }

    LazyColumn(
        state = listState,
        flingBehavior = flingBehavior,
        contentPadding = PaddingValues(vertical = itemHeight * halfVisible),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.height(itemHeight * safeRows)
    ) {
        itemsIndexed(
            items = items,
            key = { index, value -> "$index-$value" }
        ) { index, label ->
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemHeight)
                    .graphicsLayer {
                        val layoutInfo = listState.layoutInfo
                        val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
                        if (itemInfo != null && itemHeightPx > 0f) {
                            val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2f
                            val itemCenter = itemInfo.offset + itemInfo.size / 2f
                            val normalizedDist = ((itemCenter - viewportCenter) / itemHeightPx).coerceIn(-3f, 3f)
                            val absDist = abs(normalizedDist)

                            alpha = (1f - absDist * 0.36f).coerceIn(0.18f, 1f)
                            val scale = (1f - absDist * 0.13f).coerceIn(0.74f, 1f)
                            scaleX = scale
                            scaleY = scale
                            rotationX = (-normalizedDist * 22f).coerceIn(-52f, 52f)
                            cameraDistance = 12f * density.density
                        }
                    }
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        if (index != safeSelected) {
                            lastProgrammaticTarget = index
                            latestOnSelectedIndexChange(index)
                            coroutineScope.launch {
                                isProgrammaticScroll = true
                                try {
                                    listState.animateScrollToItem(index)
                                } finally {
                                    isProgrammaticScroll = false
                                }
                            }
                        }
                    }
            ) {
                val isCenter = index == safeSelected
                Text(
                    text = label,
                    style = if (isPeriodWheel) {
                        MaterialTheme.typography.titleMedium.copy(
                            fontWeight = if (isCenter) FontWeight.ExtraBold else FontWeight.SemiBold,
                            fontSize = if (isCenter) 18.sp else 16.sp,
                            letterSpacing = 0.5.sp
                        )
                    } else {
                        MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = if (isCenter) FontWeight.ExtraBold else FontWeight.Medium,
                            fontSize = if (isCenter) 28.sp else 24.sp,
                            fontFeatureSettings = TABULAR_NUMS
                        )
                    },
                    color = if (isCenter) cs.onPrimaryContainer else cs.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun TimePresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = if (selected) cs.primaryContainer else cs.surfaceContainer,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) cs.primary.copy(alpha = 0.45f) else cs.outlineVariant.copy(alpha = 0.7f)
        ),
        modifier = Modifier
            .heightIn(min = 36.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontFeatureSettings = TABULAR_NUMS
                ),
                color = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
            )
        }
    }
}

/**
 * Material 3 (Material You) Date Picker Dialog accepting/returning LocalDate epochDay.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UniDeckDatePickerDialog(
    initialEpochDay: Long?,
    onDismiss: () -> Unit,
    onDateSelected: (Long) -> Unit
) {
    val initialMillis = remember(initialEpochDay) {
        val date = initialEpochDay?.let { LocalDate.ofEpochDay(it) } ?: LocalDate.now()
        date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

    DatePickerDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        colors = DatePickerDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        confirmButton = {
            TextButton(
                onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        onDateSelected(picked.toEpochDay())
                    }
                    onDismiss()
                },
                enabled = pickerState.selectedDateMillis != null,
                modifier = Modifier.testTag("date_picker_confirm")
            ) {
                Text("Select", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("date_picker_cancel")
            ) {
                Text("Cancel")
            }
        }
    ) {
        DatePicker(
            state = pickerState,
            colors = DatePickerDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                selectedDayContainerColor = MaterialTheme.colorScheme.primary,
                selectedDayContentColor = MaterialTheme.colorScheme.onPrimary,
                todayContentColor = MaterialTheme.colorScheme.primary,
                todayDateBorderColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

/**
 * Tappable Material You time pill that opens [UniDeckTimePickerDialog].
 */
@Composable
fun TimePickerPill(
    label: String,
    formattedTime: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTagName: String = ""
) {
    val ext = LocalUniDeckColors.current
    val shape = RoundedCornerShape(14.dp)
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, ext.cardBorder),
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .then(if (testTagName.isNotEmpty()) Modifier.testTag(testTagName) else Modifier)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formattedTime,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = TABULAR_NUMS
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Filled.Schedule,
                contentDescription = "Pick $label",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(18.dp)
                    .expressiveIconTap(
                        type = IconAnimationType.CLOCK_TICK,
                        interactionSource = interactionSource
                    )
            )
        }
    }
}

/**
 * Optional date picker field row with calendar icon and inline clear (×) button.
 */
@Composable
fun OptionalDatePickerRow(
    label: String,
    epochDay: Long?,
    onPickClick: () -> Unit,
    onClearClick: () -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    testTagPrefix: String = "date_field"
) {
    val ext = LocalUniDeckColors.current
    val dateFmt = remember { DateTimeFormatter.ofPattern("MMM d, yyyy") }
    val formatted = remember(epochDay) {
        epochDay?.let { LocalDate.ofEpochDay(it).format(dateFmt) }
    }
    val shape = RoundedCornerShape(14.dp)
    val borderColor = if (isError) MaterialTheme.colorScheme.error else ext.cardBorder
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onPickClick
            )
            .testTag("${testTagPrefix}_button")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Filled.CalendarMonth,
                    contentDescription = null,
                    tint = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(16.dp)
                        .expressiveIconTap(
                            type = IconAnimationType.CLOCK_TICK,
                            interactionSource = interactionSource
                        )
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formatted ?: "Optional",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = if (formatted != null) FontWeight.SemiBold else FontWeight.Normal,
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = if (formatted != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (epochDay != null) {
                IconButton(
                    onClick = onClearClick,
                    modifier = Modifier
                        .size(28.dp)
                        .testTag("${testTagPrefix}_clear")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Clear $label",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

/**
 * Shared Add / Edit Semester dialog with optional Start Date & End Date Material You pickers
 * and validation enforcing `endDateEpochDay > startDateEpochDay` and non-overlapping ranges.
 */
@Composable
fun SemesterEditorDialog(
    initial: SemesterEntity?,
    defaultName: String,
    existingSemesters: List<SemesterEntity> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (name: String, startDateEpochDay: Long?, endDateEpochDay: Long?) -> Unit
) {
    var name by remember(initial, defaultName) { mutableStateOf(initial?.name ?: defaultName) }
    var startDate by remember(initial) { mutableStateOf(initial?.startDateEpochDay) }
    var endDate by remember(initial) { mutableStateOf(initial?.endDateEpochDay) }
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }

    val hasInvalidOrder = startDate != null && endDate != null && endDate!! <= startDate!!
    val overlappingSemester = remember(startDate, endDate, existingSemesters, initial?.id, hasInvalidOrder) {
        val s = startDate
        val e = endDate
        if (s == null || e == null || hasInvalidOrder) {
            null
        } else {
            existingSemesters.firstOrNull { other ->
                other.id != initial?.id &&
                    other.startDateEpochDay != null &&
                    other.endDateEpochDay != null &&
                    s <= other.endDateEpochDay &&
                    e >= other.startDateEpochDay
            }
        }
    }
    val hasDateError = hasInvalidOrder || overlappingSemester != null
    val canSave = name.isNotBlank() && !hasDateError

    if (pickingStart) {
        UniDeckDatePickerDialog(
            initialEpochDay = startDate ?: endDate ?: LocalDate.now().toEpochDay(),
            onDismiss = { pickingStart = false },
            onDateSelected = { picked ->
                startDate = picked
                pickingStart = false
            }
        )
    }

    if (pickingEnd) {
        UniDeckDatePickerDialog(
            initialEpochDay = endDate ?: startDate ?: LocalDate.now().toEpochDay(),
            onDismiss = { pickingEnd = false },
            onDateSelected = { picked ->
                endDate = picked
                pickingEnd = false
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) "Add Semester" else "Edit Semester",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Semester Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocusWithMargin(32.dp)
                        .testTag("semester_name_input")
                )

                Text(
                    text = "Semester Dates (Optional)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Recurring classes and reminders will only appear within this window.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OptionalDatePickerRow(
                        label = "Start Date",
                        epochDay = startDate,
                        onPickClick = { pickingStart = true },
                        onClearClick = { startDate = null },
                        isError = hasDateError,
                        testTagPrefix = "semester_start_date",
                        modifier = Modifier.weight(1f)
                    )

                    OptionalDatePickerRow(
                        label = "End Date",
                        epochDay = endDate,
                        onPickClick = { pickingEnd = true },
                        onClearClick = { endDate = null },
                        isError = hasDateError,
                        testTagPrefix = "semester_end_date",
                        modifier = Modifier.weight(1f)
                    )
                }

                if (hasInvalidOrder) {
                    Text(
                        text = "End date must be after start date.",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("semester_date_error")
                    )
                } else if (overlappingSemester != null) {
                    Text(
                        text = "Dates overlap with ${overlappingSemester.name} (${overlappingSemester.formatDateRange().trim()})",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("semester_date_error")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (canSave) {
                        onSave(name.trim(), startDate, endDate)
                        onDismiss()
                    }
                },
                enabled = canSave,
                modifier = Modifier.testTag("semester_editor_save")
            ) {
                Text(if (initial == null) "Create" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
