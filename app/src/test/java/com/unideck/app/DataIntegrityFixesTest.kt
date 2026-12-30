package com.unideck.app

import com.unideck.app.backup.BackupManager
import com.unideck.app.backup.PendingBackupImport
import com.unideck.app.backup.UniDeckBackupPayload
import com.unideck.app.data.local.AttendanceLogEntity
import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.ClassScheduleEntity
import com.unideck.app.data.local.ComponentType
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.data.local.resolveAttendanceTarget
import com.unideck.app.data.local.withUpdatedComponentScore
import com.unideck.app.data.prefs.CourseGradingConfig
import com.unideck.app.data.prefs.GradeCutoffs
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.domain.SkipTomorrowEvaluator
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.time.LocalDate

class DataIntegrityFixesTest {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Test
    fun `settings backup round-trip preserves courseGradingConfigs and targetCgpa and defaults missing keys`() {
        val prefs = UserPreferences(
            courseGradingConfigs = mapOf(
                10L to CourseGradingConfig(midSemMax = 30, quiz1Max = 10, quiz2Max = 10, assignmentMax = 10, endSemMax = 40),
                20L to CourseGradingConfig(isAuditOrPassFail = true)
            ),
            targetCgpa = 8.75f
        )
        val payload = UniDeckBackupPayload(
            semesters = listOf(SemesterEntity(id = 1L, name = "Sem 1", isCurrent = true)),
            courses = emptyList(),
            schedules = emptyList(),
            attendanceLogs = emptyList(),
            preferences = prefs
        )
        val encoded = json.encodeToString(payload)
        val parsed = BackupManager.parseAndValidateImportJson(encoded).getOrThrow()
        assertTrue(parsed is PendingBackupImport.FullBackup)
        val restored = (parsed as PendingBackupImport.FullBackup).payload.preferences
        assertEquals(8.75f, restored.targetCgpa!!, 0.0001f)
        assertEquals(30, restored.courseGradingConfigs[10L]!!.midSemMax)
        assertTrue(restored.courseGradingConfigs[20L]!!.isAuditOrPassFail)

        // Older backup omitting targetCgpa & courseGradingConfigs decodes safely with defaults
        val root = json.parseToJsonElement(encoded).jsonObject.toMutableMap()
        val oldPrefs = root["preferences"]!!.jsonObject.toMutableMap().apply {
            remove("targetCgpa")
            remove("courseGradingConfigs")
        }
        root["preferences"] = JsonObject(oldPrefs)
        val oldParsed = BackupManager.parseAndValidateImportJson(
            json.encodeToString(JsonObject.serializer(), JsonObject(root))
        ).getOrThrow() as PendingBackupImport.FullBackup
        assertNull(oldParsed.payload.preferences.targetCgpa)
        assertTrue(oldParsed.payload.preferences.courseGradingConfigs.isEmpty())
    }

