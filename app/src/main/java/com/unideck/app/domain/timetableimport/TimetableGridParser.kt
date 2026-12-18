package com.unideck.app.domain.timetableimport

import android.graphics.RectF
import com.unideck.app.data.local.ComponentType
import com.unideck.app.domain.SubjectNameFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Self-healing coordinate grid parser that converts [TextToken]s from digital PDFs
 * or OCR'd images/scanned PDFs into structured courses and weekly timetable slots.
 */
object TimetableGridParser {

    private data class TimeColumn(
        val startMinutes: Int,
        val endMinutes: Int,
        val centerX: Float,
        val leftBound: Float,
        val rightBound: Float,
        val isNoise: Boolean = false
    )

    private data class DayRow(
        val dayOfWeek: Int,
        val centerY: Float,
        val topBound: Float,
        val bottomBound: Float
    )

    private data class LegendEntry(
        val code: String,
        val title: String,
        val credits: Double,
        val professor: String,
        val isLab: Boolean,
        val needsReview: Boolean,
        val reviewReasons: List<String>
    )

    private val DAY_PATTERNS: List<Pair<Int, Regex>> = listOf(
        1 to Regex("""^(?:mon|monday)\b""", RegexOption.IGNORE_CASE),
        2 to Regex("""^(?:tue|tues|tuesday)\b""", RegexOption.IGNORE_CASE),
        3 to Regex("""^(?:wed|wednesday)\b""", RegexOption.IGNORE_CASE),
        4 to Regex("""^(?:thu|thur|thurs|thursday)\b""", RegexOption.IGNORE_CASE),
        5 to Regex("""^(?:fri|friday)\b""", RegexOption.IGNORE_CASE),
        6 to Regex("""^(?:sat|saturday)\b""", RegexOption.IGNORE_CASE),
        7 to Regex("""^(?:sun|sunday)\b""", RegexOption.IGNORE_CASE)
    )

    private val NOISE_CELL_REGEX = Regex(
        """\b(?:lunch(?:\s*[-–—]\s*break)?|recess|break|tea\s*break)\b""",
        RegexOption.IGNORE_CASE
    )

    // Matches time ranges like 08:00-08.50, 9.00 - 9:50, O8:00–O8:50, 1:00 to 1:50 PM
    private val TIME_RANGE_REGEX = Regex(
        """([0-9OoIlSs]{1,2})\s*[:.;]\s*([0-9OoIlSs]{2})\s*(am|pm)?\s*(?:[-–—~]|to)\s*([0-9OoIlSs]{1,2})\s*[:.;]\s*([0-9OoIlSs]{2})\s*(am|pm)?""",
        RegexOption.IGNORE_CASE
    )

    private val GLOBAL_ROOM_REGEX = Regex(
        """(?:room\s*(?:no\.?|number)?|venue|hall|lecture\s*hall)\s*[:\-]?\s*([A-Z0-9][A-Z0-9\-/]{1,14})""",
        RegexOption.IGNORE_CASE
    )

    private val CELL_ROOM_REGEX = Regex(
        """(?:room\s*(?:no\.?)?|rm|lh|lab|cr|lt)\s*[:\-]?\s*([A-Z0-9][A-Z0-9\-/]{1,12})""",
        RegexOption.IGNORE_CASE
    )

    // Course code like CS201, CS2001, MA101, ECE304, HS 101
    private val COURSE_CODE_REGEX = Regex("""\b([A-Z]{2,5})\s*[-:]?\s*([0-9OoIlSsBbZz]{3,5}[A-Z]?)\b""")

