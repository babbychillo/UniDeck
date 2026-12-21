package com.unideck.app.backup

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import androidx.documentfile.provider.DocumentFile
import androidx.room.withTransaction
import com.unideck.app.BuildConfig
import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.BackupMergeResult
import com.unideck.app.data.local.ClassNoteEntity
import com.unideck.app.data.local.ClassScheduleEntity
import com.unideck.app.data.local.ComponentType
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.DEFAULT_ATTENDANCE_TARGET_PERCENT
import com.unideck.app.data.local.ExamDateEntity
import com.unideck.app.data.local.ExamPaperEntity
import com.unideck.app.data.local.ExamType
import com.unideck.app.data.local.HolidayEntity
import com.unideck.app.data.local.MultiSharedSemesterImportResult
import com.unideck.app.data.local.OneOffClassEntity
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.data.local.SharedSemesterImportItem
import com.unideck.app.data.local.SharedSemesterImportResult
import com.unideck.app.data.local.UniDeckDao
import com.unideck.app.data.local.UniDeckDatabase
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.data.prefs.UserPreferencesRepository
import com.unideck.app.domain.SyllabusCodec
import com.unideck.app.domain.SyllabusExamTag
import com.unideck.app.domain.SyllabusMasteryState
import com.unideck.app.domain.SyllabusModule
import com.unideck.app.domain.SyllabusTopic
import com.unideck.app.domain.parseSyllabus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Serializable
data class UniDeckBackupPayload(
    val version: Int = 7,
    val appVersion: String = BuildConfig.VERSION_NAME,
    val exportedAtEpochMs: Long = System.currentTimeMillis(),
    val semesters: List<SemesterEntity>,
    val courses: List<CourseEntity>,
    val schedules: List<ClassScheduleEntity>,
    val attendanceLogs: List<AttendanceLogEntity>,
    val oneOffClasses: List<OneOffClassEntity> = emptyList(),
    val classNotes: List<ClassNoteEntity> = emptyList(),
    val holidays: List<HolidayEntity> = emptyList(),
    val examDates: List<ExamDateEntity> = emptyList(),
    val examPapers: List<ExamPaperEntity> = emptyList(),
    val preferences: UserPreferences
)

/**
 * Strictly zero-personal-data single-semester share payload (`"type": "TIMETABLE_SHARE"`).
 * Excludes attendance logs, marks/scores, GPA history, themes, app icons, and all DataStore preferences.
 */
@Serializable
data class SharedSemesterMeta(
    val name: String,
    val startDateEpochDay: Long? = null,
    val endDateEpochDay: Long? = null
)

@Serializable
data class SharedSyllabusTopic(
    val id: String,
    val text: String
)

@Serializable
data class SharedSyllabusModule(
    val id: String,
    val title: String,
    val examTags: List<String> = emptyList(),
    val examTag: String? = null,
    val note: String? = null,
    val topics: List<SharedSyllabusTopic> = emptyList()
)

@Serializable
data class SharedCourseItem(
    val localId: Long,
    val code: String,
    val name: String,
    val shortName: String? = null,
    val credits: Double = 3.0,
    val professorName: String = "",
    val instructor: String = "",
    val isLab: Boolean = false,
    val syllabusModules: List<SharedSyllabusModule> = emptyList()
)

@Serializable
data class SharedTimetableSlot(
    val courseLocalId: Long,
    val dayOfWeek: Int,
    val startTime: Int,
    val endTime: Int,
    val roomNumber: String = "",
    val instructor: String = "",
    val componentType: String = ComponentType.LECTURE,
    val weight: Int = 1
)

@Serializable
data class SharedExamDateItem(
    val startDateEpochDay: Long,
    val endDateEpochDay: Long,
    val type: String = ExamType.MID_SEM.name,
    val label: String = ""
)

@Serializable
data class SharedOneOffClassItem(
    val courseLocalId: Long,
    val dateEpochDay: Long,
    val startTime: Int,
    val endTime: Int,
    val roomNumber: String = "",
    val instructor: String = "",
    val componentType: String = ComponentType.LECTURE,
    val note: String = ""
)

@Serializable
data class SharedHolidayItem(
    val dateEpochDay: Long,
    val name: String = ""
)

@Serializable
data class SharedTimetablePayload(
    val type: String = BackupManager.TYPE_TIMETABLE_SHARE,
    val version: Int = 2,
    val appVersion: String = BuildConfig.VERSION_NAME,
    val exportedAtEpochMs: Long = System.currentTimeMillis(),
    val semester: SharedSemesterMeta,
    val courses: List<SharedCourseItem>,
    val schedules: List<SharedTimetableSlot>,
    val examDates: List<SharedExamDateItem> = emptyList(),
    val holidays: List<SharedHolidayItem> = emptyList()
)

@Serializable
data class SharedSemesterBundle(
    val semester: SharedSemesterMeta,
    val courses: List<SharedCourseItem> = emptyList(),
    val schedules: List<SharedTimetableSlot> = emptyList(),
    val examDates: List<SharedExamDateItem> = emptyList(),
    val oneOffClasses: List<SharedOneOffClassItem> = emptyList(),
    val holidays: List<SharedHolidayItem> = emptyList()
) {
    val courseCount: Int get() = courses.size
    val slotCount: Int get() = schedules.size
    val examDateCount: Int get() = examDates.size
    val oneOffCount: Int get() = oneOffClasses.size
    val holidayCount: Int get() = holidays.size
    val syllabusCount: Int get() = courses.count { it.syllabusModules.isNotEmpty() }
}

/**
 * Zero-personal-data multi-semester share bundle (`"type": "TIMETABLE_SHARE"`, `"schemaVersion": 3`).
 * Preserves each semester as its own ordered partition with no cross-semester ID flattening.
 */
@Serializable
data class SharedMultiTimetablePayload(
    val type: String = BackupManager.TYPE_TIMETABLE_SHARE,
    val version: Int = BackupManager.SCHEMA_VERSION_MULTI_TIMETABLE_SHARE,
    val schemaVersion: Int = BackupManager.SCHEMA_VERSION_MULTI_TIMETABLE_SHARE,
    val appVersion: String = BuildConfig.VERSION_NAME,
    val exportedAtEpochMs: Long = System.currentTimeMillis(),
    val bundleLabel: String = "",
    val semesters: List<SharedSemesterBundle>
)

data class SharedTimetableExportFile(
    val fileName: String,
    val semesterName: String,
    val contentUri: Uri,
    val courseCount: Int,
    val slotCount: Int,
    val examDateCount: Int = 0,
    val syllabusCount: Int = 0,
    val semesterCount: Int = 1,
    val oneOffCount: Int = 0,
    val holidayCount: Int = 0
)

enum class ImportMode {
    MERGE,
    REPLACE_ALL
}

/**
 * Validated incoming `.unideck` / `.json` payload ready for user confirmation.
 */
sealed interface PendingBackupImport {
    val displayName: String?

    data class FullBackup(
        val payload: UniDeckBackupPayload,
        override val displayName: String? = null
    ) : PendingBackupImport {
        val semesterCount: Int get() = payload.semesters.size
        val courseCount: Int get() = payload.courses.size
        val scheduleCount: Int get() = payload.schedules.size
        val attendanceLogCount: Int get() = payload.attendanceLogs.size
    }

    data class TimetableShare(
        val payload: SharedTimetablePayload,
        override val displayName: String? = null
    ) : PendingBackupImport {
        val semesterName: String get() = payload.semester.name
        val courseCount: Int get() = payload.courses.size
        val slotCount: Int get() = payload.schedules.size
        val examDateCount: Int get() = payload.examDates.size
        val holidayCount: Int get() = payload.holidays.size
        val syllabusCount: Int get() = payload.courses.count { it.syllabusModules.isNotEmpty() }
    }

    data class MultiTimetableShare(
        val payload: SharedMultiTimetablePayload,
        override val displayName: String? = null
    ) : PendingBackupImport {
        val bundleLabel: String
            get() = payload.bundleLabel.ifBlank { "${payload.semesters.size} Semesters" }
        val semesterCount: Int get() = payload.semesters.size
        val courseCount: Int get() = payload.semesters.sumOf { it.courseCount }
        val slotCount: Int get() = payload.semesters.sumOf { it.slotCount }
        val examDateCount: Int get() = payload.semesters.sumOf { it.examDateCount }
        val oneOffCount: Int get() = payload.semesters.sumOf { it.oneOffCount }
        val holidayCount: Int get() = payload.semesters.sumOf { it.holidayCount }
        val syllabusCount: Int get() = payload.semesters.sumOf { it.syllabusCount }
    }
}

