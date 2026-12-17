package com.unideck.app.ui.components

import android.content.Context
import android.os.PowerManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected as semanticsSelected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.domain.AttendanceHealth
import com.unideck.app.domain.PercentageFormatter
import com.unideck.app.ui.theme.LocalUniDeckColors
import com.unideck.app.ui.theme.TABULAR_NUMS
import com.unideck.app.ui.theme.UniDeckExtendedColors
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Uniform 24.dp rounded card shape used across standalone cards in UniDeck.
 */
val UniformCardShape = RoundedCornerShape(24.dp)

/**
 * 9-Sided Scalloped Organic Shape (Material 3 Expressive Cookie9Sided equivalent).
 */
val Cookie9SidedShape: Shape = object : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = min(cx, cy)
        val baseR = radius * 0.90f
        val ampR = radius * 0.10f
        val steps = 108
        for (i in 0..steps) {
            val theta = (i.toFloat() / steps) * (2.0 * PI) - (PI / 2.0)
            val r = baseR + ampR * cos(9.0 * theta).toFloat()
            val x = cx + r * cos(theta).toFloat()
            val y = cy + r * sin(theta).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

/**
 * Connected grouped card shape: 24.dp outer corners at top/bottom of a stack and 8.dp inner corners.
 */
@Suppress("UNUSED_PARAMETER")
fun expressiveConnectedCardShape(
    index: Int,
    count: Int,
    cutCorners: Boolean = false
): CornerBasedShape {
    val outer = 24.dp
    val inner = 8.dp
    val top = if (index == 0) outer else inner
    val bottom = if (index >= count - 1) outer else inner
    return RoundedCornerShape(topStart = top, topEnd = top, bottomEnd = bottom, bottomStart = bottom)
}

@Suppress("UNUSED_PARAMETER")
fun expressiveGroupShape(index: Int, count: Int): RoundedCornerShape = UniformCardShape

/**
 * Material 3 Expressive Grade Badge (`A+` through `F`).
 * Applies subtle event-driven organic badge morphing on high-honor grades (`A+`/`A`)
 * using a short spring transition — strictly scoped to small badges.
 */
@Composable
fun ScallopedGradeBadge(
    gradeLabel: String,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    useTertiary: Boolean = false
) {
    val isPlaceholder = gradeLabel == "--" || gradeLabel == "—"
    val isFail = gradeLabel == "F"
    val isTopGrade = gradeLabel == "A+" || gradeLabel == "A"
    val containerColor = when {
        isPlaceholder -> MaterialTheme.colorScheme.surfaceContainerHigh
        isFail -> MaterialTheme.colorScheme.errorContainer
        useTertiary -> MaterialTheme.colorScheme.tertiaryContainer
        isTopGrade -> MaterialTheme.colorScheme.primaryContainer
        gradeLabel == "B" || gradeLabel == "C" -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.secondaryContainer
    }
    val contentColor = when {
        isPlaceholder -> MaterialTheme.colorScheme.onSurfaceVariant
        isFail -> MaterialTheme.colorScheme.onErrorContainer
        useTertiary -> MaterialTheme.colorScheme.onTertiaryContainer
        isTopGrade -> MaterialTheme.colorScheme.onPrimaryContainer
        gradeLabel == "B" || gradeLabel == "C" -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.onSecondaryContainer
    }
    val scallopDepth by animateFloatAsState(
        targetValue = if (isTopGrade) 0.085f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "gradeBadgeScallop"
    )
    val badgeShape: Shape = if (scallopDepth > 0.01f) {
        MorphingOrganicBadgeShape(lobes = 9, scallopDepth = scallopDepth)
    } else {
        RoundedCornerShape(12.dp)
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(badgeShape)
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = gradeLabel,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (size >= 40.dp) 13.5.sp else 12.sp,
                fontFeatureSettings = TABULAR_NUMS
            ),
            color = contentColor,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * Material 3 Expressive Connected Pill Button Group (`height = 38.dp`, `3.dp` gap).
 * Active tab morphs into a full pill (`CircleShape`) with primary/tertiary fill;
 * inactive tabs use `surfaceContainerHigh` with `12.dp` corners.
 */
@Composable
fun ExpressiveConnectedButtonGroup(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    testTags: List<String> = emptyList()
) {
    val haptics = rememberUniDeckHaptics()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(38.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            val cornerRadius by animateDpAsState(
                targetValue = if (selected) 19.dp else 12.dp,
                animationSpec = spring(dampingRatio = 0.8f, stiffness = 380f),
                label = "pillCorner"
            )
            val containerColor by animateColorAsState(
                targetValue = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                animationSpec = tween(200),
                label = "pillBg"
            )
            val contentColor by animateColorAsState(
                targetValue = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = tween(200),
                label = "pillFg"
            )
            val shape = RoundedCornerShape(cornerRadius)
            val tag = testTags.getOrNull(idx) ?: "connected_tab_$idx"

            Surface(
                shape = shape,
                color = containerColor,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(shape)
                    .clickable {
                        haptics.tick()
                        onSelect(idx)
                    }
                    .testTag(tag)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold
                        ),
                        color = contentColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun UniDeckWordmark(
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 22.sp,
    weight: FontWeight = FontWeight.ExtraBold
) {
    val ext = LocalUniDeckColors.current
    val leadingColor = if (ext.isDark) Color(0xFFFFFFFF) else ext.wordmarkLeading
    val accentColor = MaterialTheme.colorScheme.primary

    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = leadingColor)) {
                append("Uni")
            }
            withStyle(SpanStyle(color = accentColor)) {
                append("Deck")
            }
        },
        style = MaterialTheme.typography.headlineSmall.copy(
            fontSize = fontSize,
            fontWeight = weight,
            letterSpacing = (-0.5).sp
        ),
        modifier = modifier.semantics {
            contentDescription = "UniDeck"
        }
    )
}

