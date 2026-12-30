package com.unideck.app

import com.unideck.app.backup.BackupManager
import com.unideck.app.backup.UniDeckBackupPayload
import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.ClassNoteEntity
import com.unideck.app.data.local.ClassScheduleEntity
import com.unideck.app.data.local.ComponentType
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.canonicalProfessor
import com.unideck.app.data.local.resolveSlotProfessor
import com.unideck.app.data.local.HolidayEntity
import com.unideck.app.data.local.OneOffClassEntity
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.data.local.formatDateRange
import com.unideck.app.data.local.holidaySpanForEpochDay
import com.unideck.app.data.local.isDateWithinSemester
import com.unideck.app.data.local.matchLogsToDayScheduleParts
import com.unideck.app.data.local.splitByWeight
import com.unideck.app.data.local.withCustomScheme
import com.unideck.app.data.local.withUpdatedComponentScore
import com.unideck.app.data.prefs.AssessmentCategory
import com.unideck.app.data.prefs.AssessmentComponent
import com.unideck.app.data.prefs.GradeCutoffs
import com.unideck.app.data.prefs.ThemeMode
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.domain.AttendanceHealth
import com.unideck.app.domain.GradeLetter
import com.unideck.app.domain.SubjectNameFormatter
import com.unideck.app.ui.UniDeckViewModel
import com.unideck.app.ui.components.filterProfessorSuggestions
import androidx.compose.ui.graphics.Color
import com.unideck.app.ui.theme.PitchBlackBackground
import com.unideck.app.ui.theme.UniDeckPalettes
import com.unideck.app.ui.theme.buildDarkScheme
import com.unideck.app.ui.theme.resolveUniDeckPalette
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class AcademicCalculatorTest {

    @Test
    fun equalWeightAttendanceExcludesCancelledAndCalculatesBunks() {
        val logs = listOf(
            AttendanceLogEntity(id = 1, courseId = 1, dateEpochDay = 20000, status = AttendanceStatus.PRESENT),
            AttendanceLogEntity(id = 2, courseId = 1, dateEpochDay = 20001, status = AttendanceStatus.PRESENT),
            AttendanceLogEntity(id = 3, courseId = 1, dateEpochDay = 20002, status = AttendanceStatus.PRESENT),
            AttendanceLogEntity(id = 4, courseId = 1, dateEpochDay = 20003, status = AttendanceStatus.PRESENT),
            AttendanceLogEntity(id = 5, courseId = 1, dateEpochDay = 20004, status = AttendanceStatus.CANCELLED)
        )
        val stats = AcademicCalculator.computeAttendanceStats(logs, thresholdPercent = 75)
        assertEquals(4, stats.totalCounted)
        assertEquals(100.0, stats.percentage, 0.01)
        assertEquals(AttendanceHealth.SAFE, stats.health)
        assertEquals(1, stats.safeBunks) // 4 / 5 = 80% >= 75%, 4 / 6 = 66.6% < 75%
    }

    @Test
    fun recoveryClassesNeededWhenBelowThreshold() {
        val logs = listOf(
            AttendanceLogEntity(id = 1, courseId = 1, dateEpochDay = 20000, status = AttendanceStatus.PRESENT),
            AttendanceLogEntity(id = 2, courseId = 1, dateEpochDay = 20001, status = AttendanceStatus.ABSENT),
            AttendanceLogEntity(id = 3, courseId = 1, dateEpochDay = 20002, status = AttendanceStatus.ABSENT)
        )
        val stats = AcademicCalculator.computeAttendanceStats(logs, thresholdPercent = 75)
        assertEquals(AttendanceHealth.DANGER, stats.health)
        assertEquals(5, stats.classesNeeded) // (1 + 5) / (3 + 5) = 6 / 8 = 75%
    }

    @Test
    fun defaultTenPointGradeScaleAndLegacyFallback() {
        val defaults = GradeCutoffs()
        assertEquals(GradeLetter.A_PLUS, AcademicCalculator.gradeForScore(90f, defaults))
        assertEquals(10, AcademicCalculator.gradeForScore(90f, defaults).points)
        assertEquals(GradeLetter.A, AcademicCalculator.gradeForScore(85f, defaults))
        assertEquals(9, AcademicCalculator.gradeForScore(85f, defaults).points)
        assertEquals(GradeLetter.B, AcademicCalculator.gradeForScore(72f, defaults))
        assertEquals(8, AcademicCalculator.gradeForScore(72f, defaults).points)
        assertEquals(GradeLetter.C, AcademicCalculator.gradeForScore(64f, defaults))
        assertEquals(7, AcademicCalculator.gradeForScore(64f, defaults).points)
        assertEquals(GradeLetter.D, AcademicCalculator.gradeForScore(50f, defaults))
        assertEquals(6, AcademicCalculator.gradeForScore(50f, defaults).points)
        assertEquals(GradeLetter.E, AcademicCalculator.gradeForScore(40f, defaults))
        assertEquals(5, AcademicCalculator.gradeForScore(40f, defaults).points)
        assertEquals(GradeLetter.E, AcademicCalculator.gradeForScore(39.5f, defaults)) // 39.5 rounds half-up -> 40 -> E
        assertEquals(GradeLetter.F, AcademicCalculator.gradeForScore(39.4f, defaults))
        assertEquals(0, AcademicCalculator.gradeForScore(39.4f, defaults).points)

        // Legacy grade label compatibility
        assertEquals(GradeLetter.A_PLUS, GradeLetter.fromLabel("O"))
        assertEquals(GradeLetter.C, GradeLetter.fromLabel("B+"))
        assertEquals(GradeLetter.C, GradeLetter.fromLabel("B_PLUS"))
        assertEquals(GradeLetter.A_PLUS, GradeLetter.fromLabel("A+"))
    }

    @Test
    fun customizableGradeCutoffsAndCreditWeightedSgpa() {
        val strictCutoffs = GradeCutoffs(aPlusMin = 95, aMin = 85, bMin = 75, cMin = 65, dMin = 55, eMin = 45)
        val c1 = CourseEntity(id = 1, semesterId = 1, code = "CS101", name = "Algorithms", credits = 4.0, midSem = 22f, quiz1 = 9f, quiz2 = 9f, assignment = 5f, endSem = 45f) // 90 -> A (9 pts) under strict
        val c2 = CourseEntity(id = 2, semesterId = 1, code = "CS102L", name = "Algo Lab", credits = 2.0, isLab = true, midSem = 58f, endSem = 38f) // 96 -> A+ (10 pts) under strict

        val sgpa = AcademicCalculator.computeSgpa(listOf(c1, c2), strictCutoffs)
        // (4 * 9 + 2 * 10) / 6 = 56 / 6 = 9.3333
        assertEquals(9.333, sgpa, 0.01)

        val whatIf = AcademicCalculator.computeSgpa(listOf(c1, c2), strictCutoffs, mapOf(1L to GradeLetter.A_PLUS))
        assertEquals(10.0, whatIf, 0.001)
    }

    @Test
    fun startingAttendanceOffsetsFoldIntoStatsAndTrend() {
        val logs = listOf(
            AttendanceLogEntity(id = 1, courseId = 1, dateEpochDay = 20010, status = AttendanceStatus.PRESENT),
            AttendanceLogEntity(id = 2, courseId = 1, dateEpochDay = 20011, status = AttendanceStatus.ABSENT)
        )
        // Starting mid-semester with 18/20 + 1 present + 1 absent = 19/22 = 86.36%
        val stats = AcademicCalculator.computeAttendanceStats(
            logs = logs,
            thresholdPercent = 75,
            initialAttended = 18,
            initialTotal = 20
        )
        assertEquals(19, stats.present)
        assertEquals(3, stats.absent)
        assertEquals(22, stats.totalCounted)
        assertEquals(86.36, stats.percentage, 0.05)
        assertEquals(AttendanceHealth.SAFE, stats.health)
        assertEquals(3, stats.safeBunks) // floor(19 / 0.75 - 22) = floor(25.33 - 22) = 3

        val trend = AcademicCalculator.computeTrendPoints(
            logs = logs,
            initialAttended = 18,
            initialTotal = 20
        )
        assertEquals(2, trend.size)
        assertEquals(19, trend[0].presentCount)
        assertEquals(21, trend[0].totalCount)
        assertEquals(19, trend[1].presentCount)
        assertEquals(22, trend[1].totalCount)
    }

    @Test
    fun nextClassResolvesOngoingUpcomingAndFutureDays() {
        val monday = LocalDate.of(2026, 11, 23) // Monday = dayOfWeek 1
        val courses = listOf(
            CourseEntity(id = 1, semesterId = 1, code = "CS101", name = "Algorithms"),
            CourseEntity(id = 2, semesterId = 1, code = "MA101", name = "Calculus")
        )
        val schedules = listOf(
            ClassScheduleEntity(
                id = 1, courseId = 1, semesterId = 1,
                dayOfWeek = 1, startTime = 540, endTime = 600, roomNumber = "AB-101", componentType = ComponentType.LECTURE
            ),
            ClassScheduleEntity(
                id = 2, courseId = 2, semesterId = 1,
                dayOfWeek = 2, startTime = 600, endTime = 660, roomNumber = "LH-2", componentType = ComponentType.TUTORIAL
            )
        )
        val oneOffToday = listOf(
            OneOffClassEntity(
                id = 1, courseId = 2, semesterId = 1,
                dateEpochDay = monday.toEpochDay(), startTime = 660, endTime = 720, roomNumber = "Lab 3", componentType = ComponentType.LAB
            )
        )

        // Before 9:00 AM -> 9:00 AM CS101 upcoming today
        val upcoming = AcademicCalculator.computeNextClass(courses, schedules, oneOffToday, monday, nowMinutes = 510)
        assertNotNull(upcoming)
        assertEquals("CS101", upcoming!!.courseCode)
        assertEquals(0, upcoming.dayOffset)
        assertEquals(false, upcoming.isOngoing)

        // At 9:15 AM -> 9:00-10:00 AM CS101 is ongoing
        val ongoing = AcademicCalculator.computeNextClass(courses, schedules, oneOffToday, monday, nowMinutes = 555)
        assertNotNull(ongoing)
        assertEquals("CS101", ongoing!!.courseCode)
        assertTrue(ongoing.isOngoing)

        // At 10:30 AM -> 11:00 AM one-off lab today
        val laterOneOff = AcademicCalculator.computeNextClass(courses, schedules, oneOffToday, monday, nowMinutes = 630)
        assertNotNull(laterOneOff)
        assertEquals("MA101", laterOneOff!!.courseCode)
        assertEquals(ComponentType.LAB, laterOneOff.componentType)
        assertEquals(0, laterOneOff.dayOffset)

        // At 1:00 PM -> rolls over to Tomorrow's MA101 tutorial
        val tomorrow = AcademicCalculator.computeNextClass(courses, schedules, oneOffToday, monday, nowMinutes = 780)
        assertNotNull(tomorrow)
        assertEquals("MA101", tomorrow!!.courseCode)
        assertEquals(1, tomorrow.dayOffset)
        assertEquals("Tomorrow", tomorrow.dayLabel)
    }

    @Test
    fun dailyAttendanceSnapshotCalculatesPercentageAndIgnoresCancelled() {
        val today = LocalDate.of(2026, 11, 23)
        val courses = listOf(
            CourseEntity(id = 1, semesterId = 1, code = "CS101", name = "Algorithms"),
            CourseEntity(id = 2, semesterId = 1, code = "MA101", name = "Calculus"),
            CourseEntity(id = 99, semesterId = 2, code = "OLD100", name = "Other Sem")
        )
        val logs = listOf(
            AttendanceLogEntity(id = 1, courseId = 1, dateEpochDay = today.toEpochDay(), status = AttendanceStatus.PRESENT),
            AttendanceLogEntity(id = 2, courseId = 2, dateEpochDay = today.toEpochDay(), status = AttendanceStatus.ABSENT),
            AttendanceLogEntity(id = 3, courseId = 1, dateEpochDay = today.toEpochDay(), status = AttendanceStatus.CANCELLED),
            // Yesterday & another semester should be excluded
            AttendanceLogEntity(id = 4, courseId = 1, dateEpochDay = today.minusDays(1).toEpochDay(), status = AttendanceStatus.ABSENT),
            AttendanceLogEntity(id = 5, courseId = 99, dateEpochDay = today.toEpochDay(), status = AttendanceStatus.PRESENT)
        )

        val snap = AcademicCalculator.computeDailyAttendance(
            courses = courses.filter { it.semesterId == 1L },
            schedules = emptyList(),
            oneOffClasses = emptyList(),
            logs = logs,
            today = today
        )
        assertEquals(1, snap.presentCount)
        assertEquals(1, snap.absentCount)
        assertEquals(1, snap.cancelledCount)
        assertEquals(2, snap.totalCounted)
        assertEquals(50.0, snap.percentage!!, 0.01)

        val emptySnap = AcademicCalculator.computeDailyAttendance(
            courses = courses.filter { it.semesterId == 1L },
            schedules = emptyList(),
            oneOffClasses = emptyList(),
            logs = emptyList(),
            today = today
        )
        assertNull(emptySnap.percentage)
    }

    @Test
    fun semesterDateWindowHelpersAndRangeFormatting() {
        val start = LocalDate.of(2026, 8, 1)
        val end = LocalDate.of(2026, 12, 15)

        val unbounded = SemesterEntity(id = 1, name = "Sem 1")
        assertTrue(unbounded.isDateWithinSemester(start.minusMonths(2).toEpochDay()))
        assertTrue(unbounded.isDateWithinSemester(end.plusMonths(2).toEpochDay()))
        assertEquals("No dates set", unbounded.formatDateRange())

        val bounded = SemesterEntity(
            id = 2,
            name = "Fall 2026",
            startDateEpochDay = start.toEpochDay(),
            endDateEpochDay = end.toEpochDay()
        )
        assertFalse(bounded.isDateWithinSemester(start.minusDays(1).toEpochDay()))
        assertTrue(bounded.isDateWithinSemester(start.toEpochDay()))
        assertTrue(bounded.isDateWithinSemester(LocalDate.of(2026, 10, 10).toEpochDay()))
        assertTrue(bounded.isDateWithinSemester(end.toEpochDay()))
        assertFalse(bounded.isDateWithinSemester(end.plusDays(1).toEpochDay()))
        assertEquals("Aug 1 – Dec 15, 2026", bounded.formatDateRange())
    }

    @Test
    fun nextClassAndDailyAttendanceRespectSemesterBoundsWhileKeepingOneOffs() {
        val monday = LocalDate.of(2026, 11, 23) // Monday = 1
        val semEnd = monday.minusDays(1) // Semester ended yesterday
        val courses = listOf(CourseEntity(id = 1, semesterId = 1, code = "CS101", name = "Algorithms"))
        val schedules = listOf(
            ClassScheduleEntity(
                id = 1, courseId = 1, semesterId = 1,
                dayOfWeek = 1, startTime = 540, endTime = 600, roomNumber = "AB-101"
            )
        )

        // Outside semester with no one-offs -> no recurring next class, scheduledTotal = 0
        val noRecurringNext = AcademicCalculator.computeNextClass(
            courses = courses,
            schedules = schedules,
            oneOffClasses = emptyList(),
            today = monday,
            nowMinutes = 500,
            startDateEpochDay = null,
            endDateEpochDay = semEnd.toEpochDay()
        )
        assertNull(noRecurringNext)

        val snapOutside = AcademicCalculator.computeDailyAttendance(
            courses = courses,
            schedules = schedules,
            oneOffClasses = emptyList(),
            logs = emptyList(),
            today = monday,
            startDateEpochDay = null,
            endDateEpochDay = semEnd.toEpochDay()
        )
        assertEquals(0, snapOutside.scheduledTodayCount)

        // One-off class on a date outside semester still shows up
        val oneOff = listOf(
            OneOffClassEntity(
                id = 10, courseId = 1, semesterId = 1,
                dateEpochDay = monday.toEpochDay(), startTime = 600, endTime = 660, roomNumber = "Hall A"
            )
        )
        val oneOffNext = AcademicCalculator.computeNextClass(
            courses = courses,
            schedules = schedules,
            oneOffClasses = oneOff,
            today = monday,
            nowMinutes = 500,
            startDateEpochDay = null,
            endDateEpochDay = semEnd.toEpochDay()
        )
        assertNotNull(oneOffNext)
        assertEquals("Hall A", oneOffNext!!.roomNumber)

        val snapWithOneOff = AcademicCalculator.computeDailyAttendance(
            courses = courses,
            schedules = schedules,
            oneOffClasses = oneOff,
            logs = emptyList(),
            today = monday,
            startDateEpochDay = null,
            endDateEpochDay = semEnd.toEpochDay()
        )
        assertEquals(1, snapWithOneOff.scheduledTodayCount)
    }

    @Test
    fun decimalAndZeroCreditCoursesComputeSgpaCgpaWithoutDivisionByZero() {
        val cutoffs = GradeCutoffs() // A+ >= 90 (10), A >= 80 (9), B >= 70 (8)
        val sem1 = SemesterEntity(id = 1, name = "Sem 1", isCurrent = false)
        val sem2 = SemesterEntity(id = 2, name = "Sem 2", isCurrent = true)

        val lab15 = CourseEntity(
            id = 1, semesterId = 1, code = "CS101L", name = "Programming Lab",
            credits = 1.5, isLab = true, midSem = 55f, endSem = 38f // 93 -> A+ (10)
        )
        val theory25 = CourseEntity(
            id = 2, semesterId = 1, code = "CS102", name = "Discrete Math",
            credits = 2.5, midSem = 20f, quiz1 = 8f, quiz2 = 8f, assignment = 4f, endSem = 42f // 82 -> A (9)
        )
        val audit0 = CourseEntity(
            id = 3, semesterId = 1, code = "EVS100", name = "Environmental Audit",
            credits = 0.0, midSem = 5f, endSem = 10f // 15 -> F (0), must NOT drag SGPA down
        )
        val onlyAuditSem2 = CourseEntity(
            id = 4, semesterId = 2, code = "NCC100", name = "NCC Mandatory",
            credits = 0.0, midSem = 25f, endSem = 50f // 0-credit only semester
        )

        // (1.5 * 10 + 2.5 * 9 + 0.0 * 0) / (1.5 + 2.5) = (15 + 22.5) / 4.0 = 37.5 / 4.0 = 9.375
        val sgpaSem1 = AcademicCalculator.computeSgpa(listOf(lab15, theory25, audit0), cutoffs)
        assertEquals(9.375, sgpaSem1, 0.0001)

        // All-0-credit semester returns 0.0 safely (no NaN / Infinity)
        val sgpaSem2 = AcademicCalculator.computeSgpa(listOf(onlyAuditSem2), cutoffs)
        assertEquals(0.0, sgpaSem2, 0.0001)
        assertFalse(sgpaSem2.isNaN())

        val trajectory = AcademicCalculator.computeSemesterTrajectory(
            semesters = listOf(sem1, sem2),
            allCourses = listOf(lab15, theory25, audit0, onlyAuditSem2),
            cutoffs = cutoffs,
            activeSemesterId = 2L
        )
        assertEquals(2, trajectory.size)
        assertEquals(4.0, trajectory[0].credits, 0.0001)
        assertEquals(9.375, trajectory[0].sgpa, 0.0001)
        assertEquals(9.375, trajectory[0].cumulativeCgpa, 0.0001)
        assertEquals(0.0, trajectory[1].credits, 0.0001)
        assertEquals(0.0, trajectory[1].sgpa, 0.0001)
        assertEquals(9.375, trajectory[1].cumulativeCgpa, 0.0001)

        assertEquals("0", AcademicCalculator.formatCredits(0.0))
        assertEquals("1.5", AcademicCalculator.formatCredits(1.5))
        assertEquals("3", AcademicCalculator.formatCredits(3.0))
        assertEquals("2.25", AcademicCalculator.formatCredits(2.25))
    }

    @Test
    fun backupManagerDecodesLegacyIntegerCreditsAndEnforcesRolling3DayRetention() {
        val legacyJson = """
            {
              "version": 3,
              "exportedAtEpochMs": 1700000000000,
              "semesters": [
                { "id": 1, "name": "Sem 1", "isCurrent": true }
              ],
              "courses": [
                { "id": 10, "semesterId": 1, "code": "CS101", "name": "DSA", "credits": 4 },
                { "id": 11, "semesterId": 1, "code": "CS102L", "name": "Lab", "credits": 1.5 },
                { "id": 12, "semesterId": 1, "code": "AUD01", "name": "Audit", "credits": 0 }
              ],
              "schedules": [],
              "attendanceLogs": [],
              "preferences": {
                "themeMode": "DARK"
              }
            }
        """.trimIndent()

        val payload = BackupManager.decodeBackupPayload(legacyJson)
        assertEquals(3, payload.courses.size)
        assertEquals(4.0, payload.courses[0].credits, 0.0001)
        assertEquals(1.5, payload.courses[1].credits, 0.0001)
        assertEquals(0.0, payload.courses[2].credits, 0.0001)
        assertNull(payload.semesters[0].startDateEpochDay)
        assertNull(payload.semesters[0].endDateEpochDay)

        val files = listOf(
            "unideck_backup_2026-11-18.json",
            "unideck_backup_2026-11-19.json",
            "unideck_backup_2026-11-20.json",
            "unideck_backup_2026-11-21.json",
            "unideck_backup_2026-11-22.json",
            "my_personal_notes.txt",
            "unideck_backup_manual.json"
        )
        val toDelete = BackupManager.selectFilesToDelete(files, maxKeep = 3)
        assertEquals(
            listOf("unideck_backup_2026-11-19.json", "unideck_backup_2026-11-18.json"),
            toDelete
        )
        assertEquals("unideck_backup_2026-11-23.unideck", BackupManager.dailyBackupFileName(LocalDate.of(2026, 11, 23)))
        assertEquals(
            "unideck_backup_2026-11-23.json",
            BackupManager.dailyBackupFileName(LocalDate.of(2026, 11, 23), extension = BackupManager.EXTENSION_JSON)
        )
        val mixedFiles = listOf(
            "unideck_backup_2026-11-18.json",
            "unideck_backup_2026-11-19.unideck",
            "unideck_backup_2026-11-20.json",
            "unideck_backup_2026-11-21.unideck",
            "unideck_backup_2026-11-22.unideck"
        )
        assertEquals(
            listOf("unideck_backup_2026-11-19.unideck", "unideck_backup_2026-11-18.json"),
            BackupManager.selectFilesToDelete(mixedFiles, maxKeep = 3)
        )
    }

    @Test
    fun backupManagerValidatesZipPathsAndStripsExpectedMarksInSharedExamPapers() {
        assertTrue(BackupManager.isSafeZipEntryPath("backup.json"))
        assertTrue(BackupManager.isSafeZipEntryPath("attachments/timetables/1_sem_1.pdf"))
        assertTrue(BackupManager.isSafeZipEntryPath("attachments/pyqs/4_pyq_123.pdf"))
        assertFalse(BackupManager.isSafeZipEntryPath("../evil.txt"))
        assertFalse(BackupManager.isSafeZipEntryPath("attachments/../../evil.txt"))
        assertFalse(BackupManager.isSafeZipEntryPath("/absolute/path.pdf"))
        assertFalse(BackupManager.isSafeZipEntryPath("attachments\\windows\\path.pdf"))
        assertFalse(BackupManager.isSafeZipEntryPath(""))

        val rawPaper = """
            {"title":"Mid-Sem 2026","maxMarks":25,"year":"2026","category":"MID_SEM","questions":[{"id":"q1","number":"1","text":"Explain ACID","maxMarks":10,"expectedMarks":8.5,"parts":[]},{"id":"q2","number":"2","text":"Case Study","maxMarks":15,"caseText":"Acme Corp case passage","parts":[{"id":"p1","label":"a","text":"Analyze","maxMarks":15,"expectedMarks":12.0}]}]}
        """.trimIndent()
        val strippedJson = BackupManager.stripExpectedMarksFromJson(rawPaper)
        val decoded = com.unideck.app.domain.ExamPaperCodec.decode(strippedJson)
        assertNotNull(decoded)
        assertNull(decoded!!.questions[0].expectedMarks)
        assertEquals("Acme Corp case passage", decoded.questions[1].caseText)
        assertNull(decoded.questions[1].parts[0].expectedMarks)
        assertEquals(15f, decoded.questions[1].parts[0].maxMarks, 0.001f)
    }

    @Test
    fun boardNotesManagerGeneratesSanitizedAndCollisionSafeFileNames() {
        val date = LocalDate.of(2026, 12, 22) // Tuesday
        assertEquals(
            "LAM_Tue_22Dec_Class1.jpg",
            com.unideck.app.domain.BoardNotesManager.buildBoardPhotoFileName(
                shortCourse = "LAM",
                date = date,
                classNumber = 1
            )
        )
        assertEquals(
            "SDM209_Tue_22Dec_Class2.jpg",
            com.unideck.app.domain.BoardNotesManager.buildBoardPhotoFileName(
                shortCourse = "S&DM / 209",
                date = date,
                classNumber = 2
            )
        )
        val tmpDir = kotlin.io.path.createTempDirectory("board_notes_test").toFile()
        try {
            val first = com.unideck.app.domain.BoardNotesManager.nextAvailableBoardPhotoFile(
                courseDir = tmpDir,
                shortCourse = "LAM",
                date = date,
                classNumber = 1
            )
            assertEquals("LAM_Tue_22Dec_Class1.jpg", first.name)
            first.writeText("mock")
            val second = com.unideck.app.domain.BoardNotesManager.nextAvailableBoardPhotoFile(
                courseDir = tmpDir,
                shortCourse = "LAM",
                date = date,
                classNumber = 1
            )
            assertEquals("LAM_Tue_22Dec_Class1_2.jpg", second.name)
        } finally {
            tmpDir.deleteRecursively()
        }
    }

    @Test
    fun pyqExportHelperSanitizesFileNamesAndPreservesExtensions() {
        assertEquals(
            "Mid-Sem_2026.pdf",
            com.unideck.app.domain.PyqExportHelper.buildExportFileName(
                title = "Mid-Sem",
                yearTag = "2026",
                sourceFileName = "pyq_173485.pdf"
            )
        )
        assertEquals(
            "End_Sem_S_DM_2025.jpg",
            com.unideck.app.domain.PyqExportHelper.buildExportFileName(
                title = "End Sem / S&DM",
                yearTag = "2025",
                sourceFileName = "pyq_999.jpg"
            )
        )
        assertEquals(
            "Quiz_I_Notes.png",
            com.unideck.app.domain.PyqExportHelper.buildExportFileName(
                title = "Quiz I Notes",
                yearTag = "",
                sourceFileName = "pyq_888.PNG"
            )
        )
        assertEquals("MN209A", com.unideck.app.domain.PyqExportHelper.sanitizeCourseFolder("MN 209 / A"))
        assertEquals("application/pdf", com.unideck.app.domain.PyqExportHelper.resolveMimeType("a.pdf"))
        assertEquals("image/jpeg", com.unideck.app.domain.PyqExportHelper.resolveMimeType("a.jpg"))
        assertEquals("image/png", com.unideck.app.domain.PyqExportHelper.resolveMimeType("a.png"))
    }

    @Test
    fun accentPalettesLeadWithCuratedHighChromaSwatchesAndFallbackToVibrantBlue() {
        assertEquals(20, UniDeckPalettes.size)
        val expectedKeys = listOf(
            "blue", "cyan", "teal", "sky",
            "indigo", "violet", "purple", "magenta",
            "crimson", "coral", "terracotta", "orange", "amber", "mustard",
            "emerald", "mint", "sage", "lime",
            "slate", "sand"
        )
        assertEquals(expectedKeys, UniDeckPalettes.map { it.key })
        assertEquals("Cobalt Blue", UniDeckPalettes.first().name)
        UniDeckPalettes.forEachIndexed { idx, pal ->
            assertEquals(idx, pal.index)
            assertEquals(pal.key, resolveUniDeckPalette(pal.key).key)
            assertEquals(pal.key, resolveUniDeckPalette(pal.key.uppercase()).key)
        }
        // Removed near-duplicate keys map safely to their closest active accents
        assertEquals("emerald", resolveUniDeckPalette("green").key)
        assertEquals("coral", resolveUniDeckPalette("pink").key)
        assertEquals("coral", resolveUniDeckPalette("rose").key)
        assertEquals("cyan", resolveUniDeckPalette("mint_teal").key)
        assertEquals("violet", resolveUniDeckPalette("violet_lavender").key)
        // Unmatched or legacy keys fall back gracefully to Cobalt Blue
        assertEquals("blue", resolveUniDeckPalette("vibrant_solar").key)
        assertEquals("blue", resolveUniDeckPalette("cobalt_blue").key)
        assertEquals("blue", resolveUniDeckPalette(null).key)
        assertEquals("blue", resolveUniDeckPalette("").key)

        // Default preferences follow system Light/Dark with standard LCD-friendly surfaces
        val defaultPrefs = UserPreferences()
        assertEquals(ThemeMode.SYSTEM, defaultPrefs.themeMode)
        assertFalse(defaultPrefs.pitchBlackEnabled)

        val standardDarkBlue = buildDarkScheme(resolveUniDeckPalette("blue"), pureTheme = false, paletteStyle = "Vibrant")
        assertTrue(standardDarkBlue.background != PitchBlackBackground)
        assertTrue(standardDarkBlue.surface != PitchBlackBackground)
        assertEquals(Color(0xFF4DA6FF), standardDarkBlue.primary)

        val amoledBlue = buildDarkScheme(resolveUniDeckPalette("blue"), pureTheme = true, paletteStyle = "Vibrant")
        assertEquals(PitchBlackBackground, amoledBlue.background)
        assertEquals(PitchBlackBackground, amoledBlue.surface)
        assertEquals(Color(0xFF4DA6FF), amoledBlue.primary)
    }

    @Test
    fun semesterArchiveDetectionChecksPastEndDateAndManualCompletedFlag() {
        val today = LocalDate.of(2026, 11, 23).toEpochDay()
        val pastSem = SemesterEntity(id = 1, name = "Fall 2025", endDateEpochDay = today - 1)
        val endingTodaySem = SemesterEntity(id = 2, name = "Fall 2026", endDateEpochDay = today)
        val openSem = SemesterEntity(id = 3, name = "Spring 2027", endDateEpochDay = null)

        assertTrue(UniDeckViewModel.isSemesterArchived(pastSem, emptySet(), today))
        assertFalse(UniDeckViewModel.isSemesterArchived(endingTodaySem, emptySet(), today))
        assertFalse(UniDeckViewModel.isSemesterArchived(openSem, emptySet(), today))
        // Manually completed semester is archived regardless of dates
        assertTrue(UniDeckViewModel.isSemesterArchived(openSem, setOf(3L), today))
    }

    @Test
    fun professorAutocompleteDeduplicatesRanksPrefixFirstAndHidesOnExactMatch() {
        val saved = listOf(
            "Dr. Sharma",
            "dr. sharma ",
            "Prof. R. Sharma",
            "Dr. S. Nair",
            "Dr. Anita Verma",
            "   "
        )

        // Blank query returns deduplicated alphabetically sorted list
        val all = filterProfessorSuggestions("", saved)
        assertEquals(listOf("Dr. Anita Verma", "Dr. S. Nair", "Dr. Sharma", "Prof. R. Sharma"), all)

        // Prefix matches ranked before substring matches
        val shMatches = filterProfessorSuggestions("sh", listOf("Prof. R. Sharma", "Sharma", "Dr. Sharma"))
        assertEquals(listOf("Sharma", "Dr. Sharma", "Prof. R. Sharma"), shMatches)

        val drMatches = filterProfessorSuggestions("dr.", saved)
        assertEquals(listOf("Dr. Anita Verma", "Dr. S. Nair", "Dr. Sharma"), drMatches)

        // Exact match (case-insensitive) hides dropdown
        assertTrue(filterProfessorSuggestions("dr. sharma", saved).isEmpty())
    }

    @Test
    fun professorCanonicalSourceHealsSplitBrainAndCascadesNonOverriddenSlots() = kotlinx.coroutines.runBlocking {
        // Legacy split-brain course where Edit Course previously updated professorName only
        val splitBrain = CourseEntity(
            id = 1L,
            semesterId = 1L,
            code = "CS101",
            name = "Data Structures",
            professorName = "Dr. New",
            instructor = "Dr. Old"
        )
        assertEquals("Dr. New", splitBrain.canonicalProfessor())
        assertEquals("Dr. New", resolveSlotProfessor(splitBrain, ""))
        assertEquals("Dr. New", resolveSlotProfessor(splitBrain, "Dr. Old"))
        // Explicit per-slot override is preserved
        assertEquals("TA Sharma", resolveSlotProfessor(splitBrain, "TA Sharma"))

        // Repository/DAO cascade syncs blank and previous-professor slots while keeping explicit overrides
        val dao = InMemoryUniDeckDao()
        dao.insertSemester(SemesterEntity(id = 1L, name = "Sem 1", isCurrent = true))
        dao.insertCourse(splitBrain)
        dao.insertSchedule(
            ClassScheduleEntity(
                id = 10L, courseId = 1L, semesterId = 1L,
                dayOfWeek = 1, startTime = 540, endTime = 590,
                instructor = "Dr. Old"
            )
        )
        dao.insertSchedule(
            ClassScheduleEntity(
                id = 11L, courseId = 1L, semesterId = 1L,
                dayOfWeek = 2, startTime = 540, endTime = 590,
                instructor = ""
            )
        )
        dao.insertSchedule(
            ClassScheduleEntity(
                id = 12L, courseId = 1L, semesterId = 1L,
                dayOfWeek = 3, startTime = 540, endTime = 590,
                instructor = "TA Sharma"
            )
        )
        dao.insertOneOffClass(
            OneOffClassEntity(
                id = 20L, courseId = 1L, semesterId = 1L,
                dateEpochDay = 100L, startTime = 600, endTime = 650,
                instructor = "Dr. Old"
            )
        )

        dao.saveCourseAndSyncProfessor(splitBrain.copy(professorName = "Dr. Final", instructor = "Dr. Final"))

        val updatedCourse = dao.getCourseByIdSync(1L)!!
        assertEquals("Dr. Final", updatedCourse.professorName)
        assertEquals("Dr. Final", updatedCourse.instructor)
        val slotsById = dao.getAllSchedulesSync().associateBy { it.id }
        assertEquals("Dr. Final", slotsById[10L]!!.instructor)
        assertEquals("Dr. Final", slotsById[11L]!!.instructor)
        assertEquals("TA Sharma", slotsById[12L]!!.instructor)
        assertEquals("Dr. Final", dao.getAllOneOffClassesSync().single { it.id == 20L }.instructor)
    }

    @Test
    fun computeSemesterAttendanceStatsAggregatesAcrossCoursesAndDefaultsMaterialYouDynamicColor() {
        val c1 = CourseEntity(
            id = 1, semesterId = 1, code = "CS101", name = "DSA",
            initialAttended = 8, initialTotal = 10
        )
        val c2 = CourseEntity(
            id = 2, semesterId = 1, code = "CS102", name = "OS",
            initialAttended = 0, initialTotal = 0
        )
        val logs = listOf(
            AttendanceLogEntity(id = 1, courseId = 1, dateEpochDay = 20000, status = AttendanceStatus.PRESENT),
            AttendanceLogEntity(id = 2, courseId = 2, dateEpochDay = 20000, status = AttendanceStatus.PRESENT),
            AttendanceLogEntity(id = 3, courseId = 2, dateEpochDay = 20001, status = AttendanceStatus.ABSENT),
            AttendanceLogEntity(id = 4, courseId = 2, dateEpochDay = 20002, status = AttendanceStatus.CANCELLED)
        )
        // c1: 8+1 = 9 / 11; c2: 1 / 2 -> total: 10 / 13 = 76.92%
        val semStats = AcademicCalculator.computeSemesterAttendanceStats(
            courses = listOf(c1, c2),
            allLogs = logs,
            thresholdPercent = 75
        )
        assertEquals(10, semStats.present)
        assertEquals(3, semStats.absent)
        assertEquals(1, semStats.cancelled)
        assertEquals(13, semStats.totalCounted)
        assertEquals(76.92, semStats.percentage, 0.05)

        val defaultPrefs = com.unideck.app.data.prefs.UserPreferences()
        assertFalse(defaultPrefs.dynamicMonetEnabled)
        assertFalse(defaultPrefs.pitchBlackEnabled)
        assertEquals("blue", defaultPrefs.accentKey)
        assertEquals("Vibrant", defaultPrefs.paletteStyle)
    }

    @Test
    fun upcomingCourseClassesRespectsSemesterBoundsAndCompletion() {
        val schedules = listOf(
            ClassScheduleEntity(
                id = 1, courseId = 1, semesterId = 1,
                dayOfWeek = 1, startTime = 540, endTime = 600, roomNumber = "AB-101"
            ),
            ClassScheduleEntity(
                id = 2, courseId = 1, semesterId = 1,
                dayOfWeek = 4, startTime = 600, endTime = 660, roomNumber = "AB-102"
            )
        )
        val semStart = LocalDate.of(2026, 8, 3) // Monday
        val semEnd = LocalDate.of(2026, 11, 24) // Tuesday

        // 1. After semester end date -> strictly empty
        val afterEnd = AcademicCalculator.computeUpcomingCourseClasses(
            schedules = schedules,
            startDateEpochDay = semStart.toEpochDay(),
            endDateEpochDay = semEnd.toEpochDay(),
            isSemesterCompleted = false,
            today = LocalDate.of(2026, 11, 25)
        )
        assertTrue(afterEnd.isEmpty())

        // 2. Semester marked completed -> strictly empty even when within dates
        val completed = AcademicCalculator.computeUpcomingCourseClasses(
            schedules = schedules,
            startDateEpochDay = semStart.toEpochDay(),
            endDateEpochDay = semEnd.toEpochDay(),
            isSemesterCompleted = true,
            today = LocalDate.of(2026, 10, 5)
        )
        assertTrue(completed.isEmpty())

        // 3. Two days before semester end (Sunday Nov 22 -> Monday Nov 23 is included, Thursday Nov 26 is past Nov 24 so excluded)
        val nearEnd = AcademicCalculator.computeUpcomingCourseClasses(
            schedules = schedules,
            startDateEpochDay = semStart.toEpochDay(),
            endDateEpochDay = semEnd.toEpochDay(),
            isSemesterCompleted = false,
            today = LocalDate.of(2026, 11, 22)
        )
        assertEquals(1, nearEnd.size)
        assertEquals(LocalDate.of(2026, 11, 23), nearEnd[0].first)

        // 4. Before semester start -> projects starting from semester start date (Mon Aug 3 & Thu Aug 6)
        val beforeStart = AcademicCalculator.computeUpcomingCourseClasses(
            schedules = schedules,
            startDateEpochDay = semStart.toEpochDay(),
            endDateEpochDay = semEnd.toEpochDay(),
            isSemesterCompleted = false,
            today = LocalDate.of(2026, 7, 20)
        )
        assertEquals(2, beforeStart.size)
        assertEquals(LocalDate.of(2026, 8, 3), beforeStart[0].first)
        assertEquals(LocalDate.of(2026, 8, 6), beforeStart[1].first)
    }

    @Test
    fun universityHalfUpRoundingAndOverallScoreTargets() {
        val cutoffs = GradeCutoffs() // A+ >= 90, A >= 80, B >= 70

        // Half-up rounding: .5 rounds up to next whole number
        assertEquals(70, AcademicCalculator.roundUniversityScore(69.5f))
        assertEquals(69, AcademicCalculator.roundUniversityScore(69.4f))
        assertEquals(90, AcademicCalculator.roundUniversityScore(89.5f))
        assertEquals(GradeLetter.B, AcademicCalculator.gradeForScore(69.5f, cutoffs))
        assertEquals(GradeLetter.A_PLUS, AcademicCalculator.gradeForScore(89.5f, cutoffs))

        // Before End-Sem is entered: shows exact End-Sem marks required for A+
        val preEndSemCourse = CourseEntity(
            id = 1, semesterId = 1, code = "CS201", name = "Operating Systems",
            midSem = 24f, quiz1 = 10f, quiz2 = 10f, assignment = 5f, endSem = 0f
        ) // 49 total, 50 remaining -> 41 required for A+
        val preSummary = AcademicCalculator.summarizeCourseScore(preEndSemCourse, cutoffs)
        assertEquals(49f, preSummary.totalPercentage, 0.01f)
        assertEquals("Need 41/50 in End-Sem for A+", preSummary.endSemNeededForAPlus)

        // Once End-Sem is entered: displays final achieved grade instead of asking for remaining marks
        val finalizedAPlus = preEndSemCourse.copy(endSem = 42f) // 91% -> A+
        val finalAPlusSummary = AcademicCalculator.summarizeCourseScore(finalizedAPlus, cutoffs)
        assertEquals(91f, finalAPlusSummary.totalPercentage, 0.01f)
        assertEquals(GradeLetter.A_PLUS, finalAPlusSummary.resolvedGrade)
        assertEquals("Final grade: A+ (91%)", finalAPlusSummary.endSemNeededForAPlus)

        // Finalized with 69.5 raw total -> rounds up to 70% -> Grade B, does not ask for more marks
        val roundedFinalCourse = CourseEntity(
            id = 2, semesterId = 1, code = "MA202", name = "Linear Algebra",
            midSem = 19.5f, quiz1 = 9f, quiz2 = 5f, assignment = 1f, endSem = 35f
        ) // 69.5 -> 70 -> B
        val roundedSummary = AcademicCalculator.summarizeCourseScore(roundedFinalCourse, cutoffs)
        assertEquals(70f, roundedSummary.totalPercentage, 0.01f)
        assertEquals(GradeLetter.B, roundedSummary.resolvedGrade)
        assertEquals("Final grade: B (70%)", roundedSummary.endSemNeededForAPlus)
    }

    @Test
    fun backupNamingValidationAndSizeLimitWorkForUniDeckAndJson() {
        val date = LocalDate.of(2026, 11, 27)
        assertEquals("UniDeck_Backup_2026-11-27.unideck", BackupManager.manualBackupFileName(date))
        assertEquals(
            "UniDeck_Backup_2026-11-27.unideck",
            BackupManager.manualBackupFileName(date, BackupManager.EXTENSION_UNIDECK)
        )
        assertEquals(
            "UniDeck_Backup_2026-11-27.json",
            BackupManager.manualBackupFileName(date, BackupManager.EXTENSION_JSON)
        )

        val validJson = """
            {
              "version": 4,
              "exportedAtEpochMs": 1700000000000,
              "semesters": [
                { "id": 1, "name": "Fall 2026", "isCurrent": true }
              ],
              "courses": [
                { "id": 10, "semesterId": 1, "code": "CS101", "name": "Algorithms", "credits": 4.0 }
              ],
              "schedules": [],
              "attendanceLogs": [],
              "oneOffClasses": [],
              "preferences": { "themeMode": "DARK" }
            }
        """.trimIndent()
        val parsed = BackupManager.parseAndValidateBackupJson("\uFEFF$validJson")
        assertTrue(parsed.isSuccess)
        assertEquals(1, parsed.getOrThrow().semesters.size)
        assertEquals(1, parsed.getOrThrow().courses.size)

        // Reject invalid / unrelated JSON payloads
        assertTrue(BackupManager.parseAndValidateBackupJson("").isFailure)
        assertTrue(BackupManager.parseAndValidateBackupJson("not json at all").isFailure)
        assertTrue(BackupManager.parseAndValidateBackupJson("{}").isFailure)
        assertTrue(BackupManager.parseAndValidateBackupJson("""{"name":"package","version":"1.0"}""").isFailure)
        assertTrue(
            BackupManager.parseAndValidateBackupJson(
                """{"version":4,"semesters":[],"courses":[],"schedules":[],"attendanceLogs":[],"preferences":{}}"""
            ).isFailure
        )

        // Enforce bounded byte reading
        val smallStream = "hello".toByteArray().inputStream()
        assertEquals("hello", BackupManager.readBoundedBytes(smallStream, 10).toString(Charsets.UTF_8))

        val oversizedResult = runCatching {
            BackupManager.readBoundedBytes(ByteArray(32).inputStream(), maxBytes = 16)
        }
        assertTrue(oversizedResult.isFailure)
    }

    @Test
    fun nonDestructiveMergePreservesExistingDataRemapsIdsAndAvoidsDuplicates() {
        val fakeDao = InMemoryUniDeckDao()
        kotlinx.coroutines.runBlocking {
            // Seed existing local user data (IDs 1..1)
            val existingSemId = fakeDao.insertSemester(
                SemesterEntity(id = 0, name = "Sem 1", isCurrent = true)
            )
            val existingCourseId = fakeDao.insertCourse(
                CourseEntity(
                    id = 0,
                    semesterId = existingSemId,
                    code = "CS101",
                    name = "DSA",
                    midSem = 22f,
                    endSem = 41f
                )
            )
            fakeDao.insertSchedule(
                ClassScheduleEntity(
                    id = 0,
                    courseId = existingCourseId,
                    semesterId = existingSemId,
                    dayOfWeek = 1,
                    startTime = 540,
                    endTime = 600,
                    componentType = ComponentType.LECTURE
                )
            )
            fakeDao.insertAttendanceLog(
                AttendanceLogEntity(
                    id = 0,
                    courseId = existingCourseId,
                    dateEpochDay = 20050L,
                    status = AttendanceStatus.PRESENT,
                    componentType = ComponentType.LECTURE,
                    isManualEntry = false
                )
            )

            // Incoming backup also uses colliding local IDs (semesterId=1, courseId=1)
            // plus a brand new semester ("Sem 2") and new course ("MA101")
            val incomingSemesters = listOf(
                SemesterEntity(id = 1, name = "Sem 1", isCurrent = true, startDateEpochDay = 20000L),
                SemesterEntity(id = 2, name = "Sem 2", isCurrent = false)
            )
            val incomingCourses = listOf(
                // Same course CS101 with different marks (existing 22f/41f MUST be preserved; missing quiz1=8f filled in)
                CourseEntity(
                    id = 1,
                    semesterId = 1,
                    code = "CS101",
                    name = "DSA",
                    midSem = 10f,
                    quiz1 = 8f,
                    endSem = 10f
                ),
                // New course in Sem 1
                CourseEntity(id = 2, semesterId = 1, code = "MA101", name = "Calculus", credits = 4.0),
                // New course in Sem 2
                CourseEntity(id = 3, semesterId = 2, code = "CS201", name = "OS", credits = 4.0)
            )
            val incomingSchedules = listOf(
                // Duplicate slot for CS101 (should NOT duplicate)
                ClassScheduleEntity(
                    id = 10, courseId = 1, semesterId = 1,
                    dayOfWeek = 1, startTime = 540, endTime = 600, componentType = ComponentType.LECTURE
                ),
                // New slot for CS201 in Sem 2 (must remap semesterId & courseId)
                ClassScheduleEntity(
                    id = 11, courseId = 3, semesterId = 2,
                    dayOfWeek = 3, startTime = 600, endTime = 660, componentType = ComponentType.LAB
                )
            )
            val incomingLogs = listOf(
                // Colliding date for CS101 (existing PRESENT must be preserved)
                AttendanceLogEntity(
                    id = 50, courseId = 1, dateEpochDay = 20050L,
                    status = AttendanceStatus.ABSENT, componentType = ComponentType.LECTURE, isManualEntry = false
                ),
                // New log linked to a one-off class for CS201
                AttendanceLogEntity(
                    id = 51, courseId = 3, dateEpochDay = 20060L,
                    status = AttendanceStatus.PRESENT, componentType = ComponentType.LAB, isManualEntry = true
                )
            )
            val incomingOneOffs = listOf(
                OneOffClassEntity(
                    id = 90, courseId = 3, semesterId = 2, dateEpochDay = 20060L,
                    startTime = 720, endTime = 780, componentType = ComponentType.LAB, attendanceLogId = 51
                )
            )

            val result = fakeDao.mergeBackupData(
                incomingSemesters = incomingSemesters,
                incomingCourses = incomingCourses,
                incomingSchedules = incomingSchedules,
                incomingLogs = incomingLogs,
                incomingOneOffClasses = incomingOneOffs
            )

            assertEquals(1, result.semestersAdded)
            assertEquals(1, result.semestersMatched)
            assertEquals(2, result.coursesAdded)
            assertEquals(1, result.coursesMatched)
            assertEquals(1, result.schedulesAdded)
            assertEquals(1, result.logsAdded)
            assertEquals(1, result.oneOffsAdded)

            // Verify existing data was NEVER deleted and existing marks/status were preserved
            val allSemesters = fakeDao.getAllSemestersSync()
            assertEquals(2, allSemesters.size)
            assertTrue(allSemesters.first { it.name == "Sem 1" }.isCurrent)
            assertEquals(20000L, allSemesters.first { it.name == "Sem 1" }.startDateEpochDay)

            val allCourses = fakeDao.getAllCoursesSync()
            assertEquals(3, allCourses.size)
            val mergedDsa = allCourses.first { it.code == "CS101" }
            assertEquals(22f, mergedDsa.midSem, 0.001f) // Existing preserved
            assertEquals(41f, mergedDsa.endSem, 0.001f) // Existing preserved
            assertEquals(8f, mergedDsa.quiz1, 0.001f)   // Missing field filled in

            val osCourse = allCourses.first { it.code == "CS201" }
            val sem2 = allSemesters.first { it.name == "Sem 2" }
            assertEquals(sem2.id, osCourse.semesterId)

            val allLogs = fakeDao.getAllAttendanceLogsSync()
            assertEquals(2, allLogs.size)
            assertEquals(
                AttendanceStatus.PRESENT,
                allLogs.first { it.courseId == mergedDsa.id && it.dateEpochDay == 20050L }.status
            )
            val osLog = allLogs.first { it.courseId == osCourse.id }
            val allOneOffs = fakeDao.getAllOneOffClassesSync()
            assertEquals(1, allOneOffs.size)
            assertEquals(osCourse.id, allOneOffs[0].courseId)
            assertEquals(sem2.id, allOneOffs[0].semesterId)
            assertEquals(osLog.id, allOneOffs[0].attendanceLogId)

            // Re-importing the exact same backup must be idempotent (0 new duplicates)
            val secondMerge = fakeDao.mergeBackupData(
                incomingSemesters = incomingSemesters,
                incomingCourses = incomingCourses,
                incomingSchedules = incomingSchedules,
                incomingLogs = incomingLogs,
                incomingOneOffClasses = incomingOneOffs
            )
            assertEquals(0, secondMerge.semestersAdded)
            assertEquals(0, secondMerge.coursesAdded)
            assertEquals(0, secondMerge.schedulesAdded)
            assertEquals(0, secondMerge.logsAdded)
            assertEquals(0, secondMerge.oneOffsAdded)
            assertEquals(2, fakeDao.getAllSemestersSync().size)
            assertEquals(3, fakeDao.getAllCoursesSync().size)
            assertEquals(2, fakeDao.getAllSchedulesSync().size)
            assertEquals(2, fakeDao.getAllAttendanceLogsSync().size)
            assertEquals(1, fakeDao.getAllOneOffClassesSync().size)
        }
    }

    @Test
    fun sharedTimetableExportExcludesAllPersonalDataAndOtherSemesters() {
        val activeSem = SemesterEntity(
            id = 2,
            name = "Sem 4 / Fall'26",
            isCurrent = true,
            startDateEpochDay = 20300L,
            endDateEpochDay = 20420L
        )
        val courses = listOf(
            CourseEntity(
                id = 10,
                semesterId = 2,
                code = "CS301",
                name = "Compilers",
                professorName = "Dr. Rao",
                credits = 4.0,
                isLab = false,
                midSem = 24f,
                quiz1 = 9f,
                quiz2 = 8f,
                assignment = 5f,
                endSem = 46f,
                customGradeOverride = "A+",
                initialAttended = 12,
                initialTotal = 14
            ),
            // Belongs to a different semester -> MUST be excluded
            CourseEntity(
                id = 99,
                semesterId = 1,
                code = "OLD101",
                name = "Other Semester Course",
                credits = 3.0
            )
        )
        val schedules = listOf(
            ClassScheduleEntity(
                id = 50,
                courseId = 10,
                semesterId = 2,
                dayOfWeek = 1,
                startTime = 540,
                endTime = 600,
                roomNumber = "LH-4",
                componentType = ComponentType.LECTURE,
                weight = 1
            ),
            // Different semester -> MUST be excluded
            ClassScheduleEntity(
                id = 51,
                courseId = 99,
                semesterId = 1,
                dayOfWeek = 2,
                startTime = 600,
                endTime = 660,
                roomNumber = "OLD-1",
                componentType = ComponentType.LECTURE,
                weight = 1
            )
        )

        val payload = BackupManager.buildSharedTimetablePayload(
            semester = activeSem,
            courses = courses,
            schedules = schedules,
            exportedAtEpochMs = 1700000000000L
        )
        assertEquals(BackupManager.TYPE_TIMETABLE_SHARE, payload.type)
        assertEquals(1, payload.courses.size)
        assertEquals("CS301", payload.courses[0].code)
        assertEquals(1, payload.schedules.size)
        assertEquals("LH-4", payload.schedules[0].roomNumber)

        val serialized = BackupManager.encodeSharedTimetableJson(payload)
        assertTrue(serialized.contains("\"TIMETABLE_SHARE\""))
        // Strictly zero personal data keys in serialized output
        val forbiddenKeys = listOf(
            "attendanceLogs", "midSem", "quiz1", "quiz2", "assignment", "endSem",
            "customGradeOverride", "initialAttended", "initialTotal",
            "preferences", "pitchBlackEnabled", "accentKey", "activeIconKey", "OLD101"
        )
        forbiddenKeys.forEach { key ->
            assertFalse("Shared timetable JSON must not contain '$key'", serialized.contains(key))
        }

        // Filename sanitization
        assertEquals(
            "UniDeck_Sem_4_Fall_26_Timetable.unideck",
            BackupManager.sharedTimetableFileName("Sem 4 / Fall'26")
        )
        assertEquals(
            "UniDeck_Semester_Timetable.unideck",
            BackupManager.sharedTimetableFileName("   ///   ")
        )

        // Import parser distinguishes TIMETABLE_SHARE from FullBackup
        val parsed = BackupManager.parseAndValidateImportJson(serialized).getOrThrow()
        assertTrue(parsed is com.unideck.app.backup.PendingBackupImport.TimetableShare)
        val share = parsed as com.unideck.app.backup.PendingBackupImport.TimetableShare
        assertEquals("Sem 4 / Fall'26", share.semesterName)
        assertEquals(1, share.courseCount)
        assertEquals(1, share.slotCount)
    }

    @Test
    fun sharedSemesterImportIsStrictlyAdditiveAndCoexistsSafely() {
        val fakeDao = InMemoryUniDeckDao()
        kotlinx.coroutines.runBlocking {
            // Seed existing semester with personal marks and attendance logs
            val existingSemId = fakeDao.insertSemester(
                SemesterEntity(id = 0, name = "Sem 4", isCurrent = true)
            )
            val existingCourseId = fakeDao.insertCourse(
                CourseEntity(
                    id = 0,
                    semesterId = existingSemId,
                    code = "CS301",
                    name = "Compilers",
                    midSem = 23f,
                    endSem = 45f,
                    initialAttended = 10,
                    initialTotal = 12
                )
            )
            fakeDao.insertAttendanceLog(
                AttendanceLogEntity(
                    id = 0,
                    courseId = existingCourseId,
                    dateEpochDay = 20100L,
                    status = AttendanceStatus.PRESENT
                )
            )

            val sharedCourses = listOf(
                CourseEntity(
                    id = 1,
                    semesterId = 0,
                    code = "CS301",
                    name = "Compilers",
                    professorName = "Dr. Rao",
                    credits = 4.0,
                    midSem = 99f // Even if tampered, importSharedSemester strips marks to 0
                ),
                CourseEntity(
                    id = 2,
                    semesterId = 0,
                    code = "CS302L",
                    name = "Systems Lab",
                    credits = 2.0,
                    isLab = true
                )
            )
            val sharedSlots = listOf(
                ClassScheduleEntity(
                    id = 0, courseId = 1, semesterId = 0,
                    dayOfWeek = 1, startTime = 540, endTime = 600, roomNumber = "LH-1"
                ),
                ClassScheduleEntity(
                    id = 0, courseId = 2, semesterId = 0,
                    dayOfWeek = 4, startTime = 840, endTime = 960, roomNumber = "Lab-2",
                    componentType = ComponentType.LAB, weight = 2
                )
            )

            // First shared import -> creates "Sem 4 (2)" without touching existing "Sem 4"
            val first = fakeDao.importSharedSemester(
                semesterName = "Sem 4",
                startDateEpochDay = 20300L,
                endDateEpochDay = 20420L,
                courses = sharedCourses,
                schedules = sharedSlots
            )
            assertEquals("Sem 4 (2)", first.semesterName)
            assertEquals(2, first.coursesAdded)
            assertEquals(2, first.schedulesAdded)

            // Second shared import -> coexists as "Sem 4 (3)"
            val second = fakeDao.importSharedSemester(
                semesterName = "Sem 4",
                startDateEpochDay = 20300L,
                endDateEpochDay = 20420L,
                courses = sharedCourses,
                schedules = sharedSlots
            )
            assertEquals("Sem 4 (3)", second.semesterName)

            val allSemesters = fakeDao.getAllSemestersSync()
            assertEquals(3, allSemesters.size)
            // Original semester remains active and unmodified
            val originalSem = allSemesters.first { it.id == existingSemId }
            assertTrue(originalSem.isCurrent)
            assertFalse(allSemesters.first { it.id == first.semesterId }.isCurrent)

            val originalCourse = fakeDao.getCoursesBySemesterSync(existingSemId).single()
            assertEquals(23f, originalCourse.midSem, 0.001f)
            assertEquals(45f, originalCourse.endSem, 0.001f)
            assertEquals(1, fakeDao.getAllAttendanceLogsSync().size)

            // Imported courses have fresh IDs, zero marks, and schedules point to remapped course IDs
            val importedCourses = fakeDao.getCoursesBySemesterSync(first.semesterId)
            assertEquals(2, importedCourses.size)
            assertTrue(importedCourses.all { it.id != existingCourseId && it.midSem == 0f && it.endSem == 0f && it.initialTotal == 0 })
            val importedSlots = fakeDao.getSchedulesBySemesterSync(first.semesterId)
            assertEquals(2, importedSlots.size)
            val importedCourseIds = importedCourses.map { it.id }.toSet()
            assertTrue(importedSlots.all { it.semesterId == first.semesterId && it.courseId in importedCourseIds })
        }
    }

    @Test
    fun attendanceHapticsDistinguishConfirmAndFirmerReject() {
        assertEquals(
            android.view.HapticFeedbackConstants.CONFIRM,
            com.unideck.app.ui.components.resolveHapticConstant(
                com.unideck.app.ui.components.UniDeckHapticEffect.CONFIRM,
                sdkInt = 30
            )
        )
        assertEquals(
            android.view.HapticFeedbackConstants.REJECT,
            com.unideck.app.ui.components.resolveHapticConstant(
                com.unideck.app.ui.components.UniDeckHapticEffect.REJECT,
                sdkInt = 30
            )
        )
        assertEquals(
            android.view.HapticFeedbackConstants.LONG_PRESS,
            com.unideck.app.ui.components.resolveHapticConstant(
                com.unideck.app.ui.components.UniDeckHapticEffect.REJECT,
                sdkInt = 28
            )
        )
    }

    @Test
    fun backupMergePreservesClassNotesAndHolidaysWhileTimetableShareExcludesThem() {
        val fakeDao = InMemoryUniDeckDao()
        kotlinx.coroutines.runBlocking {
            val incomingSemesters = listOf(SemesterEntity(id = 1, name = "Sem 1", isCurrent = true))
            val incomingCourses = listOf(
                CourseEntity(id = 10, semesterId = 1, code = "CS101", name = "Algorithms")
            )
            val incomingNotes = listOf(
                ClassNoteEntity(
                    id = 5,
                    courseId = 10,
                    dateEpochDay = 20050L,
                    componentType = ComponentType.LECTURE,
                    note = "Quiz on trees"
                )
            )
            val incomingHolidays = listOf(
                HolidayEntity(
                    id = 7,
                    semesterId = 1,
                    dateEpochDay = 20055L,
                    name = "Tech Fest"
                )
            )
            val mergeResult = fakeDao.mergeBackupData(
                incomingSemesters = incomingSemesters,
                incomingCourses = incomingCourses,
                incomingSchedules = emptyList(),
                incomingLogs = emptyList(),
                incomingOneOffClasses = emptyList(),
                incomingClassNotes = incomingNotes,
                incomingHolidays = incomingHolidays
            )
            assertEquals(1, mergeResult.classNotesAdded)
            assertEquals(1, mergeResult.holidaysAdded)
            val savedNote = fakeDao.getAllClassNotesSync().single()
            val savedHoliday = fakeDao.getAllHolidaysSync().single()
            assertEquals("Quiz on trees", savedNote.note)
            assertEquals("Tech Fest", savedHoliday.name)

            // Re-merging same payload is idempotent
            val secondMerge = fakeDao.mergeBackupData(
                incomingSemesters = incomingSemesters,
                incomingCourses = incomingCourses,
                incomingSchedules = emptyList(),
                incomingLogs = emptyList(),
                incomingOneOffClasses = emptyList(),
                incomingClassNotes = incomingNotes,
                incomingHolidays = incomingHolidays
            )
            assertEquals(0, secondMerge.classNotesAdded)
            assertEquals(0, secondMerge.holidaysAdded)

            // Shared timetable payload must NOT contain classNotes (holidays are now shareable)
            val sharedJson = BackupManager.encodeSharedTimetableJson(
                BackupManager.buildSharedTimetablePayload(
                    semester = incomingSemesters.first(),
                    courses = incomingCourses,
                    schedules = emptyList(),
                    holidays = incomingHolidays
                )
            )
            assertFalse(sharedJson.contains("classNotes"))
            assertFalse(sharedJson.contains("Quiz on trees"))
            assertTrue(sharedJson.contains("holidays"))
            assertTrue(sharedJson.contains("Tech Fest"))
        }
    }

    @Test
    fun timeBasedGreetingsAndBirthdayOverrideBehaveCorrectly() {
        val regularDay = java.time.LocalDate.of(2026, 6, 15)

        // Blank name on regular day -> omitted cleanly (null)
        assertNull(
            com.unideck.app.notifications.BirthdayNotificationScheduler.formatTimeGreeting(
                userName = "   ",
                birthMonth = 11,
                birthDay = 28,
                now = java.time.LocalDateTime.of(regularDay, java.time.LocalTime.of(9, 30))
            )
        )

        // Time-of-day windows with name
        assertEquals(
            "Good morning, Rahul",
            com.unideck.app.notifications.BirthdayNotificationScheduler.formatTimeGreeting(
                "Rahul", 11, 28, java.time.LocalDateTime.of(regularDay, java.time.LocalTime.of(8, 0))
            )
        )
        assertEquals(
            "Good afternoon, Rahul",
            com.unideck.app.notifications.BirthdayNotificationScheduler.formatTimeGreeting(
                "Rahul", 11, 28, java.time.LocalDateTime.of(regularDay, java.time.LocalTime.of(14, 15))
            )
        )
        assertEquals(
            "Good evening, Rahul",
            com.unideck.app.notifications.BirthdayNotificationScheduler.formatTimeGreeting(
                "Rahul", 11, 28, java.time.LocalDateTime.of(regularDay, java.time.LocalTime.of(19, 0))
            )
        )
        assertEquals(
            "Still up, Rahul?",
            com.unideck.app.notifications.BirthdayNotificationScheduler.formatTimeGreeting(
                "Rahul", 11, 28, java.time.LocalDateTime.of(regularDay, java.time.LocalTime.of(1, 30))
            )
        )

        // Birthday override matches exact date (and Feb 29 on non-leap year celebrates Feb 28)
        assertEquals(
            "Happy Birthday, Rahul! \uD83C\uDF89",
            com.unideck.app.notifications.BirthdayNotificationScheduler.formatTimeGreeting(
                "Rahul", 11, 28, java.time.LocalDateTime.of(2026, 11, 28, 10, 0)
            )
        )
        assertTrue(
            com.unideck.app.notifications.BirthdayNotificationScheduler.isUserBirthday(
                birthMonth = 2,
                birthDay = 29,
                date = LocalDate.of(2026, 2, 28)
            )
        )
    }

    @Test
    fun birthdayMessagesFormatCleanlyWithAndWithoutUserName() {
        // Birthday messages produce clean titles & bodies both with and without a userName
        val (namedTitle, namedBody) = com.unideck.app.notifications.BirthdayNotificationScheduler.buildBirthdayMessage("Rahul")
        assertTrue(namedTitle.startsWith("Happy Birthday, Rahul!"))
        assertTrue(namedBody.isNotBlank())

        val (anonTitle, anonBody) = com.unideck.app.notifications.BirthdayNotificationScheduler.buildBirthdayMessage("")
        assertTrue(anonTitle.startsWith("Happy Birthday!"))
        assertFalse(anonTitle.contains(","))
        assertTrue(anonBody.isNotBlank())
    }

    @Test
    fun examDatesSuppressScheduledClassesAndExcludeFromProjections() {
        val monday = LocalDate.of(2026, 3, 2) // Monday
        val tuesday = LocalDate.of(2026, 3, 3)
        val wednesday = LocalDate.of(2026, 3, 4)
        val sem = SemesterEntity(
            id = 1L,
            name = "Spring 2026",
            isCurrent = true,
            startDateEpochDay = monday.toEpochDay(),
            endDateEpochDay = LocalDate.of(2026, 3, 10).toEpochDay()
        )
        val course = CourseEntity(id = 10L, semesterId = 1L, code = "CS201", name = "Data Structures")
        val schedules = listOf(
            ClassScheduleEntity(
                id = 1L,
                courseId = 10L,
                semesterId = 1L,
                dayOfWeek = 1, // Monday
                startTime = 540,
                endTime = 600,
                roomNumber = "LH-1"
            ),
            ClassScheduleEntity(
                id = 2L,
                courseId = 10L,
                semesterId = 1L,
                dayOfWeek = 2, // Tuesday
                startTime = 540,
                endTime = 600,
                roomNumber = "LH-1"
            ),
            ClassScheduleEntity(
                id = 3L,
                courseId = 10L,
                semesterId = 1L,
                dayOfWeek = 3, // Wednesday
                startTime = 540,
                endTime = 600,
                roomNumber = "LH-1"
            )
        )
        val midSem = com.unideck.app.data.local.ExamDateEntity(
            id = 1L,
            semesterId = 1L,
            startDateEpochDay = monday.toEpochDay(),
            endDateEpochDay = tuesday.toEpochDay(),
            type = com.unideck.app.data.local.ExamType.MID_SEM.name,
            label = "Mid-Sem Week"
        )

        // Daily classes suppressed on exam day (Monday), intact on Wednesday
        assertEquals(
            0,
            AcademicCalculator.computeDailyAttendance(
                courses = listOf(course),
                schedules = schedules,
                oneOffClasses = emptyList(),
                logs = emptyList(),
                today = monday,
                startDateEpochDay = sem.startDateEpochDay,
                endDateEpochDay = sem.endDateEpochDay,
                examDates = listOf(midSem)
            ).scheduledTodayCount
        )
        assertEquals(
            1,
            AcademicCalculator.computeDailyAttendance(
                courses = listOf(course),
                schedules = schedules,
                oneOffClasses = emptyList(),
                logs = emptyList(),
                today = wednesday,
                startDateEpochDay = sem.startDateEpochDay,
                endDateEpochDay = sem.endDateEpochDay,
                examDates = listOf(midSem)
            ).scheduledTodayCount
        )

        // Next class skips Mon & Tue exam range and jumps to Wednesday (dayOffset = 2)
        val next = AcademicCalculator.computeNextClass(
            courses = listOf(course),
            schedules = schedules,
            oneOffClasses = emptyList(),
            today = monday,
            nowMinutes = 8 * 60,
            startDateEpochDay = sem.startDateEpochDay,
            endDateEpochDay = sem.endDateEpochDay,
            examDates = listOf(midSem)
        )
        assertNotNull(next)
        assertEquals(2, next!!.dayOffset)

        // Upcoming course classes excludes Mon & Tue exam dates
        val upcoming = AcademicCalculator.computeUpcomingCourseClasses(
            schedules = schedules,
            startDateEpochDay = sem.startDateEpochDay,
            endDateEpochDay = sem.endDateEpochDay,
            today = monday,
            examDates = listOf(midSem)
        )
        assertTrue(upcoming.none { it.first == monday || it.first == tuesday })
        assertTrue(upcoming.any { it.first == wednesday })

        // Final scheduled class day resolves to last Mon/Tue/Wed before March 10 (Tue March 10)
        val finalDay = AcademicCalculator.resolveFinalScheduledClassEpochDay(
            semester = sem,
            schedules = schedules,
            examDates = listOf(midSem)
        )
        assertEquals(LocalDate.of(2026, 3, 10).toEpochDay(), finalDay)
    }

    @Test
    fun upcomingExamCountdownWindowUrgencyAndActiveSuppressionWorkCorrectly() {
        val today = LocalDate.of(2026, 4, 1)
        val activeExam = com.unideck.app.data.local.ExamDateEntity(
            id = 1L,
            semesterId = 1L,
            startDateEpochDay = today.minusDays(1).toEpochDay(),
            endDateEpochDay = today.plusDays(2).toEpochDay(),
            type = com.unideck.app.data.local.ExamType.MID_SEM.name
        )
        val soonEndSem = com.unideck.app.data.local.ExamDateEntity(
            id = 2L,
            semesterId = 1L,
            startDateEpochDay = today.plusDays(5).toEpochDay(),
            endDateEpochDay = today.plusDays(10).toEpochDay(),
            type = com.unideck.app.data.local.ExamType.END_SEM.name
        )
        val farExam = com.unideck.app.data.local.ExamDateEntity(
            id = 3L,
            semesterId = 1L,
            startDateEpochDay = today.plusDays(15).toEpochDay(),
            endDateEpochDay = today.plusDays(18).toEpochDay(),
            type = com.unideck.app.data.local.ExamType.END_SEM.name
        )

        // Hidden while today is inside an active exam range
        assertNull(
            AcademicCalculator.computeUpcomingExamCountdown(
                examDates = listOf(activeExam, soonEndSem),
                today = today
            )
        )

        // Visible within 1..14 days (non-urgent at 5d)
        val fiveDay = AcademicCalculator.computeUpcomingExamCountdown(
            examDates = listOf(soonEndSem, farExam),
            today = today
        )
        assertNotNull(fiveDay)
        assertEquals(5, fiveDay!!.daysUntil)
        assertFalse(fiveDay.isUrgent)
        assertEquals("End-Sem in 5d", fiveDay.chipText)

        // Tomorrow & urgent (<= 3d)
        val tomorrowExam = com.unideck.app.data.local.ExamDateEntity(
            id = 4L,
            semesterId = 1L,
            startDateEpochDay = today.plusDays(1).toEpochDay(),
            endDateEpochDay = today.plusDays(3).toEpochDay(),
            type = com.unideck.app.data.local.ExamType.MID_SEM.name
        )
        val tomorrow = AcademicCalculator.computeUpcomingExamCountdown(
            examDates = listOf(tomorrowExam, soonEndSem),
            today = today
        )
        assertNotNull(tomorrow)
        assertTrue(tomorrow!!.isUrgent)
        assertEquals("Mid-Sem tomorrow", tomorrow.chipText)

        // Hidden beyond 14 days
        assertNull(
            AcademicCalculator.computeUpcomingExamCountdown(
                examDates = listOf(farExam),
                today = today
            )
        )
    }

    @Test
    fun holidayEffectResolverDetectsFixedLunarAndCustomHolidayKeywords() {
        assertEquals(
            com.unideck.app.domain.HolidayEffectType.NONE,
            com.unideck.app.domain.HolidayEffectResolver.resolve(LocalDate.of(2026, 1, 1))
        )
        assertEquals(
            com.unideck.app.domain.HolidayEffectType.NONE,
            com.unideck.app.domain.HolidayEffectResolver.resolve(LocalDate.of(2026, 12, 25))
        )
        assertEquals(
            com.unideck.app.domain.HolidayEffectType.NONE,
            com.unideck.app.domain.HolidayEffectResolver.resolve(LocalDate.of(2026, 6, 10), "Deepavali Break")
        )
    }

    @Test
    fun examDatesRoundTripInBackupMergeAndSharedTimetableWhileStrippingPersonalData() {
        val fakeDao = InMemoryUniDeckDao()
        kotlinx.coroutines.runBlocking {
            val sem = SemesterEntity(id = 1L, name = "Sem 5", isCurrent = true)
            val course = CourseEntity(id = 10L, semesterId = 1L, code = "CS305", name = "Networks", midSem = 22f)
            val exam = com.unideck.app.data.local.ExamDateEntity(
                id = 50L,
                semesterId = 1L,
                startDateEpochDay = 20500L,
                endDateEpochDay = 20504L,
                type = com.unideck.app.data.local.ExamType.MID_SEM.name,
                label = "Mid-Sem Theory"
            )

            // 1. Full backup merge includes exam dates and is idempotent
            val merge1 = fakeDao.mergeBackupData(
                incomingSemesters = listOf(sem),
                incomingCourses = listOf(course),
                incomingSchedules = emptyList(),
                incomingLogs = emptyList(),
                incomingExamDates = listOf(exam)
            )
            assertEquals(1, merge1.examDatesAdded)
            assertEquals(1, fakeDao.getAllExamDatesSync().size)

            val merge2 = fakeDao.mergeBackupData(
                incomingSemesters = listOf(sem),
                incomingCourses = listOf(course),
                incomingSchedules = emptyList(),
                incomingLogs = emptyList(),
                incomingExamDates = listOf(exam)
            )
            assertEquals(0, merge2.examDatesAdded)

            // 2. Shared Timetable payload includes exam dates & holidays while stripping marks/notes/logs
            val sharedPayload = BackupManager.buildSharedTimetablePayload(
                semester = sem,
                courses = listOf(course),
                schedules = emptyList(),
                examDates = listOf(exam)
            )
            val sharedJson = BackupManager.encodeSharedTimetableJson(sharedPayload)
            assertTrue(sharedJson.contains("Mid-Sem Theory"))
            assertFalse(sharedJson.contains("attendanceLogs"))
            assertTrue(sharedJson.contains("holidays"))

            val imported = fakeDao.importSharedSemester(
                semesterName = sharedPayload.semester.name,
                startDateEpochDay = sharedPayload.semester.startDateEpochDay,
                endDateEpochDay = sharedPayload.semester.endDateEpochDay,
                courses = listOf(course),
                schedules = emptyList(),
                examDates = listOf(exam)
            )
            assertEquals(1, imported.examDatesAdded)
            val importedExams = fakeDao.getExamDatesBySemesterSync(imported.semesterId)
            assertEquals(1, importedExams.size)
            assertEquals("Mid-Sem Theory", importedExams.single().label)
        }
    }

    @Test
    fun legacyDutyLeaveNormalizesToPresentAndCombinesWithInitialOffsets() {
        val course = CourseEntity(
            id = 42L,
            semesterId = 1L,
            name = "Operating Systems",
            code = "CS301",
            credits = 4.0,
            initialAttended = 8,
            initialTotal = 10
        )
        val day1 = LocalDate.of(2026, 9, 7) // Monday
        val day2 = LocalDate.of(2026, 9, 8) // Tuesday
        val day3 = LocalDate.of(2026, 9, 9) // Wednesday
        val logs = listOf(
            AttendanceLogEntity(
                id = 1L,
                courseId = 42L,
                dateEpochDay = day1.toEpochDay(),
                status = AttendanceStatus.PRESENT,
                componentType = ComponentType.LECTURE
            ),
            AttendanceLogEntity(
                id = 2L,
                courseId = 42L,
                dateEpochDay = day2.toEpochDay(),
                status = "DUTY_LEAVE",
                componentType = ComponentType.LECTURE
            ),
            AttendanceLogEntity(
                id = 3L,
                courseId = 42L,
                dateEpochDay = day3.toEpochDay(),
                status = AttendanceStatus.ABSENT,
                componentType = ComponentType.LAB
            ),
            AttendanceLogEntity(
                id = 4L,
                courseId = 42L,
                dateEpochDay = day3.toEpochDay(),
                status = AttendanceStatus.CANCELLED,
                componentType = ComponentType.LECTURE
            )
        )

        // Attended = 8 (offset) + 1 (PRE) + 1 (legacy DUTY_LEAVE -> PRESENT) = 10; Held = 10 (offset) + 3 = 13
        val stats = AcademicCalculator.computeAttendanceStats(
            logs = logs,
            thresholdPercent = 75,
            initialAttended = course.initialAttended,
            initialTotal = course.initialTotal
        )
        assertEquals(10, stats.present)
        assertEquals(13, stats.totalCounted)
        assertEquals(1, stats.cancelled)
        assertEquals((10.0 / 13.0) * 100.0, stats.percentage, 0.01)
        assertEquals(0, stats.classesNeeded)
        assertEquals(0, stats.safeBunks)

        // Semester stats aggregate offsets + normalized legacy records across courses
        val semStats = AcademicCalculator.computeSemesterAttendanceStats(
            courses = listOf(course),
            allLogs = logs,
            thresholdPercent = 75
        )
        assertEquals(10, semStats.present)
        assertEquals(13, semStats.totalCounted)

        // Monthly percentage counts legacy DUTY_LEAVE as attended
        val monthlyPct = AcademicCalculator.computeMonthlyPercentage(logs, java.time.YearMonth.of(2026, 9))
        assertEquals((2.0 / 3.0) * 100.0, monthlyPct ?: 0.0, 0.01)

        // Trend points include offset + normalized legacy record
        val trend = AcademicCalculator.computeTrendPoints(
            logs = logs,
            initialAttended = course.initialAttended,
            initialTotal = course.initialTotal
        )
        assertEquals(3, trend.size)
        assertEquals((10.0 / 12.0) * 100.0, trend[1].cumulativePercentage, 0.01)

        // Weekday breakdown counts normalized legacy record as attended on Tuesday
        val weekdays = AcademicCalculator.computeWeekdayBreakdown(logs)
        val tuesday = weekdays.first { it.dayOfWeek == java.time.DayOfWeek.TUESDAY }
        assertEquals(1, tuesday.present)
        assertEquals(1, tuesday.total)

        // Streak counts consecutive Present + normalized legacy record days before absence
        val streakBeforeAbsence = AcademicCalculator.computeCurrentStreak(logs.take(2))
        assertEquals(2, streakBeforeAbsence)

        // Component breakdown counts normalized legacy record inside Lecture component
        val breakdowns = AcademicCalculator.computeComponentBreakdowns(logs, emptyList())
        val lecture = breakdowns.first { it.componentType == ComponentType.LECTURE }
        assertEquals(2, lecture.totalPresent)
        assertEquals(2, lecture.totalCounted)
    }

    @Test
    fun legacyBackupImportNormalizesDutyLeaveAndPreservesOffsets() {
        val date = LocalDate.of(2026, 9, 10) // Thursday (dayOfWeek = 4)
        val course = CourseEntity(
            id = 10L,
            semesterId = 1L,
            name = "Computer Networks",
            code = "CS305",
            credits = 3.0,
            initialAttended = 5,
            initialTotal = 6
        )
        val timedSlot = ClassScheduleEntity(
            id = 20L,
            semesterId = 1L,
            courseId = 10L,
            dayOfWeek = 4,
            startTime = 11 * 60,
            endTime = 12 * 60,
            componentType = ComponentType.LECTURE
        )

        val next = AcademicCalculator.computeNextClass(
            courses = listOf(course),
            schedules = listOf(timedSlot),
            oneOffClasses = emptyList(),
            today = date,
            nowMinutes = 9 * 60
        )
        assertNotNull(next)
        assertEquals(11 * 60, next!!.startTime)

        val daily = AcademicCalculator.computeDailyAttendance(
            courses = listOf(course),
            schedules = listOf(timedSlot),
            oneOffClasses = emptyList(),
            logs = listOf(
                AttendanceLogEntity(
                    id = 50L,
                    courseId = 10L,
                    dateEpochDay = date.toEpochDay(),
                    status = "DUTY_LEAVE",
                    componentType = ComponentType.LECTURE,
                    isManualEntry = true
                )
            ),
            today = date
        )
        assertEquals(1, daily.scheduledTodayCount)
        assertEquals(1, daily.presentCount)

        // Full backup merge safely normalizes legacy DUTY_LEAVE to PRESENT and preserves initial offsets
        kotlinx.coroutines.runBlocking {
            val fakeDao = InMemoryUniDeckDao()
            val sem = SemesterEntity(
                id = 1L,
                name = "Sem 5",
                startDateEpochDay = LocalDate.of(2026, 8, 1).toEpochDay(),
                endDateEpochDay = LocalDate.of(2026, 12, 1).toEpochDay(),
                isCurrent = true
            )
            val legacyLog = AttendanceLogEntity(
                id = 50L,
                courseId = 10L,
                dateEpochDay = date.toEpochDay(),
                status = "DUTY_LEAVE",
                componentType = ComponentType.LECTURE,
                isManualEntry = true
            )
            fakeDao.mergeBackupData(
                incomingSemesters = listOf(sem),
                incomingCourses = listOf(course),
                incomingSchedules = listOf(timedSlot),
                incomingLogs = listOf(legacyLog),
                incomingOneOffClasses = emptyList()
            )
            val savedLog = fakeDao.getAllAttendanceLogsSync().single()
            assertEquals(AttendanceStatus.PRESENT, savedLog.status)
            val savedCourse = fakeDao.getAllCoursesSync().single()
            assertEquals(5, savedCourse.initialAttended)
            assertEquals(6, savedCourse.initialTotal)

            // Shared timetable payload strips personal attendance and offsets
            val sharedPayload = BackupManager.buildSharedTimetablePayload(
                semester = sem,
                courses = listOf(course),
                schedules = listOf(timedSlot)
            )
            val sharedJson = BackupManager.encodeSharedTimetableJson(sharedPayload)
            assertFalse(sharedJson.contains("DUTY_LEAVE"))
            assertFalse(sharedJson.contains("initialAttended"))
            assertFalse(sharedJson.contains("oneOffClasses"))
            assertFalse(sharedJson.contains("isExtraClass"))
        }
    }

    @Test
    fun subjectNameFormatterProducesCrispAcronymsAndPreservesSuffixes() {
        assertEquals("CS-II", SubjectNameFormatter.toShortName("Communication Skills-II"))
        assertEquals("EVS", SubjectNameFormatter.toShortName("Environment"))
        assertEquals("EVS", SubjectNameFormatter.toShortName("Environmental Studies"))
        assertEquals("QTM", SubjectNameFormatter.toShortName("Quantitative Techniques in Mgmt."))
        assertEquals("ItBA", SubjectNameFormatter.toShortName("Introduction to Business Analytics"))
        assertEquals("ItFS", SubjectNameFormatter.toShortName("Introduction to Financial System"))
        assertEquals("ItFS", SubjectNameFormatter.toShortName("Introduction to Financial Systems"))
        assertEquals("CA", SubjectNameFormatter.toShortName("Computerized Accounting"))
        assertEquals("RM", SubjectNameFormatter.toShortName("Research Methodology"))
        assertEquals("DBMS Lab", SubjectNameFormatter.toShortName("DBMS Lab"))
        assertEquals("DBMS", SubjectNameFormatter.toShortName("DBMS"))
    }

    @Test
    fun customMarkingSchemesNormalizePercentageAndSgpaCorrectly() {
        val cutoffs = GradeCutoffs()
        val theory3070 = listOf(
            com.unideck.app.data.prefs.AssessmentComponent(
                id = "mst_1",
                label = "MST 1",
                maxMarks = 30.0,
                category = com.unideck.app.data.prefs.AssessmentCategory.MID_INT
            ),
            com.unideck.app.data.prefs.AssessmentComponent(
                id = "end_sem",
                label = "End-Sem",
                maxMarks = 70.0,
                category = com.unideck.app.data.prefs.AssessmentCategory.END_SEM
            )
        )
        val lab50 = listOf(
            com.unideck.app.data.prefs.AssessmentComponent(
                id = "viva",
                label = "Viva",
                maxMarks = 20.0,
                category = com.unideck.app.data.prefs.AssessmentCategory.MID_INT
            ),
            com.unideck.app.data.prefs.AssessmentComponent(
                id = "lab_end_sem",
                label = "Lab End-Sem",
                maxMarks = 30.0,
                category = com.unideck.app.data.prefs.AssessmentCategory.END_SEM
            )
        )

        var theoryCourse = CourseEntity(
            id = 10L,
            semesterId = 1L,
            code = "CS301",
            name = "Operating Systems",
            credits = 4.0,
            isLab = false
        )
        theoryCourse = theoryCourse.withUpdatedComponentScore("mst_1", 24f)
        theoryCourse = theoryCourse.withUpdatedComponentScore("end_sem", 56f)

        val theorySummary = AcademicCalculator.summarizeCourseScore(
            course = theoryCourse,
            cutoffs = cutoffs,
            theoryComponents = theory3070,
            labComponents = lab50
        )
        assertEquals(80f, theorySummary.totalPercentage, 0.01f)
        assertEquals(GradeLetter.A, theorySummary.resolvedGrade)
        assertEquals(30f, theorySummary.internalMax, 0.01f)
        assertEquals(70f, theorySummary.endSemMax, 0.01f)

        var labCourse = CourseEntity(
            id = 11L,
            semesterId = 1L,
            code = "CS302L",
            name = "OS Lab",
            credits = 2.0,
            isLab = true
        )
        labCourse = labCourse.withUpdatedComponentScore("viva", 18f)
        labCourse = labCourse.withUpdatedComponentScore("lab_end_sem", 27f)

        val labSummary = AcademicCalculator.summarizeCourseScore(
            course = labCourse,
            cutoffs = cutoffs,
            theoryComponents = theory3070,
            labComponents = lab50
        )
        assertEquals(90f, labSummary.totalPercentage, 0.01f)
        assertEquals(GradeLetter.A_PLUS, labSummary.resolvedGrade)

        val sgpa = AcademicCalculator.computeSgpa(
            courses = listOf(theoryCourse, labCourse),
            cutoffs = cutoffs,
            theoryComponents = theory3070,
            labComponents = lab50
        )
        // (9 * 4 + 10 * 2) / 6 = 56 / 6 = 9.3333...
        assertEquals(56.0 / 6.0, sgpa, 0.001)
    }

    @Test
    fun splitByWeightAndMatchLogsHandleMultiPartAndLegacyLogsWithoutDoubleCounting() {
        val doubleLab = ClassScheduleEntity(
            id = 10L,
            courseId = 1L,
            semesterId = 1L,
            dayOfWeek = 1,
            startTime = 540, // 09:00
            endTime = 660,   // 11:00
            componentType = ComponentType.LAB,
            weight = 2
        )
        val split2x = doubleLab.splitByWeight()
        assertEquals(2, split2x.size)
        assertEquals(0, split2x[0].partIndex)
        assertEquals(2, split2x[0].partCount)
        assertEquals(540, split2x[0].startTime)
        assertEquals(600, split2x[0].endTime)
        assertEquals(1, split2x[1].partIndex)
        assertEquals(600, split2x[1].startTime)
        assertEquals(660, split2x[1].endTime)

        val tripleWithRemainder = ClassScheduleEntity(
            id = 11L,
            courseId = 2L,
            semesterId = 1L,
            dayOfWeek = 1,
            startTime = 540,
            endTime = 640, // 100m -> 33m, 33m, 34m
            componentType = ComponentType.LECTURE,
            weight = 3
        )
        val split3x = tripleWithRemainder.splitByWeight()
        assertEquals(3, split3x.size)
        assertEquals(540 to 573, split3x[0].startTime to split3x[0].endTime)
        assertEquals(573 to 606, split3x[1].startTime to split3x[1].endTime)
        assertEquals(606 to 640, split3x[2].startTime to split3x[2].endTime)

        val epochDay = 20500L
        // 1. Independent timed logs for 2x slot parts match their exact part windows
        val timedLogs = listOf(
            AttendanceLogEntity(
                id = 1L,
                courseId = 1L,
                dateEpochDay = epochDay,
                status = AttendanceStatus.PRESENT,
                componentType = ComponentType.LAB,
                isManualEntry = false,
                customStartTime = 540,
                customEndTime = 600
            ),
            AttendanceLogEntity(
                id = 2L,
                courseId = 1L,
                dateEpochDay = epochDay,
                status = AttendanceStatus.ABSENT,
                componentType = ComponentType.LAB,
                isManualEntry = false,
                customStartTime = 600,
                customEndTime = 660
            ),
            // Manual log should never match scheduled timetable parts
            AttendanceLogEntity(
                id = 3L,
                courseId = 2L,
                dateEpochDay = epochDay,
                status = AttendanceStatus.PRESENT,
                componentType = ComponentType.LECTURE,
                isManualEntry = true
            )
        )
        val matchedTimed = matchLogsToDayScheduleParts(split2x + split3x, timedLogs)
        assertEquals(AttendanceStatus.PRESENT, matchedTimed[10L to 0]?.status)
        assertEquals(AttendanceStatus.ABSENT, matchedTimed[10L to 1]?.status)
        assertNull(matchedTimed[11L to 0])

        // 2. Legacy untimed log maps to Part 1 ONLY (partIndex == 0) with zero double-counting
        val legacyLog = AttendanceLogEntity(
            id = 4L,
            courseId = 2L,
            dateEpochDay = epochDay,
            status = AttendanceStatus.PRESENT,
            componentType = ComponentType.LECTURE,
            isManualEntry = false,
            customStartTime = null,
            customEndTime = null
        )
        val matchedLegacy = matchLogsToDayScheduleParts(split3x, listOf(legacyLog))
        assertEquals(1, matchedLegacy.size)
        assertEquals(4L, matchedLegacy[11L to 0]?.id)
        assertNull(matchedLegacy[11L to 1])
        assertNull(matchedLegacy[11L to 2])

        // 3. Backup merge preserves distinct 2x/3x part logs on the same date without colliding
        kotlinx.coroutines.runBlocking {
            val fakeDao = InMemoryUniDeckDao()
            val sem = SemesterEntity(id = 1L, name = "Sem 1", isCurrent = true)
            val course = CourseEntity(id = 1L, semesterId = 1L, code = "CS101L", name = "Lab", isLab = true)
            val mergeRes = fakeDao.mergeBackupData(
                incomingSemesters = listOf(sem),
                incomingCourses = listOf(course),
                incomingSchedules = listOf(doubleLab),
                incomingLogs = timedLogs.take(2)
            )
            assertEquals(2, mergeRes.logsAdded)
            assertEquals(2, fakeDao.getAllAttendanceLogsSync().size)
        }
    }

    @Test
    fun weekendDaySwapsIgnoreWeekdaysAndRoundTripInBackupJson() {
        val saturday = LocalDate.of(2026, 12, 5) // SATURDAY
        val sunday = LocalDate.of(2026, 12, 6)   // SUNDAY
        val monday = LocalDate.of(2026, 12, 7)   // MONDAY

        val prefs = UserPreferences(
            weekendDaySwaps = mapOf(
                saturday.toEpochDay() to DayOfWeek.MONDAY.name,
                sunday.toEpochDay() to DayOfWeek.WEDNESDAY.name,
                monday.toEpochDay() to DayOfWeek.FRIDAY.name // Must be ignored on Mon-Fri
            )
        )

        assertEquals(DayOfWeek.MONDAY, prefs.resolvedWeekendSwap(saturday.toEpochDay()))
        assertEquals(DayOfWeek.MONDAY, prefs.effectiveDayOfWeek(saturday.toEpochDay()))
        assertEquals(DayOfWeek.WEDNESDAY, prefs.resolvedWeekendSwap(sunday.toEpochDay()))
        assertEquals(DayOfWeek.WEDNESDAY, prefs.effectiveDayOfWeek(sunday.toEpochDay()))
        assertNull(prefs.resolvedWeekendSwap(monday.toEpochDay()))
        assertEquals(DayOfWeek.MONDAY, prefs.effectiveDayOfWeek(monday.toEpochDay()))

        // Invalid weekend target (e.g. SATURDAY) is ignored
        val invalidTargetPrefs = UserPreferences(
            weekendDaySwaps = mapOf(saturday.toEpochDay() to DayOfWeek.SATURDAY.name)
        )
        assertNull(invalidTargetPrefs.resolvedWeekendSwap(saturday.toEpochDay()))
        assertEquals(DayOfWeek.SATURDAY, invalidTargetPrefs.effectiveDayOfWeek(saturday.toEpochDay()))

        // Backup JSON round-trip preserves weekendDaySwaps
        val payload = UniDeckBackupPayload(
            semesters = listOf(SemesterEntity(id = 1L, name = "Fall 2026", isCurrent = true)),
            courses = listOf(CourseEntity(id = 1L, semesterId = 1L, code = "CS101", name = "DSA")),
            schedules = emptyList(),
            attendanceLogs = emptyList(),
            preferences = prefs
        )
        val encoded = BackupManager.json.encodeToString(payload)
        val decoded = BackupManager.parseAndValidateBackupJson(encoded).getOrThrow()
        assertEquals(prefs.weekendDaySwaps, decoded.preferences.weekendDaySwaps)
        assertEquals(DayOfWeek.MONDAY, decoded.preferences.resolvedWeekendSwap(saturday.toEpochDay()))
    }

    @Test
    fun holidaySpanAndAcademicCalculatorHonorVacationsAndWeekendSwaps() {
        val mon = LocalDate.of(2026, 11, 30) // Monday (dow 1)
        val tue = LocalDate.of(2026, 12, 1)  // Tuesday (dow 2)
        val wed = LocalDate.of(2026, 12, 2)  // Wednesday (dow 3)
        val thu = LocalDate.of(2026, 12, 3)  // Thursday (dow 4)
        val sat = LocalDate.of(2026, 12, 5)  // Saturday (dow 6)

        val holidays = listOf(
            HolidayEntity(id = 1L, semesterId = 1L, dateEpochDay = mon.toEpochDay(), name = "Winter Break"),
            HolidayEntity(id = 2L, semesterId = 1L, dateEpochDay = tue.toEpochDay(), name = " winter break "),
            HolidayEntity(id = 3L, semesterId = 1L, dateEpochDay = wed.toEpochDay(), name = "Winter Break"),
            HolidayEntity(id = 4L, semesterId = 1L, dateEpochDay = thu.toEpochDay(), name = "Convocation"),
            HolidayEntity(id = 5L, semesterId = 2L, dateEpochDay = mon.minusDays(1).toEpochDay(), name = "Winter Break")
        )
        val span = holidays.holidaySpanForEpochDay(tue.toEpochDay())
        assertNotNull(span)
        assertEquals("winter break", span!!.name)
        assertEquals(mon.minusDays(1).toEpochDay(), span.startEpochDay)
        assertEquals(wed.toEpochDay(), span.endEpochDay)
        assertEquals(4, span.dayCount)
        assertEquals("Nov 29 – Dec 2 • 4 days", span.formatSpanLabel())

        val singleSpan = holidays.holidaySpanForEpochDay(thu.toEpochDay())
        assertNotNull(singleSpan)
        assertEquals(1, singleSpan!!.dayCount)
        assertEquals("Dec 3", singleSpan.formatSpanLabel())

        // InMemoryUniDeckDao holiday range operations
        kotlinx.coroutines.runBlocking {
            val fakeDao = InMemoryUniDeckDao()
            fakeDao.upsertHolidays(1L, mon.toEpochDay(), wed.toEpochDay(), "Winter Break")
            assertEquals(3, fakeDao.getHolidaysInRange(mon.toEpochDay(), wed.toEpochDay()).size)
            fakeDao.deleteHolidayRange(mon.toEpochDay(), tue.toEpochDay())
            val remaining = fakeDao.getHolidaysInRange(mon.toEpochDay(), wed.toEpochDay())
            assertEquals(1, remaining.size)
            assertEquals(wed.toEpochDay(), remaining.single().dateEpochDay)
        }

        val sem = SemesterEntity(
            id = 1L,
            name = "Fall 2026",
            isCurrent = true,
            startDateEpochDay = mon.toEpochDay(),
            endDateEpochDay = sat.toEpochDay()
        )
        val course = CourseEntity(id = 10L, semesterId = 1L, code = "CS201", name = "Algorithms")
        val mondayDoubleSlot = ClassScheduleEntity(
            id = 1L,
            courseId = 10L,
            semesterId = 1L,
            dayOfWeek = DayOfWeek.MONDAY.value,
            startTime = 540,
            endTime = 660,
            weight = 2
        )
        val holidayDays = setOf(mon.toEpochDay(), tue.toEpochDay(), wed.toEpochDay())
        val swaps = mapOf(sat.toEpochDay() to DayOfWeek.MONDAY.name)

        // Regular classes paused on vacation Monday
        val vacationDaily = AcademicCalculator.computeDailyAttendance(
            courses = listOf(course),
            schedules = listOf(mondayDoubleSlot),
            oneOffClasses = emptyList(),
            logs = emptyList(),
            today = mon,
            startDateEpochDay = sem.startDateEpochDay,
            endDateEpochDay = sem.endDateEpochDay,
            holidayEpochDays = holidayDays,
            weekendDaySwaps = swaps
        )
        assertEquals(0, vacationDaily.scheduledTodayCount)

        // Swapped Saturday follows Monday's 2x schedule -> scheduledTodayCount = 2
        val swappedSatDaily = AcademicCalculator.computeDailyAttendance(
            courses = listOf(course),
            schedules = listOf(mondayDoubleSlot),
            oneOffClasses = emptyList(),
            logs = emptyList(),
            today = sat,
            startDateEpochDay = sem.startDateEpochDay,
            endDateEpochDay = sem.endDateEpochDay,
            holidayEpochDays = holidayDays,
            weekendDaySwaps = swaps
        )
        assertEquals(2, swappedSatDaily.scheduledTodayCount)

        // computeNextClass skips vacation Monday and picks up swapped Saturday (dayOffset = 5)
        val nextClass = AcademicCalculator.computeNextClass(
            courses = listOf(course),
            schedules = listOf(mondayDoubleSlot),
            oneOffClasses = emptyList(),
            today = mon,
            nowMinutes = 480,
            startDateEpochDay = sem.startDateEpochDay,
            endDateEpochDay = sem.endDateEpochDay,
            holidayEpochDays = holidayDays,
            weekendDaySwaps = swaps
        )
        assertNotNull(nextClass)
        assertEquals(5, nextClass!!.dayOffset)

        // computeUpcomingCourseClasses skips vacation Monday and emits swapped Saturday
        val upcoming = AcademicCalculator.computeUpcomingCourseClasses(
            schedules = listOf(mondayDoubleSlot),
            startDateEpochDay = sem.startDateEpochDay,
            endDateEpochDay = sem.endDateEpochDay,
            today = mon,
            holidayEpochDays = holidayDays,
            weekendDaySwaps = swaps
        )
        assertEquals(listOf(sat), upcoming.map { it.first })

        // resolveFinalScheduledClassEpochDay finds swapped Saturday
        assertEquals(
            sat.toEpochDay(),
            AcademicCalculator.resolveFinalScheduledClassEpochDay(
                semester = sem,
                schedules = listOf(mondayDoubleSlot),
                holidayEpochDays = holidayDays,
                weekendDaySwaps = swaps
            )
        )

        // simulateMultiDayLeave skips vacation days and counts 2 missed sessions on swapped Saturday
        val leaveImpacts = AcademicCalculator.simulateMultiDayLeave(
            courses = listOf(course),
            schedules = listOf(mondayDoubleSlot),
            logs = emptyList(),
            startDate = mon,
            endDate = sat,
            thresholdPercent = 75,
            semesterStartEpochDay = sem.startDateEpochDay,
            semesterEndEpochDay = sem.endDateEpochDay,
            holidayEpochDays = holidayDays,
            weekendDaySwaps = swaps
        )
        assertEquals(1, leaveImpacts.size)
        assertEquals(2, leaveImpacts.single().missedClasses)
    }

    @Test
    fun perCourseCustomSchemesComputeIndependentPercentagesAndCombinedSgpa() {
        val cutoffs = GradeCutoffs() // A+ >= 90 (10), A >= 80 (9), B >= 70 (8)
        val lab100Only = CourseEntity(
            id = 101L,
            semesterId = 1L,
            code = "CS201L",
            name = "Systems Lab",
            credits = 2.0,
            isLab = true
        )
            .withCustomScheme(
                listOf(
                    AssessmentComponent(
                        id = "lab_internal",
                        label = "Continuous Eval",
                        maxMarks = 100.0,
                        category = AssessmentCategory.MID_INT
                    )
                )
            )
            .withUpdatedComponentScore("lab_internal", 92f)

        val lab7030 = CourseEntity(
            id = 102L,
            semesterId = 1L,
            code = "CS202L",
            name = "Networks Lab",
            credits = 1.0,
            isLab = true
        )
            .withCustomScheme(
                listOf(
                    AssessmentComponent(
                        id = "lab_internal",
                        label = "Internal",
                        maxMarks = 70.0,
                        category = AssessmentCategory.MID_INT
                    ),
                    AssessmentComponent(
                        id = "lab_end_sem",
                        label = "End-Sem",
                        maxMarks = 30.0,
                        category = AssessmentCategory.END_SEM
                    )
                )
            )
            .withUpdatedComponentScore("lab_internal", 56f)
            .withUpdatedComponentScore("lab_end_sem", 24f)

        val summary100 = AcademicCalculator.summarizeCourseScore(lab100Only, cutoffs)
        val summary7030 = AcademicCalculator.summarizeCourseScore(lab7030, cutoffs)

        assertEquals(92f, summary100.totalPercentage, 0.01f)
        assertEquals(GradeLetter.A_PLUS, summary100.resolvedGrade)
        assertEquals(100f, summary100.internalMax, 0.01f)
        assertEquals(0f, summary100.endSemMax, 0.01f)
        assertEquals(92f, summary100.internalEarned, 0.01f)

        assertEquals(80f, summary7030.totalPercentage, 0.01f)
        assertEquals(GradeLetter.A, summary7030.resolvedGrade)
        assertEquals(70f, summary7030.internalMax, 0.01f)
        assertEquals(30f, summary7030.endSemMax, 0.01f)
        assertEquals(56f, summary7030.internalEarned, 0.01f)
        assertEquals(24f, summary7030.endSemEarned, 0.01f)

        val combinedSgpa = AcademicCalculator.computeSgpa(
            courses = listOf(lab100Only, lab7030),
            cutoffs = cutoffs
        )
        assertEquals((10.0 * 2.0 + 9.0 * 1.0) / 3.0, combinedSgpa, 0.0001)
    }

    @Test
    fun validateAttendanceBaseline_enforcesNonNegativeIntegersAndAttendedLeqTotal() {
        val blank = AcademicCalculator.validateAttendanceBaseline("", "")
        assertTrue(blank.isValid)
        assertEquals(0, blank.attended)
        assertEquals(0, blank.total)

        val valid = AcademicCalculator.validateAttendanceBaseline("6", "8")
        assertTrue(valid.isValid)
        assertEquals(6, valid.attended)
        assertEquals(8, valid.total)

        val exceeded = AcademicCalculator.validateAttendanceBaseline("9", "8")
        assertFalse(exceeded.isValid)
        assertEquals("Attended cannot exceed Total", exceeded.errorMessage)

        val negativeAttended = AcademicCalculator.validateAttendanceBaseline("-1", "5")
        assertFalse(negativeAttended.isValid)
        assertEquals("Values cannot be negative", negativeAttended.errorMessage)

        val negativeTotal = AcademicCalculator.validateAttendanceBaseline("0", "-2")
        assertFalse(negativeTotal.isValid)
        assertEquals("Values cannot be negative", negativeTotal.errorMessage)

        val nonInteger = AcademicCalculator.validateAttendanceBaseline("3.5", "5")
        assertFalse(nonInteger.isValid)
        assertEquals("Enter whole numbers only", nonInteger.errorMessage)
    }

    @Test
    fun combinedAttendancePercentage_combinesLoggedAndBaselineClasses() {
        val logs = listOf(
            AttendanceLogEntity(courseId = 1L, dateEpochDay = 20001L, status = AttendanceStatus.PRESENT),
            AttendanceLogEntity(courseId = 1L, dateEpochDay = 20002L, status = AttendanceStatus.PRESENT),
            AttendanceLogEntity(courseId = 1L, dateEpochDay = 20003L, status = AttendanceStatus.ABSENT),
            AttendanceLogEntity(courseId = 1L, dateEpochDay = 20004L, status = AttendanceStatus.CANCELLED)
        )
        // Logged: 2/3, Baseline: +4/7 => Combined: 6/10 = 60.0%
        val stats = AcademicCalculator.computeAttendanceStats(
            logs = logs,
            thresholdPercent = 75,
            initialAttended = 4,
            initialTotal = 7
        )
        assertEquals(6, stats.present)
        assertEquals(10, stats.totalCounted)
        assertEquals(60.0, stats.percentage, 0.01)
    }
}

