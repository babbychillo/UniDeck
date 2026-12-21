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
    val expectedMarks: Float? = null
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

[Exam] Mid-Sem 2026 | Max: 25
[Q1 | 5] Explain the difference between stack and heap memory.
[Q2 | 5] Answer any one:
- (a) Derive the time complexity of Merge Sort. | 5
- (b) OR: Explain Red-Black tree balancing rules. | 5
[Q3 | 10] Database Normalization:
- (a) Define 1NF, 2NF, and 3NF with examples. | 6
- (b) Convert the given relation to BCNF. | 4

Rules:
- Start with a single [Exam] header: [Exam] <Exam & Type Year> | Max: <Total Marks> (use Mid-Sem, End-Sem, Quiz I, Quiz II, or Assignment when applicable).
- List every main question as [Q<number> | <max_marks>] <short question summary>.
- If a question has sub-parts or OR choices, indent them with "- (<part>) <summary> | <marks>".
- Preserve exact question numbering and mark weights from the paper; if marks are missing, use "| 0".
- Keep wording concise, omit college headers/instructions/roll-number blocks, and do not invent questions.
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

    fun parse(
        rawInput: String,
        fallbackCategory: ExamPaperCategory? = null,
        fallbackYear: String = ""
    ): Result<ParsedExamPaper> = runCatching {
        val cleaned = stripFencesAndBom(rawInput)
        require(cleaned.isNotEmpty()) { "Paste an extracted exam paper first." }

        val lines = cleaned.lines().map { it.trim() }.filter { it.isNotEmpty() }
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
     * Suggests an [ExamPaperCategory] from the paper's total marks (preferring the `[Exam]` header
     * max marks and falling back to the sum of question max marks) against the course's configured
     * component max marks, header keyword hints, and standard weight ranges.
     *
     * Suggest-only: callers must NEVER auto-apply this over the user's manual selection.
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