/**
 * Explicit high-contrast SwitchColors using MaterialTheme.colorScheme tokens so checked and
 * unchecked switches remain clearly separated from card surfaces across Light, Dark, and AMOLED modes.
 */
@Composable
fun uniDeckSwitchColors(): SwitchColors {
    val cs = MaterialTheme.colorScheme
    return SwitchDefaults.colors(
        checkedThumbColor = cs.onPrimary,
        checkedTrackColor = cs.primary,
        checkedBorderColor = cs.primary,
        checkedIconColor = cs.primary,
        uncheckedThumbColor = cs.onSurfaceVariant,
        uncheckedTrackColor = cs.surfaceContainerHighest,
        uncheckedBorderColor = cs.outline,
        uncheckedIconColor = cs.surface
    )
}

/**
 * Slim single-line banner shown when viewing a past or manually completed semester.
 */
@Composable
fun ArchivedSemesterBanner(
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
            .fillMaxWidth()
            .testTag("archived_semester_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Read-only",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Viewing archived semester • Read-only",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            val haptics = rememberUniDeckHaptics()
            TextButton(
                onClick = {
                    haptics.confirm()
                    onUnlock()
                },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.testTag("unlock_archived_semester_button")
            ) {
                Text(
                    text = "Unlock",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/**
 * Hero card with subtle 10% opacity top-left radial tint of active primary color,
 * uniform 20.dp rounded corners (or cut corners when enabled), and borderless tonal container.
 */
@Composable
fun HeroTintCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val ext = LocalUniDeckColors.current
    val primary = MaterialTheme.colorScheme.primary
    val shape = MaterialTheme.shapes.large

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape),
        shape = shape,
        color = ext.cardSurface,
        border = if (!ext.isDark) BorderStroke(1.dp, ext.cardBorder) else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(primary.copy(alpha = 0.10f), Color.Transparent),
                            center = Offset(0f, 0f),
                            radius = size.maxDimension * 0.85f
                        )
                    )
                }
                .padding(16.dp),
            content = content
        )
    }
}

/**
 * Uniform borderless tonal card with 20.dp rounded corners (or cut corners when enabled) and 16.dp internal padding.
 */
