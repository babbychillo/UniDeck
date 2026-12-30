package com.unideck.app.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.abs
import kotlin.math.round

@Serializable
enum class ExamPaperCategory(
    val label: String,
    val componentIds: Set<String>
) {
    MID_SEM("Mid-Sem", setOf("mid_sem", "lab_internal")),
    END_SEM("End-Sem", setOf("end_sem", "lab_end_sem")),
    QUIZ_1("Quiz I", setOf("quiz_1")),
    QUIZ_2("Quiz II", setOf("quiz_2")),
    ASSIGNMENT("Assignment", setOf("assignment")),
    OTHER("Other / PYQ", emptySet());

    fun matchesComponentId(componentId: String): Boolean =
        componentId in componentIds

    companion object {
        fun fromStorage(raw: String?): ExamPaperCategory {
            val cleaned = raw?.trim()?.uppercase() ?: return OTHER
            return entries.firstOrNull { it.name == cleaned } ?: OTHER
        }

        fun inferFromTitle(title: String): ExamPaperCategory {
            val lower = title.lowercase()
            return when {
                "mid-sem" in lower || "midsem" in lower || "mid sem" in lower || "midterm" in lower -> MID_SEM
                "end-sem" in lower || "endsem" in lower || "end sem" in lower || "final" in lower -> END_SEM
                "quiz ii" in lower || "quiz 2" in lower || "quiz-2" in lower || "q2" in lower -> QUIZ_2
                "quiz i" in lower || "quiz 1" in lower || "quiz-1" in lower || "quiz" in lower || "q1" in lower -> QUIZ_1
                "assign" in lower -> ASSIGNMENT
                else -> OTHER
            }
        }
    }
}

@Serializable
data class ExamPaperPart(
    val id: String,
    val label: String,
    val text: String,
    val maxMarks: Float,
    val isOrChoice: Boolean = false,
    val expectedMarks: Float? = null
)

@Serializable
data class ExamPaperQuestion(
    val id: String,
    val number: String,
    val text: String,
    val maxMarks: Float,
    val parts: List<ExamPaperPart> = emptyList(),
    val expectedMarks: Float? = null,
    val caseText: String? = null
) {
    fun isOrQuestion(): Boolean =
        parts.size >= 2 && (
            parts.any { it.isOrChoice } ||
                text.contains("any one", ignoreCase = true) ||
                text.contains("either", ignoreCase = true)
            )

    fun estimatedMarks(): Float {
        val qMax = maxMarks.coerceAtLeast(0f)
        if (parts.isEmpty()) {
            val raw = (expectedMarks ?: 0f).coerceAtLeast(0f)
            return if (qMax > 0f) raw.coerceAtMost(qMax) else raw
        }
        val partScores = parts.map { part ->
            val pMax = part.maxMarks.coerceAtLeast(0f)
            val raw = (part.expectedMarks ?: 0f).coerceAtLeast(0f)
            if (pMax > 0f) raw.coerceAtMost(pMax) else raw
        }
        val combined = if (isOrQuestion()) {
            partScores.maxOrNull() ?: 0f
        } else {
            partScores.sum()
        }
        return if (qMax > 0f) combined.coerceAtMost(qMax) else combined
    }

    fun hasAnyExpectedMarks(): Boolean =
        expectedMarks != null || parts.any { it.expectedMarks != null }
}

@Serializable
data class ParsedExamPaper(
    val title: String,
    val maxMarks: Float,
    val year: String = "",
    val category: ExamPaperCategory = ExamPaperCategory.OTHER,
    val questions: List<ExamPaperQuestion> = emptyList()
) {
    fun resolvedMaxMarks(): Float {
        if (maxMarks > 0f) return maxMarks
        return questions.sumOf { it.maxMarks.coerceAtLeast(0f).toDouble() }.toFloat()
    }

    fun computeEstimatedMarks(): Float {
        val rawTotal = questions.sumOf { it.estimatedMarks().toDouble() }.toFloat()
        val cap = resolvedMaxMarks()
        val clamped = if (cap > 0f) rawTotal.coerceIn(0f, cap) else rawTotal.coerceAtLeast(0f)
        return round(clamped * 100f) / 100f
    }

    fun hasAnyExpectedMarks(): Boolean =
        questions.any { it.hasAnyExpectedMarks() }
}