/**
 * 100% offline JSON Backup & Restore engine supporting `.unideck` & `.json` SAF files,
 * zero-personal-data single-semester timetable sharing, direct open / share intents,
 * and rolling 3-day local backups.
 */
class BackupManager(
    private val context: Context,
    private val dao: UniDeckDao,
    private val preferences: UserPreferencesRepository,
    private val db: UniDeckDatabase = UniDeckDatabase.getInstance(context)
) {
    suspend fun generateBackupJson(): String = withContext(Dispatchers.IO) {
        val payload = UniDeckBackupPayload(
            version = 6,
            exportedAtEpochMs = System.currentTimeMillis(),
            semesters = dao.getAllSemestersSync(),
            courses = dao.getAllCoursesSync(),
            schedules = dao.getAllSchedulesSync(),
            attendanceLogs = dao.getAllAttendanceLogsSync(),
            oneOffClasses = dao.getAllOneOffClassesSync(),
            classNotes = dao.getAllClassNotesSync(),
            holidays = dao.getAllHolidaysSync(),
            examDates = dao.getAllExamDatesSync(),
            examPapers = dao.getAllExamPapersSync(),
            preferences = preferences.getPreferencesSync()
        )
        json.encodeToString(payload)
    }

    suspend fun exportBackupToUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val serialized = generateBackupJson()
            context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                out.write(serialized.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(serialized.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("Could not open destination file")
        }
    }

    private sealed interface BuiltSharedExport {
        val displayLabel: String
        val serialized: String
        val semesterCount: Int
        val courseCount: Int
        val slotCount: Int
        val examDateCount: Int
        val oneOffCount: Int
        val holidayCount: Int
        val syllabusCount: Int

        data class Single(val payload: SharedTimetablePayload) : BuiltSharedExport {
            override val displayLabel: String get() = payload.semester.name
            override val serialized: String get() = encodeSharedTimetableJson(payload)
            override val semesterCount: Int get() = 1
            override val courseCount: Int get() = payload.courses.size
            override val slotCount: Int get() = payload.schedules.size
            override val examDateCount: Int get() = payload.examDates.size
            override val oneOffCount: Int get() = 0
            override val holidayCount: Int get() = payload.holidays.size
            override val syllabusCount: Int get() = payload.courses.count { it.syllabusModules.isNotEmpty() }
        }

        data class Multi(val payload: SharedMultiTimetablePayload) : BuiltSharedExport {
            override val displayLabel: String
                get() = payload.bundleLabel.ifBlank { "${payload.semesters.size} Semesters" }
            override val serialized: String get() = encodeSharedMultiTimetableJson(payload)
            override val semesterCount: Int get() = payload.semesters.size
            override val courseCount: Int get() = payload.semesters.sumOf { it.courseCount }
            override val slotCount: Int get() = payload.semesters.sumOf { it.slotCount }
            override val examDateCount: Int get() = payload.semesters.sumOf { it.examDateCount }
            override val oneOffCount: Int get() = payload.semesters.sumOf { it.oneOffCount }
            override val holidayCount: Int get() = payload.semesters.sumOf { it.holidayCount }
            override val syllabusCount: Int get() = payload.semesters.sumOf { it.syllabusCount }
        }
    }

    private suspend fun buildExportForSemesters(
        semesterIds: List<Long>? = null,
        includeSyllabi: Boolean = true
    ): BuiltSharedExport {
        val allSemesters = dao.getAllSemestersSync()
        val allHolidays = dao.getAllHolidaysSync()
        val targetSemesters = if (!semesterIds.isNullOrEmpty()) {
            val idSet = semesterIds.toSet()
            allSemesters.filter { it.id in idSet }
        } else {
            listOfNotNull(dao.getCurrentSemesterSync() ?: allSemesters.firstOrNull())
        }
        require(targetSemesters.isNotEmpty()) { "No semester available to share" }

        return if (targetSemesters.size == 1) {
            val sem = targetSemesters.first()
            BuiltSharedExport.Single(
                buildSharedTimetablePayload(
                    semester = sem,
                    courses = dao.getCoursesBySemesterSync(sem.id),
                    schedules = dao.getSchedulesBySemesterSync(sem.id),
                    examDates = dao.getExamDatesBySemesterSync(sem.id),
                    holidays = allHolidays,
                    includeSyllabi = includeSyllabi
                )
            )
        } else {
            val label = if (targetSemesters.size == allSemesters.size) {
                "All Semesters (${targetSemesters.size})"
            } else {
                "${targetSemesters.size} Semesters"
            }
            val bundles = targetSemesters.map { sem ->
                buildSharedSemesterBundle(
                    semester = sem,
                    courses = dao.getCoursesBySemesterSync(sem.id),
                    schedules = dao.getSchedulesBySemesterSync(sem.id),
                    examDates = dao.getExamDatesBySemesterSync(sem.id),
                    oneOffClasses = dao.getOneOffClassesBySemesterSync(sem.id),
                    holidays = allHolidays,
                    includeSyllabi = includeSyllabi
                )
            }
            BuiltSharedExport.Multi(
                SharedMultiTimetablePayload(
                    type = TYPE_TIMETABLE_SHARE,
                    version = SCHEMA_VERSION_MULTI_TIMETABLE_SHARE,
                    schemaVersion = SCHEMA_VERSION_MULTI_TIMETABLE_SHARE,
                    exportedAtEpochMs = System.currentTimeMillis(),
                    bundleLabel = label,
                    semesters = bundles
                )
            )
        }
    }

    /**
     * Creates a temporary `.unideck` file in app cache containing either a single semester's
     * zero-personal-data share payload or a multi-semester ordered bundle with zero cross-semester
     * ID flattening.
     */
    suspend fun createSharedTimetableFile(
        semesterIds: List<Long>? = null,
        includeSyllabi: Boolean = true
    ): Result<SharedTimetableExportFile> = withContext(Dispatchers.IO) {
        runCatching {
            val export = buildExportForSemesters(semesterIds, includeSyllabi)

            val shareDir = File(context.cacheDir, SHARED_TIMETABLES_CACHE_DIR).apply {
                if (!exists()) mkdirs()
            }
            // Clean up any stale temporary share files before writing the fresh export
            shareDir.listFiles()?.forEach { oldFile ->
                if (oldFile.isFile && oldFile.name.endsWith(".$EXTENSION_UNIDECK")) {
                    runCatching { oldFile.delete() }
                }
            }

            val displayLabel = export.displayLabel
            val fileName = sharedTimetableFileName(displayLabel)
            val targetFile = File(shareDir, fileName)
            targetFile.writeText(export.serialized, Charsets.UTF_8)

            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                targetFile
            )
            SharedTimetableExportFile(
                fileName = fileName,
                semesterName = displayLabel,
                contentUri = contentUri,
                courseCount = export.courseCount,
                slotCount = export.slotCount,
                examDateCount = export.examDateCount,
                syllabusCount = export.syllabusCount,
                semesterCount = export.semesterCount,
                oneOffCount = export.oneOffCount,
                holidayCount = export.holidayCount
            )
        }
    }

    /**
     * Reads an incoming `content://` or `file://` URI safely (with a strict size limit)
     * and validates it against either UniDeck's full backup schema or `TIMETABLE_SHARE` schema.
     */
    suspend fun inspectBackupUri(uri: Uri): Result<PendingBackupImport> = withContext(Dispatchers.IO) {
        runCatching {
            val scheme = uri.scheme?.lowercase()
            require(scheme == "content" || scheme == "file") {
                "Unsupported backup URI scheme"
            }
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { input ->
                readBoundedBytes(input, MAX_BACKUP_BYTES)
            } ?: error("Could not read backup file")
            val rawText = rawBytes.toString(Charsets.UTF_8)
            val displayName = resolveFileDisplayName(context, uri)
            when (val parsed = parseAndValidateImportJson(rawText).getOrThrow()) {
                is PendingBackupImport.FullBackup -> parsed.copy(displayName = displayName)
                is PendingBackupImport.TimetableShare -> parsed.copy(displayName = displayName)
                is PendingBackupImport.MultiTimetableShare -> parsed.copy(displayName = displayName)
            }
        }
    }

    /**
     * Imports a validated full backup payload into Room and DataStore using the chosen [ImportMode].
     */
    suspend fun importBackupPayload(
        payload: UniDeckBackupPayload,
        mode: ImportMode = ImportMode.MERGE
    ): Result<BackupMergeResult> = withContext(Dispatchers.IO) {
        runCatching {
            val result = db.withTransaction {
                when (mode) {
                    ImportMode.REPLACE_ALL -> replaceAllInTransaction(payload)
                    ImportMode.MERGE -> mergeInTransaction(payload)
                }
            }
            if (mode == ImportMode.REPLACE_ALL) {
                val remappedPrefs = payload.preferences.copy(
                    completedSemesterIds = payload.preferences.completedSemesterIds
                        .mapNotNull { result.semesterIdMap[it] }
                        .toSet(),
                    academicNotes = payload.preferences.academicNotes.map { note ->
                        note.copy(
                            semesterId = if (note.semesterId == 0L) 0L else (result.semesterIdMap[note.semesterId] ?: 0L)
                        )
                    },
                    academicTasks = payload.preferences.academicTasks.map { task ->
                        task.copy(
                            semesterId = if (task.semesterId == 0L) 0L else (result.semesterIdMap[task.semesterId] ?: 0L)
                        )
                    }
                )
                preferences.applyBackupPreferences(remappedPrefs)
            } else {
                preferences.mergeBackupPreferences(
                    incoming = payload.preferences,
                    semesterIdMap = result.semesterIdMap
                )
            }
            result
        }
    }

    /**
     * Non-destructively merges a validated full backup payload into Room and DataStore.
     */
    suspend fun mergeBackupPayload(payload: UniDeckBackupPayload): Result<BackupMergeResult> =
        importBackupPayload(payload, ImportMode.MERGE)

    private suspend fun replaceAllInTransaction(payload: UniDeckBackupPayload): BackupMergeResult {
        db.clearAllTables()
        val semesterIdMap = LinkedHashMap<Long, Long>()
        var semestersAdded = 0
        for (inSem in payload.semesters) {
            val normalizedName = inSem.name.trim().ifBlank { "Imported Semester" }
            val newSemId = dao.insertSemester(
                inSem.copy(
                    id = 0L,
                    name = normalizedName
                )
            )
            semesterIdMap[inSem.id] = newSemId
            semestersAdded++
        }
        val childCounts = insertChildEntitiesForMappedSemesters(payload, semesterIdMap)
        ensureSingleCurrentSemester()
        return BackupMergeResult(
            semestersAdded = semestersAdded,
            semestersMatched = 0,
            coursesAdded = childCounts.coursesAdded,
            coursesMatched = 0,
            schedulesAdded = childCounts.schedulesAdded,
            logsAdded = childCounts.logsAdded,
            oneOffsAdded = childCounts.oneOffsAdded,
            classNotesAdded = childCounts.classNotesAdded,
            holidaysAdded = childCounts.holidaysAdded,
            examDatesAdded = childCounts.examDatesAdded,
            semesterIdMap = semesterIdMap
        )
    }

    private suspend fun mergeInTransaction(payload: UniDeckBackupPayload): BackupMergeResult {
        val existingSemesters = dao.getAllSemestersSync().toMutableList()
        val existingCourses = dao.getAllCoursesSync()
        val existingNamesLower = existingSemesters.mapTo(HashSet()) { it.name.trim().lowercase() }
        val semesterIdMap = LinkedHashMap<Long, Long>()
        var semestersAdded = 0
        var semestersMatched = 0

        for (inSem in payload.semesters) {
            val normalizedName = inSem.name.trim().ifBlank { "Imported Semester" }
            val matched = existingSemesters.firstOrNull {
                it.name.trim().equals(normalizedName, ignoreCase = true)
            }

            if (matched == null) {
                // Case 0: New name -> insert as new semester
                val shouldBeCurrent = inSem.isCurrent && existingSemesters.none { it.isCurrent }
                val inserted = inSem.copy(
                    id = 0L,
                    name = normalizedName,
                    isCurrent = shouldBeCurrent
                )
                val newId = dao.insertSemester(inserted)
                existingSemesters.add(inserted.copy(id = newId))
                existingNamesLower.add(normalizedName.lowercase())
                semesterIdMap[inSem.id] = newId
                semestersAdded++
            } else {
                val existingSemCourses = existingCourses.filter { it.semesterId == matched.id }
                if (existingSemCourses.isEmpty()) {
                    // Case 1: Empty existing semester -> update metadata in place (non-destructive)
                    val shouldBeCurrent = matched.isCurrent ||
                        (inSem.isCurrent && existingSemesters.none { it.isCurrent })
                    val updated = matched.copy(
                        name = normalizedName,
                        isCurrent = shouldBeCurrent,
                        startDateEpochDay = inSem.startDateEpochDay ?: matched.startDateEpochDay,
                        endDateEpochDay = inSem.endDateEpochDay ?: matched.endDateEpochDay
                    )
                    if (updated != matched) {
                        dao.updateSemester(updated)
                        existingSemesters.replaceAll { if (it.id == matched.id) updated else it }
                    }
                    semesterIdMap[inSem.id] = matched.id
                    semestersMatched++
                } else {
                    val incomingSemCourses = payload.courses.filter { it.semesterId == inSem.id }
                    val datesMatch = matched.startDateEpochDay != null &&
                        matched.endDateEpochDay != null &&
                        matched.startDateEpochDay == inSem.startDateEpochDay &&
                        matched.endDateEpochDay == inSem.endDateEpochDay
                    val existingCodes = existingSemCourses
                        .map { it.code.trim().lowercase() }
                        .filter { it.isNotEmpty() }
                        .toSet()
                    val incomingCodes = incomingSemCourses
                        .map { it.code.trim().lowercase() }
                        .filter { it.isNotEmpty() }
                        .toSet()
                    val overlapCount = existingCodes.intersect(incomingCodes).size
                    val maxCodeCount = maxOf(existingCodes.size, incomingCodes.size)
                    val coursesOverlap = maxCodeCount > 0 && overlapCount * 2 >= maxCodeCount

                    if (datesMatch || coursesOverlap) {
                        // Case 2: Same semester -> Non-destructive merge in place (never CASCADE-delete)
                        val updated = matched.copy(
                            name = normalizedName,
                            isCurrent = matched.isCurrent,
                            startDateEpochDay = inSem.startDateEpochDay ?: matched.startDateEpochDay,
                            endDateEpochDay = inSem.endDateEpochDay ?: matched.endDateEpochDay
                        )
                        if (updated != matched) {
                            dao.updateSemester(updated)
                            existingSemesters.replaceAll { if (it.id == matched.id) updated else it }
                        }
                        semesterIdMap[inSem.id] = matched.id
                        semestersMatched++
                    } else {
                        // Case 3: Name collision, different data -> Duplicate with unique name
                        var suffix = 2
                        var disambiguated = "$normalizedName ($suffix)"
                        while (disambiguated.lowercase() in existingNamesLower) {
                            suffix++
                            disambiguated = "$normalizedName ($suffix)"
                        }
                        val inserted = inSem.copy(
                            id = 0L,
                            name = disambiguated,
                            isCurrent = false
                        )
                        val newId = dao.insertSemester(inserted)
                        existingSemesters.add(inserted.copy(id = newId))
                        existingNamesLower.add(disambiguated.lowercase())
                        semesterIdMap[inSem.id] = newId
                        semestersAdded++
                    }
                }
            }
        }

        val childCounts = mergeChildEntitiesForMappedSemesters(payload, semesterIdMap)
        val prunedIds = pruneEmptySemestersIfNonEmptyExists()
        if (prunedIds.isNotEmpty()) {
            semesterIdMap.entries.removeAll { it.value in prunedIds }
        }
        ensureSingleCurrentSemester()

        return BackupMergeResult(
            semestersAdded = semestersAdded,
            semestersMatched = semestersMatched,
            coursesAdded = childCounts.coursesAdded,
            coursesMatched = childCounts.coursesMatched,
            schedulesAdded = childCounts.schedulesAdded,
            logsAdded = childCounts.logsAdded,
            oneOffsAdded = childCounts.oneOffsAdded,
            classNotesAdded = childCounts.classNotesAdded,
            holidaysAdded = childCounts.holidaysAdded,
            examDatesAdded = childCounts.examDatesAdded,
            semesterIdMap = semesterIdMap
        )
    }

    private data class InsertedChildCounts(
        val coursesAdded: Int,
        val coursesMatched: Int = 0,
        val schedulesAdded: Int,
        val logsAdded: Int,
        val oneOffsAdded: Int,
        val classNotesAdded: Int,
        val holidaysAdded: Int,
        val examDatesAdded: Int
    )

    private suspend fun mergeChildEntitiesForMappedSemesters(
        payload: UniDeckBackupPayload,
        semesterIdMap: Map<Long, Long>
    ): InsertedChildCounts {
        val existingCoursesBySem = dao.getAllCoursesSync().groupBy { it.semesterId }
        val courseIdMap = LinkedHashMap<Long, Long>()
        var coursesAdded = 0
        var coursesMatched = 0

        for (inCourse in payload.courses) {
            val targetSemId = semesterIdMap[inCourse.semesterId] ?: continue
            val semCourses = existingCoursesBySem[targetSemId].orEmpty()
            val normCode = inCourse.code.trim().lowercase()
            val normName = inCourse.name.trim().lowercase()
            val matched = semCourses.firstOrNull {
                it.code.trim().lowercase() == normCode && it.name.trim().lowercase() == normName
            } ?: if (normCode.isNotEmpty()) {
                semCourses.firstOrNull { it.code.trim().lowercase() == normCode }
            } else {
                null
            }

            if (matched != null) {
                val mergedCourse = matched.copy(
                    name = inCourse.name.trim().ifBlank { matched.name },
                    shortName = inCourse.shortName?.trim()?.ifBlank { null } ?: matched.shortName,
                    professorName = inCourse.professorName.trim().ifBlank { matched.professorName },
                    instructor = inCourse.instructor.trim().ifBlank { matched.instructor },
                    credits = inCourse.credits.coerceAtLeast(0.0),
                    isLab = inCourse.isLab,
                    midSemExamEpochDay = inCourse.midSemExamEpochDay ?: matched.midSemExamEpochDay,
                    endSemExamEpochDay = inCourse.endSemExamEpochDay ?: matched.endSemExamEpochDay,
                    syllabusJson = matched.syllabusJson?.takeIf { it.isNotBlank() } ?: inCourse.syllabusJson
                )
                if (mergedCourse != matched) {
                    dao.updateCourse(mergedCourse)
                }
                courseIdMap[inCourse.id] = matched.id
                coursesMatched++
            } else {
                val newCourseId = dao.insertCourse(
                    inCourse.copy(
                        id = 0L,
                        semesterId = targetSemId,
                        credits = inCourse.credits.coerceAtLeast(0.0)
                    )
                )
                courseIdMap[inCourse.id] = newCourseId
                coursesAdded++
            }
        }

        val existingSchedulesByKey = dao.getAllSchedulesSync()
            .associateBy { "${it.semesterId}|${it.courseId}|${it.dayOfWeek}|${it.startTime}|${it.endTime}|${it.componentType.uppercase()}" }
            .toMutableMap()
        var schedulesAdded = 0
        for (slot in payload.schedules) {
            val targetSemId = semesterIdMap[slot.semesterId] ?: continue
            val targetCourseId = courseIdMap[slot.courseId] ?: continue
            val key = "$targetSemId|$targetCourseId|${slot.dayOfWeek}|${slot.startTime}|${slot.endTime}|${slot.componentType.uppercase()}"
            val existingSlot = existingSchedulesByKey[key]
            if (existingSlot != null) {
                val updatedSlot = existingSlot.copy(
                    roomNumber = slot.roomNumber.trim().ifBlank { existingSlot.roomNumber },
                    instructor = slot.instructor.trim().ifBlank { existingSlot.instructor },
                    weight = slot.weight.coerceAtLeast(1)
                )
                if (updatedSlot != existingSlot) {
                    dao.updateSchedule(updatedSlot)
                    existingSchedulesByKey[key] = updatedSlot
                }
            } else {
                val inserted = slot.copy(
                    id = 0L,
                    courseId = targetCourseId,
                    semesterId = targetSemId,
                    weight = slot.weight.coerceAtLeast(1)
                )
                val newId = dao.insertSchedule(inserted)
                existingSchedulesByKey[key] = inserted.copy(id = newId)
                schedulesAdded++
            }
        }

        val existingLogsByCourse = dao.getAllAttendanceLogsSync().groupBy { it.courseId }
        val logIdMap = LinkedHashMap<Long, Long>()
        var logsAdded = 0
        for (inLog in payload.attendanceLogs) {
            val targetCourseId = courseIdMap[inLog.courseId] ?: continue
            val existingLog = existingLogsByCourse[targetCourseId].orEmpty().firstOrNull { ex ->
                ex.dateEpochDay == inLog.dateEpochDay &&
                    ex.componentType.equals(inLog.componentType, ignoreCase = true) &&
                    ex.customStartTime == inLog.customStartTime &&
                    ex.customEndTime == inLog.customEndTime &&
                    ex.isExtraClass == inLog.isExtraClass
            }
            if (existingLog != null) {
                logIdMap[inLog.id] = existingLog.id
            } else {
                val newLogId = dao.insertAttendanceLog(
                    inLog.copy(
                        id = 0L,
                        courseId = targetCourseId,
                        status = AttendanceStatus.normalize(inLog.status),
                        note = inLog.note.trim()
                    )
                )
                logIdMap[inLog.id] = newLogId
                logsAdded++
            }
        }

        val existingOneOffsByKey = dao.getAllOneOffClassesSync()
            .associateBy { "${it.semesterId}|${it.courseId}|${it.dateEpochDay}|${it.startTime}|${it.endTime}|${it.componentType.uppercase()}" }
            .toMutableMap()
        var oneOffsAdded = 0
        for (oneOff in payload.oneOffClasses) {
            val targetSemId = semesterIdMap[oneOff.semesterId] ?: continue
            val targetCourseId = courseIdMap[oneOff.courseId] ?: continue
            val mappedLogId = oneOff.attendanceLogId?.let { logIdMap[it] }
            val key = "$targetSemId|$targetCourseId|${oneOff.dateEpochDay}|${oneOff.startTime}|${oneOff.endTime}|${oneOff.componentType.uppercase()}"
            val existingOneOff = existingOneOffsByKey[key]
            if (existingOneOff != null) {
                val updatedOneOff = existingOneOff.copy(
                    roomNumber = oneOff.roomNumber.trim().ifBlank { existingOneOff.roomNumber },
                    instructor = oneOff.instructor.trim().ifBlank { existingOneOff.instructor },
                    note = oneOff.note.trim().ifBlank { existingOneOff.note },
                    attendanceLogId = existingOneOff.attendanceLogId ?: mappedLogId
                )
                if (updatedOneOff != existingOneOff) {
                    dao.updateOneOffClass(updatedOneOff)
                    existingOneOffsByKey[key] = updatedOneOff
                }
            } else {
                val inserted = oneOff.copy(
                    id = 0L,
                    courseId = targetCourseId,
                    semesterId = targetSemId,
                    attendanceLogId = mappedLogId,
                    note = oneOff.note.trim()
                )
                val newId = dao.insertOneOffClass(inserted)
                existingOneOffsByKey[key] = inserted.copy(id = newId)
                oneOffsAdded++
            }
        }

        val existingNoteKeys = dao.getAllClassNotesSync()
            .mapTo(HashSet()) { "${it.courseId}|${it.dateEpochDay}|${it.componentType.uppercase()}|${it.note.trim()}" }
        var classNotesAdded = 0
        for (inNote in payload.classNotes) {
            val cleaned = inNote.note.trim()
            if (cleaned.isEmpty()) continue
            val targetCourseId = courseIdMap[inNote.courseId] ?: continue
            val key = "$targetCourseId|${inNote.dateEpochDay}|${inNote.componentType.uppercase()}|$cleaned"
            if (existingNoteKeys.add(key)) {
                dao.insertClassNote(
                    inNote.copy(
                        id = 0L,
                        courseId = targetCourseId,
                        note = cleaned
                    )
                )
                classNotesAdded++
            }
        }

        val existingHolidaysByKey = dao.getAllHolidaysSync()
            .associateBy { "${it.semesterId}|${it.dateEpochDay}" }
            .toMutableMap()
        var holidaysAdded = 0
        for (inHoliday in payload.holidays) {
            val targetSemId = semesterIdMap[inHoliday.semesterId] ?: continue
            val key = "$targetSemId|${inHoliday.dateEpochDay}"
            val existingHoliday = existingHolidaysByKey[key]
            if (existingHoliday != null) {
                val updatedHoliday = existingHoliday.copy(
                    name = inHoliday.name.trim().ifBlank { existingHoliday.name }
                )
                if (updatedHoliday != existingHoliday) {
                    dao.updateHoliday(updatedHoliday)
                    existingHolidaysByKey[key] = updatedHoliday
                }
            } else {
                val inserted = inHoliday.copy(
                    id = 0L,
                    semesterId = targetSemId,
                    name = inHoliday.name.trim()
                )
                val newId = dao.insertHoliday(inserted)
                existingHolidaysByKey[key] = inserted.copy(id = newId)
                holidaysAdded++
            }
        }

        val existingExamsByKey = dao.getAllExamDatesSync()
            .associateBy { ex ->
                val lo = minOf(ex.startDateEpochDay, ex.endDateEpochDay)
                val hi = maxOf(ex.startDateEpochDay, ex.endDateEpochDay)
                "${ex.semesterId}|$lo|$hi|${ExamType.fromStorage(ex.type).name}"
            }
            .toMutableMap()
        var examDatesAdded = 0
        for (inExam in payload.examDates) {
            val targetSemId = semesterIdMap[inExam.semesterId] ?: continue
            val lo = minOf(inExam.startDateEpochDay, inExam.endDateEpochDay)
            val hi = maxOf(inExam.startDateEpochDay, inExam.endDateEpochDay)
            val safeType = ExamType.fromStorage(inExam.type).name
            val key = "$targetSemId|$lo|$hi|$safeType"
            val existingExam = existingExamsByKey[key]
            if (existingExam != null) {
                val updatedExam = existingExam.copy(
                    label = inExam.label.trim().ifBlank { existingExam.label }
                )
                if (updatedExam != existingExam) {
                    dao.updateExamDate(updatedExam)
                    existingExamsByKey[key] = updatedExam
                }
            } else {
                val inserted = ExamDateEntity(
                    id = 0L,
                    semesterId = targetSemId,
                    startDateEpochDay = lo,
                    endDateEpochDay = hi,
                    type = safeType,
                    label = inExam.label.trim()
                )
                val newId = dao.insertExamDate(inserted)
                existingExamsByKey[key] = inserted.copy(id = newId)
                examDatesAdded++
            }
        }

        val existingPapersByKey = dao.getAllExamPapersSync()
            .associateBy { p ->
                "${p.courseId}|${p.title.trim().lowercase()}|${p.category.trim().uppercase()}|${p.yearTag.trim().lowercase()}"
            }
            .toMutableMap()
        for (inPaper in payload.examPapers) {
            val targetSemId = semesterIdMap[inPaper.semesterId] ?: continue
            val targetCourseId = courseIdMap[inPaper.courseId] ?: continue
            val key = "$targetCourseId|${inPaper.title.trim().lowercase()}|${inPaper.category.trim().uppercase()}|${inPaper.yearTag.trim().lowercase()}"
            val existingPaper = existingPapersByKey[key]
            if (existingPaper == null) {
                val inserted = inPaper.copy(
                    id = 0L,
                    courseId = targetCourseId,
                    semesterId = targetSemId
                )
                val newPaperId = dao.insertExamPaper(inserted)
                existingPapersByKey[key] = inserted.copy(id = newPaperId)
            } else if (inPaper.updatedAtEpochMs > existingPaper.updatedAtEpochMs) {
                val updated = inPaper.copy(
                    id = existingPaper.id,
                    courseId = targetCourseId,
                    semesterId = targetSemId
                )
                dao.updateExamPaper(updated)
                existingPapersByKey[key] = updated
            }
        }

        return InsertedChildCounts(
            coursesAdded = coursesAdded,
            coursesMatched = coursesMatched,
            schedulesAdded = schedulesAdded,
            logsAdded = logsAdded,
            oneOffsAdded = oneOffsAdded,
            classNotesAdded = classNotesAdded,
            holidaysAdded = holidaysAdded,
            examDatesAdded = examDatesAdded
        )
    }

    private suspend fun insertChildEntitiesForMappedSemesters(
        payload: UniDeckBackupPayload,
        semesterIdMap: Map<Long, Long>
    ): InsertedChildCounts {
        val courseIdMap = LinkedHashMap<Long, Long>()
        var coursesAdded = 0
        for (inCourse in payload.courses) {
            val targetSemId = semesterIdMap[inCourse.semesterId] ?: continue
            val newCourseId = dao.insertCourse(
                inCourse.copy(
                    id = 0L,
                    semesterId = targetSemId
                )
            )
            courseIdMap[inCourse.id] = newCourseId
            coursesAdded++
        }

        var schedulesAdded = 0
        for (slot in payload.schedules) {
            val targetSemId = semesterIdMap[slot.semesterId] ?: continue
            val targetCourseId = courseIdMap[slot.courseId] ?: continue
            dao.insertSchedule(
                slot.copy(
                    id = 0L,
                    courseId = targetCourseId,
                    semesterId = targetSemId
                )
            )
            schedulesAdded++
        }

        val logIdMap = LinkedHashMap<Long, Long>()
        var logsAdded = 0
        for (inLog in payload.attendanceLogs) {
            val targetCourseId = courseIdMap[inLog.courseId] ?: continue
            val newLogId = dao.insertAttendanceLog(
                inLog.copy(
                    id = 0L,
                    courseId = targetCourseId,
                    status = AttendanceStatus.normalize(inLog.status),
                    note = inLog.note.trim()
                )
            )
            logIdMap[inLog.id] = newLogId
            logsAdded++
        }

        var oneOffsAdded = 0
        for (oneOff in payload.oneOffClasses) {
            val targetSemId = semesterIdMap[oneOff.semesterId] ?: continue
            val targetCourseId = courseIdMap[oneOff.courseId] ?: continue
            val mappedLogId = oneOff.attendanceLogId?.let { logIdMap[it] }
            dao.insertOneOffClass(
                oneOff.copy(
                    id = 0L,
                    courseId = targetCourseId,
                    semesterId = targetSemId,
                    attendanceLogId = mappedLogId,
                    note = oneOff.note.trim()
                )
            )
            oneOffsAdded++
        }

        var classNotesAdded = 0
        for (inNote in payload.classNotes) {
            val cleaned = inNote.note.trim()
            if (cleaned.isEmpty()) continue
            val targetCourseId = courseIdMap[inNote.courseId] ?: continue
            dao.insertClassNote(
                inNote.copy(
                    id = 0L,
                    courseId = targetCourseId,
                    note = cleaned
                )
            )
            classNotesAdded++
        }

        var holidaysAdded = 0
        for (inHoliday in payload.holidays) {
            val targetSemId = semesterIdMap[inHoliday.semesterId] ?: continue
            dao.insertHoliday(
                inHoliday.copy(
                    id = 0L,
                    semesterId = targetSemId,
                    name = inHoliday.name.trim()
                )
            )
            holidaysAdded++
        }

        var examDatesAdded = 0
        for (inExam in payload.examDates) {
            val targetSemId = semesterIdMap[inExam.semesterId] ?: continue
            val lo = minOf(inExam.startDateEpochDay, inExam.endDateEpochDay)
            val hi = maxOf(inExam.startDateEpochDay, inExam.endDateEpochDay)
            dao.insertExamDate(
                ExamDateEntity(
                    id = 0L,
                    semesterId = targetSemId,
                    startDateEpochDay = lo,
                    endDateEpochDay = hi,
                    type = ExamType.fromStorage(inExam.type).name,
                    label = inExam.label.trim()
                )
            )
            examDatesAdded++
        }

        for (inPaper in payload.examPapers) {
            val targetSemId = semesterIdMap[inPaper.semesterId] ?: continue
            val targetCourseId = courseIdMap[inPaper.courseId] ?: continue
            dao.insertExamPaper(
                inPaper.copy(
                    id = 0L,
                    courseId = targetCourseId,
                    semesterId = targetSemId
                )
            )
        }

        return InsertedChildCounts(
            coursesAdded = coursesAdded,
            schedulesAdded = schedulesAdded,
            logsAdded = logsAdded,
            oneOffsAdded = oneOffsAdded,
            classNotesAdded = classNotesAdded,
            holidaysAdded = holidaysAdded,
            examDatesAdded = examDatesAdded
        )
    }

    private suspend fun pruneEmptySemestersIfNonEmptyExists(): Set<Long> {
        val allSemesters = dao.getAllSemestersSync()
        if (allSemesters.isEmpty()) return emptySet()

        val nonEmptyIds = HashSet<Long>()
        dao.getAllCoursesSync().mapTo(nonEmptyIds) { it.semesterId }
        dao.getAllSchedulesSync().mapTo(nonEmptyIds) { it.semesterId }
        dao.getAllOneOffClassesSync().mapTo(nonEmptyIds) { it.semesterId }
        dao.getAllHolidaysSync().mapTo(nonEmptyIds) { it.semesterId }
        dao.getAllExamDatesSync().mapTo(nonEmptyIds) { it.semesterId }

        if (nonEmptyIds.isEmpty()) return emptySet()

        val deletedIds = HashSet<Long>()
        for (sem in allSemesters) {
            if (sem.id !in nonEmptyIds) {
                dao.deleteSemester(sem)
                deletedIds.add(sem.id)
            }
        }
        return deletedIds
    }

    private suspend fun ensureSingleCurrentSemester() {
        val remaining = dao.getAllSemestersSync()
        if (remaining.isEmpty()) {
            dao.insertSemester(SemesterEntity(name = "Sem 1", isCurrent = true))
            return
        }
        val current = remaining.filter { it.isCurrent }
        if (current.size != 1) {
            val chosen = current.firstOrNull() ?: remaining.maxWith(
                Comparator { a, b ->
                    val endCmp = compareNullableEpoch(a.endDateEpochDay, b.endDateEpochDay)
                    if (endCmp != 0) return@Comparator endCmp
                    val startCmp = compareNullableEpoch(a.startDateEpochDay, b.startDateEpochDay)
                    if (startCmp != 0) return@Comparator startCmp
                    a.id.compareTo(b.id)
                }
            )
            dao.setActiveSemester(chosen.id)
        }
    }

    private fun compareNullableEpoch(a: Long?, b: Long?): Int = when {
        a == null && b == null -> 0
        a == null -> -1
        b == null -> 1
        else -> a.compareTo(b)
    }

    /**
     * Strictly additive import for a shared semester timetable (`TIMETABLE_SHARE`).
     * Inserts a brand-new semester with freshly generated IDs without altering existing records or settings.
     */
    suspend fun importSharedTimetablePayload(
        payload: SharedTimetablePayload,
        targetSemesterId: Long? = null
    ): Result<SharedSemesterImportResult> = withContext(Dispatchers.IO) {
        runCatching {
            require(payload.semester.name.isNotBlank()) { "Shared semester has no name" }
            val importItem = mapBundleToImportItem(
                SharedSemesterBundle(
                    semester = payload.semester,
                    courses = payload.courses,
                    schedules = payload.schedules,
                    examDates = payload.examDates,
                    holidays = payload.holidays
                )
            )
            if (targetSemesterId != null) {
                dao.importSharedIntoExistingSemester(
                    targetSemesterId = targetSemesterId,
                    courses = importItem.courses,
                    schedules = importItem.schedules,
                    examDates = importItem.examDates,
                    oneOffClasses = importItem.oneOffClasses,
                    holidays = importItem.holidays
                )
            } else {
                dao.importSharedSemester(
                    semesterName = importItem.semesterName,
                    startDateEpochDay = importItem.startDateEpochDay,
                    endDateEpochDay = importItem.endDateEpochDay,
                    courses = importItem.courses,
                    schedules = importItem.schedules,
                    examDates = importItem.examDates,
                    oneOffClasses = importItem.oneOffClasses,
                    holidays = importItem.holidays
                )
            }
        }
    }

    /**
     * Imports a multi-semester shared `.unideck` bundle, keeping every semester partitioned with
     * per-semester remapped foreign keys.
     *
     * @param mergeIntoMatchingSemesters When false (default), creates separate [SemesterEntity]
     * records for every bundle. When true, merges non-destructively into semesters with matching
     * names and creates new semesters for unmatched bundles.
     */
    suspend fun importMultiSharedTimetablePayload(
        payload: SharedMultiTimetablePayload,
        mergeIntoMatchingSemesters: Boolean = false
    ): Result<MultiSharedSemesterImportResult> = withContext(Dispatchers.IO) {
        runCatching {
            require(payload.semesters.isNotEmpty()) { "Shared bundle contains no semesters" }
            val importItems = payload.semesters.map { bundle ->
                require(bundle.semester.name.isNotBlank()) { "Shared semester has no name" }
                mapBundleToImportItem(bundle)
            }
            dao.importSharedSemestersBundle(
                bundles = importItems,
                mergeIntoMatchingSemesters = mergeIntoMatchingSemesters
            )
        }
    }

    private fun mapBundleToImportItem(bundle: SharedSemesterBundle): SharedSemesterImportItem {
        val courseEntities = bundle.courses.map { c ->
            val importedSyllabusJson = if (c.syllabusModules.isNotEmpty()) {
                SyllabusCodec.encode(
                    c.syllabusModules.map { mod ->
                        val resolvedTags = buildList {
                            mod.examTags.forEach { raw ->
                                SyllabusExamTag.fromStorage(raw)?.let(::add)
                            }
                            SyllabusExamTag.fromStorage(mod.examTag)?.let(::add)
                        }.distinct()
                        SyllabusModule(
                            id = mod.id,
                            title = mod.title,
                            examTags = resolvedTags,
                            note = mod.note,
                            localPdfUri = null,
                            topics = mod.topics.map { topic ->
                                SyllabusTopic(
                                    id = topic.id,
                                    text = topic.text,
                                    masteryState = SyllabusMasteryState.NOT_STARTED,
                                    isImportant = false
                                )
                            }
                        )
                    }
                )
            } else {
                null
            }
            CourseEntity(
                id = c.localId,
                semesterId = 0L,
                code = c.code,
                name = c.name,
                shortName = c.shortName,
                professorName = c.professorName.ifBlank { c.instructor },
                instructor = c.instructor.ifBlank { c.professorName },
                credits = c.credits.coerceAtLeast(0.0),
                isLab = c.isLab,
                // Shared timetables always normalize per-course attendance goals to 75%.
                attendanceTargetPercent = DEFAULT_ATTENDANCE_TARGET_PERCENT,
                syllabusJson = importedSyllabusJson
            )
        }
        val scheduleEntities = bundle.schedules.map { s ->
            ClassScheduleEntity(
                id = 0L,
                courseId = s.courseLocalId,
                semesterId = 0L,
                dayOfWeek = s.dayOfWeek,
                startTime = s.startTime,
                endTime = s.endTime,
                roomNumber = s.roomNumber,
                instructor = s.instructor,
                componentType = s.componentType,
                weight = s.weight
            )
        }
        val examEntities = bundle.examDates.map { ex ->
            ExamDateEntity(
                id = 0L,
                semesterId = 0L,
                startDateEpochDay = ex.startDateEpochDay,
                endDateEpochDay = ex.endDateEpochDay,
                type = ExamType.fromStorage(ex.type).name,
                label = ex.label
            )
        }
        val oneOffEntities = bundle.oneOffClasses.map { oo ->
            OneOffClassEntity(
                id = 0L,
                courseId = oo.courseLocalId,
                semesterId = 0L,
                dateEpochDay = oo.dateEpochDay,
                startTime = oo.startTime,
                endTime = oo.endTime,
                roomNumber = oo.roomNumber,
                instructor = oo.instructor,
                componentType = oo.componentType,
                attendanceLogId = null,
                note = oo.note
            )
        }
        val holidayEntities = bundle.holidays.map { h ->
            HolidayEntity(
                id = 0L,
                semesterId = 0L,
                dateEpochDay = h.dateEpochDay,
                name = h.name.trim()
            )
        }
        return SharedSemesterImportItem(
            semesterName = bundle.semester.name.trim(),
            startDateEpochDay = bundle.semester.startDateEpochDay,
            endDateEpochDay = bundle.semester.endDateEpochDay,
            courses = courseEntities,
            schedules = scheduleEntities,
            examDates = examEntities,
            oneOffClasses = oneOffEntities,
            holidays = holidayEntities
        )
    }

    /**
     * Non-destructive merge import directly from a full backup URI.
     */
    suspend fun importBackupFromUri(uri: Uri): Result<BackupMergeResult> = withContext(Dispatchers.IO) {
        inspectBackupUri(uri).fold(
            onSuccess = { pending ->
                when (pending) {
                    is PendingBackupImport.FullBackup -> mergeBackupPayload(pending.payload)
                    is PendingBackupImport.TimetableShare,
                    is PendingBackupImport.MultiTimetableShare -> Result.failure(
                        IllegalArgumentException("Use importSharedTimetablePayload for TIMETABLE_SHARE files")
                    )
                }
            },
            onFailure = { err -> Result.failure(err) }
        )
    }

    fun hasPersistedWritePermission(treeUri: Uri): Boolean {
        return context.contentResolver.persistedUriPermissions.any { perm ->
            perm.uri == treeUri && perm.isWritePermission
        }
    }

    suspend fun writeDailyRollingBackup(
        treeUri: Uri,
        today: LocalDate = LocalDate.now()
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (!hasPersistedWritePermission(treeUri)) {
                error("Folder permission revoked. Please re-select your backup folder.")
            }
            val rootDir = DocumentFile.fromTreeUri(context, treeUri)
                ?: error("Unable to access backup folder")
            if (!rootDir.exists() || !rootDir.canWrite()) {
                error("Backup folder is not writable")
            }

            val serialized = generateBackupJson()
            val fileName = dailyBackupFileName(today)

            val existing = rootDir.findFile(fileName)
            val targetFile = existing ?: rootDir.createFile("application/json", fileName)
                ?: error("Could not create $fileName in selected folder")

            context.contentResolver.openOutputStream(targetFile.uri, "wt")?.use { out ->
                out.write(serialized.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: context.contentResolver.openOutputStream(targetFile.uri)?.use { out ->
                out.write(serialized.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("Could not write to $fileName")

            // Enforce rolling retention: keep latest 3 daily files, delete older ones
            val allFiles = rootDir.listFiles().filter { it.isFile && it.name != null }
            val toDeleteNames = selectFilesToDelete(
                fileNames = allFiles.mapNotNull { it.name },
                maxKeep = MAX_ROLLING_DAILY_BACKUPS
            ).toSet()
            allFiles.filter { it.name in toDeleteNames }.forEach { oldFile ->
                runCatching { oldFile.delete() }
            }

            preferences.setLastAutoBackupTimestamp(System.currentTimeMillis())
            fileName
        }
    }

    companion object {
        const val MAX_ROLLING_DAILY_BACKUPS = 3
        const val MAX_BACKUP_BYTES = 10 * 1024 * 1024 // 10 MB upper bound for untrusted files
        const val TYPE_TIMETABLE_SHARE = "TIMETABLE_SHARE"
        const val SCHEMA_VERSION_SINGLE_TIMETABLE_SHARE = 2
        const val SCHEMA_VERSION_MULTI_TIMETABLE_SHARE = 3
        const val SHARED_TIMETABLES_CACHE_DIR = "shared_timetables"
        const val EXTENSION_UNIDECK = "unideck"
        const val EXTENSION_JSON = "json"
        const val MIME_UNIDECK = "application/octet-stream"
        const val MIME_JSON = "application/json"

        val IMPORT_MIME_TYPES: Array<String> = arrayOf(
            MIME_UNIDECK,
            MIME_JSON,
            "text/plain",
            "*/*"
        )

        private val DAILY_BACKUP_REGEX = Regex("""^unideck_backup_\d{4}-\d{2}-\d{2}\.json$""")
        private val FILENAME_SANITIZE_REGEX = Regex("""[^A-Za-z0-9_-]+""")

        val json: Json = Json {
            prettyPrint = true
            ignoreUnknownKeys = true
            encodeDefaults = true
            isLenient = true
        }

        fun decodeBackupPayload(rawJson: String): UniDeckBackupPayload {
            return json.decodeFromString<UniDeckBackupPayload>(rawJson)
        }

        fun exportSyllabusModules(course: CourseEntity): List<SharedSyllabusModule> {
            return course.parseSyllabus().map { mod ->
                SharedSyllabusModule(
                    id = mod.id,
                    title = mod.title,
                    examTags = mod.examTags.map { it.name },
                    examTag = mod.examTags.firstOrNull()?.name,
                    note = mod.note?.trim()?.takeIf { it.isNotEmpty() },
                    topics = mod.topics.map { topic ->
                        SharedSyllabusTopic(
                            id = topic.id,
                            text = topic.text
                        )
                    }
                )
            }
        }

        fun buildSharedSemesterBundle(
            semester: SemesterEntity,
            courses: List<CourseEntity>,
            schedules: List<ClassScheduleEntity>,
            examDates: List<ExamDateEntity> = emptyList(),
            oneOffClasses: List<OneOffClassEntity> = emptyList(),
            holidays: List<HolidayEntity> = emptyList(),
            includeSyllabi: Boolean = true
        ): SharedSemesterBundle {
            val semesterCourses = courses.filter { it.semesterId == semester.id }
            val allowedCourseIds = semesterCourses.mapTo(HashSet()) { it.id }
            val semesterSchedules = schedules.filter {
                it.semesterId == semester.id && it.courseId in allowedCourseIds
            }
            val semesterExamDates = examDates.filter { it.semesterId == semester.id }
            val semesterOneOffs = oneOffClasses.filter {
                it.semesterId == semester.id && it.courseId in allowedCourseIds
            }
            val startDay = semester.startDateEpochDay
            val endDay = semester.endDateEpochDay
            val hasBounds = startDay != null && endDay != null
            val loDay = if (hasBounds) minOf(startDay!!, endDay!!) else 0L
            val hiDay = if (hasBounds) maxOf(startDay!!, endDay!!) else 0L
            val semesterHolidays = holidays
                .filter { h ->
                    h.semesterId == semester.id || (hasBounds && h.dateEpochDay in loDay..hiDay)
                }
                .groupBy { it.dateEpochDay }
                .entries
                .sortedBy { it.key }
                .map { (day, list) ->
                    val bestName = list.firstOrNull { it.name.isNotBlank() }?.name.orEmpty().trim()
                    SharedHolidayItem(dateEpochDay = day, name = bestName)
                }
            return SharedSemesterBundle(
                semester = SharedSemesterMeta(
                    name = semester.name.trim().ifBlank { "Shared Semester" },
                    startDateEpochDay = semester.startDateEpochDay,
                    endDateEpochDay = semester.endDateEpochDay
                ),
                courses = semesterCourses.map { c ->
                    SharedCourseItem(
                        localId = c.id,
                        code = c.code,
                        name = c.name,
                        shortName = c.shortName,
                        credits = c.credits.coerceAtLeast(0.0),
                        professorName = c.professorName.ifBlank { c.instructor },
                        instructor = c.instructor.ifBlank { c.professorName },
                        isLab = c.isLab,
                        syllabusModules = if (includeSyllabi) exportSyllabusModules(c) else emptyList()
                    )
                },
                schedules = semesterSchedules.map { s ->
                    SharedTimetableSlot(
                        courseLocalId = s.courseId,
                        dayOfWeek = s.dayOfWeek,
                        startTime = s.startTime,
                        endTime = s.endTime,
                        roomNumber = s.roomNumber,
                        instructor = s.instructor,
                        componentType = s.componentType,
                        weight = s.weight
                    )
                },
                examDates = semesterExamDates.map { ex ->
                    SharedExamDateItem(
                        startDateEpochDay = minOf(ex.startDateEpochDay, ex.endDateEpochDay),
                        endDateEpochDay = maxOf(ex.startDateEpochDay, ex.endDateEpochDay),
                        type = ExamType.fromStorage(ex.type).name,
                        label = ex.label.trim()
                    )
                },
                oneOffClasses = semesterOneOffs.map { oo ->
                    SharedOneOffClassItem(
                        courseLocalId = oo.courseId,
                        dateEpochDay = oo.dateEpochDay,
                        startTime = oo.startTime,
                        endTime = oo.endTime,
                        roomNumber = oo.roomNumber,
                        instructor = oo.instructor,
                        componentType = oo.componentType,
                        note = oo.note.trim()
                    )
                },
                holidays = semesterHolidays
            )
        }

        fun buildSharedTimetablePayload(
            semester: SemesterEntity,
            courses: List<CourseEntity>,
            schedules: List<ClassScheduleEntity>,
            examDates: List<ExamDateEntity> = emptyList(),
            holidays: List<HolidayEntity> = emptyList(),
            exportedAtEpochMs: Long = System.currentTimeMillis(),
            includeSyllabi: Boolean = true
        ): SharedTimetablePayload {
            val bundle = buildSharedSemesterBundle(
                semester = semester,
                courses = courses,
                schedules = schedules,
                examDates = examDates,
                holidays = holidays,
                includeSyllabi = includeSyllabi
            )
            return SharedTimetablePayload(
                type = TYPE_TIMETABLE_SHARE,
                version = SCHEMA_VERSION_SINGLE_TIMETABLE_SHARE,
                exportedAtEpochMs = exportedAtEpochMs,
                semester = bundle.semester,
                courses = bundle.courses,
                schedules = bundle.schedules,
                examDates = bundle.examDates,
                holidays = bundle.holidays
            )
        }

        fun buildSharedMultiTimetablePayload(
            semesters: List<SemesterEntity>,
            courses: List<CourseEntity>,
            schedules: List<ClassScheduleEntity>,
            examDates: List<ExamDateEntity> = emptyList(),
            oneOffClasses: List<OneOffClassEntity> = emptyList(),
            holidays: List<HolidayEntity> = emptyList(),
            bundleLabel: String = "",
            exportedAtEpochMs: Long = System.currentTimeMillis(),
            includeSyllabi: Boolean = true
        ): SharedMultiTimetablePayload {
            require(semesters.isNotEmpty()) { "No semesters available to share" }
            val resolvedLabel = bundleLabel.trim().ifBlank { "${semesters.size} Semesters" }
            return SharedMultiTimetablePayload(
                type = TYPE_TIMETABLE_SHARE,
                version = SCHEMA_VERSION_MULTI_TIMETABLE_SHARE,
                schemaVersion = SCHEMA_VERSION_MULTI_TIMETABLE_SHARE,
                exportedAtEpochMs = exportedAtEpochMs,
                bundleLabel = resolvedLabel,
                semesters = semesters.map { sem ->
                    buildSharedSemesterBundle(
                        semester = sem,
                        courses = courses,
                        schedules = schedules,
                        examDates = examDates,
                        oneOffClasses = oneOffClasses,
                        holidays = holidays,
                        includeSyllabi = includeSyllabi
                    )
                }
            )
        }

        fun encodeSharedTimetableJson(payload: SharedTimetablePayload): String {
            return json.encodeToString(payload)
        }

        fun encodeSharedMultiTimetableJson(payload: SharedMultiTimetablePayload): String {
            return json.encodeToString(payload)
        }

        fun sharedTimetableFileName(semesterName: String): String {
            val cleaned = FILENAME_SANITIZE_REGEX
                .replace(semesterName.trim(), "_")
                .trim('_')
                .take(40)
                .ifBlank { "Semester" }
            return "UniDeck_${cleaned}_Timetable.$EXTENSION_UNIDECK"
        }

        /**
         * Parses and strictly validates an untrusted `.unideck` / `.json` string as either
         * a shared semester (`"type": "TIMETABLE_SHARE"`) or a full UniDeck backup.
         */
        fun parseAndValidateImportJson(rawJson: String): Result<PendingBackupImport> = runCatching {
            val trimmed = rawJson.trimStart('\uFEFF').trim()
            require(trimmed.isNotEmpty()) { "Backup file is empty" }
            val root = json.parseToJsonElement(trimmed)
            require(root is JsonObject) { "Backup root must be a JSON object" }

            val typeTag = (root["type"] as? JsonPrimitive)?.takeIf { it.isString }?.content
            if (typeTag == TYPE_TIMETABLE_SHARE) {
                val semestersArr = root["semesters"]
                if (semestersArr is JsonArray) {
                    val multiPayload = json.decodeFromString<SharedMultiTimetablePayload>(trimmed)
                    require(multiPayload.type == TYPE_TIMETABLE_SHARE) { "Unexpected share type" }
                    require(multiPayload.version >= 1) { "Unsupported share version" }
                    require(multiPayload.schemaVersion >= 1) { "Unsupported share schema version" }
                    require(multiPayload.semesters.isNotEmpty()) { "Shared bundle contains no semesters" }
                    require(multiPayload.semesters.all { it.semester.name.isNotBlank() }) {
                        "Shared bundle contains an unnamed semester"
                    }
                    PendingBackupImport.MultiTimetableShare(payload = multiPayload)
                } else {
                    val semesterObj = root["semester"]
                    val coursesArr = root["courses"]
                    val schedulesArr = root["schedules"]
                    require(semesterObj is JsonObject) { "Shared timetable is missing semester metadata" }
                    require(coursesArr is JsonArray) { "Shared timetable is missing courses list" }
                    require(schedulesArr is JsonArray) { "Shared timetable is missing schedules list" }

                    val payload = json.decodeFromString<SharedTimetablePayload>(trimmed)
                    require(payload.type == TYPE_TIMETABLE_SHARE) { "Unexpected share type" }
                    require(payload.version >= 1) { "Unsupported share version" }
                    require(payload.semester.name.isNotBlank()) { "Shared semester has no name" }
                    PendingBackupImport.TimetableShare(payload = payload)
                }
            } else {
                val fullPayload = parseAndValidateBackupJson(trimmed).getOrThrow()
                PendingBackupImport.FullBackup(payload = fullPayload)
            }
        }

        /**
         * Strictly validates that an untrusted JSON string conforms to the full UniDeck backup schema.
         */
        fun parseAndValidateBackupJson(rawJson: String): Result<UniDeckBackupPayload> = runCatching {
            val trimmed = rawJson.trimStart('\uFEFF').trim()
            require(trimmed.isNotEmpty()) { "Backup file is empty" }
            val root = json.parseToJsonElement(trimmed)
            require(root is JsonObject) { "Backup root must be a JSON object" }

            val semestersElement = root["semesters"]
            val coursesElement = root["courses"]
            val preferencesElement = root["preferences"]
            require(semestersElement is JsonArray) {
                "Backup is missing semesters list"
            }
            require(coursesElement is JsonArray) {
                "Backup is missing courses list"
            }
            require(preferencesElement is JsonObject) {
                "Backup is missing preferences object"
            }

            val payload = decodeBackupPayload(trimmed)
            require(payload.version >= 1) { "Unsupported backup version" }
            require(payload.semesters.isNotEmpty()) { "Backup contains no semesters" }
            require(payload.semesters.all { it.name.isNotBlank() }) {
                "Backup contains an unnamed semester"
            }
            payload
        }

        fun manualBackupFileName(
            date: LocalDate = LocalDate.now(),
            extension: String = EXTENSION_UNIDECK
        ): String {
            val safeExt = if (extension.equals(EXTENSION_JSON, ignoreCase = true)) {
                EXTENSION_JSON
            } else {
                EXTENSION_UNIDECK
            }
            return "UniDeck_Backup_${date.format(DateTimeFormatter.ISO_LOCAL_DATE)}.$safeExt"
        }

        fun dailyBackupFileName(date: LocalDate): String {
            return "unideck_backup_${date.format(DateTimeFormatter.ISO_LOCAL_DATE)}.json"
        }

        fun selectFilesToDelete(fileNames: List<String>, maxKeep: Int = MAX_ROLLING_DAILY_BACKUPS): List<String> {
            val matched = fileNames
                .filter { DAILY_BACKUP_REGEX.matches(it) }
                .sortedDescending()
            return if (matched.size > maxKeep) matched.drop(maxKeep) else emptyList()
        }

        fun resolveFolderDisplayName(context: Context, treeUri: Uri): String {
            val docName = runCatching { DocumentFile.fromTreeUri(context, treeUri)?.name }.getOrNull()
            if (!docName.isNullOrBlank()) return docName
            val lastSeg = treeUri.lastPathSegment.orEmpty()
            return lastSeg.substringAfterLast(':').substringAfterLast('/').ifBlank { "Selected Folder" }
        }

        fun resolveFileDisplayName(context: Context, uri: Uri): String? {
            val queried = runCatching {
                context.contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
            }.getOrNull()
            val candidate = queried ?: uri.lastPathSegment
            return candidate
                ?.substringAfterLast('/')
                ?.substringAfterLast('\\')
                ?.substringAfterLast(':')
                ?.trim()
                ?.takeIf { it.isNotBlank() }
        }

        internal fun readBoundedBytes(input: InputStream, maxBytes: Int): ByteArray {
            val buffer = ByteArray(8 * 1024)
            val output = ByteArrayOutputStream()
            var total = 0
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                total += read
                require(total <= maxBytes) { "Backup file exceeds maximum supported size" }
                output.write(buffer, 0, read)
            }
            return output.toByteArray()
        }
    }
}