@Composable
fun ExpressiveGroupedCard(
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val ext = LocalUniDeckColors.current
    val shape = MaterialTheme.shapes.large

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = ext.cardSurface,
        border = if (!ext.isDark) BorderStroke(1.dp, ext.cardBorder) else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun healthColor(health: AttendanceHealth): Color {
    val ext = LocalUniDeckColors.current
    return when (health) {
        AttendanceHealth.SAFE -> ext.safe
        AttendanceHealth.MARGIN -> ext.margin
        AttendanceHealth.DANGER -> ext.danger
        AttendanceHealth.NONE -> MaterialTheme.colorScheme.onSurfaceVariant
    }
}

@Composable
fun CircularAttendanceRing(
    percentage: Double,
    health: AttendanceHealth,
    hasData: Boolean = true,
    size: Dp = 56.dp,
    strokeWidth: Dp = 5.5.dp,
    modifier: Modifier = Modifier,
    present: Int? = null,
    total: Int? = null
) {
    val ringColor = if (hasData) healthColor(health) else MaterialTheme.colorScheme.outline
    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
    val progressTarget = if (hasData) {
        if (present != null && total != null) {
            PercentageFormatter.progressFraction(present, total)
        } else {
            PercentageFormatter.progressFraction(percentage)
        }
    } else {
        0f
    }
    val animatedProgressState = animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "ringProgress"
    )

    val percentText = if (hasData) {
        if (present != null && total != null) {
            PercentageFormatter.formatInt(present, total)
        } else {
            PercentageFormatter.formatInt(percentage)
        }
    } else {
        "--"
    }
    val ringDescription = if (hasData) "$percentText attendance" else "No attendance data"
    val labelFontSize = when {
        size >= 64.dp -> 15.sp
        size <= 44.dp -> 10.5.sp
        else -> 12.sp
    }

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = ringDescription },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = strokeWidth.toPx()
            val inset = stroke / 2f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = animatedProgressState.value * 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Text(
            text = percentText,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = labelFontSize,
                fontFeatureSettings = TABULAR_NUMS
            ),
            color = if (hasData) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * Canonical left-to-right attendance action pill definitions: Can / Abs / Pre.
 */
val AttendancePillOrder: List<Pair<String, String>> = listOf(
    AttendanceStatus.CANCELLED to "Can",
    AttendanceStatus.ABSENT to "Abs",
    AttendanceStatus.PRESENT to "Pre"
)

/**
 * Returns the vibrant active/tapped (container, onContainer) semantic colors for an attendance status.
 */
fun UniDeckExtendedColors.attendanceActiveColors(statusKey: String): Pair<Color, Color> {
    val bg = when (AttendanceStatus.normalize(statusKey)) {
        AttendanceStatus.CANCELLED -> cancelledSelected
        AttendanceStatus.ABSENT -> absentContent
        else -> presentContent
    }
    val fg = when {
        bg == presentContent && bg.luminance() > 0.45f -> Color(0xFF032112)
        bg.luminance() > 0.45f -> Color(0xFF0B1117)
        else -> Color.White
    }
    return bg to fg
}

@Composable
fun AttendanceActionRow(
    activeStatus: String?,
    onSelectStatus: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTagPrefix: String = "att"
) {
    val ext = LocalUniDeckColors.current
    val haptics = rememberUniDeckHaptics()
    var flashStatus by remember { mutableStateOf<String?>(null) }
    var flashTick by remember { mutableIntStateOf(0) }
    var pulseIdx by remember { mutableStateOf<Int?>(null) }
    var pulseTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(flashTick) {
        if (flashStatus != null) {
            delay(360L)
            flashStatus = null
        }
    }
    LaunchedEffect(pulseTick) {
        if (pulseIdx != null) {
            delay(260L)
            pulseIdx = null
        }
    }

    val interactionSources = remember { List(3) { MutableInteractionSource() } }
    val pressed0 by interactionSources[0].collectIsPressedAsState()
    val pressed1 by interactionSources[1].collectIsPressedAsState()
    val pressed2 by interactionSources[2].collectIsPressedAsState()
    val pressedStates = listOf(pressed0, pressed1, pressed2)
    val pressedIdx = pressedStates.indexOfFirst { it }.takeIf { it >= 0 }
    val focusIdx = pressedIdx ?: pulseIdx

    fun triggerAction(idx: Int, status: String) {
        haptics.forAttendanceStatus(status)
        pulseIdx = idx
        pulseTick++
        if (activeStatus == null) {
            flashStatus = status
            flashTick++
        }
        onSelectStatus(status)
    }

    val items = AttendancePillOrder.map { (statusKey, label) ->
        val suffix = when (statusKey) {
            AttendanceStatus.CANCELLED -> "cancelled"
            AttendanceStatus.ABSENT -> "absent"
            else -> "present"
        }
        Triple(statusKey, label, "${testTagPrefix}_$suffix")
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { idx, (statusKey, label, tag) ->
            val isFocused = focusIdx == idx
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
                label = "attPillWeight"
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
                label = "attPillNudge"
            )

            val normalizedActive = activeStatus?.let(AttendanceStatus::normalize)

            val semanticFill = when (statusKey) {
                AttendanceStatus.PRESENT -> ext.presentFill
                AttendanceStatus.ABSENT -> ext.absentFill
                else -> ext.cancelledFill
            }
            val semanticContent = when (statusKey) {
                AttendanceStatus.PRESENT -> ext.presentContent
                AttendanceStatus.ABSENT -> ext.absentContent
                else -> ext.cancelledContent
            }
            val (semanticSelectedBg, semanticSolidOnContent) = ext.attendanceActiveColors(statusKey)

            TonalStatusButton(
                label = label,
                selected = normalizedActive == statusKey,
                flashing = flashStatus == statusKey,
                isPressed = pressedStates[idx],
                isFocused = isFocused,
                nudgeOffsetState = pillNudgeState,
                interactionSource = interactionSources[idx],
                semanticFill = semanticFill,
                semanticContent = semanticContent,
                semanticSelectedBg = semanticSelectedBg,
                semanticSolidOnContent = semanticSolidOnContent,
                enabled = enabled,
                onClick = { triggerAction(idx, statusKey) },
                modifier = Modifier
                    .weight(pillWeight.coerceAtLeast(0.6f))
                    .testTag(tag)
            )
        }
    }
}

