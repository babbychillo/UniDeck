package com.unideck.app.domain

import kotlin.math.abs
import kotlin.math.round

/**
 * Pure live-clamping helper for marks input fields across Scores and Exam Score Estimator.
 *
 * Rules:
 * - Allows empty `""` and clean partial decimal inputs (`"."`, `"0."`, `"12."`) while typing.
 * - Filters out invalid characters (anything other than digits and a single `.`).
 * - Limits fractional input to at most 2 decimal places.
 * - Whenever the parsed numeric value is strictly greater than [maxMarks] (for `maxMarks > 0`),
 *   immediately clamps and returns the formatted [maxMarks] (stripping trailing `.0` for whole numbers).
 */
fun sanitizeAndClampMarksInput(rawInput: String, maxMarks: Double): String {
    if (rawInput.isEmpty()) return ""

    val filtered = buildString(rawInput.length) {
        var seenDot = false
        var decimals = 0
        for (ch in rawInput) {
            when {
                ch in '0'..'9' -> {
                    if (seenDot) {
                        if (decimals < 2) {
                            append(ch)
                            decimals++
                        }
                    } else {
                        append(ch)
                    }
                }
                ch == '.' && !seenDot -> {
                    seenDot = true
                    append(ch)
                }
            }
        }
    }

    if (filtered.isEmpty()) return ""
    if (filtered == ".") return "."

    val parsed = filtered.toDoubleOrNull() ?: return ""
    if (maxMarks > 0.0 && parsed > maxMarks + 1e-9) {
        return formatClampedMaxMark(maxMarks)
    }

    return filtered
}

private fun formatClampedMaxMark(value: Double): String {
    val rounded = round(value * 100.0) / 100.0
    return if (abs(rounded - round(rounded)) < 0.001) {
        round(rounded).toLong().toString()
    } else if (abs(rounded * 10.0 - round(rounded * 10.0)) < 0.01) {
        "%.1f".format(java.util.Locale.US, rounded)
    } else {
        "%.2f".format(java.util.Locale.US, rounded)
    }
}