    fun parse(doc: ExtractedDocument): TimetableImportResult {
        if (doc.tokens.isEmpty()) {
            return TimetableImportResult(
                courses = emptyList(),
                slots = emptyList(),
                sourceType = doc.sourceType,
                pageCount = doc.pageCount,
                warnings = listOf("No readable text was detected in the selected file.")
            )
        }

        val warnings = mutableListOf<String>()
        val pages = doc.tokens.groupBy { it.pageIndex }.toSortedMap()

        // Extract global room & legend across all pages first so page 1 slots can use page 2 legend if split.
        val allTokens = doc.tokens
        val globalRoom = extractGlobalRoom(allTokens)
        val legendByCode = parseLegendEntries(allTokens)

        val rawSlots = mutableListOf<ImportedSlotDraft>()
        val courseDraftsByCode = LinkedHashMap<String, ImportedCourseDraft>()

        // Seed course drafts from legend
        for ((code, legend) in legendByCode) {
            val shortName = SubjectNameFormatter.toShortName(legend.title).ifBlank { code }
            courseDraftsByCode[code] = ImportedCourseDraft(
                code = code,
                name = legend.title,
                shortName = shortName,
                credits = legend.credits,
                professorName = legend.professor,
                isLab = legend.isLab,
                included = true,
                needsReview = legend.needsReview,
                reviewReasons = legend.reviewReasons
            )
        }

        for ((_, pageTokens) in pages) {
            val timeColumns = detectTimeColumns(pageTokens)
            val dayRows = detectDayRows(pageTokens, timeColumns)
            if (timeColumns.isEmpty() || dayRows.isEmpty()) continue

            val minHeaderY = timeColumns.minOfOrNull { Float.MAX_VALUE } ?: 0f
            val gridTopY = dayRows.minOf { it.topBound }
            val gridBottomY = dayRows.maxOf { it.bottomBound }
            val firstColLeft = timeColumns.minOf { it.leftBound }

            // Group tokens inside each (DayRow, TimeColumn) cell
            val cellMap = LinkedHashMap<Pair<Int, Int>, MutableList<TextToken>>()
            for (token in pageTokens) {
                val cy = token.bounds.centerY()
                val cx = token.bounds.centerX()
                if (cy < gridTopY || cy > gridBottomY) continue
                if (cx < firstColLeft) continue

                val rowIdx = dayRows.indexOfFirst { cy >= it.topBound && cy <= it.bottomBound }
                val colIdx = timeColumns.indexOfFirst { cx >= it.leftBound && cx <= it.rightBound }
                if (rowIdx < 0 || colIdx < 0) continue

                val col = timeColumns[colIdx]
                if (col.isNoise) continue

                cellMap.getOrPut(rowIdx to colIdx) { mutableListOf() }.add(token)
            }

            // Build slots from populated cells
            for ((key, cellTokens) in cellMap) {
                val (rowIdx, colIdx) = key
                val dayRow = dayRows[rowIdx]
                val timeCol = timeColumns[colIdx]

                val stitched = stitchCellTokens(cellTokens)
                if (stitched.isBlank() || isNoiseText(stitched)) continue

                val parsedSlot = buildSlotFromCell(
                    cellText = stitched,
                    dayOfWeek = dayRow.dayOfWeek,
                    startMinutes = timeCol.startMinutes,
                    endMinutes = timeCol.endMinutes,
                    globalRoom = globalRoom,
                    legendByCode = legendByCode,
                    courseDraftsByCode = courseDraftsByCode
                )
                if (parsedSlot != null) {
                    rawSlots.add(parsedSlot)
                }
            }
        }

        // Merge consecutive identical slots on the same day (e.g., 2-hour labs spanning adjacent columns)
        val mergedSlots = mergeAdjacentIdenticalSlots(rawSlots)

        // Flag overlapping slots on the same day
        val flaggedSlots = flagOverlappingSlots(mergedSlots)

        // Ensure courses used by slots are included; keep legend courses even if 0 slots (user can toggle)
        val finalCourses = courseDraftsByCode.values.toList()
        if (finalCourses.isEmpty() && flaggedSlots.isEmpty()) {
            warnings.add("Could not detect a timetable grid. Try a clearer image or digital PDF.")
        }

        return TimetableImportResult(
            courses = finalCourses,
            slots = flaggedSlots,
            globalRoom = globalRoom,
            sourceType = doc.sourceType,
            pageCount = doc.pageCount,
            warnings = warnings
        )
    }