@Composable
private fun TonalStatusButton(
    label: String,
    selected: Boolean,
    flashing: Boolean,
    isPressed: Boolean,
    isFocused: Boolean,
    nudgeOffsetState: State<Dp>,
    interactionSource: MutableInteractionSource,
    semanticFill: Color,
    semanticContent: Color,
    semanticSelectedBg: Color,
    semanticSolidOnContent: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalUniDeckColors.current
    val isHighlighted = selected || flashing
    val isMorphExpanded = isHighlighted || isPressed || isFocused

    val cornerRadius by animateDpAsState(
        targetValue = if (isMorphExpanded) 18.dp else 14.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tonalStatusRadius"
    )
    val pressScaleState = animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tonalStatusScale"
    )
    val shape = RoundedCornerShape(cornerRadius.coerceAtLeast(0.dp))

    val bg = when {
        isHighlighted -> semanticSelectedBg
        isPressed -> semanticFill
        else -> cs.surfaceContainerHigh
    }
    val fg = when {
        isHighlighted -> semanticSolidOnContent
        isPressed -> semanticContent
        !ext.isDark -> cs.onSurface.copy(alpha = 0.84f)
        else -> cs.onSurfaceVariant
    }

    Surface(
        modifier = modifier
            .height(36.dp)
            .graphicsLayer {
                val s = pressScaleState.value
                scaleX = s
                scaleY = s
                translationX = nudgeOffsetState.value.toPx()
            }
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                enabled = enabled,
                onClick = onClick
            ),
        shape = shape,
        color = bg,
        border = if (!isHighlighted && !isPressed) {
            BorderStroke(1.dp, cs.outlineVariant.copy(alpha = if (ext.isDark) 0.45f else 0.9f))
        } else {
            null
        },
        shadowElevation = if (isHighlighted) 2.dp else 0.dp
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (isHighlighted) FontWeight.ExtraBold else FontWeight.Bold,
                    fontSize = 13.sp
                ),
                color = fg,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Immutable
data class ExpressiveNavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
    val iconAnimationType: IconAnimationType = IconAnimationType.CHECK_POP
)

/**
 * PixelPlayer-inspired floating pill Material 3 Expressive navigation bar.
 * Features a bouncy spring expanding active pill indicator, icon scale pop,
 * generous floating margins, and proper system navigation bar inset handling.
 */