object ExamPaperCodec {
    val AI_EXTRACTION_PROMPT: String = """
Extract the exam question paper from my attached PDF, image, or notes.
Return ONLY a single ```text code block in UniDeck's exact format with NO text before or after it:

[Exam] End-Sem 2026 | Max: 50
[Q1 | 10]
- (a) Explain the difference between stack and heap memory. | 5
- (b) Derive the time complexity of Merge Sort. | 5
[Q2 | 10] Answer any one:
- (a) Explain Red-Black tree balancing rules. | 10
- (b) OR: Explain B-Tree insertion and splitting. | 10
[Q3 | 15] Case Study
[Case] Apex Motors saw a 22% drop in Q3 dealer retention after shifting to direct online booking. Regional managers report delayed inventory updates and inconsistent pricing across tiers.
- (a) Identify the core channel conflict in this case. | 7
- (b) Recommend a two-step recovery plan for dealer alignment. | 8

Rules:
- Start with a single [Exam] header: [Exam] <Exam Type Year> | Max: <Total Marks> (use Mid-Sem, End-Sem, Quiz I, Quiz II, or Assignment when applicable).
- List every main question as [Q<number> | <max_marks>] followed by the question text ONLY if the paper itself has a main prompt. Do NOT invent topic titles or section headings above sub-parts (leave text after [Q<number> | <max_marks>] blank if the question only has (a), (b) sub-parts).
- For case-based questions, put the case passage on a [Case] line right under the [Q<number> | <max_marks>] line (preserve key facts concisely, do not drop the case).
- Indent sub-parts and OR choices with "- (<part>) <question text> | <marks>".
- Preserve exact question numbering and mark weights from the paper; if marks are missing, use "| 0".
- Omit college headers, instructions, and roll-number blocks. Do not invent questions or topics.
""".trimIndent()