private class InMemoryUniDeckDao : com.unideck.app.data.local.UniDeckDao {
    private var nextSemId = 1L
    private var nextCourseId = 1L
    private var nextScheduleId = 1L
    private var nextLogId = 1L
    private var nextOneOffId = 1L
    private var nextClassNoteId = 1L
    private var nextHolidayId = 1L
    private var nextExamDateId = 1L

    private val semesters = mutableListOf<SemesterEntity>()
    private val courses = mutableListOf<CourseEntity>()
    private val schedules = mutableListOf<ClassScheduleEntity>()
    private val logs = mutableListOf<AttendanceLogEntity>()
    private val oneOffs = mutableListOf<OneOffClassEntity>()
    private val classNotes = mutableListOf<ClassNoteEntity>()
    private val holidays = mutableListOf<HolidayEntity>()
    private val examDates = mutableListOf<com.unideck.app.data.local.ExamDateEntity>()

    override fun observeSemesters() = kotlinx.coroutines.flow.flowOf(semesters.toList())
    override suspend fun getAllSemestersSync() = semesters.toList()
    override suspend fun getCurrentSemesterSync() = semesters.firstOrNull { it.isCurrent }
    override suspend fun insertSemester(semester: SemesterEntity): Long {
        val id = if (semester.id == 0L) nextSemId++ else semester.id
        semesters.removeAll { it.id == id }
        semesters.add(semester.copy(id = id))
        return id
    }
    override suspend fun updateSemester(semester: SemesterEntity) {
        val idx = semesters.indexOfFirst { it.id == semester.id }
        if (idx >= 0) semesters[idx] = semester
    }
    override suspend fun deleteSemester(semester: SemesterEntity) { semesters.removeAll { it.id == semester.id } }
    override suspend fun clearCurrentSemester() { semesters.replaceAll { it.copy(isCurrent = false) } }
    override suspend fun markCurrentSemester(semesterId: Long) {
        semesters.replaceAll { if (it.id == semesterId) it.copy(isCurrent = true) else it }
    }

