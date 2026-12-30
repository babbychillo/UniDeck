package com.unideck.app.domain.timetableimport

import com.unideck.app.data.local.ComponentType
import com.unideck.app.domain.SubjectNameFormatter
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.Locale

const val UNIDECK_AI_TIMETABLE_PROMPT = """Extract my college timetable and subject list from the attached image/PDF and return ONLY a valid JSON object matching this exact schema (no explanations, no extra text):

{
  "semesterName": "Semester X",
  "courses": [
    {
      "code": "SUB101",
      "title": "Course Title Example",
      "shortName": "CTE",
      "instructor": "Prof. A. Example",
      "credits": 3,
      "type": "THEORY"
    }
  ],
  "slots": [
    {
      "day": "MONDAY",
      "startTime": "09:00",
      "endTime": "09:50",
      "courseCode": "SUB101",
      "room": "R101",
      "instructor": "Prof. A. Example",
      "component": "LECTURE"
    }
  ]
}

Rules:
- Use 24-hour HH:mm format for startTime and endTime (e.g., "08:00", "14:30").
- Use uppercase day names: MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY.
- Use "THEORY" or "LAB" for course type, and "LECTURE", "LAB", or "TUTORIAL" for slot component.
- Populate shortName from common abbreviations in the timetable or a clean 2–4 letter code.
- Map every course and slot's instructor/professor from the faculty legend or initials (e.g., initials -> full instructor name).
- Preserve 0-credit courses instead of dropping them.
- Ignore lunch breaks, recess, and empty cells.
- Output ONLY raw JSON inside a single code block."""

@Serializable
private data class AiTimetablePayloadDto(
    val semesterName: String? = null,
    val courses: List<AiCourseDto> = emptyList(),
    val slots: List<AiSlotDto> = emptyList()
)

@Serializable
private data class AiCourseDto(
    val code: String = "",
    val title: String = "",
    val shortName: String? = null,
    val credits: Double? = null,
    val type: String? = null,
    val instructor: String? = null,
    val professorName: String? = null
)

@Serializable
private data class AiSlotDto(
    val day: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val courseCode: String = "",
    val room: String? = null,
    val instructor: String? = null,
    val component: String? = null
)

/**
 * Forgiving 100% offline parser for AI-generated timetable JSON responses.
 */
object AiTimetableImportParser {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val TRAILING_COMMA_REGEX = Regex(""",\s*([}\]])""")
    private val TIME_REGEX = Regex("""^\s*(\d{1,2})\s*[:.]\s*(\d{2})\s*(am|pm)?\s*$""", RegexOption.IGNORE_CASE)

