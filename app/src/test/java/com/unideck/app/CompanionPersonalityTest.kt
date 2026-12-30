package com.unideck.app

import com.unideck.app.ui.components.CompanionAngerStage
import com.unideck.app.ui.components.CompanionPersonalityCatalog
import com.unideck.app.ui.components.CompanionSessionState
import com.unideck.app.ui.components.CompanionSituation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CompanionPersonalityTest {

    @Test
    fun `session state follows 1-6 playful 7 annoyed 8 furious 9 pout and apology forgive`() {
        val state = CompanionSessionState()
        val species = "penguin"

        assertEquals(CompanionAngerStage.CALM, state.stageFor(species))

        // Taps 1..6 stay CALM (playful phase)
        for (i in 1..6) {
            val snap = state.registerPoke(species, i * 300L)
            assertEquals("tap $i should stay CALM", CompanionAngerStage.CALM, snap.stage)
            assertEquals(i, snap.tapCount)
        }

        // Tap 7 -> ANNOYED_FIRST
        assertEquals(CompanionAngerStage.ANNOYED_FIRST, state.registerPoke(species, 2_100L).stage)

        // Tap 8 -> FURIOUS_SECOND
        assertEquals(CompanionAngerStage.FURIOUS_SECOND, state.registerPoke(species, 2_400L).stage)

        // Tap 9 -> POUTING (never permanent departure)
        val pout = state.registerPoke(species, 2_700L)
        assertEquals(CompanionAngerStage.POUTING, pout.stage)

        // Stray rapid tap within 400ms settle guard is ignored
        assertEquals(CompanionAngerStage.POUTING, state.registerPoke(species, 2_950L).stage)

        // Tap after 400ms triggers APOLOGY_FORGIVE
        assertEquals(CompanionAngerStage.APOLOGY_FORGIVE, state.registerPoke(species, 3_200L).stage)

        // Calming back completes reset
        val calmed = state.calmDown(species)
        assertEquals(CompanionAngerStage.CALM, calmed.stage)
        assertEquals(0, calmed.tapCount)
    }

    @Test
    fun `anger and pout stages override break holiday and exam dialogue lines`() {
        val breakLine = CompanionPersonalityCatalog.resolveDialogue(
            speciesKey = "cat",
            situation = CompanionSituation.SEMESTER_BREAK,
            angerStage = CompanionAngerStage.CALM
        )
        val anger1 = CompanionPersonalityCatalog.resolveDialogue(
            speciesKey = "cat",
            situation = CompanionSituation.SEMESTER_BREAK,
            angerStage = CompanionAngerStage.ANNOYED_FIRST
        )
        val anger2 = CompanionPersonalityCatalog.resolveDialogue(
            speciesKey = "cat",
            situation = CompanionSituation.SEMESTER_BREAK,
            angerStage = CompanionAngerStage.FURIOUS_SECOND
        )
        val pout = CompanionPersonalityCatalog.resolveDialogue(
            speciesKey = "cat",
            situation = CompanionSituation.SEMESTER_BREAK,
            angerStage = CompanionAngerStage.POUTING
        )
        val forgive = CompanionPersonalityCatalog.resolveDialogue(
            speciesKey = "cat",
            situation = CompanionSituation.SEMESTER_BREAK,
            angerStage = CompanionAngerStage.APOLOGY_FORGIVE
        )

        assertNotEquals(breakLine, anger1)
        assertNotEquals(breakLine, anger2)
        assertNotEquals(anger1, anger2)
        assertNotEquals(anger2, pout)
        assertNotEquals(pout, forgive)
        assertEquals(CompanionPersonalityCatalog.forSpecies("cat").poutLine, pout)
        assertEquals(CompanionPersonalityCatalog.forSpecies("cat").forgiveLine, forgive)
    }

    @Test
    fun `all 24 companion keys and legacy aliases resolve with ascii hyphens and pout copy`() {
        val expectedKeys = listOf(
            "penguin", "cat", "fox", "rabbit", "panda", "platypus",
            "amur_leopard", "axolotl", "kakapo", "javan_rhino", "vaquita",
            "pangolin", "philippine_eagle", "slow_loris", "red_panda",
            "tree_kangaroo", "pika", "sea_otter", "quokka", "snow_leopard",
            "kiwi", "saiga", "fennec_fox", "manul"
        )
        assertEquals(24, CompanionPersonalityCatalog.allKnownKeys.size)
        expectedKeys.forEach { key ->
            val p = CompanionPersonalityCatalog.forSpecies(key)
            assertEquals(key, p.key)
            assertTrue("$key normalLines", p.normalLines.isNotEmpty())
            assertTrue("$key breakLines", p.breakLines.isNotEmpty())
            assertTrue("$key lowAttendanceLines", p.lowAttendanceLines.isNotEmpty())
            assertTrue("$key safeAttendanceLines", p.safeAttendanceLines.isNotEmpty())
            assertTrue("$key examLines", p.examLines.isNotEmpty())
            assertTrue("$key lateNightLines", p.lateNightLines.isNotEmpty())
            assertTrue("$key firstAngerLines", p.firstAngerLines.size >= 2)
            assertTrue("$key secondAngerLines", p.secondAngerLines.size >= 2)
            assertTrue("$key poutLine", p.poutLine.isNotBlank())
            assertTrue("$key forgiveLine", p.forgiveLine.isNotBlank())
            val allText = (
                p.normalLines + p.breakLines + p.lowAttendanceLines +
                    p.safeAttendanceLines + p.examLines + p.lateNightLines +
                    p.firstAngerLines + p.secondAngerLines + listOf(p.poutLine, p.forgiveLine)
                ).joinToString(" ")
            assertFalse("$key must not contain em dash", allText.contains("\u2014"))
            assertFalse("$key must not contain en dash", allText.contains("\u2013"))
            assertFalse("$key must not contain restart UniDeck", allText.contains("restart UniDeck", ignoreCase = true))
        }

        // Fox has cozy Semester Break copy
        assertTrue(
            CompanionPersonalityCatalog.forSpecies("fox").breakLines.any {
                it.contains("Holiday break!", ignoreCase = true)
            }
        )

        // Legacy alias fallbacks map cleanly to character-matched archetypes
        assertEquals("cat", CompanionPersonalityCatalog.resolveKey("kitty"))
        assertEquals("fox", CompanionPersonalityCatalog.resolveKey("doggo"))
        assertEquals("slow_loris", CompanionPersonalityCatalog.resolveKey("snow_lorris"))
        assertEquals("kiwi", CompanionPersonalityCatalog.resolveKey("owl"))
        assertEquals("rabbit", CompanionPersonalityCatalog.resolveKey("unknown_legacy"))
    }

    @Test
    fun `situation resolver respects priority across academic contexts`() {
        assertEquals(
            CompanionSituation.UPCOMING_EXAM,
            CompanionPersonalityCatalog.resolveSituation(
                isBreakOrHoliday = true,
                isExamDay = true,
                hasUpcomingExam = true,
                lowCoursesCount = 2,
                totalCountedClasses = 20,
                hourOfDay = 23
            )
        )
        assertEquals(
            CompanionSituation.SEMESTER_BREAK,
            CompanionPersonalityCatalog.resolveSituation(
                isBreakOrHoliday = true,
                isExamDay = false,
                hasUpcomingExam = true,
                lowCoursesCount = 2,
                totalCountedClasses = 20,
                hourOfDay = 14
            )
        )
        assertEquals(
            CompanionSituation.LOW_ATTENDANCE,
            CompanionPersonalityCatalog.resolveSituation(
                isBreakOrHoliday = false,
                isExamDay = false,
                hasUpcomingExam = true,
                lowCoursesCount = 1,
                totalCountedClasses = 15,
                hourOfDay = 14
            )
        )
        assertEquals(
            CompanionSituation.LATE_NIGHT_STUDY,
            CompanionPersonalityCatalog.resolveSituation(
                isBreakOrHoliday = false,
                isExamDay = false,
                hasUpcomingExam = false,
                lowCoursesCount = 0,
                totalCountedClasses = 15,
                hourOfDay = 23
            )
        )
        assertEquals(
            CompanionSituation.SAFE_ATTENDANCE,
            CompanionPersonalityCatalog.resolveSituation(
                isBreakOrHoliday = false,
                isExamDay = false,
                hasUpcomingExam = false,
                lowCoursesCount = 0,
                totalCountedClasses = 15,
                hourOfDay = 12
            )
        )
        assertEquals(
            CompanionSituation.NORMAL_DAY,
            CompanionPersonalityCatalog.resolveSituation(
                isBreakOrHoliday = false,
                isExamDay = false,
                hasUpcomingExam = false,
                lowCoursesCount = 0,
                totalCountedClasses = 0,
                hourOfDay = 12
            )
        )
    }
}
