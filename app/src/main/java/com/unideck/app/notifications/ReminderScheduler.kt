package com.unideck.app.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.unideck.app.MainActivity
import com.unideck.app.R
import com.unideck.app.data.local.ClassScheduleEntity
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.ExamDateEntity
import com.unideck.app.data.local.SemesterEntity
import com.unideck.app.data.local.UniDeckDatabase
import com.unideck.app.data.local.isDateWithinSemester
import com.unideck.app.data.local.isExamEpochDay
import com.unideck.app.data.local.resolveLiveSemester
import com.unideck.app.data.prefs.UserPreferencesRepository
import com.unideck.app.data.prefs.effectiveDayOfWeek
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.domain.PercentageFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

data class ScheduledReminderTarget(
    val occurrenceKey: String,
    val epochDay: Long,
    val triggerMillis: Long,
    val classStartMillis: Long,
    val classEndMillis: Long,
    val schedule: ClassScheduleEntity,
    val course: CourseEntity
)

object ReminderScheduler {
    const val CHANNEL_CLASS_REMINDERS = "class_reminders"
    const val CHANNEL_ATTENDANCE_ALERTS = "attendance_alerts"
    const val GROUP_ATTENDANCE_REMINDERS = "com.unideck.app.ATTENDANCE_REMINDERS"
    private const val LEGACY_CHANNEL_LIVE_CLASS = "live_ongoing_class"
    private const val LEGACY_CHANNEL_BIRTHDAY_WISHES = "birthday_wishes"

    const val EXTRA_SUBJECT = "extra_subject"
    const val EXTRA_COURSE_ID = "extra_course_id"
    const val EXTRA_COURSE_NAME = "extra_course_name"
    const val EXTRA_EPOCH_DAY = "extra_epoch_day"
    const val EXTRA_SLOT_ID = "extra_slot_id"
    const val EXTRA_START_TIME = "extra_start_time"
    const val EXTRA_END_TIME = "extra_end_time"
    const val EXTRA_STATUS = "extra_status"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_TIME = "extra_time"
    const val EXTRA_ROOM = "extra_room"
    const val EXTRA_PROFESSOR = "extra_professor"
    const val EXTRA_COMPONENT = "extra_component"
    const val EXTRA_OCCURRENCE_KEY = "extra_occurrence_key"
    const val EXTRA_TRIGGER_MILLIS = "extra_trigger_millis"
    const val EXTRA_CLASS_START_MILLIS = "extra_class_start_millis"
    const val EXTRA_CLASS_END_MILLIS = "extra_class_end_millis"
    const val EXTRA_IS_TEST_REMINDER = "extra_is_test_reminder"
    const val EXTRA_IS_DEADLINE_REMINDER = "extra_is_deadline_reminder"

    private const val ALARM_REQUEST_CODE = 4041
    private const val ALARM_SHOW_REQUEST_CODE = 4042
    private const val TEST_ALARM_REQUEST_CODE = 4049
    private const val TEST_ALARM_SHOW_REQUEST_CODE = 4051
    internal const val TEST_NOTIFICATION_ID = 4050
    private const val DEADLINE_ALARM_REQUEST_CODE = 4061
    private const val DEADLINE_ALARM_SHOW_REQUEST_CODE = 4062
    internal const val DEADLINE_NOTIFICATION_ID = 4063
    internal const val ATTENDANCE_SUMMARY_NOTIFICATION_ID = 4090
    private const val LIVE_CLASS_NOTIFICATION_ID = 4099
    private const val LEGACY_BIRTHDAY_ALARM_REQUEST_CODE = 4201
    private const val LEGACY_BIRTHDAY_NOTIFICATION_ID = 4202
    private const val REMINDER_STATE_PREFS = "unideck_reminder_state"
    private const val KEY_LAST_FIRED_KEY = "last_fired_occurrence_key"
    private const val KEY_LAST_FIRED_TRIGGER_MS = "last_fired_trigger_millis"
    private const val EARLY_FIRE_TOLERANCE_MILLIS = 10_000L
    private const val MAX_LATE_DELIVERY_MILLIS = 3 * 60_000L
    private const val DEDUP_WINDOW_MILLIS = 120_000L

    private val scheduleMutex = Mutex()

