package com.unideck.app.data.repository

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import com.unideck.app.backup.BackupManager
import com.unideck.app.domain.TimetableImageValidationResult
import com.unideck.app.domain.TimetableImageValidator
import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.ClassNoteEntity
import com.unideck.app.data.local.ClassScheduleEntity
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.ExamDateEntity
import com.unideck.app.data.local.ExamType
import com.unideck.app.data.local.HolidayEntity
import com.unideck.app.data.local.OneOffClassEntity
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.data.local.UniDeckDao
import com.unideck.app.data.local.isDateWithinSemester
import com.unideck.app.data.local.isExamEpochDay
import com.unideck.app.data.local.splitByWeight
import com.unideck.app.data.prefs.UserPreferencesRepository
import com.unideck.app.data.prefs.effectiveDayOfWeek
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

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
    val holidayRange: Pair<Long, Long>? = null,
    val previousHolidaysInRange: List<HolidayEntity> = emptyList(),
    val clearedDayLogs: List<AttendanceLogEntity> = emptyList(),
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
    val allSchedules: Flow<List<ClassScheduleEntity>> = dao.observeAllSchedules()
    val allAttendanceLogs: Flow<List<AttendanceLogEntity>> = dao.observeAllAttendanceLogs()
    val allClassNotes: Flow<List<ClassNoteEntity>> = dao.observeAllClassNotes()
    val allExamDates: Flow<List<ExamDateEntity>> = dao.observeAllExamDates()
    val distinctProfessors: Flow<List<String>> = dao.observeDistinctProfessors()

    fun observeCoursesBySemester(semesterId: Long): Flow<List<CourseEntity>> =
        dao.observeCoursesBySemester(semesterId)

    fun observeSchedulesBySemester(semesterId: Long): Flow<List<ClassScheduleEntity>> =
        dao.observeSchedulesBySemester(semesterId)

    fun observeOneOffClassesBySemester(semesterId: Long): Flow<List<OneOffClassEntity>> =
        dao.observeOneOffClassesBySemester(semesterId)

    val allHolidays: Flow<List<HolidayEntity>> = dao.observeAllHolidays()

    fun observeHolidaysBySemester(semesterId: Long): Flow<List<HolidayEntity>> =
        dao.observeAllHolidays()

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
        val fallbackSemId = all.firstOrNull { it.id != semester.id }?.id
        if (fallbackSemId != null) {
            dao.reassignHolidaysSemester(semester.id, fallbackSemId)
        }
        dao.deleteSemester(semester)
        getTimetablePdfFile(semester.id).delete()
        deleteTimetableImageFiles(semester.id)
        val remaining = dao.getAllSemestersSync()
        if (remaining.none { it.isCurrent } && remaining.isNotEmpty()) {
            dao.setActiveSemester(remaining.first().id)
        }
    }

    suspend fun saveCourse(course: CourseEntity): Long {
        return dao.saveCourseAndSyncProfessor(course)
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
        status: String,
        partStartTime: Int? = null,
        partEndTime: Int? = null,
        allowLegacyFallback: Boolean = true
    ) {
        val normalizedStatus = AttendanceStatus.normalize(status)
        val hasPartWindow = partStartTime != null && partEndTime != null
        val existing = if (hasPartWindow) {
            dao.findScheduledLogByTime(
                courseId = courseId,
                dateEpochDay = dateEpochDay,
                componentType = componentType,
                customStartTime = partStartTime,
                customEndTime = partEndTime
            ) ?: if (allowLegacyFallback) {
                dao.findLegacyUntimedScheduledLogs(courseId, dateEpochDay, componentType).firstOrNull()
            } else {
                null
            }
        } else {
            dao.findScheduledLog(courseId, dateEpochDay, componentType)
        }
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
                        note = existing.note.ifBlank { savedNote },
                        customStartTime = if (hasPartWindow) partStartTime else existing.customStartTime,
                        customEndTime = if (hasPartWindow) partEndTime else existing.customEndTime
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
                    note = savedNote,
                    customStartTime = if (hasPartWindow) partStartTime else null,
                    customEndTime = if (hasPartWindow) partEndTime else null
                )
            )
        }
    }

    suspend fun addOneOffExtraClass(
        semesterId: Long,
        courseId: Long,
        dateEpochDay: Long,
        componentType: String,
        startTime: Int,
        endTime: Int,
        note: String
    ): Long {
        val safeStart = startTime.coerceIn(0, 1439)
        val safeEnd = endTime.coerceIn(0, 1440).let {
            if (it <= safeStart) (safeStart + 60).coerceAtMost(1440) else it
        }
        return dao.insertOneOffClass(
            OneOffClassEntity(
                courseId = courseId,
                semesterId = semesterId,
                dateEpochDay = dateEpochDay,
                startTime = safeStart,
                endTime = safeEnd,
                componentType = componentType,
                attendanceLogId = null,
                note = note.trim()
            )
        )
    }

    suspend fun markOneOffExtraClass(oneOffId: Long, status: String) {
        val oneOff = dao.getOneOffClassById(oneOffId) ?: return
        val normalized = AttendanceStatus.normalize(status)
        val existingLog = oneOff.attendanceLogId?.let { dao.getAttendanceLogById(it) }
        if (existingLog != null) {
            if (AttendanceStatus.normalize(existingLog.status) == normalized) {
                dao.deleteAttendanceLogById(existingLog.id)
                dao.updateOneOffClass(oneOff.copy(attendanceLogId = null))
            } else {
                dao.updateAttendanceLog(
                    existingLog.copy(
                        status = normalized,
                        note = existingLog.note.ifBlank { oneOff.note }
                    )
                )
            }
        } else {
            val newLogId = dao.insertAttendanceLog(
                AttendanceLogEntity(
                    courseId = oneOff.courseId,
                    dateEpochDay = oneOff.dateEpochDay,
                    status = normalized,
                    componentType = oneOff.componentType,
                    isManualEntry = true,
                    note = oneOff.note,
                    isExtraClass = true,
                    customStartTime = oneOff.startTime,
                    customEndTime = oneOff.endTime
                )
            )
            dao.updateOneOffClass(oneOff.copy(attendanceLogId = newLogId))
        }
    }

    suspend fun updateOneOffExtraClassNote(oneOffId: Long, rawNote: String) {
        val oneOff = dao.getOneOffClassById(oneOffId) ?: return
        val cleaned = rawNote.trim()
        dao.updateOneOffClass(oneOff.copy(note = cleaned))
        val linkedLog = oneOff.attendanceLogId?.let { dao.getAttendanceLogById(it) }
        if (linkedLog != null && linkedLog.note != cleaned) {
            dao.updateAttendanceLog(linkedLog.copy(note = cleaned))
        }
    }

    suspend fun deleteOneOffExtraClass(oneOffId: Long) {
        val oneOff = dao.getOneOffClassById(oneOffId) ?: return
        oneOff.attendanceLogId?.let { dao.deleteAttendanceLogById(it) }
        dao.deleteOneOffClassById(oneOffId)
    }

    suspend fun markLegacyExtraClassLog(logId: Long, status: String) {
        val existing = dao.getAttendanceLogById(logId) ?: return
        val normalized = AttendanceStatus.normalize(status)
        if (AttendanceStatus.normalize(existing.status) != normalized) {
            dao.updateAttendanceLog(existing.copy(status = normalized))
        }
    }

    suspend fun updateLegacyExtraClassNote(logId: Long, rawNote: String) {
        val existing = dao.getAttendanceLogById(logId) ?: return
        val cleaned = rawNote.trim()
        if (existing.note != cleaned) {
            dao.updateAttendanceLog(existing.copy(note = cleaned))
        }
    }

    suspend fun deleteLegacyExtraClassLog(logId: Long) {
        dao.deleteAttendanceLogById(logId)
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
        val matchingLogs = dao.getAllAttendanceLogsSync().filter {
            !it.isManualEntry &&
                it.courseId == courseId &&
                it.dateEpochDay == dateEpochDay &&
                it.componentType.equals(componentType, ignoreCase = true)
        }
        for (log in matchingLogs) {
            if (log.note != cleaned) {
                dao.updateAttendanceLog(log.copy(note = cleaned))
            }
        }
    }

    suspend fun upsertHoliday(semesterId: Long, dateEpochDay: Long, name: String) {
        val cleaned = name.trim()
        val existing = dao.findHolidayByDate(dateEpochDay)
        if (existing != null) {
            dao.updateHoliday(existing.copy(name = cleaned))
        } else {
            val resolvedSemId = if (semesterId > 0L) {
                semesterId
            } else {
                dao.getAllSemestersSync().firstOrNull()?.id ?: return
            }
            dao.insertHoliday(
                HolidayEntity(
                    semesterId = resolvedSemId,
                    dateEpochDay = dateEpochDay,
                    name = cleaned
                )
            )
        }
    }

    suspend fun clearHoliday(semesterId: Long, dateEpochDay: Long) {
        dao.deleteHolidayByDate(dateEpochDay)
    }

    suspend fun upsertHolidayRange(
        semesterId: Long,
        startEpochDay: Long,
        endEpochDay: Long,
        name: String
    ) {
        val lo = minOf(startEpochDay, endEpochDay)
        val hi = maxOf(startEpochDay, endEpochDay)
        dao.deletePresentAbsentLogsInDateRange(lo, hi)
        dao.upsertHolidays(
            semesterId = semesterId,
            startEpochDay = lo,
            endEpochDay = hi,
            name = name
        )
    }

    suspend fun upsertHolidayRangeWithUndo(
        semesterId: Long,
        startEpochDay: Long,
        endEpochDay: Long,
        name: String
    ): BulkAttendanceSnapshot {
        val lo = minOf(startEpochDay, endEpochDay)
        val hi = maxOf(startEpochDay, endEpochDay)
        val previousHolidays = dao.getAllHolidaysSync().filter { it.dateEpochDay in lo..hi }
        val priorLogs = dao.getAttendanceLogsByDateRangeSync(lo, hi)
            .filter {
                val norm = AttendanceStatus.normalize(it.status)
                norm == AttendanceStatus.PRESENT || norm == AttendanceStatus.ABSENT
            }
        if (priorLogs.isNotEmpty()) {
            dao.deletePresentAbsentLogsInDateRange(lo, hi)
        }
        dao.upsertHolidays(
            semesterId = semesterId,
            startEpochDay = lo,
            endEpochDay = hi,
            name = name
        )
        return BulkAttendanceSnapshot(
            semesterId = semesterId,
            dateEpochDay = lo,
            holidayModified = true,
            holidayRange = lo to hi,
            previousHolidaysInRange = previousHolidays,
            clearedDayLogs = priorLogs,
            scheduledEntries = emptyList(),
            affectedCount = priorLogs.size
        )
    }

    suspend fun clearHolidayRange(
        semesterId: Long,
        startEpochDay: Long,
        endEpochDay: Long
    ) {
        val lo = minOf(startEpochDay, endEpochDay)
        val hi = maxOf(startEpochDay, endEpochDay)
        dao.deleteHolidayRange(lo, hi)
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

    suspend fun snapshotScheduledSlotLog(
        courseId: Long,
        dateEpochDay: Long,
        componentType: String,
        partStartTime: Int? = null,
        partEndTime: Int? = null,
        allowLegacyFallback: Boolean = true
    ): AttendanceLogEntity? {
        val hasPartWindow = partStartTime != null && partEndTime != null
        return if (hasPartWindow) {
            dao.findScheduledLogByTime(
                courseId = courseId,
                dateEpochDay = dateEpochDay,
                componentType = componentType,
                customStartTime = partStartTime,
                customEndTime = partEndTime
            ) ?: if (allowLegacyFallback) {
                dao.findLegacyUntimedScheduledLogs(courseId, dateEpochDay, componentType).firstOrNull()
            } else {
                null
            }
        } else {
            dao.findScheduledLog(courseId, dateEpochDay, componentType)
        }
    }

    suspend fun snapshotOneOffLog(oneOffId: Long): AttendanceLogEntity? {
        val oneOff = dao.getOneOffClassById(oneOffId) ?: return null
        return oneOff.attendanceLogId?.let { dao.getAttendanceLogById(it) }
    }

    suspend fun snapshotLogById(logId: Long): AttendanceLogEntity? =
        dao.getAttendanceLogById(logId)

    suspend fun restoreSingleSlotAttendance(
        courseId: Long,
        dateEpochDay: Long,
        componentType: String,
        previousLog: AttendanceLogEntity?,
        partStartTime: Int? = null,
        partEndTime: Int? = null,
        allowLegacyFallback: Boolean = true,
        oneOffClassId: Long? = null,
        legacyExtraLogId: Long? = null
    ) {
        if (oneOffClassId != null) {
            val oneOff = dao.getOneOffClassById(oneOffClassId) ?: return
            val currentLogId = oneOff.attendanceLogId
            if (previousLog != null) {
                val restoredId = dao.insertAttendanceLog(previousLog)
                dao.updateOneOffClass(oneOff.copy(attendanceLogId = if (previousLog.id != 0L) previousLog.id else restoredId))
            } else {
                if (currentLogId != null) {
                    dao.deleteAttendanceLogById(currentLogId)
                }
                dao.updateOneOffClass(oneOff.copy(attendanceLogId = null))
            }
            return
        }
        if (legacyExtraLogId != null) {
            if (previousLog != null) {
                dao.insertAttendanceLog(previousLog)
            } else {
                dao.deleteAttendanceLogById(legacyExtraLogId)
            }
            return
        }
        if (previousLog != null) {
            dao.insertAttendanceLog(previousLog)
        } else {
            val created = snapshotScheduledSlotLog(
                courseId = courseId,
                dateEpochDay = dateEpochDay,
                componentType = componentType,
                partStartTime = partStartTime,
                partEndTime = partEndTime,
                allowLegacyFallback = allowLegacyFallback
            )
            created?.let { dao.deleteAttendanceLogById(it.id) }
        }
    }

    /**
     * Unified transactional bulk mark for a day's classes & scheduled extra classes.
     * When [targetStatus] is `PRESENT`:
     * - Preserves and skips rows already marked `CANCELLED` (never overwrites or hides them).
     * - Skips rows already marked `PRESENT` with matching start/end times so repeat taps are
     *   true no-ops (`affectedCount == 0`) and never overwrite a valid Undo snapshot.
     */
    suspend fun bulkMarkDayAttendance(
        semesterId: Long,
        dateEpochDay: Long,
        targetStatus: String,
        holidayName: String? = null,
        weekendDaySwaps: Map<Long, String> = emptyMap(),
        clearHolidayOnPresent: Boolean = true
    ): BulkAttendanceSnapshot {
        val semester = dao.getAllSemestersSync().firstOrNull { it.id == semesterId }
        val withinSemester = semester?.isDateWithinSemester(dateEpochDay) ?: true
        val isExamDay = dao.getExamDatesBySemesterSync(semesterId).isExamEpochDay(dateEpochDay)
        val normalizedTarget = AttendanceStatus.normalize(targetStatus)
        val previousHoliday = dao.findHolidayByDate(dateEpochDay)
        var holidayModified = false
        var clearedDayLogs: List<AttendanceLogEntity> = emptyList()
        if (normalizedTarget == AttendanceStatus.CANCELLED) {
            clearedDayLogs = dao.getAttendanceLogsByDateRangeSync(dateEpochDay, dateEpochDay)
                .filter {
                    val norm = AttendanceStatus.normalize(it.status)
                    norm == AttendanceStatus.PRESENT || norm == AttendanceStatus.ABSENT
                }
            if (clearedDayLogs.isNotEmpty()) {
                dao.deletePresentAbsentLogsInDateRange(dateEpochDay, dateEpochDay)
            }
            upsertHoliday(semesterId, dateEpochDay, holidayName.orEmpty())
            holidayModified = true
        } else if (normalizedTarget == AttendanceStatus.PRESENT && previousHoliday != null && clearHolidayOnPresent) {
            clearHoliday(semesterId, dateEpochDay)
            holidayModified = true
        }

        val hasHoliday = dao.findHolidayByDate(dateEpochDay) != null
        val effectiveDow = weekendDaySwaps.effectiveDayOfWeek(dateEpochDay).value
        val dayParts = if (withinSemester && !isExamDay && !hasHoliday) {
            dao.getSchedulesBySemesterSync(semesterId)
                .filter { it.dayOfWeek == effectiveDow }
                .flatMap { it.splitByWeight() }
        } else {
            emptyList()
        }

        val scheduledUndo = mutableListOf<ScheduledLogUndoEntry>()
        val consumedLegacyIds = HashSet<Long>()
        for (part in dayParts) {
            val courseId = part.schedule.courseId
            val componentType = part.schedule.componentType
            val existing = dao.findScheduledLogByTime(
                courseId = courseId,
                dateEpochDay = dateEpochDay,
                componentType = componentType,
                customStartTime = part.startTime,
                customEndTime = part.endTime
            ) ?: if (part.partIndex == 0) {
                dao.findLegacyUntimedScheduledLogs(courseId, dateEpochDay, componentType)
                    .firstOrNull { it.id !in consumedLegacyIds }
                    ?.also { consumedLegacyIds.add(it.id) }
            } else {
                null
            }
            val savedNote = dao.findClassNote(courseId, dateEpochDay, componentType)?.note.orEmpty()
            if (existing != null) {
                val existingStatus = AttendanceStatus.normalize(existing.status)
                // Critical invariant: never overwrite CANCELLED rows when marking all PRESENT
                if (normalizedTarget == AttendanceStatus.PRESENT && existingStatus == AttendanceStatus.CANCELLED) {
                    continue
                }
                val needsMutation = existingStatus != normalizedTarget ||
                    existing.customStartTime != part.startTime ||
                    existing.customEndTime != part.endTime
                if (needsMutation) {
                    scheduledUndo.add(
                        ScheduledLogUndoEntry(
                            courseId = courseId,
                            dateEpochDay = dateEpochDay,
                            componentType = componentType,
                            previousLog = existing,
                            createdLogId = null
                        )
                    )
                    dao.updateAttendanceLog(
                        existing.copy(
                            status = normalizedTarget,
                            note = existing.note.ifBlank { savedNote },
                            customStartTime = part.startTime,
                            customEndTime = part.endTime
                        )
                    )
                }
            } else {
                val createdId = dao.insertAttendanceLog(
                    AttendanceLogEntity(
                        courseId = courseId,
                        dateEpochDay = dateEpochDay,
                        status = normalizedTarget,
                        componentType = componentType,
                        isManualEntry = false,
                        note = savedNote,
                        customStartTime = part.startTime,
                        customEndTime = part.endTime
                    )
                )
                scheduledUndo.add(
                    ScheduledLogUndoEntry(
                        courseId = courseId,
                        dateEpochDay = dateEpochDay,
                        componentType = componentType,
                        previousLog = null,
                        createdLogId = createdId
                    )
                )
            }
        }

        // Also handle scheduled extra (one-off) classes on the same day when marking all PRESENT
        if (normalizedTarget == AttendanceStatus.PRESENT && !hasHoliday) {
            val dayOneOffs = dao.getAllOneOffClassesSync()
                .filter { it.semesterId == semesterId && it.dateEpochDay == dateEpochDay }
            for (extra in dayOneOffs) {
                val existingLog = extra.attendanceLogId?.let { dao.getAttendanceLogById(it) }
                if (existingLog != null) {
                    val existingStatus = AttendanceStatus.normalize(existingLog.status)
                    // Skip already CANCELLED or already PRESENT extra classes
                    if (existingStatus == AttendanceStatus.CANCELLED || existingStatus == AttendanceStatus.PRESENT) {
                        continue
                    }
                    scheduledUndo.add(
                        ScheduledLogUndoEntry(
                            courseId = extra.courseId,
                            dateEpochDay = dateEpochDay,
                            componentType = extra.componentType,
                            previousLog = existingLog,
                            createdLogId = null
                        )
                    )
                    dao.updateAttendanceLog(existingLog.copy(status = AttendanceStatus.PRESENT))
                } else {
                    val newLogId = dao.insertAttendanceLog(
                        AttendanceLogEntity(
                            courseId = extra.courseId,
                            dateEpochDay = dateEpochDay,
                            status = AttendanceStatus.PRESENT,
                            componentType = extra.componentType,
                            isManualEntry = true,
                            note = extra.note,
                            isExtraClass = true,
                            customStartTime = extra.startTime,
                            customEndTime = extra.endTime
                        )
                    )
                    dao.updateOneOffClass(extra.copy(attendanceLogId = newLogId))
                    scheduledUndo.add(
                        ScheduledLogUndoEntry(
                            courseId = extra.courseId,
                            dateEpochDay = dateEpochDay,
                            componentType = extra.componentType,
                            previousLog = null,
                            createdLogId = newLogId
                        )
                    )
                }
            }
        }

        return BulkAttendanceSnapshot(
            semesterId = semesterId,
            dateEpochDay = dateEpochDay,
            previousHoliday = previousHoliday,
            holidayModified = holidayModified,
            clearedDayLogs = clearedDayLogs,
            scheduledEntries = scheduledUndo,
            affectedCount = scheduledUndo.size + clearedDayLogs.size
        )
    }

    suspend fun restoreBulkAttendanceSnapshot(snapshot: BulkAttendanceSnapshot) {
        if (snapshot.holidayModified) {
            val range = snapshot.holidayRange
            if (range != null) {
                dao.deleteHolidayRange(range.first, range.second)
                if (snapshot.previousHolidaysInRange.isNotEmpty()) {
                    dao.insertHolidays(snapshot.previousHolidaysInRange)
                }
            } else if (snapshot.previousHoliday != null) {
                dao.insertHoliday(snapshot.previousHoliday)
            } else {
                dao.deleteHolidayByDate(snapshot.dateEpochDay)
            }
        }
        for (log in snapshot.clearedDayLogs) {
            dao.insertAttendanceLog(log)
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
                val temp = File(target.parentFile, "${target.name}.tmp")
                try {
                    val bytesWritten = context.contentResolver.openInputStream(sourceUri)?.use { input ->
                        temp.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    } ?: error("Unable to read selected PDF")
                    if (bytesWritten <= 0L) {
                        error("Selected PDF file is empty")
                    }
                    val header = ByteArray(5)
                    val readCount = temp.inputStream().use { it.read(header) }
                    if (readCount < 5 || String(header, Charsets.US_ASCII) != "%PDF-") {
                        error("Selected file is not a valid PDF document")
                    }
                    if (target.exists()) {
                        target.delete()
                    }
                    if (!temp.renameTo(target)) {
                        temp.copyTo(target, overwrite = true)
                        temp.delete()
                    }
                    target
                } catch (e: Throwable) {
                    temp.delete()
                    throw e
                }
            }
        }

    suspend fun removeTimetablePdf(semesterId: Long) = withContext(Dispatchers.IO) {
        getTimetablePdfFile(semesterId).delete()
    }

    // --- Offline Per-Semester Timetable Image (.jpg / .jpeg / .png, additive to PDF) ---
    private fun getTimetablesDir(): File {
        val dir = File(context.filesDir, "timetables")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun deleteTimetableImageFiles(semesterId: Long) {
        val dir = getTimetablesDir()
        TimetableImageValidator.SUPPORTED_EXTENSIONS.forEach { ext ->
            val file = File(dir, TimetableImageValidator.savedFileName(semesterId, ext))
            if (file.exists()) file.delete()
        }
    }

    fun getTimetableImageFile(semesterId: Long): File? {
        val dir = getTimetablesDir()
        return TimetableImageValidator.SUPPORTED_EXTENSIONS
            .map { ext -> File(dir, TimetableImageValidator.savedFileName(semesterId, ext)) }
            .firstOrNull { it.exists() && it.length() > 0L }
    }

    private fun queryDisplayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else {
                null
            }
        }
    }.getOrNull() ?: uri.lastPathSegment

    suspend fun importTimetableImage(semesterId: Long, sourceUri: Uri): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val displayName = queryDisplayName(sourceUri)
                val mimeType = context.contentResolver.getType(sourceUri)
                TimetableImageValidator.precheckMetadata(displayName, mimeType)?.let { message ->
                    error(message)
                }

                val dir = getTimetablesDir()
                val temp = File(dir, "sem_${semesterId}_image.tmp")
                try {
                    val bytesWritten = context.contentResolver.openInputStream(sourceUri)?.use { input ->
                        temp.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    } ?: error("Unable to read selected image")
                    if (bytesWritten <= 0L) {
                        error("Selected image file is empty")
                    }

                    val header = ByteArray(12)
                    val readCount = temp.inputStream().use { it.read(header) }
                    val validation = TimetableImageValidator.validateHeaderAndResolveExtension(
                        header = header,
                        byteCount = readCount,
                        displayName = displayName,
                        mimeType = mimeType
                    )
                    val valid = when (validation) {
                        is TimetableImageValidationResult.Valid -> validation
                        is TimetableImageValidationResult.Invalid -> error(validation.message)
                    }

                    val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(temp.absolutePath, boundsOpts)
                    if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) {
                        error(TimetableImageValidator.CORRUPTED_FILE_MESSAGE)
                    }

                    val target = File(dir, TimetableImageValidator.savedFileName(semesterId, valid.normalizedExtension))
                    // Remove any previous saved image for this semester without touching the semester PDF.
                    deleteTimetableImageFiles(semesterId)
                    if (!temp.renameTo(target)) {
                        temp.copyTo(target, overwrite = true)
                        temp.delete()
                    }
                    target
                } catch (e: Throwable) {
                    temp.delete()
                    throw e
                }
            }
        }

    suspend fun removeTimetableImage(semesterId: Long) = withContext(Dispatchers.IO) {
        deleteTimetableImageFiles(semesterId)
    }

    // --- Parsed Exam Papers (Room-backed, included in .unideck backups) ---
    fun observeAllExamPapers(): Flow<List<com.unideck.app.data.local.ExamPaperEntity>> =
        dao.observeAllExamPapers()

    fun observeExamPapersByCourse(courseId: Long): Flow<List<com.unideck.app.data.local.ExamPaperEntity>> =
        dao.observeExamPapersByCourse(courseId)

    suspend fun saveExamPaper(paper: com.unideck.app.data.local.ExamPaperEntity): Long =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            if (paper.id == 0L) {
                dao.insertExamPaper(paper.copy(createdAtEpochMs = now, updatedAtEpochMs = now))
            } else {
                dao.updateExamPaper(paper.copy(updatedAtEpochMs = now))
                paper.id
            }
        }

    suspend fun deleteExamPaper(paper: com.unideck.app.data.local.ExamPaperEntity) =
        withContext(Dispatchers.IO) {
            dao.deleteExamPaper(paper)
        }

    // --- Local PYQ Vault (.pdf / .jpg / .jpeg / .png, excluded from .unideck backups) ---
    private fun getPyqVaultDir(semesterId: Long, courseId: Long): File {
        val dir = File(context.filesDir, "pyq_vault/sem_${semesterId}_course_${courseId}")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun observePyqFilesByCourse(courseId: Long): Flow<List<com.unideck.app.data.local.PyqFileEntity>> =
        dao.observePyqFilesByCourse(courseId)

    fun getPyqFile(entity: com.unideck.app.data.local.PyqFileEntity): File =
        File(getPyqVaultDir(entity.semesterId, entity.courseId), entity.fileName)

    suspend fun importPyqFile(
        semesterId: Long,
        courseId: Long,
        sourceUri: Uri,
        label: String,
        yearTag: String
    ): Result<com.unideck.app.data.local.PyqFileEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val displayName = queryDisplayName(sourceUri)
            val mimeType = context.contentResolver.getType(sourceUri)?.trim()?.lowercase()
            val ext = TimetableImageValidator.extractExtension(displayName)
            val isPdfHint = ext == "pdf" || mimeType == "application/pdf"
            val dir = getPyqVaultDir(semesterId, courseId)
            val temp = File(dir, "pyq_${System.currentTimeMillis()}.tmp")
            try {
                val bytesWritten = context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    temp.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: error("Unable to read selected file")
                if (bytesWritten <= 0L) error("Selected file is empty")

                val header = ByteArray(12)
                val readCount = temp.inputStream().use { it.read(header) }
                val isPdfMagic = readCount >= 5 && String(header, 0, 5, Charsets.US_ASCII) == "%PDF-"

                val (resolvedExt, fileType) = if (isPdfMagic || (isPdfHint && readCount >= 5)) {
                    if (!isPdfMagic) error("Selected file is not a valid PDF document")
                    "pdf" to "PDF"
                } else {
                    val validation = TimetableImageValidator.validateHeaderAndResolveExtension(
                        header = header,
                        byteCount = readCount,
                        displayName = displayName,
                        mimeType = mimeType
                    )
                    val valid = when (validation) {
                        is TimetableImageValidationResult.Valid -> validation
                        is TimetableImageValidationResult.Invalid -> error(
                            "Unsupported file format. Please choose a valid PDF, JPG, JPEG, or PNG."
                        )
                    }
                    val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(temp.absolutePath, boundsOpts)
                    if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) {
                        error(TimetableImageValidator.CORRUPTED_FILE_MESSAGE)
                    }
                    valid.normalizedExtension to "IMAGE"
                }

                val targetName = "pyq_${System.currentTimeMillis()}.$resolvedExt"
                val target = File(dir, targetName)
                if (!temp.renameTo(target)) {
                    temp.copyTo(target, overwrite = true)
                    temp.delete()
                }

                val safeLabel = label.trim().ifBlank {
                    displayName?.substringBeforeLast('.')?.trim().orEmpty().ifBlank { "PYQ Paper" }
                }
                val entity = com.unideck.app.data.local.PyqFileEntity(
                    courseId = courseId,
                    semesterId = semesterId,
                    label = safeLabel,
                    yearTag = yearTag.trim(),
                    fileName = targetName,
                    fileType = fileType,
                    createdAtEpochMs = System.currentTimeMillis()
                )
                val insertedId = dao.insertPyqFile(entity)
                entity.copy(id = insertedId)
            } catch (e: Throwable) {
                temp.delete()
                throw e
            }
        }
    }

    suspend fun updatePyqFile(entity: com.unideck.app.data.local.PyqFileEntity) =
        withContext(Dispatchers.IO) {
            dao.updatePyqFile(entity)
        }

    suspend fun deletePyqFile(entity: com.unideck.app.data.local.PyqFileEntity) =
        withContext(Dispatchers.IO) {
            runCatching {
                val file = getPyqFile(entity)
                if (file.exists()) file.delete()
            }
            dao.deletePyqFile(entity)
        }

    // --- Local .unideck / .json Export, Inspection, Non-Destructive Merge & Rolling Backup ---
    suspend fun calculateVaultSizeBytes(semesterIds: Set<Long>? = null): Long =
        backupManager.calculateVaultSizeBytes(semesterIds)

    suspend fun exportBackupToUri(
        uri: Uri,
        includeMedia: Boolean = false
    ): Result<Unit> =
        backupManager.exportBackupToUri(uri, includeMedia)

    suspend fun inspectBackupUri(uri: Uri): Result<com.unideck.app.backup.PendingBackupImport> =
        backupManager.inspectBackupUri(uri)

    fun cleanupStagedBackupImport(sourceUri: Uri?) {
        backupManager.cleanupStagedImport(sourceUri)
    }

    suspend fun importBackupPayload(
        payload: com.unideck.app.backup.UniDeckBackupPayload,
        mode: com.unideck.app.backup.ImportMode = com.unideck.app.backup.ImportMode.MERGE,
        sourceUri: Uri? = null,
        isZipContainer: Boolean = false
    ): Result<com.unideck.app.data.local.BackupMergeResult> =
        backupManager.importBackupPayload(payload, mode, sourceUri, isZipContainer)

    suspend fun mergeBackupPayload(
        payload: com.unideck.app.backup.UniDeckBackupPayload
    ): Result<com.unideck.app.data.local.BackupMergeResult> =
        backupManager.mergeBackupPayload(payload)

    suspend fun createSharedTimetableFile(
        semesterIds: List<Long>? = null,
        includeSyllabi: Boolean = true,
        includeMedia: Boolean = false
    ): Result<com.unideck.app.backup.SharedTimetableExportFile> =
        backupManager.createSharedTimetableFile(semesterIds, includeSyllabi, includeMedia)

    suspend fun exportCalendarIcsForSemesters(
        context: android.content.Context,
        semesterIds: List<Long>
    ): Result<Pair<Uri, Int>> = runCatching {
        val idSet = semesterIds.toSet()
        val semesters = dao.getAllSemestersSync().filter { it.id in idSet }
        val calName = if (semesters.size == 1) semesters.first().name else "UniDeck Academic Events"
        val courses = dao.getAllCoursesSync().filter { it.semesterId in idSet }.associateBy { it.id }
        val exams = semesterIds.flatMap { dao.getExamDatesBySemesterSync(it) }
        val extras = dao.getAllOneOffClassesSync().filter { it.semesterId in idSet }
        val totalEvents = exams.size + extras.size
        require(totalEvents > 0) { "No exams or extra classes in selected semester(s)" }
        val icsContent = com.unideck.app.domain.IcsCalendarExporter.buildIcsContent(
            calendarName = calName,
            exams = exams,
            extraClasses = extras,
            coursesById = courses
        )
        val uri = com.unideck.app.domain.IcsCalendarExporter.writeIcsFileUri(
            context = context,
            fileNamePrefix = calName,
            icsContent = icsContent
        ) ?: error("Could not create .ics file")
        uri to totalEvents
    }

    suspend fun importSharedTimetablePayload(
        payload: com.unideck.app.backup.SharedTimetablePayload,
        targetSemesterId: Long? = null,
        sourceUri: Uri? = null,
        isZipContainer: Boolean = false
    ): Result<com.unideck.app.data.local.SharedSemesterImportResult> =
        backupManager.importSharedTimetablePayload(payload, targetSemesterId, sourceUri, isZipContainer)

    suspend fun importMultiSharedTimetablePayload(
        payload: com.unideck.app.backup.SharedMultiTimetablePayload,
        mergeIntoMatchingSemesters: Boolean = false,
        sourceUri: Uri? = null,
        isZipContainer: Boolean = false
    ): Result<com.unideck.app.data.local.MultiSharedSemesterImportResult> =
        backupManager.importMultiSharedTimetablePayload(payload, mergeIntoMatchingSemesters, sourceUri, isZipContainer)

    suspend fun importBackupFromUri(uri: Uri): Result<com.unideck.app.data.local.BackupMergeResult> =
        backupManager.importBackupFromUri(uri)

    suspend fun performDailyLocalBackup(
        treeUri: Uri,
        includeMedia: Boolean = false
    ): Result<String> =
        backupManager.writeDailyRollingBackup(treeUri, includeMedia = includeMedia)
}