    private fun detectTimeColumns(tokens: List<TextToken>): List<TimeColumn> {
        // Group tokens by approximate Y-band to find the header row containing the most time ranges
        val candidates = mutableListOf<Pair<TextToken, Pair<Int, Int>>>()
        val noiseHeaderTokens = mutableListOf<TextToken>()

        for (token in tokens) {
            val range = parseTimeRange(token.text)
            if (range != null) {
                candidates.add(token to range)
            } else if (NOISE_CELL_REGEX.containsMatchIn(token.text)) {
                noiseHeaderTokens.add(token)
            }
        }

        if (candidates.isEmpty()) return emptyList()

        // Cluster candidates by Y to pick the main timetable header row
        val headerY = clusterDominantY(candidates.map { it.first })
        val tolerance = max(24f, candidates.map { it.first.bounds.height() }.average().toFloat() * 1.6f)

        val headerTimeCols = candidates
            .filter { abs(it.first.bounds.centerY() - headerY) <= tolerance }
            .sortedBy { it.first.bounds.centerX() }

        if (headerTimeCols.isEmpty()) return emptyList()

        val headerNoiseCols = noiseHeaderTokens
            .filter { abs(it.bounds.centerY() - headerY) <= tolerance }

        data class RawCol(
            val startMin: Int,
            val endMin: Int,
            val centerX: Float,
            val isNoise: Boolean
        )

        val combined = buildList {
            headerTimeCols.forEach { (tok, range) ->
                add(RawCol(range.first, range.second, tok.bounds.centerX(), isNoise = false))
            }
            headerNoiseCols.forEach { tok ->
                add(RawCol(-1, -1, tok.bounds.centerX(), isNoise = true))
            }
        }.sortedBy { it.centerX }

        return combined.mapIndexed { idx, col ->
            val leftBound = if (idx == 0) {
                val halfGap = if (combined.size > 1) (combined[1].centerX - col.centerX) * 0.5f else 60f
                col.centerX - halfGap
            } else {
                (combined[idx - 1].centerX + col.centerX) * 0.5f
            }
            val rightBound = if (idx == combined.lastIndex) {
                val halfGap = if (combined.size > 1) (col.centerX - combined[idx - 1].centerX) * 0.5f else 60f
                col.centerX + halfGap
            } else {
                (col.centerX + combined[idx + 1].centerX) * 0.5f
            }
            TimeColumn(
                startMinutes = col.startMin,
                endMinutes = col.endMin,
                centerX = col.centerX,
                leftBound = leftBound,
                rightBound = rightBound,
                isNoise = col.isNoise
            )
        }
    }

    private fun detectDayRows(tokens: List<TextToken>, timeCols: List<TimeColumn>): List<DayRow> {
        val firstColLeft = timeCols.minOfOrNull { it.leftBound } ?: Float.MAX_VALUE
        val dayMatches = mutableListOf<Pair<Int, TextToken>>()

        for (token in tokens) {
            val cleaned = token.text.trim().trimEnd(':', '.', '-')
            val dayInt = DAY_PATTERNS.firstOrNull { (_, regex) -> regex.containsMatchIn(cleaned) }?.first
            if (dayInt != null && token.bounds.centerX() <= firstColLeft + 20f) {
                dayMatches.add(dayInt to token)
            }
        }

        if (dayMatches.isEmpty()) return emptyList()

        // Deduplicate by dayOfWeek keeping the left-most token
        val uniqueDays = dayMatches
            .groupBy { it.first }
            .mapValues { (_, list) -> list.minBy { it.second.bounds.left }.second }
            .entries
            .sortedBy { it.value.bounds.centerY() }

        return uniqueDays.mapIndexed { idx, (dayInt, tok) ->
            val cy = tok.bounds.centerY()
            val topBound = if (idx == 0) {
                val halfGap = if (uniqueDays.size > 1) (uniqueDays[1].value.bounds.centerY() - cy) * 0.5f else 40f
                cy - halfGap
            } else {
                (uniqueDays[idx - 1].value.bounds.centerY() + cy) * 0.5f
            }
            val bottomBound = if (idx == uniqueDays.lastIndex) {
                val halfGap = if (uniqueDays.size > 1) (cy - uniqueDays[idx - 1].value.bounds.centerY()) * 0.5f else 40f
                cy + halfGap
            } else {
                (cy + uniqueDays[idx + 1].value.bounds.centerY()) * 0.5f
            }
            DayRow(
                dayOfWeek = dayInt,
                centerY = cy,
                topBound = topBound,
                bottomBound = bottomBound
            )
        }
    }

