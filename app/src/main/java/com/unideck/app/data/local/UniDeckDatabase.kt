package com.unideck.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SemesterEntity::class,
        CourseEntity::class,
        ClassScheduleEntity::class,
        AttendanceLogEntity::class,
        OneOffClassEntity::class,
        ClassNoteEntity::class,
        HolidayEntity::class,
        ExamDateEntity::class,
        ExamPaperEntity::class,
        PyqFileEntity::class
    ],
    version = 17,
    exportSchema = true
)
abstract class UniDeckDatabase : RoomDatabase() {
    abstract fun uniDeckDao(): UniDeckDao

    companion object {
        @Volatile
        private var INSTANCE: UniDeckDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `one_off_classes` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `courseId` INTEGER NOT NULL,
                        `semesterId` INTEGER NOT NULL,
                        `dateEpochDay` INTEGER NOT NULL,
                        `startTime` INTEGER NOT NULL,
                        `endTime` INTEGER NOT NULL,
                        `roomNumber` TEXT NOT NULL,
                        `componentType` TEXT NOT NULL,
                        `attendanceLogId` INTEGER,
                        FOREIGN KEY(`courseId`) REFERENCES `courses`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`semesterId`) REFERENCES `semesters`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_one_off_classes_courseId` ON `one_off_classes` (`courseId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_one_off_classes_semesterId` ON `one_off_classes` (`semesterId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_one_off_classes_dateEpochDay` ON `one_off_classes` (`dateEpochDay`)")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `courses` ADD COLUMN `initialAttended` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `courses` ADD COLUMN `initialTotal` INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `semesters` ADD COLUMN `startDateEpochDay` INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE `semesters` ADD COLUMN `endDateEpochDay` INTEGER DEFAULT NULL")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("PRAGMA foreign_keys=OFF")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `courses_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `semesterId` INTEGER NOT NULL,
                        `code` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `professorName` TEXT NOT NULL,
                        `credits` REAL NOT NULL DEFAULT 3.0,
                        `isLab` INTEGER NOT NULL,
                        `midSem` REAL NOT NULL,
                        `quiz1` REAL NOT NULL,
                        `quiz2` REAL NOT NULL,
                        `assignment` REAL NOT NULL,
                        `endSem` REAL NOT NULL,
                        `relativeGradingEnabled` INTEGER NOT NULL,
                        `customGradeOverride` TEXT,
                        `initialAttended` INTEGER NOT NULL,
                        `initialTotal` INTEGER NOT NULL,
                        FOREIGN KEY(`semesterId`) REFERENCES `semesters`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `courses_new` (
                        `id`, `semesterId`, `code`, `name`, `professorName`, `credits`,
                        `isLab`, `midSem`, `quiz1`, `quiz2`, `assignment`, `endSem`,
                        `relativeGradingEnabled`, `customGradeOverride`, `initialAttended`, `initialTotal`
                    )
                    SELECT
                        `id`, `semesterId`, `code`, `name`, `professorName`, CAST(`credits` AS REAL),
                        `isLab`, `midSem`, `quiz1`, `quiz2`, `assignment`, `endSem`,
                        `relativeGradingEnabled`, `customGradeOverride`, `initialAttended`, `initialTotal`
                    FROM `courses`
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `courses`")
                db.execSQL("ALTER TABLE `courses_new` RENAME TO `courses`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_courses_semesterId` ON `courses` (`semesterId`)")
                db.execSQL("PRAGMA foreign_keys=ON")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `attendance_logs` ADD COLUMN `note` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `one_off_classes` ADD COLUMN `note` TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `class_notes` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `courseId` INTEGER NOT NULL,
                        `dateEpochDay` INTEGER NOT NULL,
                        `componentType` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        FOREIGN KEY(`courseId`) REFERENCES `courses`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_class_notes_courseId` ON `class_notes` (`courseId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_class_notes_dateEpochDay` ON `class_notes` (`dateEpochDay`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `holidays` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `semesterId` INTEGER NOT NULL,
                        `dateEpochDay` INTEGER NOT NULL,
                        `name` TEXT NOT NULL,
                        FOREIGN KEY(`semesterId`) REFERENCES `semesters`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_holidays_semesterId` ON `holidays` (`semesterId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_holidays_dateEpochDay` ON `holidays` (`dateEpochDay`)")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `exam_dates` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `semesterId` INTEGER NOT NULL,
                        `startDateEpochDay` INTEGER NOT NULL,
                        `endDateEpochDay` INTEGER NOT NULL,
                        `type` TEXT NOT NULL,
                        `label` TEXT NOT NULL,
                        FOREIGN KEY(`semesterId`) REFERENCES `semesters`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_exam_dates_semesterId` ON `exam_dates` (`semesterId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_exam_dates_startDateEpochDay` ON `exam_dates` (`startDateEpochDay`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_exam_dates_endDateEpochDay` ON `exam_dates` (`endDateEpochDay`)")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `attendance_logs` ADD COLUMN `isExtraClass` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `attendance_logs` ADD COLUMN `customStartTime` INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE `attendance_logs` ADD COLUMN `customEndTime` INTEGER DEFAULT NULL")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `courses` ADD COLUMN `customScoresJson` TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `courses` ADD COLUMN `customSchemeJson` TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `courses` ADD COLUMN `midSemExamEpochDay` INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE `courses` ADD COLUMN `endSemExamEpochDay` INTEGER DEFAULT NULL")
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `courses` ADD COLUMN `shortName` TEXT DEFAULT NULL")
            }
        }

        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `courses` ADD COLUMN `targetGrade` TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE `courses` ADD COLUMN `isAudit` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `courses` ADD COLUMN `isRelativeGrading` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `courses` ADD COLUMN `manualGrade` TEXT DEFAULT NULL")
                db.execSQL("UPDATE `courses` SET `isRelativeGrading` = `relativeGradingEnabled`, `manualGrade` = `customGradeOverride`")
            }
        }

        val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `courses` ADD COLUMN `attendanceTargetPercent` INTEGER DEFAULT 75")
            }
        }

        val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `courses` ADD COLUMN `syllabusJson` TEXT DEFAULT NULL")
            }
        }

        val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `courses` ADD COLUMN `instructor` TEXT NOT NULL DEFAULT ''")
                db.execSQL("UPDATE `courses` SET `instructor` = `professorName` WHERE TRIM(`instructor`) = '' AND TRIM(`professorName`) != ''")
                db.execSQL("ALTER TABLE `class_schedules` ADD COLUMN `instructor` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `one_off_classes` ADD COLUMN `instructor` TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_16_17 = object : Migration(16, 17) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `exam_papers` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `courseId` INTEGER NOT NULL,
                        `semesterId` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        `category` TEXT NOT NULL DEFAULT 'OTHER',
                        `yearTag` TEXT NOT NULL DEFAULT '',
                        `maxMarks` REAL NOT NULL DEFAULT 0.0,
                        `contentJson` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL DEFAULT 0,
                        `updatedAtEpochMs` INTEGER NOT NULL DEFAULT 0,
                        FOREIGN KEY(`courseId`) REFERENCES `courses`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`semesterId`) REFERENCES `semesters`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_exam_papers_courseId` ON `exam_papers` (`courseId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_exam_papers_semesterId` ON `exam_papers` (`semesterId`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pyq_files` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `courseId` INTEGER NOT NULL,
                        `semesterId` INTEGER NOT NULL,
                        `label` TEXT NOT NULL,
                        `yearTag` TEXT NOT NULL DEFAULT '',
                        `fileName` TEXT NOT NULL,
                        `fileType` TEXT NOT NULL DEFAULT 'PDF',
                        `createdAtEpochMs` INTEGER NOT NULL DEFAULT 0,
                        FOREIGN KEY(`courseId`) REFERENCES `courses`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`semesterId`) REFERENCES `semesters`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_pyq_files_courseId` ON `pyq_files` (`courseId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_pyq_files_semesterId` ON `pyq_files` (`semesterId`)")
            }
        }

        fun getInstance(context: Context): UniDeckDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    UniDeckDatabase::class.java,
                    "unideck_offline.db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10,
                        MIGRATION_10_11,
                        MIGRATION_11_12,
                        MIGRATION_12_13,
                        MIGRATION_13_14,
                        MIGRATION_14_15,
                        MIGRATION_15_16,
                        MIGRATION_16_17
                    )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