    @Test
    fun `course merge keeps theory and lab separate and preserves scores baseline and local edits`() {
        val localTheory = CourseEntity(
            id = 1L,
            semesterId = 1L,
            code = "CS301",
            name = "Algorithms",
            professorName = "Dr. Local",
            instructor = "Dr. Local",
            credits = 4.0,
            isLab = false,
            midSem = 22f,
            targetGrade = "A+",
            initialAttended = 8,
            initialTotal = 10,
            customScoresJson = "{\"mid_sem\":22.0}"
        )
        val incomingLab = CourseEntity(
            id = 99L,
            semesterId = 5L,
            code = "CS301",
            name = "Algorithms Lab",
            professorName = "TA Lab",
            instructor = "TA Lab",
            credits = 1.5,
            isLab = true
        )
        // Theory and Lab with identical course code must NEVER fold together
        assertNull(BackupManager.findMatchingCourseForMerge(listOf(localTheory), incomingLab))
        assertFalse(BackupManager.courseMergeKey(localTheory) == BackupManager.courseMergeKey(incomingLab))

        // Older backup with stale name/professor and missing scores must not clobber local edits,
        // while filling missing fields (quiz1, endSem, syllabusJson) and non-duplicate customScoresJson keys.
        val incomingOlderTheory = CourseEntity(
            id = 50L,
            semesterId = 5L,
            code = "CS301",
            name = "Old Algorithms Title",
            professorName = "Dr. Stale",
            instructor = "Dr. Stale",
            credits = 3.0,
            isLab = false,
            midSem = 10f,
            quiz1 = 8f,
            endSem = 41f,
            targetGrade = "B",
            initialAttended = 1,
            initialTotal = 2,
            customScoresJson = "{\"mid_sem\":10.0,\"quiz_1\":8.0,\"end_sem\":41.0}",
            syllabusJson = "[{\"id\":\"m1\",\"title\":\"Graphs\"}]"
        )
        assertNotNull(BackupManager.findMatchingCourseForMerge(listOf(localTheory), incomingOlderTheory))
        assertFalse(BackupManager.shouldPreferIncomingMetadata(backupExportedAtMs = 100L, localLastAutoBackupMs = 500L))

        val merged = BackupManager.mergeCourseEntity(
            local = localTheory,
            incoming = incomingOlderTheory,
            preferIncomingMetadata = false
        )
        assertEquals("Algorithms", merged.name)
        assertEquals("Dr. Local", merged.professorName)
        assertEquals("Dr. Local", merged.instructor)
        assertEquals(4.0, merged.credits, 0.0001)
        assertEquals(22f, merged.midSem, 0.0001f)
        assertEquals(8f, merged.quiz1, 0.0001f)
        assertEquals(41f, merged.endSem, 0.0001f)
        assertEquals("A+", merged.targetGrade)
        assertEquals(8, merged.initialAttended)
        assertEquals(10, merged.initialTotal)
        assertEquals("[{\"id\":\"m1\",\"title\":\"Graphs\"}]", merged.syllabusJson)
    }

