package com.unideck.app.domain

data class PyqEditValidationResult(
    val sanitizedLabel: String,
    val sanitizedYearTag: String,
    val labelError: String? = null,
    val yearError: String? = null
) {
    val isValid: Boolean
        get() = labelError == null && yearError == null
}

object PyqEditValidator {
    const val MIN_YEAR = 1990
    const val MAX_YEAR = 2100
    const val MAX_LABEL_LENGTH = 40
    const val MAX_YEAR_LENGTH = 4

    fun validate(label: String, yearTag: String): PyqEditValidationResult {
        val trimmedLabel = label.trim()
        val trimmedYear = yearTag.trim()

        val labelError = if (trimmedLabel.isEmpty()) {
            "Title cannot be empty"
        } else {
            null
        }

        val yearError = if (trimmedYear.isNotEmpty()) {
            val isFourDigits = trimmedYear.length == 4 && trimmedYear.all { it.isDigit() }
            val parsedYear = trimmedYear.toIntOrNull()
            if (!isFourDigits || parsedYear == null || parsedYear !in MIN_YEAR..MAX_YEAR) {
                "Enter a valid year ($MIN_YEAR-$MAX_YEAR)"
            } else {
                null
            }
        } else {
            null
        }

        return PyqEditValidationResult(
            sanitizedLabel = trimmedLabel,
            sanitizedYearTag = trimmedYear,
            labelError = labelError,
            yearError = yearError
        )
    }

    fun hasChanges(
        originalLabel: String,
        originalYearTag: String,
        sanitizedLabel: String,
        sanitizedYearTag: String
    ): Boolean {
        return originalLabel.trim() != sanitizedLabel || originalYearTag.trim() != sanitizedYearTag
    }
}