    fun createNotificationChannels(context: Context) {
        val appContext = context.applicationContext
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val classChannel = NotificationChannel(
            CHANNEL_CLASS_REMINDERS,
            appContext.getString(R.string.channel_class_reminders_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = appContext.getString(R.string.channel_class_reminders_desc)
            enableVibration(true)
        }

        val attendanceChannel = NotificationChannel(
            CHANNEL_ATTENDANCE_ALERTS,
            appContext.getString(R.string.channel_attendance_alerts_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = appContext.getString(R.string.channel_attendance_alerts_desc)
        }

        manager.createNotificationChannel(classChannel)
        manager.createNotificationChannel(attendanceChannel)

        // Ensure legacy sticky/ongoing live-class notification and channel are always removed.
        runCatching { manager.cancel(LIVE_CLASS_NOTIFICATION_ID) }
        runCatching { manager.deleteNotificationChannel(LEGACY_CHANNEL_LIVE_CLASS) }

        // Ensure removed 12:01 AM birthday wish notification, alarm, and channel are deleted on existing installs.
        runCatching { manager.cancel(LEGACY_BIRTHDAY_NOTIFICATION_ID) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { manager.deleteNotificationChannel(LEGACY_CHANNEL_BIRTHDAY_WISHES) }
        }
        cancelLegacyBirthdayAlarm(appContext)
    }

    private fun cancelLegacyBirthdayAlarm(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val legacyIntent = Intent().setClassName(
            appContext.packageName,
            "com.unideck.app.notifications.BirthdayNotificationReceiver"
        )
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            LEGACY_BIRTHDAY_ALARM_REQUEST_CODE,
            legacyIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            runCatching { alarmManager.cancel(pendingIntent) }
            runCatching { pendingIntent.cancel() }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            alarmManager?.canScheduleExactAlarms() == true
        } else {
            true
        }
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        return powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true
    }

    /**
     * Cancels any legacy sticky/ongoing live-class system notification and removes its channel.
     */
    fun cancelLiveOngoingClassNotification(context: Context) {
        val appContext = context.applicationContext
        runCatching {
            NotificationManagerCompat.from(appContext).cancel(LIVE_CLASS_NOTIFICATION_ID)
        }
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        runCatching {
            manager?.cancel(LIVE_CLASS_NOTIFICATION_ID)
            manager?.deleteNotificationChannel(LEGACY_CHANNEL_LIVE_CLASS)
        }
    }

    internal fun markOccurrenceFired(
        context: Context,
        occurrenceKey: String,
        triggerMillis: Long
    ) {
        runCatching {
            context.applicationContext
                .getSharedPreferences(REMINDER_STATE_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LAST_FIRED_KEY, occurrenceKey)
                .putLong(KEY_LAST_FIRED_TRIGGER_MS, triggerMillis)
                .commit()
        }
    }

    internal fun isOccurrenceRecentlyFired(
        context: Context,
        occurrenceKey: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val prefs = context.applicationContext
            .getSharedPreferences(REMINDER_STATE_PREFS, Context.MODE_PRIVATE)
        val lastKey = prefs.getString(KEY_LAST_FIRED_KEY, null) ?: return false
        if (lastKey != occurrenceKey) return false
        val lastTrigger = prefs.getLong(KEY_LAST_FIRED_TRIGGER_MS, 0L)
        return nowMillis in (lastTrigger - EARLY_FIRE_TOLERANCE_MILLIS)..(lastTrigger + DEDUP_WINDOW_MILLIS)
    }

    private fun getRecentlyFiredOccurrenceKey(
        context: Context,
        nowMillis: Long
    ): String? {
        val prefs = context.applicationContext
            .getSharedPreferences(REMINDER_STATE_PREFS, Context.MODE_PRIVATE)
        val lastKey = prefs.getString(KEY_LAST_FIRED_KEY, null) ?: return null
        val lastTrigger = prefs.getLong(KEY_LAST_FIRED_TRIGGER_MS, 0L)
        return if (nowMillis in (lastTrigger - EARLY_FIRE_TOLERANCE_MILLIS)..(lastTrigger + DEDUP_WINDOW_MILLIS)) {
            lastKey
        } else {
            null
        }
    }

    internal fun notificationIdForOccurrence(occurrenceKey: String?): Int {
        if (occurrenceKey.isNullOrBlank()) {
            return (System.currentTimeMillis() % Int.MAX_VALUE).toInt().coerceAtLeast(100_000)
        }
        return 100_000 + (occurrenceKey.hashCode() and 0x0FFFFFFF)
    }

    internal fun notificationIdForClass(
        courseId: Long,
        epochDay: Long,
        slotId: Long,
        startTime: Int
    ): Int {
        val key = "${courseId}_${epochDay}_${slotId}_${startTime}"
        return 100_000 + (key.hashCode() and 0x0FFFFFFF)
    }

    internal fun cancelActiveClassNotifications(
        context: Context,
        courseId: Long,
        epochDay: Long
    ) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        runCatching {
            nm.activeNotifications.forEach { sbn ->
                if (sbn.id == ATTENDANCE_SUMMARY_NOTIFICATION_ID) return@forEach
                if (sbn.notification.group != GROUP_ATTENDANCE_REMINDERS) return@forEach
                val extras = sbn.notification.extras
                val notifCourseId = extras?.getLong(EXTRA_COURSE_ID, -1L) ?: -1L
                val notifEpochDay = extras?.getLong(EXTRA_EPOCH_DAY, -1L) ?: -1L
                if (notifCourseId == courseId && (epochDay < 0L || notifEpochDay == epochDay)) {
                    nm.cancel(sbn.id)
                }
            }
        }
        cancelSummaryIfNoChildren(context)
    }