    private fun clusterDominantY(tokens: List<TextToken>): Float {
        if (tokens.isEmpty()) return 0f
        var bestY = tokens.first().bounds.centerY()
        var bestCount = 0
        for (t in tokens) {
            val y = t.bounds.centerY()
            val count = tokens.count { abs(it.bounds.centerY() - y) <= 22f }
            if (count > bestCount) {
                bestCount = count
                bestY = y
            }
        }
        return bestY
    }

    private fun stitchCellTokens(tokens: List<TextToken>): String {
        val sorted = tokens.sortedWith(compareBy<TextToken> { it.bounds.top }.thenBy { it.bounds.left })
        return sorted.joinToString(" ") { it.text.trim() }.replace(Regex("""\s+"""), " ").trim()
    }

    private fun isNoiseText(text: String): Boolean {
        val cleaned = text.trim()
        return NOISE_CELL_REGEX.matches(cleaned) ||
            (NOISE_CELL_REGEX.containsMatchIn(cleaned) && cleaned.length <= 16)
    }

    internal fun parseTimeRange(raw: String): Pair<Int, Int>? {
        val m = TIME_RANGE_REGEX.find(raw) ?: return null
        val sh = parseOcrInt(m.groupValues[1]) ?: return null
        val sm = parseOcrInt(m.groupValues[2]) ?: return null
        val sMeridiem = m.groupValues[3]
        val eh = parseOcrInt(m.groupValues[4]) ?: return null
        val em = parseOcrInt(m.groupValues[5]) ?: return null
        val eMeridiem = m.groupValues[6]

        val startMin = normalizeToMinutes(sh, sm, sMeridiem) ?: return null
        var endMin = normalizeToMinutes(eh, em, eMeridiem.ifBlank { sMeridiem }) ?: return null
        if (endMin <= startMin && eh in 1..11 && eMeridiem.isBlank()) {
            endMin = (eh + 12) * 60 + em
        }
        if (startMin !in 0..(23 * 60 + 59) || endMin !in 1..(24 * 60) || endMin <= startMin) return null
        return startMin to endMin
    }

    private fun parseOcrInt(raw: String): Int? {
        val fixed = raw
            .replace('O', '0').replace('o', '0')
            .replace('I', '1').replace('l', '1')
            .replace('S', '5').replace('s', '5')
        return fixed.toIntOrNull()
    }

    private fun normalizeToMinutes(hour: Int, minute: Int, meridiem: String): Int? {
        if (minute !in 0..59 || hour !in 0..23) return null
        val adjustedHour = when {
            meridiem.equals("pm", ignoreCase = true) && hour in 1..11 -> hour + 12
            meridiem.equals("am", ignoreCase = true) && hour == 12 -> 0
            meridiem.isBlank() && hour in 1..6 -> hour + 12 // Afternoon college hours (1:00..6:59)
            else -> hour
        }
        return adjustedHour * 60 + minute
    }

