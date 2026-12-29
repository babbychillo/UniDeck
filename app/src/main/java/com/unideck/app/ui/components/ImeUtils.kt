package com.unideck.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged

/** Default extra clearance below a focused input field so it clears the keyboard toolbar cleanly. */
val ImeFieldBottomClearance: Dp = 32.dp

/**
 * Returns whether the software keyboard (IME) is currently visible.
 * Uses [derivedStateOf] so callers only recompose when visibility flips between hidden and shown.
 */
@Composable
fun rememberIsImeVisible(): Boolean {
    val density = LocalDensity.current
    val imeInsets = WindowInsets.ime
    val isVisible by remember(density, imeInsets) {
        derivedStateOf { imeInsets.getBottom(density) > 0 }
    }
    return isVisible
}

/**
 * Outer container for modal bottom sheets and custom dialogs that contain text/number inputs.
 * Applies navigation-bar and IME insets OUTSIDE any nested scrollable container so scrolling
 * never jitters or resets during keyboard animations.
 */
@Composable
fun SheetImeContainer(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
        content = content
    )
}

/**
 * Automatically scrolls the nearest scrollable ancestor so that the focused field AND
 * [extraBottom] clearance below it remain fully visible above the software keyboard.
 *
 * Uses [onFocusEvent] (`hasFocus`) so it works reliably on `OutlinedTextField`, `TextField`,
 * `BasicTextField`, and composite fields like `ProfessorAutocompleteField`.
 * Re-triggers once after IME inset changes settle (via `collectLatest`) so both initial
 * keyboard open and keyboard `Next` focus jumps land cleanly without jitter.
 */
fun Modifier.bringIntoViewOnFocusWithMargin(
    extraBottom: Dp = ImeFieldBottomClearance
): Modifier = composed {
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val density = LocalDensity.current
    val extraBottomPx = with(density) { extraBottom.toPx() }
    val imeInsets = WindowInsets.ime

    var hasFocus by remember { mutableStateOf(false) }
    var fieldSize by remember { mutableStateOf(IntSize.Zero) }
    val currentFieldSize by rememberUpdatedState(fieldSize)

    suspend fun requestBringIntoView() {
        val size = currentFieldSize
        val targetRect = if (size.width > 0 && size.height > 0) {
            Rect(
                left = 0f,
                top = 0f,
                right = size.width.toFloat(),
                bottom = size.height.toFloat() + extraBottomPx
            )
        } else {
            null
        }
        bringIntoViewRequester.bringIntoView(targetRect)
    }

    LaunchedEffect(hasFocus, imeInsets, density) {
        if (!hasFocus) return@LaunchedEffect
        // Immediate pass for focus jumps when the keyboard is already open (e.g., Next key)
        delay(48L)
        requestBringIntoView()

        // Follow-up pass once the IME inset animation settles (initial open or toolbar resize)
        snapshotFlow { imeInsets.getBottom(density) }
            .distinctUntilChanged()
            .collectLatest { imePx ->
                if (imePx > 0) {
                    delay(140L)
                    requestBringIntoView()
                }
            }
    }

    this
        .onSizeChanged { fieldSize = it }
        .bringIntoViewRequester(bringIntoViewRequester)
        .onFocusEvent { state ->
            hasFocus = state.hasFocus
        }
}

/**
 * Convenience modifier applying navigation bar padding followed by IME padding for non-scrolling
 * containers wrapping scrollable content.
 */
fun Modifier.outerImeInsets(): Modifier = this
    .navigationBarsPadding()
    .imePadding()