    internal fun cancelSummaryIfNoChildren(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val remainingChildren = runCatching {
            nm.activeNotifications.count { sbn ->
                sbn.id != ATTENDANCE_SUMMARY_NOTIFICATION_ID &&
                    sbn.notification.group == GROUP_ATTENDANCE_REMINDERS
            }
        }.getOrDefault(0)
        if (remainingChildren == 0) {
            runCatching { nm.cancel(ATTENDANCE_SUMMARY_NOTIFICATION_ID) }
        }
    }

    internal fun formatReminderDetailLine(
        time: String,
        room: String?,
        professor: String?
    ): String {
        val cleanTime = time.trim()
        val cleanRoom = room?.trim()?.takeIf {
            it.isNotEmpty() && !it.equals("Room TBA", ignoreCase = true)
        }
        val cleanProfessor = professor?.trim()?.takeIf {
            it.isNotEmpty() && !it.equals("Instructor TBA", ignoreCase = true)
        }
        return buildString {
            if (cleanTime.isNotEmpty()) append(cleanTime)
            if (cleanRoom != null) {
                if (isNotEmpty()) append(" • ")
                append(cleanRoom)
            }
            if (cleanProfessor != null) {
                if (isNotEmpty()) append(" • ")
                append(cleanProfessor)
            }
        }
    }

    internal fun shouldFireReminder(
        triggerMillis: Long,
        classStartMillis: Long,
        classEndMillis: Long,
        nowMillis: Long,
        alreadyFired: Boolean
    ): Boolean {
        if (alreadyFired) return false
        if (triggerMillis <= 0L || classStartMillis <= 0L) return false
        if (classEndMillis > 0L && nowMillis >= classEndMillis) return false
        // Never fire at class start time (T+0) or while the class is already underway.
        if (nowMillis >= classStartMillis) return false
        // Ignore premature firing outside early-fire tolerance.
        if (nowMillis < triggerMillis - EARLY_FIRE_TOLERANCE_MILLIS) return false
        // Ignore stale/delayed triggers delivered near T+0 after Doze/inexact deferral.
        val leadMillis = (classStartMillis - triggerMillis).coerceAtLeast(0L)
        val maxLateMillis = if (leadMillis > 0L) {
            minOf(MAX_LATE_DELIVERY_MILLIS, (leadMillis / 2L).coerceAtLeast(30_000L))
        } else {
            30_000L
        }
        return nowMillis <= triggerMillis + maxLateMillis
    }