    private fun extractGlobalRoom(tokens: List<TextToken>): String? {
        // Group into approximate lines to catch "Room No. FR1"
        val lines = groupTokensIntoLines(tokens)
        for (line in lines.take(15)) {
            val match = GLOBAL_ROOM_REGEX.find(line)
            if (match != null) {
                return match.groupValues[1].trim()
            }
        }
        return null
    }

    private fun parseLegendEntries(tokens: List<TextToken>): Map<String, LegendEntry> {
        val lines = groupTokensIntoLines(tokens)
        val result = LinkedHashMap<String, LegendEntry>()

        for (line in lines) {
            // Skip lines that look like time headers
            if (TIME_RANGE_REGEX.containsMatchIn(line)) continue
            val codeMatch = COURSE_CODE_REGEX.find(line) ?: continue
            val rawCode = normalizeCourseCode(codeMatch.groupValues[1], codeMatch.groupValues[2])
            if (rawCode.length < 4) continue

            val afterCode = line.substring(codeMatch.range.last + 1).trim()
                .trimStart('-', ':', '–', '—', '|', ')')
                .trim()
            if (afterCode.length < 3) continue

            // Extract professor if present (Dr./Prof./Mr./Ms. ...)
            val profMatch = Regex("""\b((?:Dr|Prof|Mr|Ms|Mrs)\.?\s+[A-Za-z][A-Za-z.\s]{2,30})""").find(afterCode)
            val professor = profMatch?.groupValues?.get(1)?.trim().orEmpty()

            var titlePart = afterCode
            if (profMatch != null) {
                titlePart = titlePart.replace(profMatch.value, " ")
            }

            // Extract credits if present (explicit "4 Cr", trailing "4.0", or standalone "4.0" after removing professor)
            val creditsMatch = Regex("""(?:credits?|cr\.?)\s*[:\-]?\s*(\d+(?:\.\d+)?)|\b(\d(?:\.\d)?)\s*(?:credits?|cr\.?)\b""", RegexOption.IGNORE_CASE)
                .find(titlePart)
            val trailingNumberMatch = Regex("""\s+(\d(?:\.\d)?)\s*$""").find(titlePart)
            val credits = creditsMatch?.let {
                (it.groupValues[1].ifBlank { it.groupValues[2] }).toDoubleOrNull()
            } ?: trailingNumberMatch?.groupValues?.get(1)?.toDoubleOrNull() ?: 3.0

            if (creditsMatch != null) {
                titlePart = titlePart.replace(creditsMatch.value, " ")
            } else if (trailingNumberMatch != null) {
                titlePart = titlePart.removeRange(trailingNumberMatch.range)
            }
            titlePart = titlePart
                .replace(Regex("""\b\d-\d-\d(?:-\d)?\b"""), " ") // L-T-P-C notation
                .replace(Regex("""\s+"""), " ")
                .trim(' ', '-', ':', '|', ',', ';')

            if (titlePart.length < 3) continue

            val isLab = titlePart.contains("lab", ignoreCase = true) ||
                titlePart.contains("practical", ignoreCase = true) ||
                titlePart.contains("workshop", ignoreCase = true)

            val reasons = mutableListOf<String>()
            if (credits == 0.0) {
                reasons.add("0-credit course detected")
            }

            result[rawCode] = LegendEntry(
                code = rawCode,
                title = titlePart,
                credits = credits,
                professor = professor,
                isLab = isLab,
                needsReview = reasons.isNotEmpty(),
                reviewReasons = reasons
            )
        }
        return result
    }

    private fun groupTokensIntoLines(tokens: List<TextToken>): List<String> {
        if (tokens.isEmpty()) return emptyList()
        val sorted = tokens.sortedWith(compareBy<TextToken> { it.pageIndex }.thenBy { it.bounds.centerY() }.thenBy { it.bounds.left })
        val lines = mutableListOf<MutableList<TextToken>>()
        for (tok in sorted) {
            val lastLine = lines.lastOrNull()
            if (lastLine != null &&
                lastLine.first().pageIndex == tok.pageIndex &&
                abs(lastLine.first().bounds.centerY() - tok.bounds.centerY()) <= max(10f, tok.bounds.height() * 0.6f)
            ) {
                lastLine.add(tok)
            } else {
                lines.add(mutableListOf(tok))
            }
        }
        return lines.map { line ->
            line.sortedBy { it.bounds.left }.joinToString(" ") { it.text.trim() }
        }
    }

