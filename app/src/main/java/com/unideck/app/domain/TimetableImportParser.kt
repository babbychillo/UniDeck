package com.unideck.app.domain

import com.unideck.app.data.local.ComponentType
import java.util.Locale

data class ImportedTimetableSlot(
    val id: Long,
    val dayOfWeek: Int, // ISO-8601: 1 = Monday .. 7 = Sunday
    val startTime: Int, // Minutes from midnight
    val endTime: Int,   // Minutes from midnight
    val courseCode: String,
    val roomNumber: String = "",
    val componentType: String = ComponentType.LECTURE
)

/**
 * 100% offline parser for CSV template timetable imports and on-device OCR text output.
 */
object TimetableImportParser {

    const val CSV_TEMPLATE_HEADER = "day,start_time,end_time,course_code,room,type"

    fun sampleCsvTemplate(): String = buildString {
        appendLine(CSV_TEMPLATE_HEADER)
        appendLine("Mon,09:00,10:00,CS301,LH-101,LECTURE")
        appendLine("Tue,14:00,16:00,CS302L,Lab-3,LAB")
        appendLine("Wed,11:00,12:00,MA201,Room-204,TUTORIAL")
    }

    fun parseCsv(csvText: String): List<ImportedTimetableSlot> {
        val lines = csvText.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()
        if (lines.isEmpty()) return emptyList()

        val result = mutableListOf<ImportedTimetableSlot>()
        var nextId = 1L
        for (line in lines) {
            if (line.startsWith("#")) continue
            val cols = line.split(",").map { it.trim().trim('"') }
            if (cols.size < 4) continue
            // Skip header row
            if (cols[0].equals("day", ignoreCase = true) || cols[3].equals("course_code", ignoreCase = true)) {
                continue
            }
            val day = parseDayOfWeek(cols[0]) ?: continue
            val start = parseTimeMinutes(cols[1]) ?: continue
            val end = parseTimeMinutes(cols[2]) ?: continue
            if (end <= start) continue
            val code = cols[3].uppercase(Locale.ROOT).take(16)
            if (code.isBlank()) continue
            val room = cols.getOrNull(4).orEmpty().take(24)
            val comp = parseComponentType(cols.getOrNull(5).orEmpty(), code)
            result.add(
                ImportedTimetableSlot(
                    id = nextId++,
                    dayOfWeek = day,
                    startTime = start,
                    endTime = end,
                    courseCode = code,
                    roomNumber = room,
                    componentType = comp
                )
            )
        }
        return result
    }

    private val TIME_RANGE_REGEX = Regex(
        """(\d{1,2}(?::\d{2})?\s*(?:[AaPp][Mm])?)\s*(?:-|–|—|to)\s*(\d{1,2}(?::\d{2})?\s*(?:[AaPp][Mm])?)"""
    )
    private val COURSE_CODE_REGEX = Regex("""\b([A-Z]{2,5}\s*-?\s*\d{2,4}[A-Z]?)\b""")
    private val ROOM_REGEX = Regex("""\b(?:LH|LT|CR|RM|ROOM|LAB)\s*[-:]?\s*[A-Z0-9]+\b""", RegexOption.IGNORE_CASE)

