package com.unideck.app.data.prefs

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.unideck.app.domain.SyllabusProgressMode
import com.unideck.app.system.AppIconManager
import com.unideck.app.ui.theme.UniDeckPalettes
import com.unideck.app.ui.theme.resolveUniDeckFontOption
import com.unideck.app.ui.theme.resolveUniDeckPalette
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.DayOfWeek
import java.time.LocalDate

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "unideck_prefs")

private val hubJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

@Serializable
enum class ThemeMode {
    DARK, LIGHT, SYSTEM
}

@Serializable
enum class AssessmentCategory(val label: String) {
    MID_INT("Mid-Sem / Internal"),
    QUIZ("Quizzes"),
    ASSIGNMENT_RECORD("Assignment / Record"),
    END_SEM("End-Sem")
}

@Immutable
@Serializable
data class AssessmentComponent(
    val id: String,
    val label: String,
    val maxMarks: Double,
    val category: AssessmentCategory
)

object MarkingSchemeDefaults {
    val DEFAULT_THEORY_COMPONENTS: List<AssessmentComponent> = listOf(
        AssessmentComponent(id = "mid_sem", label = "Mid-Sem", maxMarks = 25.0, category = AssessmentCategory.MID_INT),
        AssessmentComponent(id = "quiz_1", label = "Quiz 1", maxMarks = 10.0, category = AssessmentCategory.QUIZ),
        AssessmentComponent(id = "quiz_2", label = "Quiz 2", maxMarks = 10.0, category = AssessmentCategory.QUIZ),
        AssessmentComponent(id = "assignment", label = "Assignment", maxMarks = 5.0, category = AssessmentCategory.ASSIGNMENT_RECORD),
        AssessmentComponent(id = "end_sem", label = "End-Sem", maxMarks = 50.0, category = AssessmentCategory.END_SEM)
    )

    val DEFAULT_LAB_COMPONENTS: List<AssessmentComponent> = listOf(
        AssessmentComponent(id = "lab_internal", label = "Internal", maxMarks = 60.0, category = AssessmentCategory.MID_INT),
        AssessmentComponent(id = "lab_end_sem", label = "End-Sem", maxMarks = 40.0, category = AssessmentCategory.END_SEM)
    )
}

@Immutable
@Serializable
data class CourseGradingConfig(
    val isAuditOrPassFail: Boolean = false,
    val midSemMax: Int = 25,
    val quiz1Max: Int = 10,
    val quiz2Max: Int = 10,
    val assignmentMax: Int = 5,
    val endSemMax: Int = 50
) {
    val totalMax: Int
        get() = (midSemMax + quiz1Max + quiz2Max + assignmentMax + endSemMax).coerceAtLeast(1)
}


@Immutable
@Serializable
data class GradeCutoffs(
    val aPlusMin: Int = 90,
    val aMin: Int = 80,
    val bMin: Int = 70,
    val cMin: Int = 60,
    val dMin: Int = 50,
    val eMin: Int = 40
)

@Immutable
@Serializable
data class AcademicNoteItem(
    val id: Long,
    val semesterId: Long = 0L,
    val title: String,
    val body: String = "",
    val category: String = "Faculty", // "Faculty", "Assignments", "Pinned", "Exam"
    val courseCode: String = "",
    val pinned: Boolean = false,
    val dueEpochDay: Long? = null
)

@Immutable
@Serializable
data class AcademicTaskItem(
    val id: Long,
    val semesterId: Long = 0L,
    val title: String,
    val completed: Boolean = false,
    val dueEpochDay: Long? = null
)

@Immutable
@Serializable
data class AcademicMilestoneItem(
    val id: Long,
    val year: Int,
    val title: String,
    val subtitle: String = "",
    val completed: Boolean = false
)

@Immutable
@Serializable
data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val pitchBlackEnabled: Boolean = false,
    val dynamicMonetEnabled: Boolean = false,
    val paletteIndex: Int = 0, // Legacy index kept in sync with accentKey
    val accentKey: String = "blue",
    val cutCorners: Boolean = false,
    val paletteStyle: String = "Vibrant", // "Vibrant", "TonalSpot", "Expressive"
    val useSystemFont: Boolean = true,
    val fontFamily: String = "system",
    val hapticsEnabled: Boolean = true,
    val defaultAttendanceTab: Int = 0, // 0 = Today, 1 = Courses, 2 = Events
    val minAttendanceThreshold: Int = 75,
    val use24HourFormat: Boolean = false,
    val reminderLeadMinutes: Int = 10, // 0 = Off, 5, 10, 15, 30
    val liveClassNotificationEnabled: Boolean = false,
    val skipTomorrowAlertEnabled: Boolean = false,
    val skipTomorrowAlertMinutes: Int = 20 * 60, // Default 20:00
    val activeIconKey: String = AppIconManager.DEFAULT_ICON_KEY,
    val gradeCutoffs: GradeCutoffs = GradeCutoffs(),
    val completedSemesterIds: Set<Long> = emptySet(),
    val autoBackupEnabled: Boolean = false,
    val autoBackupIncludeMedia: Boolean = false,
    val autoBackupFolderUri: String? = null,
    val autoBackupFolderName: String? = null,
    val lastAutoBackupTimestamp: Long? = null,
    val academicNotes: List<AcademicNoteItem> = emptyList(),
    val academicTasks: List<AcademicTaskItem> = emptyList(),
    val academicMilestones: List<AcademicMilestoneItem> = emptyList(),
    val hasCompletedOnboarding: Boolean = false,
    val userName: String = "",
    val birthMonth: Int? = null,
    val birthDay: Int? = null,
    val dismissedBirthdayYear: Int? = null,
    val lastCelebratedSemesterId: Long? = null,
    val companionEnabled: Boolean = true,
    val selectedCompanion: String = "rabbit",
    val courseGradingConfigs: Map<Long, CourseGradingConfig> = emptyMap(),
    val theoryComponents: List<AssessmentComponent> = MarkingSchemeDefaults.DEFAULT_THEORY_COMPONENTS,
    val labComponents: List<AssessmentComponent> = MarkingSchemeDefaults.DEFAULT_LAB_COMPONENTS,
    val weekendDaySwaps: Map<Long, String> = emptyMap(),
    val hasSeenJumpToTodayTutorial: Boolean = false,
    val hasSeenWhatIfTutorial: Boolean = false,
    val hasSeenAiImportTutorial: Boolean = false,
    val hasSeenAutoParseTutorial: Boolean = false,
    val hasSeenCramModeTutorial: Boolean = false,
    val hasSeenSyllabusTutorial: Boolean = false,
    val hasSeenWaybackTutorial: Boolean = false,
    val hasSeenBaselineTutorial: Boolean = false,
    val hasSeenSnapBoardTutorial: Boolean = false,
    val hasSeenBoardMultiSelectTutorial: Boolean = false,
    val undoSingleEntryHintShown: Boolean = false,
    val targetCgpa: Float? = null,
    val hasUnlockedSecretIcon: Boolean = false,
    val boardNotesSaveToGallery: Boolean = true,
    val syllabusProgressMode: SyllabusProgressMode = SyllabusProgressMode.EQUAL_MODULE
) {
    fun resolvedWeekendSwap(epochDay: Long): DayOfWeek? =
        weekendDaySwaps.resolvedWeekendSwap(epochDay)

    fun effectiveDayOfWeek(epochDay: Long): DayOfWeek =
        weekendDaySwaps.effectiveDayOfWeek(epochDay)
}

