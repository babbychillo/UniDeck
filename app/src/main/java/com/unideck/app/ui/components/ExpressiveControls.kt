package com.unideck.app.ui.components

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected as semanticsSelected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unideck.app.ui.theme.LocalUniDeckColors
import com.unideck.app.ui.theme.TABULAR_NUMS
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Parameterized organic scalloped badge shape for Material 3 Expressive small badges,
 * status indicators, and selected swatch previews.
 * Strictly intended for small badges/pills (never large cards or full-screen containers).
 * Interpolating [scallopDepth] between 0f (circle) and 0.095f (organic 9-lobe badge) via a spring
 * produces crisp event-driven shape morphing without any infinite animation loops.
 */
class MorphingOrganicBadgeShape(
    private val lobes: Int = 9,
    private val scallopDepth: Float = 0.09f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = min(cx, cy)
        val clampedDepth = scallopDepth.coerceIn(0f, 0.14f)
        val baseR = radius * (1f - clampedDepth)
        val ampR = radius * clampedDepth
        val steps = 96
        for (i in 0..steps) {
            val theta = (i.toFloat() / steps) * (2.0 * PI) - (PI / 2.0)
            val r = baseR + ampR * cos(lobes.toDouble() * theta).toFloat()
            val x = cx + r * cos(theta).toFloat()
            val y = cy + r * sin(theta).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

/**
 * Material 3 Expressive 10-point soft-burst / sunburst shape used exclusively to distinguish
 * `A+` honor badges from the 9-lobe scalloped `A` badge.
 */
class StarburstBadgeShape(
    private val points: Int = 10,
    private val innerRadiusRatio: Float = 0.74f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outerR = min(cx, cy)
        val innerR = outerR * innerRadiusRatio.coerceIn(0.55f, 1f)
        val vertexCount = points * 2
        val angleStep = (2.0 * PI) / vertexCount

        fun vertexX(i: Int): Float {
            val r = if (i % 2 == 0) outerR else innerR
            val theta = i * angleStep - (PI / 2.0)
            return cx + r * cos(theta).toFloat()
        }

        fun vertexY(i: Int): Float {
            val r = if (i % 2 == 0) outerR else innerR
            val theta = i * angleStep - (PI / 2.0)
            return cy + r * sin(theta).toFloat()
        }

        val startMidX = (vertexX(vertexCount - 1) + vertexX(0)) / 2f
        val startMidY = (vertexY(vertexCount - 1) + vertexY(0)) / 2f
        path.moveTo(startMidX, startMidY)

        for (i in 0 until vertexCount) {
            val next = (i + 1) % vertexCount
            val ctrlX = vertexX(i)
            val ctrlY = vertexY(i)
            val endX = (ctrlX + vertexX(next)) / 2f
            val endY = (ctrlY + vertexY(next)) / 2f
            path.quadraticTo(ctrlX, ctrlY, endX, endY)
        }
        path.close()
        return Outline.Generic(path)
    }
}

/**
 * Material 3 Expressive Pill Switch featuring an active checkmark or inactive close icon inside
 * the thumb and crisp high-contrast track/thumb colors across Light, Dark, and AMOLED modes.
 */
@Composable
fun ExpressiveSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val haptics = rememberUniDeckHaptics()
    val cs = MaterialTheme.colorScheme
    Switch(
        checked = checked,
        onCheckedChange = { next ->
            haptics.tick()
            onCheckedChange(next)
        },
        enabled = enabled,
        colors = uniDeckSwitchColors(),
        thumbContent = {
            if (checked) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = cs.primary,
                    modifier = Modifier.size(14.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    tint = cs.surface,
                    modifier = Modifier.size(14.dp)
                )
            }
        },
        modifier = modifier
    )
}

/**
 * Material 3 Expressive Connected Segmented Pill Group (inspired by Expressive segmented
 * selection pills). Unselected items share subtle connected inner corners (6.dp) and outer
 * pill corners (20.dp); the active item morphs via a snappy spring into a full pill (`20.dp`)
 * with solid primary fill and an optional leading checkmark or custom icon.
 */
