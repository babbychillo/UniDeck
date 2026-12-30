package com.unideck.app.ui.companions.freeday

/**
 * Mood phases of the interactive companion state machine.
 * Never enters a permanent session-exit state; companions pout in place
 * and forgive via either 1 tap (after the 400ms settle guard) or 4.5s cooldown.
 */
enum class CompanionInteractionMood {
    CALM,
    PLAYFUL,
    HERO,
    FRUSTRATED_1,
    FRUSTRATED_2,
    POUTING,
    APOLOGY_FORGIVE
}

enum class CompanionCaptionTone {
    CALM,
    PLAYFUL,
    HERO,
    FRUSTRATED_1,
    FRUSTRATED_2,
    POUTING,
    FORGIVE
}

data class CompanionCaptionState(
    val captionId: Long = 0L,
    val text: String = "",
    val tone: CompanionCaptionTone = CompanionCaptionTone.CALM
)

enum class CompanionHapticCue {
    NONE,
    PLAYFUL_TICK,
    HERO_CLIMAX,
    FRUSTRATED_SHARP,
    FORGIVE_SOFT
}

data class CompanionMoveSpec(
    val id: String,
    val label: String,
    val caption: String,
    val durationMs: Long
)

data class CompanionSpeciesCatalog(
    val speciesKey: String,
    val playfulTricks: List<CompanionMoveSpec>,
    val heroMove: CompanionMoveSpec,
    val frustrated1: CompanionMoveSpec,
    val frustrated2: CompanionMoveSpec,
    val poutCaption: String,
    val forgiveCaption: String
)

object CompanionMoveCatalogs {
    const val PLAYFUL_TRICK_COUNT = 5

    val CAT = CompanionSpeciesCatalog(
        speciesKey = "cat",
        playfulTricks = listOf(
            CompanionMoveSpec(
                id = "cat_yarn_bat",
                label = "Yarn Bat & Bounce",
                caption = "Boop. Still got the reflexes.",
                durationMs = 900L
            ),
            CompanionMoveSpec(
                id = "cat_slow_blink",
                label = "Smug Slow-Blink & Purr",
                caption = "Slow blink means I tolerate you.",
                durationMs = 960L
            ),
            CompanionMoveSpec(
                id = "cat_arch_stretch",
                label = "Big Arch Stretch",
                caption = "Big stretch. Mandatory protocol.",
                durationMs = 940L
            ),
            CompanionMoveSpec(
                id = "cat_backflip",
                label = "Nimble Backflip",
                caption = "Totally planned that landing.",
                durationMs = 880L
            ),
            CompanionMoveSpec(
                id = "cat_paw_swipe",
                label = "Playful Paw Swipe",
                caption = "Careful, claws are on playful mode.",
                durationMs = 780L
            )
        ),
        heroMove = CompanionMoveSpec(
            id = "cat_hero_laser_zoomies",
            label = "Laser-Dot Zoomies",
            caption = "I totally caught it. Don't look under my paw.",
            durationMs = 1900L
        ),
        frustrated1 = CompanionMoveSpec(
            id = "cat_frustrated_airplane_ears",
            label = "Airplane Ears & Tail Lash",
            caption = "Airplane ears deployed. Hands off.",
            durationMs = 720L
        ),
        frustrated2 = CompanionMoveSpec(
            id = "cat_frustrated_table_knock",
            label = "Puffed-Up Table-Knock",
            caption = "Oops, your yarn ball fell off. Final warning.",
            durationMs = 850L
        ),
        poutCaption = "Not talking to you... tap to apologize.",
        forgiveCaption = "Fine... truce. Bring the yarn back."
    )

