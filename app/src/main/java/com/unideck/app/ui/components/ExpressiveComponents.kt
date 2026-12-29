package com.unideck.app.ui.components

import android.content.Context
import android.os.Build
import android.os.PowerManager
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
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
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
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

private val GRADE_SHINE_RANKS = mapOf(
    "F" to 0,
    "E" to 1,
    "D" to 2,
    "C" to 3,
    "B" to 4,
    "A" to 5,
    "A+" to 6
)

private val TARGET_SHINE_GRADES = setOf("B", "C", "D", "E")

private fun normalizeGradeToken(raw: String?): String? {
    val cleaned = raw?.trim()?.uppercase()?.replace("A_PLUS", "A+") ?: return null
    return cleaned.takeIf { it in GRADE_SHINE_RANKS }
}

/**
 * Returns true when a grade badge should render its continuous shine sweep and
 * target-met celebration:
 * - `A+` and `A` always shine by default.
 * - `F` and unrecognized grades never shine.
 * - `B`/`C`/`D`/`E` shine only when [targetGrade] is in `{B, C, D, E}` and
 *   the current grade meets or exceeds [targetGrade].
 */
fun shouldGradeBadgeShine(grade: String, targetGrade: String? = null): Boolean {
    val normalizedGrade = normalizeGradeToken(grade) ?: return false
    if (normalizedGrade == "F") return false
    if (normalizedGrade == "A+" || normalizedGrade == "A") return true
    val normalizedTarget = normalizeGradeToken(targetGrade) ?: return false
    if (normalizedTarget !in TARGET_SHINE_GRADES) return false
    val gradeRank = GRADE_SHINE_RANKS[normalizedGrade] ?: return false
    val targetRank = GRADE_SHINE_RANKS[normalizedTarget] ?: return false
    return gradeRank >= targetRank
}