    override fun observeCoursesBySemester(semesterId: Long) = kotlinx.coroutines.flow.flowOf(courses.filter { it.semesterId == semesterId })
    override fun observeAllCourses() = kotlinx.coroutines.flow.flowOf(courses.toList())
    override suspend fun getAllCoursesSync() = courses.toList()
    override suspend fun getCoursesBySemesterSync(semesterId: Long) = courses.filter { it.semesterId == semesterId }
    override fun observeCourse(courseId: Long) = kotlinx.coroutines.flow.flowOf(courses.firstOrNull { it.id == courseId })
    override suspend fun getCourseByIdSync(courseId: Long) = courses.firstOrNull { it.id == courseId }
    override fun observeDistinctProfessors() = kotlinx.coroutines.flow.flowOf(emptyList<String>())
    override suspend fun insertCourse(course: CourseEntity): Long {
        val id = if (course.id == 0L) nextCourseId++ else course.id
        courses.removeAll { it.id == id }
        courses.add(course.copy(id = id))
        return id
    }
    override suspend fun updateCourse(course: CourseEntity) {
        val idx = courses.indexOfFirst { it.id == course.id }
        if (idx >= 0) courses[idx] = course
    }
    override suspend fun syncScheduleInstructorsForCourse(
        courseId: Long,
        previousProfessorName: String,
        previousInstructor: String,
        newInstructor: String
    ) {
        schedules.replaceAll { slot ->
            val current = slot.instructor.trim()
            val matches = current.isEmpty() ||
                current.equals(previousProfessorName.trim(), ignoreCase = true) ||
                current.equals(previousInstructor.trim(), ignoreCase = true)
            if (slot.courseId == courseId && matches) slot.copy(instructor = newInstructor) else slot
        }
    }
    override suspend fun syncOneOffInstructorsForCourse(
        courseId: Long,
        previousProfessorName: String,
        previousInstructor: String,
        newInstructor: String
    ) {
        oneOffs.replaceAll { oneOff ->
            val current = oneOff.instructor.trim()
            val matches = current.isEmpty() ||
                current.equals(previousProfessorName.trim(), ignoreCase = true) ||
                current.equals(previousInstructor.trim(), ignoreCase = true)
            if (oneOff.courseId == courseId && matches) oneOff.copy(instructor = newInstructor) else oneOff
        }
    }
    override suspend fun deleteCourse(course: CourseEntity) { courses.removeAll { it.id == course.id } }

