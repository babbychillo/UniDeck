package com.unideck.app.data.repository

import android.content.Context
import android.net.Uri
import com.unideck.app.backup.BackupManager
import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.ClassNoteEntity
import com.unideck.app.data.local.ClassScheduleEntity
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.ExamDateEntity
import com.unideck.app.data.local.ExamType
import com.unideck.app.data.local.HolidayEntity
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.data.local.UniDeckDao
import com.unideck.app.data.local.isDateWithinSemester
import com.unideck.app.data.local.isExamEpochDay
import com.unideck.app.data.prefs.UserPreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

data class ScheduledLogUndoEntry(
    val courseId: Long,
    val dateEpochDay: Long,
    val componentType: String,
    val previousLog: AttendanceLogEntity?,
    val createdLogId: Long?
)

data class BulkAttendanceSnapshot(
    val semesterId: Long = 0L,
    val dateEpochDay: Long = 0L,
    val previousHoliday: HolidayEntity? = null,
    val holidayModified: Boolean = false,
    val scheduledEntries: List<ScheduledLogUndoEntry>,
    val affectedCount: Int
)

data class AuditLogUndoSnapshot(
    val previousLog: AttendanceLogEntity? = null
)

class UniDeckRepository(
    private val context: Context,
    private val dao: UniDeckDao,
    val preferences: UserPreferencesRepository,
    val backupManager: BackupManager = BackupManager(context, dao, preferences)
) {

    val semesters: Flow<List<SemesterEntity>> = dao.observeSemesters()
    val allCourses: Flow<List<CourseEntity>> = dao.observeAllCourses()
    val allAttendanceLogs: Flow<List<AttendanceLogEntity>> = dao.observeAllAttendanceLogs()
    val allClassNotes: Flow<List<ClassNoteEntity>> = dao.observeAllClassNotes()
    val allExamDates: Flow<List<ExamDateEntity>> = dao.observeAllExamDates()
    val distinctProfessors: Flow<List<String>> = dao.observeDistinctProfessors()

    fun observeCoursesBySemester(semesterId: Long): Flow<List<CourseEntity>> =
        dao.observeCoursesBySemester(semesterId)

    fun observeSchedulesBySemester(semesterId: Long): Flow<List<ClassScheduleEntity>> =
        dao.observeSchedulesBySemester(semesterId)

    fun observeHolidaysBySemester(semesterId: Long): Flow<List<HolidayEntity>> =
        dao.observeHolidaysBySemester(semesterId)

    fun observeExamDatesBySemester(semesterId: Long): Flow<List<ExamDateEntity>> =
        dao.observeExamDatesBySemester(semesterId)

    fun observeCourse(courseId: Long): Flow<CourseEntity?> = dao.observeCourse(courseId)

    /**
     * Ensures clean first-launch state with a single empty Semester 1 (zero mock courses).
     */
    suspend fun ensureInitialSemester(): SemesterEntity {
        val existing = dao.getAllSemestersSync()
        if (existing.isEmpty()) {
            val id = dao.insertSemester(SemesterEntity(name = "Sem 1", isCurrent = true))
            return SemesterEntity(id = id, name = "Sem 1", isCurrent = true)
        }
        val current = existing.firstOrNull { it.isCurrent }
        if (current != null) return current
        val fallback = existing.first()
        dao.setActiveSemester(fallback.id)
        return fallback.copy(isCurrent = true)
    }

    suspend fun addSemester(
        name: String,
        makeCurrent: Boolean = true,
        startDateEpochDay: Long? = null,
        endDateEpochDay: Long? = null
    ): Long {
        val trimmed = name.trim().ifEmpty { "Semester" }
        val id = dao.insertSemester(
            SemesterEntity(
                name = trimmed,
                isCurrent = false,
                startDateEpochDay = startDateEpochDay,
                endDateEpochDay = endDateEpochDay
            )
        )
        if (makeCurrent) {
            dao.setActiveSemester(id)
        }
        return id
    }

    suspend fun updateSemester(semester: SemesterEntity) {
        val trimmed = semester.name.trim()
        if (trimmed.isNotEmpty()) {
            dao.updateSemester(semester.copy(name = trimmed))
        }
    }

    suspend fun renameSemester(semester: SemesterEntity, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isNotEmpty()) {
            dao.updateSemester(semester.copy(name = trimmed))
        }
    }

    suspend fun switchSemester(semesterId: Long) {
        dao.setActiveSemester(semesterId)
    }

    suspend fun deleteSemester(semester: SemesterEntity) {
        val all = dao.getAllSemestersSync()
        if (all.size <= 1) return // Keep at least one semester
        dao.deleteSemester(semester)
        getTimetablePdfFile(semester.id).delete()
        val remaining = dao.getAllSemestersSync()
        if (remaining.none { it.isCurrent } && remaining.isNotEmpty()) {
            dao.setActiveSemester(remaining.first().id)
        }
    }

    suspend fun saveCourse(course: CourseEntity): Long {
        return if (course.id == 0L) {
            dao.insertCourse(course)
        } else {
            dao.updateCourse(course)
            course.id
        }
    }

    suspend fun deleteCourse(course: CourseEntity) {
        dao.deleteCourse(course)
    }

    suspend fun saveSchedule(schedule: ClassScheduleEntity): Long {
        return if (schedule.id == 0L) {
            dao.insertSchedule(schedule)
        } else {
            dao.updateSchedule(schedule)
            schedule.id
        }
    }

    suspend fun deleteSchedule(schedule: ClassScheduleEntity) {
        dao.deleteSchedule(schedule)
    }

    suspend fun markScheduledAttendance(
        courseId: Long,
        dateEpochDay: Long,
        componentType: String,
        status: String
    ) {
        val normalizedStatus = AttendanceStatus.normalize(status)
        val existing = dao.findScheduledLog(courseId, dateEpochDay, componentType)
        val savedNote = dao.findClassNote(courseId, dateEpochDay, componentType)?.note.orEmpty()
        if (existing != null) {
            if (AttendanceStatus.normalize(existing.status) == normalizedStatus) {
                // Tapping active status toggles it off cleanly while preserving any saved class note
                if (existing.note.isNotBlank() && savedNote.isBlank()) {
                    dao.insertClassNote(
                        ClassNoteEntity(
                            courseId = courseId,
                            dateEpochDay = dateEpochDay,
                            componentType = componentType,
                            note = existing.note.trim()
                        )
                    )
                }
                dao.deleteAttendanceLog(existing)
            } else {
                dao.updateAttendanceLog(
                    existing.copy(
                        status = normalizedStatus,
                        note = existing.note.ifBlank { savedNote }
                    )
                )
            }
        } else {
            dao.insertAttendanceLog(
                AttendanceLogEntity(
                    courseId = courseId,
                    dateEpochDay = dateEpochDay,
                    status = normalizedStatus,
                    componentType = componentType,
                    isManualEntry = false,
                    note = savedNote
                )
            )
        }
    }

    suspend fun saveScheduledClassNote(
        courseId: Long,
        dateEpochDay: Long,
        componentType: String,
        rawNote: String
    ) {
        val cleaned = rawNote.trim()
        val existingNote = dao.findClassNote(courseId, dateEpochDay, componentType)
        if (cleaned.isEmpty()) {
            if (existingNote != null) dao.deleteClassNote(existingNote)
        } else {
            if (existingNote != null) {
                dao.updateClassNote(existingNote.copy(note = cleaned))
            } else {
                dao.insertClassNote(
                    ClassNoteEntity(
                        courseId = courseId,
                        dateEpochDay = dateEpochDay,
                        componentType = componentType,
                        note = cleaned
                    )
                )
            }
        }
        val existingLog = dao.findScheduledLog(courseId, dateEpochDay, componentType)
        if (existingLog != null && existingLog.note != cleaned) {
            dao.updateAttendanceLog(existingLog.copy(note = cleaned))
        }
    }

    suspend fun upsertHoliday(semesterId: Long, dateEpochDay: Long, name: String) {
        val cleaned = name.trim()
        val existing = dao.findHoliday(semesterId, dateEpochDay)
        if (existing != null) {
            dao.updateHoliday(existing.copy(name = cleaned))
        } else {
            dao.insertHoliday(
                HolidayEntity(
                    semesterId = semesterId,
                    dateEpochDay = dateEpochDay,
                    name = cleaned
                )
            )
        }
    }

    suspend fun clearHoliday(semesterId: Long, dateEpochDay: Long) {
        dao.deleteHolidayByDate(semesterId, dateEpochDay)
    }

    suspend fun saveExamDate(exam: ExamDateEntity): Long {
        val lo = minOf(exam.startDateEpochDay, exam.endDateEpochDay)
        val hi = maxOf(exam.startDateEpochDay, exam.endDateEpochDay)
        val normalized = exam.copy(
            startDateEpochDay = lo,
            endDateEpochDay = hi,
            type = ExamType.fromStorage(exam.type).name,
            label = exam.label.trim().take(80)
        )
        return if (normalized.id == 0L) {
            dao.insertExamDate(normalized)
        } else {
            dao.updateExamDate(normalized)
            normalized.id
        }
    }

    suspend fun deleteExamDate(exam: ExamDateEntity) {
        dao.deleteExamDate(exam)
    }

    suspend fun deleteExamDateById(examId: Long) {
        dao.deleteExamDateById(examId)
    }

    suspend fun addManualAttendance(
        courseId: Long,
        dateEpochDay: Long,
        status: String,
        componentType: String
    ): Long {
        return dao.insertAttendanceLog(
            AttendanceLogEntity(
                courseId = courseId,
                dateEpochDay = dateEpochDay,
                status = AttendanceStatus.normalize(status),
                componentType = componentType,
                isManualEntry = true
            )
        )
    }

    suspend fun updateAttendanceLogStatus(logId: Long, newStatus: String) {
        updateAttendanceLogStatusWithUndo(logId, newStatus)
    }

    suspend fun updateAttendanceLogStatusWithUndo(logId: Long, newStatus: String): AuditLogUndoSnapshot? {
        val normalized = AttendanceStatus.normalize(newStatus)
        val existing = dao.getAttendanceLogById(logId) ?: return null
        if (AttendanceStatus.normalize(existing.status) == normalized) return null
        dao.updateAttendanceLog(existing.copy(status = normalized))
        return AuditLogUndoSnapshot(previousLog = existing)
    }

    suspend fun deleteAttendanceLog(logId: Long) {
        deleteAttendanceLogWithUndo(logId)
    }

    suspend fun deleteAttendanceLogWithUndo(logId: Long): AuditLogUndoSnapshot? {
        val existing = dao.getAttendanceLogById(logId) ?: return null
        dao.deleteAttendanceLogById(logId)
        return AuditLogUndoSnapshot(previousLog = existing)
    }

    suspend fun restoreAuditLogSnapshot(snapshot: AuditLogUndoSnapshot) {
        snapshot.previousLog?.let { dao.insertAttendanceLog(it) }
    }

    suspend fun bulkMarkDayAttendance(
        semesterId: Long,
        dateEpochDay: Long,
        targetStatus: String,
        holidayName: String? = null
    ): BulkAttendanceSnapshot {
        val date = LocalDate.ofEpochDay(dateEpochDay)
        val semester = dao.getAllSemestersSync().firstOrNull { it.id == semesterId }
        val withinSemester = semester?.isDateWithinSemester(dateEpochDay) ?: true
        val isExamDay = dao.getExamDatesBySemesterSync(semesterId).isExamEpochDay(dateEpochDay)
        val daySchedules = if (withinSemester && !isExamDay) {
            dao.getSchedulesBySemesterSync(semesterId)
                .filter { it.dayOfWeek == date.dayOfWeek.value }
                .distinctBy { Triple(it.courseId, it.componentType, dateEpochDay) }
        } else {
            emptyList()
        }
        val normalizedTarget = AttendanceStatus.normalize(targetStatus)
        val previousHoliday = dao.findHoliday(semesterId, dateEpochDay)
        var holidayModified = false
        if (normalizedTarget == AttendanceStatus.CANCELLED) {
            upsertHoliday(semesterId, dateEpochDay, holidayName.orEmpty())
            holidayModified = true
        } else if (normalizedTarget == AttendanceStatus.PRESENT && previousHoliday != null) {
            clearHoliday(semesterId, dateEpochDay)
            holidayModified = true
        }

        val scheduledUndo = mutableListOf<ScheduledLogUndoEntry>()
        for (slot in daySchedules) {
            val existing = dao.findScheduledLog(slot.courseId, dateEpochDay, slot.componentType)
            val savedNote = dao.findClassNote(slot.courseId, dateEpochDay, slot.componentType)?.note.orEmpty()
            if (existing != null) {
                scheduledUndo.add(
                    ScheduledLogUndoEntry(
                        courseId = slot.courseId,
                        dateEpochDay = dateEpochDay,
                        componentType = slot.componentType,
                        previousLog = existing,
                        createdLogId = null
                    )
                )
                if (AttendanceStatus.normalize(existing.status) != normalizedTarget) {
                    dao.updateAttendanceLog(existing.copy(status = normalizedTarget, note = existing.note.ifBlank { savedNote }))
                }
            } else {
                val createdId = dao.insertAttendanceLog(
                    AttendanceLogEntity(
                        courseId = slot.courseId,
                        dateEpochDay = dateEpochDay,
                        status = normalizedTarget,
                        componentType = slot.componentType,
                        isManualEntry = false,
                        note = savedNote
                    )
                )
                scheduledUndo.add(
                    ScheduledLogUndoEntry(
                        courseId = slot.courseId,
                        dateEpochDay = dateEpochDay,
                        componentType = slot.componentType,
                        previousLog = null,
                        createdLogId = createdId
                    )
                )
            }
        }

        return BulkAttendanceSnapshot(
            semesterId = semesterId,
            dateEpochDay = dateEpochDay,
            previousHoliday = previousHoliday,
            holidayModified = holidayModified,
            scheduledEntries = scheduledUndo,
            affectedCount = scheduledUndo.size
        )
    }

    suspend fun restoreBulkAttendanceSnapshot(snapshot: BulkAttendanceSnapshot) {
        if (snapshot.holidayModified && snapshot.semesterId != 0L) {
            if (snapshot.previousHoliday != null) {
                dao.insertHoliday(snapshot.previousHoliday)
            } else {
                dao.deleteHolidayByDate(snapshot.semesterId, snapshot.dateEpochDay)
            }
        }
        for (entry in snapshot.scheduledEntries) {
            if (entry.previousLog != null) {
                dao.insertAttendanceLog(entry.previousLog)
            } else if (entry.createdLogId != null) {
                dao.deleteAttendanceLogById(entry.createdLogId)
            }
        }
    }

    // --- Offline Per-Semester Timetable PDF ---
    fun getTimetablePdfFile(semesterId: Long): File {
        val dir = File(context.filesDir, "timetables")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "sem_$semesterId.pdf")
    }

    suspend fun importTimetablePdf(semesterId: Long, sourceUri: Uri): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val target = getTimetablePdfFile(semesterId)
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    target.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: error("Unable to read selected PDF")
                target
            }
        }

    suspend fun removeTimetablePdf(semesterId: Long) = withContext(Dispatchers.IO) {
        getTimetablePdfFile(semesterId).delete()
    }

    // --- Local .unideck / .json Export, Inspection, Non-Destructive Merge & Rolling Backup ---
    suspend fun exportBackupToUri(uri: Uri): Result<Unit> =
        backupManager.exportBackupToUri(uri)

    suspend fun inspectBackupUri(uri: Uri): Result<com.unideck.app.backup.PendingBackupImport> =
        backupManager.inspectBackupUri(uri)

    suspend fun importBackupPayload(
        payload: com.unideck.app.backup.UniDeckBackupPayload,
        mode: com.unideck.app.backup.ImportMode = com.unideck.app.backup.ImportMode.MERGE
    ): Result<com.unideck.app.data.local.BackupMergeResult> =
        backupManager.importBackupPayload(payload, mode)

    suspend fun mergeBackupPayload(
        payload: com.unideck.app.backup.UniDeckBackupPayload
    ): Result<com.unideck.app.data.local.BackupMergeResult> =
        backupManager.mergeBackupPayload(payload)

    suspend fun createSharedTimetableFile(): Result<com.unideck.app.backup.SharedTimetableExportFile> =
        backupManager.createSharedTimetableFile()

    suspend fun importSharedTimetablePayload(
        payload: com.unideck.app.backup.SharedTimetablePayload
    ): Result<com.unideck.app.data.local.SharedSemesterImportResult> =
        backupManager.importSharedTimetablePayload(payload)

    suspend fun importBackupFromUri(uri: Uri): Result<com.unideck.app.data.local.BackupMergeResult> =
        backupManager.importBackupFromUri(uri)

    suspend fun performDailyLocalBackup(treeUri: Uri): Result<String> =
        backupManager.writeDailyRollingBackup(treeUri)
}
