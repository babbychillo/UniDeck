package com.unideck.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.unideck.app.backup.BackupAttachmentRef
import com.unideck.app.backup.BackupManager
import com.unideck.app.backup.BackupPyqFileRef
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.data.local.UniDeckDatabase
import com.unideck.app.data.prefs.UserPreferencesRepository
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
class BackupAttachmentRecoveryTest {

    private lateinit var context: Context
    private lateinit var db: UniDeckDatabase
    private lateinit var backupManager: BackupManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, UniDeckDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        backupManager = BackupManager(
            context = context,
            db = db,
            dao = db.uniDeckDao(),
            preferences = UserPreferencesRepository(context)
        )
        File(context.filesDir, BackupManager.TIMETABLES_DIR).deleteRecursively()
        File(context.filesDir, BackupManager.PYQ_VAULT_DIR).deleteRecursively()
    }

    @After
    fun tearDown() {
        db.close()
        File(context.filesDir, BackupManager.TIMETABLES_DIR).deleteRecursively()
        File(context.filesDir, BackupManager.PYQ_VAULT_DIR).deleteRecursively()
    }

    private fun buildZipBytes(entries: List<Pair<String, ByteArray>>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zos ->
            for ((name, bytes) in entries) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(bytes)
                zos.closeEntry()
            }
        }
        return out.toByteArray()
    }

    @Test
    fun reportsMissingAttachmentsInsteadOfSilentSuccess() = runTest {
        val dao = db.uniDeckDao()
        val semId = dao.insertSemester(SemesterEntity(name = "Sem 1", isCurrent = true))
        val courseId = dao.insertCourse(CourseEntity(semesterId = semId, code = "CS101", name = "Intro"))

        val zipBytes = buildZipBytes(
            listOf(
                "attachments/timetables/sem_1.pdf" to "%PDF-1.4 timetable".toByteArray()
            )
        )
        val ttRef = BackupAttachmentRef(
            archivePath = "attachments/timetables/sem_1.pdf",
            semesterId = 10L,
            fileName = "sem_1.pdf"
        )
        val missingPyq = BackupPyqFileRef(
            courseId = 20L,
            semesterId = 10L,
            label = "Midsem 2025",
            yearTag = "2025",
            fileName = "midsem_2025.pdf",
            fileType = "PDF",
            archivePath = "attachments/pyqs/midsem_2025.pdf"
        )

        val report = backupManager.extractAttachmentsFromStream(
            rawStream = ByteArrayInputStream(zipBytes),
            timetableRefs = listOf(ttRef),
            pyqRefs = listOf(missingPyq),
            semesterIdMap = mapOf(10L to semId),
            courseIdMap = mapOf(20L to courseId),
            replaceAll = true
        )

        assertEquals(1, report.restoredCount)
        assertEquals(listOf("midsem_2025.pdf"), report.missingOrFailed)
        val restoredTimetable = File(File(context.filesDir, BackupManager.TIMETABLES_DIR), "sem_$semId.pdf")
        assertTrue(restoredTimetable.exists() && restoredTimetable.length() > 0L)
        assertEquals(0, dao.getAllPyqFilesSync().size)
    }

    @Test
    fun reportsCorruptZipAndPreservesExistingLocalFile() = runTest {
        val dao = db.uniDeckDao()
        val semId = dao.insertSemester(SemesterEntity(name = "Sem 1", isCurrent = true))
        val ttDir = File(context.filesDir, BackupManager.TIMETABLES_DIR).apply { mkdirs() }
        val existingFile = File(ttDir, "sem_$semId.pdf").apply {
            writeText("ORIGINAL_TIMETABLE_CONTENT")
        }

        val ttRef = BackupAttachmentRef(
            archivePath = "attachments/timetables/sem_1.pdf",
            semesterId = 10L,
            fileName = "sem_1.pdf"
        )
        val corruptBytes = "NOT_A_VALID_ZIP_ARCHIVE".toByteArray()

        val report = backupManager.extractAttachmentsFromStream(
            rawStream = ByteArrayInputStream(corruptBytes),
            timetableRefs = listOf(ttRef),
            pyqRefs = emptyList(),
            semesterIdMap = mapOf(10L to semId),
            courseIdMap = emptyMap(),
            replaceAll = true
        )

        assertEquals(0, report.restoredCount)
        assertEquals(listOf("sem_1.pdf"), report.missingOrFailed)
        assertEquals("ORIGINAL_TIMETABLE_CONTENT", existingFile.readText())
    }

    @Test
    fun rejectsZeroByteReplacementWithoutDeletingExistingFile() = runTest {
        val dao = db.uniDeckDao()
        val semId = dao.insertSemester(SemesterEntity(name = "Sem 1", isCurrent = true))
        val ttDir = File(context.filesDir, BackupManager.TIMETABLES_DIR).apply { mkdirs() }
        val existingFile = File(ttDir, "sem_$semId.pdf").apply {
            writeText("KEEP_ME_SAFE")
        }

        val zipBytes = buildZipBytes(
            listOf(
                "attachments/timetables/sem_1.pdf" to ByteArray(0)
            )
        )
        val ttRef = BackupAttachmentRef(
            archivePath = "attachments/timetables/sem_1.pdf",
            semesterId = 10L,
            fileName = "sem_1.pdf"
        )

        val report = backupManager.extractAttachmentsFromStream(
            rawStream = ByteArrayInputStream(zipBytes),
            timetableRefs = listOf(ttRef),
            pyqRefs = emptyList(),
            semesterIdMap = mapOf(10L to semId),
            courseIdMap = emptyMap(),
            replaceAll = true
        )

        assertEquals(0, report.restoredCount)
        assertEquals(listOf("sem_1.pdf"), report.missingOrFailed)
        assertEquals("KEEP_ME_SAFE", existingFile.readText())
    }

    @Test
    fun reportsNullInputStreamAsAllMissing() = runTest {
        val ttRef = BackupAttachmentRef(
            archivePath = "attachments/timetables/sem_1.pdf",
            semesterId = 1L,
            fileName = "sem_1.pdf"
        )
        val pyqRef = BackupPyqFileRef(
            courseId = 2L,
            semesterId = 1L,
            label = "Endsem",
            fileName = "endsem.pdf",
            archivePath = "attachments/pyqs/endsem.pdf"
        )

        val report = backupManager.extractAttachmentsFromStream(
            rawStream = null,
            timetableRefs = listOf(ttRef),
            pyqRefs = listOf(pyqRef),
            semesterIdMap = mapOf(1L to 100L),
            courseIdMap = mapOf(2L to 200L),
            replaceAll = true
        )

        assertEquals(0, report.restoredCount)
        assertEquals(listOf("sem_1.pdf", "endsem.pdf"), report.missingOrFailed)
    }

    @Test
    fun restoresValidTimetableAndPyqWithZeroWarnings() = runTest {
        val dao = db.uniDeckDao()
        val semId = dao.insertSemester(SemesterEntity(name = "Sem 1", isCurrent = true))
        val courseId = dao.insertCourse(CourseEntity(semesterId = semId, code = "MA101", name = "Calculus"))

        val zipBytes = buildZipBytes(
            listOf(
                "attachments/timetables/sem_1.pdf" to "%PDF-1.4 tt".toByteArray(),
                "attachments/pyqs/ma101_2025.pdf" to "%PDF-1.4 pyq".toByteArray()
            )
        )
        val ttRef = BackupAttachmentRef(
            archivePath = "attachments/timetables/sem_1.pdf",
            semesterId = 1L,
            fileName = "sem_1.pdf"
        )
        val pyqRef = BackupPyqFileRef(
            courseId = 2L,
            semesterId = 1L,
            label = "Calculus 2025",
            yearTag = "2025",
            fileName = "ma101_2025.pdf",
            fileType = "PDF",
            archivePath = "attachments/pyqs/ma101_2025.pdf"
        )

        val report = backupManager.extractAttachmentsFromStream(
            rawStream = ByteArrayInputStream(zipBytes),
            timetableRefs = listOf(ttRef),
            pyqRefs = listOf(pyqRef),
            semesterIdMap = mapOf(1L to semId),
            courseIdMap = mapOf(2L to courseId),
            replaceAll = true
        )

        assertEquals(2, report.restoredCount)
        assertTrue(report.missingOrFailed.isEmpty())
        assertEquals(1, dao.getAllPyqFilesSync().size)
    }
}
