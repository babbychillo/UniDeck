package com.unideck.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unideck.app.backup.ShareCodeRelayClient
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class ShareCodeVisualState {
    IDLE,
    LOADING,
    ERROR,
    SUCCESS
}

private val SuccessGreen = Color(0xFF2E7D32)
private val SuccessGreenContainer = Color(0xFF2E7D32).copy(alpha = 0.14f)

/**
 * Reusable 6-slot share code input grouped visually as `3 - 3`.
 * Backed by a single overlay [BasicTextField] so native keyboard input, backspace,
 * and full clipboard paste (e.g., `"k7m-49p"` or `"K7M 49P"`) work seamlessly.
 */
@Composable
fun ShareCodeInputRow(
    code: String,
    onCodeChange: (String) -> Unit,
    onInvalidCharRejected: () -> Unit,
    onSubmit: () -> Unit,
    visualState: ShareCodeVisualState,
    shakeTrigger: Int,
    pasteRippleTrigger: Int,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester = remember { FocusRequester() }
) {
    val cs = MaterialTheme.colorScheme
    var isFocused by remember { mutableStateOf(false) }

    // Horizontal spring shake on error or rejected character
    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            shakeOffset.snapTo(0f)
            shakeOffset.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 360
                    -14f at 45
                    14f at 95
                    -10f at 150
                    10f at 205
                    -5f at 260
                    4f at 310
                    0f at 360
                }
            )
        }
    }

    // Staggered loading wave across the 6 slots
    val infiniteTransition = rememberInfiniteTransition(label = "share_code_fx")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "loading_wave"
    )
    val cursorPulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.42f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 680, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cursor_pulse"
    )

    val activeSlotIndex = code.length.coerceAtMost(ShareCodeRelayClient.SHARE_CODE_LENGTH - 1)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationX = shakeOffset.value
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (visualState != ShareCodeVisualState.LOADING && visualState != ShareCodeVisualState.SUCCESS) {
                    focusRequester.requestFocus()
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (index in 0 until ShareCodeRelayClient.SHARE_CODE_LENGTH) {
                if (index == 3) {
                    Text(
                        text = "-",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        ),
                        color = cs.onSurfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }

                val ch = code.getOrNull(index)
                val isSlotActive = isFocused &&
                    visualState == ShareCodeVisualState.IDLE &&
                    index == activeSlotIndex &&
                    code.length < ShareCodeRelayClient.SHARE_CODE_LENGTH

                val waveValue = if (visualState == ShareCodeVisualState.LOADING) {
                    sin(wavePhase - index * 0.65f)
                } else {
                    0f
                }

                ShareCodeSlotBox(
                    char = ch,
                    index = index,
                    isActive = isSlotActive,
                    activeBorderAlpha = if (isSlotActive) cursorPulseAlpha else 1f,
                    visualState = visualState,
                    loadingWaveValue = waveValue,
                    pasteRippleTrigger = pasteRippleTrigger,
                    modifier = Modifier.weight(1f)
                )

                if (index != 2 && index != 5) {
                    Spacer(modifier = Modifier.width(6.dp))
                }
            }
        }

        // Hidden overlay BasicTextField for seamless native typing, backspace, and paste
        BasicTextField(
            value = code,
            onValueChange = { rawInput ->
                if (visualState == ShareCodeVisualState.LOADING || visualState == ShareCodeVisualState.SUCCESS) {
                    return@BasicTextField
                }
                val stripped = rawInput
                    .uppercase()
                    .replace("-", "")
                    .replace(" ", "")
                    .replace("\n", "")
                    .replace("\t", "")

                val filtered = buildString {
                    var rejected = false
                    for (c in stripped) {
                        if (c in ShareCodeRelayClient.SHARE_CODE_ALPHABET) {
                            if (length < ShareCodeRelayClient.SHARE_CODE_LENGTH) {
                                append(c)
                            }
                        } else {
                            rejected = true
                        }
                    }
                    if (rejected) {
                        onInvalidCharRejected()
                    }
                }
                if (filtered != code) {
                    onCodeChange(filtered)
                }
            },
            enabled = visualState != ShareCodeVisualState.LOADING && visualState != ShareCodeVisualState.SUCCESS,
            singleLine = true,
            cursorBrush = SolidColor(Color.Transparent),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Ascii,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    if (code.length == ShareCodeRelayClient.SHARE_CODE_LENGTH) {
                        onSubmit()
                    }
                }
            ),
            modifier = Modifier
                .matchParentSize()
                .alpha(0.01f)
                .focusRequester(focusRequester)
                .onFocusChanged { isFocused = it.isFocused }
                .testTag("share_code_hidden_input")
        )
    }
}

