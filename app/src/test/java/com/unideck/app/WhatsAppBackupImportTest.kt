package com.unideck.app

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import com.unideck.app.backup.BackupManager
import com.unideck.app.backup.PendingBackupImport
import com.unideck.app.backup.UniDeckBackupPayload
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.data.prefs.UserPreferences
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
class WhatsAppBackupImportTest {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private fun sampleBackupJson(): String = json.encodeToString(
        UniDeckBackupPayload(
            semesters = listOf(SemesterEntity(id = 1L, name = "Sem 5", isCurrent = true)),
            courses = emptyList(),
            schedules = emptyList(),
            attendanceLogs = emptyList(),
            preferences = UserPreferences()
        )
    )

    private fun createZipBytes(entryName: String, content: String): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry(entryName))
            zos.write(content.toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }
        return baos.toByteArray()
    }

    @Test
    fun `opaque WhatsApp content uri with zip backup bytes is recognized without unideck in path`() {
        val zipBytes = createZipBytes(BackupManager.ARCHIVE_JSON_ENTRY, sampleBackupJson())
        val stagedUri = Uri.fromFile(File("/cache/pending_backup_imports/import_1.unideck"))
        // Simulate opaque URI: content://com.whatsapp.provider.media/item/9f8e7d6c (no .unideck)
        val displayName = BackupManager.resolveDisplayNameCandidate(
            queriedDisplayName = "UniDeck_Backup_2026-12-30.unideck",
            rawLastPathSegment = "9f8e7d6c"
        )
        assertEquals("UniDeck_Backup_2026-12-30.unideck", displayName)

        val result = BackupManager.inspectBackupStream(
            input = ByteArrayInputStream(zipBytes),
            displayName = displayName,
            sourceUri = stagedUri
        )
        assertTrue(result.isSuccess)
        val pending = result.getOrThrow() as PendingBackupImport.FullBackup
        assertTrue(pending.isZipContainer)
        assertEquals(stagedUri, pending.sourceUri)
        assertEquals("UniDeck_Backup_2026-12-30.unideck", pending.displayName)
        assertEquals(1, pending.semesterCount)
    }

    @Test
    fun `opaque WhatsApp backup with null display name and utf8 bom json is still recognized`() {
        val bomJsonBytes = ("\uFEFF  \n" + sampleBackupJson()).toByteArray(Charsets.UTF_8)
        val displayName = BackupManager.resolveDisplayNameCandidate(
            queriedDisplayName = null,
            rawLastPathSegment = "content://com.whatsapp.provider.media/item/12345"
        )
        assertEquals("12345", displayName)

        val result = BackupManager.inspectBackupStream(
            input = ByteArrayInputStream(bomJsonBytes),
            displayName = displayName,
            sourceUri = Uri.fromFile(File("/cache/pending_backup_imports/import_2.unideck"))
        )
        assertTrue(result.isSuccess)
        val pending = result.getOrThrow() as PendingBackupImport.FullBackup
        assertFalse(pending.isZipContainer)
        assertNull(pending.sourceUri)
    }

    @Test
    fun `display name resolution prefers queried DISPLAY_NAME and falls back safely`() {
        assertEquals(
            "Sem5_Timetable.unideck",
            BackupManager.resolveDisplayNameCandidate("primary:Download/Sem5_Timetable.unideck", "opaque-id")
        )
        assertEquals(
            "fallback.unideck",
            BackupManager.resolveDisplayNameCandidate("   ", "document:123/fallback.unideck")
        )
        assertNull(BackupManager.resolveDisplayNameCandidate(null, "   "))
    }

    @Test
    fun `invalid non-backup streams and fake PK text are rejected cleanly`() {
        assertEquals(
            BackupManager.ContainerFormat.UNKNOWN,
            BackupManager.sniffBackupContainerFormat("PK is plain text".toByteArray(Charsets.UTF_8))
        )
        assertTrue(
            BackupManager.inspectBackupStream(
                ByteArrayInputStream("<html>not a backup</html>".toByteArray(Charsets.UTF_8))
            ).isFailure
        )
        assertTrue(
            BackupManager.inspectBackupStream(ByteArrayInputStream(ByteArray(0))).isFailure
        )
        assertTrue(
            BackupManager.inspectBackupStream(
                ByteArrayInputStream("""{"hello":"world"}""".toByteArray(Charsets.UTF_8))
            ).isFailure
        )
        val wrongZip = createZipBytes("notes.txt", "unrelated zip archive")
        assertTrue(
            BackupManager.inspectBackupStream(ByteArrayInputStream(wrongZip)).isFailure
        )
    }

    @Test
    fun `cleanupStagedImportFile deletes only files inside pending_backup_imports`() {
        val tempRoot = Files.createTempDirectory("unideck_stage_test").toFile()
        try {
            val importsDir = BackupManager.pendingImportsDir(tempRoot)
            val staged = File(importsDir, "import_123.unideck").apply { writeText("zip") }
            val outside = File(tempRoot, "keep_me.unideck").apply { writeText("keep") }

            BackupManager.cleanupStagedImportFile(Uri.fromFile(outside), tempRoot)
            assertTrue(outside.exists())

            BackupManager.cleanupStagedImportFile(Uri.fromFile(staged), tempRoot)
            assertFalse(staged.exists())
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun `MainActivity extracts backup uris from data clipData EXTRA_STREAM and respects recents flag`() {
        val waUri = Uri.parse("content://com.whatsapp.provider.media/item/abc123")

        val viewDataIntent = Intent(Intent.ACTION_VIEW).apply { data = waUri }
        assertEquals(waUri, MainActivity.extractIncomingBackupUri(viewDataIntent))
        assertFalse(MainActivity.isRecentsReplayIntent(viewDataIntent.flags))

        val viewClipIntent = Intent(Intent.ACTION_VIEW).apply {
            clipData = ClipData("backup", arrayOf("application/octet-stream"), ClipData.Item("caption")).apply {
                addItem(ClipData.Item(waUri))
            }
        }
        assertEquals(waUri, MainActivity.extractIncomingBackupUri(viewClipIntent))

        val sendExtraIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/octet-stream"
            putExtra(Intent.EXTRA_STREAM, waUri)
        }
        assertEquals(waUri, MainActivity.extractIncomingBackupUri(sendExtraIntent))

        val sendClipIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/octet-stream"
            clipData = ClipData("shared", arrayOf("application/octet-stream"), ClipData.Item("msg")).apply {
                addItem(ClipData.Item(waUri))
            }
        }
        assertEquals(waUri, MainActivity.extractIncomingBackupUri(sendClipIntent))

        val recentsIntent = Intent(Intent.ACTION_VIEW).apply {
            data = waUri
            addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)
        }
        assertTrue(MainActivity.isRecentsReplayIntent(recentsIntent.flags))
        assertNotNull(MainActivity.extractIncomingBackupUri(recentsIntent))
    }
}