    @Test
    fun `timetable collision preserves existing file and atomic commit verifies non-empty replacement`() {
        val tempDir = Files.createTempDirectory("unideck_tt_test").toFile()
        try {
            val existing = File(tempDir, "sem_1.pdf").apply { writeText("ORIGINAL_PDF") }
            val (nonClobberDest, conflict) = BackupManager.resolveNonClobberingTimetableDest(
                timetablesDir = tempDir,
                targetFileName = "sem_1.pdf",
                allowOverwrite = false
            )
            assertNotNull(conflict)
            assertFalse(nonClobberDest.name == existing.name)
            assertEquals("ORIGINAL_PDF", existing.readText())
            assertFalse(conflict!!.contains("\u2014"))
            assertFalse(conflict.contains("\u2013"))

            // Atomic commit refuses empty staged files without touching existing content
            val emptyStaged = File(tempDir, "empty.tmp").apply { createNewFile() }
            assertFalse(BackupManager.commitStagedFileAtomically(emptyStaged, existing))
            assertEquals("ORIGINAL_PDF", existing.readText())

            // Valid non-empty staged file commits atomically
            val validStaged = File(tempDir, "valid.tmp").apply { writeText("VERIFIED_NEW_PDF") }
            assertTrue(BackupManager.commitStagedFileAtomically(validStaged, existing))
            assertEquals("VERIFIED_NEW_PDF", existing.readText())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `sgpa and cgpa exclude unmarked courses while keeping real graded F and explicit zero scores`() {
        val sem1 = SemesterEntity(id = 1L, name = "Sem 1", isCurrent = true)
        val markedAPlus = CourseEntity(
            id = 1L, semesterId = 1L, code = "CS101", name = "DSA",
            credits = 4.0, midSem = 24f, quiz1 = 9f, quiz2 = 9f, assignment = 5f, endSem = 46f
        ) // 93 -> A+ (10 pts)
        val unmarked = CourseEntity(
            id = 2L, semesterId = 1L, code = "CS102", name = "OS",
            credits = 4.0
        ) // brand-new unmarked -> MUST BE EXCLUDED
        val explicitZeroF = CourseEntity(
            id = 3L, semesterId = 1L, code = "CS103", name = "CN",
            credits = 4.0
        ).withUpdatedComponentScore("end_sem", 0f) // explicit 0 recorded -> REAL F (0 pts)

        val cutoffs = GradeCutoffs()
        // Only markedAPlus (10 pts, 4 cr) counts when unmarked is present
        assertEquals(
            10.0,
            AcademicCalculator.computeSgpa(listOf(markedAPlus, unmarked), cutoffs),
            0.001
        )
        // With explicit zero F (0 pts, 4 cr) added, average is (10*4 + 0*4) / 8 = 5.0
        assertEquals(
            5.0,
            AcademicCalculator.computeSgpa(listOf(markedAPlus, unmarked, explicitZeroF), cutoffs),
            0.001
        )
        val traj = AcademicCalculator.computeSemesterTrajectory(
            semesters = listOf(sem1),
            allCourses = listOf(markedAPlus, unmarked, explicitZeroF),
            cutoffs = cutoffs,
            activeSemesterId = 1L
        ).single()
        assertEquals(8.0, traj.credits, 0.001)
        assertEquals(5.0, traj.sgpa, 0.001)
        assertEquals(5.0, traj.cumulativeCgpa, 0.001)

        val (earnedPts, completedCredits) = AcademicCalculator.computeEarnedPointsAndCredits(
            semesters = listOf(sem1),
            allCourses = listOf(markedAPlus, unmarked, explicitZeroF),
            cutoffs = cutoffs
        )
        assertEquals(40.0, earnedPts, 0.001)
        assertEquals(8.0, completedCredits, 0.001)
    }

    @Test
    fun `per-course attendance target is honored identically across helper skip tomorrow and leave simulator`() {
        val today = LocalDate.of(2026, 12, 7) // Monday
        val tomorrow = today.plusDays(1) // Tuesday
        val sem = SemesterEntity(
            id = 1L,
            name = "Sem 1",
            isCurrent = true,
            startDateEpochDay = today.minusDays(30).toEpochDay(),
            endDateEpochDay = today.plusDays(60).toEpochDay()
        )
        // Strict course (target 90%) vs global fallback course (null -> global 75%)
        val strictCourse = CourseEntity(
            id = 1L, semesterId = 1L, code = "CS101", name = "Math",
            initialAttended = 8, initialTotal = 10, // 80%: safe for 75%, DANGER for 90%
            attendanceTargetPercent = 90
        )
        val globalCourse = CourseEntity(
            id = 2L, semesterId = 1L, code = "CS102", name = "Hist",
            initialAttended = 9, initialTotal = 10, // 90%: after missing 1 -> 81.8%, safe for 75%
            attendanceTargetPercent = null
        )
        assertEquals(90, resolveAttendanceTarget(strictCourse, globalTargetPercent = 75))
        assertEquals(75, resolveAttendanceTarget(globalCourse, globalTargetPercent = 75))

        val schedules = listOf(
            ClassScheduleEntity(
                id = 10L, courseId = 1L, semesterId = 1L,
                dayOfWeek = tomorrow.dayOfWeek.value, startTime = 540, endTime = 600,
                componentType = ComponentType.LECTURE
            ),
            ClassScheduleEntity(
                id = 11L, courseId = 2L, semesterId = 1L,
                dayOfWeek = tomorrow.dayOfWeek.value, startTime = 600, endTime = 660,
                componentType = ComponentType.LECTURE
            )
        )
        val prefs = UserPreferences(minAttendanceThreshold = 75)

        val skipEval = SkipTomorrowEvaluator.evaluate(
            activeSemester = sem,
            courses = listOf(strictCourse, globalCourse),
            schedules = schedules,
            oneOffClasses = emptyList(),
            allLogs = emptyList(),
            holidays = emptyList(),
            preferences = prefs,
            selectedDate = today,
            referenceToday = today
        )
        val strictRisk = skipEval.courseRisks.single { it.course.id == 1L }
        val globalRisk = skipEval.courseRisks.single { it.course.id == 2L }
        assertEquals(90, strictRisk.targetPercent)
        assertTrue(strictRisk.dropsBelowTarget)
        assertEquals(75, globalRisk.targetPercent)
        assertFalse(globalRisk.dropsBelowTarget)

        val leaveImpacts = AcademicCalculator.simulateMultiDayLeave(
            courses = listOf(strictCourse, globalCourse),
            schedules = schedules,
            logs = emptyList<AttendanceLogEntity>().filter { AttendanceStatus.isAttended(it.status) },
            startDate = tomorrow,
            endDate = tomorrow,
            thresholdPercent = 75,
            semesterStartEpochDay = sem.startDateEpochDay,
            semesterEndEpochDay = sem.endDateEpochDay
        )
        val strictLeave = leaveImpacts.single { it.course.id == 1L }
        val globalLeave = leaveImpacts.single { it.course.id == 2L }
        assertTrue(strictLeave.dropsBelowTarget)
        assertFalse(globalLeave.dropsBelowTarget)
    }
}
