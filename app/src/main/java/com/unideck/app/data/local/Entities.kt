package com.unideck.app.data.local

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.unideck.app.data.prefs.AssessmentComponent
import com.unideck.app.data.prefs.MarkingSchemeDefaults
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object ComponentType {
    const val LECTURE = "LECTURE"
    const val LAB = "LAB"
    const val TUTORIAL = "TUTORIAL"

    val all = listOf(LECTURE, LAB, TUTORIAL)
}

object AttendanceStatus {
    const val PRESENT = "PRESENT"
    const val ABSENT = "ABSENT"
    const val CANCELLED = "CANCELLED"

    private const val LEGACY_DUTY_LEAVE = "DUTY_LEAVE"

    /** Maps any legacy DUTY_LEAVE records in existing Room databases safely to PRESENT. */
    fun normalize(status: String): String =
        if (status.equals(LEGACY_DUTY_LEAVE, ignoreCase = true)) PRESENT else status

    fun isAttended(status: String): Boolean = normalize(status) == PRESENT
}

@Immutable
@Serializable
@Entity(tableName = "semesters")
data class SemesterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val isCurrent: Boolean = false,
    val startDateEpochDay: Long? = null,
    val endDateEpochDay: Long? = null
)

fun SemesterEntity.isDateWithinSemester(epochDay: Long): Boolean {
    val afterStart = startDateEpochDay == null || epochDay >= startDateEpochDay
    val beforeEnd = endDateEpochDay == null || epochDay <= endDateEpochDay
    return afterStart && beforeEnd
}

/**
 * Resolves the live (active-right-now) semester based on today's date:
 * 1. A semester with explicit date bounds covering [todayEpochDay] (preferring isCurrent, else latest).
 * 2. Fallback to the semester marked isCurrent == true.
 * 3. Fallback to the latest semester.
 */
fun List<SemesterEntity>.resolveLiveSemester(
    todayEpochDay: Long = LocalDate.now().toEpochDay()
): SemesterEntity? {
    if (isEmpty()) return null
    val datedMatches = filter { sem ->
        (sem.startDateEpochDay != null || sem.endDateEpochDay != null) &&
            sem.isDateWithinSemester(todayEpochDay)
    }
    if (datedMatches.isNotEmpty()) {
        return datedMatches.firstOrNull { it.isCurrent } ?: datedMatches.last()
    }
    return firstOrNull { it.isCurrent } ?: last()
}

fun SemesterEntity.formatDateRange(): String {
    val s = startDateEpochDay?.let { LocalDate.ofEpochDay(it) }
    val e = endDateEpochDay?.let { LocalDate.ofEpochDay(it) }
    val monthDayFmt = DateTimeFormatter.ofPattern("MMM d")
    val fullFmt = DateTimeFormatter.ofPattern("MMM d, yyyy")
    return when {
        s != null && e != null -> {
            if (s.year == e.year) "${s.format(monthDayFmt)} – ${e.format(fullFmt)}"
            else "${s.format(fullFmt)} – ${e.format(fullFmt)}"
        }
        s != null -> "From ${s.format(fullFmt)}"
        e != null -> "Until ${e.format(fullFmt)}"
        else -> "No dates set"
    }
}

const val DEFAULT_ATTENDANCE_TARGET_PERCENT = 75