    val PENGUIN = CompanionSpeciesCatalog(
        speciesKey = "penguin",
        playfulTricks = listOf(
            CompanionMoveSpec(
                id = "penguin_head_bob",
                label = "Lo-Fi Head Bob",
                caption = "Lo-fi beat hits different on a free day.",
                durationMs = 920L
            ),
            CompanionMoveSpec(
                id = "penguin_mug_sip",
                label = "Warm Mug Sip",
                caption = "Warm cocoa, zero deadlines.",
                durationMs = 960L
            ),
            CompanionMoveSpec(
                id = "penguin_waddle_twirl",
                label = "Waddle Twirl",
                caption = "One smooth spin for the playlist.",
                durationMs = 880L
            ),
            CompanionMoveSpec(
                id = "penguin_belly_slide",
                label = "Belly Slide Loop",
                caption = "Frictionless commute achieved.",
                durationMs = 960L
            ),
            CompanionMoveSpec(
                id = "penguin_snowflake_catch",
                label = "Snowflake Catch",
                caption = "Caught a snowflake right on the beak.",
                durationMs = 900L
            )
        ),
        heroMove = CompanionMoveSpec(
            id = "penguin_hero_aurora_drop",
            label = "Aurora Lo-Fi Drop",
            caption = "Beat dropped. Aurora unlocked.",
            durationMs = 1950L
        ),
        frustrated1 = CompanionMoveSpec(
            id = "penguin_frustrated_ear_lift",
            label = "One-Ear Lift & Deadpan Stare",
            caption = "You paused the track. Bold move.",
            durationMs = 740L
        ),
        frustrated2 = CompanionMoveSpec(
            id = "penguin_frustrated_anc_max",
            label = "ANC Max Bubble",
            caption = "ANC: MAX. Cannot hear pokes anymore.",
            durationMs = 860L
        ),
        poutCaption = "Turning down the world... tap to apologize.",
        forgiveCaption = "Fine... truce. Unmuting now."
    )

    val RABBIT = CompanionSpeciesCatalog(
        speciesKey = "rabbit",
        playfulTricks = listOf(
            CompanionMoveSpec(
                id = "rabbit_carrot_munch",
                label = "Rapid Carrot Munch",
                caption = "Crunch crunch crunch - snack break peak!",
                durationMs = 880L
            ),
            CompanionMoveSpec(
                id = "rabbit_helicopter_ears",
                label = "Helicopter Ears",
                caption = "Cleared for tiny liftoff!",
                durationMs = 960L
            ),
            CompanionMoveSpec(
                id = "rabbit_binky_hop",
                label = "Happy Binky Hop",
                caption = "Certified happy binky!",
                durationMs = 900L
            ),
            CompanionMoveSpec(
                id = "rabbit_peekaboo",
                label = "Ear Peek-a-Boo",
                caption = "Peek-a-boo! Still zero classes.",
                durationMs = 920L
            ),
            CompanionMoveSpec(
                id = "rabbit_carrot_toss",
                label = "Carrot Toss & Catch",
                caption = "Clean catch! Ten out of ten.",
                durationMs = 920L
            )
        ),
        heroMove = CompanionMoveSpec(
            id = "rabbit_hero_moonlight_binky",
            label = "Moonlight Super-Binky",
            caption = "Golden carrot acquired! Pure moonlit magic.",
            durationMs = 1950L
        ),
        frustrated1 = CompanionMoveSpec(
            id = "rabbit_frustrated_foot_thump",
            label = "Double Foot Thump",
            caption = "Thump thump! Please watch the ears!",
            durationMs = 740L
        ),
        frustrated2 = CompanionMoveSpec(
            id = "rabbit_frustrated_ear_shield",
            label = "Ear-Shield Shiver",
            caption = "Hiding behind my ears - last warning!",
            durationMs = 840L
        ),
        poutCaption = "Not talking to you... tap to apologize.",
        forgiveCaption = "Okay, truce! Gentle pats only."
    )

    val FOX = CompanionSpeciesCatalog(
        speciesKey = "fox",
        playfulTricks = listOf(
            CompanionMoveSpec(
                id = "fox_tail_scarf",
                label = "Fluffy Tail Scarf",
                caption = "Built-in scarf. Zero chill outside.",
                durationMs = 900L
            ),
            CompanionMoveSpec(
                id = "fox_snow_dive",
                label = "Snow-Dive Pounce",
                caption = "Boop! Nailed the landing.",
                durationMs = 940L
            ),
            CompanionMoveSpec(
                id = "fox_tiptoe_creep",
                label = "Sly Tip-Toe Creep",
                caption = "Nothing to see here. Totally innocent.",
                durationMs = 920L
            ),
            CompanionMoveSpec(
                id = "fox_firefly_boop",
                label = "Firefly Boop",
                caption = "Got a tiny lantern buddy.",
                durationMs = 940L
            ),
            CompanionMoveSpec(
                id = "fox_tail_chase",
                label = "Tail-Chase Spin",
                caption = "Pure dignity. Did not miss my tail.",
                durationMs = 860L
            )
        ),
        heroMove = CompanionMoveSpec(
            id = "fox_hero_firefly_whirl",
            label = "Autumn Firefly Whirl",
            caption = "Right on the nose. Smooth as ever.",
            durationMs = 1950L
        ),
        frustrated1 = CompanionMoveSpec(
            id = "fox_frustrated_side_eye",
            label = "Sly Side-Eye & Tail Thwap",
            caption = "Strike one. Watch the tail.",
            durationMs = 740L
        ),
        frustrated2 = CompanionMoveSpec(
            id = "fox_frustrated_bushy_yip",
            label = "Bushy Puff & Mini Yip",
            caption = "Yip! That is your final warning.",
            durationMs = 850L
        ),
        poutCaption = "Ignoring you from my tail... tap to apologize.",
        forgiveCaption = "Fine... truce. Clever recovery."
    )