/**
 * Material 3 Expressive Grade Badge (`A+` through `F`).
 * `A+` renders with a distinct 10-point sunburst/soft-burst shape, `A` preserves the 9-lobe
 * scalloped cookie shape, `B`/`C`/`D`/`E` use distinct Material 3 Expressive `MaterialShapes`
 * (Clover4Leaf, Pentagon, Pill, Circle), and qualifying courses ([shouldGradeBadgeShine]) play
 * a brief 1-shot celebration (spring pop, diagonal shimmer sweep, and micro-sparkle burst).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ScallopedGradeBadge(
    gradeLabel: String,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    useTertiary: Boolean = false,
    targetGrade: String? = null,
    targetMet: Boolean = shouldGradeBadgeShine(grade = gradeLabel, targetGrade = targetGrade)
) {
    val isPlaceholder = gradeLabel == "--" || gradeLabel == "-" || gradeLabel == "—"
    val isFail = gradeLabel == "F"
    val isAPlus = gradeLabel == "A+"
    val isA = gradeLabel == "A"
    val isTopGrade = isAPlus || isA
    val cs = MaterialTheme.colorScheme
    val isDark = LocalUniDeckColors.current.isDark

    val containerColor = when {
        isPlaceholder -> cs.surfaceContainerHigh
        isFail -> cs.errorContainer
        useTertiary -> cs.tertiaryContainer
        isTopGrade -> cs.primaryContainer
        gradeLabel == "B" || gradeLabel == "C" -> cs.tertiaryContainer
        else -> cs.secondaryContainer
    }
    val contentColor = when {
        isPlaceholder -> cs.onSurfaceVariant
        isFail -> cs.onErrorContainer
        useTertiary -> cs.onTertiaryContainer
        isTopGrade -> cs.onPrimaryContainer
        gradeLabel == "B" || gradeLabel == "C" -> cs.onTertiaryContainer
        else -> cs.onSecondaryContainer
    }
    val scallopDepth by animateFloatAsState(
        targetValue = if (isA) 0.085f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "gradeBadgeScallop"
    )
    val burstInnerRatio by animateFloatAsState(
        targetValue = if (isAPlus) 0.74f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "gradeBadgeStarburst"
    )
    val badgeShape: Shape = when {
        isAPlus || burstInnerRatio < 0.99f -> StarburstBadgeShape(points = 10, innerRadiusRatio = burstInnerRatio)
        scallopDepth > 0.01f -> MorphingOrganicBadgeShape(lobes = 9, scallopDepth = scallopDepth)
        gradeLabel == "B" -> MaterialShapes.Clover4Leaf.toShape()
        gradeLabel == "C" -> MaterialShapes.Pentagon.toShape()
        gradeLabel == "D" -> MaterialShapes.Pill.toShape()
        gradeLabel == "E" -> MaterialShapes.Circle.toShape()
        else -> RoundedCornerShape(12.dp)
    }

    val isLightTheme = cs.background.luminance() > 0.5f
    val isInspectionMode = LocalInspectionMode.current
    val shimmerEnabled = !isPlaceholder && !isFail && shouldGradeBadgeShine(
        grade = gradeLabel,
        targetGrade = targetGrade
    )
    val celebrateActive = targetMet && shimmerEnabled

    val shineProgress = if (shimmerEnabled && !isLightTheme && !isInspectionMode) {
        val shineTransition = rememberInfiniteTransition(label = "gradeBadgeShine")
        shineTransition.animateFloat(
            initialValue = -0.8f,
            targetValue = 1.8f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "gradeBadgeShineProgress"
        ).value
    } else {
        -0.8f
    }

    val lightPulseFraction = if (shimmerEnabled && isLightTheme && !isInspectionMode) {
        val pulseTransition = rememberInfiniteTransition(label = "gradeBadgeLightPulse")
        pulseTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "gradeBadgeLightPulseFraction"
        ).value
    } else {
        0f
    }

    val popScale = remember { Animatable(1f) }
    val popRotation = remember { Animatable(0f) }
    val burstProgress = remember { Animatable(0f) }

    LaunchedEffect(celebrateActive, gradeLabel) {
        if (celebrateActive) {
            coroutineScope {
                launch {
                    popScale.snapTo(0.86f)
                    popScale.animateTo(
                        targetValue = 1.13f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                    popScale.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                }
                launch {
                    popRotation.snapTo(-8f)
                    popRotation.animateTo(
                        targetValue = 5f,
                        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                    )
                    popRotation.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                }
                launch {
                    burstProgress.snapTo(0f)
                    burstProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing)
                    )
                }
            }
        } else {
            popScale.snapTo(1f)
            popRotation.snapTo(0f)
            burstProgress.snapTo(0f)
        }
    }

    val sparkleColor = if (isAPlus || !useTertiary) cs.primary else cs.tertiary

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        if (burstProgress.value > 0f && burstProgress.value < 1f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = this.size.minDimension / 2f
                val p = burstProgress.value
                val particleAlpha = (1f - p).coerceIn(0f, 1f) * 0.85f
                val dotCount = 7
                for (i in 0 until dotCount) {
                    val angle = (i * (2.0 * PI / dotCount)) - (PI / 2.0)
                    val dist = r * (0.9f + 0.52f * p)
                    val px = center.x + dist * cos(angle).toFloat()
                    val py = center.y + dist * sin(angle).toFloat()
                    val dotRadius = (2.4.dp.toPx() * (1f - p * 0.55f)).coerceAtLeast(0.8f)
                    drawCircle(
                        color = sparkleColor.copy(alpha = particleAlpha),
                        radius = dotRadius,
                        center = Offset(px, py)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = popScale.value
                    scaleY = popScale.value
                    rotationZ = popRotation.value
                }
                .clip(badgeShape)
                .background(containerColor)
                .then(
                    if (shimmerEnabled && isLightTheme) {
                        Modifier.border(
                            width = 1.dp,
                            color = sparkleColor.copy(alpha = 0.18f + 0.24f * lightPulseFraction),
                            shape = badgeShape
                        )
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (shimmerEnabled) {
                if (isLightTheme) {
                    val washAlpha = 0.04f + 0.06f * lightPulseFraction
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(color = sparkleColor.copy(alpha = washAlpha))
                    }
                } else {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.04f),
                                    Color.White.copy(alpha = 0.20f),
                                    Color.White.copy(alpha = 0.04f),
                                    Color.Transparent
                                ),
                                start = Offset(x = shineProgress * this.size.width, y = 0f),
                                end = Offset(x = (shineProgress + 0.32f) * this.size.width, y = this.size.height)
                            )
                        )
                    }
                }
            }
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
    val density = androidx.compose.ui.platform.LocalDensity.current
    val tabBounds = remember(tabs.size) {
        androidx.compose.runtime.mutableStateListOf<Rect?>().apply {
            repeat(tabs.size) { add(null) }
        }
    }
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
                Box(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                ) {
                    val activeRect = tabBounds.getOrNull(selectedIndex)
                    if (activeRect != null) {
                        val pillWidthDp = with(density) { activeRect.width.toDp() }
                        Surface(
                            shape = CircleShape,
                            color = cs.primaryContainer,
                            modifier = Modifier
                                .height(48.dp)
                                .width(pillWidthDp)
                                .graphicsLayer {
                                    translationX = activeRect.left + pillDragOffsetX.value
                                }
                        ) {}
                    }

                    Row(
                        modifier = Modifier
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

                    val iconTint by animateColorAsState(
                        targetValue = if (selected) cs.primary else cs.onSurfaceVariant,
                        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                        label = "navIconTint"
                    )

                    Surface(
                        shape = CircleShape,
                        color = Color.Transparent,
                        modifier = Modifier
                            .height(48.dp)
                            .defaultMinSize(minWidth = 56.dp)
                            .onGloballyPositioned { coords ->
                                tabBounds[idx] = coords.boundsInParent()
                            }
                            .graphicsLayer {
                                val s = pressScaleState.value
                                scaleX = s
                                scaleY = s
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
                                                val currentActiveRect = tabBounds.getOrNull(selectedIndex)
                                                    ?: return@detectDragGesturesAfterLongPress
                                                val firstLeft = tabBounds.firstOrNull()?.left ?: currentActiveRect.left
                                                val lastRight = tabBounds.lastOrNull()?.right ?: currentActiveRect.right
                                                val minX = firstLeft - currentActiveRect.left
                                                val maxX = (lastRight - currentActiveRect.right).coerceAtLeast(minX)
                                                val nextOffset = (pillDragOffsetX.value + dragAmount.x).coerceIn(minX, maxX)
                                                scope.launch { pillDragOffsetX.snapTo(nextOffset) }
                                            },
                                            onDragEnd = {
                                                val currentActiveRect = tabBounds.getOrNull(selectedIndex)
                                                val currentCenterX = currentActiveRect?.let {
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
                                                    val targetRect = tabBounds.getOrNull(nearestIdx)
                                                    val startOffset = if (currentActiveRect != null && targetRect != null) {
                                                        (currentActiveRect.left + pillDragOffsetX.value) - targetRect.left
                                                    } else {
                                                        0f
                                                    }
                                                    onSelect(nearestIdx)
                                                    scope.launch {
                                                        pillDragOffsetX.snapTo(startOffset)
                                                        pillDragOffsetX.animateTo(
                                                            targetValue = 0f,
                                                            animationSpec = spring(
                                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                                stiffness = Spring.StiffnessMedium
                                                            )
                                                        )
                                                    }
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
            }
            trailingAction?.invoke()
        }
    }
}

private const val FAB_SCROLL_DEAD_ZONE_PX = 16
private const val FAB_TOP_OFFSET_THRESHOLD_PX = 8

/**
 * Single source-of-truth scroll visibility tracker for [DockedBoomFabButton] backed by
 * [LazyListState].
 *
 * - Scrolling down past [deadZonePx] hides the FAB (`false`).
 * - Scrolling up past [deadZonePx] reveals the FAB (`true`).
 * - Always forced visible (`true`) when [isMenuExpanded], at the top
 *   (`firstVisibleItemIndex == 0 && firstVisibleItemScrollOffset < topOffsetThresholdPx`),
 *   or when `!listState.canScrollForward` (bottom reached or short non-scrollable content).
 */