@Composable
fun ExpressiveFloatingNavBar(
    tabs: List<ExpressiveNavTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    applyNavigationBarsPadding: Boolean = true,
    tonalElevation: Dp = 4.dp,
    shadowElevation: Dp = 6.dp,
    trailingAction: (@Composable () -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()
    val scope = rememberCoroutineScope()
    val tabBounds = remember(tabs.size) { arrayOfNulls<Rect>(tabs.size) }
    val pillDragOffsetX = remember { Animatable(0f) }
    var isDraggingActivePill by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (applyNavigationBarsPadding) Modifier.navigationBarsPadding() else Modifier)
            .padding(
                horizontal = 16.dp,
                vertical = if (applyNavigationBarsPadding) 10.dp else 6.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = if (applyNavigationBarsPadding) cs.surfaceContainerHigh else cs.surfaceContainer,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = if (applyNavigationBarsPadding) 0.25f else 0.45f)),
                tonalElevation = tonalElevation,
                shadowElevation = shadowElevation,
                modifier = Modifier.widthIn(max = 420.dp)
            ) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                        .animateContentSize(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                tabs.forEachIndexed { idx, tab ->
                    val selected = idx == selectedIndex
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()

                    val pressScaleState = animateFloatAsState(
                        targetValue = if (isPressed) 0.94f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "navTabPressScale"
                    )

                    val pillBg by animateColorAsState(
                        targetValue = if (selected) cs.primaryContainer else Color.Transparent,
                        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                        label = "navPillBg"
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (selected) cs.primary else cs.onSurfaceVariant,
                        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                        label = "navIconTint"
                    )

                    Surface(
                        shape = CircleShape,
                        color = pillBg,
                        modifier = Modifier
                            .height(48.dp)
                            .defaultMinSize(minWidth = 56.dp)
                            .zIndex(if (selected && isDraggingActivePill) 1f else 0f)
                            .onGloballyPositioned { coords ->
                                tabBounds[idx] = coords.boundsInParent()
                            }
                            .graphicsLayer {
                                val s = pressScaleState.value
                                scaleX = s
                                scaleY = s
                                if (selected) {
                                    translationX = pillDragOffsetX.value
                                }
                            }
                            .clip(CircleShape)
                            .then(
                                if (selected && tabs.size > 1) {
                                    Modifier.pointerInput(selectedIndex, tabs.size) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                haptics.tick()
                                                isDraggingActivePill = true
                                                scope.launch { pillDragOffsetX.snapTo(0f) }
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                val activeRect = tabBounds.getOrNull(selectedIndex)
                                                    ?: return@detectDragGesturesAfterLongPress
                                                val firstLeft = tabBounds.firstOrNull()?.left ?: activeRect.left
                                                val lastRight = tabBounds.lastOrNull()?.right ?: activeRect.right
                                                val minX = firstLeft - activeRect.left
                                                val maxX = (lastRight - activeRect.right).coerceAtLeast(minX)
                                                val nextOffset = (pillDragOffsetX.value + dragAmount.x).coerceIn(minX, maxX)
                                                scope.launch { pillDragOffsetX.snapTo(nextOffset) }
                                            },
                                            onDragEnd = {
                                                val activeRect = tabBounds.getOrNull(selectedIndex)
                                                val currentCenterX = activeRect?.let {
                                                    (it.left + it.width / 2f) + pillDragOffsetX.value
                                                }
                                                val nearestIdx = if (currentCenterX != null) {
                                                    tabBounds.indices.minByOrNull { i ->
                                                        val b = tabBounds[i] ?: return@minByOrNull Float.MAX_VALUE
                                                        abs((b.left + b.width / 2f) - currentCenterX)
                                                    } ?: selectedIndex
                                                } else {
                                                    selectedIndex
                                                }
                                                isDraggingActivePill = false
                                                if (nearestIdx != selectedIndex) {
                                                    haptics.tick()
                                                    scope.launch { pillDragOffsetX.snapTo(0f) }
                                                    onSelect(nearestIdx)
                                                } else {
                                                    scope.launch {
                                                        pillDragOffsetX.animateTo(
                                                            targetValue = 0f,
                                                            animationSpec = spring(
                                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                                stiffness = Spring.StiffnessMedium
                                                            )
                                                        )
                                                    }
                                                }
                                            },
                                            onDragCancel = {
                                                isDraggingActivePill = false
                                                scope.launch {
                                                    pillDragOffsetX.animateTo(
                                                        targetValue = 0f,
                                                        animationSpec = spring(
                                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                                            stiffness = Spring.StiffnessMedium
                                                        )
                                                    )
                                                }
                                            }
                                        )
                                    }
                                } else {
                                    Modifier
                                }
                            )
                            .semantics {
                                semanticsSelected = selected
                                contentDescription = tab.label
                            }
                            .clickable(
                                interactionSource = interactionSource,
                                indication = LocalIndication.current,
                                role = Role.Tab
                            ) {
                                haptics.tick()
                                onSelect(idx)
                            }
                            .testTag(tab.testTag)
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(horizontal = if (selected) 16.dp else 14.dp)
                                .animateContentSize(
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier
                                    .size(22.dp)
                                    .expressiveIconTap(
                                        type = tab.iconAnimationType,
                                        interactionSource = interactionSource,
                                        tapTrigger = selected.takeIf { it }
                                    )
                            )
                            AnimatedVisibility(
                                visible = selected,
                                enter = fadeIn(animationSpec = tween(150)) + expandHorizontally(
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    ),
                                    expandFrom = Alignment.Start
                                ),
                                exit = fadeOut(animationSpec = tween(100)) + shrinkHorizontally(
                                    animationSpec = tween(130, easing = FastOutSlowInEasing),
                                    shrinkTowards = Alignment.Start
                                )
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = cs.onPrimaryContainer,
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
            trailingAction?.invoke()
        }
    }
}

