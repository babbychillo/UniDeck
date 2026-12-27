package com.unideck.app

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.unideck.app.data.local.UniDeckDatabase
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonArray
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/**
 * JVM Robolectric migration test suite validating all exported Room schema transitions
 * (`13 -> 14`, `14 -> 15`, `15 -> 16`, `16 -> 17`, and full chain `13 -> 17`) against
 * the committed JSON schemas in `app/schemas/com.unideck.app.data.local.UniDeckDatabase/`.
 */
@RunWith(RobolectricTestRunner::class)
class UniDeckDatabaseMigrationTest {

    private lateinit var context: Context
    private val createdDbNames = mutableListOf<String>()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @After
    fun tearDown() {
        createdDbNames.forEach { name ->
            context.deleteDatabase(name)
        }
        createdDbNames.clear()
    }

    private fun loadSchema(version: Int): JsonObject {
        val relative = "schemas/com.unideck.app.data.local.UniDeckDatabase/$version.json"
        val candidates = listOf(
            File(relative),
            File("app/$relative")
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("Could not find exported Room schema JSON for version $version (checked $candidates)")
        return Json.parseToJsonElement(file.readText()).jsonObject["database"]!!.jsonObject
    }

    private fun createDatabaseAtVersion(dbName: String, version: Int): SupportSQLiteDatabase {
        createdDbNames.add(dbName)
        context.deleteDatabase(dbName)
        val schema = loadSchema(version)
        val callback = object : SupportSQLiteOpenHelper.Callback(version) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL("PRAGMA foreign_keys=ON")
                val entities = schema["entities"]!!.jsonArray
                for (entityEl in entities) {
                    val entity = entityEl.jsonObject
                    val tableName = entity["tableName"]!!.jsonPrimitive.content
                    val createSql = entity["createSql"]!!.jsonPrimitive.content
                        .replace("\${TABLE_NAME}", tableName)
                    db.execSQL(createSql)
                    val indices = entity["indices"]?.jsonArray ?: JsonArray(emptyList())
                    for (idxEl in indices) {
                        val idxSql = idxEl.jsonObject["createSql"]!!.jsonPrimitive.content
                            .replace("\${TABLE_NAME}", tableName)
                        db.execSQL(idxSql)
                    }
                }
                val identityHash = schema["identityHash"]!!.jsonPrimitive.content
                db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY, identity_hash TEXT)")
                db.execSQL("INSERT OR REPLACE INTO room_master_table (id, identity_hash) VALUES (42, '$identityHash')")
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(callback)
            .build()
        return FrameworkSQLiteOpenHelperFactory().create(config).writableDatabase
    }

