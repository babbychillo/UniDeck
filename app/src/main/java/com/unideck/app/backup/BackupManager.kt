package com.unideck.app.backup

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import androidx.documentfile.provider.DocumentFile
import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.BackupMergeResult
import com.unideck.app.data.local.ClassNoteEntity
import com.unideck.app.data.local.ClassScheduleEntity
import com.unideck.app.data.local.ComponentType
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.ExamDateEntity
import com.unideck.app.data.local.ExamType
import com.unideck.app.data.local.HolidayEntity
import com.unideck.app.data.local.OneOffClassEntity
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.data.local.SharedSemesterImportResult
import com.unideck.app.data.local.UniDeckDao
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.data.prefs.UserPreferencesRepository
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
    val exportedAtEpochMs: Long = System.currentTimeMillis(),
    val semesters: List<SemesterEntity>,
    val courses: List<CourseEntity>,
    val schedules: List<ClassScheduleEntity>,
    val attendanceLogs: List<AttendanceLogEntity>,
    val oneOffClasses: List<OneOffClassEntity> = emptyList(),
    val classNotes: List<ClassNoteEntity> = emptyList(),
    val holidays: List<HolidayEntity> = emptyList(),
    val examDates: List<ExamDateEntity> = emptyList(),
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
data class SharedCourseItem(
    val localId: Long,
    val code: String,
    val name: String,
    val credits: Double = 3.0,
    val professorName: String = "",
    val isLab: Boolean = false
)

