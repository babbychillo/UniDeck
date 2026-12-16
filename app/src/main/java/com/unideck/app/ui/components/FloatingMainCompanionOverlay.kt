package com.unideck.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Isolated floating companion pet overlay for the main Attendance/Today screen.
 *
 * Uses `pointerInput` drag/tap gestures + `graphicsLayer` translations and finite `Animatable`
 * spring physics so dragging and dropping never trigger parent layout recompositions or block
 * `LazyColumn` vertical scrolling.
 */
@Composable
fun FloatingMainCompanionOverlay(
    speciesKey: String,
    enabled: Boolean,
    hapticsEnabled: Boolean,
    bottomBarInset: Dp,
    reactionMessages: List<String>,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val haptics = rememberUniDeckHaptics()
    val scope = rememberCoroutineScope()

    val petSizeDp = 64.dp
    val petSizePx = with(density) { petSizeDp.toPx() }
    val sideMarginPx = with(density) { 12.dp.toPx() }
    val topClearancePx = with(density) { 72.dp.toPx() }
    val bottomClearancePx = with(density) { maxOf(116.dp, bottomBarInset + 24.dp).toPx() }

    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var hasInitializedPosition by remember { mutableStateOf(false) }

    val petOffset = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val petScale = remember { Animatable(1f) }

    var reactionTick by remember { mutableIntStateOf(0) }
    var reactionIndex by remember { mutableIntStateOf(0) }
    var showReaction by remember { mutableStateOf(false) }

    fun clampOffset(raw: Offset, size: IntSize): Offset {
        if (size.width <= 0 || size.height <= 0) return Offset.Zero
        val minX = sideMarginPx
        val maxX = (size.width - petSizePx - sideMarginPx).coerceAtLeast(minX)
        val minY = topClearancePx
        val maxY = (size.height - petSizePx - bottomClearancePx).coerceAtLeast(minY)
        return Offset(
            x = raw.x.coerceIn(minX, maxX),
            y = raw.y.coerceIn(minY, maxY)
        )
    }

    LaunchedEffect(containerSize, bottomClearancePx, topClearancePx) {
        if (containerSize.width <= 0 || containerSize.height <= 0) return@LaunchedEffect
        val minX = sideMarginPx
        val minY = topClearancePx
        val maxY = (containerSize.height - petSizePx - bottomClearancePx).coerceAtLeast(minY)
        if (!hasInitializedPosition) {
            petOffset.snapTo(Offset(x = minX, y = maxY))
            hasInitializedPosition = true
        } else {
            val clamped = clampOffset(petOffset.value, containerSize)
            if (clamped != petOffset.value) {
                petOffset.snapTo(clamped)
            }
        }
    }

    LaunchedEffect(reactionTick) {
        if (reactionTick > 0) {
            showReaction = true
            delay(2000L)
            showReaction = false
        }
    }

    val activeReaction = remember(reactionMessages, reactionIndex) {
        if (reactionMessages.isEmpty()) {
            "You've got this!"
        } else {
            reactionMessages[reactionIndex % reactionMessages.size]
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it }
    ) {
        if (hasInitializedPosition) {
            val isDockedLeft = petOffset.value.x < (containerSize.width - petSizePx) * 0.5f

            // Brief finite reaction bubble anchored above the pet
            AnimatedVisibility(
                visible = enabled && showReaction,
                enter = fadeIn(tween(160)) + scaleIn(
                    initialScale = 0.85f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f)
                ),
                exit = fadeOut(tween(140)) + scaleOut(
                    targetScale = 0.9f,
                    animationSpec = tween(140)
                ),
                modifier = Modifier
                    .offset {
                        val bubbleX = if (isDockedLeft) {
                            petOffset.value.x.roundToInt().coerceAtLeast(sideMarginPx.roundToInt())
                        } else {
                            (petOffset.value.x + petSizePx - with(density) { 180.dp.toPx() })
                                .roundToInt()
                                .coerceAtLeast(sideMarginPx.roundToInt())
                        }
                        val bubbleY = (petOffset.value.y - with(density) { 42.dp.toPx() })
                            .roundToInt()
                            .coerceAtLeast(sideMarginPx.roundToInt())
                        IntOffset(x = bubbleX, y = bubbleY)
                    }
            ) {
                val cs = MaterialTheme.colorScheme
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cs.surfaceContainerHigh,
                    border = BorderStroke(1.dp, cs.outlineVariant),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .widthIn(max = 190.dp)
                        .testTag("main_companion_reaction_bubble")
                ) {
                    Text(
                        text = activeReaction,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(petSizeDp)
                    .graphicsLayer {
                        translationX = petOffset.value.x
                        translationY = petOffset.value.y
                        scaleX = petScale.value
                        scaleY = petScale.value
                    }
                    .then(
                        if (enabled) {
                            Modifier
                                .pointerInput(speciesKey, containerSize, bottomClearancePx) {
                                    detectDragGestures(
                                        onDragStart = {
                                            haptics.tick()
                                            showReaction = false
                                            scope.launch {
                                                petScale.animateTo(
                                                    targetValue = 1.12f,
                                                    animationSpec = spring(
                                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                                        stiffness = Spring.StiffnessMedium
                                                    )
                                                )
                                            }
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            scope.launch {
                                                petOffset.snapTo(
                                                    clampOffset(petOffset.value + dragAmount, containerSize)
                                                )
                                            }
                                        },
                                        onDragEnd = {
                                            scope.launch {
                                                val minX = sideMarginPx
                                                val maxX = (containerSize.width - petSizePx - sideMarginPx)
                                                    .coerceAtLeast(minX)
                                                val midX = (minX + maxX) * 0.5f
                                                val targetX = if (petOffset.value.x <= midX) minX else maxX
                                                val settled = clampOffset(
                                                    Offset(x = targetX, y = petOffset.value.y),
                                                    containerSize
                                                )
                                                launch {
                                                    petScale.animateTo(
                                                        targetValue = 1f,
                                                        animationSpec = spring(
                                                            dampingRatio = 0.62f,
                                                            stiffness = 380f
                                                        )
                                                    )
                                                }
                                                petOffset.animateTo(
                                                    targetValue = settled,
                                                    animationSpec = spring(
                                                        dampingRatio = 0.68f,
                                                        stiffness = 360f
                                                    )
                                                )
                                                reactionIndex++
                                                reactionTick++
                                            }
                                        },
                                        onDragCancel = {
                                            scope.launch {
                                                petScale.animateTo(1f, spring())
                                            }
                                        }
                                    )
                                }
                                .pointerInput(speciesKey) {
                                    detectTapGestures(
                                        onTap = {
                                            haptics.confirm()
                                            scope.launch {
                                                petScale.animateTo(
                                                    targetValue = 1.18f,
                                                    animationSpec = spring(
                                                        dampingRatio = 0.55f,
                                                        stiffness = 500f
                                                    )
                                                )
                                                petScale.animateTo(
                                                    targetValue = 1f,
                                                    animationSpec = spring(
                                                        dampingRatio = 0.65f,
                                                        stiffness = 380f
                                                    )
                                                )
                                            }
                                            reactionIndex++
                                            reactionTick++
                                        }
                                    )
                                }
                        } else {
                            Modifier
                        }
                    )
                    .testTag("main_floating_companion_pet")
            ) {
                AnimalCompanionView(
                    species = speciesKey,
                    interactive = false,
                    showBackdrop = true,
                    enableIdleMotion = false,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.size(petSizeDp)
                )
            }
        }
    }
}
