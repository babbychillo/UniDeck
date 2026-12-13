package com.unideck.app.domain

import java.util.Locale

/**
 * Pure-Kotlin helper that formats verbose course titles into crisp, recognizable short labels
 * for compact Today timeline cards while keeping full names intact in Courses and Detail views.
 */
object SubjectNameFormatter {

    private val CONNECTOR_WORDS = setOf(
        "of", "in", "and", "for", "the", "on", "with", "a", "an", "at", "by", "from", "&"
    )

    private val LOWERCASE_ABBR_WORDS = setOf("to")

    private val TRAILING_SUFFIX_REGEX = Regex(
        pattern = """(?:\s*[-\u2013\u2014]\s*|\s+)(I|II|III|IV|V|VI|VII|VIII|1|2|3|4|Lab|Practical)$""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    private val EXACT_ABBREVIATIONS = mapOf(
        "environment" to "EVS",
        "environmental science" to "EVS",
        "environmental studies" to "EVS",
        "environmental engineering" to "EVS",
        "ecology & environment" to "EVS",
        "ecology and environment" to "EVS"
    )

    /**
     * Resolves the display short name for a course:
     * 1. User-entered custom [shortName] (trimmed) if non-blank.
     * 2. Existing automatic [toShortName] generated from [courseName].
     * 3. Fallback [fallbackCode] when both are blank.
     */
    fun resolveDisplayShortName(
        shortName: String?,
        courseName: String,
        fallbackCode: String = ""
    ): String {
        val custom = shortName?.trim()
        if (!custom.isNullOrEmpty()) return custom
        return toShortName(courseName).ifBlank { fallbackCode }
    }

    fun toShortName(rawName: String, maxSingleWordLength: Int = 14): String {
        val trimmed = rawName.trim().replace(Regex("""\s+"""), " ")
        if (trimmed.isEmpty()) return ""

        val directKey = trimmed.lowercase(Locale.ROOT)
        EXACT_ABBREVIATIONS[directKey]?.let { return it }

        // Preserve trailing part / Roman numeral / Lab suffix (e.g., "-II", "Lab")
        var basePart = trimmed
        var suffix = ""
        val suffixMatch = TRAILING_SUFFIX_REGEX.find(trimmed)
        if (suffixMatch != null && suffixMatch.range.first > 0) {
            val rawSuffix = suffixMatch.groupValues[1]
            val normalizedSuffix = when {
                rawSuffix.equals("lab", ignoreCase = true) -> " Lab"
                rawSuffix.equals("practical", ignoreCase = true) -> " Lab"
                rawSuffix.all { it.isDigit() } -> "-$rawSuffix"
                else -> "-${rawSuffix.uppercase(Locale.ROOT)}"
            }
            val candidateBase = trimmed.substring(0, suffixMatch.range.first).trim()
            if (candidateBase.isNotEmpty()) {
                basePart = candidateBase
                suffix = normalizedSuffix
            }
        }

        EXACT_ABBREVIATIONS[basePart.lowercase(Locale.ROOT)]?.let { abbr ->
            return "$abbr$suffix"
        }

        // Tokenize words cleanly (handling hyphens/slashes/punctuation like "Mgmt.")
        val rawTokens = basePart
            .replace("/", " ")
            .replace("-", " ")
            .split(" ")
            .map { token -> token.trim().trim('.', ',', ':', ';', '(', ')', '[', ']') }
            .filter { it.isNotEmpty() }

        if (rawTokens.isEmpty()) return trimmed

        // Preserve already-short acronyms or codes (e.g., "DBMS", "DSA", "OS")
        if (rawTokens.size == 1) {
            val word = rawTokens.first()
            return if (word.length <= maxSingleWordLength) {
                "$word$suffix"
            } else {
                "${word.take(maxSingleWordLength - 1)}…$suffix"
            }
        }

        val meaningfulTokens = rawTokens.filter { token ->
            token.lowercase(Locale.ROOT) !in CONNECTOR_WORDS
        }.ifEmpty { rawTokens }

        // If only 1 meaningful word remains (e.g. "Principles of Management" -> keep initials of all non-trivial or word)
        if (meaningfulTokens.size == 1) {
            val single = meaningfulTokens.first()
            val singleLower = single.lowercase(Locale.ROOT)
            EXACT_ABBREVIATIONS[singleLower]?.let { return "$it$suffix" }
            return if (single.length <= maxSingleWordLength) {
                "$single$suffix"
            } else {
                val initials = rawTokens.mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("")
                "$initials$suffix"
            }
        }

        val initials = buildString {
            meaningfulTokens.forEach { token ->
                val ch = token.firstOrNull() ?: return@forEach
                if (token.lowercase(Locale.ROOT) in LOWERCASE_ABBR_WORDS) {
                    append(ch.lowercaseChar())
                } else {
                    append(ch.uppercaseChar())
                }
            }
        }

        return "$initials$suffix"
    }
}