@Serializable
data class SharedTimetableSlot(
    val courseLocalId: Long,
    val dayOfWeek: Int,
    val startTime: Int,
    val endTime: Int,
    val roomNumber: String = "",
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
data class SharedTimetablePayload(
    val type: String = BackupManager.TYPE_TIMETABLE_SHARE,
    val version: Int = 2,
    val exportedAtEpochMs: Long = System.currentTimeMillis(),
    val semester: SharedSemesterMeta,
    val courses: List<SharedCourseItem>,
    val schedules: List<SharedTimetableSlot>,
    val examDates: List<SharedExamDateItem> = emptyList()
)

data class SharedTimetableExportFile(
    val fileName: String,
    val semesterName: String,
    val contentUri: Uri,
    val courseCount: Int,
    val slotCount: Int,
    val examDateCount: Int = 0
)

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
    private val preferences: UserPreferencesRepository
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

    /**
     * Creates a temporary `.unideck` file in app cache containing ONLY the currently active
     * semester's metadata, courses, and weekly timetable slots — with zero personal data.
     */
    suspend fun createSharedTimetableFile(): Result<SharedTimetableExportFile> = withContext(Dispatchers.IO) {
        runCatching {
            val activeSemester = dao.getCurrentSemesterSync()
                ?: dao.getAllSemestersSync().firstOrNull()
                ?: error("No active semester available to share")
            val semesterCourses = dao.getCoursesBySemesterSync(activeSemester.id)
            val semesterSchedules = dao.getSchedulesBySemesterSync(activeSemester.id)
            val semesterExamDates = dao.getExamDatesBySemesterSync(activeSemester.id)
            val payload = buildSharedTimetablePayload(
                semester = activeSemester,
                courses = semesterCourses,
                schedules = semesterSchedules,
                examDates = semesterExamDates
            )
            val serialized = encodeSharedTimetableJson(payload)

            val shareDir = File(context.cacheDir, SHARED_TIMETABLES_CACHE_DIR).apply {
                if (!exists()) mkdirs()
            }
            // Clean up any stale temporary share files before writing the fresh export
            shareDir.listFiles()?.forEach { oldFile ->
                if (oldFile.isFile && oldFile.name.endsWith(".$EXTENSION_UNIDECK")) {
                    runCatching { oldFile.delete() }
                }
            }

            val fileName = sharedTimetableFileName(activeSemester.name)
            val targetFile = File(shareDir, fileName)
            targetFile.writeText(serialized, Charsets.UTF_8)

            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                targetFile
            )
            SharedTimetableExportFile(
                fileName = fileName,
                semesterName = activeSemester.name,
                contentUri = contentUri,
                courseCount = payload.courses.size,
                slotCount = payload.schedules.size,
                examDateCount = payload.examDates.size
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
            }
        }
    }

    /**
     * Non-destructively merges a validated full backup payload into Room and DataStore.
     * Existing semesters, courses, timetable slots, attendance logs, marks, and settings are preserved.
     */
    suspend fun mergeBackupPayload(payload: UniDeckBackupPayload): Result<BackupMergeResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(payload.semesters.isNotEmpty()) { "Backup contains no semesters" }
                val mergeResult = dao.mergeBackupData(
                    incomingSemesters = payload.semesters,
                    incomingCourses = payload.courses,
                    incomingSchedules = payload.schedules,
                    incomingLogs = payload.attendanceLogs,
                    incomingOneOffClasses = payload.oneOffClasses,
                    incomingClassNotes = payload.classNotes,
                    incomingHolidays = payload.holidays,
                    incomingExamDates = payload.examDates
                )
                preferences.mergeBackupPreferences(
                    incoming = payload.preferences,
                    semesterIdMap = mergeResult.semesterIdMap
                )
                mergeResult
            }
        }

    /**
     * Strictly additive import for a shared semester timetable (`TIMETABLE_SHARE`).
     * Inserts a brand-new semester with freshly generated IDs without altering existing records or settings.
     */
    suspend fun importSharedTimetablePayload(
        payload: SharedTimetablePayload
    ): Result<SharedSemesterImportResult> = withContext(Dispatchers.IO) {
        runCatching {
            require(payload.semester.name.isNotBlank()) { "Shared semester has no name" }
            val courseEntities = payload.courses.map { c ->
                CourseEntity(
                    id = c.localId,
                    semesterId = 0L,
                    code = c.code,
                    name = c.name,
                    professorName = c.professorName,
                    credits = c.credits,
                    isLab = c.isLab
                )
            }
            val scheduleEntities = payload.schedules.map { s ->
                ClassScheduleEntity(
                    id = 0L,
                    courseId = s.courseLocalId,
                    semesterId = 0L,
                    dayOfWeek = s.dayOfWeek,
                    startTime = s.startTime,
                    endTime = s.endTime,
                    roomNumber = s.roomNumber,
                    componentType = s.componentType,
                    weight = s.weight
                )
            }
            val examEntities = payload.examDates.map { ex ->
                ExamDateEntity(
                    id = 0L,
                    semesterId = 0L,
                    startDateEpochDay = ex.startDateEpochDay,
                    endDateEpochDay = ex.endDateEpochDay,
                    type = ExamType.fromStorage(ex.type).name,
                    label = ex.label
                )
            }
            dao.importSharedSemester(
                semesterName = payload.semester.name,
                startDateEpochDay = payload.semester.startDateEpochDay,
                endDateEpochDay = payload.semester.endDateEpochDay,
                courses = courseEntities,
                schedules = scheduleEntities,
                examDates = examEntities
            )
        }
    }

    /**
     * Non-destructive merge import directly from a full backup URI.
     */
    suspend fun importBackupFromUri(uri: Uri): Result<BackupMergeResult> = withContext(Dispatchers.IO) {
        inspectBackupUri(uri).fold(
            onSuccess = { pending ->
                when (pending) {
                    is PendingBackupImport.FullBackup -> mergeBackupPayload(pending.payload)
                    is PendingBackupImport.TimetableShare -> Result.failure(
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

        fun buildSharedTimetablePayload(
            semester: SemesterEntity,
            courses: List<CourseEntity>,
            schedules: List<ClassScheduleEntity>,
            examDates: List<ExamDateEntity> = emptyList(),
            exportedAtEpochMs: Long = System.currentTimeMillis()
        ): SharedTimetablePayload {
            val semesterCourses = courses.filter { it.semesterId == semester.id }
            val allowedCourseIds = semesterCourses.mapTo(HashSet()) { it.id }
            val semesterSchedules = schedules.filter {
                it.semesterId == semester.id && it.courseId in allowedCourseIds
            }
            val semesterExamDates = examDates.filter { it.semesterId == semester.id }
            return SharedTimetablePayload(
                type = TYPE_TIMETABLE_SHARE,
                version = 2,
                exportedAtEpochMs = exportedAtEpochMs,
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
                        credits = c.credits,
                        professorName = c.professorName,
                        isLab = c.isLab
                    )
                },
                schedules = semesterSchedules.map { s ->
                    SharedTimetableSlot(
                        courseLocalId = s.courseId,
                        dayOfWeek = s.dayOfWeek,
                        startTime = s.startTime,
                        endTime = s.endTime,
                        roomNumber = s.roomNumber,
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
                }
            )
        }

        fun encodeSharedTimetableJson(payload: SharedTimetablePayload): String {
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
            require(semestersElement is JsonArray && semestersElement.isNotEmpty()) {
                "Backup contains no semesters"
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