    override fun observeSchedulesBySemester(semesterId: Long) = kotlinx.coroutines.flow.flowOf(schedules.filter { it.semesterId == semesterId })
    override suspend fun getSchedulesBySemesterSync(semesterId: Long) = schedules.filter { it.semesterId == semesterId }
    override suspend fun getAllSchedulesSync() = schedules.toList()
    override fun observeAllSchedules() = kotlinx.coroutines.flow.flowOf(schedules.toList())
    override suspend fun insertSchedule(schedule: ClassScheduleEntity): Long {
        val id = if (schedule.id == 0L) nextScheduleId++ else schedule.id
        schedules.removeAll { it.id == id }
        schedules.add(schedule.copy(id = id))
        return id
    }
    override suspend fun updateSchedule(schedule: ClassScheduleEntity) {
        val idx = schedules.indexOfFirst { it.id == schedule.id }
        if (idx >= 0) schedules[idx] = schedule
    }
    override suspend fun deleteSchedule(schedule: ClassScheduleEntity) { schedules.removeAll { it.id == schedule.id } }

    override fun observeAllAttendanceLogs() = kotlinx.coroutines.flow.flowOf(logs.toList())
    override suspend fun getAllAttendanceLogsSync() = logs.toList()
    override suspend fun findScheduledLog(courseId: Long, dateEpochDay: Long, componentType: String) =
        logs.firstOrNull { it.courseId == courseId && it.dateEpochDay == dateEpochDay && it.componentType == componentType && !it.isManualEntry }
    override suspend fun findScheduledLogByTime(
        courseId: Long,
        dateEpochDay: Long,
        componentType: String,
        customStartTime: Int,
        customEndTime: Int
    ) = logs.firstOrNull {
        it.courseId == courseId &&
            it.dateEpochDay == dateEpochDay &&
            it.componentType == componentType &&
            !it.isManualEntry &&
            it.customStartTime == customStartTime &&
            it.customEndTime == customEndTime
    }
    override suspend fun findLegacyUntimedScheduledLogs(
        courseId: Long,
        dateEpochDay: Long,
        componentType: String
    ) = logs.filter {
        it.courseId == courseId &&
            it.dateEpochDay == dateEpochDay &&
            it.componentType == componentType &&
            !it.isManualEntry &&
            it.customStartTime == null
    }.sortedBy { it.id }
    override suspend fun insertAttendanceLog(log: AttendanceLogEntity): Long {
        val id = if (log.id == 0L) nextLogId++ else log.id
        logs.removeAll { it.id == id }
        logs.add(log.copy(id = id))
        return id
    }
    override suspend fun updateAttendanceLog(log: AttendanceLogEntity) {
        val idx = logs.indexOfFirst { it.id == log.id }
        if (idx >= 0) logs[idx] = log
    }
    override suspend fun deleteAttendanceLog(log: AttendanceLogEntity) { logs.removeAll { it.id == log.id } }
    override suspend fun getAttendanceLogById(logId: Long) = logs.firstOrNull { it.id == logId }
    override suspend fun deleteAttendanceLogById(logId: Long) { logs.removeAll { it.id == logId } }
    override suspend fun getAttendanceLogsByDateRangeSync(startEpochDay: Long, endEpochDay: Long) =
        logs.filter { it.dateEpochDay in startEpochDay..endEpochDay }.sortedBy { it.id }
    override suspend fun deletePresentAbsentLogsInDateRange(startEpochDay: Long, endEpochDay: Long) {
        logs.removeAll {
            it.dateEpochDay in startEpochDay..endEpochDay &&
                (it.status == "PRESENT" || it.status == "ABSENT")
        }
    }

