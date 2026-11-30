package com.unideck.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.ComponentType
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.domain.AttendanceHealth
import com.unideck.app.domain.AttendanceStats
import com.unideck.app.domain.SubjectNameFormatter
import com.unideck.app.ui.theme.LocalUniDeckColors
import com.unideck.app.ui.theme.TABULAR_NUMS
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.sin

private val CLASS_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d")

@Immutable
data class DailyTimelineItem(
    val key: String,
    val course: CourseEntity,
    val startTime: Int,
    val endTime: Int,
    val roomNumber: String,
    val componentType: String,
    val activeStatus: String?,
    val note: String = ""
)

fun componentBadgeLetter(componentType: String): String = when (componentType) {
    ComponentType.LAB -> "P"
    ComponentType.TUTORIAL -> "T"
    else -> "L"
}

fun componentTypeDisplayLabel(componentType: String, isLabCourse: Boolean): String = when {
    componentType == ComponentType.LAB || isLabCourse -> "Lab"
    componentType == ComponentType.TUTORIAL -> "Tutorial"
    else -> "Theory"
}

fun componentUnitLabel(componentType: String): String = when (componentType) {
    ComponentType.LAB -> "Lab(s)"
    ComponentType.TUTORIAL -> "Tut(s)"
    else -> "Lec(s)"
}

fun formatTimelineBunkLine(stats: AttendanceStats, componentType: String, thresholdPercent: Int): String {
    return when {
        stats.totalCounted == 0 -> "No classes logged yet"
        stats.percentage < thresholdPercent -> {
            val word = if (stats.classesNeeded == 1) "class" else "classes"
            "Attend next ${stats.classesNeeded} $word"
        }
        stats.safeBunks == 0 -> "On edge — don't miss next"
        else -> {
            val word = if (stats.safeBunks == 1) "class" else "classes"
            "Can miss ${stats.safeBunks} $word"
        }
    }
}

private enum class TimelineSlotTemporalState {
    COMPLETED,
    LIVE,
    UPCOMING
}

