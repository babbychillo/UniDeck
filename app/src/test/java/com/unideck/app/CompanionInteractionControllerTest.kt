package com.unideck.app

import com.unideck.app.ui.companions.freeday.CompanionInteractionController
import com.unideck.app.ui.companions.freeday.CompanionInteractionMood
import com.unideck.app.ui.companions.freeday.CompanionMoveCatalogs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CompanionInteractionControllerTest {

    @Test
    fun `playful phase spans taps 1 to 6 with no back to back duplicate tricks`() {
        val rng = Random(42)
        // Always prevent random hero so we test pure shuffle-bag draws across cycles
        val controller = CompanionInteractionController(
            heroChance = 0f,
            randomFloat = { rng.nextFloat() }
        )

        var state = controller.initialState("cat")
        var previousTrick: Int? = null
        val seenAcrossBag = mutableSetOf<Int>()
        var now = 1_000L

        for (cycle in 0 until 6) {
            for (tap in 1..5) {
                state = controller.onTap(state, now)
                assertEquals(CompanionInteractionMood.PLAYFUL, state.mood)
                assertEquals(tap, state.tapCount)
                if (previousTrick != null) {
                    assertNotEquals(
                        "trick should never repeat back-to-back on cycle $cycle tap $tap",
                        previousTrick,
                        state.activeTrickIndex
                    )
                }
                previousTrick = state.activeTrickIndex
                seenAcrossBag.add(state.activeTrickIndex)
                state = controller.onMoveFinished(state, now + 900L)
                now += 1_000L
            }
            // Decay back to CALM before next bag run
            state = controller.onTick(state, now + CompanionInteractionController.IDLE_DECAY_MS)
            assertEquals(CompanionInteractionMood.CALM, state.mood)
            assertEquals(0, state.tapCount)
        }

        // All 5 tricks must have been exercised
        assertEquals(setOf(0, 1, 2, 3, 4), seenAcrossBag)
    }

    @Test
    fun `hero fires at most once per cycle and triggers pity guarantee on tap 6`() {
        // Case 1: RNG never triggers hero -> pity guarantees hero on tap 6
        val pityController = CompanionInteractionController(
            heroChance = 0f,
            randomFloat = { 0.99f }
        )
        var s = pityController.initialState("penguin")
        var now = 0L

        for (tap in 1..5) {
            s = pityController.onTap(s, now)
            assertEquals("tap $tap should be PLAYFUL", CompanionInteractionMood.PLAYFUL, s.mood)
            assertFalse(s.heroFiredThisCycle)
            s = pityController.onMoveFinished(s, now + 900L)
            now += 1_000L
        }

        // Tap 6 MUST fire HERO via pity guarantee
        s = pityController.onTap(s, now)
        assertEquals(CompanionInteractionMood.HERO, s.mood)
        assertTrue(s.heroFiredThisCycle)
        assertEquals(6, s.tapCount)

        // Tap inside the 1.1s protection window is ignored
        val protectedAttempt = pityController.onTap(s, now + 500L)
        assertEquals(CompanionInteractionMood.HERO, protectedAttempt.mood)
        assertEquals(6, protectedAttempt.tapCount)

        // After Hero finishes, tap 7 escalates to FRUSTRATED_1 (never a second Hero)
        s = pityController.onMoveFinished(s, now + 1_950L)
        s = pityController.onTap(s, now + 2_100L)
        assertEquals(CompanionInteractionMood.FRUSTRATED_1, s.mood)
        assertTrue(s.heroFiredThisCycle)

        // Case 2: RNG triggers hero early on tap 2 -> must NOT fire again on tap 3..6
        val luckyController = CompanionInteractionController(
            heroChance = 1f,
            randomFloat = { 0.0f }
        )
        var l = luckyController.initialState("fox")
        l = luckyController.onTap(l, 0L)
        assertEquals(CompanionInteractionMood.PLAYFUL, l.mood)
        l = luckyController.onMoveFinished(l, 900L)

        l = luckyController.onTap(l, 1_000L)
        assertEquals(CompanionInteractionMood.HERO, l.mood)
        assertTrue(l.heroFiredThisCycle)
        l = luckyController.onMoveFinished(l, 3_000L)

        var heroCount = 1
        for (tap in 3..6) {
            l = luckyController.onTap(l, 3_100L + tap * 1_000L)
            if (l.mood == CompanionInteractionMood.HERO) heroCount++
            assertEquals("tap $tap must stay PLAYFUL after hero already fired", CompanionInteractionMood.PLAYFUL, l.mood)
            l = luckyController.onMoveFinished(l, 3_900L + tap * 1_000L)
        }
        assertEquals(1, heroCount)
    }

    @Test
    fun `tap 7 frustrated 1 tap 8 frustrated 2 distinct and tap 9 enters pout in place`() {
        val controller = CompanionInteractionController(heroChance = 0f, randomFloat = { 0.5f })
        var s = controller.initialState("cat")
        var now = 0L

        for (tap in 1..6) {
            s = controller.onTap(s, now)
            s = controller.onMoveFinished(s, now + 1_000L)
            now += 1_100L
        }

        // Tap 7 -> FRUSTRATED_1
        val f1 = controller.onTap(s, now)
        assertEquals(CompanionInteractionMood.FRUSTRATED_1, f1.mood)
        assertFalse(f1.propKnockedOff)
        s = controller.onMoveFinished(f1, now + 720L)

        // Tap 8 -> FRUSTRATED_2 (distinct animation + yarn knocked off)
        val f2 = controller.onTap(s, now + 800L)
        assertEquals(CompanionInteractionMood.FRUSTRATED_2, f2.mood)
        assertNotEquals(f1.activeMoveId, f2.activeMoveId)
        assertNotEquals(f1.captionState.text, f2.captionState.text)
        assertTrue(f2.propKnockedOff)
        s = controller.onMoveFinished(f2, now + 1_650L)

        // Tap 9 -> POUTING in place
        val pout = controller.onTap(s, now + 1_800L)
        assertEquals(CompanionInteractionMood.POUTING, pout.mood)
        assertEquals(9, pout.tapCount)
        assertTrue(pout.captionState.text.contains("apologize", ignoreCase = true))
    }

    @Test
    fun `pout guard ignores taps within 400ms and forgives on tap after guard or 4_5s cooldown`() {
        val controller = CompanionInteractionController(heroChance = 0f, randomFloat = { 0.5f })

        fun reachPout(): Pair<com.unideck.app.ui.companions.freeday.CompanionInteractionState, Long> {
            var s = controller.initialState("cat")
            var now = 0L
            for (tap in 1..8) {
                s = controller.onTap(s, now)
                s = controller.onMoveFinished(s, now + 900L)
                now += 1_000L
            }
            s = controller.onTap(s, now) // tap 9 -> POUTING
            return s to now
        }

        // Branch A: tap apology after 400ms settle guard
        val (poutA, poutAtA) = reachPout()
        assertEquals(CompanionInteractionMood.POUTING, poutA.mood)
        // Ignored at +350ms
        val tooEarly = controller.onTap(poutA, poutAtA + 350L)
        assertEquals(CompanionInteractionMood.POUTING, tooEarly.mood)
        // Accepted at +400ms
        val forgivenA = controller.onTap(poutA, poutAtA + 400L)
        assertEquals(CompanionInteractionMood.APOLOGY_FORGIVE, forgivenA.mood)
        assertFalse(forgivenA.propKnockedOff)
        val calmA = controller.onMoveFinished(forgivenA, poutAtA + 1_150L)
        assertEquals(CompanionInteractionMood.CALM, calmA.mood)
        assertEquals(0, calmA.tapCount)
        assertFalse(calmA.heroFiredThisCycle)

        // Branch B: 4.5s auto-cooldown triggers APOLOGY_FORGIVE
        val (poutB, poutAtB) = reachPout()
        val stillPouting = controller.onTick(poutB, poutAtB + 4_499L)
        assertEquals(CompanionInteractionMood.POUTING, stillPouting.mood)
        val autoForgive = controller.onTick(poutB, poutAtB + 4_500L)
        assertEquals(CompanionInteractionMood.APOLOGY_FORGIVE, autoForgive.mood)
        assertFalse(autoForgive.propKnockedOff)
        val calmB = controller.onTick(autoForgive, poutAtB + 4_500L + 750L)
        assertEquals(CompanionInteractionMood.CALM, calmB.mood)
        assertEquals(0, calmB.tapCount)
        assertFalse(calmB.heroFiredThisCycle)
    }

    @Test
    fun `idle timeout of 5_5s in playful decays tapCount to 0 without interrupting active trick`() {
        val controller = CompanionInteractionController(heroChance = 0f, randomFloat = { 0.5f })
        var s = controller.initialState("rabbit")
        s = controller.onTap(s, 1_000L)
        s = controller.onTap(s, 1_200L)
        assertEquals(CompanionInteractionMood.PLAYFUL, s.mood)
        assertEquals(2, s.tapCount)
        assertTrue(s.isAnimating)

        // While animating, idle tick must NOT interrupt the move mid-flight
        val midFlight = controller.onTick(s, 10_000L)
        assertEquals(CompanionInteractionMood.PLAYFUL, midFlight.mood)
        assertEquals(2, midFlight.tapCount)

        // Once move finishes, decay waits until 5.5s elapsed since last tap
        s = controller.onMoveFinished(s, 2_100L)
        val beforeDecay = controller.onTick(s, 6_699L) // 5499ms after 1200ms
        assertEquals(CompanionInteractionMood.PLAYFUL, beforeDecay.mood)
        assertEquals(2, beforeDecay.tapCount)

        val decayed = controller.onTick(s, 6_700L) // 5500ms after 1200ms
        assertEquals(CompanionInteractionMood.CALM, decayed.mood)
        assertEquals(0, decayed.tapCount)
        assertFalse(decayed.heroFiredThisCycle)
    }

    @Test
    fun `all four companion catalogs have 5 unique playful tricks and ascii hyphens only`() {
        val keys = listOf("cat", "penguin", "rabbit", "fox")
        keys.forEach { key ->
            val cat = CompanionMoveCatalogs.forSpecies(key)
            assertEquals("$key should have 5 playful tricks", 5, cat.playfulTricks.size)
            assertEquals(5, cat.playfulTricks.map { it.id }.toSet().size)
            assertNotEquals(cat.frustrated1.id, cat.frustrated2.id)
            assertNotEquals(cat.frustrated1.caption, cat.frustrated2.caption)

            val allCaptions = (
                cat.playfulTricks.map { it.caption } +
                    listOf(
                        cat.heroMove.caption,
                        cat.frustrated1.caption,
                        cat.frustrated2.caption,
                        cat.poutCaption,
                        cat.forgiveCaption
                    )
                )
            allCaptions.forEach { text ->
                assertTrue("$key empty caption", text.isNotBlank())
                assertFalse("$key em dash in: $text", text.contains("\u2014"))
                assertFalse("$key en dash in: $text", text.contains("\u2013"))
                assertFalse("$key forbidden exit phrase in: $text", text.contains("restart UniDeck", ignoreCase = true))
            }
        }
    }
}