/**
 * Compact circular `+` action button docked beside [ExpressiveFloatingNavBar].
 * Animates out with a quick "boom" pop burst (1.0f -> 1.2f -> 0f + fade) when scrolling
 * or switching tabs, and springs back in cleanly when settled. Hidden/fading states
 * never intercept taps on underlying controls.
 */
@Composable
fun DockedBoomFabButton(
    visible: Boolean,
    expanded: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "docked_boom_fab"
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()
    val scale = remember { Animatable(if (visible) 1f else 0f) }
    val alpha = remember { Animatable(if (visible) 1f else 0f) }

    LaunchedEffect(visible) {
        if (visible) {
            coroutineScope {
                launch {
                    alpha.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing)
                    )
                }
                launch {
                    scale.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = 0.58f,
                            stiffness = 480f
                        )
                    )
                }
            }
        } else {
            // Quick "boom" burst upward before shrinking & fading cleanly away.
            scale.animateTo(
                targetValue = 1.2f,
                animationSpec = tween(durationMillis = 85, easing = FastOutSlowInEasing)
            )
            coroutineScope {
                launch {
                    scale.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 145, easing = FastOutLinearInEasing)
                    )
                }
                launch {
                    alpha.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 125, easing = FastOutLinearInEasing)
                    )
                }
            }
        }
    }

    val iconRotation by animateFloatAsState(
        targetValue = if (expanded) 45f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "dockedFabRotation"
    )
    val bgColor by animateColorAsState(
        targetValue = if (expanded) cs.primaryContainer else cs.primary,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "dockedFabBg"
    )
    val fgColor by animateColorAsState(
        targetValue = if (expanded) cs.onPrimaryContainer else cs.onPrimary,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "dockedFabFg"
    )

    val isInteractive = visible && alpha.value > 0.05f
    Box(
        modifier = modifier
            .size(48.dp)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                this.alpha = alpha.value
            },
        contentAlignment = Alignment.Center
    ) {
        if (isInteractive) {
            Surface(
                shape = CircleShape,
                color = bgColor,
                shadowElevation = 6.dp,
                tonalElevation = 4.dp,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button) {
                        haptics.tick()
                        onClick()
                    }
                    .testTag(testTag)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = contentDescription,
                        tint = fgColor,
                        modifier = Modifier
                            .size(24.dp)
                            .graphicsLayer { rotationZ = iconRotation }
                    )
                }
            }
        }
    }
}

/**
 * Tracks whether the enclosing RootTabLayer is currently visible to the user so hidden
 * tabs pause infinite Compose animations and Canvas frame loops to conserve battery.
 */
val LocalTabActive = compositionLocalOf { true }

/**
 * Returns true only when the current tab is visible, the host Activity is RESUMED,
 * and Android Battery Saver mode is off — eliminating idle 60/120Hz GPU wakeups.
 */
@Composable
fun rememberShouldAnimateInTab(extraCondition: Boolean = true): Boolean {
    if (!extraCondition || !LocalTabActive.current) return false
    val lifecycleOwner = LocalLifecycleOwner.current
    val lifecycleState by lifecycleOwner.lifecycle.currentStateAsState()
    if (!lifecycleState.isAtLeast(Lifecycle.State.RESUMED)) return false
    val context = LocalContext.current
    val powerManager = remember(context) {
        context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    }
    val isPowerSave = remember(powerManager, lifecycleState) {
        powerManager?.isPowerSaveMode == true
    }
    return !isPowerSave
}