    fun forSpecies(speciesKey: String): CompanionSpeciesCatalog = when (speciesKey.trim().lowercase()) {
        "cat" -> CAT
        "penguin" -> PENGUIN
        "fox" -> FOX
        else -> RABBIT
    }
}

/**
 * Immutable snapshot of the companion interaction state machine.
 */
data class CompanionInteractionState(
    val speciesKey: String = "rabbit",
    val tapCount: Int = 0,
    val mood: CompanionInteractionMood = CompanionInteractionMood.CALM,
    val activeTrickIndex: Int = 0,
    val activeMoveId: String = "",
    val heroFiredThisCycle: Boolean = false,
    val isAnimating: Boolean = false,
    val moveDurationMs: Long = 0L,
    val moveStartedAtMs: Long = 0L,
    val heroProtectedUntilMs: Long = 0L,
    val lastTapMs: Long = 0L,
    val poutEnteredMs: Long = 0L,
    val poutGuardUntilMs: Long = 0L,
    val forgiveEndsAtMs: Long = 0L,
    val propKnockedOff: Boolean = false,
    val trickBag: List<Int> = emptyList(),
    val lastTrickIndex: Int? = null,
    val moveSequence: Long = 0L,
    val captionState: CompanionCaptionState = CompanionCaptionState(),
    val pendingHaptic: CompanionHapticCue = CompanionHapticCue.NONE
) {
    val isPoutGuardActive: Boolean
        get() = mood == CompanionInteractionMood.POUTING && poutGuardUntilMs > 0L

    fun canAcceptTap(nowMs: Long): Boolean = when (mood) {
        CompanionInteractionMood.HERO -> nowMs >= heroProtectedUntilMs
        CompanionInteractionMood.POUTING -> nowMs >= poutGuardUntilMs
        CompanionInteractionMood.APOLOGY_FORGIVE -> false
        CompanionInteractionMood.CALM,
        CompanionInteractionMood.PLAYFUL,
        CompanionInteractionMood.FRUSTRATED_1,
        CompanionInteractionMood.FRUSTRATED_2 -> true
    }
}

/**
 * Pure, deterministic, unit-testable reducer/controller for UniDeck's interactive
 * companion lifecycle:
 *
 * - CALM (tapCount = 0): idle breathing, blinks, subtle secondary sway.
 * - PLAYFUL (taps 1..6): 5-trick shuffle bag with no back-to-back repeats.
 *   Idle decay of 5.5s returns to CALM without interrupting an active move mid-flight.
 * - HERO (eligible taps 2..6, max 1x per cycle): ~25% chance on taps 2..5,
 *   pity guarantee on tap 6 if not yet fired. First 1.1s protected from tap interrupts.
 * - FRUSTRATED_1 (tap 7): distinct first annoyed choreography + "!" badge.
 * - FRUSTRATED_2 (tap 8): distinct escalated annoyed choreography + signature effect.
 * - POUTING (tap 9): turns back in place (no permanent session exit).
 *   400ms settle guard ignores accidental stray 10th tap.
 * - APOLOGY_FORGIVE (~750ms): triggered by 1 tap after guard OR 4.5s auto-cooldown;
 *   restores knocked props, resets tapCount = 0 and heroFiredThisCycle = false -> CALM.
 */