/**
 * Staggered animated 6-slot read-only code display grouped as `3 - 3` (for generated codes).
 */
@Composable
fun ShareCodeDisplayRow(
    code: String,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val normalized = ShareCodeRelayClient.normalizeShareCode(code) ?: code.uppercase().take(6)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (index in 0 until ShareCodeRelayClient.SHARE_CODE_LENGTH) {
            if (index == 3) {
                Text(
                    text = "-",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    ),
                    color = cs.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }

            val ch = normalized.getOrNull(index)
            ShareCodeSlotBox(
                char = ch,
                index = index,
                isActive = false,
                activeBorderAlpha = 1f,
                visualState = ShareCodeVisualState.IDLE,
                loadingWaveValue = 0f,
                pasteRippleTrigger = 1,
                modifier = Modifier.weight(1f)
            )

            if (index != 2 && index != 5) {
                Spacer(modifier = Modifier.width(6.dp))
            }
        }
    }
}

@Composable
private fun ShareCodeSlotBox(
    char: Char?,
    index: Int,
    isActive: Boolean,
    activeBorderAlpha: Float,
    visualState: ShareCodeVisualState,
    loadingWaveValue: Float,
    pasteRippleTrigger: Int,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val isFilled = char != null

    // Trigger pop/slide on character entry or staggered ripple on paste
    var slotPopped by remember { mutableStateOf(false) }
    var successPulse by remember { mutableStateOf(false) }

    LaunchedEffect(char, pasteRippleTrigger) {
        if (char != null) {
            slotPopped = false
            if (pasteRippleTrigger > 0) {
                delay(index * 35L)
            }
            slotPopped = true
        } else {
            slotPopped = false
        }
    }

    LaunchedEffect(visualState) {
        if (visualState == ShareCodeVisualState.SUCCESS) {
            successPulse = false
            delay(index * 42L)
            successPulse = true
        } else {
            successPulse = false
        }
    }

    val popScale by animateFloatAsState(
        targetValue = when {
            successPulse -> 1.06f
            slotPopped -> 1f
            isFilled -> 0.78f
            else -> 0.96f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "slot_scale_$index"
    )

    val popTranslateY by animateFloatAsState(
        targetValue = if (isFilled && slotPopped) 0f else if (isFilled) 8f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "slot_ty_$index"
    )

    val borderColor by animateColorAsState(
        targetValue = when (visualState) {
            ShareCodeVisualState.ERROR -> cs.error
            ShareCodeVisualState.SUCCESS -> SuccessGreen
            ShareCodeVisualState.LOADING -> cs.primary.copy(alpha = 0.75f)
            ShareCodeVisualState.IDLE -> when {
                isActive -> cs.primary.copy(alpha = activeBorderAlpha)
                isFilled -> cs.primary.copy(alpha = 0.72f)
                else -> cs.outlineVariant
            }
        },
        animationSpec = tween(durationMillis = 180),
        label = "slot_border_$index"
    )

    val containerColor by animateColorAsState(
        targetValue = when (visualState) {
            ShareCodeVisualState.ERROR -> cs.errorContainer.copy(alpha = 0.32f)
            ShareCodeVisualState.SUCCESS -> SuccessGreenContainer
            ShareCodeVisualState.LOADING -> cs.primaryContainer.copy(alpha = 0.35f)
            ShareCodeVisualState.IDLE -> when {
                isActive -> cs.primaryContainer.copy(alpha = 0.28f)
                isFilled -> cs.primaryContainer.copy(alpha = 0.20f)
                else -> cs.surfaceContainerHighest.copy(alpha = 0.65f)
            }
        },
        animationSpec = tween(durationMillis = 180),
        label = "slot_bg_$index"
    )

    val waveOffsetPx = if (visualState == ShareCodeVisualState.LOADING) loadingWaveValue * 5f else 0f
    val waveAlpha = if (visualState == ShareCodeVisualState.LOADING) {
        0.72f + (loadingWaveValue + 1f) * 0.14f
    } else {
        1f
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(
            width = if (isActive || visualState == ShareCodeVisualState.ERROR || visualState == ShareCodeVisualState.SUCCESS) 2.dp else 1.25.dp,
            color = borderColor
        ),
        modifier = modifier
            .height(54.dp)
            .graphicsLayer {
                scaleX = popScale
                scaleY = popScale
                translationY = popTranslateY + waveOffsetPx
                alpha = waveAlpha
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            AnimatedContent(
                targetState = Pair(visualState == ShareCodeVisualState.SUCCESS && successPulse, char),
                transitionSpec = {
                    (fadeIn(tween(120)) + scaleIn(initialScale = 0.75f, animationSpec = tween(140))) togetherWith
                        (fadeOut(tween(90)) + scaleOut(targetScale = 0.85f, animationSpec = tween(90)))
                },
                label = "slot_char_$index"
            ) { (showCheck, displayChar) ->
                if (showCheck) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = SuccessGreen,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Text(
                        text = displayChar?.toString().orEmpty(),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 22.sp
                        ),
                        color = when (visualState) {
                            ShareCodeVisualState.ERROR -> cs.error
                            ShareCodeVisualState.SUCCESS -> SuccessGreen
                            else -> cs.onSurface
                        },
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

/**
 * Material 3 Expressive modal dialog for importing a semester via a 6-character relay code.
 */
@Composable
fun ShareCodeImportDialog(
    onDismiss: () -> Unit,
    onPayloadFetched: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberUniDeckHaptics()
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }

    var code by remember { mutableStateOf("") }
    var visualState by remember { mutableStateOf(ShareCodeVisualState.IDLE) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var invalidCharHint by remember { mutableStateOf<String?>(null) }
    var shakeTrigger by remember { mutableIntStateOf(0) }
    var pasteRippleTrigger by remember { mutableIntStateOf(0) }

    val clipboardText = remember {
        clipboardManager.getText()?.text?.trim().orEmpty()
    }
    val clipboardNormalized = remember(clipboardText) {
        ShareCodeRelayClient.normalizeShareCode(clipboardText)
    }

    LaunchedEffect(Unit) {
        delay(120)
        runCatching { focusRequester.requestFocus() }
    }

    fun submitCode() {
        val normalized = ShareCodeRelayClient.normalizeShareCode(code)
        if (normalized == null) {
            visualState = ShareCodeVisualState.ERROR
            errorMessage = "Enter a valid 6-character code"
            shakeTrigger += 1
            haptics.reject()
            return
        }
        errorMessage = null
        invalidCharHint = null
        visualState = ShareCodeVisualState.LOADING
        scope.launch {
            val result = ShareCodeRelayClient.fetchSharePayload(normalized)
            result.onSuccess { jsonPayload ->
                visualState = ShareCodeVisualState.SUCCESS
                haptics.confirm()
                delay(360)
                onPayloadFetched(jsonPayload)
            }.onFailure { err ->
                visualState = ShareCodeVisualState.ERROR
                errorMessage = err.message ?: "Could not fetch share code"
                shakeTrigger += 1
                haptics.reject()
            }
        }
    }

    AlertDialog(
        onDismissRequest = {
            if (visualState != ShareCodeVisualState.LOADING) {
                onDismiss()
            }
        },
        icon = {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cs.primaryContainer,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Key,
                        contentDescription = null,
                        tint = cs.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        },
        title = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Import via Share Code",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Enter a 6-character semester code",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ShareCodeInputRow(
                    code = code,
                    onCodeChange = { updated ->
                        val grew = updated.length > code.length
                        val jumped = updated.length - code.length > 1
                        code = updated
                        if (visualState == ShareCodeVisualState.ERROR) {
                            visualState = ShareCodeVisualState.IDLE
                            errorMessage = null
                        }
                        if (grew) {
                            haptics.tick()
                            invalidCharHint = null
                            if (jumped) {
                                pasteRippleTrigger += 1
                            }
                        }
                    },
                    onInvalidCharRejected = {
                        invalidCharHint = "Codes use A-Z and 2-9 (no 0/O or 1/I/L)"
                        shakeTrigger += 1
                        haptics.reject()
                    },
                    onSubmit = ::submitCode,
                    visualState = visualState,
                    shakeTrigger = shakeTrigger,
                    pasteRippleTrigger = pasteRippleTrigger,
                    focusRequester = focusRequester
                )

                AnimatedVisibility(visible = errorMessage != null || invalidCharHint != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                color = if (errorMessage != null) {
                                    cs.errorContainer.copy(alpha = 0.45f)
                                } else {
                                    cs.surfaceContainerHighest
                                },
                                shape = RoundedCornerShape(10.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = if (errorMessage != null) cs.error else cs.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = errorMessage ?: invalidCharHint.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (errorMessage != null) cs.error else cs.onSurfaceVariant
                        )
                    }
                }

                if (clipboardText.isNotEmpty() && visualState != ShareCodeVisualState.LOADING && visualState != ShareCodeVisualState.SUCCESS) {
                    FilledTonalButton(
                        onClick = {
                            val candidate = clipboardNormalized
                            if (candidate != null) {
                                code = candidate
                                visualState = ShareCodeVisualState.IDLE
                                errorMessage = null
                                invalidCharHint = null
                                pasteRippleTrigger += 1
                                haptics.confirm()
                            } else {
                                val cleaned = clipboardText
                                    .uppercase()
                                    .replace("-", "")
                                    .replace(" ", "")
                                    .filter { it in ShareCodeRelayClient.SHARE_CODE_ALPHABET }
                                    .take(ShareCodeRelayClient.SHARE_CODE_LENGTH)
                                if (cleaned.isNotEmpty()) {
                                    code = cleaned
                                    pasteRippleTrigger += 1
                                    haptics.tick()
                                } else {
                                    invalidCharHint = "Codes use A-Z and 2-9 (no 0/O or 1/I/L)"
                                    shakeTrigger += 1
                                    haptics.reject()
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("share_code_paste_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (clipboardNormalized != null) {
                                "Paste ${ShareCodeRelayClient.formatShareCode(clipboardNormalized)}"
                            } else {
                                "Paste from Clipboard"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = ::submitCode,
                enabled = code.length == ShareCodeRelayClient.SHARE_CODE_LENGTH &&
                    visualState != ShareCodeVisualState.LOADING &&
                    visualState != ShareCodeVisualState.SUCCESS,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("share_code_import_confirm")
            ) {
                if (visualState == ShareCodeVisualState.LOADING) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = cs.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Fetching...")
                } else {
                    Text(
                        text = if (visualState == ShareCodeVisualState.SUCCESS) "Loaded!" else "Import",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = visualState != ShareCodeVisualState.LOADING
            ) {
                Text("Cancel")
            }
        }
    )
}