fun Map<Long, String>.resolvedWeekendSwap(epochDay: Long): DayOfWeek? {
    val raw = this[epochDay]?.trim()?.uppercase() ?: return null
    val actualDow = LocalDate.ofEpochDay(epochDay).dayOfWeek
    if (actualDow != DayOfWeek.SATURDAY && actualDow != DayOfWeek.SUNDAY) return null
    val parsed = runCatching { DayOfWeek.valueOf(raw) }.getOrNull() ?: return null
    return parsed.takeIf { it.value in DayOfWeek.MONDAY.value..DayOfWeek.FRIDAY.value }
}

fun Map<Long, String>.effectiveDayOfWeek(epochDay: Long): DayOfWeek =
    resolvedWeekendSwap(epochDay) ?: LocalDate.ofEpochDay(epochDay).dayOfWeek

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PITCH_BLACK = booleanPreferencesKey("pitch_black")
        val DYNAMIC_MONET = booleanPreferencesKey("dynamic_monet")
        val PALETTE_INDEX = intPreferencesKey("palette_index")
        val ACCENT_KEY = stringPreferencesKey("accent_key")
        val CUT_CORNERS = booleanPreferencesKey("cut_corners")
        val PALETTE_STYLE = stringPreferencesKey("palette_style")
        val USE_SYSTEM_FONT = booleanPreferencesKey("use_system_font")
        val FONT_FAMILY = stringPreferencesKey("font_family")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val DEFAULT_ATTENDANCE_TAB = intPreferencesKey("default_attendance_tab")
        val MIN_ATTENDANCE = intPreferencesKey("min_attendance_threshold")
        val USE_24_HOUR = booleanPreferencesKey("use_24_hour_format")
        val REMINDER_LEAD = intPreferencesKey("reminder_lead_minutes")
        val LIVE_CLASS_NOTIFICATION = booleanPreferencesKey("live_class_notification")
        val SKIP_TOMORROW_ALERT_ENABLED = booleanPreferencesKey("skip_tomorrow_alert_enabled")
        val SKIP_TOMORROW_ALERT_MINUTES = intPreferencesKey("skip_tomorrow_alert_minutes")
        val ACTIVE_ICON = stringPreferencesKey("active_icon_key")
        val CUTOFF_A_PLUS = intPreferencesKey("scale2_cutoff_a_plus")
        val CUTOFF_A = intPreferencesKey("scale2_cutoff_a")
        val CUTOFF_B = intPreferencesKey("scale2_cutoff_b")
        val CUTOFF_C = intPreferencesKey("scale2_cutoff_c")
        val CUTOFF_D = intPreferencesKey("scale2_cutoff_d")
        val CUTOFF_E = intPreferencesKey("scale2_cutoff_e")
        val COMPLETED_SEMESTER_IDS = stringSetPreferencesKey("completed_semester_ids")
        val AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
        val AUTO_BACKUP_INCLUDE_MEDIA = booleanPreferencesKey("auto_backup_include_media")
        val AUTO_BACKUP_FOLDER_URI = stringPreferencesKey("auto_backup_folder_uri")
        val AUTO_BACKUP_FOLDER_NAME = stringPreferencesKey("auto_backup_folder_name")
        val LAST_AUTO_BACKUP_TS = longPreferencesKey("last_auto_backup_timestamp")
        val ACADEMIC_NOTES_JSON = stringPreferencesKey("academic_notes_json")
        val ACADEMIC_TASKS_JSON = stringPreferencesKey("academic_tasks_json")
        val ACADEMIC_MILESTONES_JSON = stringPreferencesKey("academic_milestones_json")
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
        val USER_NAME = stringPreferencesKey("user_name")
        val BIRTH_MONTH = intPreferencesKey("birth_month")
        val BIRTH_DAY = intPreferencesKey("birth_day")
        val DISMISSED_BIRTHDAY_YEAR = intPreferencesKey("dismissed_birthday_year")
        val LAST_CELEBRATED_SEMESTER_ID = longPreferencesKey("last_celebrated_semester_id")
        val COMPANION_ENABLED = booleanPreferencesKey("companion_enabled")
        val SELECTED_COMPANION = stringPreferencesKey("selected_companion")
        val COURSE_GRADING_CONFIGS_JSON = stringPreferencesKey("course_grading_configs_json")
        val THEORY_COMPONENTS_JSON = stringPreferencesKey("theory_components_json")
        val LAB_COMPONENTS_JSON = stringPreferencesKey("lab_components_json")
        val WEEKEND_DAY_SWAPS_JSON = stringPreferencesKey("weekend_day_swaps_json")
        val HAS_SEEN_JUMP_TO_TODAY_TUTORIAL = booleanPreferencesKey("has_seen_jump_to_today_tutorial")
        val HAS_SEEN_WHAT_IF_TUTORIAL = booleanPreferencesKey("has_seen_what_if_tutorial")
        val HAS_SEEN_AI_IMPORT_TUTORIAL = booleanPreferencesKey("has_seen_ai_import_tutorial")
        val HAS_SEEN_AUTO_PARSE_TUTORIAL = booleanPreferencesKey("has_seen_auto_parse_tutorial")
        val HAS_SEEN_CRAM_MODE_TUTORIAL = booleanPreferencesKey("has_seen_cram_mode_tutorial")
        val HAS_SEEN_SYLLABUS_TUTORIAL = booleanPreferencesKey("has_seen_syllabus_tutorial")
        val HAS_SEEN_WAYBACK_TUTORIAL = booleanPreferencesKey("has_seen_wayback_tutorial")
        val HAS_SEEN_BASELINE_TUTORIAL = booleanPreferencesKey("has_seen_baseline_tutorial")
        val HAS_SEEN_SNAP_BOARD_TUTORIAL = booleanPreferencesKey("has_seen_snap_board_tutorial")
        val HAS_SEEN_BOARD_MULTI_SELECT_TUTORIAL = booleanPreferencesKey("has_seen_board_multi_select_tutorial")
        val UNDO_SINGLE_ENTRY_HINT_SHOWN = booleanPreferencesKey("undo_single_entry_hint_shown")
        val TARGET_CGPA = floatPreferencesKey("target_cgpa")
        val HAS_UNLOCKED_SECRET_ICON = booleanPreferencesKey("has_unlocked_secret_icon")
        val BOARD_NOTES_SAVE_TO_GALLERY = booleanPreferencesKey("board_notes_save_to_gallery")
        val SYLLABUS_PROGRESS_MODE = stringPreferencesKey("syllabus_progress_mode")
    }

    private val startupBootPrefs by lazy {
        context.getSharedPreferences("unideck_theme_boot", Context.MODE_PRIVATE)
    }

    /**
     * Reads cached theme preferences synchronously (< 1ms) from SharedPreferences boot cache
     * without EVER blocking the main thread on DataStore I/O.
     * On a brand-new install before the boot cache is populated, returns defaults immediately
     * so Compose renders frame 1 with the Material 3 Expressive LoadingIndicator right away,
     * while DataStore loads asynchronously on Dispatchers.IO and updates the boot cache.
     */
    fun getStartupPreferencesSync(): UserPreferences {
        if (!startupBootPrefs.contains("initialized")) {
            return UserPreferences()
        }
        val themeStr = startupBootPrefs.getString("theme_mode", ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name
        val themeMode = runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.SYSTEM)
        val palette = resolveUniDeckPalette(startupBootPrefs.getString("accent_key", "blue"))
        val bootUseSystemFont = startupBootPrefs.getBoolean("use_system_font", true)
        val rawBootFontFamily = startupBootPrefs.getString(
            "font_family",
            if (bootUseSystemFont) "system" else "google_sans"
        ) ?: "system"
        val bootFontFamily = resolveUniDeckFontOption(rawBootFontFamily).key
        return UserPreferences(
            themeMode = themeMode,
            pitchBlackEnabled = startupBootPrefs.getBoolean("pitch_black", false),
            dynamicMonetEnabled = startupBootPrefs.getBoolean("dynamic_monet", false),
            paletteIndex = palette.index,
            accentKey = palette.key,
            cutCorners = startupBootPrefs.getBoolean("cut_corners", false),
            paletteStyle = startupBootPrefs.getString("palette_style", "Vibrant") ?: "Vibrant",
            useSystemFont = bootFontFamily == "system",
            fontFamily = bootFontFamily,
            hapticsEnabled = startupBootPrefs.getBoolean("haptics_enabled", true),
            hasCompletedOnboarding = startupBootPrefs.getBoolean("has_completed_onboarding", false)
        )
    }

    private fun mirrorThemeToBootCache(
        themeMode: ThemeMode? = null,
        pitchBlack: Boolean? = null,
        dynamicMonet: Boolean? = null,
        accentKey: String? = null,
        cutCorners: Boolean? = null,
        paletteStyle: String? = null,
        useSystemFont: Boolean? = null,
        fontFamily: String? = null,
        hapticsEnabled: Boolean? = null,
        hasCompletedOnboarding: Boolean? = null,
        commitSync: Boolean = false
    ) {
        runCatching {
            val editor = startupBootPrefs.edit().apply {
                putBoolean("initialized", true)
                themeMode?.let { putString("theme_mode", it.name) }
                pitchBlack?.let { putBoolean("pitch_black", it) }
                dynamicMonet?.let { putBoolean("dynamic_monet", it) }
                accentKey?.let { putString("accent_key", it) }
                cutCorners?.let { putBoolean("cut_corners", it) }
                paletteStyle?.let { putString("palette_style", it) }
                useSystemFont?.let { putBoolean("use_system_font", it) }
                fontFamily?.let { putString("font_family", it) }
                hapticsEnabled?.let { putBoolean("haptics_enabled", it) }
                hasCompletedOnboarding?.let { putBoolean("has_completed_onboarding", it) }
            }
            if (commitSync) editor.commit() else editor.apply()
        }
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val themeStr = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val themeMode = runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.SYSTEM)
        val resolvedPalette = resolveUniDeckPalette(prefs[Keys.ACCENT_KEY])
        val completedIds = prefs[Keys.COMPLETED_SEMESTER_IDS]
            .orEmpty()
            .mapNotNull { it.toLongOrNull() }
            .toSet()

        val notes = prefs[Keys.ACADEMIC_NOTES_JSON]?.let { raw ->
            runCatching { hubJson.decodeFromString<List<AcademicNoteItem>>(raw) }.getOrNull()
        } ?: emptyList()

        val tasks = prefs[Keys.ACADEMIC_TASKS_JSON]?.let { raw ->
            runCatching { hubJson.decodeFromString<List<AcademicTaskItem>>(raw) }.getOrNull()
        } ?: emptyList()

        val milestones = prefs[Keys.ACADEMIC_MILESTONES_JSON]?.let { raw ->
            runCatching { hubJson.decodeFromString<List<AcademicMilestoneItem>>(raw) }.getOrNull()
        } ?: emptyList()

        val rawFontFamily = prefs[Keys.FONT_FAMILY]
            ?: if (prefs[Keys.USE_SYSTEM_FONT] == false) "google_sans" else "system"
        val resolvedFontFamily = resolveUniDeckFontOption(rawFontFamily).key
        val resolved = UserPreferences(
            themeMode = themeMode,
            pitchBlackEnabled = prefs[Keys.PITCH_BLACK] ?: false,
            dynamicMonetEnabled = prefs[Keys.DYNAMIC_MONET] ?: false,
            paletteIndex = resolvedPalette.index,
            accentKey = resolvedPalette.key,
            cutCorners = prefs[Keys.CUT_CORNERS] ?: false,
            paletteStyle = prefs[Keys.PALETTE_STYLE] ?: "Vibrant",
            useSystemFont = resolvedFontFamily == "system",
            fontFamily = resolvedFontFamily,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            defaultAttendanceTab = (prefs[Keys.DEFAULT_ATTENDANCE_TAB] ?: 0).coerceIn(0, 2),
            minAttendanceThreshold = (prefs[Keys.MIN_ATTENDANCE] ?: 75).coerceIn(50, 99),
            use24HourFormat = prefs[Keys.USE_24_HOUR] ?: false,
            reminderLeadMinutes = (prefs[Keys.REMINDER_LEAD] ?: 10).coerceAtLeast(0),
            liveClassNotificationEnabled = false,
            activeIconKey = AppIconManager.normalizeIconKey(prefs[Keys.ACTIVE_ICON]),
            gradeCutoffs = GradeCutoffs(
                aPlusMin = prefs[Keys.CUTOFF_A_PLUS] ?: 90,
                aMin = prefs[Keys.CUTOFF_A] ?: 80,
                bMin = prefs[Keys.CUTOFF_B] ?: 70,
                cMin = prefs[Keys.CUTOFF_C] ?: 60,
                dMin = prefs[Keys.CUTOFF_D] ?: 50,
                eMin = prefs[Keys.CUTOFF_E] ?: 40
            ),
            completedSemesterIds = completedIds,
            autoBackupEnabled = prefs[Keys.AUTO_BACKUP_ENABLED] ?: false,
            autoBackupIncludeMedia = prefs[Keys.AUTO_BACKUP_INCLUDE_MEDIA] ?: false,
            autoBackupFolderUri = prefs[Keys.AUTO_BACKUP_FOLDER_URI],
            autoBackupFolderName = prefs[Keys.AUTO_BACKUP_FOLDER_NAME],
            lastAutoBackupTimestamp = prefs[Keys.LAST_AUTO_BACKUP_TS],
            academicNotes = notes,
            academicTasks = tasks,
            academicMilestones = milestones,
            hasCompletedOnboarding = prefs[Keys.HAS_COMPLETED_ONBOARDING] ?: false,
            userName = prefs[Keys.USER_NAME] ?: "",
            birthMonth = prefs[Keys.BIRTH_MONTH]?.takeIf { it in 1..12 },
            birthDay = prefs[Keys.BIRTH_DAY]?.takeIf { it in 1..31 },
            dismissedBirthdayYear = prefs[Keys.DISMISSED_BIRTHDAY_YEAR],
            lastCelebratedSemesterId = prefs[Keys.LAST_CELEBRATED_SEMESTER_ID],
            companionEnabled = prefs[Keys.COMPANION_ENABLED] ?: true,
            selectedCompanion = normalizeCompanionSpecies(prefs[Keys.SELECTED_COMPANION]),
            courseGradingConfigs = prefs[Keys.COURSE_GRADING_CONFIGS_JSON]?.let { raw ->
                runCatching { hubJson.decodeFromString<Map<Long, CourseGradingConfig>>(raw) }
                    .getOrDefault(emptyMap())
            } ?: emptyMap(),
            theoryComponents = prefs[Keys.THEORY_COMPONENTS_JSON]?.let { raw ->
                runCatching { hubJson.decodeFromString<List<AssessmentComponent>>(raw) }
                    .getOrNull()
                    ?.takeIf { it.isNotEmpty() }
            } ?: MarkingSchemeDefaults.DEFAULT_THEORY_COMPONENTS,
            labComponents = prefs[Keys.LAB_COMPONENTS_JSON]?.let { raw ->
                runCatching { hubJson.decodeFromString<List<AssessmentComponent>>(raw) }
                    .getOrNull()
                    ?.takeIf { it.isNotEmpty() }
            } ?: MarkingSchemeDefaults.DEFAULT_LAB_COMPONENTS,
            weekendDaySwaps = prefs[Keys.WEEKEND_DAY_SWAPS_JSON]?.let { raw ->
                runCatching { hubJson.decodeFromString<Map<Long, String>>(raw) }
                    .getOrDefault(emptyMap())
            } ?: emptyMap(),
            hasSeenJumpToTodayTutorial = prefs[Keys.HAS_SEEN_JUMP_TO_TODAY_TUTORIAL] ?: false,
            hasSeenWhatIfTutorial = prefs[Keys.HAS_SEEN_WHAT_IF_TUTORIAL] ?: false,
            hasSeenAiImportTutorial = prefs[Keys.HAS_SEEN_AI_IMPORT_TUTORIAL] ?: false,
            hasSeenAutoParseTutorial = prefs[Keys.HAS_SEEN_AUTO_PARSE_TUTORIAL] ?: false,
            hasSeenCramModeTutorial = prefs[Keys.HAS_SEEN_CRAM_MODE_TUTORIAL] ?: false,
            hasSeenSyllabusTutorial = prefs[Keys.HAS_SEEN_SYLLABUS_TUTORIAL] ?: false,
            hasSeenWaybackTutorial = prefs[Keys.HAS_SEEN_WAYBACK_TUTORIAL] ?: false,
            hasSeenBaselineTutorial = prefs[Keys.HAS_SEEN_BASELINE_TUTORIAL] ?: false,
            hasSeenSnapBoardTutorial = prefs[Keys.HAS_SEEN_SNAP_BOARD_TUTORIAL] ?: false,
            hasSeenBoardMultiSelectTutorial = prefs[Keys.HAS_SEEN_BOARD_MULTI_SELECT_TUTORIAL] ?: false,
            undoSingleEntryHintShown = prefs[Keys.UNDO_SINGLE_ENTRY_HINT_SHOWN] ?: false,
            skipTomorrowAlertEnabled = prefs[Keys.SKIP_TOMORROW_ALERT_ENABLED] ?: false,
            skipTomorrowAlertMinutes = (prefs[Keys.SKIP_TOMORROW_ALERT_MINUTES] ?: (20 * 60)).coerceIn(0, 1439),
            targetCgpa = prefs[Keys.TARGET_CGPA]?.takeIf { it in 0.0f..10.0f },
            hasUnlockedSecretIcon = prefs[Keys.HAS_UNLOCKED_SECRET_ICON] ?: false,
            boardNotesSaveToGallery = prefs[Keys.BOARD_NOTES_SAVE_TO_GALLERY] ?: true,
            syllabusProgressMode = SyllabusProgressMode.fromStorage(prefs[Keys.SYLLABUS_PROGRESS_MODE])
        )
        mirrorThemeToBootCache(
            themeMode = resolved.themeMode,
            pitchBlack = resolved.pitchBlackEnabled,
            dynamicMonet = resolved.dynamicMonetEnabled,
            accentKey = resolved.accentKey,
            cutCorners = resolved.cutCorners,
            paletteStyle = resolved.paletteStyle,
            useSystemFont = resolved.useSystemFont,
            fontFamily = resolved.fontFamily,
            hapticsEnabled = resolved.hapticsEnabled,
            hasCompletedOnboarding = resolved.hasCompletedOnboarding
        )
        resolved
    }

    suspend fun getPreferencesSync(): UserPreferences = preferencesFlow.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        mirrorThemeToBootCache(themeMode = mode)
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setPitchBlack(enabled: Boolean) {
        mirrorThemeToBootCache(pitchBlack = enabled)
        context.dataStore.edit { it[Keys.PITCH_BLACK] = enabled }
    }

    suspend fun setDynamicMonet(enabled: Boolean) {
        mirrorThemeToBootCache(dynamicMonet = enabled)
        context.dataStore.edit { it[Keys.DYNAMIC_MONET] = enabled }
    }

    suspend fun setAccentKey(key: String, disableDynamicMonet: Boolean = true) {
        val palette = resolveUniDeckPalette(key)
        mirrorThemeToBootCache(
            dynamicMonet = if (disableDynamicMonet) false else null,
            accentKey = palette.key
        )
        context.dataStore.edit {
            if (disableDynamicMonet) {
                it[Keys.DYNAMIC_MONET] = false
            }
            it[Keys.ACCENT_KEY] = palette.key
            it[Keys.PALETTE_INDEX] = palette.index
        }
    }

    suspend fun setPaletteIndex(index: Int) {
        val palette = UniDeckPalettes.getOrElse(index) { UniDeckPalettes.first() }
        setAccentKey(palette.key)
    }

    suspend fun setCutCorners(enabled: Boolean) {
        mirrorThemeToBootCache(cutCorners = enabled)
        context.dataStore.edit { it[Keys.CUT_CORNERS] = enabled }
    }

    suspend fun setPaletteStyle(style: String) {
        mirrorThemeToBootCache(paletteStyle = style)
        context.dataStore.edit { it[Keys.PALETTE_STYLE] = style }
    }

    suspend fun setUseSystemFont(useSystem: Boolean) {
        val fontKey = if (useSystem) "system" else "google_sans"
        mirrorThemeToBootCache(useSystemFont = useSystem, fontFamily = fontKey)
        context.dataStore.edit {
            it[Keys.USE_SYSTEM_FONT] = useSystem
            it[Keys.FONT_FAMILY] = fontKey
        }
    }

    suspend fun setFontFamily(fontKey: String) {
        val resolvedKey = resolveUniDeckFontOption(fontKey).key
        val useSystem = resolvedKey == "system"
        mirrorThemeToBootCache(useSystemFont = useSystem, fontFamily = resolvedKey)
        context.dataStore.edit {
            it[Keys.FONT_FAMILY] = resolvedKey
            it[Keys.USE_SYSTEM_FONT] = useSystem
        }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        mirrorThemeToBootCache(hapticsEnabled = enabled)
        context.dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setDefaultAttendanceTab(tabIndex: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_ATTENDANCE_TAB] = tabIndex.coerceIn(0, 2) }
    }


    suspend fun setOnboardingCompleted(completed: Boolean) {
        mirrorThemeToBootCache(hasCompletedOnboarding = completed)
        context.dataStore.edit { it[Keys.HAS_COMPLETED_ONBOARDING] = completed }
    }

    suspend fun setJumpToTodayTutorialSeen(seen: Boolean = true) {
        context.dataStore.edit { it[Keys.HAS_SEEN_JUMP_TO_TODAY_TUTORIAL] = seen }
    }

    suspend fun setWhatIfTutorialSeen(seen: Boolean = true) {
        context.dataStore.edit { it[Keys.HAS_SEEN_WHAT_IF_TUTORIAL] = seen }
    }

    suspend fun setAiImportTutorialSeen(seen: Boolean = true) {
        context.dataStore.edit { it[Keys.HAS_SEEN_AI_IMPORT_TUTORIAL] = seen }
    }

    suspend fun setAutoParseTutorialSeen(seen: Boolean = true) {
        context.dataStore.edit { it[Keys.HAS_SEEN_AUTO_PARSE_TUTORIAL] = seen }
    }

    suspend fun setCramModeTutorialSeen(seen: Boolean = true) {
        context.dataStore.edit { it[Keys.HAS_SEEN_CRAM_MODE_TUTORIAL] = seen }
    }

    suspend fun setSyllabusTutorialSeen(seen: Boolean = true) {
        context.dataStore.edit { it[Keys.HAS_SEEN_SYLLABUS_TUTORIAL] = seen }
    }

    suspend fun setWaybackTutorialSeen(seen: Boolean = true) {
        context.dataStore.edit { it[Keys.HAS_SEEN_WAYBACK_TUTORIAL] = seen }
    }

    suspend fun setBaselineTutorialSeen(seen: Boolean = true) {
        context.dataStore.edit { it[Keys.HAS_SEEN_BASELINE_TUTORIAL] = seen }
    }

    suspend fun setSnapBoardTutorialSeen(seen: Boolean = true) {
        context.dataStore.edit { it[Keys.HAS_SEEN_SNAP_BOARD_TUTORIAL] = seen }
    }

    suspend fun setBoardMultiSelectTutorialSeen(seen: Boolean = true) {
        context.dataStore.edit { it[Keys.HAS_SEEN_BOARD_MULTI_SELECT_TUTORIAL] = seen }
    }

    suspend fun resetAllTutorials() {
        context.dataStore.edit {
            it[Keys.HAS_SEEN_WAYBACK_TUTORIAL] = false
            it[Keys.HAS_SEEN_BASELINE_TUTORIAL] = false
            it[Keys.HAS_SEEN_SNAP_BOARD_TUTORIAL] = false
            it[Keys.HAS_SEEN_BOARD_MULTI_SELECT_TUTORIAL] = false
            it[Keys.HAS_SEEN_SYLLABUS_TUTORIAL] = false
            it[Keys.HAS_SEEN_CRAM_MODE_TUTORIAL] = false
            it[Keys.HAS_SEEN_AUTO_PARSE_TUTORIAL] = false
            it[Keys.HAS_SEEN_AI_IMPORT_TUTORIAL] = false
            it[Keys.HAS_SEEN_WHAT_IF_TUTORIAL] = false
            it[Keys.HAS_SEEN_JUMP_TO_TODAY_TUTORIAL] = false
        }
    }

    suspend fun setUndoSingleEntryHintShown(shown: Boolean = true) {
        context.dataStore.edit { it[Keys.UNDO_SINGLE_ENTRY_HINT_SHOWN] = shown }
    }

    suspend fun setHasUnlockedSecretIcon(unlocked: Boolean = true) {
        context.dataStore.edit { it[Keys.HAS_UNLOCKED_SECRET_ICON] = unlocked }
    }

    suspend fun setBoardNotesSaveToGallery(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BOARD_NOTES_SAVE_TO_GALLERY] = enabled }
    }

    suspend fun setSyllabusProgressMode(mode: SyllabusProgressMode) {
        context.dataStore.edit { it[Keys.SYLLABUS_PROGRESS_MODE] = mode.name }
    }

    suspend fun setTargetCgpa(target: Float?) {
        context.dataStore.edit { prefs ->
            if (target == null || target.isNaN()) {
                prefs.remove(Keys.TARGET_CGPA)
            } else {
                prefs[Keys.TARGET_CGPA] = target.coerceIn(0.0f, 10.0f)
            }
        }
    }

    suspend fun setUserProfile(
        userName: String,
        birthMonth: Int?,
        birthDay: Int?
    ) {
        val cleanedName = userName.trim().take(40)
        val validMonth = birthMonth?.takeIf { it in 1..12 }
        val validDay = if (validMonth != null) {
            val maxDays = java.time.YearMonth.of(2024, validMonth).lengthOfMonth()
            birthDay?.takeIf { it in 1..31 }?.coerceAtMost(maxDays)
        } else {
            null
        }
        context.dataStore.edit { prefs ->
            val oldMonth = prefs[Keys.BIRTH_MONTH]
            val oldDay = prefs[Keys.BIRTH_DAY]
            prefs[Keys.USER_NAME] = cleanedName
            if (validMonth != null && validDay != null) {
                prefs[Keys.BIRTH_MONTH] = validMonth
                prefs[Keys.BIRTH_DAY] = validDay
                val isToday = com.unideck.app.notifications.BirthdayNotificationScheduler.isUserBirthday(
                    birthMonth = validMonth,
                    birthDay = validDay,
                    date = java.time.LocalDate.now()
                )
                if (oldMonth != validMonth || oldDay != validDay || isToday) {
                    prefs.remove(Keys.DISMISSED_BIRTHDAY_YEAR)
                }
            } else {
                prefs.remove(Keys.BIRTH_MONTH)
                prefs.remove(Keys.BIRTH_DAY)
                prefs.remove(Keys.DISMISSED_BIRTHDAY_YEAR)
            }
        }
    }

    suspend fun clearBirthdate() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.BIRTH_MONTH)
            prefs.remove(Keys.BIRTH_DAY)
            prefs.remove(Keys.DISMISSED_BIRTHDAY_YEAR)
        }
    }

    suspend fun dismissBirthdayBanner(year: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DISMISSED_BIRTHDAY_YEAR] = year
        }
    }

    suspend fun setCompanionEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.COMPANION_ENABLED] = enabled }
    }

    suspend fun setSelectedCompanion(companion: String) {
        val normalized = normalizeCompanionSpecies(companion)
        context.dataStore.edit { it[Keys.SELECTED_COMPANION] = normalized }
    }

    suspend fun setCourseGradingConfig(courseId: Long, config: CourseGradingConfig?) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.COURSE_GRADING_CONFIGS_JSON]?.let { raw ->
                runCatching { hubJson.decodeFromString<Map<Long, CourseGradingConfig>>(raw) }
                    .getOrDefault(emptyMap())
            }.orEmpty().toMutableMap()
            if (config == null) {
                current.remove(courseId)
            } else {
                current[courseId] = config
            }
            prefs[Keys.COURSE_GRADING_CONFIGS_JSON] = hubJson.encodeToString(current)
        }
    }

    suspend fun setWeekendDaySwap(epochDay: Long, dayOfWeek: DayOfWeek?) {
        if (dayOfWeek != null && dayOfWeek.value !in DayOfWeek.MONDAY.value..DayOfWeek.FRIDAY.value) {
            return
        }
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.WEEKEND_DAY_SWAPS_JSON]?.let { raw ->
                runCatching { hubJson.decodeFromString<Map<Long, String>>(raw) }
                    .getOrDefault(emptyMap())
            }.orEmpty().toMutableMap()
            if (dayOfWeek == null) {
                current.remove(epochDay)
            } else {
                current[epochDay] = dayOfWeek.name
            }
            if (current.isEmpty()) {
                prefs.remove(Keys.WEEKEND_DAY_SWAPS_JSON)
            } else {
                prefs[Keys.WEEKEND_DAY_SWAPS_JSON] = hubJson.encodeToString(current)
            }
        }
    }

    private companion object {
        val VALID_COMPANION_SPECIES = setOf("rabbit", "fox", "penguin", "cat")

        fun normalizeCompanionSpecies(species: String?): String =
            species?.trim()?.lowercase()?.takeIf { it in VALID_COMPANION_SPECIES } ?: "rabbit"

        fun sanitizeWeekendDaySwaps(rawSwaps: Map<Long, String>): Map<Long, String> {
            if (rawSwaps.isEmpty()) return emptyMap()
            val out = LinkedHashMap<Long, String>()
            for ((epochDay, rawDow) in rawSwaps) {
                val parsed = runCatching { DayOfWeek.valueOf(rawDow.trim().uppercase()) }.getOrNull()
                if (parsed != null && parsed.value in DayOfWeek.MONDAY.value..DayOfWeek.FRIDAY.value) {
                    out[epochDay] = parsed.name
                }
            }
            return out
        }
    }

    suspend fun setLastCelebratedSemesterId(semesterId: Long?) {
        context.dataStore.edit { prefs ->
            if (semesterId == null) {
                prefs.remove(Keys.LAST_CELEBRATED_SEMESTER_ID)
            } else {
                prefs[Keys.LAST_CELEBRATED_SEMESTER_ID] = semesterId
            }
        }
    }

    suspend fun setMinAttendanceThreshold(threshold: Int) {
        context.dataStore.edit { it[Keys.MIN_ATTENDANCE] = threshold.coerceIn(50, 99) }
    }

    suspend fun setUse24HourFormat(use24Hour: Boolean) {
        context.dataStore.edit { it[Keys.USE_24_HOUR] = use24Hour }
    }

    suspend fun setReminderLeadMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.REMINDER_LEAD] = minutes.coerceAtLeast(0) }
    }

    suspend fun setLiveClassNotificationEnabled(@Suppress("UNUSED_PARAMETER") enabled: Boolean) {
        context.dataStore.edit { it[Keys.LIVE_CLASS_NOTIFICATION] = false }
    }

    suspend fun setSkipTomorrowAlertEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SKIP_TOMORROW_ALERT_ENABLED] = enabled }
    }

    suspend fun setSkipTomorrowAlertMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.SKIP_TOMORROW_ALERT_MINUTES] = minutes.coerceIn(0, 1439) }
    }

    suspend fun setActiveIconKey(iconKey: String) {
        context.dataStore.edit { it[Keys.ACTIVE_ICON] = AppIconManager.normalizeIconKey(iconKey) }
    }

    suspend fun setSemesterCompleted(semesterId: Long, completed: Boolean) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.COMPLETED_SEMESTER_IDS].orEmpty().toMutableSet()
            if (completed) {
                current.add(semesterId.toString())
            } else {
                current.remove(semesterId.toString())
            }
            prefs[Keys.COMPLETED_SEMESTER_IDS] = current
        }
    }

    suspend fun setGradeCutoffs(cutoffs: GradeCutoffs) {
        context.dataStore.edit { prefs ->
            val safeAPlus = cutoffs.aPlusMin.coerceIn(50, 100)
            val safeA = cutoffs.aMin.coerceIn(40, safeAPlus - 1)
            val safeB = cutoffs.bMin.coerceIn(30, safeA - 1)
            val safeC = cutoffs.cMin.coerceIn(20, safeB - 1)
            val safeD = cutoffs.dMin.coerceIn(10, safeC - 1)
            val safeE = cutoffs.eMin.coerceIn(1, safeD - 1)
            prefs[Keys.CUTOFF_A_PLUS] = safeAPlus
            prefs[Keys.CUTOFF_A] = safeA
            prefs[Keys.CUTOFF_B] = safeB
            prefs[Keys.CUTOFF_C] = safeC
            prefs[Keys.CUTOFF_D] = safeD
            prefs[Keys.CUTOFF_E] = safeE
        }
    }

    suspend fun setAcademicNotes(notes: List<AcademicNoteItem>) {
        context.dataStore.edit {
            it[Keys.ACADEMIC_NOTES_JSON] = hubJson.encodeToString(notes)
        }
    }

    suspend fun setAcademicTasks(tasks: List<AcademicTaskItem>) {
        context.dataStore.edit {
            it[Keys.ACADEMIC_TASKS_JSON] = hubJson.encodeToString(tasks)
        }
    }

    suspend fun setAcademicMilestones(milestones: List<AcademicMilestoneItem>) {
        context.dataStore.edit {
            it[Keys.ACADEMIC_MILESTONES_JSON] = hubJson.encodeToString(milestones)
        }
    }

    suspend fun setTheoryComponents(components: List<AssessmentComponent>) {
        val sanitized = components
            .filter { it.label.isNotBlank() && it.maxMarks > 0.0 }
            .ifEmpty { MarkingSchemeDefaults.DEFAULT_THEORY_COMPONENTS }
        context.dataStore.edit {
            it[Keys.THEORY_COMPONENTS_JSON] = hubJson.encodeToString(sanitized)
        }
    }

    suspend fun setLabComponents(components: List<AssessmentComponent>) {
        val sanitized = components
            .filter { it.label.isNotBlank() && it.maxMarks > 0.0 }
            .ifEmpty { MarkingSchemeDefaults.DEFAULT_LAB_COMPONENTS }
        context.dataStore.edit {
            it[Keys.LAB_COMPONENTS_JSON] = hubJson.encodeToString(sanitized)
        }
    }

    suspend fun resetTheoryComponents() {
        context.dataStore.edit { it.remove(Keys.THEORY_COMPONENTS_JSON) }
    }

    suspend fun resetLabComponents() {
        context.dataStore.edit { it.remove(Keys.LAB_COMPONENTS_JSON) }
    }

    suspend fun applyBackupPreferences(prefs: UserPreferences) {
        val resolvedPalette = resolveUniDeckPalette(prefs.accentKey)
        val rawFontFamily = prefs.fontFamily.ifBlank {
            if (prefs.useSystemFont) "system" else "google_sans"
        }
        val resolvedFontFamily = resolveUniDeckFontOption(rawFontFamily).key
        mirrorThemeToBootCache(
            themeMode = prefs.themeMode,
            pitchBlack = prefs.pitchBlackEnabled,
            dynamicMonet = prefs.dynamicMonetEnabled,
            accentKey = resolvedPalette.key,
            cutCorners = prefs.cutCorners,
            paletteStyle = prefs.paletteStyle,
            useSystemFont = resolvedFontFamily == "system",
            fontFamily = resolvedFontFamily,
            hapticsEnabled = prefs.hapticsEnabled
        )
        context.dataStore.edit {
            it[Keys.THEME_MODE] = prefs.themeMode.name
            it[Keys.PITCH_BLACK] = prefs.pitchBlackEnabled
            it[Keys.DYNAMIC_MONET] = prefs.dynamicMonetEnabled
            it[Keys.ACCENT_KEY] = resolvedPalette.key
            it[Keys.PALETTE_INDEX] = resolvedPalette.index
            it[Keys.CUT_CORNERS] = prefs.cutCorners
            it[Keys.PALETTE_STYLE] = prefs.paletteStyle
            it[Keys.USE_SYSTEM_FONT] = resolvedFontFamily == "system"
            it[Keys.FONT_FAMILY] = resolvedFontFamily
            it[Keys.HAPTICS_ENABLED] = prefs.hapticsEnabled
            it[Keys.DEFAULT_ATTENDANCE_TAB] = prefs.defaultAttendanceTab.coerceIn(0, 2)
            it[Keys.MIN_ATTENDANCE] = prefs.minAttendanceThreshold.coerceIn(50, 99)
            it[Keys.USE_24_HOUR] = prefs.use24HourFormat
            it[Keys.REMINDER_LEAD] = prefs.reminderLeadMinutes.coerceAtLeast(0)
            it[Keys.LIVE_CLASS_NOTIFICATION] = false
            it[Keys.SKIP_TOMORROW_ALERT_ENABLED] = prefs.skipTomorrowAlertEnabled
            it[Keys.SKIP_TOMORROW_ALERT_MINUTES] = prefs.skipTomorrowAlertMinutes.coerceIn(0, 1439)
            it[Keys.SYLLABUS_PROGRESS_MODE] = prefs.syllabusProgressMode.name
            it[Keys.COMPLETED_SEMESTER_IDS] = prefs.completedSemesterIds.map { id -> id.toString() }.toSet()
            it[Keys.CUTOFF_A_PLUS] = prefs.gradeCutoffs.aPlusMin
            it[Keys.CUTOFF_A] = prefs.gradeCutoffs.aMin
            it[Keys.CUTOFF_B] = prefs.gradeCutoffs.bMin
            it[Keys.CUTOFF_C] = prefs.gradeCutoffs.cMin
            it[Keys.CUTOFF_D] = prefs.gradeCutoffs.dMin
            it[Keys.CUTOFF_E] = prefs.gradeCutoffs.eMin
            it[Keys.ACADEMIC_NOTES_JSON] = hubJson.encodeToString(prefs.academicNotes)
            it[Keys.ACADEMIC_TASKS_JSON] = hubJson.encodeToString(prefs.academicTasks)
            it[Keys.ACADEMIC_MILESTONES_JSON] = hubJson.encodeToString(prefs.academicMilestones)
            if (prefs.theoryComponents.isNotEmpty()) {
                it[Keys.THEORY_COMPONENTS_JSON] = hubJson.encodeToString(prefs.theoryComponents)
            }
            if (prefs.labComponents.isNotEmpty()) {
                it[Keys.LAB_COMPONENTS_JSON] = hubJson.encodeToString(prefs.labComponents)
            }
            if (prefs.courseGradingConfigs.isNotEmpty()) {
                it[Keys.COURSE_GRADING_CONFIGS_JSON] = hubJson.encodeToString(prefs.courseGradingConfigs)
            } else {
                it.remove(Keys.COURSE_GRADING_CONFIGS_JSON)
            }
            val safeTargetCgpa = prefs.targetCgpa?.takeIf { v -> v.isFinite() && v in 0.0f..10.0f }
            if (safeTargetCgpa != null) {
                it[Keys.TARGET_CGPA] = safeTargetCgpa
            } else {
                it.remove(Keys.TARGET_CGPA)
            }
            it[Keys.USER_NAME] = prefs.userName.trim().take(40)
            if (prefs.birthMonth != null && prefs.birthDay != null) {
                it[Keys.BIRTH_MONTH] = prefs.birthMonth.coerceIn(1, 12)
                it[Keys.BIRTH_DAY] = prefs.birthDay.coerceIn(1, 31)
            } else {
                it.remove(Keys.BIRTH_MONTH)
                it.remove(Keys.BIRTH_DAY)
            }
            if (prefs.dismissedBirthdayYear != null) {
                it[Keys.DISMISSED_BIRTHDAY_YEAR] = prefs.dismissedBirthdayYear
            } else {
                it.remove(Keys.DISMISSED_BIRTHDAY_YEAR)
            }
            val sanitizedSwaps = sanitizeWeekendDaySwaps(prefs.weekendDaySwaps)
            if (sanitizedSwaps.isEmpty()) {
                it.remove(Keys.WEEKEND_DAY_SWAPS_JSON)
            } else {
                it[Keys.WEEKEND_DAY_SWAPS_JSON] = hubJson.encodeToString(sanitizedSwaps)
            }
        }
    }

    /**
     * Non-destructively merges academic metadata (completed semester IDs, notes, tasks, milestones)
     * using the remapped semester IDs while preserving the user's existing theme, accent,
     * grading cutoffs, reminders, and auto-backup configuration.
     */
    suspend fun mergeBackupPreferences(
        incoming: UserPreferences,
        semesterIdMap: Map<Long, Long>,
        courseIdMap: Map<Long, Long> = emptyMap()
    ) {
        context.dataStore.edit { prefs ->
            val existingCompleted = prefs[Keys.COMPLETED_SEMESTER_IDS]
                .orEmpty()
                .mapNotNull { it.toLongOrNull() }
                .toMutableSet()
            incoming.completedSemesterIds.forEach { oldId ->
                semesterIdMap[oldId]?.let { existingCompleted.add(it) }
            }
            if (existingCompleted.isNotEmpty()) {
                prefs[Keys.COMPLETED_SEMESTER_IDS] = existingCompleted.map { it.toString() }.toSet()
            }

            if (prefs[Keys.USER_NAME].isNullOrBlank() && incoming.userName.isNotBlank()) {
                prefs[Keys.USER_NAME] = incoming.userName.trim().take(40)
            }
            if ((prefs[Keys.BIRTH_MONTH] == null || prefs[Keys.BIRTH_DAY] == null) &&
                incoming.birthMonth != null && incoming.birthDay != null
            ) {
                prefs[Keys.BIRTH_MONTH] = incoming.birthMonth.coerceIn(1, 12)
                prefs[Keys.BIRTH_DAY] = incoming.birthDay.coerceIn(1, 31)
            }

            if (incoming.academicNotes.isNotEmpty()) {
                val existingNotes = prefs[Keys.ACADEMIC_NOTES_JSON]?.let { raw ->
                    runCatching { hubJson.decodeFromString<List<AcademicNoteItem>>(raw) }.getOrNull()
                } ?: emptyList()
                val existingKeys = existingNotes.mapTo(HashSet()) { n ->
                    "${n.semesterId}|${n.title.trim().lowercase()}|${n.body.trim()}|${n.category}"
                }
                var nextId = (existingNotes.maxOfOrNull { it.id } ?: 0L) + 1L
                val mergedNotes = existingNotes.toMutableList()
                for (note in incoming.academicNotes) {
                    val mappedSemId = if (note.semesterId == 0L) 0L else (semesterIdMap[note.semesterId] ?: 0L)
                    val key = "$mappedSemId|${note.title.trim().lowercase()}|${note.body.trim()}|${note.category}"
                    if (existingKeys.add(key)) {
                        mergedNotes.add(note.copy(id = nextId++, semesterId = mappedSemId))
                    }
                }
                prefs[Keys.ACADEMIC_NOTES_JSON] = hubJson.encodeToString(mergedNotes)
            }

            if (incoming.academicTasks.isNotEmpty()) {
                val existingTasks = prefs[Keys.ACADEMIC_TASKS_JSON]?.let { raw ->
                    runCatching { hubJson.decodeFromString<List<AcademicTaskItem>>(raw) }.getOrNull()
                } ?: emptyList()
                val existingKeys = existingTasks.mapTo(HashSet()) { t ->
                    "${t.semesterId}|${t.title.trim().lowercase()}|${t.dueEpochDay}"
                }
                var nextId = (existingTasks.maxOfOrNull { it.id } ?: 0L) + 1L
                val mergedTasks = existingTasks.toMutableList()
                for (task in incoming.academicTasks) {
                    val mappedSemId = if (task.semesterId == 0L) 0L else (semesterIdMap[task.semesterId] ?: 0L)
                    val key = "$mappedSemId|${task.title.trim().lowercase()}|${task.dueEpochDay}"
                    if (existingKeys.add(key)) {
                        mergedTasks.add(task.copy(id = nextId++, semesterId = mappedSemId))
                    }
                }
                prefs[Keys.ACADEMIC_TASKS_JSON] = hubJson.encodeToString(mergedTasks)
            }

            if (incoming.academicMilestones.isNotEmpty()) {
                val existingMilestones = prefs[Keys.ACADEMIC_MILESTONES_JSON]?.let { raw ->
                    runCatching { hubJson.decodeFromString<List<AcademicMilestoneItem>>(raw) }.getOrNull()
                } ?: emptyList()
                val existingKeys = existingMilestones.mapTo(HashSet()) { m ->
                    "${m.year}|${m.title.trim().lowercase()}"
                }
                var nextId = (existingMilestones.maxOfOrNull { it.id } ?: 0L) + 1L
                val mergedMilestones = existingMilestones.toMutableList()
                for (milestone in incoming.academicMilestones) {
                    val key = "${milestone.year}|${milestone.title.trim().lowercase()}"
                    if (existingKeys.add(key)) {
                        mergedMilestones.add(milestone.copy(id = nextId++))
                    }
                }
                prefs[Keys.ACADEMIC_MILESTONES_JSON] = hubJson.encodeToString(mergedMilestones)
            }

            if (prefs[Keys.USER_NAME].isNullOrBlank() && incoming.userName.isNotBlank()) {
                prefs[Keys.USER_NAME] = incoming.userName.trim().take(40)
            }
            if (prefs[Keys.BIRTH_MONTH] == null && incoming.birthMonth != null && incoming.birthDay != null) {
                prefs[Keys.BIRTH_MONTH] = incoming.birthMonth.coerceIn(1, 12)
                prefs[Keys.BIRTH_DAY] = incoming.birthDay.coerceIn(1, 31)
            }
            if (incoming.weekendDaySwaps.isNotEmpty()) {
                val existingSwaps = prefs[Keys.WEEKEND_DAY_SWAPS_JSON]?.let { raw ->
                    runCatching { hubJson.decodeFromString<Map<Long, String>>(raw) }
                        .getOrDefault(emptyMap())
                }.orEmpty().toMutableMap()
                var changed = false
                for ((epochDay, dowName) in sanitizeWeekendDaySwaps(incoming.weekendDaySwaps)) {
                    if (epochDay !in existingSwaps) {
                        existingSwaps[epochDay] = dowName
                        changed = true
                    }
                }
                if (changed) {
                    prefs[Keys.WEEKEND_DAY_SWAPS_JSON] = hubJson.encodeToString(existingSwaps)
                }
            }
            if (incoming.courseGradingConfigs.isNotEmpty()) {
                val existingConfigs = prefs[Keys.COURSE_GRADING_CONFIGS_JSON]?.let { raw ->
                    runCatching { hubJson.decodeFromString<Map<Long, CourseGradingConfig>>(raw) }
                        .getOrDefault(emptyMap())
                }.orEmpty().toMutableMap()
                var changed = false
                for ((oldCourseId, cfg) in incoming.courseGradingConfigs) {
                    val mappedCourseId = if (courseIdMap.isEmpty()) oldCourseId else (courseIdMap[oldCourseId] ?: continue)
                    if (mappedCourseId !in existingConfigs) {
                        existingConfigs[mappedCourseId] = cfg
                        changed = true
                    }
                }
                if (changed) {
                    prefs[Keys.COURSE_GRADING_CONFIGS_JSON] = hubJson.encodeToString(existingConfigs)
                }
            }
            val incomingTargetCgpa = incoming.targetCgpa?.takeIf { v -> v.isFinite() && v in 0.0f..10.0f }
            if (prefs[Keys.TARGET_CGPA] == null && incomingTargetCgpa != null) {
                prefs[Keys.TARGET_CGPA] = incomingTargetCgpa
            }
        }
    }

    suspend fun setAutoBackupEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_BACKUP_ENABLED] = enabled }
    }

    suspend fun setAutoBackupIncludeMedia(includeMedia: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_BACKUP_INCLUDE_MEDIA] = includeMedia }
    }

    suspend fun setAutoBackupFolder(uriString: String?, displayName: String?, enable: Boolean) {
        context.dataStore.edit { prefs ->
            if (uriString == null) {
                prefs.remove(Keys.AUTO_BACKUP_FOLDER_URI)
                prefs.remove(Keys.AUTO_BACKUP_FOLDER_NAME)
                prefs[Keys.AUTO_BACKUP_ENABLED] = false
            } else {
                prefs[Keys.AUTO_BACKUP_FOLDER_URI] = uriString
                prefs[Keys.AUTO_BACKUP_FOLDER_NAME] = displayName ?: "Selected Folder"
                prefs[Keys.AUTO_BACKUP_ENABLED] = enable
            }
        }
    }

    suspend fun setLastAutoBackupTimestamp(epochMillis: Long) {
        context.dataStore.edit { it[Keys.LAST_AUTO_BACKUP_TS] = epochMillis }
    }
}
