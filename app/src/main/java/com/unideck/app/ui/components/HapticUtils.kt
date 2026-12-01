package com.unideck.app.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import com.unideck.app.data.local.AttendanceStatus

val LocalHapticsEnabled = staticCompositionLocalOf { true }

enum class UniDeckHapticEffect {
    CONFIRM,
    REJECT,
    TICK,
    CLICK,
    HEAVY
}

/**
 * Maps semantic haptic effects to reliable, permission-free [HapticFeedbackConstants]
 * that respect Android's system touch-feedback setting across physical devices.
 */
fun resolveHapticConstant(
    effect: UniDeckHapticEffect,
    sdkInt: Int = Build.VERSION.SDK_INT
): Int = when (effect) {
    UniDeckHapticEffect.CONFIRM -> {
        if (sdkInt >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        }
    }

    UniDeckHapticEffect.REJECT -> {
        if (sdkInt >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.REJECT
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
    }

    UniDeckHapticEffect.HEAVY -> HapticFeedbackConstants.LONG_PRESS

    UniDeckHapticEffect.TICK,
    UniDeckHapticEffect.CLICK -> {
        if (sdkInt >= Build.VERSION_CODES.O_MR1) {
            HapticFeedbackConstants.KEYBOARD_TAP
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        }
    }
}

@Immutable
class UniDeckHaptics(
    private val view: View,
    private val enabled: Boolean = true
) {

    fun perform(effect: UniDeckHapticEffect) {
        if (!enabled) return
        val constant = resolveHapticConstant(effect)
        // FLAG_IGNORE_VIEW_SETTING bypasses Compose view-level flag while still
        // respecting Android's system-wide touch feedback setting.
        val performed = view.performHapticFeedback(
            constant,
            HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING
        )
        if (!performed && constant != HapticFeedbackConstants.VIRTUAL_KEY) {
            view.performHapticFeedback(
                HapticFeedbackConstants.VIRTUAL_KEY,
                HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING
            )
        }
    }

    fun confirm() = perform(UniDeckHapticEffect.CONFIRM)

    fun reject() = perform(UniDeckHapticEffect.REJECT)

    fun heavy() = perform(UniDeckHapticEffect.HEAVY)

    fun tick() = perform(UniDeckHapticEffect.TICK)

    fun click() = perform(UniDeckHapticEffect.TICK)

    fun contextClick() = perform(UniDeckHapticEffect.TICK)

    fun forAttendanceStatus(status: String) {
        when (AttendanceStatus.normalize(status)) {
            AttendanceStatus.ABSENT -> reject()
            AttendanceStatus.PRESENT,
            AttendanceStatus.CANCELLED -> confirm()
            else -> tick()
        }
    }
}

@Composable
fun rememberUniDeckHaptics(): UniDeckHaptics {
    val view = LocalView.current
    val enabled = LocalHapticsEnabled.current
    return remember(view, enabled) { UniDeckHaptics(view, enabled) }
}