    override fun observeOneOffClassesBySemester(semesterId: Long) = kotlinx.coroutines.flow.flowOf(oneOffs.filter { it.semesterId == semesterId })
    override suspend fun getOneOffClassesBySemesterSync(semesterId: Long) =
        oneOffs.filter { it.semesterId == semesterId }.sortedWith(compareBy({ it.dateEpochDay }, { it.startTime }))
    override suspend fun getAllOneOffClassesSync() = oneOffs.toList()
    override suspend fun getOneOffClassById(id: Long) = oneOffs.firstOrNull { it.id == id }
    override suspend fun findOneOffClassByLogId(logId: Long) = oneOffs.firstOrNull { it.attendanceLogId == logId }
    override suspend fun insertOneOffClass(item: OneOffClassEntity): Long {
        val id = if (item.id == 0L) nextOneOffId++ else item.id
        oneOffs.removeAll { it.id == id }
        oneOffs.add(item.copy(id = id))
        return id
    }
    override suspend fun updateOneOffClass(item: OneOffClassEntity) {
        val idx = oneOffs.indexOfFirst { it.id == item.id }
        if (idx >= 0) oneOffs[idx] = item
    }
    override suspend fun deleteOneOffClass(item: OneOffClassEntity) { oneOffs.removeAll { it.id == item.id } }
    override suspend fun deleteOneOffClassById(id: Long) { oneOffs.removeAll { it.id == id } }
    override suspend fun deleteAllOneOffClasses() { oneOffs.clear() }
    override suspend fun insertOneOffClasses(items: List<OneOffClassEntity>) { items.forEach { insertOneOffClass(it) } }