    private fun seedBaselineRows(db: SupportSQLiteDatabase, version: Int = 13) {
        db.execSQL(
            """
            INSERT INTO semesters (id, name, isCurrent, startDateEpochDay, endDateEpochDay)
            VALUES (1, 'Fall 2026', 1, 20668, 20805)
            """.trimIndent()
        )
        val extraCourseCols = buildString {
            if (version >= 14) append(", attendanceTargetPercent")
            if (version >= 15) append(", syllabusJson")
            if (version >= 16) append(", instructor")
        }
        val extraCourseVals = buildString {
            if (version >= 14) append(", 75")
            if (version >= 15) append(", NULL")
            if (version >= 16) append(", 'Dr. Rao'")
        }
        db.execSQL(
            """
            INSERT INTO courses (
                id, semesterId, code, name, shortName, professorName, credits, isLab,
                midSem, quiz1, quiz2, assignment, endSem, relativeGradingEnabled, customGradeOverride,
                targetGrade, isAudit, isRelativeGrading, manualGrade,
                initialAttended, initialTotal, customScoresJson, customSchemeJson,
                midSemExamEpochDay, endSemExamEpochDay$extraCourseCols
            ) VALUES (
                10, 1, 'CS201', 'Algorithms', 'Algo', 'Dr. Rao', 4.0, 0,
                22.0, 9.0, 8.0, 5.0, 44.0, 0, NULL,
                'A', 0, 0, NULL,
                3, 4, '', '',
                20710, 20790$extraCourseVals
            )
            """.trimIndent()
        )
        val extraScheduleCol = if (version >= 16) ", instructor" else ""
        val extraScheduleVal = if (version >= 16) ", ''" else ""
        db.execSQL(
            """
            INSERT INTO class_schedules (
                id, courseId, semesterId, dayOfWeek, startTime, endTime, roomNumber, componentType, weight$extraScheduleCol
            ) VALUES (
                100, 10, 1, 1, 540, 600, 'LH-101', 'LECTURE', 1$extraScheduleVal
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            INSERT INTO attendance_logs (
                id, courseId, dateEpochDay, status, componentType, isManualEntry, note, isExtraClass, customStartTime, customEndTime
            ) VALUES (
                1000, 10, 20670, 'PRESENT', 'LECTURE', 0, 'Intro lecture', 0, NULL, NULL
            )
            """.trimIndent()
        )
        val extraOneOffCol = if (version >= 16) ", instructor" else ""
        val extraOneOffVal = if (version >= 16) ", ''" else ""
        db.execSQL(
            """
            INSERT INTO one_off_classes (
                id, courseId, semesterId, dateEpochDay, startTime, endTime, roomNumber, componentType, attendanceLogId, note$extraOneOffCol
            ) VALUES (
                2000, 10, 1, 20675, 840, 900, 'LH-202', 'TUTORIAL', NULL, 'Extra doubt session'$extraOneOffVal
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            INSERT INTO exam_dates (
                id, semesterId, startDateEpochDay, endDateEpochDay, type, label
            ) VALUES (
                3000, 1, 20710, 20714, 'MID_SEM', 'Mid-Semester Exams'
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            INSERT INTO holidays (id, semesterId, dateEpochDay, name)
            VALUES (4000, 1, 20680, 'Independence Day')
            """.trimIndent()
        )
    }

    private fun runMigrations(db: SupportSQLiteDatabase, vararg migrations: Migration) {
        db.execSQL("PRAGMA foreign_keys=ON")
        for (migration in migrations) {
            migration.migrate(db)
        }
    }

    private fun assertSchemaMatchesVersion(db: SupportSQLiteDatabase, expectedVersion: Int) {
        val schema = loadSchema(expectedVersion)
        val entities = schema["entities"]!!.jsonArray

        val existingTables = mutableSetOf<String>()
        db.query("SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' AND name != 'room_master_table' AND name != 'android_metadata'").use { c ->
            while (c.moveToNext()) {
                existingTables.add(c.getString(0))
            }
        }

        val expectedTableNames = entities.map { it.jsonObject["tableName"]!!.jsonPrimitive.content }.toSet()
        assertEquals("Table mismatch at v$expectedVersion", expectedTableNames, existingTables)

        for (entityEl in entities) {
            val entity = entityEl.jsonObject
            val tableName = entity["tableName"]!!.jsonPrimitive.content

            // Validate columns: name, type/affinity, notNull
            data class ColInfo(val type: String, val notNull: Boolean)
            val actualCols = mutableMapOf<String, ColInfo>()
            db.query("PRAGMA table_info(`$tableName`)").use { c ->
                while (c.moveToNext()) {
                    actualCols[c.getString(1)] = ColInfo(
                        type = c.getString(2).uppercase(),
                        notNull = c.getInt(3) == 1
                    )
                }
            }
            val expectedFields = entity["fields"]!!.jsonArray
            assertEquals(
                "Column set mismatch for `$tableName` at v$expectedVersion",
                expectedFields.map { it.jsonObject["columnName"]!!.jsonPrimitive.content }.toSet(),
                actualCols.keys
            )
            for (fieldEl in expectedFields) {
                val field = fieldEl.jsonObject
                val colName = field["columnName"]!!.jsonPrimitive.content
                val expType = field["affinity"]!!.jsonPrimitive.content.uppercase()
                val expNotNull = field["notNull"]?.jsonPrimitive?.booleanOrNull ?: false
                val actual = actualCols[colName]!!
                assertEquals("Affinity mismatch for `$tableName.$colName` at v$expectedVersion", expType, actual.type)
                assertEquals("NOT NULL mismatch for `$tableName.$colName` at v$expectedVersion", expNotNull, actual.notNull)
            }

            // Validate indices
            val actualIndices = mutableSetOf<String>()
            db.query("PRAGMA index_list(`$tableName`)").use { c ->
                while (c.moveToNext()) {
                    actualIndices.add(c.getString(1))
                }
            }
            val expectedIndices = entity["indices"]?.jsonArray ?: JsonArray(emptyList())
            for (idxEl in expectedIndices) {
                val idxName = idxEl.jsonObject["name"]!!.jsonPrimitive.content
                assertTrue("Missing index `$idxName` on `$tableName` at v$expectedVersion", idxName in actualIndices)
            }

            // Validate foreign keys count and target tables
            val expectedFks = entity["foreignKeys"]?.jsonArray ?: JsonArray(emptyList())
            val actualFkTargets = mutableListOf<String>()
            db.query("PRAGMA foreign_key_list(`$tableName`)").use { c ->
                while (c.moveToNext()) {
                    actualFkTargets.add(c.getString(2))
                }
            }
            val expectedFkTargets = expectedFks.map { it.jsonObject["table"]!!.jsonPrimitive.content }.sorted()
            assertEquals(
                "Foreign key targets mismatch on `$tableName` at v$expectedVersion",
                expectedFkTargets,
                actualFkTargets.sorted()
            )
        }

        // Verify zero foreign key violations
        db.query("PRAGMA foreign_key_check").use { c ->
            assertFalse("Foreign key violations detected at v$expectedVersion", c.moveToFirst())
        }
    }