    private fun buildSlotFromCell(
        cellText: String,
        dayOfWeek: Int,
        startMinutes: Int,
        endMinutes: Int,
        globalRoom: String?,
        legendByCode: Map<String, LegendEntry>,
        courseDraftsByCode: MutableMap<String, ImportedCourseDraft>
    ): ImportedSlotDraft? {
        val reviewReasons = mutableListOf<String>()

        val codeMatch = COURSE_CODE_REGEX.find(cellText)
        val rawExtractedCode = codeMatch?.let {
            normalizeCourseCode(it.groupValues[1], it.groupValues[2])
        }

        // Self-healing code resolution against legend
        var resolvedCode = rawExtractedCode
        if (rawExtractedCode != null && rawExtractedCode !in legendByCode && legendByCode.isNotEmpty()) {
            val fuzzyMatch = findFuzzyCodeMatch(rawExtractedCode, legendByCode.keys)
            if (fuzzyMatch != null) {
                resolvedCode = fuzzyMatch
                reviewReasons.add("OCR code healed ($rawExtractedCode → $fuzzyMatch)")
            } else {
                reviewReasons.add("Course code $rawExtractedCode not in legend")
            }
        } else if (rawExtractedCode == null) {
            reviewReasons.add("No course code detected in cell")
        }

        val cellRoom = CELL_ROOM_REGEX.find(cellText)?.groupValues?.get(1)?.trim()
        val roomNumber = cellRoom ?: globalRoom.orEmpty()

        val componentType = when {
            cellText.contains("lab", ignoreCase = true) ||
                cellText.contains("practical", ignoreCase = true) ||
                cellText.contains("(P)", ignoreCase = true) -> ComponentType.LAB
            cellText.contains("tut", ignoreCase = true) ||
                cellText.contains("(T)", ignoreCase = true) -> ComponentType.TUTORIAL
            else -> ComponentType.LECTURE
        }

        val finalCode = resolvedCode ?: cellText.take(10).uppercase(Locale.ROOT).replace(Regex("""\s+"""), "")
        val legend = resolvedCode?.let { legendByCode[it] }

        // Anchor to legend's clean title if available so short-name typos (e.g. IIBA vs ItBA) are overridden
        val courseDraft = courseDraftsByCode.getOrPut(finalCode) {
            val fallbackName = cellText
                .let { if (codeMatch != null) it.replace(codeMatch.value, "") else it }
                .let { if (cellRoom != null) it.replace(cellRoom, "") else it }
                .replace(Regex("""\b(?:lab|tut|tutorial|lecture)\b""", RegexOption.IGNORE_CASE), "")
                .replace(Regex("""\s+"""), " ")
                .trim(' ', '-', ':', '(', ')')
                .ifBlank { finalCode }
            val cleanTitle = legend?.title ?: fallbackName
            val shortName = SubjectNameFormatter.toShortName(cleanTitle).ifBlank { finalCode }
            ImportedCourseDraft(
                code = finalCode,
                name = cleanTitle,
                shortName = shortName,
                credits = legend?.credits ?: 3.0,
                professorName = legend?.professor.orEmpty(),
                isLab = legend?.isLab ?: (componentType == ComponentType.LAB),
                included = true,
                needsReview = legend == null && legendByCode.isNotEmpty(),
                reviewReasons = if (legend == null && legendByCode.isNotEmpty()) {
                    listOf("Not found in course legend")
                } else {
                    emptyList()
                }
            )
        }

        return ImportedSlotDraft(
            courseDraftId = courseDraft.id,
            courseCode = courseDraft.code,
            courseName = courseDraft.name,
            dayOfWeek = dayOfWeek,
            startTime = startMinutes,
            endTime = endMinutes,
            roomNumber = roomNumber,
            componentType = if (courseDraft.isLab && componentType == ComponentType.LECTURE) {
                ComponentType.LAB
            } else {
                componentType
            },
            needsReview = reviewReasons.isNotEmpty() || courseDraft.needsReview,
            reviewReasons = reviewReasons.distinct()
        )
    }