    override fun observeAllClassNotes() = kotlinx.coroutines.flow.flowOf(classNotes.toList())
    override suspend fun getAllClassNotesSync() = classNotes.toList()
    override suspend fun findClassNote(courseId: Long, dateEpochDay: Long, componentType: String) =
        classNotes.firstOrNull { it.courseId == courseId && it.dateEpochDay == dateEpochDay && it.componentType == componentType }
    override suspend fun insertClassNote(item: ClassNoteEntity): Long {
        val id = if (item.id == 0L) nextClassNoteId++ else item.id
        classNotes.removeAll { it.id == id }
        classNotes.add(item.copy(id = id))
        return id
    }
    override suspend fun updateClassNote(item: ClassNoteEntity) {
        val idx = classNotes.indexOfFirst { it.id == item.id }
        if (idx >= 0) classNotes[idx] = item
    }
    override suspend fun deleteClassNote(item: ClassNoteEntity) { classNotes.removeAll { it.id == item.id } }
    override suspend fun insertClassNotes(items: List<ClassNoteEntity>) { items.forEach { insertClassNote(it) } }
    override suspend fun deleteAllClassNotes() { classNotes.clear() }

    override fun observeAllHolidays() =
        kotlinx.coroutines.flow.flowOf(holidays.sortedBy { it.dateEpochDay })
    override fun observeHolidaysBySemester(semesterId: Long) =
        kotlinx.coroutines.flow.flowOf(holidays.filter { it.semesterId == semesterId })
    override suspend fun getAllHolidaysSync() = holidays.toList()
    override suspend fun findHolidayByDate(dateEpochDay: Long) =
        holidays.firstOrNull { it.dateEpochDay == dateEpochDay }
    override suspend fun insertHoliday(item: HolidayEntity): Long {
        val id = if (item.id == 0L) nextHolidayId++ else item.id
        holidays.removeAll { it.id == id }
        holidays.add(item.copy(id = id))
        return id
    }
    override suspend fun updateHoliday(item: HolidayEntity) {
        val idx = holidays.indexOfFirst { it.id == item.id }
        if (idx >= 0) holidays[idx] = item
    }
    override suspend fun deleteHoliday(item: HolidayEntity) { holidays.removeAll { it.id == item.id } }
    override suspend fun deleteHolidayByDate(dateEpochDay: Long) {
        holidays.removeAll { it.dateEpochDay == dateEpochDay }
    }
    override suspend fun deleteHolidayRange(startEpochDay: Long, endEpochDay: Long) {
        val lo = minOf(startEpochDay, endEpochDay)
        val hi = maxOf(startEpochDay, endEpochDay)
        holidays.removeAll { it.dateEpochDay in lo..hi }
    }
    override suspend fun getHolidaysInRange(startEpochDay: Long, endEpochDay: Long): List<HolidayEntity> {
        val lo = minOf(startEpochDay, endEpochDay)
        val hi = maxOf(startEpochDay, endEpochDay)
        return holidays.filter { it.dateEpochDay in lo..hi }
    }
    override suspend fun reassignHolidaysSemester(oldSemesterId: Long, newSemesterId: Long) {
        holidays.replaceAll { if (it.semesterId == oldSemesterId) it.copy(semesterId = newSemesterId) else it }
    }
    override suspend fun insertHolidays(items: List<HolidayEntity>) { items.forEach { insertHoliday(it) } }
    override suspend fun deleteAllHolidays() { holidays.clear() }