    fun parse(rawInput: String): Result<TimetableImportResult> = runCatching {
        val cleaned = extractJsonObject(rawInput)
            ?: throw IllegalArgumentException("Could not find a JSON object ({ ... }) in the pasted text.")

        val payload = runCatching {
            json.decodeFromString<AiTimetablePayloadDto>(cleaned)
        }.getOrElse { err ->
            throw IllegalArgumentException("Invalid JSON format: ${err.localizedMessage ?: "Check brackets and quotes."}")
        }

        if (payload.courses.isEmpty() && payload.slots.isEmpty()) {
            throw IllegalArgumentException("The JSON contains no courses or weekly slots.")
        }

        val coursesByCode = LinkedHashMap<String, ImportedCourseDraft>()
        val warnings = mutableListOf<String>()

        payload.courses.forEachIndexed { idx, rawCourse ->
            val code = rawCourse.code.trim().uppercase(Locale.ROOT)
            val title = rawCourse.title.trim().ifBlank { code }
            if (code.isBlank() && title.isBlank()) {
                warnings.add("Skipped course #${idx + 1}: missing both code and title.")
                return@forEachIndexed
            }
            val finalCode = code.ifBlank { title.take(8).uppercase(Locale.ROOT).replace(" ", "") }
            val credits = (rawCourse.credits ?: 3.0).coerceAtLeast(0.0)
            val isLab = rawCourse.type?.trim()?.equals("LAB", ignoreCase = true) == true
            val shortName = rawCourse.shortName?.trim()?.takeIf { it.isNotEmpty() }
                ?: SubjectNameFormatter.toShortName(title).ifBlank { finalCode }
            val instructor = rawCourse.instructor?.trim()?.takeIf { it.isNotEmpty() }
                ?: rawCourse.professorName?.trim().orEmpty()

            if (coursesByCode.containsKey(finalCode)) {
                warnings.add("Duplicate course code $finalCode (#${idx + 1}): kept latest entry.")
            }

            coursesByCode[finalCode] = ImportedCourseDraft(
                code = finalCode,
                name = title,
                shortName = shortName,
                credits = credits,
                professorName = instructor,
                instructor = instructor,
                isLab = isLab,
                included = true,
                needsReview = false,
                reviewReasons = emptyList()
            )
        }

        val parsedSlots = mutableListOf<ImportedSlotDraft>()
        payload.slots.forEachIndexed { idx, rawSlot ->
            val codeHint = rawSlot.courseCode.trim().uppercase(Locale.ROOT).ifBlank { "slot #${idx + 1}" }
            val dayOfWeek = normalizeDay(rawSlot.day)
            if (dayOfWeek == null) {
                warnings.add("Skipped slot #${idx + 1} ($codeHint): invalid day '${rawSlot.day}'.")
                return@forEachIndexed
            }
            val startMin = normalizeTimeMinutes(rawSlot.startTime)
            if (startMin == null) {
                warnings.add("Skipped slot #${idx + 1} ($codeHint): invalid startTime '${rawSlot.startTime}'.")
                return@forEachIndexed
            }
            val endMin = normalizeTimeMinutes(rawSlot.endTime)
            if (endMin == null) {
                warnings.add("Skipped slot #${idx + 1} ($codeHint): invalid endTime '${rawSlot.endTime}'.")
                return@forEachIndexed
            }
            if (endMin <= startMin) {
                warnings.add("Skipped slot #${idx + 1} ($codeHint): endTime '${rawSlot.endTime}' must be after startTime '${rawSlot.startTime}'.")
                return@forEachIndexed
            }

            val code = rawSlot.courseCode.trim().uppercase(Locale.ROOT)
            if (code.isBlank()) {
                warnings.add("Skipped slot #${idx + 1}: missing courseCode.")
                return@forEachIndexed
            }

            val component = normalizeComponent(rawSlot.component)
            var autoCreated = false
            val course = coursesByCode.getOrPut(code) {
                autoCreated = true
                warnings.add("Auto-created course $code from slot #${idx + 1} (missing from courses list).")
                ImportedCourseDraft(
                    code = code,
                    name = code,
                    shortName = code,
                    credits = 3.0,
                    isLab = component == ComponentType.LAB,
                    included = true,
                    needsReview = true,
                    reviewReasons = listOf("Auto-created from slot")
                )
            }

            val slotInstructor = rawSlot.instructor?.trim()?.takeIf { it.isNotEmpty() }
                ?: course.instructor.ifBlank { course.professorName }

            parsedSlots.add(
                ImportedSlotDraft(
                    courseDraftId = course.id,
                    courseCode = course.code,
                    courseName = course.name,
                    dayOfWeek = dayOfWeek,
                    startTime = startMin,
                    endTime = endMin,
                    roomNumber = rawSlot.room?.trim().orEmpty(),
                    instructor = slotInstructor,
                    componentType = component,
                    needsReview = autoCreated,
                    reviewReasons = if (autoCreated) listOf("Course missing from courses list") else emptyList()
                )
            )
        }

        // Flag overlapping slots on the same day
        val flaggedSlots = parsedSlots.toMutableList()
        for (i in flaggedSlots.indices) {
            for (j in i + 1 until flaggedSlots.size) {
                val a = flaggedSlots[i]
                val b = flaggedSlots[j]
                if (a.dayOfWeek == b.dayOfWeek && a.startTime < b.endTime && b.startTime < a.endTime) {
                    flaggedSlots[i] = a.copy(
                        needsReview = true,
                        reviewReasons = (a.reviewReasons + "Overlaps with ${b.courseCode}").distinct()
                    )
                    flaggedSlots[j] = b.copy(
                        needsReview = true,
                        reviewReasons = (b.reviewReasons + "Overlaps with ${a.courseCode}").distinct()
                    )
                }
            }
        }

        if (coursesByCode.isEmpty() && flaggedSlots.isEmpty()) {
            throw IllegalArgumentException("No valid courses or slots could be parsed from the JSON.")
        }

        TimetableImportResult(
            courses = coursesByCode.values.toList(),
            slots = flaggedSlots,
            suggestedSemesterName = payload.semesterName?.trim()?.takeIf { it.isNotEmpty() },
            sourceType = ImportSourceType.AI_JSON,
            pageCount = 1,
            warnings = warnings
        )
    }

    internal fun extractJsonObject(raw: String): String? {
        var text = raw.trim()
        if (text.isEmpty()) return null

        // Strip markdown code fences if present
        if (text.contains("```")) {
            val fenceStart = text.indexOf("```")
            val afterFirstFence = text.indexOf('\n', fenceStart)
            val fenceEnd = text.lastIndexOf("```")
            if (afterFirstFence != -1 && fenceEnd > afterFirstFence) {
                text = text.substring(afterFirstFence + 1, fenceEnd).trim()
            } else {
                text = text.replace(Regex("```[a-zA-Z]*"), "").replace("```", "").trim()
            }
        }

        val firstBrace = text.indexOf('{')
        val lastBrace = text.lastIndexOf('}')
        if (firstBrace < 0 || lastBrace <= firstBrace) return null

        return text.substring(firstBrace, lastBrace + 1)
            .replace(TRAILING_COMMA_REGEX, "$1")
            .trim()
    }

    internal fun normalizeDay(raw: String): Int? {
        return when (raw.trim().uppercase(Locale.ROOT)) {
            "1", "MON", "MONDAY" -> 1
            "2", "TUE", "TUES", "TUESDAY" -> 2
            "3", "WED", "WEDNESDAY" -> 3
            "4", "THU", "THUR", "THURS", "THURSDAY" -> 4
            "5", "FRI", "FRIDAY" -> 5
            "6", "SAT", "SATURDAY" -> 6
            "7", "SUN", "SUNDAY" -> 7
            else -> null
        }
    }

    internal fun normalizeTimeMinutes(raw: String): Int? {
        val m = TIME_REGEX.matchEntire(raw) ?: return null
        val h = m.groupValues[1].toIntOrNull() ?: return null
        val min = m.groupValues[2].toIntOrNull() ?: return null
        val meridiem = m.groupValues[3]
        if (h !in 0..23 || min !in 0..59) return null
        val adjustedH = when {
            meridiem.equals("pm", ignoreCase = true) && h in 1..11 -> h + 12
            meridiem.equals("am", ignoreCase = true) && h == 12 -> 0
            else -> h
        }
        return adjustedH * 60 + min
    }

    private fun normalizeComponent(raw: String?): String {
        return when (raw?.trim()?.uppercase(Locale.ROOT)) {
            "LAB", "PRACTICAL", "P" -> ComponentType.LAB
            "TUTORIAL", "TUT", "T" -> ComponentType.TUTORIAL
            else -> ComponentType.LECTURE
        }
    }
}