    @Test
    fun migrate13To14AddsAttendanceTargetPercentDefault75() {
        val db = createDatabaseAtVersion("test_13_14.db", 13)
        try {
            seedBaselineRows(db)
            runMigrations(db, UniDeckDatabase.MIGRATION_13_14)
            assertSchemaMatchesVersion(db, 14)

            db.query("SELECT code, attendanceTargetPercent FROM courses WHERE id = 10").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("CS201", c.getString(0))
                assertEquals(75, c.getInt(1))
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun migrate14To15AddsNullableSyllabusJson() {
        val db = createDatabaseAtVersion("test_14_15.db", 14)
        try {
            seedBaselineRows(db, version = 14)
            runMigrations(db, UniDeckDatabase.MIGRATION_14_15)
            assertSchemaMatchesVersion(db, 15)

            db.query("SELECT code, syllabusJson FROM courses WHERE id = 10").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("CS201", c.getString(0))
                assertTrue(c.isNull(1))
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun migrate15To16AddsAndBackfillsInstructorColumns() {
        val db = createDatabaseAtVersion("test_15_16.db", 15)
        try {
            seedBaselineRows(db, version = 15)
            runMigrations(db, UniDeckDatabase.MIGRATION_15_16)
            assertSchemaMatchesVersion(db, 16)

            db.query("SELECT professorName, instructor FROM courses WHERE id = 10").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("Dr. Rao", c.getString(0))
                assertEquals("Dr. Rao", c.getString(1))
            }
            db.query("SELECT instructor FROM class_schedules WHERE id = 100").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("", c.getString(0))
            }
            db.query("SELECT instructor FROM one_off_classes WHERE id = 2000").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("", c.getString(0))
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun migrate16To17CreatesExamPapersAndPyqFilesWithCascade() {
        val db = createDatabaseAtVersion("test_16_17.db", 16)
        try {
            seedBaselineRows(db, version = 16)
            runMigrations(db, UniDeckDatabase.MIGRATION_16_17)
            assertSchemaMatchesVersion(db, 17)

            db.execSQL(
                """
                INSERT INTO exam_papers (courseId, semesterId, title, category, yearTag, maxMarks, contentJson, createdAtEpochMs, updatedAtEpochMs)
                VALUES (10, 1, 'Midsem 2026', 'MID_SEM', '2026', 30.0, '{}', 1000, 1000)
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO pyq_files (courseId, semesterId, label, yearTag, fileName, fileType, createdAtEpochMs)
                VALUES (10, 1, 'Midsem PDF', '2026', 'midsem_2026.pdf', 'PDF', 1000)
                """.trimIndent()
            )

            db.query("SELECT COUNT(*) FROM exam_papers").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(1, c.getInt(0))
            }
            db.query("SELECT COUNT(*) FROM pyq_files").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(1, c.getInt(0))
            }

            // ON DELETE CASCADE from courses must remove dependent exam_papers and pyq_files
            db.execSQL("DELETE FROM courses WHERE id = 10")
            db.query("SELECT COUNT(*) FROM exam_papers").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(0, c.getInt(0))
            }
            db.query("SELECT COUNT(*) FROM pyq_files").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(0, c.getInt(0))
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun fullChain13To17PreservesAllRowsAndOpensWithRoom() = runTest {
        val dbName = "test_full_chain_13_17.db"
        val db = createDatabaseAtVersion(dbName, 13)
        try {
            seedBaselineRows(db)
            runMigrations(
                db,
                UniDeckDatabase.MIGRATION_13_14,
                UniDeckDatabase.MIGRATION_14_15,
                UniDeckDatabase.MIGRATION_15_16,
                UniDeckDatabase.MIGRATION_16_17
            )
            assertSchemaMatchesVersion(db, 17)

            // Verify every seeded entity survived intact with migrated defaults/backfills
            db.query("SELECT name, isCurrent FROM semesters WHERE id = 1").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("Fall 2026", c.getString(0))
                assertEquals(1, c.getInt(1))
            }
            db.query("SELECT code, attendanceTargetPercent, syllabusJson, instructor FROM courses WHERE id = 10").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("CS201", c.getString(0))
                assertEquals(75, c.getInt(1))
                assertTrue(c.isNull(2))
                assertEquals("Dr. Rao", c.getString(3))
            }
            db.query("SELECT roomNumber, instructor FROM class_schedules WHERE id = 100").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("LH-101", c.getString(0))
                assertEquals("", c.getString(1))
            }
            db.query("SELECT status, note FROM attendance_logs WHERE id = 1000").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("PRESENT", c.getString(0))
                assertEquals("Intro lecture", c.getString(1))
            }
            db.query("SELECT type, label FROM exam_dates WHERE id = 3000").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("MID_SEM", c.getString(0))
                assertEquals("Mid-Semester Exams", c.getString(1))
            }
            db.query("SELECT name FROM holidays WHERE id = 4000").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("Independence Day", c.getString(0))
            }

            // Stamp version 17 header so Room's open validation also passes directly
            val v17Hash = loadSchema(17)["identityHash"]!!.jsonPrimitive.content
            db.execSQL("UPDATE room_master_table SET identity_hash = '$v17Hash' WHERE id = 42")
            db.version = 17
        } finally {
            db.close()
        }

        // Open the migrated file directly through Room to verify runtime compatibility
        val roomDb = Room.databaseBuilder(context, UniDeckDatabase::class.java, dbName)
            .addMigrations(
                UniDeckDatabase.MIGRATION_13_14,
                UniDeckDatabase.MIGRATION_14_15,
                UniDeckDatabase.MIGRATION_15_16,
                UniDeckDatabase.MIGRATION_16_17
            )
            .allowMainThreadQueries()
            .build()
        try {
            val dao = roomDb.uniDeckDao()
            assertEquals(1, dao.getAllSemestersSync().size)
            assertEquals(1, dao.getAllCoursesSync().size)
            assertEquals(1, dao.getAllSchedulesSync().size)
            assertEquals(1, dao.getAllAttendanceLogsSync().size)
            assertEquals(1, dao.getAllExamDatesSync().size)
            assertNotNull(dao.getAllExamPapersSync())
            assertNotNull(dao.getAllPyqFilesSync())
        } finally {
            roomDb.close()
        }
    }
}
