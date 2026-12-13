package com.unideck.app.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

/**
 * Single source of truth for attendance percentage rounding & formatting across the app and widgets.
 *
 * Explicit rules:
 * - Ring and headline integers use HALF_UP rounding of the exact ratio (present * 100 / total).
 * - Overall attendance text uses 2 decimal places (e.g. "89.00%").
 * - Per-course attendance text uses 1 decimal place (e.g. "94.7%").
 */
object AttendancePercentFormatter {

    fun roundHalfUpInt(present: Int, total: Int): Int {
        if (total <= 0 || present <= 0) return 0
        if (present >= total) return 100
        return BigDecimal.valueOf(present.toLong())
            .multiply(BigDecimal.valueOf(100L))
            .divide(BigDecimal.valueOf(total.toLong()), 0, RoundingMode.HALF_UP)
            .toInt()
            .coerceIn(0, 100)
    }

    fun roundHalfUpInt(percentage: Double): Int {
        if (!percentage.isFinite() || percentage <= 0.0) return 0
        if (percentage >= 100.0) return 100
        return BigDecimal.valueOf(percentage)
            .setScale(0, RoundingMode.HALF_UP)
            .toInt()
            .coerceIn(0, 100)
    }

    fun formatRingPercent(percentage: Double, hasData: Boolean = true): String =
        if (!hasData) "--" else "${roundHalfUpInt(percentage)}%"

    fun formatOverallPercent(percentage: Double, hasData: Boolean = true): String {
        if (!hasData) return "--"
        val rounded = BigDecimal.valueOf(percentage.coerceIn(0.0, 100.0))
            .setScale(2, RoundingMode.HALF_UP)
        return String.format(Locale.US, "%.2f%%", rounded.toDouble())
    }

    fun formatCoursePercent(percentage: Double, hasData: Boolean = true): String {
        if (!hasData) return "--"
        val rounded = BigDecimal.valueOf(percentage.coerceIn(0.0, 100.0))
            .setScale(1, RoundingMode.HALF_UP)
        return String.format(Locale.US, "%.1f%%", rounded.toDouble())
    }
}
