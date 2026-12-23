package com.unideck.app.domain

import androidx.compose.runtime.Immutable
import com.unideck.app.data.local.CourseEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID
import kotlin.math.roundToInt

@Serializable
enum class SyllabusExamTag(val label: String) {
    MID_SEM("Mid-Sem"),
    END_SEM("End-Sem"),
    QUIZ_1("Quiz I"),
    QUIZ_2("Quiz II"),
    ASSIGNMENT("Assignment"),
    VIVA_LAB("Viva / Lab");

    companion object {
        fun fromStorage(raw: String?): SyllabusExamTag? {
            if (raw.isNullOrBlank()) return null
            val trimmed = raw.trim()
            val normalized = trimmed.uppercase()
                .replace('/', '_')
                .replace('-', '_')
                .replace(' ', '_')
                .replace(Regex("_+"), "_")
            return when (normalized) {
                "QUIZ", "QUIZ_I", "QUIZ_1", "QUIZ1" -> QUIZ_1
                "QUIZ_II", "QUIZ_2", "QUIZ2" -> QUIZ_2
                "MID_SEM", "MIDSEM" -> MID_SEM
                "END_SEM", "ENDSEM" -> END_SEM
                "ASSIGNMENT", "ASSIGNMENTS" -> ASSIGNMENT
                "VIVA_LAB", "VIVA", "LAB", "PRACTICAL" -> VIVA_LAB
                else -> entries.firstOrNull { it.name == normalized }
                    ?: entries.firstOrNull { it.label.equals(trimmed, ignoreCase = true) }
            }
        }
    }
}

@Serializable
enum class SyllabusMasteryState(val label: String) {
    NOT_STARTED("Not Started"),
    IN_PROGRESS("In Progress"),
    MASTERED("Mastered");

    fun next(): SyllabusMasteryState = when (this) {
        NOT_STARTED -> IN_PROGRESS
        IN_PROGRESS -> MASTERED
        MASTERED -> NOT_STARTED
    }
}

@Immutable
@Serializable
data class SyllabusTopic(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val masteryState: SyllabusMasteryState = SyllabusMasteryState.NOT_STARTED,
    val isImportant: Boolean = false
)

@Immutable
@Serializable
data class SyllabusModule(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val examTags: List<SyllabusExamTag> = emptyList(),
    val note: String? = null,
    val localPdfUri: String? = null,
    val topics: List<SyllabusTopic> = emptyList()
)

@Serializable
private data class SyllabusModuleStorageDto(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val examTags: List<String> = emptyList(),
    val examTag: String? = null,
    val note: String? = null,
    val localPdfUri: String? = null,
    val topics: List<SyllabusTopic> = emptyList()
)

object SyllabusCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    fun decode(rawJson: String?): List<SyllabusModule> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            json.decodeFromString<List<SyllabusModuleStorageDto>>(rawJson).map { dto ->
                val resolvedTags = buildList {
                    dto.examTags.forEach { raw ->
                        SyllabusExamTag.fromStorage(raw)?.let(::add)
                    }
                    SyllabusExamTag.fromStorage(dto.examTag)?.let(::add)
                }.distinct()
                SyllabusModule(
                    id = dto.id,
                    title = dto.title,
                    examTags = resolvedTags,
                    note = dto.note,
                    localPdfUri = dto.localPdfUri,
                    topics = dto.topics
                )
            }
        }.getOrDefault(emptyList())
    }

    fun encode(modules: List<SyllabusModule>): String? {
        if (modules.isEmpty()) return null
        return json.encodeToString(modules)
    }

    fun computeReadinessPercent(
        modules: List<SyllabusModule>,
        mode: SyllabusProgressMode = SyllabusProgressMode.EQUAL_MODULE
    ): Int? {
        val result = SyllabusProgressCalculator.calculate(modules, mode)
        return if (result.totalModules == 0) null else result.percent
    }

    fun formatAsPlainText(
        course: CourseEntity,
        modules: List<SyllabusModule>,
        mode: SyllabusProgressMode = SyllabusProgressMode.EQUAL_MODULE
    ): String {
        val header = buildString {
            append(course.code.ifBlank { "Course" })
            if (course.name.isNotBlank()) {
                append(" - ").append(course.name)
            }
            val readiness = computeReadinessPercent(modules, mode)
            if (readiness != null) {
                append(" (Readiness: ").append(readiness).append("%)")
            }
        }
        if (modules.isEmpty()) return header

        return buildString {
            appendLine(header)
            appendLine()
            modules.forEachIndexed { index, module ->
                append("[Module ").append(index + 1).append("] ").append(module.title.trim())
                if (module.examTags.isNotEmpty()) {
                    append(" (").append(module.examTags.joinToString(", ") { it.label }).append(")")
                }
                appendLine()
                val note = module.note?.trim()
                if (!note.isNullOrBlank()) {
                    append("Note: ").appendLine(note)
                }
                module.topics.forEach { topic ->
                    val statusMark = when (topic.masteryState) {
                        SyllabusMasteryState.NOT_STARTED -> "[ ]"
                        SyllabusMasteryState.IN_PROGRESS -> "[~]"
                        SyllabusMasteryState.MASTERED -> "[✓]"
                    }
                    val starMark = if (topic.isImportant) "★ " else ""
                    append("- ").append(statusMark).append(' ').append(starMark).appendLine(topic.text.trim())
                }
                if (index < modules.lastIndex) {
                    appendLine()
                }
            }
        }.trimEnd()
    }

    private val STRUCTURED_MODULE_REGEX = Regex(
        """^\[\s*(?:Module|Unit|Chapter|Part|Topic|Mod)\s*[^\]]*]\s*(.+)$""",
        RegexOption.IGNORE_CASE
    )
    private val RAW_MODULE_REGEX = Regex(
        """^(?:Module|Unit|Chapter|Part|Section|Mod)\s+(?:\d+|[IVXLCDM]+)\s*(?:[:.\-–—]\s*(.*))?$""",
        RegexOption.IGNORE_CASE
    )
    private val TRAILING_TAG_REGEX = Regex(
        """\(([^()]+)\)\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val BULLET_PREFIX_REGEX = Regex(
        """^(?:[-•*–—]+|\d+[.)]|[a-zA-Z][.)])\s+"""
    )
    private val STATUS_PREFIX_REGEX = Regex(
        """^\[(?:\s|x|X|✓|~|-)\]\s*"""
    )
    private val INVISIBLE_CHARS_REGEX = Regex(
        """[\uFEFF\u200B\u200C\u200D\u2060]"""
    )
    private val CODE_FENCE_OPEN_REGEX = Regex(
        """^`{3,}\s*(?:text|plaintext|markdown)?\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val CODE_FENCE_CLOSE_REGEX = Regex("""^`{3,}\s*$""")

    /**
     * Strips optional BOM/zero-width characters and Markdown code fences
     * (` ``` `, ` ```text `, ` ```plaintext `, ` ```markdown `), and trims leading
     * commentary only when no `[Module N]` header exists at line 0.
     */
    fun sanitizeRawText(rawText: String): String {
        val normalized = INVISIBLE_CHARS_REGEX.replace(rawText, "")
            .replace("\r\n", "\n")
            .replace('\r', '\n')
        val trimmedLines = normalized.lines().map { it.trim() }

        val openIndex = trimmedLines.indexOfFirst { CODE_FENCE_OPEN_REGEX.matches(it) }
        val unfenced = if (openIndex >= 0) {
            val closeOffset = trimmedLines.drop(openIndex + 1)
                .indexOfFirst { CODE_FENCE_CLOSE_REGEX.matches(it) }
            if (closeOffset >= 0) {
                trimmedLines.subList(openIndex + 1, openIndex + 1 + closeOffset)
            } else {
                trimmedLines.drop(openIndex + 1)
            }
        } else {
            trimmedLines
                .dropWhile { CODE_FENCE_OPEN_REGEX.matches(it) }
                .dropLastWhile { CODE_FENCE_CLOSE_REGEX.matches(it) }
        }

        val nonEmpty = unfenced.filter { it.isNotEmpty() }
        if (nonEmpty.isEmpty()) return ""

        val hasStructuredHeaderAtZero = STRUCTURED_MODULE_REGEX.matches(nonEmpty.first())
        val firstStructuredIndex = if (hasStructuredHeaderAtZero) {
            0
        } else {
            nonEmpty.indexOfFirst { STRUCTURED_MODULE_REGEX.matches(it) }
        }
        val finalLines = if (firstStructuredIndex > 0) {
            nonEmpty.drop(firstStructuredIndex)
        } else {
            nonEmpty
        }
        return finalLines.joinToString("\n")
    }

    /**
     * Parses UniDeck's structured `[Module 1] Title` / `- Topic` format as well as raw
     * college syllabus text (`Module 1:`, `Unit I:`, newline/bullet lists) into modules and topics.
     */
    fun parseRawText(rawText: String): List<SyllabusModule> {
        val sanitized = sanitizeRawText(rawText)
        val lines = sanitized.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (lines.isEmpty()) return emptyList()

        data class MutableModule(
            var title: String,
            var examTags: List<SyllabusExamTag> = emptyList(),
            var note: String? = null,
            val topics: MutableList<SyllabusTopic> = mutableListOf()
        )

        val parsed = mutableListOf<MutableModule>()
        var current: MutableModule? = null

        fun extractTagsAndTitle(rawTitle: String): Pair<String, List<SyllabusExamTag>> {
            val tagMatch = TRAILING_TAG_REGEX.find(rawTitle.trim()) ?: return rawTitle.trim() to emptyList()
            val candidateParts = tagMatch.groupValues[1]
                .split(',', ';', '&', '+')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            val resolved = candidateParts.mapNotNull { SyllabusExamTag.fromStorage(it) }.distinct()
            return if (resolved.isNotEmpty() && resolved.size == candidateParts.size) {
                val cleanTitle = rawTitle.removeRange(tagMatch.range).trim()
                cleanTitle to resolved
            } else {
                rawTitle.trim() to emptyList()
            }
        }

        for (line in lines) {
            val structuredMatch = STRUCTURED_MODULE_REGEX.matchEntire(line)
            if (structuredMatch != null) {
                val (cleanTitle, tags) = extractTagsAndTitle(structuredMatch.groupValues[1])
                current = MutableModule(
                    title = cleanTitle.ifBlank { "Module ${parsed.size + 1}" },
                    examTags = tags
                )
                parsed.add(current)
                continue
            }

            val rawMatch = RAW_MODULE_REGEX.matchEntire(line)
            if (rawMatch != null) {
                val remainder = rawMatch.groupValues[1].trim()
                val rawTitle = remainder.ifBlank { line.trimEnd(':', '-', '–', '—', '.').trim() }
                val (cleanTitle, tags) = extractTagsAndTitle(rawTitle)
                current = MutableModule(
                    title = cleanTitle.ifBlank { "Module ${parsed.size + 1}" },
                    examTags = tags
                )
                parsed.add(current)
                continue
            }

            if (current != null && line.startsWith("Note:", ignoreCase = true) && current.note == null) {
                val noteBody = line.substringAfter(':').trim()
                if (noteBody.isNotEmpty()) {
                    current.note = noteBody
                    continue
                }
            }

            var topicText = line
            topicText = BULLET_PREFIX_REGEX.replaceFirst(topicText, "").trim()
            topicText = STATUS_PREFIX_REGEX.replaceFirst(topicText, "").trim()
            var isImportant = false
            if (topicText.startsWith("★") || topicText.startsWith("*")) {
                isImportant = true
                topicText = topicText.trimStart('★', '*', ' ').trim()
            }
            if (topicText.isBlank()) continue

            if (current == null) {
                current = MutableModule(title = "Module 1")
                parsed.add(current)
            }
            current.topics.add(
                SyllabusTopic(
                    id = UUID.randomUUID().toString(),
                    text = topicText,
                    masteryState = SyllabusMasteryState.NOT_STARTED,
                    isImportant = isImportant
                )
            )
        }

        return parsed.mapIndexed { idx, mod ->
            SyllabusModule(
                id = UUID.randomUUID().toString(),
                title = mod.title.ifBlank { "Module ${idx + 1}" },
                examTags = mod.examTags,
                note = mod.note,
                localPdfUri = null,
                topics = mod.topics
            )
        }
    }
}

fun CourseEntity.parseSyllabus(): List<SyllabusModule> = SyllabusCodec.decode(syllabusJson)

fun CourseEntity.withSyllabus(modules: List<SyllabusModule>): CourseEntity =
    copy(syllabusJson = SyllabusCodec.encode(modules))

fun CourseEntity.syllabusReadinessPercent(
    mode: SyllabusProgressMode = SyllabusProgressMode.EQUAL_MODULE
): Int? = SyllabusCodec.computeReadinessPercent(parseSyllabus(), mode)