    internal fun normalizeCourseCode(alphaPrefix: String, numericSuffix: String): String {
        val cleanPrefix = alphaPrefix.uppercase(Locale.ROOT)
            .replace('0', 'O')
            .replace('1', 'I')
            .replace('5', 'S')
        val cleanDigits = numericSuffix.uppercase(Locale.ROOT)
            .replace('O', '0')
            .replace('I', '1')
            .replace('L', '1')
            .replace('S', '5')
            .replace('B', '8')
            .replace('Z', '2')
        return "$cleanPrefix$cleanDigits"
    }

    internal fun findFuzzyCodeMatch(candidate: String, knownCodes: Set<String>): String? {
        if (candidate in knownCodes) return candidate
        var bestMatch: String? = null
        var bestDist = Int.MAX_VALUE
        for (known in knownCodes) {
            if (abs(known.length - candidate.length) > 1) continue
            val dist = levenshteinDistance(candidate, known)
            if (dist <= 1 && dist < bestDist) {
                bestDist = dist
                bestMatch = known
            }
        }
        return bestMatch
    }

    private fun levenshteinDistance(a: String, b: String): Int {
        val dp = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..b.length) {
                val temp = dp[j]
                dp[j] = if (a[i - 1] == b[j - 1]) {
                    prev
                } else {
                    1 + min(prev, min(dp[j], dp[j - 1]))
                }
                prev = temp
            }
        }
        return dp[b.length]
    }

    private fun mergeAdjacentIdenticalSlots(slots: List<ImportedSlotDraft>): List<ImportedSlotDraft> {
        if (slots.size <= 1) return slots
        val sorted = slots.sortedWith(compareBy<ImportedSlotDraft> { it.dayOfWeek }.thenBy { it.startTime })
        val merged = mutableListOf<ImportedSlotDraft>()
        for (slot in sorted) {
            val prev = merged.lastOrNull()
            if (prev != null &&
                prev.dayOfWeek == slot.dayOfWeek &&
                prev.courseDraftId == slot.courseDraftId &&
                prev.componentType == slot.componentType &&
                slot.startTime - prev.endTime in 0..15
            ) {
                merged[merged.lastIndex] = prev.copy(
                    endTime = max(prev.endTime, slot.endTime),
                    roomNumber = prev.roomNumber.ifBlank { slot.roomNumber },
                    needsReview = prev.needsReview || slot.needsReview,
                    reviewReasons = (prev.reviewReasons + slot.reviewReasons).distinct()
                )
            } else {
                merged.add(slot)
            }
        }
        return merged
    }

    private fun flagOverlappingSlots(slots: List<ImportedSlotDraft>): List<ImportedSlotDraft> {
        if (slots.size <= 1) return slots
        val result = slots.toMutableList()
        for (i in result.indices) {
            for (j in i + 1 until result.size) {
                val a = result[i]
                val b = result[j]
                if (a.dayOfWeek == b.dayOfWeek && a.startTime < b.endTime && b.startTime < a.endTime) {
                    result[i] = a.copy(
                        needsReview = true,
                        reviewReasons = (a.reviewReasons + "Overlaps with ${b.courseCode}").distinct()
                    )
                    result[j] = b.copy(
                        needsReview = true,
                        reviewReasons = (b.reviewReasons + "Overlaps with ${a.courseCode}").distinct()
                    )
                }
            }
        }
        return result
    }
}