    /**
     * Parses raw on-device OCR text extracted from a timetable photo/screenshot into editable slots.
     * Always intended to be shown in a user-editable review screen before saving.
     */
    fun parseOcrText(rawText: String): List<ImportedTimetableSlot> {
        val lines = rawText.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()
        if (lines.isEmpty()) return emptyList()

        val result = mutableListOf<ImportedTimetableSlot>()
        var currentDay = 1
        var currentStart = 9 * 60
        var currentEnd = 10 * 60
        var nextId = 1L

        for (line in lines) {
            detectDayInLine(line)?.let { currentDay = it }
            val timeMatch = TIME_RANGE_REGEX.find(line)
            if (timeMatch != null) {
                val parsedStart = parseTimeMinutes(timeMatch.groupValues[1])
                val parsedEnd = parseTimeMinutes(timeMatch.groupValues[2])
                if (parsedStart != null && parsedEnd != null && parsedEnd > parsedStart) {
                    currentStart = parsedStart
                    currentEnd = parsedEnd
                }
            }
            val roomMatch = ROOM_REGEX.find(line)
            val room = roomMatch?.value?.trim().orEmpty().take(24)
            val lineWithoutRoom = if (roomMatch != null) line.removeRange(roomMatch.range) else line
            val courseMatches = COURSE_CODE_REGEX.findAll(lineWithoutRoom.uppercase(Locale.ROOT)).toList()
            if (courseMatches.isEmpty()) continue
            for (match in courseMatches) {
                val code = match.groupValues[1].replace(" ", "").take(16)
                val comp = parseComponentType(line, code)
                result.add(
                    ImportedTimetableSlot(
                        id = nextId++,
                        dayOfWeek = currentDay,
                        startTime = currentStart,
                        endTime = currentEnd,
                        courseCode = code,
                        roomNumber = room,
                        componentType = comp
                    )
                )
            }
        }
        return result
    }

    fun parseDayOfWeek(raw: String): Int? = when (raw.trim().lowercase(Locale.ROOT)) {
        "1", "mon", "monday" -> 1
        "2", "tue", "tues", "tuesday" -> 2
        "3", "wed", "wednesday" -> 3
        "4", "thu", "thur", "thurs", "thursday" -> 4
        "5", "fri", "friday" -> 5
        "6", "sat", "saturday" -> 6
        "7", "sun", "sunday" -> 7
        else -> null
    }

    private fun detectDayInLine(line: String): Int? {
        val lower = line.lowercase(Locale.ROOT)
        return when {
            lower.contains("monday") || Regex("""\bmon\b""").containsMatchIn(lower) -> 1
            lower.contains("tuesday") || Regex("""\btue(s)?\b""").containsMatchIn(lower) -> 2
            lower.contains("wednesday") || Regex("""\bwed\b""").containsMatchIn(lower) -> 3
            lower.contains("thursday") || Regex("""\bthu(rs?)?\b""").containsMatchIn(lower) -> 4
            lower.contains("friday") || Regex("""\bfri\b""").containsMatchIn(lower) -> 5
            lower.contains("saturday") || Regex("""\bsat\b""").containsMatchIn(lower) -> 6
            lower.contains("sunday") || Regex("""\bsun\b""").containsMatchIn(lower) -> 7
            else -> null
        }
    }

    fun parseTimeMinutes(raw: String): Int? {
        val cleaned = raw.trim().uppercase(Locale.ROOT)
        val isPm = cleaned.endsWith("PM")
        val isAm = cleaned.endsWith("AM")
        val timePart = cleaned.removeSuffix("AM").removeSuffix("PM").trim()
        val parts = timePart.split(":")
        val hourRaw = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
        if (minute !in 0..59) return null
        val hour = when {
            isPm && hourRaw in 1..11 -> hourRaw + 12
            isAm && hourRaw == 12 -> 0
            hourRaw in 0..23 -> hourRaw
            else -> return null
        }
        return hour * 60 + minute
    }

    fun parseComponentType(hint: String, code: String): String {
        val h = hint.lowercase(Locale.ROOT)
        val c = code.uppercase(Locale.ROOT)
        return when {
            h.contains("lab") || h.contains("practical") || c.endsWith("L") -> ComponentType.LAB
            h.contains("tut") || c.endsWith("T") -> ComponentType.TUTORIAL
            else -> ComponentType.LECTURE
        }
    }

    fun dayShortLabel(dayOfWeek: Int): String = when (dayOfWeek) {
        1 -> "Mon"
        2 -> "Tue"
        3 -> "Wed"
        4 -> "Thu"
        5 -> "Fri"
        6 -> "Sat"
        7 -> "Sun"
        else -> "Mon"
    }
}