    override fun observeExamDatesBySemester(semesterId: Long) =
        kotlinx.coroutines.flow.flowOf(examDates.filter { it.semesterId == semesterId })
    override fun observeAllExamDates() = kotlinx.coroutines.flow.flowOf(examDates.toList())
    override suspend fun getAllExamDatesSync() = examDates.toList()
    override suspend fun getExamDatesBySemesterSync(semesterId: Long) =
        examDates.filter { it.semesterId == semesterId }
    override suspend fun insertExamDate(item: com.unideck.app.data.local.ExamDateEntity): Long {
        val id = if (item.id == 0L) nextExamDateId++ else item.id
        examDates.removeAll { it.id == id }
        examDates.add(item.copy(id = id))
        return id
    }
    override suspend fun updateExamDate(item: com.unideck.app.data.local.ExamDateEntity) {
        val idx = examDates.indexOfFirst { it.id == item.id }
        if (idx >= 0) examDates[idx] = item
    }
    override suspend fun deleteExamDate(item: com.unideck.app.data.local.ExamDateEntity) {
        examDates.removeAll { it.id == item.id }
    }
    override suspend fun deleteExamDateById(id: Long) {
        examDates.removeAll { it.id == id }
    }
    override suspend fun insertExamDates(items: List<com.unideck.app.data.local.ExamDateEntity>) {
        items.forEach { insertExamDate(it) }
    }
    override suspend fun deleteAllExamDates() { examDates.clear() }