@Composable
fun ExpressiveSegmentedPillGroup(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    testTags: List<String> = emptyList(),
    showCheckmarkOnSelected: Boolean = true,
    icons: List<ImageVector>? = null,
    iconAnimationTypes: List<IconAnimationType>? = null
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalUniDeckColors.current
    val haptics = rememberUniDeckHaptics()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            val isFirst = idx == 0
            val isLast = idx == items.lastIndex

            val startRadius by animateDpAsState(
                targetValue = when {
                    selected || isFirst -> 22.dp
                    else -> 8.dp
                },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "segStartRadius_$idx"
            )
            val endRadius by animateDpAsState(
                targetValue = when {
                    selected || isLast -> 22.dp
                    else -> 8.dp
                },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "segEndRadius_$idx"
            )
            val bgColor by animateColorAsState(
                targetValue = if (selected) cs.primary else cs.surfaceContainerHigh,
                animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing),
                label = "segBg_$idx"
            )
            val fgColor by animateColorAsState(
                targetValue = when {
                    selected -> cs.onPrimary
                    !ext.isDark -> cs.onSurface.copy(alpha = 0.84f)
                    else -> cs.onSurfaceVariant
                },
                animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing),
                label = "segFg_$idx"
            )

            val shape = RoundedCornerShape(
                topStart = startRadius.coerceAtLeast(0.dp),
                bottomStart = startRadius.coerceAtLeast(0.dp),
                topEnd = endRadius.coerceAtLeast(0.dp),
                bottomEnd = endRadius.coerceAtLeast(0.dp)
            )
            val tag = testTags.getOrNull(idx) ?: "expressive_segment_$idx"

            Surface(
                shape = shape,
                color = bgColor,
                border = if (!selected) {
                    BorderStroke(1.dp, cs.outlineVariant.copy(alpha = if (ext.isDark) 0.35f else 0.85f))
                } else {
                    null
                },
                modifier = Modifier
                    .weight(if (selected) 1.12f else 1f)
                    .fillMaxHeight()
                    .clip(shape)
                    .semantics {
                        semanticsSelected = selected
                        contentDescription = label
                    }
                    .clickable(role = Role.RadioButton) {
                        haptics.tick()
                        onSelect(idx)
                    }
                    .testTag(tag)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val itemIcon = icons?.getOrNull(idx)
                    if (itemIcon != null) {
                        val animType = iconAnimationTypes?.getOrNull(idx)
                        Icon(
                            imageVector = itemIcon,
                            contentDescription = null,
                            tint = fgColor,
                            modifier = Modifier
                                .size(16.dp)
                                .then(
                                    if (animType != null) {
                                        Modifier.expressiveIconTap(
                                            type = animType,
                                            tapTrigger = selected.takeIf { it }
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                    } else if (selected && showCheckmarkOnSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = fgColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                            fontSize = 12.5.sp
                        ),
                        color = fgColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Immutable
data class ExpressiveToolbarAction(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val isActive: Boolean = false,
    val enabled: Boolean = true,
    val activeContainerColor: Color? = null,
    val activeContentColor: Color? = null,
    val testTag: String,
    val onClick: () -> Unit
)

/**
 * Compact Material 3 Expressive Floating Action Toolbar Strip.
 * Wraps quick actions inside a single elevated pill capsule where active or emphasized actions
 * receive a crisp spring-morphed container highlight.
 */
@Composable
fun ExpressiveActionToolbar(
    actions: List<ExpressiveToolbarAction>,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalUniDeckColors.current
    val haptics = rememberUniDeckHaptics()

    Surface(
        shape = CircleShape,
        color = cs.surfaceContainerHigh,
        tonalElevation = 2.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 5.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            actions.forEach { action ->
                val targetBg = when {
                    !action.enabled -> Color.Transparent
                    action.isActive -> action.activeContainerColor ?: cs.primary
                    else -> Color.Transparent
                }
                val targetFg = when {
                    !action.enabled -> cs.onSurfaceVariant.copy(alpha = 0.42f)
                    action.isActive -> action.activeContentColor ?: cs.onPrimary
                    else -> cs.onSurfaceVariant
                }
                val bg by animateColorAsState(
                    targetValue = targetBg,
                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                    label = "toolbarBg_${action.key}"
                )
                val fg by animateColorAsState(
                    targetValue = targetFg,
                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                    label = "toolbarFg_${action.key}"
                )
                val radius by animateDpAsState(
                    targetValue = if (action.isActive) 18.dp else 12.dp,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "toolbarRadius_${action.key}"
                )
                val pillShape = RoundedCornerShape(radius.coerceAtLeast(0.dp))

                Surface(
                    shape = pillShape,
                    color = bg,
                    modifier = Modifier
                        .height(34.dp)
                        .clip(pillShape)
                        .clickable(enabled = action.enabled) {
                            haptics.tick()
                            action.onClick()
                        }
                        .testTag(action.testTag)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = action.icon,
                            contentDescription = action.label,
                            tint = fg,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = action.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (action.isActive) FontWeight.ExtraBold else FontWeight.Bold,
                                fontSize = 11.5.sp
                            ),
                            color = fg,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Immutable
data class ExpressiveFabMenuItem(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String,
    val onClick: () -> Unit
)

/**
 * Material 3 Expressive Expanding FAB Action Stack.
 * Collapsed: a vibrant squircle `+` button (`RoundedCornerShape(18.dp)`).
 * Expanded: morphs smoothly with a spring into a circular `×` button while revealing
 * stacked tonal pill actions directly above it. Strictly event-driven with zero idle frames.
 */
@Composable
fun ExpressiveFabMenu(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    items: List<ExpressiveFabMenuItem>,
    modifier: Modifier = Modifier,
    fabTestTag: String = "expressive_fab_menu_toggle"
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalUniDeckColors.current
    val haptics = rememberUniDeckHaptics()

    val iconRotation by animateFloatAsState(
        targetValue = if (expanded) 45f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "fabMenuRotation"
    )
    val fabCorner by animateDpAsState(
        targetValue = if (expanded) 28.dp else 18.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "fabMenuCorner"
    )
    val fabBg by animateColorAsState(
        targetValue = if (expanded) cs.primaryContainer else cs.primary,
        animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing),
        label = "fabMenuBg"
    )
    val fabFg by animateColorAsState(
        targetValue = if (expanded) cs.onPrimaryContainer else cs.onPrimary,
        animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing),
        label = "fabMenuFg"
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(tween(150)) +
                expandVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    expandFrom = Alignment.Bottom
                ) +
                scaleIn(
                    initialScale = 0.88f,
                    transformOrigin = TransformOrigin(1f, 1f),
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                ),
            exit = fadeOut(tween(120)) +
                shrinkVertically(
                    animationSpec = tween(140, easing = FastOutSlowInEasing),
                    shrinkTowards = Alignment.Bottom
                ) +
                scaleOut(
                    targetScale = 0.92f,
                    transformOrigin = TransformOrigin(1f, 1f),
                    animationSpec = tween(120)
                )
        ) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items.forEach { item ->
                    Surface(
                        shape = CircleShape,
                        color = cs.primaryContainer,
                        shadowElevation = 4.dp,
                        tonalElevation = 3.dp,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(CircleShape)
                            .clickable {
                                haptics.tick()
                                onExpandedChange(false)
                                item.onClick()
                            }
                            .testTag(item.testTag)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = cs.onPrimaryContainer,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = item.label,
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

        val fabShape = RoundedCornerShape(fabCorner.coerceAtLeast(0.dp))
        Surface(
            shape = fabShape,
            color = fabBg,
            shadowElevation = 6.dp,
            modifier = Modifier
                .size(56.dp)
                .clip(fabShape)
                .clickable(role = Role.Button) {
                    haptics.tick()
                    onExpandedChange(!expanded)
                }
                .testTag(fabTestTag)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = if (expanded) "Close quick actions" else "Quick actions",
                    tint = fabFg,
                    modifier = Modifier
                        .size(26.dp)
                        .graphicsLayer { rotationZ = iconRotation }
                )
            }
        }
    }
}

/**
 * Material 3 Expressive Vertical Navigation Rail for wide screens (tablets/foldables).
 * Features a spring-driven sliding active pill indicator that smoothly glides between
 * vertical navigation destinations.
 */
@Composable
fun ExpressiveNavigationRail(
    tabs: List<ExpressiveNavTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalUniDeckColors.current
    val haptics = rememberUniDeckHaptics()
    val itemHeight = 68.dp
    val itemSpacing = 8.dp
    val clampedIndex = selectedIndex.coerceIn(0, (tabs.size - 1).coerceAtLeast(0))

    val pillOffsetY by animateDpAsState(
        targetValue = (itemHeight + itemSpacing) * clampedIndex,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "railPillOffsetY"
    )

    Surface(
        color = cs.surfaceContainer,
        modifier = modifier
            .width(84.dp)
            .fillMaxHeight()
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 10.dp, vertical = 16.dp)
        ) {
            // Spring-gliding active pill indicator behind the selected destination icon
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = pillOffsetY + 4.dp)
                    .width(56.dp)
                    .height(34.dp)
                    .clip(CircleShape)
                    .background(cs.primaryContainer)
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(itemSpacing),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                tabs.forEachIndexed { idx, item ->
                    val selected = idx == clampedIndex
                    val interactionSource = remember { MutableInteractionSource() }
                    val pressed by interactionSource.collectIsPressedAsState()
                    val pressScale by animateFloatAsState(
                        targetValue = if (pressed) 0.94f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "railPress_$idx"
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                        animationSpec = tween(durationMillis = 160),
                        label = "railTint_$idx"
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(itemHeight)
                            .graphicsLayer {
                                scaleX = pressScale
                                scaleY = pressScale
                            }
                            .clip(RoundedCornerShape(16.dp))
                            .semantics {
                                semanticsSelected = selected
                                contentDescription = item.label
                            }
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Tab
                            ) {
                                haptics.tick()
                                onSelect(idx)
                            }
                            .testTag(item.testTag)
                    ) {
                        Box(
                            modifier = Modifier.height(34.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier
                                    .size(22.dp)
                                    .expressiveIconTap(
                                        type = item.iconAnimationType,
                                        interactionSource = interactionSource,
                                        tapTrigger = selected.takeIf { it }
                                    )
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                            ),
                            color = if (selected) cs.onSurface else cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Material 3 Expressive Time / Schedule Block Tile featuring bold tabular display numerals,
 * a clear AM/PM or unit badge, active/inactive tonal surface transitions, and an inline
 * ExpressiveSwitch.
 */
@Composable
fun ExpressiveTimeBlockTile(
    title: String,
    timeMain: String,
    meridiem: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    switchTestTag: String = "time_tile_switch"
) {
    val cs = MaterialTheme.colorScheme
    val containerColor by animateColorAsState(
        targetValue = if (checked) cs.primaryContainer else cs.surfaceContainerLow,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "timeTileBg"
    )
    val numeralColor by animateColorAsState(
        targetValue = if (checked) cs.onPrimaryContainer else cs.onSurfaceVariant,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "timeTileFg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) cs.primary.copy(alpha = 0.45f) else cs.outlineVariant.copy(alpha = 0.45f),
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "timeTileBorder"
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.7.sp
                ),
                color = if (checked) cs.primary else cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = timeMain,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 30.sp,
                        lineHeight = 32.sp,
                        letterSpacing = (-1.0).sp,
                        fontFeatureSettings = TABULAR_NUMS
                    ),
                    color = numeralColor,
                    maxLines = 1,
                    softWrap = false
                )
                if (meridiem.isNotEmpty()) {
                    Text(
                        text = meridiem,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.4.sp
                        ),
                        color = numeralColor.copy(alpha = 0.85f),
                        modifier = Modifier.padding(bottom = 3.dp),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = numeralColor.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            ExpressiveSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(switchTestTag)
            )
        }
    }
}

/**
 * Reusable Material 3 Expressive 24.dp Bento Metric Tile matching the Reminders & Time design language:
 * tinted container, uppercase micro-label, bold tabular primary numeral, optional unit/badge,
 * and optional crisp subtitle.
 */
@Composable
fun ExpressiveBentoMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    unitOrBadge: String = "",
    subtitle: String? = null,
    emphasized: Boolean = false,
    accentColor: Color? = null,
    onClick: (() -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    val containerColor = if (emphasized) cs.primaryContainer else cs.surfaceContainerLow
    val borderColor = if (emphasized) {
        cs.primary.copy(alpha = 0.42f)
    } else {
        cs.outlineVariant.copy(alpha = 0.45f)
    }
    val labelColor = if (emphasized) cs.primary else cs.onSurfaceVariant
    val valueColor = accentColor ?: if (emphasized) cs.onPrimaryContainer else cs.onSurface
    val subColor = if (emphasized) cs.onPrimaryContainer.copy(alpha = 0.80f) else cs.onSurfaceVariant
    val shape = RoundedCornerShape(24.dp)

    Surface(
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .clip(shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.7.sp
                ),
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 28.sp,
                        lineHeight = 32.sp,
                        letterSpacing = (-0.8).sp,
                        fontFeatureSettings = TABULAR_NUMS
                    ),
                    color = valueColor,
                    maxLines = 1,
                    softWrap = false
                )
                if (unitOrBadge.isNotEmpty()) {
                    Text(
                        text = unitOrBadge,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = valueColor.copy(alpha = 0.85f),
                        modifier = Modifier.padding(bottom = 3.dp),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFeatureSettings = TABULAR_NUMS
                    ),
                    color = subColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

enum class IconAnimationType {
    GEAR_SPIN,
    BELL_RING,
    VIBRATE_SHAKE,
    CLOCK_TICK,
    STAR_TWINKLE,
    BOLT_ZAP,
    CAP_TOSS,
    PALETTE_TILT,
    SUN_MOON_FLIP,
    SLIDERS_NUDGE,
    SHIELD_PULSE,
    CHECK_POP,
    NOTE_SCRIBBLE,
    PERSON_NOD,
    FOLDER_OPEN,
    BARS_RISE,
    BACK_NUDGE
}

/**
 * Expressive semantic spring tap/press animation for icons across navigation, Settings, and sub-screens.
 * Reacts immediately on press via [interactionSource] and triggers the semantic [type] physics
 * via `graphicsLayer` ONLY (zero layout recomposition, zero navigation/toggle delay, no idle loops)
 * on release or when [tapTrigger] changes.
 */
@Composable
fun Modifier.expressiveIconTap(
    type: IconAnimationType = IconAnimationType.CHECK_POP,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    enabled: Boolean = true,
    tapTrigger: Any? = null,
    tiltDegrees: Float = -12f,
    bounceScale: Float = 1.18f
): Modifier {
    if (!enabled) return this
    val isPressed by interactionSource.collectIsPressedAsState()
    val scaleXAnim = remember { Animatable(1f) }
    val scaleYAnim = remember { Animatable(1f) }
    val rotationZAnim = remember { Animatable(0f) }
    val rotationYAnim = remember { Animatable(0f) }
    val translationXDpAnim = remember { Animatable(0f) }
    val translationYDpAnim = remember { Animatable(0f) }

    var gearTargetDegrees by remember(type) { mutableFloatStateOf(0f) }
    var burstToken by remember { mutableIntStateOf(0) }
    var lastReleaseBurstMs by remember { mutableLongStateOf(0L) }
    var wasPressed by remember { mutableStateOf(false) }
    var hasInitializedTrigger by remember { mutableStateOf(false) }

    LaunchedEffect(isPressed) {
        if (isPressed) {
            wasPressed = true
            val pressScale = if (type == IconAnimationType.CHECK_POP) 0.85f else 0.90f
            coroutineScope {
                launch { scaleXAnim.animateTo(pressScale, spring(stiffness = Spring.StiffnessHigh)) }
                launch { scaleYAnim.animateTo(pressScale, spring(stiffness = Spring.StiffnessHigh)) }
            }
        } else if (wasPressed) {
            wasPressed = false
            lastReleaseBurstMs = SystemClock.uptimeMillis()
            burstToken++
        }
    }

    LaunchedEffect(tapTrigger) {
        if (!hasInitializedTrigger) {
            hasInitializedTrigger = true
            return@LaunchedEffect
        }
        if (tapTrigger != null) {
            val now = SystemClock.uptimeMillis()
            if (now - lastReleaseBurstMs > 120L) {
                burstToken++
            }
        }
    }

    LaunchedEffect(burstToken) {
        if (burstToken == 0) return@LaunchedEffect
        val settleSpring = spring<Float>(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        )
        val crispSpring = spring<Float>(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        )

        when (type) {
            IconAnimationType.GEAR_SPIN -> {
                gearTargetDegrees += 105f
                coroutineScope {
                    launch {
                        scaleXAnim.animateTo(1.08f, crispSpring)
                        scaleXAnim.animateTo(1f, settleSpring)
                    }
                    launch {
                        scaleYAnim.animateTo(1.08f, crispSpring)
                        scaleYAnim.animateTo(1f, settleSpring)
                    }
                    launch {
                        rotationZAnim.animateTo(gearTargetDegrees, settleSpring)
                    }
                }
            }

            IconAnimationType.BELL_RING -> {
                coroutineScope {
                    launch {
                        scaleXAnim.animateTo(1.08f, crispSpring)
                        scaleXAnim.animateTo(1f, settleSpring)
                    }
                    launch {
                        scaleYAnim.animateTo(1.08f, crispSpring)
                        scaleYAnim.animateTo(1f, settleSpring)
                    }
                    launch {
                        rotationZAnim.animateTo(18f, tween(55, easing = FastOutSlowInEasing))
                        rotationZAnim.animateTo(-14f, tween(65, easing = FastOutSlowInEasing))
                        rotationZAnim.animateTo(8f, tween(65, easing = FastOutSlowInEasing))
                        rotationZAnim.animateTo(0f, settleSpring)
                    }
                }
            }

            IconAnimationType.VIBRATE_SHAKE -> {
                coroutineScope {
                    launch {
                        scaleXAnim.animateTo(1.06f, crispSpring)
                        scaleXAnim.animateTo(1f, settleSpring)
                    }
                    launch {
                        scaleYAnim.animateTo(1.06f, crispSpring)
                        scaleYAnim.animateTo(1f, settleSpring)
                    }
                    launch {
                        translationXDpAnim.animateTo(-4f, tween(40))
                        translationXDpAnim.animateTo(4f, tween(45))
                        translationXDpAnim.animateTo(-3f, tween(45))
                        translationXDpAnim.animateTo(0f, settleSpring)
                    }
                }
            }

            IconAnimationType.CLOCK_TICK -> {
                coroutineScope {
                    launch {
                        scaleXAnim.animateTo(1.08f, crispSpring)
                        scaleXAnim.animateTo(1f, settleSpring)
                    }
                    launch {
                        scaleYAnim.animateTo(1.08f, crispSpring)
                        scaleYAnim.animateTo(1f, settleSpring)
                    }
                    launch {
                        rotationZAnim.animateTo(22f, tween(65, easing = FastOutSlowInEasing))
                        rotationZAnim.animateTo(0f, settleSpring)
                    }
                }
            }

            IconAnimationType.STAR_TWINKLE -> {
                coroutineScope {
                    launch {
                        scaleXAnim.animateTo(1.22f, crispSpring)
                        scaleXAnim.animateTo(1f, settleSpring)
                    }
                    launch {
                        scaleYAnim.animateTo(1.22f, crispSpring)
                        scaleYAnim.animateTo(1f, settleSpring)
                    }
                    launch {
                        rotationZAnim.animateTo(40f, tween(85, easing = FastOutSlowInEasing))
                        rotationZAnim.animateTo(0f, settleSpring)
                    }
                }
            }

            IconAnimationType.BOLT_ZAP -> {
                coroutineScope {
                    launch {
                        scaleXAnim.animateTo(1.16f, crispSpring)
                        scaleXAnim.animateTo(1f, settleSpring)
                    }
                    launch {
                        scaleYAnim.animateTo(1.16f, crispSpring)
                        scaleYAnim.animateTo(1f, settleSpring)
                    }
                    launch {
                        translationXDpAnim.animateTo(2f, tween(55, easing = FastOutSlowInEasing))
                        translationXDpAnim.animateTo(0f, settleSpring)
                    }
                    launch {
                        translationYDpAnim.animateTo(-3f, tween(55, easing = FastOutSlowInEasing))
                        translationYDpAnim.animateTo(0f, settleSpring)
                    }
                }
            }

            IconAnimationType.CAP_TOSS -> {
                coroutineScope {
                    launch {
                        scaleXAnim.animateTo(1.10f, crispSpring)
                        scaleXAnim.animateTo(1f, settleSpring)
                    }
                    launch {
                        scaleYAnim.animateTo(1.10f, crispSpring)
                        scaleYAnim.animateTo(1f, settleSpring)
                    }
                    launch {
                        translationYDpAnim.animateTo(-5f, tween(80, easing = FastOutSlowInEasing))
                        translationYDpAnim.animateTo(0f, settleSpring)
                    }
                    launch {
                        rotationZAnim.animateTo(-12f, tween(80, easing = FastOutSlowInEasing))
                        rotationZAnim.animateTo(0f, settleSpring)
                    }
                }
            }

            IconAnimationType.PALETTE_TILT -> {
                coroutineScope {
                    launch {
                        scaleXAnim.animateTo(1.12f, crispSpring)
                        scaleXAnim.animateTo(1f, settleSpring)
                    }
                    launch {
                        scaleYAnim.animateTo(1.12f, crispSpring)
                        scaleYAnim.animateTo(1f, settleSpring)
                    }
                    launch {
                        rotationZAnim.animateTo(-18f, tween(80, easing = FastOutSlowInEasing))
                        rotationZAnim.animateTo(0f, settleSpring)
                    }
                }
            }

            IconAnimationType.SUN_MOON_FLIP -> {
                if (rotationYAnim.value > 180f) {
                    rotationYAnim.snapTo(0f)
                }
                coroutineScope {
                    launch {
                        scaleXAnim.animateTo(1.10f, crispSpring)
                        scaleXAnim.animateTo(1f, settleSpring)
                    }
                    launch {
                        scaleYAnim.animateTo(1.10f, crispSpring)
                        scaleYAnim.animateTo(1f, settleSpring)
                    }
                    launch {
                        rotationYAnim.animateTo(180f, tween(110, easing = FastOutSlowInEasing))
                        rotationYAnim.animateTo(360f, settleSpring)
                        rotationYAnim.snapTo(0f)
                    }
                }
            }

            IconAnimationType.SLIDERS_NUDGE -> {
                coroutineScope {
                    launch {
                        scaleXAnim.animateTo(1.06f, crispSpring)
                        scaleXAnim.animateTo(1f, settleSpring)
                    }
                    launch {
                        scaleYAnim.animateTo(1.06f, crispSpring)
                        scaleYAnim.animateTo(1f, settleSpring)
                    }
                    launch {
                        translationXDpAnim.animateTo(3f, tween(70, easing = FastOutSlowInEasing))
                        translationXDpAnim.animateTo(0f, settleSpring)
                    }
                }
            }

            IconAnimationType.SHIELD_PULSE -> {
                coroutineScope {
                    launch {
                        scaleXAnim.animateTo(1.15f, crispSpring)
                        scaleXAnim.animateTo(1f, settleSpring)
                    }
                    launch {
                        scaleYAnim.animateTo(1.15f, crispSpring)
                        scaleYAnim.animateTo(1f, settleSpring)
                    }
                    launch {
                        rotationYAnim.animateTo(14f, tween(80, easing = FastOutSlowInEasing))
                        rotationYAnim.animateTo(0f, settleSpring)
                    }
                }
            }

            IconAnimationType.CHECK_POP -> {
                coroutineScope {
                    launch {
                        if (scaleXAnim.value > 0.90f) {
                            scaleXAnim.animateTo(0.85f, tween(45))
                        }
                        scaleXAnim.animateTo(bounceScale, crispSpring)
                        scaleXAnim.animateTo(1f, settleSpring)
                    }
                    launch {
                        if (scaleYAnim.value > 0.90f) {
                            scaleYAnim.animateTo(0.85f, tween(45))
                        }
                        scaleYAnim.animateTo(bounceScale, crispSpring)
                        scaleYAnim.animateTo(1f, settleSpring)
                    }
                    if (tiltDegrees != -12f) {
                        launch {
                            rotationZAnim.animateTo(tiltDegrees, crispSpring)
                            rotationZAnim.animateTo(0f, settleSpring)
                        }
                    }
                }
            }

            IconAnimationType.NOTE_SCRIBBLE -> {
                coroutineScope {
                    launch {
                        scaleXAnim.animateTo(1.06f, crispSpring)
                        scaleXAnim.animateTo(1f, settleSpring)
                    }
                    launch {
                        scaleYAnim.animateTo(1.06f, crispSpring)
                        scaleYAnim.animateTo(1f, settleSpring)
                    }
                    launch {
                        translationXDpAnim.animateTo(2f, tween(70))
                        translationXDpAnim.animateTo(0f, settleSpring)
                    }
                    launch {
                        rotationZAnim.animateTo(-14f, tween(55, easing = FastOutSlowInEasing))
                        rotationZAnim.animateTo(8f, tween(65, easing = FastOutSlowInEasing))
                        rotationZAnim.animateTo(0f, settleSpring)
                    }
                }
            }

            IconAnimationType.PERSON_NOD -> {
                coroutineScope {
                    launch {
                        scaleXAnim.animateTo(1.05f, crispSpring)
                        scaleXAnim.animateTo(1f, settleSpring)
                    }
                    launch {
                        scaleYAnim.animateTo(1.05f, crispSpring)
                        scaleYAnim.animateTo(1f, settleSpring)
                    }
                    launch {
                        translationYDpAnim.animateTo(3f, tween(65, easing = FastOutSlowInEasing))
                        translationYDpAnim.animateTo(-1f, tween(65, easing = FastOutSlowInEasing))
                        translationYDpAnim.animateTo(0f, settleSpring)
                    }
                }
            }

            IconAnimationType.FOLDER_OPEN -> {
                coroutineScope {
                    launch {
                        scaleXAnim.animateTo(1.04f, crispSpring)
                        scaleXAnim.animateTo(1f, settleSpring)
                    }
                    launch {
                        scaleYAnim.animateTo(1.12f, crispSpring)
                        scaleYAnim.animateTo(1f, settleSpring)
                    }
                    launch {
                        translationYDpAnim.animateTo(-2f, tween(75, easing = FastOutSlowInEasing))
                        translationYDpAnim.animateTo(0f, settleSpring)
                    }
                }
            }

            IconAnimationType.BARS_RISE -> {
                coroutineScope {
                    launch {
                        scaleXAnim.animateTo(1f, settleSpring)
                    }
                    launch {
                        scaleYAnim.animateTo(1.2f, crispSpring)
                        scaleYAnim.animateTo(1f, settleSpring)
                    }
                }
            }

            IconAnimationType.BACK_NUDGE -> {
                coroutineScope {
                    launch {
                        scaleXAnim.animateTo(1f, settleSpring)
                    }
                    launch {
                        scaleYAnim.animateTo(1f, settleSpring)
                    }
                    launch {
                        translationXDpAnim.animateTo(-4f, tween(65, easing = FastOutSlowInEasing))
                        translationXDpAnim.animateTo(0f, settleSpring)
                    }
                }
            }
        }
    }

    return this.graphicsLayer {
        scaleX = scaleXAnim.value
        scaleY = scaleYAnim.value
        rotationZ = rotationZAnim.value
        rotationY = rotationYAnim.value
        translationX = translationXDpAnim.value.dp.toPx()
        translationY = translationYDpAnim.value.dp.toPx()
        if (rotationYAnim.value != 0f) {
            cameraDistance = 12f * density
        }
        when (type) {
            IconAnimationType.BELL_RING -> transformOrigin = TransformOrigin(0.5f, 0.15f)
            IconAnimationType.BARS_RISE -> transformOrigin = TransformOrigin(0.5f, 1f)
            else -> Unit
        }
    }
}


