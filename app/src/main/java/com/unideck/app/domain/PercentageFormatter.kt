package com.unideck.app.domain

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Shared percentage rounding and formatting utility for both app UI and Glance widgets.
 *
 * Explicit rules:
 * - Ring and headline integers use HALF_UP rounding of the exact ratio (present / total).
 * - Decimal displays use 2 decimal places for overall attendance and 1 decimal place for individual courses.
 */
object PercentageFormatter {
    const val OVERALL_DECIMALS = 2
    const val COURSE_DECIMALS = 1

    private val ONE_HUNDRED = BigDecimal.valueOf(100)

    /** Exact ratio `(present / total) * 100` rounded to [scale] decimals using HALF_UP. */
    fun exactPercent(present: Int, total: Int, scale: Int): BigDecimal {
        if (total <= 0) return BigDecimal.ZERO.setScale(scale, RoundingMode.HALF_UP)
        return BigDecimal.valueOf(present.toLong())
            .multiply(ONE_HUNDRED)
            .divide(BigDecimal.valueOf(total.toLong()), scale, RoundingMode.HALF_UP)
    }

    /** Integer percentage using HALF_UP rounding of the exact ratio `present / total`. */
    fun roundToInt(present: Int, total: Int): Int {
        if (total <= 0) return 0
        return exactPercent(present, total, scale = 0).toInt()
    }

    /** Integer percentage using HALF_UP rounding of an already-computed percentage value. */
    fun roundToInt(percentage: Double): Int {
        if (!percentage.isFinite()) return 0
        return BigDecimal.valueOf(percentage)
            .setScale(0, RoundingMode.HALF_UP)
            .toInt()
    }

    /** Integer percentage using HALF_UP rounding of a Float percentage value. */
    fun roundToInt(percentage: Float): Int {
        if (!percentage.isFinite()) return 0
        return BigDecimal(percentage.toString())
            .setScale(0, RoundingMode.HALF_UP)
            .toInt()
    }

    /** Integer percentage using HALF_UP rounding of a `0f..1f` fraction, clamped to `0..100`. */
    fun roundFractionToInt(fraction: Float): Int {
        if (!fraction.isFinite()) return 0
        return BigDecimal(fraction.toString())
            .multiply(ONE_HUNDRED)
            .setScale(0, RoundingMode.HALF_UP)
            .toInt()
            .coerceIn(0, 100)
    }

    /** Formats an exact-ratio integer percentage with `%` suffix (e.g., `"89%"`). */
    fun formatInt(present: Int, total: Int): String = "${roundToInt(present, total)}%"

    /** Formats an integer percentage with `%` suffix using HALF_UP (e.g., `"89%"`). */
    fun formatInt(percentage: Double): String = "${roundToInt(percentage)}%"

    /** Formats a Float integer percentage with `%` suffix using HALF_UP (e.g., `"89%"`). */
    fun formatInt(percentage: Float): String = "${roundToInt(percentage)}%"

    /** Formats overall attendance from exact ratio with 2 decimal places (e.g., `"89.00%"`). */
    fun formatOverall(present: Int, total: Int, decimals: Int = OVERALL_DECIMALS): String =
        formatDecimal(present, total, decimals)

    /** Formats overall attendance with 2 decimal places using HALF_UP (e.g., `"89.00%"`). */
    fun formatOverall(percentage: Double, decimals: Int = OVERALL_DECIMALS): String =
        formatDecimal(percentage, decimals)

    /** Formats individual course percentage from exact ratio with 1 decimal place (e.g., `"94.7%"`). */
    fun formatCourse(present: Int, total: Int, decimals: Int = COURSE_DECIMALS): String =
        formatDecimal(present, total, decimals)

    /** Formats individual course percentage with 1 decimal place using HALF_UP (e.g., `"94.7%"`). */
    fun formatCourse(percentage: Double, decimals: Int = COURSE_DECIMALS): String =
        formatDecimal(percentage, decimals)

    /** Formats individual course Float percentage with 1 decimal place using HALF_UP (e.g., `"94.7%"`). */
    fun formatCourse(percentage: Float, decimals: Int = COURSE_DECIMALS): String =
        formatDecimal(percentage.toDouble(), decimals)

    /** Formats a numeric percentage (without `%`) to [decimals] places using HALF_UP. */
    fun formatDecimalValue(percentage: Double, decimals: Int): String {
        if (!percentage.isFinite()) {
            return BigDecimal.ZERO.setScale(decimals, RoundingMode.HALF_UP).toPlainString()
        }
        return BigDecimal.valueOf(percentage)
            .setScale(decimals, RoundingMode.HALF_UP)
            .toPlainString()
    }

    /** Formats a percentage with `%` suffix to [decimals] places using HALF_UP. */
    fun formatDecimal(percentage: Double, decimals: Int): String =
        "${formatDecimalValue(percentage, decimals)}%"

    /** Formats an exact-ratio percentage with `%` suffix to [decimals] places using HALF_UP. */
    fun formatDecimal(present: Int, total: Int, decimals: Int): String =
        "${exactPercent(present, total, decimals).toPlainString()}%"

    /** Splits a HALF_UP rounded course percentage into whole digits and fractional suffix (e.g., `"89"` to `".0%"`). */
    fun splitCourseParts(present: Int, total: Int, decimals: Int = COURSE_DECIMALS): Pair<String, String> {
        val formatted = exactPercent(present, total, decimals).toPlainString()
        val dotIndex = formatted.indexOf('.')
        return if (dotIndex == -1) {
            formatted to "%"
        } else {
            formatted.substring(0, dotIndex) to "${formatted.substring(dotIndex)}%"
        }
    }

    /** Splits a HALF_UP rounded course percentage into whole digits and fractional suffix. */
    fun splitCourseParts(percentage: Double, decimals: Int = COURSE_DECIMALS): Pair<String, String> {
        val formatted = formatDecimalValue(percentage, decimals)
        val dotIndex = formatted.indexOf('.')
        return if (dotIndex == -1) {
            formatted to "%"
        } else {
            formatted.substring(0, dotIndex) to "${formatted.substring(dotIndex)}%"
        }
    }

    /** Normalized progress fraction in `0f..1f` for rings and progress bars. */
    fun progressFraction(percentage: Double): Float {
        if (!percentage.isFinite()) return 0f
        return (percentage / 100.0).toFloat().coerceIn(0f, 1f)
    }

    /** Normalized progress fraction in `0f..1f` from exact ratio. */
    fun progressFraction(present: Int, total: Int): Float {
        if (total <= 0) return 0f
        return (present.toDouble() / total.toDouble()).toFloat().coerceIn(0f, 1f)
    }
}