    suspend fun scheduleNextReminder(
        context: Context,
        excludeOccurrenceKey: String? = null
    ) = withContext(Dispatchers.IO) {
        scheduleMutex.withLock {
            val appContext = context.applicationContext
            cancelLiveOngoingClassNotification(appContext)

            val prefs = UserPreferencesRepository(appContext).getPreferencesSync()
            val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager

            cancelExistingReminder(appContext, alarmManager)

            val leadMinutes = prefs.reminderLeadMinutes
            if (leadMinutes <= 0) return@withLock

            val dao = UniDeckDatabase.getInstance(appContext).uniDeckDao()
            val currentSem = dao.getAllSemestersSync().resolveLiveSemester() ?: return@withLock
            if (currentSem.id in prefs.completedSemesterIds) return@withLock

            val schedules = dao.getSchedulesBySemesterSync(currentSem.id)
            if (schedules.isEmpty()) return@withLock

            val coursesById = dao.getCoursesBySemesterSync(currentSem.id).associateBy { it.id }
            val examDates = dao.getExamDatesBySemesterSync(currentSem.id)
            val holidayEpochDays = dao.getAllHolidaysSync()
                .asSequence()
                .mapTo(HashSet()) { it.dateEpochDay }
            val nowMillis = System.currentTimeMillis()

            val excludedKeys = buildSet {
                excludeOccurrenceKey?.let { add(it) }
                getRecentlyFiredOccurrenceKey(appContext, nowMillis)?.let { add(it) }
            }

            scheduleNextDeadlineReminder(
                context = appContext,
                alarmManager = alarmManager,
                examDates = examDates,
                nowMillis = nowMillis
            )

            val next = computeNextReminderOccurrence(
                semester = currentSem,
                schedules = schedules,
                coursesById = coursesById,
                examDates = examDates,
                leadMinutes = leadMinutes,
                nowMillis = nowMillis,
                excludedOccurrenceKeys = excludedKeys,
                completedSemesterIds = prefs.completedSemesterIds,
                holidayEpochDays = holidayEpochDays,
                weekendDaySwaps = prefs.weekendDaySwaps
            ) ?: return@withLock

            val schedule = next.schedule
            val course = next.course
            val timeText = "${AcademicCalculator.formatMinutes(schedule.startTime, prefs.use24HourFormat)} – " +
                AcademicCalculator.formatMinutes(schedule.endTime, prefs.use24HourFormat)
            val subjectText = if (course.code.isNotBlank()) {
                "${course.code} • ${course.name}"
            } else {
                course.name
            }

            val intent = Intent(appContext, ClassReminderReceiver::class.java).apply {
                putExtra(EXTRA_SUBJECT, subjectText)
                putExtra(EXTRA_COURSE_ID, course.id)
                putExtra(EXTRA_COURSE_NAME, course.name)
                putExtra(EXTRA_EPOCH_DAY, next.epochDay)
                putExtra(EXTRA_SLOT_ID, schedule.id)
                putExtra(EXTRA_START_TIME, schedule.startTime)
                putExtra(EXTRA_END_TIME, schedule.endTime)
                putExtra(EXTRA_TIME, timeText)
                putExtra(EXTRA_ROOM, schedule.roomNumber.trim())
                putExtra(EXTRA_PROFESSOR, course.professorName.trim())
                putExtra(EXTRA_COMPONENT, schedule.componentType)
                putExtra(EXTRA_OCCURRENCE_KEY, next.occurrenceKey)
                putExtra(EXTRA_TRIGGER_MILLIS, next.triggerMillis)
                putExtra(EXTRA_CLASS_START_MILLIS, next.classStartMillis)
                putExtra(EXTRA_CLASS_END_MILLIS, next.classEndMillis)
            }

            val pendingIntent = PendingIntent.getBroadcast(
                appContext,
                ALARM_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            scheduleAlarmReliable(
                context = appContext,
                alarmManager = alarmManager,
                triggerMillis = next.triggerMillis,
                pendingIntent = pendingIntent,
                showRequestCode = ALARM_SHOW_REQUEST_CODE
            )
        }
    }

    fun scheduleTestReminderIn10Seconds(context: Context): Long {
        val appContext = context.applicationContext
        createNotificationChannels(appContext)
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // Cancel any prior test alarm before scheduling a fresh 10-second trigger.
        val cancelIntent = Intent(appContext, ClassReminderReceiver::class.java)
        val existing = PendingIntent.getBroadcast(
            appContext,
            TEST_ALARM_REQUEST_CODE,
            cancelIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existing != null) {
            runCatching { alarmManager.cancel(existing) }
            runCatching { existing.cancel() }
        }

        val triggerMillis = System.currentTimeMillis() + 10_000L
        val testIntent = Intent(appContext, ClassReminderReceiver::class.java).apply {
            putExtra(EXTRA_IS_TEST_REMINDER, true)
            putExtra(EXTRA_SUBJECT, "UniDeck Test Reminder")
            putExtra(EXTRA_TIME, "10s diagnostic alert")
            putExtra(EXTRA_ROOM, "")
            putExtra(EXTRA_PROFESSOR, "")
            putExtra(EXTRA_COMPONENT, "TEST")
            putExtra(EXTRA_TRIGGER_MILLIS, triggerMillis)
            putExtra(EXTRA_CLASS_START_MILLIS, triggerMillis + 10 * 60_000L)
            putExtra(EXTRA_CLASS_END_MILLIS, triggerMillis + 70 * 60_000L)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            TEST_ALARM_REQUEST_CODE,
            testIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleAlarmReliable(
            context = appContext,
            alarmManager = alarmManager,
            triggerMillis = triggerMillis,
            pendingIntent = pendingIntent,
            showRequestCode = TEST_ALARM_SHOW_REQUEST_CODE
        )
        return triggerMillis
    }

    internal fun scheduleAlarmReliable(
        context: Context,
        alarmManager: AlarmManager,
        triggerMillis: Long,
        pendingIntent: PendingIntent,
        showRequestCode: Int,
        canScheduleExact: Boolean = canScheduleExactAlarms(context)
    ) {
        if (canScheduleExact) {
            val showIntent = PendingIntent.getActivity(
                context,
                showRequestCode,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            try {
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerMillis, showIntent),
                    pendingIntent
                )
            } catch (_: SecurityException) {
                scheduleInexactFallback(alarmManager, triggerMillis, pendingIntent)
            } catch (_: Throwable) {
                try {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerMillis,
                        pendingIntent
                    )
                } catch (_: SecurityException) {
                    scheduleInexactFallback(alarmManager, triggerMillis, pendingIntent)
                } catch (_: Throwable) {
                    scheduleInexactFallback(alarmManager, triggerMillis, pendingIntent)
                }
            }
        } else {
            scheduleInexactFallback(alarmManager, triggerMillis, pendingIntent)
        }
    }