@Composable
fun DailyClassTimelineRow(
    item: DailyTimelineItem,
    stats: AttendanceStats,
    thresholdPercent: Int,
    use24Hour: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    index: Int = 0,
    totalCount: Int = 1,
    selectedDate: LocalDate = LocalDate.now(),
    cutCorners: Boolean = false,
    onOpenCourseDetail: () -> Unit,
    onSelectStatus: (String) -> Unit,
    onOpenNote: (() -> Unit)? = null,
    isReadOnly: Boolean = false,
    modifier: Modifier = Modifier
) {
    val ext = LocalUniDeckColors.current
    val cs = MaterialTheme.colorScheme
    val primary = cs.primary
    val haptics = rememberUniDeckHaptics()
    val normalizedActiveStatus = item.activeStatus?.let(AttendanceStatus::normalize)

    val today = remember { LocalDate.now() }
    val nowMinutes = remember { LocalTime.now().let { it.hour * 60 + it.minute } }
    val temporalState = remember(selectedDate, today, nowMinutes, item.startTime, item.endTime, normalizedActiveStatus) {
        when {
            selectedDate.isBefore(today) -> TimelineSlotTemporalState.COMPLETED
            selectedDate.isAfter(today) -> TimelineSlotTemporalState.UPCOMING
            nowMinutes in item.startTime..item.endTime -> TimelineSlotTemporalState.LIVE
            nowMinutes > item.endTime || normalizedActiveStatus != null -> TimelineSlotTemporalState.COMPLETED
            else -> TimelineSlotTemporalState.UPCOMING
        }
    }
    val isLive = temporalState == TimelineSlotTemporalState.LIVE

    val bunkLine = remember(stats, item.componentType, thresholdPercent) {
        formatTimelineBunkLine(stats, item.componentType, thresholdPercent)
    }
    val bunkColor = when {
        isLive -> cs.onPrimaryContainer.copy(alpha = 0.9f)
        stats.totalCounted == 0 -> cs.onSurfaceVariant
        stats.health == AttendanceHealth.DANGER -> ext.danger
        stats.health == AttendanceHealth.MARGIN -> ext.margin
        else -> ext.safe
    }

    val cardShape = expressiveConnectedCardShape(
        index = index,
        count = totalCount,
        cutCorners = cutCorners
    )
    val cardContainerColor = if (isLive) cs.primaryContainer else ext.cardSurface
    val cardTitleColor = when {
        isLive -> cs.onPrimaryContainer
        ext.isDark -> Color(0xFFFFFFFF)
        else -> cs.onSurface
    }
    val cardSubColor = if (isLive) cs.onPrimaryContainer.copy(alpha = 0.8f) else cs.onSurfaceVariant

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(bottom = if (isLast) 0.dp else 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 1. Left Time-Rail (58.dp width): Start time at top, vertical line / sine-wave in center, end time at bottom
        Column(
            modifier = Modifier
                .width(58.dp)
                .fillMaxHeight()
                .padding(vertical = 8.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            TimelineRailTimestamp(
                timeMinutes = item.startTime,
                use24Hour = use24Hour,
                emphasized = true,
                color = if (isLive) primary else cs.onSurface
            )

            val upcomingRailColor = cs.outlineVariant.copy(alpha = 0.4f)
            Canvas(
                modifier = Modifier
                    .width(18.dp)
                    .weight(1f)
                    .padding(vertical = 4.dp)
            ) {
                val centerX = size.width / 2f
                val strokePx = 2.4.dp.toPx()
                when (temporalState) {
                    TimelineSlotTemporalState.LIVE -> {
                        val path = Path()
                        val amp = 3.0.dp.toPx()
                        val wavelength = 18.dp.toPx().coerceAtLeast(8f)
                        val steps = 24
                        for (s in 0..steps) {
                            val y = (s.toFloat() / steps) * size.height
                            val angle = (y / wavelength) * (2f * PI.toFloat())
                            val x = centerX + amp * sin(angle)
                            if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(
                            path = path,
                            color = primary,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                    TimelineSlotTemporalState.COMPLETED -> {
                        drawLine(
                            color = primary,
                            start = Offset(centerX, 0f),
                            end = Offset(centerX, size.height),
                            strokeWidth = strokePx,
                            cap = StrokeCap.Round
                        )
                    }
                    TimelineSlotTemporalState.UPCOMING -> {
                        drawLine(
                            color = upcomingRailColor,
                            start = Offset(centerX, 0f),
                            end = Offset(centerX, size.height),
                            strokeWidth = strokePx,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            TimelineRailTimestamp(
                timeMinutes = item.endTime,
                use24Hour = use24Hour,
                emphasized = false,
                color = cs.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        // 2. Right Connected Class Card (4.dp gap & grouped container corners)
        Surface(
            shape = cardShape,
            color = cardContainerColor,
            modifier = Modifier
                .weight(1f)
                .clip(cardShape)
                .testTag("timeline_card_${item.key}")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                // Top Row: Leading Faculty/Course Icon + Course Title + Professor + Attendance Ring
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenCourseDetail),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                if (isLive) cs.primary else cs.primaryContainer
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = null,
                            tint = if (isLive) cs.onPrimary else cs.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        val shortTitle = remember(item.course.name, item.course.code) {
                            SubjectNameFormatter.toShortName(item.course.name).ifBlank { item.course.code }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = shortTitle,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 17.sp,
                                    lineHeight = 21.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = cardTitleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (isLive) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = CircleShape,
                                    color = cs.primary
                                ) {
                                    Text(
                                        text = "LIVE",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 9.5.sp
                                        ),
                                        color = cs.onPrimary,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        val profLine = item.course.professorName.ifBlank { item.course.code }
                        Text(
                            text = profLine,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium
                            ),
                            color = cardSubColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (onOpenNote != null && !isReadOnly) {
                        val hasNote = item.note.isNotBlank()
                        IconButton(
                            onClick = {
                                haptics.tick()
                                onOpenNote()
                            },
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("timeline_note_button_${item.key}")
                        ) {
                            Icon(
                                imageVector = if (hasNote) Icons.Filled.StickyNote2 else Icons.Outlined.EditNote,
                                contentDescription = if (hasNote) "Edit class note" else "Add class note",
                                tint = when {
                                    hasNote && isLive -> cs.onPrimaryContainer
                                    hasNote -> cs.primary
                                    else -> cardSubColor
                                },
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(6.dp))
                    }

                    CircularAttendanceRing(
                        percentage = stats.percentage,
                        health = stats.health,
                        hasData = stats.totalCounted > 0,
                        size = 44.dp,
                        strokeWidth = 4.5.dp
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Dedicated untruncated attendance buffer / recovery line
                val bunkPillBg = when {
                    isLive -> cs.surface.copy(alpha = 0.28f)
                    stats.totalCounted == 0 -> cs.surfaceContainerHigh.copy(alpha = 0.72f)
                    stats.health == AttendanceHealth.DANGER -> ext.absentFill.copy(alpha = 0.65f)
                    stats.health == AttendanceHealth.MARGIN -> ext.margin.copy(alpha = 0.14f)
                    else -> ext.presentFill.copy(alpha = 0.65f)
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = bunkPillBg,
                    modifier = Modifier.testTag("timeline_bunk_status_${item.key}")
                ) {
                    Text(
                        text = bunkLine,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = if (stats.totalCounted > 0) bunkColor else cardSubColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                // Optional compact metadata pills (Lab/Tutorial or Room) when present
                val typeLabel = componentTypeDisplayLabel(item.componentType, item.course.isLab)
                val showTypeBadge = typeLabel != "Theory"
                val showRoomBadge = item.roomNumber.isNotBlank()
                if (showTypeBadge || showRoomBadge) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (showTypeBadge) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isLive) cs.surface.copy(alpha = 0.32f) else cs.secondaryContainer
                            ) {
                                Text(
                                    text = typeLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.5.sp
                                    ),
                                    color = if (isLive) cs.onPrimaryContainer else cs.onSecondaryContainer,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        if (showRoomBadge) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isLive) cs.surface.copy(alpha = 0.25f) else cs.surfaceContainerHigh
                            ) {
                                Text(
                                    text = item.roomNumber,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 10.5.sp,
                                        fontFeatureSettings = TABULAR_NUMS
                                    ),
                                    color = if (isLive) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }

                // Compact 1-line note preview pill whenever a class note exists
                if (item.note.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isLive) cs.surface.copy(alpha = 0.28f) else cs.secondaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = onOpenNote != null && !isReadOnly) {
                                haptics.tick()
                                onOpenNote?.invoke()
                            }
                            .testTag("timeline_note_preview_${item.key}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.StickyNote2,
                                contentDescription = null,
                                tint = if (isLive) cs.onPrimaryContainer else cs.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = item.note,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.5.sp
                                ),
                                color = if (isLive) cs.onPrimaryContainer else cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Bottom Row: Sleek compact Material 3 tonal pills (neutral at rest, expressive push-away on press/tap)
                val statusPills = listOf(
                    AttendanceStatus.CANCELLED to "Can",
                    AttendanceStatus.ABSENT to "Abs",
                    AttendanceStatus.PRESENT to "Pre"
                )
                val neutralBg = if (isLive) cs.surface.copy(alpha = 0.28f) else cs.surfaceContainerHigh
                val neutralFg = if (isLive) cs.onPrimaryContainer.copy(alpha = 0.9f) else cs.onSurfaceVariant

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
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (isReadOnly) 0.45f else 1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    statusPills.forEachIndexed { idx, (statusKey, label) ->
                        val isSelected = normalizedActiveStatus == statusKey
                        val isPressed = pressedStates[idx]
                        val isFocused = focusIdx == idx
                        val showSemantic = isSelected || isPressed

                        val semanticSolidBg = when (statusKey) {
                            AttendanceStatus.PRESENT -> ext.presentContent
                            AttendanceStatus.ABSENT -> ext.absentContent
                            else -> ext.cancelledSelected
                        }
                        val semanticSolidFg = when (statusKey) {
                            AttendanceStatus.PRESENT -> if (ext.isDark) Color(0xFF032112) else Color.White
                            else -> Color.White
                        }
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

                        val targetBg = when {
                            isSelected -> semanticSolidBg
                            isPressed -> semanticTintBg
                            else -> neutralBg
                        }
                        val targetFg = when {
                            isSelected -> semanticSolidFg
                            isPressed -> semanticTintFg
                            else -> neutralFg
                        }

                        val pillBg by animateColorAsState(
                            targetValue = targetBg,
                            animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
                            label = "statusPillBg"
                        )
                        val pillFg by animateColorAsState(
                            targetValue = targetFg,
                            animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
                            label = "statusPillFg"
                        )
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
                            label = "statusPillWeight"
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
                            label = "statusPillNudge"
                        )
                        val pillScaleState = animateFloatAsState(
                            targetValue = if (isPressed) 0.96f else 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "statusPillScale"
                        )
                        val pillRadius by animateDpAsState(
                            targetValue = if (showSemantic || isFocused) 18.dp else 14.dp,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "statusPillRadius"
                        )
                        val pillShape = RoundedCornerShape(pillRadius.coerceAtLeast(0.dp))

                        Surface(
                            shape = pillShape,
                            color = pillBg,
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
                                    enabled = !isReadOnly,
                                    onClick = {
                                        pulseIdx = idx
                                        pulseTick++
                                        haptics.forAttendanceStatus(statusKey)
                                        onSelectStatus(statusKey)
                                    }
                                )
                                .testTag("timeline_${item.key}_${label.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        fontSize = 13.sp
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

/**
 * Compact timestamp rendered in the left Today timeline rail.
 * In 12-hour mode, stacks "12:50" cleanly above "PM" so AM/PM never clips against
 * class cards across narrow screens or large accessibility font scales.
 */
@Composable
private fun TimelineRailTimestamp(
    timeMinutes: Int,
    use24Hour: Boolean,
    emphasized: Boolean,
    color: Color
) {
    val formatted = remember(timeMinutes, use24Hour) {
        AcademicCalculator.formatMinutes(timeMinutes, use24Hour)
    }
    if (use24Hour) {
        Text(
            text = formatted,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (emphasized) FontWeight.ExtraBold else FontWeight.Medium,
                fontSize = if (emphasized) 12.sp else 11.sp,
                lineHeight = 14.sp,
                fontFeatureSettings = TABULAR_NUMS
            ),
            color = color,
            maxLines = 1,
            softWrap = false
        )
    } else {
        val parts = remember(formatted) { formatted.split(" ", limit = 2) }
        val clockPart = parts.firstOrNull().orEmpty()
        val meridiemPart = parts.getOrNull(1).orEmpty()
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = clockPart,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (emphasized) FontWeight.ExtraBold else FontWeight.SemiBold,
                    fontSize = if (emphasized) 12.sp else 11.sp,
                    lineHeight = 13.sp,
                    fontFeatureSettings = TABULAR_NUMS
                ),
                color = color,
                maxLines = 1,
                softWrap = false
            )
            if (meridiemPart.isNotEmpty()) {
                Text(
                    text = meridiemPart,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (emphasized) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 9.5.sp,
                        lineHeight = 11.sp,
                        letterSpacing = 0.2.sp
                    ),
                    color = color.copy(alpha = if (emphasized) 0.82f else 0.78f),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClassNoteBottomSheet(
    item: DailyTimelineItem,
    selectedDate: LocalDate,
    onDismiss: () -> Unit,
    onSaveNote: (String) -> Unit,
    onSelectStatus: ((String) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberUniDeckHaptics()
    val cs = MaterialTheme.colorScheme
    val ext = LocalUniDeckColors.current
    val dateLabel = remember(selectedDate) { selectedDate.format(CLASS_DATE_FORMATTER) }
    var noteText by remember(item.key, item.note) { mutableStateOf(item.note) }
    val normalizedActiveStatus = item.activeStatus?.let(AttendanceStatus::normalize)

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
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text(
                    text = if (item.note.isBlank()) "Class Details & Note" else "Edit Class Note",
                    style = MaterialTheme.typography.headlineSmall,
                    color = cs.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${item.course.code} • ${item.course.name} • $dateLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (onSelectStatus != null) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Attendance Status",
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.onSurface
                    )
                    val choices = listOf(
                        AttendanceStatus.PRESENT to "Pre",
                        AttendanceStatus.ABSENT to "Abs",
                        AttendanceStatus.CANCELLED to "Can"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        choices.forEach { (statusKey, label) ->
                            val isSelected = normalizedActiveStatus == statusKey
                            val bg = when {
                                !isSelected -> cs.surfaceContainerHigh
                                statusKey == AttendanceStatus.PRESENT -> ext.presentContent
                                statusKey == AttendanceStatus.ABSENT -> ext.absentContent
                                else -> ext.cancelledSelected
                            }
                            val fg = when {
                                !isSelected -> cs.onSurfaceVariant
                                statusKey == AttendanceStatus.PRESENT -> if (ext.isDark) Color(0xFF032112) else Color.White
                                else -> Color.White
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = bg,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        haptics.forAttendanceStatus(statusKey)
                                        onSelectStatus(statusKey)
                                        onDismiss()
                                    }
                                    .testTag("class_note_status_${label.lowercase()}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                        ),
                                        color = fg
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = noteText,
                onValueChange = { if (it.length <= 280) noteText = it },
                label = { Text("Class note") },
                placeholder = { Text("e.g., Surprise quiz, Lab viva, Ch. 4 slides covered") },
                minLines = 3,
                maxLines = 5,
                supportingText = { Text("${noteText.length}/280") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("class_note_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (item.note.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            haptics.tick()
                            onSaveNote("")
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("class_note_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Clear")
                    }
                }
                Button(
                    onClick = {
                        haptics.confirm()
                        onSaveNote(noteText.trim())
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("class_note_save_button")
                ) {
                    Text("Save Note")
                }
            }
        }
    }
}

@Composable
fun HolidayNameDialog(
    selectedDate: LocalDate,
    initialName: String,
    isEditingExisting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val haptics = rememberUniDeckHaptics()
    val dateLabel = remember(selectedDate) { selectedDate.format(CLASS_DATE_FORMATTER) }
    var name by remember(initialName) { mutableStateOf(initialName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.Celebration,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = if (isEditingExisting) "Edit Holiday Name" else "Mark as Holiday",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isEditingExisting) {
                        "Update the label shown for $dateLabel."
                    } else {
                        "All classes on $dateLabel will be marked Cancelled."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 60) name = it },
                    placeholder = { Text("Holiday name (optional) — e.g., Diwali, Fest") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("holiday_name_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    haptics.confirm()
                    onConfirm(name.trim())
                },
                modifier = Modifier.testTag("holiday_dialog_confirm")
            ) {
                Text(if (isEditingExisting) "Save" else "Mark Holiday")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    haptics.tick()
                    onDismiss()
                },
                modifier = Modifier.testTag("holiday_dialog_cancel")
            ) {
                Text("Cancel")
            }
        }
    )
}