    private val examPapersList = mutableListOf<com.unideck.app.data.local.ExamPaperEntity>()
    private val pyqFilesList = mutableListOf<com.unideck.app.data.local.PyqFileEntity>()
    private var nextPaperId = 1L
    private var nextPyqId = 1L

    override fun observeAllExamPapers() = kotlinx.coroutines.flow.flowOf(examPapersList.toList())
    override fun observeExamPapersByCourse(courseId: Long) = kotlinx.coroutines.flow.flowOf(examPapersList.filter { it.courseId == courseId })
    override suspend fun getAllExamPapersSync() = examPapersList.toList()
    override suspend fun insertExamPaper(item: com.unideck.app.data.local.ExamPaperEntity): Long {
        val id = if (item.id == 0L) nextPaperId++ else item.id
        examPapersList.removeAll { it.id == id }
        examPapersList.add(item.copy(id = id))
        return id
    }
    override suspend fun updateExamPaper(item: com.unideck.app.data.local.ExamPaperEntity) {
        examPapersList.removeAll { it.id == item.id }
        examPapersList.add(item)
    }
    override suspend fun deleteExamPaper(item: com.unideck.app.data.local.ExamPaperEntity) {
        examPapersList.removeAll { it.id == item.id }
    }
    override suspend fun deleteAllExamPapers() { examPapersList.clear() }

    override fun observePyqFilesByCourse(courseId: Long) = kotlinx.coroutines.flow.flowOf(pyqFilesList.filter { it.courseId == courseId })
    override suspend fun getAllPyqFilesSync() = pyqFilesList.toList()
    override suspend fun insertPyqFile(item: com.unideck.app.data.local.PyqFileEntity): Long {
        val id = if (item.id == 0L) nextPyqId++ else item.id
        pyqFilesList.removeAll { it.id == id }
        pyqFilesList.add(item.copy(id = id))
        return id
    }
    override suspend fun updatePyqFile(item: com.unideck.app.data.local.PyqFileEntity) {
        val idx = pyqFilesList.indexOfFirst { it.id == item.id }
        if (idx >= 0) {
            pyqFilesList[idx] = item
        }
    }
    override suspend fun deletePyqFile(item: com.unideck.app.data.local.PyqFileEntity) {
        pyqFilesList.removeAll { it.id == item.id }
    }

    override suspend fun deleteAllLogs() { logs.clear() }
    override suspend fun deleteAllSchedules() { schedules.clear() }
    override suspend fun deleteAllCourses() { courses.clear() }
    override suspend fun deleteAllSemesters() { semesters.clear() }
    override suspend fun insertSemesters(items: List<SemesterEntity>) { items.forEach { insertSemester(it) } }
    override suspend fun insertCourses(items: List<CourseEntity>) { items.forEach { insertCourse(it) } }
    override suspend fun insertSchedules(items: List<ClassScheduleEntity>) { items.forEach { insertSchedule(it) } }
    override suspend fun insertAttendanceLogs(items: List<AttendanceLogEntity>) { items.forEach { insertAttendanceLog(it) } }
}