    private fun scheduleInexactFallback(
        alarmManager: AlarmManager,
        triggerMillis: Long,
        pendingIntent: PendingIntent
    ) {
        runCatching {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerMillis,
                pendingIntent
            )
        }
    }

    private fun scheduleNextDeadlineReminder(
        context: Context,
        alarmManager: AlarmManager,
        examDates: List<ExamDateEntity>,
        nowMillis: Long
    ) {
        val cancelIntent = Intent(context, ClassReminderReceiver::class.java)
        val existing = PendingIntent.getBroadcast(
            context,
            DEADLINE_ALARM_REQUEST_CODE,
            cancelIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existing != null) {
            runCatching { alarmManager.cancel(existing) }
            runCatching { existing.cancel() }
        }

        val zone = ZoneId.systemDefault()
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val todayEpoch = today.toEpochDay()

        val nearestExam = examDates
            .map { it to minOf(it.startDateEpochDay, it.endDateEpochDay) }
            .filter { (_, startEpoch) -> startEpoch >= todayEpoch }
            .minByOrNull { (_, startEpoch) -> startEpoch }
            ?: return

        val (exam, startEpoch) = nearestExam
        val alertDate = if (startEpoch > todayEpoch) {
            java.time.LocalDate.ofEpochDay(startEpoch - 1)
        } else {
            java.time.LocalDate.ofEpochDay(startEpoch)
        }
        val alertHour = if (startEpoch > todayEpoch) 8 else 7
        val triggerMillis = LocalDateTime.of(alertDate, LocalTime.of(alertHour, 0))
            .atZone(zone)
            .toInstant()
            .toEpochMilli()
        if (triggerMillis <= nowMillis) return

        val examTitle = exam.label.ifBlank { exam.examType.displayLabel }
        val subtitle = if (startEpoch > todayEpoch) {
            "Tomorrow • ${exam.examType.shortLabel}"
        } else {
            "Today • ${exam.examType.shortLabel}"
        }
        val intent = Intent(context, ClassReminderReceiver::class.java).apply {
            putExtra(EXTRA_IS_DEADLINE_REMINDER, true)
            putExtra(EXTRA_SUBJECT, "Upcoming Exam: $examTitle")
            putExtra(EXTRA_TIME, subtitle)
            putExtra(EXTRA_ROOM, "")
            putExtra(EXTRA_PROFESSOR, "")
            putExtra(EXTRA_COMPONENT, "EXAM")
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            DEADLINE_ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleAlarmReliable(
            context = context,
            alarmManager = alarmManager,
            triggerMillis = triggerMillis,
            pendingIntent = pendingIntent,
            showRequestCode = DEADLINE_ALARM_SHOW_REQUEST_CODE
        )
    }

    private fun cancelExistingReminder(context: Context, alarmManager: AlarmManager) {
        val intent = Intent(context, ClassReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    /**
     * Computes the earliest future reminder occurrence at exact `classStartMillis - leadMinutes * 60_000L`.
     * Never clamps past triggers to `nowMillis` or shifts them to class start time (`T+0`).
     */
    internal fun computeNextReminderOccurrence(
        semester: SemesterEntity,
        schedules: List<ClassScheduleEntity>,
        coursesById: Map<Long, CourseEntity>,
        examDates: List<ExamDateEntity>,
        leadMinutes: Int,
        nowMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
        excludedOccurrenceKeys: Set<String> = emptySet(),
        completedSemesterIds: Set<Long> = emptySet(),
        holidayEpochDays: Set<Long> = emptySet(),
        weekendDaySwaps: Map<Long, String> = emptyMap()
    ): ScheduledReminderTarget? {
        if (leadMinutes <= 0 || semester.id in completedSemesterIds || schedules.isEmpty()) {
            return null
        }

        val nowDateTime = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDateTime()
        val today = nowDateTime.toLocalDate()
        val todayEpoch = today.toEpochDay()
        if (semester.endDateEpochDay != null && todayEpoch > semester.endDateEpochDay) {
            return null
        }

        val leadMillis = leadMinutes.toLong() * 60_000L
        val startOffset = ((semester.startDateEpochDay ?: todayEpoch) - todayEpoch)
            .coerceIn(0L, 90L)
            .toInt()
        val windowDays = if (examDates.isEmpty() && holidayEpochDays.isEmpty() && weekendDaySwaps.isEmpty()) 7 else 30
        var best: ScheduledReminderTarget? = null

        for (dayOffset in startOffset..(startOffset + windowDays)) {
            val date = today.plusDays(dayOffset.toLong())
            val epochDay = date.toEpochDay()
            if (!semester.isDateWithinSemester(epochDay)) continue
            if (epochDay in holidayEpochDays) continue
            if (examDates.isExamEpochDay(epochDay)) continue

            val isoDay = weekendDaySwaps.effectiveDayOfWeek(epochDay).value
            for (slot in schedules) {
                if (slot.dayOfWeek != isoDay) continue
                if (slot.startTime !in 0 until 1440) continue
                val course = coursesById[slot.courseId] ?: continue

                val startTime = LocalTime.of(slot.startTime / 60, slot.startTime % 60)
                val classStartMillis = LocalDateTime.of(date, startTime)
                    .atZone(zone)
                    .toInstant()
                    .toEpochMilli()
                val classEndMillis = if (slot.endTime in (slot.startTime + 1)..1440) {
                    val endDateTime = if (slot.endTime == 1440) {
                        LocalDateTime.of(date.plusDays(1), LocalTime.MIDNIGHT)
                    } else {
                        LocalDateTime.of(date, LocalTime.of(slot.endTime / 60, slot.endTime % 60))
                    }
                    endDateTime.atZone(zone).toInstant().toEpochMilli()
                } else {
                    classStartMillis + 60L * 60_000L
                }

                val triggerMillis = classStartMillis - leadMillis
                if (triggerMillis <= nowMillis) continue

                val occurrenceKey = "${slot.id}_${epochDay}_${triggerMillis}"
                if (occurrenceKey in excludedOccurrenceKeys) continue

                val candidate = ScheduledReminderTarget(
                    occurrenceKey = occurrenceKey,
                    epochDay = epochDay,
                    triggerMillis = triggerMillis,
                    classStartMillis = classStartMillis,
                    classEndMillis = classEndMillis,
                    schedule = slot,
                    course = course
                )

                val currentBest = best
                if (currentBest == null ||
                    candidate.triggerMillis < currentBest.triggerMillis ||
                    (candidate.triggerMillis == currentBest.triggerMillis &&
                        (candidate.classStartMillis < currentBest.classStartMillis ||
                            (candidate.classStartMillis == currentBest.classStartMillis &&
                                candidate.schedule.id < currentBest.schedule.id)))
                ) {
                    best = candidate
                }
            }
        }
        return best
    }

    fun postLowAttendanceAlert(
        context: Context,
        courseCode: String,
        courseName: String,
        currentPercent: Double,
        threshold: Int,
        classesNeeded: Int
    ) {
        if (!hasNotificationPermission(context)) return
        createNotificationChannels(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            courseCode.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val formatted = PercentageFormatter.formatCourse(currentPercent)
        val notification = NotificationCompat.Builder(context, CHANNEL_ATTENDANCE_ALERTS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("$courseCode dropped to $formatted")
            .setContentText("$courseName is below $threshold%. Attend next $classesNeeded to recover.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(courseCode.hashCode(), notification)
        }
    }
}