@Immutable
@Serializable
@Entity(
    tableName = "courses",
    foreignKeys = [
        ForeignKey(
            entity = SemesterEntity::class,
            parentColumns = ["id"],
            childColumns = ["semesterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("semesterId")]
)
data class CourseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val semesterId: Long,
    val code: String,
    val name: String,
    val shortName: String? = null,
    val professorName: String = "",
    val instructor: String = "",
    val credits: Double = 3.0,
    val isLab: Boolean = false,
    // For Theory (50/50): midSem (/25), quiz1 (/10), quiz2 (/10), assignment (/5), endSem (/50)
    // For Lab (60/40): midSem stores Internal (/60), endSem stores End-Sem (/40)
    val midSem: Float = 0f,
    val quiz1: Float = 0f,
    val quiz2: Float = 0f,
    val assignment: Float = 0f,
    val endSem: Float = 0f,
    val relativeGradingEnabled: Boolean = false,
    val customGradeOverride: String? = null,
    val targetGrade: String? = null,
    val isAudit: Boolean = false,
    val isRelativeGrading: Boolean = false,
    val manualGrade: String? = null,
    val initialAttended: Int = 0,
    val initialTotal: Int = 0,
    val customScoresJson: String = "",
    val customSchemeJson: String = "",
    val midSemExamEpochDay: Long? = null,
    val endSemExamEpochDay: Long? = null,
    val attendanceTargetPercent: Int? = DEFAULT_ATTENDANCE_TARGET_PERCENT,
    val syllabusJson: String? = null
)

/** Resolves a course's attendance goal percentage, defaulting to 75% if unset. */
fun CourseEntity.resolvedAttendanceTarget(): Int =
    (attendanceTargetPercent ?: DEFAULT_ATTENDANCE_TARGET_PERCENT).coerceIn(50, 100)

/**
 * Canonical single source of truth for resolving a course's effective attendance target percentage.
 * Uses the course's explicit target when set (clamped to 50..100); otherwise falls back to
 * [globalTargetPercent] (clamped to 50..100).
 */
fun resolveAttendanceTarget(course: CourseEntity?, globalTargetPercent: Int): Int {
    val safeGlobal = globalTargetPercent.coerceIn(50, 100)
    val explicit = course?.attendanceTargetPercent?.coerceIn(50, 100) ?: return safeGlobal
    // Room v17 defaults unset rows to DEFAULT_ATTENDANCE_TARGET_PERCENT (75), so honor a
    // non-default global threshold when a course still carries only the unmodified default.
    return if (explicit == DEFAULT_ATTENDANCE_TARGET_PERCENT && safeGlobal != DEFAULT_ATTENDANCE_TARGET_PERCENT) {
        safeGlobal
    } else {
        explicit
    }
}

/** Returns the canonical professor name for a course, falling back to legacy [CourseEntity.instructor]. */
fun CourseEntity.canonicalProfessor(): String =
    professorName.trim().ifBlank { instructor.trim() }

/**
 * Resolves the effective professor label for a timetable slot.
 * Prefers an explicit per-slot override when set, otherwise falls back to the course's canonical
 * professor. Also heals legacy split-brain rows where an earlier Edit Course updated only
 * [CourseEntity.professorName] while leaving [CourseEntity.instructor] and matching slot rows stale.
 */
fun resolveSlotProfessor(course: CourseEntity?, slotInstructor: String?): String {
    val cleanSlot = slotInstructor?.trim().orEmpty()
    if (course == null) return cleanSlot
    val canonical = course.canonicalProfessor()
    if (cleanSlot.isEmpty()) return canonical
    val courseProf = course.professorName.trim()
    val courseInst = course.instructor.trim()
    if (courseProf.isNotEmpty() &&
        courseInst.isNotEmpty() &&
        !courseProf.equals(courseInst, ignoreCase = true) &&
        cleanSlot.equals(courseInst, ignoreCase = true)
    ) {
        return courseProf
    }
    return cleanSlot
}

private val courseScoreJson = Json { ignoreUnknownKeys = true }

fun CourseEntity.parseCustomScores(): Map<String, Float> {
    if (customScoresJson.isBlank()) return emptyMap()
    return runCatching { courseScoreJson.decodeFromString<Map<String, Float>>(customScoresJson) }
        .getOrDefault(emptyMap())
}

fun CourseEntity.scoreForComponent(componentId: String): Float {
    val mapped = parseCustomScores()[componentId]
    if (mapped != null) return mapped
    return when (componentId) {
        "mid_sem", "lab_internal" -> midSem
        "quiz_1" -> quiz1
        "quiz_2" -> quiz2
        "assignment" -> assignment
        "end_sem", "lab_end_sem" -> endSem
        else -> 0f
    }
}

fun CourseEntity.withUpdatedComponentScore(componentId: String, score: Float): CourseEntity {
    val updatedMap = parseCustomScores().toMutableMap().apply {
        this[componentId] = score
    }
    val encoded = courseScoreJson.encodeToString(updatedMap)
    return when (componentId) {
        "mid_sem", "lab_internal" -> copy(midSem = score, customScoresJson = encoded)
        "quiz_1" -> copy(quiz1 = score, customScoresJson = encoded)
        "quiz_2" -> copy(quiz2 = score, customScoresJson = encoded)
        "assignment" -> copy(assignment = score, customScoresJson = encoded)
        "end_sem", "lab_end_sem" -> copy(endSem = score, customScoresJson = encoded)
        else -> copy(customScoresJson = encoded)
    }
}

fun CourseEntity.parseCustomScheme(): List<AssessmentComponent>? {
    if (customSchemeJson.isBlank()) return null
    return runCatching {
        courseScoreJson.decodeFromString<List<AssessmentComponent>>(customSchemeJson)
            .filter { it.label.isNotBlank() && it.maxMarks > 0.0 }
            .takeIf { it.isNotEmpty() }
    }.getOrNull()
}

fun CourseEntity.resolvedComponents(
    defaultTheory: List<AssessmentComponent>,
    defaultLab: List<AssessmentComponent>
): List<AssessmentComponent> {
    parseCustomScheme()?.let { return it }
    return (if (isLab) defaultLab else defaultTheory)
        .filter { it.maxMarks > 0.0 }
        .ifEmpty {
            if (isLab) MarkingSchemeDefaults.DEFAULT_LAB_COMPONENTS
            else MarkingSchemeDefaults.DEFAULT_THEORY_COMPONENTS
        }
}

fun CourseEntity.withCustomScheme(components: List<AssessmentComponent>?): CourseEntity {
    if (components == null) return copy(customSchemeJson = "")
    val valid = components
        .filter { it.label.isNotBlank() && it.maxMarks > 0.0 }
        .map { it.copy(label = it.label.trim()) }
    return if (valid.isEmpty()) {
        copy(customSchemeJson = "")
    } else {
        copy(customSchemeJson = courseScoreJson.encodeToString(valid))
    }
}

@Immutable
@Serializable
@Entity(
    tableName = "class_schedules",
    foreignKeys = [
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = SemesterEntity::class,
            parentColumns = ["id"],
            childColumns = ["semesterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("courseId"), Index("semesterId"), Index("dayOfWeek")]
)
data class ClassScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val courseId: Long,
    val semesterId: Long,
    val dayOfWeek: Int, // ISO-8601: 1 = Monday .. 7 = Sunday
    val startTime: Int, // Minutes from midnight, e.g., 9:00 AM = 540
    val endTime: Int,   // Minutes from midnight, e.g., 10:00 AM = 600
    val roomNumber: String = "",
    val instructor: String = "",
    val componentType: String = ComponentType.LECTURE,
    val weight: Int = 1
)

@Immutable
data class SplitSchedulePart(
    val schedule: ClassScheduleEntity,
    val partIndex: Int,
    val partCount: Int,
    val startTime: Int,
    val endTime: Int
)

fun ClassScheduleEntity.splitByWeight(): List<SplitSchedulePart> {
    val partCount = weight.coerceAtLeast(1)
    if (partCount == 1 || endTime <= startTime) {
        return (0 until partCount).map { idx ->
            SplitSchedulePart(
                schedule = this,
                partIndex = idx,
                partCount = partCount,
                startTime = startTime,
                endTime = endTime
            )
        }
    }
    val totalMinutes = endTime - startTime
    val baseMinutes = totalMinutes / partCount
    return (0 until partCount).map { idx ->
        val partStart = startTime + idx * baseMinutes
        val partEnd = if (idx == partCount - 1) endTime else startTime + (idx + 1) * baseMinutes
        SplitSchedulePart(
            schedule = this,
            partIndex = idx,
            partCount = partCount,
            startTime = partStart,
            endTime = partEnd
        )
    }
}

fun matchLogsToDayScheduleParts(
    parts: List<SplitSchedulePart>,
    dayLogs: List<AttendanceLogEntity>
): Map<Pair<Long, Int>, AttendanceLogEntity> {
    if (parts.isEmpty() || dayLogs.isEmpty()) return emptyMap()
    val scheduledLogs = dayLogs.filter { !it.isManualEntry }
    if (scheduledLogs.isEmpty()) return emptyMap()

    val consumedIndices = HashSet<Int>()
    val result = LinkedHashMap<Pair<Long, Int>, AttendanceLogEntity>()

    // Pass 1: Exact time-window match
    for (part in parts) {
        val key = part.schedule.id to part.partIndex
        if (key in result) continue
        val matched = scheduledLogs.withIndex().firstOrNull { (idx, log) ->
            idx !in consumedIndices &&
                log.courseId == part.schedule.courseId &&
                log.componentType.equals(part.schedule.componentType, ignoreCase = true) &&
                log.customStartTime == part.startTime &&
                log.customEndTime == part.endTime
        }
        if (matched != null) {
            consumedIndices.add(matched.index)
            result[key] = matched.value
        }
    }

    // Pass 2: Legacy untimed logs (and single-slot fallback) mapped to Part 1 ONLY
    val slotCountByCourseComp = parts
        .filter { it.partIndex == 0 }
        .groupingBy { it.schedule.courseId to it.schedule.componentType.uppercase() }
        .eachCount()

    for (part in parts) {
        val key = part.schedule.id to part.partIndex
        if (key in result || part.partIndex != 0) continue

        val untimedMatch = scheduledLogs.withIndex().firstOrNull { (idx, log) ->
            idx !in consumedIndices &&
                log.courseId == part.schedule.courseId &&
                log.componentType.equals(part.schedule.componentType, ignoreCase = true) &&
                log.customStartTime == null
        }

        val fallbackMatch = untimedMatch ?: run {
            val slotCount = slotCountByCourseComp[part.schedule.courseId to part.schedule.componentType.uppercase()] ?: 0
            if (part.partCount == 1 && slotCount == 1) {
                scheduledLogs.withIndex().firstOrNull { (idx, log) ->
                    idx !in consumedIndices &&
                        log.courseId == part.schedule.courseId &&
                        log.componentType.equals(part.schedule.componentType, ignoreCase = true)
                }
            } else {
                null
            }
        }

        if (fallbackMatch != null) {
            consumedIndices.add(fallbackMatch.index)
            result[key] = fallbackMatch.value
        }
    }

    return result
}

@Immutable
@Serializable
@Entity(
    tableName = "attendance_logs",
    foreignKeys = [
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("courseId"), Index("dateEpochDay")]
)
data class AttendanceLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val courseId: Long,
    val dateEpochDay: Long,
    val status: String, // PRESENT / ABSENT / CANCELLED / DUTY_LEAVE
    val componentType: String = ComponentType.LECTURE,
    val isManualEntry: Boolean = false,
    val note: String = "",
    val isExtraClass: Boolean = false,
    val customStartTime: Int? = null,
    val customEndTime: Int? = null
)

@Immutable
@Serializable
@Entity(
    tableName = "one_off_classes",
    foreignKeys = [
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = SemesterEntity::class,
            parentColumns = ["id"],
            childColumns = ["semesterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("courseId"), Index("semesterId"), Index("dateEpochDay")]
)
data class OneOffClassEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val courseId: Long,
    val semesterId: Long,
    val dateEpochDay: Long,
    val startTime: Int, // Minutes from midnight
    val endTime: Int,   // Minutes from midnight
    val roomNumber: String = "",
    val instructor: String = "",
    val componentType: String = ComponentType.LECTURE,
    val attendanceLogId: Long? = null,
    val note: String = ""
)

@Immutable
@Serializable
@Entity(
    tableName = "class_notes",
    foreignKeys = [
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("courseId"), Index("dateEpochDay")]
)
data class ClassNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val courseId: Long,
    val dateEpochDay: Long,
    val componentType: String = ComponentType.LECTURE,
    val note: String = ""
)

@Immutable
@Serializable
@Entity(
    tableName = "holidays",
    foreignKeys = [
        ForeignKey(
            entity = SemesterEntity::class,
            parentColumns = ["id"],
            childColumns = ["semesterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("semesterId"), Index("dateEpochDay")]
)
data class HolidayEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val semesterId: Long = 0L,
    val dateEpochDay: Long,
    val name: String = ""
)

@Immutable
data class HolidaySpan(
    val name: String,
    val startEpochDay: Long,
    val endEpochDay: Long
) {
    val dayCount: Int
        get() = (maxOf(startEpochDay, endEpochDay) - minOf(startEpochDay, endEpochDay) + 1L).toInt()

    fun formatSpanLabel(): String {
        val lo = minOf(startEpochDay, endEpochDay)
        val hi = maxOf(startEpochDay, endEpochDay)
        val s = LocalDate.ofEpochDay(lo)
        val e = LocalDate.ofEpochDay(hi)
        val monthDayFmt = DateTimeFormatter.ofPattern("MMM d")
        val fullFmt = DateTimeFormatter.ofPattern("MMM d, yyyy")
        return when {
            lo == hi -> s.format(monthDayFmt)
            s.year == e.year -> "${s.format(monthDayFmt)} – ${e.format(monthDayFmt)} • $dayCount days"
            else -> "${s.format(fullFmt)} – ${e.format(fullFmt)} • $dayCount days"
        }
    }
}

fun List<HolidayEntity>.holidaySpanForEpochDay(epochDay: Long): HolidaySpan? {
    val anchor = firstOrNull { it.dateEpochDay == epochDay } ?: return null
    val targetName = anchor.name.trim()
    val byDay = associateBy { it.dateEpochDay }
    var start = epochDay
    while (true) {
        val prev = byDay[start - 1L] ?: break
        if (!prev.name.trim().equals(targetName, ignoreCase = true)) break
        start--
    }
    var end = epochDay
    while (true) {
        val next = byDay[end + 1L] ?: break
        if (!next.name.trim().equals(targetName, ignoreCase = true)) break
        end++
    }
    return HolidaySpan(
        name = targetName,
        startEpochDay = start,
        endEpochDay = end
    )
}

@Serializable
enum class ExamType(
    val displayLabel: String,
    val shortLabel: String
) {
    MID_SEM("Mid-Sem Exams", "Mid-Sem"),
    END_SEM("End-Sem Exams", "End-Sem"),
    OTHER("Others", "Others");

    companion object {
        fun fromStorage(raw: String?): ExamType {
            val cleaned = raw?.trim().orEmpty()
            return entries.firstOrNull {
                it.name.equals(cleaned, ignoreCase = true) ||
                    it.shortLabel.equals(cleaned, ignoreCase = true) ||
                    it.displayLabel.equals(cleaned, ignoreCase = true)
            } ?: MID_SEM
        }
    }
}

@Immutable
@Serializable
@Entity(
    tableName = "exam_dates",
    foreignKeys = [
        ForeignKey(
            entity = SemesterEntity::class,
            parentColumns = ["id"],
            childColumns = ["semesterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("semesterId"), Index("startDateEpochDay"), Index("endDateEpochDay")]
)
data class ExamDateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val semesterId: Long,
    val startDateEpochDay: Long,
    val endDateEpochDay: Long,
    val type: String = ExamType.MID_SEM.name,
    val label: String = ""
) {
    val examType: ExamType
        get() = ExamType.fromStorage(type)

    val startDate: LocalDate
        get() = LocalDate.ofEpochDay(startDateEpochDay)

    val endDate: LocalDate
        get() = LocalDate.ofEpochDay(endDateEpochDay)
}

fun ExamDateEntity.containsEpochDay(epochDay: Long): Boolean {
    val lo = minOf(startDateEpochDay, endDateEpochDay)
    val hi = maxOf(startDateEpochDay, endDateEpochDay)
    return epochDay in lo..hi
}

fun List<ExamDateEntity>.examForEpochDay(epochDay: Long): ExamDateEntity? =
    firstOrNull { it.containsEpochDay(epochDay) }

fun List<ExamDateEntity>.examsForEpochDay(epochDay: Long): List<ExamDateEntity> =
    filter { it.containsEpochDay(epochDay) }

fun List<ExamDateEntity>.isExamEpochDay(epochDay: Long): Boolean =
    any { it.containsEpochDay(epochDay) }

fun ExamDateEntity.formatDateRange(): String {
    val lo = minOf(startDateEpochDay, endDateEpochDay)
    val hi = maxOf(startDateEpochDay, endDateEpochDay)
    val s = LocalDate.ofEpochDay(lo)
    val e = LocalDate.ofEpochDay(hi)
    val monthDayFmt = DateTimeFormatter.ofPattern("MMM d")
    val fullFmt = DateTimeFormatter.ofPattern("MMM d, yyyy")
    return when {
        lo == hi -> s.format(fullFmt)
        s.year == e.year -> "${s.format(monthDayFmt)} – ${e.format(fullFmt)}"
        else -> "${s.format(fullFmt)} – ${e.format(fullFmt)}"
    }
}

@Immutable
@Serializable
@Entity(
    tableName = "exam_papers",
    foreignKeys = [
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = SemesterEntity::class,
            parentColumns = ["id"],
            childColumns = ["semesterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("courseId"), Index("semesterId")]
)
data class ExamPaperEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val courseId: Long,
    val semesterId: Long,
    val title: String,
    val category: String = "OTHER",
    val yearTag: String = "",
    val maxMarks: Float = 0f,
    val contentJson: String,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Immutable
@Entity(
    tableName = "pyq_files",
    foreignKeys = [
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = SemesterEntity::class,
            parentColumns = ["id"],
            childColumns = ["semesterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("courseId"), Index("semesterId")]
)
data class PyqFileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val courseId: Long,
    val semesterId: Long,
    val label: String,
    val yearTag: String = "",
    val fileName: String,
    val fileType: String = "PDF",
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