@Composable
fun rememberLazyListFabVisibility(
    listState: LazyListState,
    isMenuExpanded: Boolean = false,
    resetKey: Any? = Unit,
    deadZonePx: Int = FAB_SCROLL_DEAD_ZONE_PX,
    topOffsetThresholdPx: Int = FAB_TOP_OFFSET_THRESHOLD_PX
): Boolean {
    var isScrollVisible by remember(listState, resetKey) { mutableStateOf(true) }

    val isAtTop by remember(listState, topOffsetThresholdPx) {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 &&
                listState.firstVisibleItemScrollOffset < topOffsetThresholdPx
        }
    }
    val canScrollForward by remember(listState) {
        derivedStateOf { listState.canScrollForward }
    }

    LaunchedEffect(listState, resetKey, deadZonePx, topOffsetThresholdPx) {
        var anchorIndex = listState.firstVisibleItemIndex
        var anchorOffset = listState.firstVisibleItemScrollOffset
        val itemSizes = mutableMapOf<Int, Int>()

        snapshotFlow {
            Triple(
                listState.firstVisibleItemIndex,
                listState.firstVisibleItemScrollOffset,
                listState.canScrollForward
            )
        }.collect { (index, offset, canForward) ->
            listState.layoutInfo.visibleItemsInfo.forEach { info ->
                itemSizes[info.index] = info.size
            }

            val atTop = index == 0 && offset < topOffsetThresholdPx
            if (atTop || !canForward) {
                isScrollVisible = true
                anchorIndex = index
                anchorOffset = offset
                return@collect
            }

            val rawDelta = when {
                index == anchorIndex -> offset - anchorOffset
                index == anchorIndex + 1 -> {
                    val anchorSize = itemSizes[anchorIndex]
                    if (anchorSize != null && anchorSize >= anchorOffset) {
                        (anchorSize - anchorOffset) + offset
                    } else {
                        deadZonePx + 1
                    }
                }
                index == anchorIndex - 1 -> {
                    val newSize = itemSizes[index]
                    if (newSize != null && newSize >= offset) {
                        -((newSize - offset) + anchorOffset)
                    } else {
                        -(deadZonePx + 1)
                    }
                }
                index > anchorIndex -> deadZonePx + 1
                else -> -(deadZonePx + 1)
            }

            if (rawDelta > deadZonePx) {
                isScrollVisible = false
                anchorIndex = index
                anchorOffset = offset
            } else if (rawDelta < -deadZonePx) {
                isScrollVisible = true
                anchorIndex = index
                anchorOffset = offset
            }
        }
    }

    return isMenuExpanded || isAtTop || !canScrollForward || isScrollVisible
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
 * and Android Battery Saver mode is off - eliminating idle 60/120Hz GPU wakeups.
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

