package com.unideck.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface UniDeckDao {

    // --- Semesters ---
    @Query("SELECT * FROM semesters ORDER BY id ASC")
    fun observeSemesters(): Flow<List<SemesterEntity>>

    @Query("SELECT * FROM semesters ORDER BY id ASC")
    suspend fun getAllSemestersSync(): List<SemesterEntity>

    @Query("SELECT * FROM semesters WHERE isCurrent = 1 LIMIT 1")
    suspend fun getCurrentSemesterSync(): SemesterEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSemester(semester: SemesterEntity): Long

    @Update
    suspend fun updateSemester(semester: SemesterEntity)

    @Delete
    suspend fun deleteSemester(semester: SemesterEntity)

    @Query("UPDATE semesters SET isCurrent = 0")
    suspend fun clearCurrentSemester()

    @Query("UPDATE semesters SET isCurrent = 1 WHERE id = :semesterId")
    suspend fun markCurrentSemester(semesterId: Long)

    @Transaction
    suspend fun setActiveSemester(semesterId: Long) {
        clearCurrentSemester()
        markCurrentSemester(semesterId)
    }

    // --- Courses ---
    @Query("SELECT * FROM courses WHERE semesterId = :semesterId ORDER BY code ASC")
    fun observeCoursesBySemester(semesterId: Long): Flow<List<CourseEntity>>

    @Query("SELECT * FROM courses ORDER BY semesterId ASC, code ASC")
    fun observeAllCourses(): Flow<List<CourseEntity>>

    @Query("SELECT * FROM courses ORDER BY id ASC")
    suspend fun getAllCoursesSync(): List<CourseEntity>

    @Query("SELECT * FROM courses WHERE semesterId = :semesterId ORDER BY code ASC")
    suspend fun getCoursesBySemesterSync(semesterId: Long): List<CourseEntity>

    @Query("SELECT * FROM courses WHERE id = :courseId LIMIT 1")
    fun observeCourse(courseId: Long): Flow<CourseEntity?>

    @Query("SELECT * FROM courses WHERE id = :courseId LIMIT 1")
    suspend fun getCourseByIdSync(courseId: Long): CourseEntity?

    @Query("SELECT DISTINCT professorName FROM courses WHERE TRIM(professorName) != '' ORDER BY professorName ASC")
    fun observeDistinctProfessors(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCourse(course: CourseEntity): Long

    @Update
    suspend fun updateCourse(course: CourseEntity)

    @Query(
        """
        UPDATE class_schedules
        SET instructor = :newInstructor
        WHERE courseId = :courseId
          AND (
            TRIM(instructor) = ''
            OR LOWER(TRIM(instructor)) = LOWER(:previousProfessorName)
            OR LOWER(TRIM(instructor)) = LOWER(:previousInstructor)
          )
        """
    )
    suspend fun syncScheduleInstructorsForCourse(
        courseId: Long,
        previousProfessorName: String,
        previousInstructor: String,
        newInstructor: String
    )

    @Query(
        """
        UPDATE one_off_classes
        SET instructor = :newInstructor
        WHERE courseId = :courseId
          AND (
            TRIM(instructor) = ''
            OR LOWER(TRIM(instructor)) = LOWER(:previousProfessorName)
            OR LOWER(TRIM(instructor)) = LOWER(:previousInstructor)
          )
        """
    )
    suspend fun syncOneOffInstructorsForCourse(
        courseId: Long,
        previousProfessorName: String,
        previousInstructor: String,
        newInstructor: String
    )

    /**
     * Inserts or updates a course with [CourseEntity.professorName] and [CourseEntity.instructor]
     * kept synchronized, and atomically cascades non-overridden timetable/one-off slots whose
     * instructor is blank or matched the previous course professor.
     */
    @Transaction
    suspend fun saveCourseAndSyncProfessor(course: CourseEntity): Long {
        if (course.id == 0L) {
            val canonical = course.canonicalProfessor()
            return insertCourse(course.copy(professorName = canonical, instructor = canonical))
        }
        val previous = getCourseByIdSync(course.id)
        val newProf = when {
            previous != null && course.professorName.trim() != previous.professorName.trim() ->
                course.professorName.trim()
            previous != null && course.instructor.trim() != previous.instructor.trim() ->
                course.instructor.trim()
            else -> course.canonicalProfessor()
        }
        val normalized = course.copy(professorName = newProf, instructor = newProf)
        updateCourse(normalized)
        if (previous != null) {
            val prevProf = previous.professorName.trim()
            val prevInst = previous.instructor.trim()
            if (prevProf != newProf || prevInst != newProf) {
                syncScheduleInstructorsForCourse(
                    courseId = course.id,
                    previousProfessorName = prevProf,
                    previousInstructor = prevInst,
                    newInstructor = newProf
                )
                syncOneOffInstructorsForCourse(
                    courseId = course.id,
                    previousProfessorName = prevProf,
                    previousInstructor = prevInst,
                    newInstructor = newProf
                )
            }
        }
        return course.id
    }

    @Delete
    suspend fun deleteCourse(course: CourseEntity)

    // --- Class Schedules ---
    @Query("SELECT * FROM class_schedules WHERE semesterId = :semesterId ORDER BY dayOfWeek ASC, startTime ASC")
    fun observeSchedulesBySemester(semesterId: Long): Flow<List<ClassScheduleEntity>>

    @Query("SELECT * FROM class_schedules WHERE semesterId = :semesterId ORDER BY dayOfWeek ASC, startTime ASC")
    suspend fun getSchedulesBySemesterSync(semesterId: Long): List<ClassScheduleEntity>

    @Query("SELECT * FROM class_schedules ORDER BY id ASC")
    suspend fun getAllSchedulesSync(): List<ClassScheduleEntity>

    @Query("SELECT * FROM class_schedules ORDER BY dayOfWeek ASC, startTime ASC")
    fun observeAllSchedules(): Flow<List<ClassScheduleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedule(schedule: ClassScheduleEntity): Long

    @Update
    suspend fun updateSchedule(schedule: ClassScheduleEntity)

    @Delete
    suspend fun deleteSchedule(schedule: ClassScheduleEntity)

    // --- Attendance Logs ---
    @Query("SELECT * FROM attendance_logs ORDER BY dateEpochDay ASC, id ASC")
    fun observeAllAttendanceLogs(): Flow<List<AttendanceLogEntity>>

    @Query("SELECT * FROM attendance_logs ORDER BY id ASC")
    suspend fun getAllAttendanceLogsSync(): List<AttendanceLogEntity>

    @Query(
        """
        SELECT * FROM attendance_logs
        WHERE courseId = :courseId AND dateEpochDay = :dateEpochDay
          AND componentType = :componentType AND isManualEntry = 0
        LIMIT 1
        """
    )
    suspend fun findScheduledLog(
        courseId: Long,
        dateEpochDay: Long,
        componentType: String
    ): AttendanceLogEntity?

    @Query(
        """
        SELECT * FROM attendance_logs
        WHERE courseId = :courseId AND dateEpochDay = :dateEpochDay
          AND componentType = :componentType AND isManualEntry = 0
          AND customStartTime = :customStartTime AND customEndTime = :customEndTime
        LIMIT 1
        """
    )
    suspend fun findScheduledLogByTime(
        courseId: Long,
        dateEpochDay: Long,
        componentType: String,
        customStartTime: Int,
        customEndTime: Int
    ): AttendanceLogEntity?

    @Query(
        """
        SELECT * FROM attendance_logs
        WHERE courseId = :courseId AND dateEpochDay = :dateEpochDay
          AND componentType = :componentType AND isManualEntry = 0
          AND customStartTime IS NULL
        ORDER BY id ASC
        """
    )
    suspend fun findLegacyUntimedScheduledLogs(
        courseId: Long,
        dateEpochDay: Long,
        componentType: String
    ): List<AttendanceLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendanceLog(log: AttendanceLogEntity): Long

    @Update
    suspend fun updateAttendanceLog(log: AttendanceLogEntity)

    @Delete
    suspend fun deleteAttendanceLog(log: AttendanceLogEntity)

    @Query("SELECT * FROM attendance_logs WHERE id = :logId LIMIT 1")
    suspend fun getAttendanceLogById(logId: Long): AttendanceLogEntity?

    @Query("DELETE FROM attendance_logs WHERE id = :logId")
    suspend fun deleteAttendanceLogById(logId: Long)

    @Query("SELECT * FROM attendance_logs WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay ORDER BY id ASC")
    suspend fun getAttendanceLogsByDateRangeSync(startEpochDay: Long, endEpochDay: Long): List<AttendanceLogEntity>

    @Query("DELETE FROM attendance_logs WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay AND status IN ('PRESENT', 'ABSENT')")
    suspend fun deletePresentAbsentLogsInDateRange(startEpochDay: Long, endEpochDay: Long)

    // --- One-Off / Extra Date-Specific Classes ---
    @Query("SELECT * FROM one_off_classes WHERE semesterId = :semesterId ORDER BY dateEpochDay ASC, startTime ASC")
    fun observeOneOffClassesBySemester(semesterId: Long): Flow<List<OneOffClassEntity>>

    @Query("SELECT * FROM one_off_classes WHERE semesterId = :semesterId ORDER BY dateEpochDay ASC, startTime ASC")
    suspend fun getOneOffClassesBySemesterSync(semesterId: Long): List<OneOffClassEntity>

    @Query("SELECT * FROM one_off_classes ORDER BY id ASC")
    suspend fun getAllOneOffClassesSync(): List<OneOffClassEntity>

    @Query("SELECT * FROM one_off_classes WHERE id = :id LIMIT 1")
    suspend fun getOneOffClassById(id: Long): OneOffClassEntity?

    @Query("SELECT * FROM one_off_classes WHERE attendanceLogId = :logId LIMIT 1")
    suspend fun findOneOffClassByLogId(logId: Long): OneOffClassEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOneOffClass(item: OneOffClassEntity): Long

    @Update
    suspend fun updateOneOffClass(item: OneOffClassEntity)

    @Delete
    suspend fun deleteOneOffClass(item: OneOffClassEntity)

    @Query("DELETE FROM one_off_classes WHERE id = :id")
    suspend fun deleteOneOffClassById(id: Long)

    @Query("DELETE FROM one_off_classes")
    suspend fun deleteAllOneOffClasses()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOneOffClasses(items: List<OneOffClassEntity>)

    // --- Class Notes ---
    @Query("SELECT * FROM class_notes ORDER BY dateEpochDay ASC, id ASC")
    fun observeAllClassNotes(): Flow<List<ClassNoteEntity>>

    @Query("SELECT * FROM class_notes ORDER BY id ASC")
    suspend fun getAllClassNotesSync(): List<ClassNoteEntity>

    @Query(
        """
        SELECT * FROM class_notes
        WHERE courseId = :courseId AND dateEpochDay = :dateEpochDay AND componentType = :componentType
        LIMIT 1
        """
    )
    suspend fun findClassNote(
        courseId: Long,
        dateEpochDay: Long,
        componentType: String
    ): ClassNoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClassNote(item: ClassNoteEntity): Long

    @Update
    suspend fun updateClassNote(item: ClassNoteEntity)

    @Delete
    suspend fun deleteClassNote(item: ClassNoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClassNotes(items: List<ClassNoteEntity>)

    @Query("DELETE FROM class_notes")
    suspend fun deleteAllClassNotes()

    // --- Holidays (Global by dateEpochDay; semesterId column retained for schema compatibility) ---
    @Query("SELECT * FROM holidays ORDER BY dateEpochDay ASC, id ASC")
    fun observeAllHolidays(): Flow<List<HolidayEntity>>

    @Query("SELECT * FROM holidays WHERE semesterId = :semesterId ORDER BY dateEpochDay ASC")
    fun observeHolidaysBySemester(semesterId: Long): Flow<List<HolidayEntity>>

    @Query("SELECT * FROM holidays ORDER BY id ASC")
    suspend fun getAllHolidaysSync(): List<HolidayEntity>

    @Query(
        """
        SELECT * FROM holidays
        WHERE dateEpochDay = :dateEpochDay
        ORDER BY id ASC
        LIMIT 1
        """
    )
    suspend fun findHolidayByDate(dateEpochDay: Long): HolidayEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHoliday(item: HolidayEntity): Long

    @Update
    suspend fun updateHoliday(item: HolidayEntity)

    @Delete
    suspend fun deleteHoliday(item: HolidayEntity)

    @Query("DELETE FROM holidays WHERE dateEpochDay = :dateEpochDay")
    suspend fun deleteHolidayByDate(dateEpochDay: Long)

    @Query("DELETE FROM holidays WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay")
    suspend fun deleteHolidayRange(startEpochDay: Long, endEpochDay: Long)

    @Query("SELECT * FROM holidays WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay ORDER BY id ASC")
    suspend fun getHolidaysInRange(startEpochDay: Long, endEpochDay: Long): List<HolidayEntity>

    @Query("UPDATE holidays SET semesterId = :newSemesterId WHERE semesterId = :oldSemesterId")
    suspend fun reassignHolidaysSemester(oldSemesterId: Long, newSemesterId: Long)

    @Transaction
    suspend fun upsertHolidays(
        semesterId: Long,
        startEpochDay: Long,
        endEpochDay: Long,
        name: String
    ) {
        val lo = minOf(startEpochDay, endEpochDay)
        val hi = maxOf(startEpochDay, endEpochDay)
        val cleaned = name.trim()
        val resolvedSemId = if (semesterId > 0L) {
            semesterId
        } else {
            getAllSemestersSync().firstOrNull()?.id ?: 0L
        }
        val existingByDay = getHolidaysInRange(lo, hi).associateBy { it.dateEpochDay }
        val toInsert = mutableListOf<HolidayEntity>()
        for (day in lo..hi) {
            val existing = existingByDay[day]
            if (existing != null) {
                if (existing.name != cleaned) {
                    updateHoliday(existing.copy(name = cleaned))
                }
            } else if (resolvedSemId > 0L) {
                toInsert.add(
                    HolidayEntity(
                        semesterId = resolvedSemId,
                        dateEpochDay = day,
                        name = cleaned
                    )
                )
            }
        }
        if (toInsert.isNotEmpty()) {
            insertHolidays(toInsert)
        }
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHolidays(items: List<HolidayEntity>)

    @Query("DELETE FROM holidays")
    suspend fun deleteAllHolidays()

    // --- Exam Dates ---
    @Query("SELECT * FROM exam_dates WHERE semesterId = :semesterId ORDER BY startDateEpochDay ASC, endDateEpochDay ASC, id ASC")
    fun observeExamDatesBySemester(semesterId: Long): Flow<List<ExamDateEntity>>

    @Query("SELECT * FROM exam_dates ORDER BY startDateEpochDay ASC, endDateEpochDay ASC, id ASC")
    fun observeAllExamDates(): Flow<List<ExamDateEntity>>

    @Query("SELECT * FROM exam_dates ORDER BY id ASC")
    suspend fun getAllExamDatesSync(): List<ExamDateEntity>

    @Query("SELECT * FROM exam_dates WHERE semesterId = :semesterId ORDER BY startDateEpochDay ASC, endDateEpochDay ASC, id ASC")
    suspend fun getExamDatesBySemesterSync(semesterId: Long): List<ExamDateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExamDate(item: ExamDateEntity): Long

    @Update
    suspend fun updateExamDate(item: ExamDateEntity)

    @Delete
    suspend fun deleteExamDate(item: ExamDateEntity)

    @Query("DELETE FROM exam_dates WHERE id = :examId")
    suspend fun deleteExamDateById(examId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExamDates(items: List<ExamDateEntity>)

    @Query("DELETE FROM exam_dates")
    suspend fun deleteAllExamDates()

    // --- Parsed Exam Papers (Backed up in .unideck) ---
    @Query("SELECT * FROM exam_papers ORDER BY updatedAtEpochMs DESC, id DESC")
    fun observeAllExamPapers(): Flow<List<ExamPaperEntity>>

    @Query("SELECT * FROM exam_papers WHERE courseId = :courseId ORDER BY updatedAtEpochMs DESC, id DESC")
    fun observeExamPapersByCourse(courseId: Long): Flow<List<ExamPaperEntity>>

    @Query("SELECT * FROM exam_papers ORDER BY id ASC")
    suspend fun getAllExamPapersSync(): List<ExamPaperEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExamPaper(item: ExamPaperEntity): Long

    @Update
    suspend fun updateExamPaper(item: ExamPaperEntity)

    @Delete
    suspend fun deleteExamPaper(item: ExamPaperEntity)

    @Query("DELETE FROM exam_papers")
    suspend fun deleteAllExamPapers()

    // --- Local PYQ Vault Files (Excluded from .unideck backups) ---
    @Query("SELECT * FROM pyq_files WHERE courseId = :courseId ORDER BY createdAtEpochMs DESC, id DESC")
    fun observePyqFilesByCourse(courseId: Long): Flow<List<PyqFileEntity>>

    @Query("SELECT * FROM pyq_files ORDER BY id ASC")
    suspend fun getAllPyqFilesSync(): List<PyqFileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPyqFile(item: PyqFileEntity): Long

    @Update
    suspend fun updatePyqFile(item: PyqFileEntity)

    @Delete
    suspend fun deletePyqFile(item: PyqFileEntity)

    // --- Bulk Backup Replace ---
    @Query("DELETE FROM attendance_logs")
    suspend fun deleteAllLogs()

    @Query("DELETE FROM class_schedules")
    suspend fun deleteAllSchedules()

    @Query("DELETE FROM courses")
    suspend fun deleteAllCourses()

    @Query("DELETE FROM semesters")
    suspend fun deleteAllSemesters()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSemesters(items: List<SemesterEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCourses(items: List<CourseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedules(items: List<ClassScheduleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendanceLogs(items: List<AttendanceLogEntity>)

    @Transaction
    suspend fun replaceAllData(
        semesters: List<SemesterEntity>,
        courses: List<CourseEntity>,
        schedules: List<ClassScheduleEntity>,
        logs: List<AttendanceLogEntity>,
        oneOffClasses: List<OneOffClassEntity> = emptyList(),
        classNotes: List<ClassNoteEntity> = emptyList(),
        holidays: List<HolidayEntity> = emptyList(),
        examDates: List<ExamDateEntity> = emptyList()
    ) {
        deleteAllExamDates()
        deleteAllHolidays()
        deleteAllClassNotes()
        deleteAllOneOffClasses()
        deleteAllLogs()
        deleteAllSchedules()
        deleteAllCourses()
        deleteAllSemesters()
        insertSemesters(semesters)
        insertCourses(courses)
        insertSchedules(schedules)
        insertAttendanceLogs(logs)
        insertOneOffClasses(oneOffClasses)
        insertClassNotes(classNotes)
        insertHolidays(holidays)
        insertExamDates(examDates)
    }

    /**
     * Non-destructive transactional merge of an imported backup payload.
     * Preserves all existing semesters, courses, schedules, attendance logs, and one-off classes
     * while remapping incoming local IDs to prevent primary-key collisions.
     */
    @Transaction
    suspend fun mergeBackupData(
        incomingSemesters: List<SemesterEntity>,
        incomingCourses: List<CourseEntity>,
        incomingSchedules: List<ClassScheduleEntity>,
        incomingLogs: List<AttendanceLogEntity>,
        incomingOneOffClasses: List<OneOffClassEntity> = emptyList(),
        incomingClassNotes: List<ClassNoteEntity> = emptyList(),
        incomingHolidays: List<HolidayEntity> = emptyList(),
        incomingExamDates: List<ExamDateEntity> = emptyList(),
        @Suppress("UNUSED_PARAMETER") todayEpochDay: Long = LocalDate.now().toEpochDay()
    ): BackupMergeResult {
        val existingSemesters = getAllSemestersSync().toMutableList()
        var hasCurrentSemester = existingSemesters.any { it.isCurrent }
        val semesterIdMap = LinkedHashMap<Long, Long>()
        var semestersAdded = 0
        var semestersMatched = 0

        for (inSem in incomingSemesters) {
            val normalizedName = inSem.name.trim().ifBlank { "Imported Semester" }
            val matched = existingSemesters.firstOrNull {
                it.name.trim().equals(normalizedName, ignoreCase = true)
            }
            if (matched != null) {
                semesterIdMap[inSem.id] = matched.id
                semestersMatched++
                val updated = matched.copy(
                    startDateEpochDay = matched.startDateEpochDay ?: inSem.startDateEpochDay,
                    endDateEpochDay = matched.endDateEpochDay ?: inSem.endDateEpochDay
                )
                if (updated != matched) {
                    updateSemester(updated)
                    val idx = existingSemesters.indexOfFirst { it.id == matched.id }
                    if (idx >= 0) existingSemesters[idx] = updated
                }
            } else {
                val shouldMarkCurrent = !hasCurrentSemester && (inSem.isCurrent || existingSemesters.isEmpty())
                val insertedEntity = inSem.copy(
                    id = 0,
                    name = normalizedName,
                    isCurrent = shouldMarkCurrent
                )
                val newId = insertSemester(insertedEntity)
                if (shouldMarkCurrent) hasCurrentSemester = true
                existingSemesters.add(insertedEntity.copy(id = newId))
                semesterIdMap[inSem.id] = newId
                semestersAdded++
            }
        }

        val existingCourses = getAllCoursesSync().toMutableList()
        val courseIdMap = LinkedHashMap<Long, Long>()
        var coursesAdded = 0
        var coursesMatched = 0

        for (inCourse in incomingCourses) {
            val targetSemId = semesterIdMap[inCourse.semesterId] ?: continue
            val normCode = inCourse.code.trim().lowercase()
            val normName = inCourse.name.trim().lowercase()

            val matched = existingCourses.firstOrNull { existing ->
                existing.semesterId == targetSemId && (
                    (normCode.isNotEmpty() &&
                        existing.code.trim().lowercase() == normCode &&
                        existing.name.trim().lowercase() == normName) ||
                        (normCode.isNotEmpty() && existing.code.trim().lowercase() == normCode) ||
                        (normCode.isEmpty() && existing.name.trim().lowercase() == normName)
                    )
            }

            if (matched != null) {
                courseIdMap[inCourse.id] = matched.id
                coursesMatched++
                val merged = matched.copy(
                    professorName = matched.professorName.ifBlank { inCourse.professorName },
                    midSem = if (matched.midSem > 0f) matched.midSem else inCourse.midSem,
                    quiz1 = if (matched.quiz1 > 0f) matched.quiz1 else inCourse.quiz1,
                    quiz2 = if (matched.quiz2 > 0f) matched.quiz2 else inCourse.quiz2,
                    assignment = if (matched.assignment > 0f) matched.assignment else inCourse.assignment,
                    endSem = if (matched.endSem > 0f) matched.endSem else inCourse.endSem,
                    customGradeOverride = matched.customGradeOverride ?: inCourse.customGradeOverride,
                    initialAttended = if (matched.initialTotal > 0) matched.initialAttended else inCourse.initialAttended,
                    initialTotal = if (matched.initialTotal > 0) matched.initialTotal else inCourse.initialTotal,
                    customScoresJson = matched.customScoresJson.ifBlank { inCourse.customScoresJson },
                    customSchemeJson = matched.customSchemeJson.ifBlank { inCourse.customSchemeJson }
                )
                if (merged != matched) {
                    updateCourse(merged)
                    val idx = existingCourses.indexOfFirst { it.id == matched.id }
                    if (idx >= 0) existingCourses[idx] = merged
                }
            } else {
                val insertedCourse = inCourse.copy(
                    id = 0,
                    semesterId = targetSemId
                )
                val newCourseId = insertCourse(insertedCourse)
                existingCourses.add(insertedCourse.copy(id = newCourseId))
                courseIdMap[inCourse.id] = newCourseId
                coursesAdded++
            }
        }

        val existingScheduleKeys = getAllSchedulesSync()
            .mapTo(HashSet()) { s ->
                "${s.courseId}|${s.dayOfWeek}|${s.startTime}|${s.endTime}|${s.componentType.uppercase()}"
            }
        var schedulesAdded = 0
        for (slot in incomingSchedules) {
            val targetSemId = semesterIdMap[slot.semesterId] ?: continue
            val targetCourseId = courseIdMap[slot.courseId] ?: continue
            val key = "$targetCourseId|${slot.dayOfWeek}|${slot.startTime}|${slot.endTime}|${slot.componentType.uppercase()}"
            if (existingScheduleKeys.add(key)) {
                insertSchedule(
                    slot.copy(
                        id = 0,
                        courseId = targetCourseId,
                        semesterId = targetSemId
                    )
                )
                schedulesAdded++
            }
        }

        val existingLogs = getAllAttendanceLogsSync()
        val scheduledLogMap = HashMap<String, AttendanceLogEntity>()
        val manualLogPools = HashMap<String, ArrayDeque<AttendanceLogEntity>>()
        for (existingLog in existingLogs) {
            if (!existingLog.isManualEntry) {
                val key = "${existingLog.courseId}|${existingLog.dateEpochDay}|${existingLog.componentType.uppercase()}|${existingLog.customStartTime ?: ""}|${existingLog.customEndTime ?: ""}"
                scheduledLogMap.putIfAbsent(key, existingLog)
            } else {
                val key = "${existingLog.courseId}|${existingLog.dateEpochDay}|${existingLog.componentType.uppercase()}|${existingLog.status.uppercase()}"
                manualLogPools.getOrPut(key) { ArrayDeque() }.addLast(existingLog)
            }
        }

        val logIdMap = LinkedHashMap<Long, Long>()
        var logsAdded = 0
        for (inLog in incomingLogs) {
            val targetCourseId = courseIdMap[inLog.courseId] ?: continue
            val normalizedStatus = AttendanceStatus.normalize(inLog.status)
            if (!inLog.isManualEntry) {
                val key = "$targetCourseId|${inLog.dateEpochDay}|${inLog.componentType.uppercase()}|${inLog.customStartTime ?: ""}|${inLog.customEndTime ?: ""}"
                val existing = scheduledLogMap[key]
                if (existing != null) {
                    logIdMap[inLog.id] = existing.id
                    if (existing.note.isBlank() && inLog.note.isNotBlank()) {
                        val updated = existing.copy(note = inLog.note.trim())
                        updateAttendanceLog(updated)
                        scheduledLogMap[key] = updated
                    }
                } else {
                    val inserted = inLog.copy(
                        id = 0,
                        courseId = targetCourseId,
                        status = normalizedStatus,
                        note = inLog.note.trim()
                    )
                    val newId = insertAttendanceLog(inserted)
                    scheduledLogMap[key] = inserted.copy(id = newId)
                    logIdMap[inLog.id] = newId
                    logsAdded++
                }
            } else {
                val key = "$targetCourseId|${inLog.dateEpochDay}|${inLog.componentType.uppercase()}|${normalizedStatus.uppercase()}"
                val matched = manualLogPools[key]?.removeFirstOrNull()
                if (matched != null) {
                    logIdMap[inLog.id] = matched.id
                    val updated = matched.copy(
                        note = matched.note.ifBlank { inLog.note.trim() },
                        isExtraClass = matched.isExtraClass || inLog.isExtraClass,
                        customStartTime = matched.customStartTime ?: inLog.customStartTime,
                        customEndTime = matched.customEndTime ?: inLog.customEndTime
                    )
                    if (updated != matched) {
                        updateAttendanceLog(updated)
                    }
                } else {
                    val newId = insertAttendanceLog(
                        inLog.copy(
                            id = 0,
                            courseId = targetCourseId,
                            status = normalizedStatus,
                            note = inLog.note.trim()
                        )
                    )
                    logIdMap[inLog.id] = newId
                    logsAdded++
                }
            }
        }

        val existingOneOffsByKey = getAllOneOffClassesSync()
            .associateByTo(HashMap()) { o ->
                "${o.courseId}|${o.dateEpochDay}|${o.startTime}|${o.endTime}|${o.componentType.uppercase()}"
            }
        var oneOffsAdded = 0
        for (oneOff in incomingOneOffClasses) {
            val targetSemId = semesterIdMap[oneOff.semesterId] ?: continue
            val targetCourseId = courseIdMap[oneOff.courseId] ?: continue
            val key = "$targetCourseId|${oneOff.dateEpochDay}|${oneOff.startTime}|${oneOff.endTime}|${oneOff.componentType.uppercase()}"
            val existingOneOff = existingOneOffsByKey[key]
            if (existingOneOff == null) {
                val mappedLogId = oneOff.attendanceLogId?.let { logIdMap[it] }
                val inserted = oneOff.copy(
                    id = 0,
                    courseId = targetCourseId,
                    semesterId = targetSemId,
                    attendanceLogId = mappedLogId,
                    note = oneOff.note.trim()
                )
                val newId = insertOneOffClass(inserted)
                existingOneOffsByKey[key] = inserted.copy(id = newId)
                oneOffsAdded++
            } else if (existingOneOff.note.isBlank() && oneOff.note.isNotBlank()) {
                val updated = existingOneOff.copy(note = oneOff.note.trim())
                updateOneOffClass(updated)
                existingOneOffsByKey[key] = updated
            }
        }

        val existingClassNotesByKey = getAllClassNotesSync()
            .associateByTo(HashMap()) { n ->
                "${n.courseId}|${n.dateEpochDay}|${n.componentType.uppercase()}"
            }
        var classNotesAdded = 0
        for (inNote in incomingClassNotes) {
            val cleaned = inNote.note.trim()
            if (cleaned.isEmpty()) continue
            val targetCourseId = courseIdMap[inNote.courseId] ?: continue
            val key = "$targetCourseId|${inNote.dateEpochDay}|${inNote.componentType.uppercase()}"
            val existing = existingClassNotesByKey[key]
            if (existing == null) {
                val inserted = inNote.copy(id = 0, courseId = targetCourseId, note = cleaned)
                val newId = insertClassNote(inserted)
                existingClassNotesByKey[key] = inserted.copy(id = newId)
                classNotesAdded++
            } else if (existing.note.isBlank()) {
                val updated = existing.copy(note = cleaned)
                updateClassNote(updated)
                existingClassNotesByKey[key] = updated
            }
        }

        val existingHolidaysByDay = getAllHolidaysSync()
            .associateByTo(HashMap()) { h -> h.dateEpochDay }
        var holidaysAdded = 0
        for (inHoliday in incomingHolidays) {
            val targetSemId = semesterIdMap[inHoliday.semesterId]
                ?: semesterIdMap.values.firstOrNull()
                ?: existingSemesters.firstOrNull()?.id
                ?: continue
            val existing = existingHolidaysByDay[inHoliday.dateEpochDay]
            val cleanedName = inHoliday.name.trim()
            if (existing == null) {
                val inserted = inHoliday.copy(id = 0, semesterId = targetSemId, name = cleanedName)
                val newId = insertHoliday(inserted)
                existingHolidaysByDay[inHoliday.dateEpochDay] = inserted.copy(id = newId)
                holidaysAdded++
            } else if (existing.name.isBlank() && cleanedName.isNotBlank()) {
                val updated = existing.copy(name = cleanedName)
                updateHoliday(updated)
                existingHolidaysByDay[inHoliday.dateEpochDay] = updated
            }
        }

        val existingExamDatesByKey = getAllExamDatesSync()
            .associateByTo(HashMap()) { ex ->
                val lo = minOf(ex.startDateEpochDay, ex.endDateEpochDay)
                val hi = maxOf(ex.startDateEpochDay, ex.endDateEpochDay)
                "${ex.semesterId}|$lo|$hi|${ex.examType.name}"
            }
        var examDatesAdded = 0
        for (inExam in incomingExamDates) {
            val targetSemId = semesterIdMap[inExam.semesterId] ?: continue
            val lo = minOf(inExam.startDateEpochDay, inExam.endDateEpochDay)
            val hi = maxOf(inExam.startDateEpochDay, inExam.endDateEpochDay)
            val safeType = ExamType.fromStorage(inExam.type).name
            val cleanedLabel = inExam.label.trim()
            val key = "$targetSemId|$lo|$hi|$safeType"
            val existing = existingExamDatesByKey[key]
            if (existing == null) {
                val inserted = ExamDateEntity(
                    id = 0,
                    semesterId = targetSemId,
                    startDateEpochDay = lo,
                    endDateEpochDay = hi,
                    type = safeType,
                    label = cleanedLabel
                )
                val newId = insertExamDate(inserted)
                existingExamDatesByKey[key] = inserted.copy(id = newId)
                examDatesAdded++
            } else if (existing.label.isBlank() && cleanedLabel.isNotBlank()) {
                val updated = existing.copy(label = cleanedLabel)
                updateExamDate(updated)
                existingExamDatesByKey[key] = updated
            }
        }

        val prunedIds = pruneEmptySemesters()
        if (prunedIds.isNotEmpty()) {
            semesterIdMap.entries.removeAll { it.value in prunedIds }
        }
        val remainingSemesters = getAllSemestersSync()
        if (remainingSemesters.isEmpty()) {
            insertSemester(SemesterEntity(name = "Sem 1", isCurrent = true))
        } else {
            val latestSemester = selectLatestSemester(remainingSemesters)
            setActiveSemester(latestSemester.id)
        }

        return BackupMergeResult(
            semestersAdded = semestersAdded,
            semestersMatched = semestersMatched,
            coursesAdded = coursesAdded,
            coursesMatched = coursesMatched,
            schedulesAdded = schedulesAdded,
            logsAdded = logsAdded,
            oneOffsAdded = oneOffsAdded,
            classNotesAdded = classNotesAdded,
            holidaysAdded = holidaysAdded,
            examDatesAdded = examDatesAdded,
            semesterIdMap = semesterIdMap
        )
    }

    /**
     * Strictly additive import for a shared semester timetable (TIMETABLE_SHARE).
     * Always inserts a brand-new semester with freshly generated IDs and remapped foreign keys
     * for its courses, timetable slots, and optional exam date ranges. Never deletes, overwrites,
     * or modifies existing data.
     */
    @Transaction
    suspend fun importSharedSemester(
        semesterName: String,
        startDateEpochDay: Long?,
        endDateEpochDay: Long?,
        courses: List<CourseEntity>,
        schedules: List<ClassScheduleEntity>,
        examDates: List<ExamDateEntity> = emptyList(),
        oneOffClasses: List<OneOffClassEntity> = emptyList(),
        holidays: List<HolidayEntity> = emptyList()
    ): SharedSemesterImportResult {
        val existingSemesters = getAllSemestersSync()
        val existingNamesLower = existingSemesters.mapTo(HashSet()) { it.name.trim().lowercase() }
        val baseName = semesterName.trim().ifBlank { "Shared Semester" }
        var resolvedName = baseName
        var suffix = 2
        while (resolvedName.lowercase() in existingNamesLower) {
            resolvedName = "$baseName ($suffix)"
            suffix++
        }

        val shouldMarkCurrent = existingSemesters.isEmpty()
        val newSemesterId = insertSemester(
            SemesterEntity(
                id = 0,
                name = resolvedName,
                isCurrent = shouldMarkCurrent,
                startDateEpochDay = startDateEpochDay,
                endDateEpochDay = endDateEpochDay
            )
        )

        val counts = mergeSharedItemsIntoSemester(
            targetSemesterId = newSemesterId,
            courses = courses,
            schedules = schedules,
            examDates = examDates,
            oneOffClasses = oneOffClasses,
            holidays = holidays
        )

        if (counts.coursesAdded > 0 || counts.schedulesAdded > 0 || counts.examDatesAdded > 0 || counts.oneOffsAdded > 0 || counts.holidaysAdded > 0) {
            pruneEmptySemesters()
            val remaining = getAllSemestersSync()
            if (remaining.none { it.isCurrent }) {
                setActiveSemester(newSemesterId)
            }
        }

        return SharedSemesterImportResult(
            semesterId = newSemesterId,
            semesterName = resolvedName,
            coursesAdded = counts.coursesAdded,
            schedulesAdded = counts.schedulesAdded,
            examDatesAdded = counts.examDatesAdded,
            oneOffsAdded = counts.oneOffsAdded,
            holidaysAdded = counts.holidaysAdded
        )
    }

    @Transaction
    suspend fun importSharedIntoExistingSemester(
        targetSemesterId: Long,
        courses: List<CourseEntity>,
        schedules: List<ClassScheduleEntity>,
        examDates: List<ExamDateEntity> = emptyList(),
        oneOffClasses: List<OneOffClassEntity> = emptyList(),
        holidays: List<HolidayEntity> = emptyList()
    ): SharedSemesterImportResult {
        val sem = getAllSemestersSync().firstOrNull { it.id == targetSemesterId }
            ?: error("Current semester not found")
        val counts = mergeSharedItemsIntoSemester(
            targetSemesterId = targetSemesterId,
            courses = courses,
            schedules = schedules,
            examDates = examDates,
            oneOffClasses = oneOffClasses,
            holidays = holidays
        )
        return SharedSemesterImportResult(
            semesterId = targetSemesterId,
            semesterName = sem.name,
            coursesAdded = counts.coursesAdded,
            schedulesAdded = counts.schedulesAdded,
            examDatesAdded = counts.examDatesAdded,
            oneOffsAdded = counts.oneOffsAdded,
            holidaysAdded = counts.holidaysAdded
        )
    }

    @Transaction
    suspend fun importSharedSemestersBundle(
        bundles: List<SharedSemesterImportItem>,
        mergeIntoMatchingSemesters: Boolean = false
    ): MultiSharedSemesterImportResult {
        require(bundles.isNotEmpty()) { "Shared bundle contains no semesters" }
        val existingSemesters = getAllSemestersSync().toMutableList()
        val existingNamesLower = existingSemesters.mapTo(HashSet()) { it.name.trim().lowercase() }
        var hasCurrentSemester = existingSemesters.any { it.isCurrent }

        val perSemesterResults = mutableListOf<SharedSemesterImportResult>()
        var semestersAdded = 0
        var semestersMatched = 0
        var firstCreatedOrMatchedId: Long? = null
        var anyDataAdded = false

        for (bundle in bundles) {
            val baseName = bundle.semesterName.trim().ifBlank { "Shared Semester" }
            val matchedExisting = if (mergeIntoMatchingSemesters) {
                existingSemesters.firstOrNull {
                    it.name.trim().equals(baseName, ignoreCase = true)
                }
            } else {
                null
            }

            val targetSemesterId: Long
            val resolvedName: String
            if (matchedExisting != null) {
                targetSemesterId = matchedExisting.id
                resolvedName = matchedExisting.name
                val updatedSem = matchedExisting.copy(
                    startDateEpochDay = matchedExisting.startDateEpochDay ?: bundle.startDateEpochDay,
                    endDateEpochDay = matchedExisting.endDateEpochDay ?: bundle.endDateEpochDay
                )
                if (updatedSem != matchedExisting) {
                    updateSemester(updatedSem)
                    val idx = existingSemesters.indexOfFirst { it.id == matchedExisting.id }
                    if (idx >= 0) existingSemesters[idx] = updatedSem
                }
                semestersMatched++
            } else {
                var candidate = baseName
                var suffix = 2
                while (candidate.lowercase() in existingNamesLower) {
                    candidate = "$baseName ($suffix)"
                    suffix++
                }
                val shouldMarkCurrent = !hasCurrentSemester
                val newSem = SemesterEntity(
                    id = 0,
                    name = candidate,
                    isCurrent = shouldMarkCurrent,
                    startDateEpochDay = bundle.startDateEpochDay,
                    endDateEpochDay = bundle.endDateEpochDay
                )
                targetSemesterId = insertSemester(newSem)
                if (shouldMarkCurrent) hasCurrentSemester = true
                existingSemesters.add(newSem.copy(id = targetSemesterId))
                existingNamesLower.add(candidate.lowercase())
                resolvedName = candidate
                semestersAdded++
            }

            if (firstCreatedOrMatchedId == null) {
                firstCreatedOrMatchedId = targetSemesterId
            }

            val counts = mergeSharedItemsIntoSemester(
                targetSemesterId = targetSemesterId,
                courses = bundle.courses,
                schedules = bundle.schedules,
                examDates = bundle.examDates,
                oneOffClasses = bundle.oneOffClasses,
                holidays = bundle.holidays
            )
            if (counts.coursesAdded > 0 || counts.schedulesAdded > 0 || counts.examDatesAdded > 0 || counts.oneOffsAdded > 0 || counts.holidaysAdded > 0) {
                anyDataAdded = true
            }
            perSemesterResults.add(
                SharedSemesterImportResult(
                    semesterId = targetSemesterId,
                    semesterName = resolvedName,
                    coursesAdded = counts.coursesAdded,
                    schedulesAdded = counts.schedulesAdded,
                    examDatesAdded = counts.examDatesAdded,
                    oneOffsAdded = counts.oneOffsAdded,
                    holidaysAdded = counts.holidaysAdded
                )
            )
        }

        if (anyDataAdded) {
            pruneEmptySemesters()
        }
        val remaining = getAllSemestersSync()
        if (remaining.isNotEmpty() && remaining.none { it.isCurrent }) {
            val activeTarget = firstCreatedOrMatchedId?.takeIf { id -> remaining.any { it.id == id } }
                ?: remaining.first().id
            setActiveSemester(activeTarget)
        }

        return MultiSharedSemesterImportResult(
            semestersAdded = semestersAdded,
            semestersMatched = semestersMatched,
            semesterResults = perSemesterResults
        )
    }

    private suspend fun mergeSharedItemsIntoSemester(
        targetSemesterId: Long,
        courses: List<CourseEntity>,
        schedules: List<ClassScheduleEntity>,
        examDates: List<ExamDateEntity>,
        oneOffClasses: List<OneOffClassEntity> = emptyList(),
        holidays: List<HolidayEntity> = emptyList()
    ): SharedMergeCounts {
        val existingCourses = getCoursesBySemesterSync(targetSemesterId)
        val existingByKey = existingCourses.associateBy {
            "${it.code.trim().lowercase()}|${it.name.trim().lowercase()}"
        }
        val existingByCode = existingCourses
            .filter { it.code.trim().isNotEmpty() }
            .associateBy { it.code.trim().lowercase() }
        val courseIdMap = LinkedHashMap<Long, Long>()
        var coursesAdded = 0
        for (course in courses) {
            val normCode = course.code.trim().lowercase()
            val matchKey = "$normCode|${course.name.trim().lowercase()}"
            val matched = existingByKey[matchKey]
                ?: if (normCode.isNotEmpty()) existingByCode[normCode] else null
            if (matched != null) {
                val resolvedInstructor = course.instructor.trim().ifBlank { course.professorName.trim() }
                val updated = matched.copy(
                    shortName = course.shortName?.trim()?.ifBlank { null } ?: matched.shortName,
                    professorName = course.professorName.trim().ifBlank {
                        resolvedInstructor.ifBlank { matched.professorName }
                    },
                    instructor = resolvedInstructor.ifBlank { matched.instructor },
                    credits = course.credits.coerceAtLeast(0.0),
                    isLab = course.isLab,
                    syllabusJson = matched.syllabusJson?.takeIf { it.isNotBlank() } ?: course.syllabusJson
                )
                if (updated != matched) {
                    updateCourse(updated)
                }
                courseIdMap[course.id] = matched.id
            } else {
                val resolvedInstructor = course.instructor.trim().ifBlank { course.professorName.trim() }
                val freshCourse = CourseEntity(
                    id = 0,
                    semesterId = targetSemesterId,
                    code = course.code.trim(),
                    name = course.name.trim(),
                    shortName = course.shortName?.trim()?.ifBlank { null },
                    professorName = course.professorName.trim().ifBlank { resolvedInstructor },
                    instructor = resolvedInstructor,
                    credits = course.credits.coerceAtLeast(0.0),
                    isLab = course.isLab,
                    attendanceTargetPercent = course.attendanceTargetPercent ?: DEFAULT_ATTENDANCE_TARGET_PERCENT,
                    syllabusJson = course.syllabusJson,
                    // Strictly zero personal marks / overrides / attendance offsets
                    midSem = 0f,
                    quiz1 = 0f,
                    quiz2 = 0f,
                    assignment = 0f,
                    endSem = 0f,
                    relativeGradingEnabled = false,
                    customGradeOverride = null,
                    initialAttended = 0,
                    initialTotal = 0
                )
                val newCourseId = insertCourse(freshCourse)
                courseIdMap[course.id] = newCourseId
                coursesAdded++
            }
        }

        val existingSchedules = getSchedulesBySemesterSync(targetSemesterId)
        val existingScheduleByKey = existingSchedules.associateBy { s ->
            "${s.courseId}|${s.dayOfWeek}|${s.startTime}|${s.endTime}|${s.componentType.uppercase()}"
        }.toMutableMap()
        var schedulesAdded = 0
        for (slot in schedules) {
            val mappedCourseId = courseIdMap[slot.courseId] ?: continue
            val safeDay = slot.dayOfWeek.coerceIn(1, 7)
            val safeStart = slot.startTime.coerceIn(0, 1439)
            val safeEnd = slot.endTime.coerceIn(0, 1439)
            val safeComp = when (slot.componentType.uppercase()) {
                ComponentType.LAB -> ComponentType.LAB
                ComponentType.TUTORIAL -> ComponentType.TUTORIAL
                else -> ComponentType.LECTURE
            }
            val safeWeight = slot.weight.coerceAtLeast(1)
            val key = "$mappedCourseId|$safeDay|$safeStart|$safeEnd|$safeComp"
            val existingSlot = existingScheduleByKey[key]
            if (existingSlot != null) {
                val updatedSlot = existingSlot.copy(
                    roomNumber = slot.roomNumber.trim().ifBlank { existingSlot.roomNumber },
                    instructor = slot.instructor.trim().ifBlank { existingSlot.instructor },
                    weight = safeWeight
                )
                if (updatedSlot != existingSlot) {
                    updateSchedule(updatedSlot)
                    existingScheduleByKey[key] = updatedSlot
                }
            } else {
                val inserted = ClassScheduleEntity(
                    id = 0,
                    courseId = mappedCourseId,
                    semesterId = targetSemesterId,
                    dayOfWeek = safeDay,
                    startTime = safeStart,
                    endTime = safeEnd,
                    roomNumber = slot.roomNumber.trim(),
                    instructor = slot.instructor.trim(),
                    componentType = safeComp,
                    weight = safeWeight
                )
                val newSlotId = insertSchedule(inserted)
                existingScheduleByKey[key] = inserted.copy(id = newSlotId)
                schedulesAdded++
            }
        }

        val existingExams = getExamDatesBySemesterSync(targetSemesterId)
        val insertedExamKeys = existingExams.mapTo(HashSet()) { ex ->
            val lo = minOf(ex.startDateEpochDay, ex.endDateEpochDay)
            val hi = maxOf(ex.startDateEpochDay, ex.endDateEpochDay)
            "$lo|$hi|${ExamType.fromStorage(ex.type).name}"
        }
        var examDatesAdded = 0
        for (exam in examDates) {
            val lo = minOf(exam.startDateEpochDay, exam.endDateEpochDay)
            val hi = maxOf(exam.startDateEpochDay, exam.endDateEpochDay)
            val safeType = ExamType.fromStorage(exam.type).name
            val key = "$lo|$hi|$safeType"
            if (insertedExamKeys.add(key)) {
                insertExamDate(
                    ExamDateEntity(
                        id = 0,
                        semesterId = targetSemesterId,
                        startDateEpochDay = lo,
                        endDateEpochDay = hi,
                        type = safeType,
                        label = exam.label.trim()
                    )
                )
                examDatesAdded++
            }
        }

        val existingOneOffsByKey = getOneOffClassesBySemesterSync(targetSemesterId)
            .associateBy { o ->
                "${o.courseId}|${o.dateEpochDay}|${o.startTime}|${o.endTime}|${o.componentType.uppercase()}"
            }
            .toMutableMap()
        var oneOffsAdded = 0
        for (oneOff in oneOffClasses) {
            val mappedCourseId = courseIdMap[oneOff.courseId] ?: continue
            val safeStart = oneOff.startTime.coerceIn(0, 1439)
            val safeEnd = oneOff.endTime.coerceIn(0, 1440)
            val safeComp = when (oneOff.componentType.uppercase()) {
                ComponentType.LAB -> ComponentType.LAB
                ComponentType.TUTORIAL -> ComponentType.TUTORIAL
                else -> ComponentType.LECTURE
            }
            val key = "$mappedCourseId|${oneOff.dateEpochDay}|$safeStart|$safeEnd|$safeComp"
            val existingOneOff = existingOneOffsByKey[key]
            if (existingOneOff != null) {
                val updatedOneOff = existingOneOff.copy(
                    roomNumber = oneOff.roomNumber.trim().ifBlank { existingOneOff.roomNumber },
                    instructor = oneOff.instructor.trim().ifBlank { existingOneOff.instructor },
                    note = oneOff.note.trim().ifBlank { existingOneOff.note }
                )
                if (updatedOneOff != existingOneOff) {
                    updateOneOffClass(updatedOneOff)
                    existingOneOffsByKey[key] = updatedOneOff
                }
            } else {
                val inserted = OneOffClassEntity(
                    id = 0,
                    courseId = mappedCourseId,
                    semesterId = targetSemesterId,
                    dateEpochDay = oneOff.dateEpochDay,
                    startTime = safeStart,
                    endTime = safeEnd,
                    roomNumber = oneOff.roomNumber.trim(),
                    instructor = oneOff.instructor.trim(),
                    componentType = safeComp,
                    attendanceLogId = null,
                    note = oneOff.note.trim()
                )
                val newOneOffId = insertOneOffClass(inserted)
                existingOneOffsByKey[key] = inserted.copy(id = newOneOffId)
                oneOffsAdded++
            }
        }

        val existingHolidaysByDay = getAllHolidaysSync()
            .associateByTo(HashMap()) { h -> h.dateEpochDay }
        var holidaysAdded = 0
        for (holiday in holidays) {
            val existingHoliday = existingHolidaysByDay[holiday.dateEpochDay]
            val cleanedName = holiday.name.trim()
            if (existingHoliday == null) {
                val inserted = HolidayEntity(
                    id = 0,
                    semesterId = targetSemesterId,
                    dateEpochDay = holiday.dateEpochDay,
                    name = cleanedName
                )
                val newHolidayId = insertHoliday(inserted)
                existingHolidaysByDay[holiday.dateEpochDay] = inserted.copy(id = newHolidayId)
                holidaysAdded++
            } else if (existingHoliday.name.isBlank() && cleanedName.isNotBlank()) {
                val updatedHoliday = existingHoliday.copy(name = cleanedName)
                updateHoliday(updatedHoliday)
                existingHolidaysByDay[holiday.dateEpochDay] = updatedHoliday
            }
        }

        return SharedMergeCounts(
            coursesAdded = coursesAdded,
            schedulesAdded = schedulesAdded,
            examDatesAdded = examDatesAdded,
            oneOffsAdded = oneOffsAdded,
            holidaysAdded = holidaysAdded
        )
    }

    /**
     * Deletes semesters with zero courses, schedules, one-off classes, holidays, or exam dates
     * whenever at least one non-empty semester exists. Returns the deleted semester IDs.
     */
    private suspend fun pruneEmptySemesters(): Set<Long> {
        val allSemesters = getAllSemestersSync()
        if (allSemesters.isEmpty()) return emptySet()

        val nonEmptyIds = HashSet<Long>()
        getAllCoursesSync().mapTo(nonEmptyIds) { it.semesterId }
        getAllSchedulesSync().mapTo(nonEmptyIds) { it.semesterId }
        getAllOneOffClassesSync().mapTo(nonEmptyIds) { it.semesterId }
        getAllHolidaysSync().mapTo(nonEmptyIds) { it.semesterId }
        getAllExamDatesSync().mapTo(nonEmptyIds) { it.semesterId }

        if (nonEmptyIds.isEmpty()) {
            // Keep only a single semester when all are empty so no orphaned empty semesters remain
            val toDelete = allSemesters.drop(1)
            toDelete.forEach { deleteSemester(it) }
            return toDelete.mapTo(HashSet()) { it.id }
        }

        val deletedIds = HashSet<Long>()
        for (sem in allSemesters) {
            if (sem.id !in nonEmptyIds) {
                deleteSemester(sem)
                deletedIds.add(sem.id)
            }
        }
        return deletedIds
    }

    /**
     * Picks the semester with the latest end date (falling back to start date, then ID order).
     */
    private fun selectLatestSemester(semesters: List<SemesterEntity>): SemesterEntity {
        return semesters.maxWith(
            Comparator { a, b ->
                val endCmp = compareNullableEpochDescFirst(a.endDateEpochDay, b.endDateEpochDay)
                if (endCmp != 0) return@Comparator endCmp
                val startCmp = compareNullableEpochDescFirst(a.startDateEpochDay, b.startDateEpochDay)
                if (startCmp != 0) return@Comparator startCmp
                a.id.compareTo(b.id)
            }
        )
    }

    private fun compareNullableEpochDescFirst(a: Long?, b: Long?): Int = when {
        a == null && b == null -> 0
        a == null -> -1
        b == null -> 1
        else -> a.compareTo(b)
    }
}

data class BackupMergeResult(
    val semestersAdded: Int,
    val semestersMatched: Int,
    val coursesAdded: Int,
    val coursesMatched: Int,
    val schedulesAdded: Int,
    val logsAdded: Int,
    val oneOffsAdded: Int,
    val classNotesAdded: Int = 0,
    val holidaysAdded: Int = 0,
    val examDatesAdded: Int = 0,
    val semesterIdMap: Map<Long, Long>,
    val fileConflicts: List<String> = emptyList()
)

data class SharedSemesterImportResult(
    val semesterId: Long,
    val semesterName: String,
    val coursesAdded: Int,
    val schedulesAdded: Int,
    val examDatesAdded: Int = 0,
    val oneOffsAdded: Int = 0,
    val holidaysAdded: Int = 0
)

data class SharedSemesterImportItem(
    val semesterName: String,
    val startDateEpochDay: Long? = null,
    val endDateEpochDay: Long? = null,
    val courses: List<CourseEntity>,
    val schedules: List<ClassScheduleEntity>,
    val examDates: List<ExamDateEntity> = emptyList(),
    val oneOffClasses: List<OneOffClassEntity> = emptyList(),
    val holidays: List<HolidayEntity> = emptyList()
)

data class MultiSharedSemesterImportResult(
    val semestersAdded: Int,
    val semestersMatched: Int,
    val semesterResults: List<SharedSemesterImportResult>
) {
    val totalSemesters: Int get() = semesterResults.size
    val totalCoursesAdded: Int get() = semesterResults.sumOf { it.coursesAdded }
    val totalSchedulesAdded: Int get() = semesterResults.sumOf { it.schedulesAdded }
    val totalExamDatesAdded: Int get() = semesterResults.sumOf { it.examDatesAdded }
    val totalOneOffsAdded: Int get() = semesterResults.sumOf { it.oneOffsAdded }
    val totalHolidaysAdded: Int get() = semesterResults.sumOf { it.holidaysAdded }
}

private data class SharedMergeCounts(
    val coursesAdded: Int,
    val schedulesAdded: Int,
    val examDatesAdded: Int,
    val oneOffsAdded: Int,
    val holidaysAdded: Int
)


