package com.unideck.app

import com.unideck.app.data.local.AttendanceStatus
import com.unideck.app.data.local.ComponentType
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.domain.AttendanceHealth
import com.unideck.app.domain.AttendanceStats
import com.unideck.app.notifications.ClassNotificationFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClassNotificationFormatterTest {

    @Test
    fun `formatSubText formats start time and optional room without Mark attendance prefix`() {
        assertEquals(
            "14:30",
            ClassNotificationFormatter.formatSubText(
                startTime = 14 * 60 + 30,
                use24Hour = true,
                fallbackTimeWindow = "14:30 – 15:30",
                room = "Room TBA"
            )
        )
        assertEquals(
            "14:30 • Lab-2",
            ClassNotificationFormatter.formatSubText(
                startTime = 14 * 60 + 30,
                use24Hour = true,
                fallbackTimeWindow = "14:30 – 16:30",
                room = "Lab-2"
            )
        )
    }

    @Test
    fun `formatShortTitle reuses short name and avoids duplicate Lab suffix`() {
        assertEquals(
            "CS-II Lab",
            ClassNotificationFormatter.formatShortTitle(
                shortName = "CS-II",
                courseName = "Communication Skills - II",
                courseCode = "HS201",
                component = ComponentType.LAB
            )
        )
        assertEquals(
            "DBMS Lab",
            ClassNotificationFormatter.formatShortTitle(
                shortName = "DBMS Lab",
                courseName = "Database Management Systems",
                courseCode = "CS301",
                component = ComponentType.LAB
            )
        )
        assertEquals(
            "DBMS",
            ClassNotificationFormatter.formatShortTitle(
                shortName = "DBMS",
                courseName = "Database Management Systems",
                courseCode = "CS301",
                component = ComponentType.LECTURE
            )
        )
    }

    @Test
    fun `formatStatusLine formats buffer, zero-buffer, and below-target states`() {
        val safeStats = AcademicCalculator.computeAttendanceStats(
            logs = emptyList(),
            thresholdPercent = 75,
            initialAttended = 16,
            initialTotal = 17
        ) // 94.1% -> 94.1%, safeBunks = 4
        assertTrue(safeStats.safeBunks > 0)
        assertEquals("94.1% • Can miss ${safeStats.safeBunks}", ClassNotificationFormatter.formatStatusLine(safeStats, 75))

        val zeroBufferStats = AttendanceStats(
            present = 22,
            absent = 7,
            cancelled = 0,
            totalCounted = 29,
            percentage = 75.4,
            health = AttendanceHealth.MARGIN,
            safeBunks = 0,
            classesNeeded = 0,
            statusHint = ""
        )
        assertEquals("75.4% • 0 safe skips left", ClassNotificationFormatter.formatStatusLine(zeroBufferStats, 75))

        val dangerStats = AttendanceStats(
            present = 11,
            absent = 4,
            cancelled = 0,
            totalCounted = 15,
            percentage = 73.0,
            health = AttendanceHealth.DANGER,
            safeBunks = 0,
            classesNeeded = 4,
            statusHint = ""
        )
        assertEquals("73% • Attend next 4", ClassNotificationFormatter.formatStatusLine(dangerStats, 75))
    }

    @Test
    fun `buildNotificationContent puts full details only in bigText and formatMarkedSummary formats confirmation`() {
        val stats = AttendanceStats(
            present = 19,
            absent = 1,
            cancelled = 0,
            totalCounted = 20,
            percentage = 95.0,
            health = AttendanceHealth.SAFE,
            safeBunks = 5,
            classesNeeded = 0,
            statusHint = ""
        )
        val content = ClassNotificationFormatter.buildNotificationContent(
            shortName = "CS-II",
            courseName = "Communication Skills - II",
            courseCode = "HS201",
            component = ComponentType.LAB,
            professor = "Dr. Meera Deshmukh",
            startTime = 14 * 60 + 30,
            use24Hour = true,
            timeWindow = "14:30 – 16:30",
            room = "Lab-2",
            stats = stats,
            targetPercent = 75
        )

        assertEquals("14:30 • Lab-2", content.subText)
        assertEquals("CS-II Lab", content.title)
        assertEquals("95% • Can miss 5", content.contentText)
        assertFalse(content.title.contains("Dr. Meera Deshmukh"))
        assertTrue(content.bigText.contains("Communication Skills - II"))
        assertTrue(content.bigText.contains("Dr. Meera Deshmukh"))
        assertTrue(content.bigText.contains("14:30 – 16:30"))

        assertEquals(
            "Marked Present • 95% (Can miss 5)",
            ClassNotificationFormatter.formatMarkedSummary(AttendanceStatus.PRESENT, stats, 75)
        )
    }
}
