package com.unideck.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material.icons.rounded.PhotoCamera
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawOutline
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
import com.unideck.app.domain.PercentageFormatter
import com.unideck.app.domain.SubjectNameFormatter
import com.unideck.app.ui.theme.LocalUniDeckColors
import com.unideck.app.ui.theme.TABULAR_NUMS
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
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
    val note: String = "",
    val isExtraClass: Boolean = false,
    val oneOffClassId: Long? = null,
    val legacyExtraLogId: Long? = null,
    val hasCustomTime: Boolean = true,
    val partIndex: Int = 0,
    val partCount: Int = 1,
    val scheduleId: Long = 0L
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
        stats.safeBunks == 0 -> "On edge - don't miss next"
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

@Stable
private class LiveClassMotionState(
    val wavePhase: State<Float>,
    val pulse: State<Float>,
    val sweep: State<Float>
)

@Composable
private fun rememberLiveClassMotionState(isActive: Boolean): LiveClassMotionState {
    val staticPhase = remember { mutableFloatStateOf(0f) }
    val staticPulse = remember { mutableFloatStateOf(0.45f) }
    val staticSweep = remember { mutableFloatStateOf(-0.4f) }

    if (!isActive) {
        return remember(staticPhase, staticPulse, staticSweep) {
            LiveClassMotionState(
                wavePhase = staticPhase,
                pulse = staticPulse,
                sweep = staticSweep
            )
        }
    }

    val transition = rememberInfiniteTransition(label = "live_class_tracker")
    val wavePhase = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "live_wave_phase"
    )
    val pulse = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_pulse"
    )
    val sweep = transition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "live_sweep"
    )
    return remember(wavePhase, pulse, sweep) {
        LiveClassMotionState(
            wavePhase = wavePhase,
            pulse = pulse,
            sweep = sweep
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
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
    currentToday: LocalDate? = null,
    currentMinutes: Int? = null,
    isLiveAnimationEnabled: Boolean = true,
    onDeleteExtraClass: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ext = LocalUniDeckColors.current
    val cs = MaterialTheme.colorScheme
    val primary = cs.primary
    val tertiary = cs.tertiary
    val haptics = rememberUniDeckHaptics()
    val normalizedActiveStatus = item.activeStatus?.let(AttendanceStatus::normalize)

    val fallbackToday = remember { LocalDate.now() }
    val fallbackMinutes = remember { LocalTime.now().let { it.hour * 60 + it.minute } }
    val today = currentToday ?: fallbackToday
    val nowMinutes = currentMinutes ?: fallbackMinutes
    val temporalState = remember(
        selectedDate,
        today,
        nowMinutes,
        item.startTime,
        item.endTime,
        item.hasCustomTime,
        normalizedActiveStatus
    ) {
        if (!item.hasCustomTime) {
            when {
                selectedDate.isBefore(today) || normalizedActiveStatus != null -> TimelineSlotTemporalState.COMPLETED
                else -> TimelineSlotTemporalState.UPCOMING
            }
        } else {
            val isLiveWindow = if (item.endTime > item.startTime) {
                nowMinutes in item.startTime until item.endTime
            } else {
                nowMinutes == item.startTime
            }
            when {
                selectedDate.isBefore(today) -> TimelineSlotTemporalState.COMPLETED
                selectedDate.isAfter(today) -> TimelineSlotTemporalState.UPCOMING
                isLiveWindow -> TimelineSlotTemporalState.LIVE
                nowMinutes >= item.endTime || normalizedActiveStatus != null -> TimelineSlotTemporalState.COMPLETED
                else -> TimelineSlotTemporalState.UPCOMING
            }
        }
    }
    val isLive = temporalState == TimelineSlotTemporalState.LIVE
    val shouldAnimateLive = rememberShouldAnimateInTab(extraCondition = isLive && isLiveAnimationEnabled)
    val liveMotion = rememberLiveClassMotionState(isActive = shouldAnimateLive)

    val durationMinutes = (item.endTime - item.startTime).coerceAtLeast(1)
    val elapsedMinutes = (nowMinutes - item.startTime).coerceIn(0, durationMinutes)
    val remainingMinutes = (item.endTime - nowMinutes).coerceAtLeast(0)
    val liveProgress = (elapsedMinutes.toFloat() / durationMinutes.toFloat()).coerceIn(0f, 1f)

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
    val elapsedRailPath = remember { Path() }
    val remainingRailPath = remember { Path() }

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
            if (item.hasCustomTime) {
                TimelineRailTimestamp(
                    timeMinutes = item.startTime,
                    use24Hour = use24Hour,
                    emphasized = true,
                    color = if (isLive) primary else cs.onSurface
                )
            } else {
                Text(
                    text = "Extra",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp,
                        lineHeight = 13.sp
                    ),
                    color = cs.primary,
                    maxLines = 1,
                    softWrap = false
                )
            }

            val upcomingRailColor = cs.outlineVariant.copy(alpha = 0.4f)
            Canvas(
                modifier = Modifier
                    .width(24.dp)
                    .weight(1f)
                    .padding(vertical = 4.dp)
            ) {
                val railHeight = size.height
                if (railHeight <= 2f) return@Canvas
                val centerX = size.width / 2f
                val strokePx = 2.4.dp.toPx()
                val verticalPad = (strokePx * 1.15f).coerceAtMost(railHeight * 0.12f)
                val endY = (railHeight - verticalPad).coerceAtLeast(verticalPad + 1f)
                when (temporalState) {
                    TimelineSlotTemporalState.LIVE -> {
                        val glowStrokePx = strokePx * 2.1f
                        val beaconMaxRadius = 6.7.dp.toPx()
                        val maxSafeAmp = (centerX - maxOf(glowStrokePx / 2f, beaconMaxRadius) - 0.5.dp.toPx())
                            .coerceAtLeast(1.5.dp.toPx())
                        val amp = 2.8.dp.toPx().coerceAtMost(maxSafeAmp)
                        val wavelength = 22.dp.toPx().coerceAtLeast(10f)
                        val phaseRad = liveMotion.wavePhase.value * (2f * PI.toFloat())
                        val pulse = liveMotion.pulse.value
                        val usableHeight = (endY - verticalPad).coerceAtLeast(2f)
                        val splitY = verticalPad + usableHeight * liveProgress.coerceIn(0.08f, 0.92f)

                        fun waveX(y: Float): Float {
                            val angle = ((y - verticalPad) / wavelength) * (2f * PI.toFloat()) - phaseRad
                            return centerX + amp * sin(angle)
                        }

                        buildSmoothVerticalWavePath(
                            path = elapsedRailPath,
                            startY = verticalPad,
                            endY = splitY,
                            originY = verticalPad,
                            centerX = centerX,
                            amplitude = amp,
                            wavelengthPx = wavelength,
                            phaseRad = phaseRad,
                            maxStepPx = 2.dp.toPx()
                        )

                        buildSmoothVerticalWavePath(
                            path = remainingRailPath,
                            startY = splitY,
                            endY = endY,
                            originY = verticalPad,
                            centerX = centerX,
                            amplitude = amp,
                            wavelengthPx = wavelength,
                            phaseRad = phaseRad,
                            maxStepPx = 2.dp.toPx()
                        )

                        drawPath(
                            path = remainingRailPath,
                            color = primary.copy(alpha = 0.32f),
                            style = Stroke(
                                width = strokePx,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                        drawPath(
                            path = elapsedRailPath,
                            color = primary.copy(alpha = if (shouldAnimateLive) 0.20f + 0.14f * pulse else 0.20f),
                            style = Stroke(
                                width = glowStrokePx,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                        drawPath(
                            path = elapsedRailPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(primary, tertiary),
                                startY = verticalPad,
                                endY = splitY.coerceAtLeast(verticalPad + 1f)
                            ),
                            style = Stroke(
                                width = strokePx,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )

                        val beaconCenter = Offset(waveX(splitY), splitY)
                        if (shouldAnimateLive) {
                            drawCircle(
                                color = primary.copy(alpha = 0.36f * (1f - pulse * 0.62f)),
                                radius = (3.3.dp + 3.4.dp * pulse).toPx(),
                                center = beaconCenter
                            )
                        }
                        drawCircle(
                            color = primary,
                            radius = 3.3.dp.toPx(),
                            center = beaconCenter
                        )
                        drawCircle(
                            color = cs.onPrimary,
                            radius = 1.25.dp.toPx(),
                            center = beaconCenter
                        )
                    }
                    TimelineSlotTemporalState.COMPLETED -> {
                        drawLine(
                            color = primary,
                            start = Offset(centerX, verticalPad),
                            end = Offset(centerX, endY),
                            strokeWidth = strokePx,
                            cap = StrokeCap.Round
                        )
                    }
                    TimelineSlotTemporalState.UPCOMING -> {
                        drawLine(
                            color = upcomingRailColor,
                            start = Offset(centerX, verticalPad),
                            end = Offset(centerX, endY),
                            strokeWidth = strokePx,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            if (item.hasCustomTime) {
                TimelineRailTimestamp(
                    timeMinutes = item.endTime,
                    use24Hour = use24Hour,
                    emphasized = false,
                    color = cs.onSurfaceVariant
                )
            } else {
                Text(
                    text = "--",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                        fontFeatureSettings = TABULAR_NUMS
                    ),
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false
                )
            }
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
                    .then(
                        if (isLive) {
                            Modifier.drawBehind {
                                if (shouldAnimateLive) {
                                    val sweepX = size.width * liveMotion.sweep.value
                                    val bandHalfWidth = (size.width * 0.36f).coerceAtLeast(1f)
                                    drawRect(
                                        brush = Brush.linearGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                tertiary.copy(alpha = 0.09f),
                                                primary.copy(alpha = 0.14f),
                                                Color.Transparent
                                            ),
                                            start = Offset(sweepX - bandHalfWidth, 0f),
                                            end = Offset(sweepX + bandHalfWidth, size.height * 0.65f)
                                        )
                                    )
                                }
                                val pulseAlpha = if (shouldAnimateLive) {
                                    0.32f + 0.36f * liveMotion.pulse.value
                                } else {
                                    0.42f
                                }
                                val outline = cardShape.createOutline(size, layoutDirection, this)
                                drawOutline(
                                    outline = outline,
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            primary.copy(alpha = pulseAlpha),
                                            tertiary.copy(alpha = pulseAlpha * 0.85f)
                                        ),
                                        start = Offset.Zero,
                                        end = Offset(size.width, size.height)
                                    ),
                                    style = Stroke(width = 1.5.dp.toPx())
                                )
                            }
                        } else {
                            Modifier
                        }
                    )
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
                            .then(
                                if (isLive && shouldAnimateLive) {
                                    Modifier.drawBehind {
                                        val p = liveMotion.pulse.value
                                        drawCircle(
                                            color = primary.copy(alpha = 0.28f * (1f - p * 0.6f)),
                                            radius = (size.minDimension / 2f) + 3.dp.toPx() * p
                                        )
                                    }
                                } else {
                                    Modifier
                                }
                            )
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
                        val shortTitle = remember(item.course.shortName, item.course.name, item.course.code) {
                            SubjectNameFormatter.resolveDisplayShortName(
                                shortName = item.course.shortName,
                                courseName = item.course.name,
                                fallbackCode = item.course.code
                            )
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
                                LiveStatusPill(
                                    motion = liveMotion,
                                    isAnimating = shouldAnimateLive
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        val profLine = item.course.professorName.trim()
                            .ifBlank { item.course.instructor.trim() }
                            .ifBlank { item.course.code }
                        Text(
                            text = profLine,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = cardSubColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (item.isExtraClass && onDeleteExtraClass != null && !isReadOnly) {
                        IconButton(
                            onClick = {
                                haptics.reject()
                                onDeleteExtraClass()
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("timeline_delete_extra_${item.key}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Remove extra class",
                                tint = if (isLive) cs.onPrimaryContainer.copy(alpha = 0.85f) else cs.error.copy(alpha = 0.85f),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    if (onOpenNote != null && !isReadOnly) {
                        val hasNote = item.note.isNotBlank()
                        val noteInteractionSource = remember { MutableInteractionSource() }
                        IconButton(
                            onClick = {
                                haptics.tick()
                                onOpenNote()
                            },
                            interactionSource = noteInteractionSource,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("timeline_note_button_${item.key}")
                        ) {
                            Box(
                                modifier = Modifier.size(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.EditNote,
                                    contentDescription = if (hasNote) "Edit class note" else "Add class note",
                                    tint = when {
                                        hasNote && isLive -> cs.onPrimaryContainer
                                        hasNote -> cs.primary
                                        else -> cardSubColor
                                    },
                                    modifier = Modifier
                                        .size(20.dp)
                                        .expressiveIconTap(
                                            type = IconAnimationType.NOTE_SCRIBBLE,
                                            interactionSource = noteInteractionSource,
                                            tapTrigger = item.note
                                        )
                                )
                                if (hasNote) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(if (isLive) cs.onPrimaryContainer else cs.primary)
                                    )
                                }
                            }
                        }
                    } else if (!(item.isExtraClass && onDeleteExtraClass != null && !isReadOnly)) {
                        Spacer(modifier = Modifier.width(6.dp))
                    }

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

                if (isLive) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LiveClassProgressStrip(
                        progress = liveProgress,
                        remainingMinutes = remainingMinutes,
                        motion = liveMotion,
                        isAnimating = shouldAnimateLive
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
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = if (stats.totalCounted > 0) bunkColor else cardSubColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                // Optional compact metadata pills (Extra, Part X of Y, Lab/Tutorial, or Room) when present
                val typeLabel = componentTypeDisplayLabel(item.componentType, item.course.isLab)
                val showExtraBadge = item.isExtraClass
                val showPartBadge = item.partCount > 1
                val showTypeBadge = typeLabel != "Theory"
                val showRoomBadge = item.roomNumber.isNotBlank()
                if (showExtraBadge || showPartBadge || showTypeBadge || showRoomBadge) {
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (showExtraBadge) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isLive) cs.surface.copy(alpha = 0.32f) else cs.tertiaryContainer,
                                modifier = Modifier.testTag("timeline_extra_badge_${item.key}")
                            ) {
                                Text(
                                    text = "Extra",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 10.5.sp
                                    ),
                                    color = if (isLive) cs.onPrimaryContainer else cs.onTertiaryContainer,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        if (showPartBadge) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isLive) cs.surface.copy(alpha = 0.30f) else cs.primaryContainer,
                                modifier = Modifier.testTag("timeline_part_badge_${item.key}")
                            ) {
                                Text(
                                    text = "Part ${item.partIndex + 1} of ${item.partCount}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 10.5.sp,
                                        fontFeatureSettings = TABULAR_NUMS
                                    ),
                                    color = cs.onPrimaryContainer,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        if (showTypeBadge) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isLive) cs.surface.copy(alpha = 0.32f) else cs.secondaryContainer
                            ) {
                                Text(
                                    text = typeLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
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
                                        fontWeight = FontWeight.Bold,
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
                                    fontWeight = FontWeight.SemiBold,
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
                val statusPills = AttendancePillOrder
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

                var optimisticStatus by remember(item.key, normalizedActiveStatus) {
                    mutableStateOf(normalizedActiveStatus)
                }
                LaunchedEffect(optimisticStatus, normalizedActiveStatus) {
                    if (optimisticStatus != normalizedActiveStatus) {
                        delay(900L)
                        optimisticStatus = normalizedActiveStatus
                    }
                }
                val selectedShape = remember { RoundedCornerShape(18.dp) }
                val idleShape = remember { RoundedCornerShape(14.dp) }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (isReadOnly) 0.45f else 1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    statusPills.forEachIndexed { idx, (statusKey, label) ->
                        val isSelected = optimisticStatus == statusKey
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
                        val pillShape = if (showSemantic || isFocused) selectedShape else idleShape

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
                                    enabled = !isReadOnly,
                                    onClick = {
                                        optimisticStatus = if (optimisticStatus == statusKey) null else statusKey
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

@Composable
private fun LiveStatusPill(
    motion: LiveClassMotionState,
    isAnimating: Boolean,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val pillBg = cs.primary
    val pillFg = cs.onPrimary
    val shimmerColor = cs.onPrimary.copy(alpha = 0.22f)

    Surface(
        shape = CircleShape,
        color = pillBg,
        modifier = modifier
            .graphicsLayer {
                if (isAnimating) {
                    val s = 1f + 0.03f * motion.pulse.value
                    scaleX = s
                    scaleY = s
                }
            }
            .testTag("live_class_pill")
    ) {
        Row(
            modifier = Modifier
                .drawBehind {
                    if (isAnimating) {
                        val centerX = size.width * motion.sweep.value
                        val bandHalf = (size.width * 0.42f).coerceAtLeast(1f)
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, shimmerColor, Color.Transparent),
                                startX = centerX - bandHalf,
                                endX = centerX + bandHalf
                            )
                        )
                    }
                }
                .padding(horizontal = 8.dp, vertical = 2.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Canvas(modifier = Modifier.size(8.dp)) {
                val p = if (isAnimating) motion.pulse.value else 0.35f
                val center = Offset(size.width / 2f, size.height / 2f)
                val coreRadius = 2.2.dp.toPx()
                if (isAnimating) {
                    drawCircle(
                        color = pillFg.copy(alpha = 0.55f * (1f - p)),
                        radius = coreRadius + 2.1.dp.toPx() * p,
                        center = center
                    )
                }
                drawCircle(
                    color = pillFg,
                    radius = coreRadius,
                    center = center
                )
            }
            Text(
                text = "LIVE",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 9.5.sp,
                    letterSpacing = 0.4.sp
                ),
                color = pillFg,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun LiveClassProgressStrip(
    progress: Float,
    remainingMinutes: Int,
    motion: LiveClassMotionState,
    isAnimating: Boolean,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val activeStart = cs.primary
    val activeEnd = cs.tertiary
    val trackColor = cs.onPrimaryContainer.copy(alpha = 0.18f)
    val beaconCenterColor = cs.onPrimary
    val wavePath = remember { Path() }
    val remainingLabel = remember(remainingMinutes) {
        if (remainingMinutes <= 1) "Ending now" else "${remainingMinutes}m left"
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(16.dp)
                .testTag("live_class_progress_wave")
        ) {
            val width = size.width
            if (width <= 2f) return@Canvas
            val centerY = size.height / 2f
            val strokePx = 2.5.dp.toPx()
            val minActivePx = 10.dp.toPx().coerceAtMost(width)
            val splitX = (width * progress.coerceIn(0f, 1f)).coerceIn(minActivePx, width)
            val phaseRad = motion.wavePhase.value * (2f * PI.toFloat())
            val pulse = motion.pulse.value
            val maxSafeAmp = (centerY - strokePx * 0.6f).coerceAtLeast(1.2.dp.toPx())
            val amp = 2.6.dp.toPx().coerceAtMost(maxSafeAmp)
            val wavelength = 22.dp.toPx().coerceAtLeast(8f)

            if (splitX < width - 1f) {
                drawLine(
                    color = trackColor,
                    start = Offset(splitX, centerY),
                    end = Offset(width, centerY),
                    strokeWidth = 2.0.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            val tipY = buildSmoothHorizontalWavePath(
                path = wavePath,
                endX = splitX,
                centerY = centerY,
                amplitude = amp,
                wavelengthPx = wavelength,
                phaseRad = phaseRad,
                maxStepPx = 2.dp.toPx()
            )

            val waveBrush = Brush.horizontalGradient(
                colors = listOf(activeStart, activeEnd),
                startX = 0f,
                endX = splitX.coerceAtLeast(1f)
            )
            drawPath(
                path = wavePath,
                brush = waveBrush,
                style = Stroke(
                    width = strokePx,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            val tipCenter = Offset(splitX, tipY)
            if (isAnimating) {
                drawCircle(
                    color = activeStart.copy(alpha = 0.34f * (1f - pulse * 0.6f)),
                    radius = (3.4.dp + 3.0.dp * pulse).toPx(),
                    center = tipCenter
                )
            }
            drawCircle(
                color = activeStart,
                radius = 3.2.dp.toPx(),
                center = tipCenter
            )
            drawCircle(
                color = beaconCenterColor,
                radius = 1.25.dp.toPx(),
                center = tipCenter
            )
        }

        Text(
            text = remainingLabel,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.sp,
                fontFeatureSettings = TABULAR_NUMS
            ),
            color = cs.onPrimaryContainer.copy(alpha = 0.88f),
            maxLines = 1,
            softWrap = false
        )
    }
}

private fun buildSmoothVerticalWavePath(
    path: Path,
    startY: Float,
    endY: Float,
    originY: Float,
    centerX: Float,
    amplitude: Float,
    wavelengthPx: Float,
    phaseRad: Float,
    maxStepPx: Float
) {
    path.reset()
    val span = endY - startY
    val omega = (2f * PI.toFloat()) / wavelengthPx
    if (span <= 0.5f) {
        val angle = (startY - originY) * omega - phaseRad
        val x = centerX + amplitude * sin(angle)
        path.moveTo(x, startY)
        path.lineTo(x, endY)
        return
    }
    val stepLimit = minOf(maxStepPx, wavelengthPx / 8f).coerceAtLeast(1.5f)
    val segments = ceil(span / stepLimit).toInt().coerceIn(8, 120)
    val dy = span / segments

    var y0 = startY
    val angle0 = (y0 - originY) * omega - phaseRad
    var x0 = centerX + amplitude * sin(angle0)
    var dx0 = amplitude * omega * cos(angle0)
    path.moveTo(x0, y0)

    for (i in 1..segments) {
        val y1 = if (i == segments) endY else startY + i * dy
        val h = y1 - y0
        val angle1 = (y1 - originY) * omega - phaseRad
        val x1 = centerX + amplitude * sin(angle1)
        val dx1 = amplitude * omega * cos(angle1)
        val thirdH = h / 3f

        path.cubicTo(
            x0 + thirdH * dx0,
            y0 + thirdH,
            x1 - thirdH * dx1,
            y1 - thirdH,
            x1,
            y1
        )

        y0 = y1
        x0 = x1
        dx0 = dx1
    }
}

private fun buildSmoothHorizontalWavePath(
    path: Path,
    endX: Float,
    centerY: Float,
    amplitude: Float,
    wavelengthPx: Float,
    phaseRad: Float,
    maxStepPx: Float
): Float {
    path.reset()
    if (endX <= 0.5f) {
        path.moveTo(0f, centerY)
        return centerY
    }
    val omega = (2f * PI.toFloat()) / wavelengthPx
    val piOverSpan = PI.toFloat() / endX
    val stepLimit = minOf(maxStepPx, wavelengthPx / 8f).coerceAtLeast(1.5f)
    val segments = ceil(endX / stepLimit).toInt().coerceIn(10, 96)
    val dx = endX / segments

    fun evalY(x: Float): Float {
        val u = (x / endX).coerceIn(0f, 1f)
        val taper = 0.20f + 0.80f * sin(u * PI.toFloat())
        val angle = x * omega - phaseRad
        return centerY + amplitude * taper * sin(angle)
    }

    fun evalSlope(x: Float): Float {
        val u = (x / endX).coerceIn(0f, 1f)
        val piU = u * PI.toFloat()
        val taper = 0.20f + 0.80f * sin(piU)
        val dTaper = 0.80f * piOverSpan * cos(piU)
        val angle = x * omega - phaseRad
        return amplitude * (dTaper * sin(angle) + taper * omega * cos(angle))
    }

    var x0 = 0f
    var y0 = evalY(x0)
    var dy0 = evalSlope(x0)
    path.moveTo(x0, y0)

    for (i in 1..segments) {
        val x1 = if (i == segments) endX else i * dx
        val h = x1 - x0
        val y1 = evalY(x1)
        val dy1 = evalSlope(x1)
        val thirdH = h / 3f

        path.cubicTo(
            x0 + thirdH,
            y0 + thirdH * dy0,
            x1 - thirdH,
            y1 - thirdH * dy1,
            x1,
            y1
        )

        x0 = x1
        y0 = y1
        dy0 = dy1
    }
    return y0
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
                fontWeight = if (emphasized) FontWeight.ExtraBold else FontWeight.Bold,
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
                    fontWeight = if (emphasized) FontWeight.ExtraBold else FontWeight.Bold,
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
                        fontWeight = if (emphasized) FontWeight.ExtraBold else FontWeight.SemiBold,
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
        contentWindowInsets = { WindowInsets.statusBars },
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        ClearImeFocusOnDispose()
        SheetImeContainer {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
            Column {
                Text(
                    text = if (item.note.isBlank()) "Class Details & Note" else "Edit Class Note",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = cs.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${item.course.code} • ${item.course.name} • $dateLabel",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (onSelectStatus != null) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Attendance Status",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface
                    )
                    val choices = AttendancePillOrder
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        choices.forEach { (statusKey, label) ->
                            val isSelected = normalizedActiveStatus == statusKey
                            val (activeBg, activeFg) = ext.attendanceActiveColors(statusKey)
                            val bg = if (isSelected) activeBg else cs.surfaceContainerHigh
                            val fg = if (isSelected) activeFg else cs.onSurfaceVariant
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = bg,
                                border = if (!isSelected) {
                                    BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f))
                                } else {
                                    null
                                },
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
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold
                                        ),
                                        color = fg,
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
                    .bringIntoViewOnFocusWithMargin(32.dp)
                    .testTag("class_note_input")
            )

            // Board Notes: Snap Board pill button + horizontal thumbnail strip for this date
            run {
                val context = androidx.compose.ui.platform.LocalContext.current
                val scope = androidx.compose.runtime.rememberCoroutineScope()
                val shortCourse = remember(item.course.shortName, item.course.code, item.course.name) {
                    item.course.shortName?.takeIf { it.isNotBlank() }
                        ?: item.course.code.takeIf { it.isNotBlank() }
                        ?: item.course.name
                }
                val classNumber = remember(item.key) {
                    (item.partIndex + 1).coerceAtLeast(1)
                }
                var refreshTick by remember { mutableIntStateOf(0) }
                var boardPhotos by remember(item.course.id, selectedDate, refreshTick) {
                    mutableStateOf(
                        com.unideck.app.domain.BoardNotesManager.listPhotosForCourseOnDate(
                            context, item.course.id, selectedDate
                        )
                    )
                }
                var pendingCaptureFile by remember { mutableStateOf<java.io.File?>(null) }
                var viewingPhoto by remember { mutableStateOf<java.io.File?>(null) }
                var saveToGallery by remember { mutableStateOf(true) }
                LaunchedEffect(context) {
                    val prefs = (context.applicationContext as? com.unideck.app.UniDeckApplication)
                        ?.preferencesRepository?.getPreferencesSync()
                    if (prefs != null) saveToGallery = prefs.boardNotesSaveToGallery
                }

                val cameraLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                    contract = androidx.activity.result.contract.ActivityResultContracts.TakePicture()
                ) { success ->
                    val tempFile = pendingCaptureFile
                    pendingCaptureFile = null
                    if (success && tempFile != null) {
                        scope.launch {
                            com.unideck.app.domain.BoardNotesManager.commitCapturedPhoto(
                                context = context,
                                tempFile = tempFile,
                                subjectId = item.course.id,
                                shortCourse = shortCourse,
                                date = selectedDate,
                                classNumber = classNumber,
                                saveToGallery = saveToGallery
                            )
                            refreshTick++
                        }
                    } else {
                        tempFile?.let { runCatching { it.delete() } }
                    }
                }

                if (viewingPhoto != null) {
                    BoardPhotoViewerDialog(
                        file = viewingPhoto!!,
                        onDismiss = { viewingPhoto = null },
                        onDelete = {
                            viewingPhoto?.let { com.unideck.app.domain.BoardNotesManager.deletePhoto(it) }
                            refreshTick++
                        }
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = cs.secondaryContainer,
                            onClick = {
                                haptics.tick()
                                runCatching {
                                    val (tmp, uri) = com.unideck.app.domain.BoardNotesManager.createTempCaptureTarget(context)
                                    pendingCaptureFile = tmp
                                    cameraLauncher.launch(uri)
                                }
                            },
                            modifier = Modifier.testTag("snap_board_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = androidx.compose.material.icons.Icons.Rounded.PhotoCamera,
                                    contentDescription = null,
                                    tint = cs.onSecondaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Snap Board",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onSecondaryContainer,
                                    maxLines = 1
                                )
                            }
                        }
                        if (boardPhotos.isNotEmpty()) {
                            Text(
                                text = "${boardPhotos.size} ${if (boardPhotos.size == 1) "photo" else "photos"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }

                    if (boardPhotos.isNotEmpty()) {
                        androidx.compose.foundation.lazy.LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(
                                count = boardPhotos.size,
                                key = { boardPhotos[it].absolutePath }
                            ) { idx ->
                                val photoFile = boardPhotos[idx]
                                BoardPhotoThumbnail(
                                    file = photoFile,
                                    onClick = { viewingPhoto = photoFile },
                                    onDelete = {
                                        com.unideck.app.domain.BoardNotesManager.deletePhoto(photoFile)
                                        refreshTick++
                                    },
                                    modifier = Modifier.size(72.dp)
                                )
                            }
                        }
                    }
                }
            }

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
                        Text("Clear", fontWeight = FontWeight.Bold)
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
                    Text("Save Note", fontWeight = FontWeight.Bold)
                }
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
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold)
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
                    placeholder = { Text("Holiday name (optional) - e.g., Diwali, Fest") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocusWithMargin(32.dp)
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
                Text(if (isEditingExisting) "Save" else "Mark Holiday", fontWeight = FontWeight.Bold)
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
                Text("Cancel", fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

private val HOLIDAY_PRESET_CHIPS = listOf("Navratri", "Diwali", "Holi", "Winter Break")
private val HOLIDAY_SHORT_DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d")
private val HOLIDAY_FULL_DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy")
private val HOLIDAY_TILE_DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HolidayVacationBottomSheet(
    selectedDate: LocalDate,
    initialName: String = "",
    initialStartEpochDay: Long = selectedDate.toEpochDay(),
    initialEndEpochDay: Long = selectedDate.toEpochDay(),
    isEditingExisting: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (startEpochDay: Long, endEpochDay: Long, name: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberUniDeckHaptics()
    val cs = MaterialTheme.colorScheme

    var startEpochDay by remember(selectedDate, initialStartEpochDay) {
        mutableLongStateOf(initialStartEpochDay)
    }
    var endEpochDay by remember(selectedDate, initialStartEpochDay, initialEndEpochDay) {
        mutableLongStateOf(maxOf(initialStartEpochDay, initialEndEpochDay))
    }
    var isDateRange by remember(initialStartEpochDay, initialEndEpochDay) {
        mutableStateOf(initialEndEpochDay > initialStartEpochDay)
    }
    var name by remember(initialName) { mutableStateOf(initialName) }
    var pickingStartDate by remember { mutableStateOf(false) }
    var pickingEndDate by remember { mutableStateOf(false) }

    if (pickingStartDate) {
        UniDeckDatePickerDialog(
            initialEpochDay = startEpochDay,
            onDismiss = { pickingStartDate = false },
            onDateSelected = { picked ->
                startEpochDay = picked
                endEpochDay = maxOf(picked, endEpochDay)
                pickingStartDate = false
            }
        )
    }

    if (pickingEndDate) {
        UniDeckDatePickerDialog(
            initialEpochDay = maxOf(startEpochDay, endEpochDay),
            onDismiss = { pickingEndDate = false },
            onDateSelected = { picked ->
                endEpochDay = maxOf(startEpochDay, picked)
                pickingEndDate = false
            }
        )
    }

    val startLocal = remember(startEpochDay) { LocalDate.ofEpochDay(startEpochDay) }
    val clampedEndEpochDay = maxOf(startEpochDay, endEpochDay)
    val endLocal = remember(clampedEndEpochDay) { LocalDate.ofEpochDay(clampedEndEpochDay) }
    val dayCount = (clampedEndEpochDay - startEpochDay + 1L).toInt()
    val spanPillText = remember(startEpochDay, clampedEndEpochDay) {
        val rangeText = when {
            startEpochDay == clampedEndEpochDay -> startLocal.format(HOLIDAY_SHORT_DATE_FMT)
            startLocal.year == endLocal.year -> {
                "${startLocal.format(HOLIDAY_SHORT_DATE_FMT)} – ${endLocal.format(HOLIDAY_SHORT_DATE_FMT)}"
            }
            else -> {
                "${startLocal.format(HOLIDAY_FULL_DATE_FMT)} – ${endLocal.format(HOLIDAY_FULL_DATE_FMT)}"
            }
        }
        val dayUnit = if (dayCount == 1) "day" else "days"
        "$dayCount $dayUnit • $rangeText"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        tonalElevation = 0.dp,
        contentWindowInsets = { WindowInsets.statusBars },
        containerColor = cs.surfaceContainerLow
    ) {
        ClearImeFocusOnDispose()
        SheetImeContainer {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .testTag("holiday_vacation_bottom_sheet"),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isEditingExisting) "Edit Holiday / Vacation" else "Mark Holiday / Vacation",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = cs.onSurface
                )
                val singleDateLabel = remember(startEpochDay) { startLocal.format(CLASS_DATE_FORMATTER) }
                Text(
                    text = when {
                        isEditingExisting -> "Update the holiday dates or label."
                        isDateRange -> "Regular classes & class reminders pause automatically across these dates."
                        else -> "Regular classes & class reminders pause automatically on $singleDateLabel."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }

            // Single Day | Date Range segmented toggle
            val modeLabels = listOf("Single Day", "Date Range")
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("holiday_mode_segmented_row")
            ) {
                modeLabels.forEachIndexed { idx, label ->
                    val selected = if (idx == 0) !isDateRange else isDateRange
                    SegmentedButton(
                        selected = selected,
                        onClick = {
                            haptics.tick()
                            if (idx == 0) {
                                isDateRange = false
                                endEpochDay = startEpochDay
                            } else {
                                isDateRange = true
                                endEpochDay = maxOf(startEpochDay, endEpochDay)
                            }
                        },
                        shape = SegmentedButtonDefaults.itemShape(idx, modeLabels.size),
                        label = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                                ),
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.testTag(if (idx == 0) "holiday_mode_single" else "holiday_mode_range")
                    )
                }
            }

            // Date Picker Tiles
            if (isDateRange) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HolidayDatePickerTile(
                            title = "Start Date",
                            epochDay = startEpochDay,
                            onClick = {
                                haptics.tick()
                                pickingStartDate = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("holiday_start_date_picker")
                        )
                        HolidayDatePickerTile(
                            title = "End Date",
                            epochDay = clampedEndEpochDay,
                            onClick = {
                                haptics.tick()
                                pickingEndDate = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("holiday_end_date_picker")
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = cs.primaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier.testTag("holiday_span_pill")
                    ) {
                        Text(
                            text = spanPillText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = TABULAR_NUMS
                            ),
                            color = cs.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            } else {
                HolidayDatePickerTile(
                    title = "Holiday Date",
                    epochDay = startEpochDay,
                    onClick = {
                        haptics.tick()
                        pickingStartDate = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("holiday_single_date_picker")
                )
            }

            // Holiday / Vacation Name input + 1-tap preset chips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 60) name = it },
                    label = { Text("Holiday / Vacation Name") },
                    placeholder = { Text("e.g. Navratri, Diwali Break, Winter Vacation") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocusWithMargin(32.dp)
                        .testTag("holiday_name_input")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    HOLIDAY_PRESET_CHIPS.forEach { preset ->
                        val isSelected = name.trim().equals(preset, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                haptics.tick()
                                name = if (isSelected) "" else preset
                            },
                            label = { Text(preset, maxLines = 1) },
                            modifier = Modifier.testTag("holiday_preset_${preset.lowercase().replace(' ', '_')}")
                        )
                    }
                }
            }

            // Action row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        haptics.tick()
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("holiday_sheet_cancel")
                ) {
                    Text("Cancel", fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = {
                        haptics.confirm()
                        val resolvedEnd = if (isDateRange) maxOf(startEpochDay, endEpochDay) else startEpochDay
                        onConfirm(startEpochDay, resolvedEnd, name.trim())
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("holiday_sheet_confirm")
                ) {
                    Text(
                        text = when {
                            isEditingExisting -> "Save"
                            isDateRange -> "Save Vacation"
                            else -> "Mark Holiday"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            }
        }
    }
}

@Composable
private fun HolidayDatePickerTile(
    title: String,
    epochDay: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val formatted = remember(epochDay) {
        LocalDate.ofEpochDay(epochDay).format(HOLIDAY_TILE_DATE_FMT)
    }
    val shape = RoundedCornerShape(16.dp)
    Surface(
        shape = shape,
        color = cs.surfaceContainerHigh,
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(cs.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.CalendarMonth,
                    contentDescription = null,
                    tint = cs.onPrimaryContainer,
                    modifier = Modifier.size(16.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = formatted,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = TABULAR_NUMS
                    ),
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
