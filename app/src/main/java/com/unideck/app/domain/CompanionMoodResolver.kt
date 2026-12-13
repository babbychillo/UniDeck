package com.unideck.app.domain

import android.content.Context
import android.provider.Settings

enum class CompanionMood(val label: String) {
    HAPPY("Steady"),
    CELEBRATING("On a streak!"),
    WORRIED("Watch target"),
    SLEEPY("Free day")
}

object CompanionMoodResolver {

    /**
     * Resolves companion mood from live attendance state:
     * - Free day -> SLEEPY
     * - Any course within 3% of its minimum target (or below) -> WORRIED
     * - Streak >= 3 -> CELEBRATING
     * - Otherwise -> HAPPY
     */
    fun resolve(
        currentStreak: Int,
        minMarginToTarget: Double?,
        isFreeDay: Boolean
    ): CompanionMood = when {
        isFreeDay -> CompanionMood.SLEEPY
        minMarginToTarget != null && minMarginToTarget <= 3.0 -> CompanionMood.WORRIED
        currentStreak >= 3 -> CompanionMood.CELEBRATING
        else -> CompanionMood.HAPPY
    }

    /**
     * Respects Android's system "Remove animations" accessibility setting.
     */
    fun shouldReduceMotion(context: Context): Boolean = runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) == 0f
    }.getOrDefault(false)
}