    private val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
    }

    private val ZERO_WIDTH_REGEX = Regex("[\\uFEFF\\u200B\\u200C\\u200D\\u2060]")
    private val FENCE_START_REGEX = Regex("^```(?:text|plaintext|markdown)?\\s*\\n?", RegexOption.IGNORE_CASE)
    private val FENCE_END_REGEX = Regex("\\n?```\\s*$")
    private val EXAM_HEADER_REGEX = Regex("^\\[Exam\\]\\s*(.+?)\\s*(?:\\|\\s*Max\\s*:\\s*([0-9]+(?:\\.[0-9]+)?))?\\s*$", RegexOption.IGNORE_CASE)
    private val QUESTION_REGEX = Regex("^\\[Q([^|\\]]+?)(?:\\s*\\|\\s*([0-9]+(?:\\.[0-9]+)?))?\\]\\s*(.*)$", RegexOption.IGNORE_CASE)
    private val CASE_REGEX = Regex("^(?:\\[Case\\]|Case\\s*:)\\s*(.+)$", RegexOption.IGNORE_CASE)
    private val PART_REGEX = Regex("^[-*]\\s*(?:\\(([^)]+)\\)|([a-zA-Z0-9]+)\\.)?\\s*(.+?)\\s*(?:\\|\\s*([0-9]+(?:\\.[0-9]+)?))?\\s*$")
    private val YEAR_REGEX = Regex("\\b(20\\d{2})\\b")

    fun stripFencesAndBom(raw: String): String {
        var cleaned = raw.replace(ZERO_WIDTH_REGEX, "")
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .trim()
        cleaned = cleaned.replace(FENCE_START_REGEX, "")
        cleaned = cleaned.replace(FENCE_END_REGEX, "")
        return cleaned.trim()
    }

    /**
     * Stitches wrapped continuation lines back onto the preceding `[Exam]`, `[Q...]`, `[Case]`,
     * or `- (a)` sub-part line so multi-line titles, questions, passages, and parts are never dropped.
     */
    internal fun stitchWrappedLines(rawLines: List<String>): List<String> {
        val stitched = mutableListOf<String>()
        for (raw in rawLines) {
            val line = raw.trim()
            if (line.isEmpty()) continue
            val isNewEntry = EXAM_HEADER_REGEX.matches(line) ||
                QUESTION_REGEX.matches(line) ||
                CASE_REGEX.matches(line) ||
                PART_REGEX.matches(line)
            if (isNewEntry || stitched.isEmpty()) {
                stitched.add(line)
            } else {
                stitched[stitched.lastIndex] = "${stitched.last()} $line"
            }
        }
        return stitched
    }

    fun parse(
        rawInput: String,
        fallbackCategory: ExamPaperCategory? = null,
        fallbackYear: String = ""
    ): Result<ParsedExamPaper> = runCatching {
        val cleaned = stripFencesAndBom(rawInput)
        require(cleaned.isNotEmpty()) { "Paste an extracted exam paper first." }

        val lines = stitchWrappedLines(cleaned.lines())
        var title = ""
        var headerMaxMarks = 0f
        val questions = mutableListOf<ExamPaperQuestion>()
        var currentQuestion: ExamPaperQuestion? = null
        var currentParts = mutableListOf<ExamPaperPart>()

        fun flushCurrent() {
            val q = currentQuestion ?: return
            val hasOrIndicator = q.text.contains("any one", ignoreCase = true) ||
                q.text.contains("either", ignoreCase = true) ||
                currentParts.any { it.isOrChoice }
            val finalizedParts = if (hasOrIndicator && currentParts.size >= 2) {
                currentParts.map { it.copy(isOrChoice = true) }
            } else {
                currentParts.toList()
            }
            questions.add(q.copy(parts = finalizedParts))
            currentQuestion = null
            currentParts = mutableListOf()
        }

        for (line in lines) {
            val headerMatch = EXAM_HEADER_REGEX.matchEntire(line)
            if (headerMatch != null && title.isEmpty()) {
                title = headerMatch.groupValues[1].trim()
                headerMaxMarks = headerMatch.groupValues[2].toFloatOrNull()?.coerceAtLeast(0f) ?: 0f
                continue
            }

            val qMatch = QUESTION_REGEX.matchEntire(line)
            if (qMatch != null) {
                flushCurrent()
                val num = qMatch.groupValues[1].trim().ifBlank { "${questions.size + 1}" }
                val qMax = qMatch.groupValues[2].toFloatOrNull()?.coerceAtLeast(0f) ?: 0f
                val qText = qMatch.groupValues[3].trim()
                currentQuestion = ExamPaperQuestion(
                    id = "q_${questions.size + 1}_$num",
                    number = num,
                    text = qText,
                    maxMarks = qMax
                )
                continue
            }

            val caseMatch = CASE_REGEX.matchEntire(line)
            if (caseMatch != null && currentQuestion != null) {
                val snippet = caseMatch.groupValues[1].trim()
                if (snippet.isNotEmpty()) {
                    val existing = currentQuestion!!.caseText
                    currentQuestion = currentQuestion!!.copy(
                        caseText = if (existing.isNullOrBlank()) snippet else "$existing\n$snippet"
                    )
                }
                continue
            }

            val partMatch = PART_REGEX.matchEntire(line)
            if (partMatch != null && currentQuestion != null) {
                val rawLabel = partMatch.groupValues[1].ifBlank { partMatch.groupValues[2] }.trim()
                val label = rawLabel.ifBlank { ('a' + currentParts.size).toString() }
                val rawBody = partMatch.groupValues[3].trim()
                val isOr = rawBody.startsWith("OR:", ignoreCase = true) ||
                    rawBody.startsWith("OR ", ignoreCase = true)
                val body = rawBody
                    .removePrefix("OR:")
                    .removePrefix("or:")
                    .removePrefix("Or:")
                    .trim()
                    .ifBlank { rawBody }
                val pMax = partMatch.groupValues[4].toFloatOrNull()?.coerceAtLeast(0f) ?: 0f
                currentParts.add(
                    ExamPaperPart(
                        id = "${currentQuestion!!.id}_p_${currentParts.size + 1}_$label",
                        label = label,
                        text = body,
                        maxMarks = pMax,
                        isOrChoice = isOr
                    )
                )
            }
        }
        flushCurrent()

        require(questions.isNotEmpty()) {
            "No questions found. Use lines like [Q1 | 5] Question text."
        }

        val resolvedTitle = title.ifBlank { "Parsed Exam Paper" }
        val inferredYear = fallbackYear.trim().ifBlank {
            YEAR_REGEX.find(resolvedTitle)?.groupValues?.getOrNull(1).orEmpty()
        }
        val resolvedCategory = fallbackCategory ?: ExamPaperCategory.inferFromTitle(resolvedTitle)
        val resolvedMax = if (headerMaxMarks > 0f) {
            headerMaxMarks
        } else {
            questions.sumOf { it.maxMarks.coerceAtLeast(0f).toDouble() }.toFloat()
        }

        ParsedExamPaper(
            title = resolvedTitle,
            maxMarks = resolvedMax,
            year = inferredYear,
            category = resolvedCategory,
            questions = questions
        )
    }

    fun encode(paper: ParsedExamPaper): String = json.encodeToString(paper)

    fun decode(rawJson: String): ParsedExamPaper? = runCatching {
        json.decodeFromString<ParsedExamPaper>(rawJson)
    }.getOrNull()

    fun clampMarks(rawInput: String, maxMarks: Float): Float? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null
        val parsed = trimmed.toFloatOrNull() ?: return null
        val cap = maxMarks.coerceAtLeast(0f)
        val clamped = if (cap > 0f) parsed.coerceIn(0f, cap) else parsed.coerceAtLeast(0f)
        return round(clamped * 100f) / 100f
    }

    /**
     * Re-serializes a [ParsedExamPaper] back into UniDeck's copyable/editable text format.
     */
    fun serializeToRawText(paper: ParsedExamPaper): String = buildString {
        append("[Exam] ")
        append(paper.title.ifBlank { "Exam Paper" })
        val resolvedMax = paper.resolvedMaxMarks()
        if (resolvedMax > 0f) {
            append(" | Max: ")
            append(formatMark(resolvedMax))
        }
        for (q in paper.questions) {
            append('\n')
            append("[Q")
            append(q.number)
            append(" | ")
            append(formatMark(q.maxMarks))
            append(']')
            if (q.text.isNotBlank()) {
                append(' ')
                append(q.text.trim())
            }
            val caseBody = q.caseText?.trim()
            if (!caseBody.isNullOrEmpty()) {
                caseBody.lines().filter { it.isNotBlank() }.forEach { line ->
                    append('\n')
                    append("[Case] ")
                    append(line.trim())
                }
            }
            for (part in q.parts) {
                append('\n')
                append("- (")
                append(part.label)
                append(") ")
                if (part.isOrChoice && !part.text.startsWith("OR:", ignoreCase = true) && !part.text.startsWith("OR ", ignoreCase = true)) {
                    // Only prefix OR: when the question text doesn't already imply an OR choice on the first part
                    if (part != q.parts.first() || !q.text.contains("any one", ignoreCase = true)) {
                        append("OR: ")
                    }
                }
                append(part.text.trim())
                append(" | ")
                append(formatMark(part.maxMarks))
            }
        }
    }

    private fun normalizeQuestionKey(number: String): String =
        "Q${number.trim().lowercase()}"

    private fun normalizePartKey(number: String, label: String): String =
        "Q${number.trim().lowercase()}(${label.trim().lowercase()})"

    private fun clampExistingMark(value: Float?, maxMarks: Float): Float? {
        if (value == null) return null
        val cap = maxMarks.coerceAtLeast(0f)
        val clamped = if (cap > 0f) value.coerceIn(0f, cap) else value.coerceAtLeast(0f)
        return round(clamped * 100f) / 100f
    }

    /**
     * Carries over expected marks from [previous] into [updated] for any question (`Q1`, `Q3`)
     * or sub-part (`Q3(a)`) whose normalized key still exists, clamping to the updated max marks.
     */
    fun preserveExpectedMarks(
        previous: ParsedExamPaper,
        updated: ParsedExamPaper
    ): ParsedExamPaper {
        val prevQuestionMarks = mutableMapOf<String, Float?>()
        val prevPartMarks = mutableMapOf<String, Float?>()
        for (q in previous.questions) {
            if (q.parts.isEmpty() && q.expectedMarks != null) {
                prevQuestionMarks[normalizeQuestionKey(q.number)] = q.expectedMarks
            }
            for (p in q.parts) {
                if (p.expectedMarks != null) {
                    prevPartMarks[normalizePartKey(q.number, p.label)] = p.expectedMarks
                }
            }
        }
        val mergedQuestions = updated.questions.map { q ->
            if (q.parts.isEmpty()) {
                val kept = clampExistingMark(prevQuestionMarks[normalizeQuestionKey(q.number)], q.maxMarks)
                q.copy(expectedMarks = kept)
            } else {
                val mergedParts = q.parts.map { p ->
                    val kept = clampExistingMark(prevPartMarks[normalizePartKey(q.number, p.label)], p.maxMarks)
                    p.copy(expectedMarks = kept)
                }
                q.copy(parts = mergedParts)
            }
        }
        return updated.copy(questions = mergedQuestions)
    }

    /**
     * Resolves the effective category when pasting an exam paper:
     * keeps [manualCategory] if the user already made a manual selection, otherwise auto-applies
     * [suggestCategory].
     */
    fun resolveCategoryWithAutoApply(
        paper: ParsedExamPaper,
        componentMaxMarks: Map<ExamPaperCategory, Float> = emptyMap(),
        manualCategory: ExamPaperCategory? = null
    ): ExamPaperCategory =
        manualCategory ?: suggestCategory(paper, componentMaxMarks) ?: ExamPaperCategory.OTHER

    /**
     * Suggests an [ExamPaperCategory] from the paper's total marks (preferring the `[Exam]` header
     * max marks and falling back to the sum of question max marks) against the course's configured
     * component max marks, header keyword hints, and standard weight ranges.
     */
    fun suggestCategory(
        paper: ParsedExamPaper,
        componentMaxMarks: Map<ExamPaperCategory, Float> = emptyMap()
    ): ExamPaperCategory? {
        val total = paper.resolvedMaxMarks()
        val keywordHint = ExamPaperCategory.inferFromTitle(paper.title)
            .takeIf { it != ExamPaperCategory.OTHER }

        if (total > 0f && componentMaxMarks.isNotEmpty()) {
            val matchingCategories = componentMaxMarks.entries
                .filter { (_, max) -> max > 0f && abs(max - total) < 0.01f }
                .map { it.key }
            if (matchingCategories.isNotEmpty()) {
                return if (keywordHint != null && keywordHint in matchingCategories) {
                    keywordHint
                } else {
                    matchingCategories.first()
                }
            }
        }

        if (keywordHint != null) return keywordHint

        if (total > 0f) {
            return when {
                total in 40f..100f -> ExamPaperCategory.END_SEM
                total in 20f..30f -> ExamPaperCategory.MID_SEM
                total in 5f..15f -> ExamPaperCategory.QUIZ_1
                else -> null
            }
        }

        return null
    }

    fun formatMark(value: Float): String {
        val rounded = round(value * 100f) / 100f
        return if (abs(rounded - round(rounded)) < 0.001f) {
            round(rounded).toInt().toString()
        } else if (abs(rounded * 10f - round(rounded * 10f)) < 0.01f) {
            "%.1f".format(rounded)
        } else {
            "%.2f".format(rounded)
        }
    }
}
