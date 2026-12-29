package com.unideck.app

import com.unideck.app.ui.components.COMPANION_GONE_HINT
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
    fun `state machine escalates calm to annoyed to furious to gone and stays gone`() {
        val state = CompanionSessionState()
        val species = "penguin"

        assertEquals(CompanionAngerStage.CALM, state.stageFor(species))

        // Rapid pokes 1 and 2 stay CALM
        assertEquals(CompanionAngerStage.CALM, state.registerPoke(species, 1_000L).stage)
        assertEquals(CompanionAngerStage.CALM, state.registerPoke(species, 1_300L).stage)

        // Rapid poke 3 triggers 1st anger stage
        assertEquals(CompanionAngerStage.ANNOYED_FIRST, state.registerPoke(species, 1_600L).stage)

        // Poke 4 stays in 1st anger (cycles line); poke 5 triggers 2nd anger
        assertEquals(CompanionAngerStage.ANNOYED_FIRST, state.registerPoke(species, 2_000L).stage)
        assertEquals(CompanionAngerStage.FURIOUS_SECOND, state.registerPoke(species, 2_400L).stage)

        // Poke 6 stays in 2nd anger (final warning #2); poke 7 storms off for session
        assertEquals(CompanionAngerStage.FURIOUS_SECOND, state.registerPoke(species, 2_800L).stage)
        val gone = state.registerPoke(species, 3_200L)
        assertEquals(CompanionAngerStage.GONE_FOR_SESSION, gone.stage)
        assertFalse(gone.exitAnimationFinished)

        // Marking exit complete keeps companion hidden and calmDown never revives it
        state.markStormOffExitFinished(species)
        assertTrue(state.hasFinishedStormOffExit(species))
        assertEquals(CompanionAngerStage.GONE_FOR_SESSION, state.calmDown(species).stage)
        assertEquals(CompanionAngerStage.GONE_FOR_SESSION, state.registerPoke(species, 50_000L).stage)

        // Simulated cold start (fresh state instance) brings companion back CALM
        val freshSession = CompanionSessionState()
        assertEquals(CompanionAngerStage.CALM, freshSession.stageFor(species))
        assertFalse(freshSession.hasGoneForSession(species))
    }

    @Test
    fun `anger stage overrides break holiday and exam dialogue lines`() {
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
        val stormOff = CompanionPersonalityCatalog.resolveDialogue(
            speciesKey = "cat",
            situation = CompanionSituation.SEMESTER_BREAK,
            angerStage = CompanionAngerStage.GONE_FOR_SESSION
        )

        assertNotEquals(breakLine, anger1)
        assertNotEquals(breakLine, anger2)
        assertNotEquals(anger1, anger2)
        assertEquals(CompanionPersonalityCatalog.forSpecies("cat").stormOffLine, stormOff)
        assertTrue(COMPANION_GONE_HINT.contains("restart UniDeck"))
        assertFalse(COMPANION_GONE_HINT.contains("\u2014"))
    }

    @Test
    fun `all 25 companion keys and legacy aliases resolve with distinct escalation lines`() {
        val expectedKeys = listOf(
            "penguin", "cat", "fox", "rabbit", "panda", "platypus", "bee",
            "amur_leopard", "axolotl", "kakapo", "javan_rhino", "vaquita",
            "pangolin", "philippine_eagle", "slow_loris", "red_panda",
            "tree_kangaroo", "pika", "sea_otter", "quokka", "snow_leopard",
            "kiwi", "saiga", "fennec_fox", "manul"
        )
        assertEquals(25, CompanionPersonalityCatalog.allKnownKeys.size)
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
            assertTrue("$key stormOffLine", p.stormOffLine.isNotBlank())
            val allText = (
                p.normalLines + p.breakLines + p.lowAttendanceLines +
                    p.safeAttendanceLines + p.examLines + p.lateNightLines +
                    p.firstAngerLines + p.secondAngerLines + listOf(p.stormOffLine)
                ).joinToString(" ")
            assertFalse("$key must not contain em dash", allText.contains("\u2014"))
            assertFalse("$key must not contain en dash", allText.contains("\u2013"))
        }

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
