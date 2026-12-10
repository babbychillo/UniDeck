package com.unideck.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Registry of root-coordinate bounding rects for horizontal interactive controls
 * (pagers, sliders, horizontal chip strips) that should be excluded from
 * container-level predictive drag-back initiation.
 */
val LocalDragBackExclusions = staticCompositionLocalOf<SnapshotStateMap<Any, Rect>?> { null }

@Composable
fun rememberDragBackExclusions(): SnapshotStateMap<Any, Rect> = remember { mutableStateMapOf() }

/**
 * Registers this composable's root bounds in [LocalDragBackExclusions] while attached
 * and removes the entry automatically on dispose.
 */
@Composable
fun Modifier.excludeFromDragBack(key: Any): Modifier {
    val exclusions = LocalDragBackExclusions.current ?: return this
    DisposableEffect(exclusions, key) {
        onDispose {
            exclusions.remove(key)
        }
    }
    return this.onGloballyPositioned { coords ->
        if (coords.isAttached) {
            exclusions[key] = coords.boundsInRoot()
        } else {
            exclusions.remove(key)
        }
    }
}

/**
 * Conflict-free horizontal drag-back detector that drives [backScrubProgress] (`0f` = open,
 * `1f` = popped) using `awaitEachGesture`, [PointerEventPass.Main] arbitration, and
 * [VelocityTracker] for commit vs cancel-back physics.
 */
@Composable
fun Modifier.predictiveDragBack(
    enabled: Boolean,
    backScrubProgress: Animatable<Float, AnimationVector1D>,
    onScrubbingChange: ((Boolean) -> Unit)? = null,
    onCommitPop: () -> Unit
): Modifier {
    if (!enabled) return this

    val exclusions = LocalDragBackExclusions.current
    val scope = rememberCoroutineScope()
    var containerCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    return this
        .onGloballyPositioned { coords ->
            containerCoords = coords
        }
        .pointerInput(enabled, backScrubProgress, exclusions) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                if (currentEvent.changes.count { it.pressed } > 1) return@awaitEachGesture

                val containerWidthPx = size.width.toFloat()
                if (containerWidthPx <= 0f) return@awaitEachGesture

                // Avoid fighting right-edge system back triggers (e.g. HyperOS '<' edge swipe)
                if (down.position.x > containerWidthPx - 28.dp.toPx()) return@awaitEachGesture

                val coords = containerCoords
                val rootDownPos = if (coords != null && coords.isAttached) {
                    coords.localToRoot(down.position)
                } else {
                    down.position
                }
                if (exclusions != null && exclusions.values.any { it.contains(rootDownPos) }) {
                    return@awaitEachGesture
                }

                val touchSlop = viewConfiguration.touchSlop
                var totalDx = 0f
                var totalDy = 0f
                var locked = false
                var velocityTracker: VelocityTracker? = null
                var cumulativeRightDx = 0f

                try {
                    while (!locked) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        if (event.changes.count { it.pressed } > 1) return@awaitEachGesture

                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: return@awaitEachGesture
                        if (!change.pressed) return@awaitEachGesture
                        if (change.isConsumed) return@awaitEachGesture

                        val delta = change.positionChange()
                        totalDx += delta.x
                        totalDy += delta.y

                        // Vertical-first abort so vertical lists/scrolls always win diagonal flicks
                        if (abs(totalDy) > touchSlop && abs(totalDy) * 1.15f >= abs(totalDx)) {
                            return@awaitEachGesture
                        }

                        // Horizontal lock condition
                        if (totalDx > touchSlop && abs(totalDx) > abs(totalDy) * 1.75f) {
                            locked = true
                            onScrubbingChange?.invoke(true)
                            velocityTracker = VelocityTracker().apply {
                                addPointerInputChange(change)
                            }
                            cumulativeRightDx = totalDx.coerceAtLeast(0f)
                            change.consume()
                            val initialProgress = (cumulativeRightDx / containerWidthPx).coerceIn(0f, 1f)
                            scope.launch {
                                backScrubProgress.snapTo(initialProgress)
                            }
                        }
                    }

                    val tracker = velocityTracker ?: VelocityTracker()
                    val minFlingVelocityPx = 900.dp.toPx()

                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        if (event.changes.count { it.pressed } > 1) {
                            scope.launch {
                                try {
                                    backScrubProgress.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(dampingRatio = 0.96f, stiffness = 340f)
                                    )
                                } finally {
                                    onScrubbingChange?.invoke(false)
                                }
                            }
                            return@awaitEachGesture
                        }

                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            if (change != null) {
                                tracker.addPointerInputChange(change)
                            }
                            val vx = tracker.calculateVelocity().x
                            val currentProgress = (cumulativeRightDx / containerWidthPx).coerceIn(0f, 1f)
                            val shouldCommit = (currentProgress >= 0.32f && vx >= -250f) || vx >= minFlingVelocityPx
                            if (shouldCommit) {
                                scope.launch {
                                    try {
                                        backScrubProgress.animateTo(
                                            targetValue = 1f,
                                            animationSpec = spring(dampingRatio = 0.96f, stiffness = 340f)
                                        )
                                        onCommitPop()
                                    } finally {
                                        onScrubbingChange?.invoke(false)
                                    }
                                }
                            } else {
                                scope.launch {
                                    try {
                                        backScrubProgress.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(dampingRatio = 0.96f, stiffness = 340f)
                                        )
                                    } finally {
                                        onScrubbingChange?.invoke(false)
                                    }
                                }
                            }
                            return@awaitEachGesture
                        }

                        tracker.addPointerInputChange(change)
                        cumulativeRightDx = (cumulativeRightDx + change.positionChange().x).coerceAtLeast(0f)
                        change.consume()
                        val progress = (cumulativeRightDx / containerWidthPx).coerceIn(0f, 1f)
                        scope.launch {
                            backScrubProgress.snapTo(progress)
                        }
                    }
                } catch (e: CancellationException) {
                    if (locked) {
                        scope.launch {
                            try {
                                backScrubProgress.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(dampingRatio = 0.96f, stiffness = 340f)
                                )
                            } finally {
                                onScrubbingChange?.invoke(false)
                            }
                        }
                    }
                    throw e
                }
            }
        }
}