/**
 * Returns true only when [this] represents a finite, non-zero bounding rectangle
 * suitable for spotlight cutouts, unblurred replicas, and PathMeasure arrows.
 */
fun Rect?.isValidSpotlightBounds(): Boolean =
    this != null &&
        this != Rect.Zero &&
        width > 0f &&
        height > 0f &&
        width.isFinite() &&
        height.isFinite() &&
        left.isFinite() &&
        top.isFinite() &&
        right.isFinite() &&
        bottom.isFinite()

/**
 * Extracts a safe [PathMeasure] segment only when [length] and `stop > 0.5f` are valid,
 * preventing native/Skia crashes on zero-length or degenerate paths.
 */
fun PathMeasure.safeSegment(progress: Float, destination: Path) {
    val totalLength = length
    if (!totalLength.isFinite() || totalLength <= 1f) return
    val clampedProgress = progress.coerceIn(0f, 1f)
    val stopDistance = totalLength * clampedProgress
    if (stopDistance.isFinite() && stopDistance > 0.5f) {
        getSegment(0f, stopDistance, destination, true)
    }
}

/**
 * Tinted Material 3 Expressive scrim color for spotlight overlays: uses a translucent
 * scrim over OS backdrop blur on API 31+, and a tinted surface-scrim blend on older APIs
 * (never pitch-black `#000000`).
 */
fun spotlightScrimColor(
    colorScheme: ColorScheme,
    supportsOsBlur: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
): Color = if (supportsOsBlur) {
    colorScheme.scrim.copy(alpha = 0.42f)
} else {
    colorScheme.surfaceContainerLowest.copy(alpha = 0.84f)
}

/**
 * Clears IME focus and hides the software keyboard when a sheet or dialog leaves composition,
 * preventing lingering IME inset animations from oscillating underlying scroll containers.
 */
@Composable
fun ClearImeFocusOnDispose() {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
        }
    }
}