class CompanionInteractionController(
    private val heroChance: Float = HERO_TRIGGER_CHANCE,
    private val randomFloat: () -> Float = { kotlin.random.Random.nextFloat() }
) {
    fun initialState(speciesKey: String): CompanionInteractionState {
        val normalized = normalizeSpecies(speciesKey)
        return CompanionInteractionState(
            speciesKey = normalized,
            trickBag = buildShuffledBag(lastTrick = null)
        )
    }

    fun onTap(
        state: CompanionInteractionState,
        nowMs: Long
    ): CompanionInteractionState {
        val catalog = CompanionMoveCatalogs.forSpecies(state.speciesKey)

        // Enforce Hero protection window, Pout settle guard, and Forgive lock.
        if (!state.canAcceptTap(nowMs)) {
            return state.copy(pendingHaptic = CompanionHapticCue.NONE)
        }

        // From POUTING (after the 400ms settle guard), 1 tap triggers APOLOGY_FORGIVE.
        if (state.mood == CompanionInteractionMood.POUTING) {
            return triggerApologyForgive(state, catalog, nowMs)
        }

        val nextTap = state.tapCount + 1

        return when {
            nextTap in 1..PLAYFUL_MAX_TAPS -> {
                val shouldTriggerHero = !state.heroFiredThisCycle && (
                    (nextTap in HERO_ELIGIBLE_MIN_TAP..HERO_RANDOM_MAX_TAP && randomFloat() < heroChance) ||
                        nextTap == HERO_PITY_TAP
                    )

                if (shouldTriggerHero) {
                    val move = catalog.heroMove
                    state.copy(
                        tapCount = nextTap,
                        mood = CompanionInteractionMood.HERO,
                        activeMoveId = move.id,
                        heroFiredThisCycle = true,
                        isAnimating = true,
                        moveDurationMs = move.durationMs,
                        moveStartedAtMs = nowMs,
                        heroProtectedUntilMs = nowMs + HERO_PROTECT_DURATION_MS,
                        lastTapMs = nowMs,
                        moveSequence = state.moveSequence + 1L,
                        captionState = nextCaption(
                            state = state.captionState,
                            text = move.caption,
                            tone = CompanionCaptionTone.HERO
                        ),
                        pendingHaptic = CompanionHapticCue.HERO_CLIMAX
                    )
                } else {
                    val (trickIdx, nextBag) = drawNextTrick(state.trickBag, state.lastTrickIndex)
                    val move = catalog.playfulTricks[trickIdx]
                    state.copy(
                        tapCount = nextTap,
                        mood = CompanionInteractionMood.PLAYFUL,
                        activeTrickIndex = trickIdx,
                        activeMoveId = move.id,
                        isAnimating = true,
                        moveDurationMs = move.durationMs,
                        moveStartedAtMs = nowMs,
                        heroProtectedUntilMs = 0L,
                        lastTapMs = nowMs,
                        trickBag = nextBag,
                        lastTrickIndex = trickIdx,
                        moveSequence = state.moveSequence + 1L,
                        captionState = nextCaption(
                            state = state.captionState,
                            text = move.caption,
                            tone = CompanionCaptionTone.PLAYFUL
                        ),
                        pendingHaptic = CompanionHapticCue.PLAYFUL_TICK
                    )
                }
            }

            nextTap == FRUSTRATED_1_TAP -> {
                val move = catalog.frustrated1
                state.copy(
                    tapCount = FRUSTRATED_1_TAP,
                    mood = CompanionInteractionMood.FRUSTRATED_1,
                    activeMoveId = move.id,
                    isAnimating = true,
                    moveDurationMs = move.durationMs,
                    moveStartedAtMs = nowMs,
                    heroProtectedUntilMs = 0L,
                    lastTapMs = nowMs,
                    moveSequence = state.moveSequence + 1L,
                    captionState = nextCaption(
                        state = state.captionState,
                        text = move.caption,
                        tone = CompanionCaptionTone.FRUSTRATED_1
                    ),
                    pendingHaptic = CompanionHapticCue.FRUSTRATED_SHARP
                )
            }

            nextTap == FRUSTRATED_2_TAP -> {
                val move = catalog.frustrated2
                state.copy(
                    tapCount = FRUSTRATED_2_TAP,
                    mood = CompanionInteractionMood.FRUSTRATED_2,
                    activeMoveId = move.id,
                    isAnimating = true,
                    moveDurationMs = move.durationMs,
                    moveStartedAtMs = nowMs,
                    heroProtectedUntilMs = 0L,
                    lastTapMs = nowMs,
                    propKnockedOff = true,
                    moveSequence = state.moveSequence + 1L,
                    captionState = nextCaption(
                        state = state.captionState,
                        text = move.caption,
                        tone = CompanionCaptionTone.FRUSTRATED_2
                    ),
                    pendingHaptic = CompanionHapticCue.FRUSTRATED_SHARP
                )
            }

            else -> {
                // Tap 9: turn back and pout in place (never permanent departure)
                state.copy(
                    tapCount = POUT_TAP,
                    mood = CompanionInteractionMood.POUTING,
                    activeMoveId = "${catalog.speciesKey}_pout",
                    isAnimating = false,
                    moveDurationMs = 0L,
                    heroProtectedUntilMs = 0L,
                    lastTapMs = nowMs,
                    poutEnteredMs = nowMs,
                    poutGuardUntilMs = nowMs + POUT_SETTLE_GUARD_MS,
                    moveSequence = state.moveSequence + 1L,
                    captionState = nextCaption(
                        state = state.captionState,
                        text = catalog.poutCaption,
                        tone = CompanionCaptionTone.POUTING
                    ),
                    pendingHaptic = CompanionHapticCue.FRUSTRATED_SHARP
                )
            }
        }
    }

    /**
     * Marks the currently playing trick/hero/frustrated/forgive animation as finished.
     * Does not reset PLAYFUL/FRUSTRATED tapCount (idle decay handles that cleanly).
     */
    fun onMoveFinished(
        state: CompanionInteractionState,
        nowMs: Long
    ): CompanionInteractionState {
        return when (state.mood) {
            CompanionInteractionMood.APOLOGY_FORGIVE -> {
                state.copy(
                    tapCount = 0,
                    mood = CompanionInteractionMood.CALM,
                    activeMoveId = "",
                    heroFiredThisCycle = false,
                    isAnimating = false,
                    moveDurationMs = 0L,
                    heroProtectedUntilMs = 0L,
                    poutEnteredMs = 0L,
                    poutGuardUntilMs = 0L,
                    forgiveEndsAtMs = 0L,
                    propKnockedOff = false,
                    lastTapMs = nowMs,
                    pendingHaptic = CompanionHapticCue.NONE
                )
            }

            CompanionInteractionMood.HERO -> {
                // Return to PLAYFUL holding tapCount & heroFiredThisCycle = true until idle decay or tap 7.
                state.copy(
                    mood = CompanionInteractionMood.PLAYFUL,
                    isAnimating = false,
                    moveDurationMs = 0L,
                    heroProtectedUntilMs = 0L,
                    lastTapMs = nowMs,
                    pendingHaptic = CompanionHapticCue.NONE
                )
            }

            CompanionInteractionMood.PLAYFUL,
            CompanionInteractionMood.FRUSTRATED_1,
            CompanionInteractionMood.FRUSTRATED_2 -> {
                state.copy(
                    isAnimating = false,
                    moveDurationMs = 0L,
                    pendingHaptic = CompanionHapticCue.NONE
                )
            }

            CompanionInteractionMood.CALM,
            CompanionInteractionMood.POUTING -> state.copy(pendingHaptic = CompanionHapticCue.NONE)
        }
    }

    /**
     * Advances time-based transitions:
     * - Idle decay (5.5s) in PLAYFUL (and untouched FRUSTRATED_1/2) once no move is mid-flight.
     * - Pout auto-cooldown (4.5s) -> APOLOGY_FORGIVE.
     * - Apology completion (~750ms) -> CALM.
     */
    fun onTick(
        state: CompanionInteractionState,
        nowMs: Long
    ): CompanionInteractionState {
        val catalog = CompanionMoveCatalogs.forSpecies(state.speciesKey)

        return when (state.mood) {
            CompanionInteractionMood.CALM -> state

            CompanionInteractionMood.PLAYFUL -> {
                if (state.isAnimating) return state
                if (nowMs - state.lastTapMs >= IDLE_DECAY_MS) {
                    state.copy(
                        tapCount = 0,
                        mood = CompanionInteractionMood.CALM,
                        activeMoveId = "",
                        heroFiredThisCycle = false,
                        propKnockedOff = false,
                        captionState = CompanionCaptionState(
                            captionId = state.captionState.captionId + 1L,
                            text = "",
                            tone = CompanionCaptionTone.CALM
                        ),
                        pendingHaptic = CompanionHapticCue.NONE
                    )
                } else {
                    state
                }
            }

            CompanionInteractionMood.FRUSTRATED_1,
            CompanionInteractionMood.FRUSTRATED_2 -> {
                if (state.isAnimating) return state
                if (nowMs - state.lastTapMs >= IDLE_DECAY_MS) {
                    state.copy(
                        tapCount = 0,
                        mood = CompanionInteractionMood.CALM,
                        activeMoveId = "",
                        heroFiredThisCycle = false,
                        propKnockedOff = false,
                        captionState = CompanionCaptionState(
                            captionId = state.captionState.captionId + 1L,
                            text = "",
                            tone = CompanionCaptionTone.CALM
                        ),
                        pendingHaptic = CompanionHapticCue.NONE
                    )
                } else {
                    state
                }
            }

            CompanionInteractionMood.POUTING -> {
                if (nowMs - state.poutEnteredMs >= POUT_AUTO_FORGIVE_MS) {
                    triggerApologyForgive(state, catalog, nowMs)
                } else {
                    state
                }
            }

            CompanionInteractionMood.APOLOGY_FORGIVE -> {
                if (nowMs >= state.forgiveEndsAtMs) {
                    onMoveFinished(state, nowMs)
                } else {
                    state
                }
            }

            CompanionInteractionMood.HERO -> state
        }
    }

    private fun triggerApologyForgive(
        state: CompanionInteractionState,
        catalog: CompanionSpeciesCatalog,
        nowMs: Long
    ): CompanionInteractionState {
        return state.copy(
            mood = CompanionInteractionMood.APOLOGY_FORGIVE,
            activeMoveId = "${catalog.speciesKey}_apology_forgive",
            isAnimating = true,
            moveDurationMs = APOLOGY_FORGIVE_DURATION_MS,
            moveStartedAtMs = nowMs,
            forgiveEndsAtMs = nowMs + APOLOGY_FORGIVE_DURATION_MS,
            heroProtectedUntilMs = 0L,
            poutGuardUntilMs = 0L,
            propKnockedOff = false,
            moveSequence = state.moveSequence + 1L,
            captionState = nextCaption(
                state = state.captionState,
                text = catalog.forgiveCaption,
                tone = CompanionCaptionTone.FORGIVE
            ),
            pendingHaptic = CompanionHapticCue.FORGIVE_SOFT
        )
    }

    private fun drawNextTrick(
        currentBag: List<Int>,
        lastTrickIndex: Int?
    ): Pair<Int, List<Int>> {
        val bag = if (currentBag.isEmpty()) {
            buildShuffledBag(lastTrick = lastTrickIndex).toMutableList()
        } else {
            currentBag.toMutableList()
        }
        if (bag.size > 1 && bag[0] == lastTrickIndex) {
            val tmp = bag[0]
            bag[0] = bag[1]
            bag[1] = tmp
        }
        val picked = bag.removeAt(0)
        return picked to bag
    }

    private fun buildShuffledBag(lastTrick: Int?): List<Int> {
        val items = MutableList(CompanionMoveCatalogs.PLAYFUL_TRICK_COUNT) { it }
        // Fisher-Yates shuffle driven by injected randomFloat for deterministic testing
        for (i in items.lastIndex downTo 1) {
            val j = (randomFloat().coerceIn(0f, 0.99999f) * (i + 1)).toInt().coerceIn(0, i)
            val tmp = items[i]
            items[i] = items[j]
            items[j] = tmp
        }
        if (lastTrick != null && items.size > 1 && items[0] == lastTrick) {
            val swapIdx = 1 + (randomFloat().coerceIn(0f, 0.99999f) * (items.size - 1)).toInt().coerceIn(0, items.size - 2)
            val tmp = items[0]
            items[0] = items[swapIdx]
            items[swapIdx] = tmp
        }
        return items
    }

    private fun nextCaption(
        state: CompanionCaptionState,
        text: String,
        tone: CompanionCaptionTone
    ): CompanionCaptionState = CompanionCaptionState(
        captionId = state.captionId + 1L,
        text = text,
        tone = tone
    )

    private fun normalizeSpecies(raw: String): String {
        val key = raw.trim().lowercase()
        return when (key) {
            "cat", "penguin", "rabbit", "fox" -> key
            else -> "rabbit"
        }
    }

    companion object {
        const val PLAYFUL_MAX_TAPS = 6
        const val HERO_ELIGIBLE_MIN_TAP = 2
        const val HERO_RANDOM_MAX_TAP = 5
        const val HERO_PITY_TAP = 6
        const val FRUSTRATED_1_TAP = 7
        const val FRUSTRATED_2_TAP = 8
        const val POUT_TAP = 9

        const val HERO_TRIGGER_CHANCE = 0.25f
        const val HERO_PROTECT_DURATION_MS = 1100L
        const val IDLE_DECAY_MS = 5500L
        const val POUT_SETTLE_GUARD_MS = 400L
        const val POUT_AUTO_FORGIVE_MS = 4500L
        const val APOLOGY_FORGIVE_DURATION_MS = 750L
    }
}
