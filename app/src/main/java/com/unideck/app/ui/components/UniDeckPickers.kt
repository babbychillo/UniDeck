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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
 * Opens in a fast Digital Stepper & Presets view by default with a one-tap toggle
 * to a polished Radial Clock Dial, keeping the selected hour and minute synchronized.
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
                            contentDescription = if (useDialMode) "Switch to digital stepper" else "Switch to clock dial",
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
                        // Mode 1: Digital Stepper & Presets
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            DigitalStepperClock(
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
private fun DigitalStepperClock(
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

    var editingHour by remember { mutableStateOf(false) }
    var editingMinute by remember { mutableStateOf(false) }
    var hourDraft by remember(displayHour) { mutableStateOf("%02d".format(displayHour)) }
    var minuteDraft by remember(minute) { mutableStateOf("%02d".format(minute)) }

    fun commitHourDraft() {
        val parsed = hourDraft.toIntOrNull()
        if (parsed != null) {
            val nextHour24 = if (is24Hour) {
                parsed.coerceIn(0, 23)
            } else {
                val h12 = parsed.coerceIn(1, 12)
                when {
                    isPm && h12 == 12 -> 12
                    isPm -> h12 + 12
                    h12 == 12 -> 0
                    else -> h12
                }
            }
            onMinutesChange(nextHour24 * 60 + minute)
        }
        editingHour = false
    }

    fun commitMinuteDraft() {
        val parsed = minuteDraft.toIntOrNull()
        if (parsed != null) {
            onMinutesChange(hour24 * 60 + parsed.coerceIn(0, 59))
        }
        editingMinute = false
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Hour Column
        TimeUnitStepperBox(
            formattedValue = "%02d".format(displayHour),
            isEditing = editingHour,
            draftValue = hourDraft,
            onDraftChange = { raw ->
                val digits = raw.filter(Char::isDigit).take(2)
                hourDraft = digits
                val parsed = digits.toIntOrNull()
                if (parsed != null) {
                    val nextHour24 = if (is24Hour) {
                        parsed.coerceIn(0, 23)
                    } else {
                        val h12 = parsed.coerceIn(1, 12)
                        when {
                            isPm && h12 == 12 -> 12
                            isPm -> h12 + 12
                            h12 == 12 -> 0
                            else -> h12
                        }
                    }
                    onMinutesChange(nextHour24 * 60 + minute)
                }
            },
            onStartEdit = {
                if (editingMinute) commitMinuteDraft()
                hourDraft = "%02d".format(displayHour)
                editingHour = true
            },
            onCommitEdit = { commitHourDraft() },
            onIncrement = {
                if (editingHour) commitHourDraft()
                if (editingMinute) commitMinuteDraft()
                haptics.tick()
                val nextHour24 = if (is24Hour) {
                    (hour24 + 1) % 24
                } else {
                    val base = if (isPm) 12 else 0
                    base + (((hour24 % 12) + 1) % 12)
                }
                onMinutesChange(nextHour24 * 60 + minute)
            },
            onDecrement = {
                if (editingHour) commitHourDraft()
                if (editingMinute) commitMinuteDraft()
                haptics.tick()
                val nextHour24 = if (is24Hour) {
                    (hour24 + 23) % 24
                } else {
                    val base = if (isPm) 12 else 0
                    base + (((hour24 % 12) + 11) % 12)
                }
                onMinutesChange(nextHour24 * 60 + minute)
            },
            upContentDescription = "Increase hour",
            downContentDescription = "Decrease hour"
        )

        Text(
            text = ":",
            style = MaterialTheme.typography.displaySmall.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = TABULAR_NUMS
            ),
            color = cs.onSurfaceVariant
        )

        // Minute Column
        TimeUnitStepperBox(
            formattedValue = "%02d".format(minute),
            isEditing = editingMinute,
            draftValue = minuteDraft,
            onDraftChange = { raw ->
                val digits = raw.filter(Char::isDigit).take(2)
                minuteDraft = digits
                val parsed = digits.toIntOrNull()
                if (parsed != null) {
                    onMinutesChange(hour24 * 60 + parsed.coerceIn(0, 59))
                }
            },
            onStartEdit = {
                if (editingHour) commitHourDraft()
                minuteDraft = "%02d".format(minute)
                editingMinute = true
            },
            onCommitEdit = { commitMinuteDraft() },
            onIncrement = {
                if (editingHour) commitHourDraft()
                if (editingMinute) commitMinuteDraft()
                haptics.tick()
                val nextMin = (minute + 5) % 60
                onMinutesChange(hour24 * 60 + nextMin)
            },
            onDecrement = {
                if (editingHour) commitHourDraft()
                if (editingMinute) commitMinuteDraft()
                haptics.tick()
                val nextMin = (minute + 55) % 60
                onMinutesChange(hour24 * 60 + nextMin)
            },
            upContentDescription = "Increase minutes by 5",
            downContentDescription = "Decrease minutes by 5"
        )

        if (!is24Hour) {
            Spacer(modifier = Modifier.width(2.dp))
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(cs.surfaceContainerHighest)
                    .padding(3.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                listOf(false to "AM", true to "PM").forEach { (pmFlag, label) ->
                    val active = isPm == pmFlag
                    Surface(
                        shape = RoundedCornerShape(13.dp),
                        color = if (active) cs.primaryContainer else cs.surfaceContainerHighest,
                        modifier = Modifier
                            .clip(RoundedCornerShape(13.dp))
                            .clickable {
                                if (editingHour) commitHourDraft()
                                if (editingMinute) commitMinuteDraft()
                                if (isPm != pmFlag) {
                                    haptics.tick()
                                    val nextHour24 = if (pmFlag) (hour24 % 12) + 12 else (hour24 % 12)
                                    onMinutesChange(nextHour24 * 60 + minute)
                                }
                            }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeUnitStepperBox(
    formattedValue: String,
    isEditing: Boolean,
    draftValue: String,
    onDraftChange: (String) -> Unit,
    onStartEdit: () -> Unit,
    onCommitEdit: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    upContentDescription: String,
    downContentDescription: String
) {
    val cs = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        IconButton(
            onClick = onIncrement,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(cs.surfaceContainerHighest)
        ) {
            Icon(
                imageVector = Icons.Filled.KeyboardArrowUp,
                contentDescription = upContentDescription,
                tint = cs.onSurface
            )
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = if (isEditing) cs.primaryContainer else cs.surfaceContainerHighest,
            border = if (isEditing) BorderStroke(1.5.dp, cs.primary) else null,
            modifier = Modifier
                .size(width = 84.dp, height = 72.dp)
                .clip(RoundedCornerShape(20.dp))
                .clickable(enabled = !isEditing) { onStartEdit() }
        ) {
            Box(contentAlignment = Alignment.Center) {
                val numberStyle = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 34.sp,
                    fontFeatureSettings = TABULAR_NUMS,
                    textAlign = TextAlign.Center
                )
                if (isEditing) {
                    BasicTextField(
                        value = draftValue,
                        onValueChange = onDraftChange,
                        singleLine = true,
                        textStyle = numberStyle.copy(color = cs.onPrimaryContainer),
                        cursorBrush = SolidColor(cs.primary),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { onCommitEdit() }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(
                        text = formattedValue,
                        style = numberStyle,
                        color = cs.onSurface,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        IconButton(
            onClick = onDecrement,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(cs.surfaceContainerHighest)
        ) {
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = downContentDescription,
                tint = cs.onSurface
            )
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
        color = if (selected) cs.primaryContainer else cs.surfaceContainerHighest,
        border = if (selected) BorderStroke(1.dp, cs.primary.copy(alpha = 0.5f)) else null,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                fontFeatureSettings = TABULAR_NUMS
            ),
            color = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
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
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Semester Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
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
