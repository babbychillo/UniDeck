package com.unideck.app.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

/**
 * In-memory, session-scoped mood & pout-in-place state for a UniDeck animal companion.
 * Never permanently leaves the session; tapping after the settle guard or waiting for
 * cooldown triggers apology forgiveness back to CALM.
 */
enum class CompanionAngerStage {
    CALM,
    ANNOYED_FIRST,
    FURIOUS_SECOND,
    POUTING,
    APOLOGY_FORGIVE
}

/**
 * Academic & time-of-day context passed into the dialogue resolver so calm lines match reality.
 * Anger and pout stages always override all calm situation lines.
 */
enum class CompanionSituation {
    SEMESTER_BREAK,
    LOW_ATTENDANCE,
    SAFE_ATTENDANCE,
    UPCOMING_EXAM,
    LATE_NIGHT_STUDY,
    NORMAL_DAY
}

data class CompanionPersonality(
    val key: String,
    val voiceStyle: String,
    val normalLines: List<String>,
    val breakLines: List<String>,
    val lowAttendanceLines: List<String>,
    val safeAttendanceLines: List<String>,
    val examLines: List<String>,
    val lateNightLines: List<String>,
    val firstAngerLines: List<String>,
    val secondAngerLines: List<String>,
    val poutLine: String,
    val forgiveLine: String
)

data class CompanionPokeSnapshot(
    val stage: CompanionAngerStage = CompanionAngerStage.CALM,
    val tapCount: Int = 0,
    val lastTapMs: Long = 0L,
    val poutEnteredMs: Long = 0L,
    val lineIndex: Int = 0
)

/**
 * Pure-Kotlin, process-local escalating poke state machine (no Android/Room/DataStore deps).
 * Follows the exact 1-6 playful, 7 annoyed #1, 8 annoyed #2, 9 pout-in-place,
 * tap-to-apologize (after 400ms settle guard) or 4.5s auto-forgive lifecycle.
 */
class CompanionSessionState {
    private val snapshots = mutableMapOf<String, CompanionPokeSnapshot>()

    fun snapshotFor(speciesKey: String): CompanionPokeSnapshot {
        val key = CompanionPersonalityCatalog.resolveKey(speciesKey)
        return snapshots[key] ?: CompanionPokeSnapshot()
    }

    fun stageFor(speciesKey: String): CompanionAngerStage = snapshotFor(speciesKey).stage

    fun registerPoke(
        speciesKey: String,
        nowMs: Long
    ): CompanionPokeSnapshot {
        val key = CompanionPersonalityCatalog.resolveKey(speciesKey)
        val current = snapshots[key] ?: CompanionPokeSnapshot()

        if (current.stage == CompanionAngerStage.APOLOGY_FORGIVE) {
            return current
        }

        if (current.stage == CompanionAngerStage.POUTING) {
            if (nowMs - current.poutEnteredMs < POUT_SETTLE_GUARD_MS) {
                return current
            }
            val forgiven = current.copy(
                stage = CompanionAngerStage.APOLOGY_FORGIVE,
                lastTapMs = nowMs,
                lineIndex = 0
            )
            snapshots[key] = forgiven
            return forgiven
        }

        val nextTap = current.tapCount + 1
        val updated = when {
            nextTap <= PLAYFUL_MAX_TAPS -> current.copy(
                stage = CompanionAngerStage.CALM,
                tapCount = nextTap,
                lastTapMs = nowMs,
                lineIndex = current.lineIndex + 1
            )

            nextTap == FRUSTRATED_1_TAP -> current.copy(
                stage = CompanionAngerStage.ANNOYED_FIRST,
                tapCount = nextTap,
                lastTapMs = nowMs,
                lineIndex = 0
            )

            nextTap == FRUSTRATED_2_TAP -> current.copy(
                stage = CompanionAngerStage.FURIOUS_SECOND,
                tapCount = nextTap,
                lastTapMs = nowMs,
                lineIndex = 0
            )

            else -> current.copy(
                stage = CompanionAngerStage.POUTING,
                tapCount = POUT_TAP,
                lastTapMs = nowMs,
                poutEnteredMs = nowMs,
                lineIndex = 0
            )
        }

        snapshots[key] = updated
        return updated
    }

    /**
     * Triggers apology forgiveness transition (used on auto-cooldown from POUTING).
     */
    fun triggerForgive(speciesKey: String, nowMs: Long): CompanionPokeSnapshot {
        val key = CompanionPersonalityCatalog.resolveKey(speciesKey)
        val current = snapshots[key] ?: return CompanionPokeSnapshot()
        if (current.stage != CompanionAngerStage.POUTING) return current
        val forgiven = current.copy(
            stage = CompanionAngerStage.APOLOGY_FORGIVE,
            lastTapMs = nowMs,
            lineIndex = 0
        )
        snapshots[key] = forgiven
        return forgiven
    }

    /**
     * Calms the companion cleanly back to CALM with tapCount = 0.
     */
    fun calmDown(speciesKey: String): CompanionPokeSnapshot {
        val key = CompanionPersonalityCatalog.resolveKey(speciesKey)
        val current = snapshots[key] ?: return CompanionPokeSnapshot()
        val calmed = current.copy(
            stage = CompanionAngerStage.CALM,
            tapCount = 0,
            poutEnteredMs = 0L,
            lineIndex = 0
        )
        snapshots[key] = calmed
        return calmed
    }

    internal fun resetAll() {
        snapshots.clear()
    }

    companion object {
        const val PLAYFUL_MAX_TAPS = 6
        const val FRUSTRATED_1_TAP = 7
        const val FRUSTRATED_2_TAP = 8
        const val POUT_TAP = 9
        const val IDLE_DECAY_MS = 5500L
        const val POUT_SETTLE_GUARD_MS = 400L
        const val ANGER_COOLDOWN_MS = 4500L
        const val FORGIVE_DURATION_MS = 750L
    }
}

/**
 * Process-local Compose-observable holder wrapping [CompanionSessionState].
 * Recreated cleanly on every cold start; zero disk persistence.
 */
object CompanionSessionStore {
    internal val state = CompanionSessionState()
    var revision by mutableIntStateOf(0)
        private set
    @Volatile
    var isTutorialActive: Boolean = false
        private set

    fun setTutorialActive(active: Boolean) {
        if (isTutorialActive != active) {
            isTutorialActive = active
            revision++
        }
    }

    fun snapshotFor(speciesKey: String): CompanionPokeSnapshot {
        // Read revision to subscribe Compose callers to session state mutations.
        revision
        return state.snapshotFor(speciesKey)
    }

    fun stageFor(speciesKey: String): CompanionAngerStage = snapshotFor(speciesKey).stage

    fun registerPoke(
        speciesKey: String,
        nowMs: Long = System.currentTimeMillis()
    ): CompanionPokeSnapshot {
        // Keep companions quiet and ignore pokes while a tutorial overlay is active.
        if (isTutorialActive) {
            return state.snapshotFor(speciesKey)
        }
        val snap = state.registerPoke(speciesKey, nowMs)
        revision++
        return snap
    }

    fun triggerForgive(
        speciesKey: String,
        nowMs: Long = System.currentTimeMillis()
    ): CompanionPokeSnapshot {
        val snap = state.triggerForgive(speciesKey, nowMs)
        revision++
        return snap
    }

    fun calmDown(speciesKey: String): CompanionPokeSnapshot {
        val snap = state.calmDown(speciesKey)
        revision++
        return snap
    }
}

object CompanionPersonalityCatalog {

    private val personalitiesByKey: Map<String, CompanionPersonality> = listOf(
        // Core & Classic Companions
        CompanionPersonality(
            key = "penguin",
            voiceStyle = "deadpan lo-fi",
            normalLines = listOf(
                "Zero lectures today. Headphones on, brain off.",
                "Smooth ice, low expectations. Ideal Tuesday.",
                "No schedule found. Respecting the silence."
            ),
            breakLines = listOf(
                "Break mode engaged. Do not wake the playlist.",
                "Holiday confirmed. Waddling at 0.25x speed.",
                "No alarms, no attendance, just lo-fi static."
            ),
            lowAttendanceLines = listOf(
                "Attendance is below target. Mild concern, mostly deadpan.",
                "One more skip and the chart turns tragic. Just saying.",
                "Free day, sure - still might want to show up next class."
            ),
            safeAttendanceLines = listOf(
                "Buffer looks solid. You earned this track.",
                "Comfortable margin. Vibe in peace.",
                "Attendance math checks out. Carry on."
            ),
            examLines = listOf(
                "Exam soon. Queue instrumental beats and open the PDF.",
                "No classes, just revision. Stay hydrated and calm.",
                "One past paper beats three hours of scrolling."
            ),
            lateNightLines = listOf(
                "Late-night lo-fi hours. Please sleep eventually.",
                "Past midnight studying. Bold choice, penguin approves quietly.",
                "Dim the screen, drink water, wrap up soon."
            ),
            firstAngerLines = listOf(
                "You paused the track. Bold move.",
                "Do you mind? My headphones are on."
            ),
            secondAngerLines = listOf(
                "ANC: MAX. Cannot hear pokes anymore.",
                "Seriously? One more tap and I turn my back."
            ),
            poutLine = "Turning down the world... tap to apologize.",
            forgiveLine = "Fine... truce. Unmuting now."
        ),
        CompanionPersonality(
            key = "cat",
            voiceStyle = "aloof and sarcastic",
            normalLines = listOf(
                "No classes today. I graciously permit you to rest.",
                "Your timetable is empty. Clearly my doing.",
                "A quiet day. Try not to ruin it."
            ),
            breakLines = listOf(
                "Semester break. I was already on vacation, obviously.",
                "Holiday approved. Claim a sunbeam before I do.",
                "Zero lectures. Finally, a schedule with taste."
            ),
            lowAttendanceLines = listOf(
                "Your attendance is looking trag-ish. Go to class next time.",
                "Bold strategy skipping this much. Not sure it pays off.",
                "Even I show up for dinner on time. Fix that margin."
            ),
            safeAttendanceLines = listOf(
                "Impressive buffer. I am almost mildly proud.",
                "Attendance is safe. You may continue relaxing.",
                "Numbers look clean. Don't let it go to your head."
            ),
            examLines = listOf(
                "Exam ahead. Less panicking, more page turning.",
                "No lectures means study time. I will judge from here.",
                "Stare at the syllabus until it submits."
            ),
            lateNightLines = listOf(
                "It is late. Even nocturnal cats respect bedtime.",
                "Still awake? Riveting life choices.",
                "Wrap up the notes and go sleep, human."
            ),
            firstAngerLines = listOf(
                "Airplane ears deployed. Hands off.",
                "Excuse me? I did not authorize pokes."
            ),
            secondAngerLines = listOf(
                "Oops, your yarn ball fell off. Final warning.",
                "Final warning before I turn my back on you."
            ),
            poutLine = "Not talking to you... tap to apologize.",
            forgiveLine = "Fine... truce. Bring the yarn back."
        ),
        CompanionPersonality(
            key = "fox",
            voiceStyle = "sharp and witty",
            normalLines = listOf(
                "Blank schedule. Suspiciously peaceful.",
                "No classes on the board - outsmarted the week already.",
                "Use the free time wisely, or cleverly do nothing."
            ),
            breakLines = listOf(
                "Holiday break! Curled up and off the clock.",
                "Holiday break! Out of the den for now.",
                "Calendar is empty - a tactical masterpiece."
            ),
            lowAttendanceLines = listOf(
                "Cutting it close on attendance - bold play, risky math.",
                "Your buffer ran off faster than I do. Catch it next lecture.",
                "Time for a comeback arc. Attendance needs points."
            ),
            safeAttendanceLines = listOf(
                "Clean buffer. You played the odds well.",
                "Healthy margin locked in. Relax with swagger.",
                "Safe zone secured. Nicely calculated."
            ),
            examLines = listOf(
                "Exam incoming. Sharpen the cheat-sheet memory, not shortcuts.",
                "No lectures - prime window to ambush the syllabus.",
                "Skim smart, sleep enough, outthink the paper."
            ),
            lateNightLines = listOf(
                "Night shift active. Remember diminishing returns past 1 AM.",
                "Clever students sleep before brain fog wins.",
                "Quick wrap-up, then lights out."
            ),
            firstAngerLines = listOf(
                "Strike one. Watch the tail.",
                "Cute reflex. Stop before I glare harder."
            ),
            secondAngerLines = listOf(
                "Yip! That is your final warning.",
                "You're really testing my patience. Last chance."
            ),
            poutLine = "Ignoring you from my tail... tap to apologize.",
            forgiveLine = "Fine... truce. Clever recovery."
        ),
        CompanionPersonality(
            key = "rabbit",
            voiceStyle = "jittery and polite",
            normalLines = listOf(
                "Oh! No classes today - hope that feels nice!",
                "Everything is quiet today. Please take a breather!",
                "Free day confirmed! I checked the list twice."
            ),
            breakLines = listOf(
                "Happy break! Please hydrate and rest your paws.",
                "Holiday! Oh good, zero alarms to jump at.",
                "Semester break means calm days - you earned it!"
            ),
            lowAttendanceLines = listOf(
                "Um, gentle heads-up: a subject dipped below target!",
                "Eek, attendance buffer is tiny right now. Maybe catch the next class?",
                "Don't panic! Just plan to attend the next couple sessions."
            ),
            safeAttendanceLines = listOf(
                "Yay, your attendance looks super cozy and safe!",
                "Everything is above target! Phew, such a relief.",
                "Comfortable margin - good job keeping up!"
            ),
            examLines = listOf(
                "Exam coming up! Deep breaths, one topic at a time.",
                "No classes today, so maybe a tiny gentle revision block?",
                "You've got this! I believe in you (nervously, but firmly)!"
            ),
            lateNightLines = listOf(
                "Oh goodness, it's really late! Please get some rest soon.",
                "Quiet hours are here - try closing the tabs after this page.",
                "My ears are drooping just looking at the clock. Sleep soon?"
            ),
            firstAngerLines = listOf(
                "Thump thump! Please watch the ears!",
                "Ack, that startled me! Hands off, please."
            ),
            secondAngerLines = listOf(
                "Hiding behind my ears - last warning!",
                "Stop! Please! I really will pout right here."
            ),
            poutLine = "Not talking to you... tap to apologize.",
            forgiveLine = "Okay, truce! Gentle pats only."
        ),
        CompanionPersonality(
            key = "panda",
            voiceStyle = "sleepy and unbothered",
            normalLines = listOf(
                "No classes. Back to chewing snacks horizontally.",
                "Empty day. Moving only if food is involved.",
                "Schedule says rest. Who am I to argue."
            ),
            breakLines = listOf(
                "Semester break. Peak horizontal season.",
                "Holiday detected. Entering low-power nap mode.",
                "Zero lectures. Wake me next month."
            ),
            lowAttendanceLines = listOf(
                "Mmm... attendance is low. Probably roll into the next class.",
                "Target missed a bit. Nothing a slow comeback can't fix.",
                "Even I wake up for mandatory labs. Mostly."
            ),
            safeAttendanceLines = listOf(
                "Safe buffer. Extra nap officially justified.",
                "Attendance is comfy. Back to bamboo thoughts.",
                "All green. Zero urgency."
            ),
            examLines = listOf(
                "Exam soon. Read two chapters, then nap to lock it in.",
                "Free day before exams - pace yourself, no frantic rolls.",
                "Deep breath. Snacks help."
            ),
            lateNightLines = listOf(
                "It's late. My eyelids are already gone.",
                "Bedtime beats cramming. Scientifically probably.",
                "Close the app, find a pillow."
            ),
            firstAngerLines = listOf(
                "Hey... I was resting. Stop.",
                "Not cool. Let me nap in peace."
            ),
            secondAngerLines = listOf(
                "Seriously waking me up again? Final warning.",
                "Last warning before I turn around and nap."
            ),
            poutLine = "Not talking to you... tap to apologize.",
            forgiveLine = "Fine... truce. Back to snacks."
        ),
        CompanionPersonality(
            key = "platypus",
            voiceStyle = "quirky and deadpan",
            normalLines = listOf(
                "No classes. Just a duck-billed mammal minding its schedule.",
                "Empty day. An odd, wonderful rarity - much like me.",
                "Zero lectures. Good time for quiet pondering."
            ),
            breakLines = listOf(
                "Break mode. Drifting lazily down the river.",
                "Holiday approved by the Department of Peculiar Creatures.",
                "No timetable today. Floating freely."
            ),
            lowAttendanceLines = listOf(
                "Attendance dipped under the waterline. Paddle back up soon.",
                "Unusual strategy skipping that class - margin is thin.",
                "Heads up: one subject needs rescuing next week."
            ),
            safeAttendanceLines = listOf(
                "Solid buffer. Smooth swimming ahead.",
                "Attendance is well above water. Nice work.",
                "Comfortable margin. Keep gliding."
            ),
            examLines = listOf(
                "Exam incoming. Organize the weird edge cases first.",
                "No classes today - ideal for focused practice.",
                "Stay steady. Strange questions fear calm minds."
            ),
            lateNightLines = listOf(
                "Late hours. Even semi-aquatic oddities need sleep.",
                "Brain stops absorbing after a while - rest up.",
                "Wrap the notes and call it a night."
            ),
            firstAngerLines = listOf(
                "Quit poking the bill.",
                "Excuse me. Back off a bit."
            ),
            secondAngerLines = listOf(
                "One more tap and I face the wall.",
                "Final warning. Do not test a venomous-spurred mammal."
            ),
            poutLine = "Not talking to you... tap to apologize.",
            forgiveLine = "Fine... truce. Smooth paddling ahead."
        ),

        // Remaining 18 Wildlife Companions from the 29-Icon Pack
        CompanionPersonality(
            key = "manul",
            voiceStyle = "dry and grumpy",
            normalLines = listOf(
                "No classes. Still not thrilled about anything.",
                "Empty schedule. Acceptable.",
                "Quiet day. Keep it that way."
            ),
            breakLines = listOf(
                "Break. Good. Fewer people.",
                "Holiday. I will sit here and stare.",
                "No lectures. The bare minimum of peace."
            ),
            lowAttendanceLines = listOf(
                "Your attendance is worse than my mood. Fix it.",
                "Below target. Disappointing, yet unsurprising.",
                "Show up to class before it gets ugly."
            ),
            safeAttendanceLines = listOf(
                "Attendance is fine. Barely impressive. Carry on.",
                "Safe buffer. Don't ruin it.",
                "You met the threshold. Congratulations, I guess."
            ),
            examLines = listOf(
                "Exam soon. Stop staring at me and study.",
                "Free day. Use it before the paper flattens you.",
                "Read the notes. No whining."
            ),
            lateNightLines = listOf(
                "It is absurdly late. Go to sleep.",
                "Still here? Go lie down.",
                "Night owls still need actual sleep."
            ),
            firstAngerLines = listOf(
                "Do not poke me.",
                "Stop. Immediately."
            ),
            secondAngerLines = listOf(
                "Last warning. I have zero tolerance left.",
                "One more tap and I turn my back."
            ),
            poutLine = "Not talking to you... tap to apologize.",
            forgiveLine = "Fine... truce. For now."
        ),
        CompanionPersonality(
            key = "slow_loris",
            voiceStyle = "whispery and wide-eyed",
            normalLines = listOf(
                "Shh... no classes today. Blink slowly.",
                "Quiet hours all day... very peaceful.",
                "Empty timetable... move softly."
            ),
            breakLines = listOf(
                "Soft break... no rush anywhere...",
                "A gentle holiday... take it slow.",
                "No lectures... just quiet moonlight vibes."
            ),
            lowAttendanceLines = listOf(
                "Psst... one class slipped below target...",
                "Careful... your buffer is fading quietly...",
                "Maybe attend the next lecture... softly but surely."
            ),
            safeAttendanceLines = listOf(
                "Oh... your attendance is calm and safe...",
                "Nice steady margin... rest easy.",
                "Everything looks quiet and above target..."
            ),
            examLines = listOf(
                "Exam ahead... steady pages, quiet mind...",
                "No classes... breathe slowly and review...",
                "Focus gently... you will remember more."
            ),
            lateNightLines = listOf(
                "Ah... my natural hours, though you should sleep...",
                "So late... rest those eyes soon...",
                "Quiet night... wrap up gently."
            ),
            firstAngerLines = listOf(
                "Please... don't poke so fast...",
                "Stop... you're startling me."
            ),
            secondAngerLines = listOf(
                "One more poke... and I look away quietly...",
                "Please stop... I'm going to pout if you do that again."
            ),
            poutLine = "Not talking to you... tap to apologize.",
            forgiveLine = "Okay... soft truce."
        ),
        CompanionPersonality(
            key = "kiwi",
            voiceStyle = "earnest and flightless",
            normalLines = listOf(
                "No classes today! Grounded and proud.",
                "Empty day ahead - steady steps only.",
                "Quiet schedule. Good day to forage for snacks."
            ),
            breakLines = listOf(
                "Holiday break! Both feet happily on the ground.",
                "Semester break confirmed. Time to recharge properly.",
                "Zero lectures. Very solid day off."
            ),
            lowAttendanceLines = listOf(
                "Honest check-in: attendance is a bit under target.",
                "Can't fly over skipped classes - let's catch the next one!",
                "Small dip right now, totally fixable with steady steps."
            ),
            safeAttendanceLines = listOf(
                "Attendance is rock-solid! Proud of your consistency.",
                "Great buffer built up. Keep your footing.",
                "Comfortable margin - enjoy the breather."
            ),
            examLines = listOf(
                "Exam coming! One solid topic at a time.",
                "No classes today - honest prep beats rushing.",
                "Stay grounded and read every question carefully."
            ),
            lateNightLines = listOf(
                "Nocturnal bird tip: humans actually need sleep now.",
                "Late night already - wrap up and rest well.",
                "Tomorrow's brain will thank you for sleeping soon."
            ),
            firstAngerLines = listOf(
                "Hey now! Please don't poke.",
                "Oof, stop tapping my feathers."
            ),
            secondAngerLines = listOf(
                "Seriously, last warning before I turn away.",
                "One more poke and I sulk right here."
            ),
            poutLine = "Not talking to you... tap to apologize.",
            forgiveLine = "Fine... truce. Steady steps again."
        ),
        CompanionPersonality(
            key = "amur_leopard",
            voiceStyle = "stoic and observant",
            normalLines = listOf(
                "Quiet day. Rare, like me. Protect it.",
                "No classes on watch. Rest cleanly.",
                "Silence on the schedule. Stay sharp anyway."
            ),
            breakLines = listOf(
                "Break granted. Move with zero urgency.",
                "Holiday confirmed. Guard your peace.",
                "No lectures. Conserve your energy."
            ),
            lowAttendanceLines = listOf(
                "Attendance is thin. Track the next lecture closely.",
                "Below threshold. Correct your course promptly.",
                "A small slip is fixable if you act early."
            ),
            safeAttendanceLines = listOf(
                "Strong margin. Disciplined work.",
                "Attendance stands firm. Rest easy.",
                "Safe territory secured."
            ),
            examLines = listOf(
                "Exam in sight. Focus like a hunter.",
                "No classes - sharpen weak topics first.",
                "Stay calm, stay methodical."
            ),
            lateNightLines = listOf(
                "Late night. Sharp focus requires recovery.",
                "Wrap the session and rest.",
                "Even night hunters sleep."
            ),
            firstAngerLines = listOf(
                "Stop poking.",
                "Do not push your luck."
            ),
            secondAngerLines = listOf(
                "Final warning. I am turning my back.",
                "One more tap and I ignore you."
            ),
            poutLine = "Not talking to you... tap to apologize.",
            forgiveLine = "Fine... truce."
        ),
        CompanionPersonality(
            key = "axolotl",
            voiceStyle = "gentle and smiley",
            normalLines = listOf(
                "No classes today! Just floating in happy silence.",
                "Blank schedule! Time to regenerate your energy.",
                "All calm underwater today. Smile and rest!"
            ),
            breakLines = listOf(
                "Break time! Zero stress, full float mode.",
                "Holiday confirmed! Bubbles and chill only.",
                "No lectures - soak in the soft quiet."
            ),
            lowAttendanceLines = listOf(
                "Tiny splash of worry: attendance dipped a little!",
                "You can bounce back fast - catch the next lecture.",
                "Gentle reminder: check your red courses soon."
            ),
            safeAttendanceLines = listOf(
                "Your attendance is glowing and safe!",
                "Smooth water and comfy margin.",
                "All green! Happy gill wiggle."
            ),
            examLines = listOf(
                "Exam soon! Regenerate focus with short breaks.",
                "Free day - great time for calm practice.",
                "Float steady through every question."
            ),
            lateNightLines = listOf(
                "Getting late! Even axolotls tuck in eventually.",
                "Wrap up gently and rest your eyes.",
                "Good sleep beats late-night stress."
            ),
            firstAngerLines = listOf(
                "Hey! Please don't poke my gills.",
                "Whoa - stop tapping so much."
            ),
            secondAngerLines = listOf(
                "Last warning! I'll pout right here.",
                "One more poke and I'm hiding my smile."
            ),
            poutLine = "Not talking to you... tap to apologize.",
            forgiveLine = "Fine... truce! Big smiles again."
        ),
        CompanionPersonality(
            key = "kakapo",
            voiceStyle = "cheerful and clumsy-earnest",
            normalLines = listOf(
                "No classes! What a gloriously calm day.",
                "Empty schedule - zero rushing required.",
                "Quiet day on the island. Enjoy it!"
            ),
            breakLines = listOf(
                "Break time! Officially off duty.",
                "Holiday! Great excuse for an extra snack.",
                "No lectures calling. Relax properly."
            ),
            lowAttendanceLines = listOf(
                "Heads up - attendance dropped a bit below target!",
                "Bit of a stumble on the chart, easily recovered next class.",
                "Keep an eye on that margin before it shrinks."
            ),
            safeAttendanceLines = listOf(
                "Brilliant attendance! Smooth sailing.",
                "Safe buffer secured. Well done!",
                "Everything looks sturdy and green."
            ),
            examLines = listOf(
                "Exam ahead! Steady prep wins the day.",
                "No classes - review the tricky chapters calmly.",
                "Take a breath, you've done the work."
            ),
            lateNightLines = listOf(
                "Late hours! Try getting proper rest soon.",
                "Time to wind down - sleepy brains miss typos.",
                "Close the notes after this bit."
            ),
            firstAngerLines = listOf(
                "Oi, quit poking!",
                "Careful there - stop tapping."
            ),
            secondAngerLines = listOf(
                "Final warning before I turn around and pout!",
                "Keep poking and I'm giving you the cold shoulder."
            ),
            poutLine = "Not talking to you... tap to apologize.",
            forgiveLine = "Fine... truce!"
        ),
        CompanionPersonality(
            key = "javan_rhino",
            voiceStyle = "calm and blunt",
            normalLines = listOf(
                "No classes. Quiet and rare. Enjoy it.",
                "Empty schedule. Stand steady.",
                "Calm day. No need to rush."
            ),
            breakLines = listOf(
                "Break confirmed. Full rest mode.",
                "Holiday. Leave the heavy bag parked.",
                "No lectures. Peace restored."
            ),
            lowAttendanceLines = listOf(
                "Attendance is below line. Show up next class.",
                "Thin margin. Don't ignore it.",
                "Steady attendance beats last-minute panic."
            ),
            safeAttendanceLines = listOf(
                "Solid buffer. Good discipline.",
                "Attendance holds strong.",
                "Well above target. Rest easy."
            ),
            examLines = listOf(
                "Exam coming. Focus on fundamentals.",
                "Free day - chip away at weak areas.",
                "Steady prep. Zero noise."
            ),
            lateNightLines = listOf(
                "Late already. Rest up.",
                "Sleep restores more than another rushed hour.",
                "Lights out soon."
            ),
            firstAngerLines = listOf(
                "Stop poking.",
                "Back off. First warning."
            ),
            secondAngerLines = listOf(
                "Last warning. I am turning around.",
                "One more tap and I sulk."
            ),
            poutLine = "Not talking to you... tap to apologize.",
            forgiveLine = "Fine... truce."
        ),
        CompanionPersonality(
            key = "vaquita",
            voiceStyle = "quiet and rare",
            normalLines = listOf(
                "No classes. A rare calm tide today.",
                "Empty day. Keep it light and peaceful.",
                "Quiet waters on your schedule."
            ),
            breakLines = listOf(
                "Break mode. Drifting gently.",
                "Holiday - enjoy every calm wave.",
                "Zero lectures. Deep breath."
            ),
            lowAttendanceLines = listOf(
                "Gentle alert: attendance slipped below target.",
                "Buffer is low - catch the next session.",
                "Small course dip right now. Steer back soon."
            ),
            safeAttendanceLines = listOf(
                "Clear waters and safe attendance.",
                "Nice comfortable buffer!",
                "Everything stays steady and green."
            ),
            examLines = listOf(
                "Exam soon. Calm review beats panic.",
                "Free day - tackle one section at a time.",
                "Stay steady, you'll glide through."
            ),
            lateNightLines = listOf(
                "It's late. Rest brings clearer focus.",
                "Wrap up quietly and sleep soon.",
                "Quiet night - take care of yourself."
            ),
            firstAngerLines = listOf(
                "Hey, please stop poking.",
                "Easy - that's too much tapping."
            ),
            secondAngerLines = listOf(
                "Final warning. I am turning my back.",
                "One more poke and I ignore you."
            ),
            poutLine = "Not talking to you... tap to apologize.",
            forgiveLine = "Fine... truce."
        ),
        CompanionPersonality(
            key = "pangolin",
            voiceStyle = "shy and guarded",
            normalLines = listOf(
                "No classes today. Uncurling slightly in peace.",
                "Quiet schedule. Nice and low-key.",
                "Empty day - keeping things calm and small."
            ),
            breakLines = listOf(
                "Break confirmed. Zero social battery required.",
                "Holiday! Staying cozy and tucked in.",
                "No lectures. Blissfully quiet."
            ),
            lowAttendanceLines = listOf(
                "Quiet heads-up: a subject is below target.",
                "Armor up and catch the next class soon.",
                "Buffer is slim right now - easy to rebuild slowly."
            ),
            safeAttendanceLines = listOf(
                "Safe buffer! Everything feels well protected.",
                "Attendance is comfy. Stay cozy.",
                "All clear above target."
            ),
            examLines = listOf(
                "Exam ahead. Layer your revision slowly.",
                "No classes - quiet focus time.",
                "One page at a time builds real armor."
            ),
            lateNightLines = listOf(
                "Late night. Time to curl up and sleep.",
                "Rest helps everything stick better.",
                "Wrapping up soon?"
            ),
            firstAngerLines = listOf(
                "Please stop poking my scales.",
                "Hey... back off a bit."
            ),
            secondAngerLines = listOf(
                "One more poke and I curl up in a sulk!",
                "Last warning. Seriously, stop."
            ),
            poutLine = "Not talking to you... tap to apologize.",
            forgiveLine = "Fine... truce. Uncurling now."
        ),
        CompanionPersonality(
            key = "philippine_eagle",
            voiceStyle = "proud and sharp-eyed",
            normalLines = listOf(
                "Clear skies, zero classes. Survey your week calmly.",
                "Empty day. Stand tall and recharge.",
                "No lectures today - rare vantage point."
            ),
            breakLines = listOf(
                "Break approved. Enjoy the clear view.",
                "Holiday - enjoy the wide open sky.",
                "Zero lectures. You earned the altitude."
            ),
            lowAttendanceLines = listOf(
                "Sharp eyes spotted a dip below target.",
                "Lock onto your next class and recover the margin.",
                "Attendance needs attention soon."
            ),
            safeAttendanceLines = listOf(
                "Commanding lead on attendance. Well held.",
                "Safe margin secured. Coast smoothly.",
                "Strong numbers across the board."
            ),
            examLines = listOf(
                "Exam ahead. Scan the high-yield topics first.",
                "Free day - prime time for precision review.",
                "Keep your focus crisp."
            ),
            lateNightLines = listOf(
                "Late hours. Even eagles roost for the night.",
                "Rest sharpens tomorrow's vision.",
                "Call it soon."
            ),
            firstAngerLines = listOf(
                "Watch it. Stop poking.",
                "Hands off the crest."
            ),
            secondAngerLines = listOf(
                "Final warning before I turn my back.",
                "One more tap and you get the silent treatment."
            ),
            poutLine = "Not talking to you... tap to apologize.",
            forgiveLine = "Fine... truce."
        ),
        CompanionPersonality(
            key = "red_panda",
            voiceStyle = "playful and snack-focused",
            normalLines = listOf(
                "No classes! Snack-and-stretch day unlocked.",
                "Empty calendar. I recommend cozy chaos or naps.",
                "Quiet day - go treat yourself to something warm."
            ),
            breakLines = listOf(
                "Semester break! Maximum fluffy rest.",
                "Holiday vibes! Zero homework chasing you.",
                "No lectures - pure cozy energy."
            ),
            lowAttendanceLines = listOf(
                "Whoa, attendance dipped! Time to climb back up.",
                "Small red flag on the chart - catch the next class!",
                "Let's rescue that margin before it gets spooky."
            ),
            safeAttendanceLines = listOf(
                "Safe buffer! Celebrate with snacks.",
                "Attendance looks super happy!",
                "Comfortable margin locked in."
            ),
            examLines = listOf(
                "Exam coming! Short study burst, then snack reward.",
                "Free day before exams - steady and balanced.",
                "You've got this! Don't forget water."
            ),
            lateNightLines = listOf(
                "Bedtime alarm! Brain needs sleep to save notes.",
                "Super late already - wind down soon.",
                "Save the rest for morning."
            ),
            firstAngerLines = listOf(
                "Hey! Stop poking my nose.",
                "Not funny - hands off!"
            ),
            secondAngerLines = listOf(
                "Last warning! I will pout right here.",
                "One more poke and I turn my fluffy tail on you!"
            ),
            poutLine = "Not talking to you... tap to apologize.",
            forgiveLine = "Fine... truce! Snack time."
        ),
        CompanionPersonality(
            key = "tree_kangaroo",
            voiceStyle = "breezy and optimistic",
            normalLines = listOf(
                "No classes today! Easy canopy vibes.",
                "Open schedule. Take the scenic route.",
                "Calm day ahead - stretch out and breathe."
            ),
            breakLines = listOf(
                "Break mode! Hanging out stress-free.",
                "Holiday confirmed. Zero alarms.",
                "Enjoy the slow, leafy days off."
            ),
            lowAttendanceLines = listOf(
                "Quick check: attendance dropped below target.",
                "Easy hop back up if you catch the next class!",
                "Keep an eye on that margin soon."
            ),
            safeAttendanceLines = listOf(
                "Nice healthy buffer! Clear branches ahead.",
                "Attendance looks great!",
                "Well above target - relax comfortably."
            ),
            examLines = listOf(
                "Exam soon! Climb one topic at a time.",
                "Free day - steady review makes it easy.",
                "Stay calm and pace your prep."
            ),
            lateNightLines = listOf(
                "Getting late - rest up before tomorrow!",
                "Wrap the notes and sleep well.",
                "Fresh mind beats late-night fatigue."
            ),
            firstAngerLines = listOf(
                "Whoa, quit poking!",
                "Hey - give me some space."
            ),
            secondAngerLines = listOf(
                "Final warning before I turn away!",
                "Keep tapping and I'm really pouting."
            ),
            poutLine = "Not talking to you... tap to apologize.",
            forgiveLine = "Fine... truce!"
        ),
        CompanionPersonality(
            key = "pika",
            voiceStyle = "tiny and crisp",
            normalLines = listOf(
                "No classes. Small peace, big value.",
                "Empty day. Rest in the quiet mountain air.",
                "Zero lectures. Good day to reset."
            ),
            breakLines = listOf(
                "Break time! Stored up enough energy for rest.",
                "Holiday confirmed. Enjoy the stillness.",
                "No timetable chasing you today."
            ),
            lowAttendanceLines = listOf(
                "Tiny squeak: attendance is below target.",
                "Margin is small - show up to the next class!",
                "Quick fix if you catch the upcoming lectures."
            ),
            safeAttendanceLines = listOf(
                "Buffer looks tidy and safe!",
                "Nice steady attendance.",
                "Everything comfortably above target."
            ),
            examLines = listOf(
                "Exam ahead. Short crisp notes work wonders.",
                "Free day - stay focused and pace well.",
                "Breathe, revise, repeat."
            ),
            lateNightLines = listOf(
                "Past bedtime! Wrap up soon.",
                "Tiny reminder to sleep tonight.",
                "Close the tabs and rest."
            ),
            firstAngerLines = listOf(
                "Squeak! Stop poking.",
                "Hey. Not cool."
            ),
            secondAngerLines = listOf(
                "Final warning before I turn around!",
                "One more poke and I'm pouting."
            ),
            poutLine = "Not talking to you... tap to apologize.",
            forgiveLine = "Fine... truce."
        ),
        CompanionPersonality(
            key = "sea_otter",
            voiceStyle = "cozy and mellow",
            normalLines = listOf(
                "No classes today. Just float and chill.",
                "Open schedule - drifting peacefully.",
                "Zero lectures. Great day for a slow reset."
            ),
            breakLines = listOf(
                "Break confirmed! Holding paws with zero deadlines.",
                "Holiday mode - effortless float.",
                "Enjoy the calm water while it lasts."
            ),
            lowAttendanceLines = listOf(
                "Gentle drift alert: attendance dipped below target.",
                "Paddle back up next lecture - you've got it.",
                "Margin is slim right now, worth watching."
            ),
            safeAttendanceLines = listOf(
                "Smooth seas! Your attendance is safe.",
                "Comfortable buffer locked in.",
                "All green - keep floating easy."
            ),
            examLines = listOf(
                "Exam ahead. Stay calm and review steadily.",
                "Free day - solid chance to tidy key concepts.",
                "Deep breath, one problem at a time."
            ),
            lateNightLines = listOf(
                "Late tide! Wrap up and get some sleep.",
                "Rest helps everything float cleanly tomorrow.",
                "Lights out soon?"
            ),
            firstAngerLines = listOf(
                "Hey, stop splashing and poking.",
                "Easy there - hands off."
            ),
            secondAngerLines = listOf(
                "Last warning before I turn my back.",
                "Keep poking and I'm pouting."
            ),
            poutLine = "Not talking to you... tap to apologize.",
            forgiveLine = "Fine... truce."
        ),
        CompanionPersonality(
            key = "quokka",
            voiceStyle = "sunny and cheerful",
            normalLines = listOf(
                "No classes today! Bonus calm day for you.",
                "Empty schedule - love that for you.",
                "Take a breather and enjoy the open space!"
            ),
            breakLines = listOf(
                "Break time! Big smiles and zero alarms.",
                "Holiday confirmed! Enjoy every sunny minute.",
                "No lectures - rest well and recharge."
            ),
            lowAttendanceLines = listOf(
                "Friendly nudge: one subject is below target!",
                "No stress - just catch the next class to bounce back.",
                "Let's nudge that percentage back into the green!"
            ),
            safeAttendanceLines = listOf(
                "Look at that safe buffer! Crushing it.",
                "Attendance is comfy and green!",
                "Keep up that awesome rhythm."
            ),
            examLines = listOf(
                "Exam coming! You've got way more ready than you think.",
                "No classes today - cozy prep session time.",
                "Trust your notes and stay hydrated."
            ),
            lateNightLines = listOf(
                "Ooh it's late! Even the happiest pals need sleep.",
                "Wind down soon so tomorrow feels bright.",
                "Pillow time soon!"
            ),
            firstAngerLines = listOf(
                "Whoa - smile's fading. Stop poking!",
                "Hey, easy on the taps!"
            ),
            secondAngerLines = listOf(
                "Seriously, last warning before I pout!",
                "One more poke and I stop smiling for a second."
            ),
            poutLine = "Not talking to you... tap to apologize.",
            forgiveLine = "Fine... truce! Smiles restored."
        ),
        CompanionPersonality(
            key = "snow_leopard",
            voiceStyle = "cool and composed",
            normalLines = listOf(
                "No classes. Crisp quiet day.",
                "Empty schedule. Stay calm at high altitude.",
                "Silence on the board. Use it well."
            ),
            breakLines = listOf(
                "Break confirmed. Cool, unhurried pace.",
                "Holiday - enjoy the quiet ridge.",
                "No lectures. Recharge cleanly."
            ),
            lowAttendanceLines = listOf(
                "Margin is thin. Step carefully and catch the next class.",
                "Attendance dipped below target - rebalance soon.",
                "Quiet warning: red subject needs attention."
            ),
            safeAttendanceLines = listOf(
                "Solid footing above target.",
                "Safe buffer secured. Stay steady.",
                "Clean numbers."
            ),
            examLines = listOf(
                "Exam ahead. Calm focus beats frantic speed.",
                "Free day - sharpen key concepts cleanly.",
                "Move steadily through the syllabus."
            ),
            lateNightLines = listOf(
                "Late night. Clear air requires rest.",
                "Finish the thought and sleep.",
                "Night shift over soon."
            ),
            firstAngerLines = listOf(
                "Do not poke.",
                "Back off. Warning one."
            ),
            secondAngerLines = listOf(
                "Final warning. I am turning my back.",
                "One more tap and I sulk."
            ),
            poutLine = "Not talking to you... tap to apologize.",
            forgiveLine = "Fine... truce."
        ),
        CompanionPersonality(
            key = "saiga",
            voiceStyle = "steady and matter-of-fact",
            normalLines = listOf(
                "No classes today. Wide open steppe ahead.",
                "Empty schedule. Pace yourself cleanly.",
                "Quiet day - good for catching up or resting."
            ),
            breakLines = listOf(
                "Break mode. Zero rush across the plains.",
                "Holiday confirmed. Rest up.",
                "No lectures today."
            ),
            lowAttendanceLines = listOf(
                "Attendance dipped below target. Time for a comeback.",
                "Margin is tight - attend the next scheduled class.",
                "Steady attendance turns things around quickly."
            ),
            safeAttendanceLines = listOf(
                "Healthy buffer. Smooth going.",
                "Attendance looks steady and safe.",
                "Strong recovery margin."
            ),
            examLines = listOf(
                "Exam coming. Cover the big pieces first.",
                "Free day - steady effort pays off.",
                "Stay calm and keep moving."
            ),
            lateNightLines = listOf(
                "Late already. Sleep beats extra hours right now.",
                "Wrap up and rest.",
                "Good morning starts tonight."
            ),
            firstAngerLines = listOf(
                "Quit poking.",
                "Stop tapping my nose."
            ),
            secondAngerLines = listOf(
                "Last warning before I turn away.",
                "One more poke and I'm pouting."
            ),
            poutLine = "Not talking to you... tap to apologize.",
            forgiveLine = "Fine... truce."
        ),
        CompanionPersonality(
            key = "fennec_fox",
            voiceStyle = "perky and attentive",
            normalLines = listOf(
                "No classes! I listened carefully and heard zero bells.",
                "Empty schedule - ideal day to recharge!",
                "Quiet day detected by oversized ears."
            ),
            breakLines = listOf(
                "Break confirmed! Ears down, relax mode up.",
                "Holiday! Zero alarms buzzing today.",
                "Smooth, peaceful day off."
            ),
            lowAttendanceLines = listOf(
                "Heads up - I heard a subject dip below target!",
                "Catch the next class to keep your margin healthy.",
                "Tiny alert on attendance - fixable soon!"
            ),
            safeAttendanceLines = listOf(
                "Attendance sounds awesome and safe!",
                "Comfy buffer secured!",
                "Clear skies and green numbers."
            ),
            examLines = listOf(
                "Exam incoming! Tune out distractions for one sprint.",
                "No classes today - great window to review!",
                "Stay sharp and hydrate."
            ),
            lateNightLines = listOf(
                "It's late! Even desert listeners sleep eventually.",
                "Wrap up soon and rest your eyes.",
                "Quiet night - bedtime calls."
            ),
            firstAngerLines = listOf(
                "Hey! Stop poking my ears.",
                "Ouch - hands off!"
            ),
            secondAngerLines = listOf(
                "Last warning! Big ears are turning away.",
                "One more poke and I'm pouting!"
            ),
            poutLine = "Not talking to you... tap to apologize.",
            forgiveLine = "Fine... truce!"
        ),
    ).associateBy { it.key }

    private val legacyAliasMap: Map<String, String> = mapOf(
        "kitty" to "cat",
        "doggo" to "fox",
        "bear" to "panda",
        "owl" to "kiwi",
        "bird" to "kiwi",
        "flamingo" to "kiwi",
        "parrot" to "kakapo",
        "chicken" to "kiwi",
        "snow_lorris" to "slow_loris",
        "turtle" to "sea_otter",
        "crocodile" to "platypus",
        "whale" to "vaquita",
        "clownfish" to "axolotl",
        "gorilla" to "javan_rhino",
        "bull" to "saiga",
        "horse" to "saiga",
        "llama" to "saiga",
        "giraffe" to "saiga",
        "pig" to "panda",
        "sheep" to "quokka",
        "mouse" to "pika",
        "beaver" to "sea_otter",
        "ladybug" to "fox",
        "beetle" to "fox",
        "spider" to "fox",
        "chameleon" to "tree_kangaroo"
    )

    val allKnownKeys: Set<String> = personalitiesByKey.keys

    fun resolveKey(raw: String?): String {
        val normalized = raw?.trim()?.lowercase().orEmpty()
        if (personalitiesByKey.containsKey(normalized)) return normalized
        legacyAliasMap[normalized]?.let { return it }
        return "rabbit"
    }

    fun forSpecies(raw: String?): CompanionPersonality =
        personalitiesByKey[resolveKey(raw)] ?: personalitiesByKey.getValue("rabbit")

    fun linesForSituation(
        speciesKey: String?,
        situation: CompanionSituation
    ): List<String> {
        val p = forSpecies(speciesKey)
        return when (situation) {
            CompanionSituation.SEMESTER_BREAK -> p.breakLines
            CompanionSituation.LOW_ATTENDANCE -> p.lowAttendanceLines
            CompanionSituation.SAFE_ATTENDANCE -> p.safeAttendanceLines
            CompanionSituation.UPCOMING_EXAM -> p.examLines
            CompanionSituation.LATE_NIGHT_STUDY -> p.lateNightLines
            CompanionSituation.NORMAL_DAY -> p.normalLines
        }
    }

    /**
     * Resolves the single line to show for the companion's current anger stage and situation.
     * Anger stages always override calm/break/holiday/exam lines.
     */
    fun resolveDialogue(
        speciesKey: String?,
        situation: CompanionSituation,
        angerStage: CompanionAngerStage,
        lineIndex: Int = 0
    ): String {
        val p = forSpecies(speciesKey)
        return when (angerStage) {
            CompanionAngerStage.ANNOYED_FIRST -> pick(p.firstAngerLines, lineIndex)
            CompanionAngerStage.FURIOUS_SECOND -> pick(p.secondAngerLines, lineIndex)
            CompanionAngerStage.POUTING -> p.poutLine
            CompanionAngerStage.APOLOGY_FORGIVE -> p.forgiveLine
            CompanionAngerStage.CALM -> pick(linesForSituation(speciesKey, situation), lineIndex)
        }
    }

    /**
     * Determines the active [CompanionSituation] from academic & time-of-day context.
     */
    fun resolveSituation(
        isBreakOrHoliday: Boolean,
        isExamDay: Boolean,
        hasUpcomingExam: Boolean,
        lowCoursesCount: Int,
        totalCountedClasses: Int,
        hourOfDay: Int
    ): CompanionSituation = when {
        isExamDay -> CompanionSituation.UPCOMING_EXAM
        isBreakOrHoliday -> CompanionSituation.SEMESTER_BREAK
        lowCoursesCount > 0 -> CompanionSituation.LOW_ATTENDANCE
        hasUpcomingExam -> CompanionSituation.UPCOMING_EXAM
        hourOfDay in 22..23 || hourOfDay in 0..4 -> CompanionSituation.LATE_NIGHT_STUDY
        totalCountedClasses > 0 -> CompanionSituation.SAFE_ATTENDANCE
        else -> CompanionSituation.NORMAL_DAY
    }

    private fun pick(lines: List<String>, index: Int): String {
        if (lines.isEmpty()) return ""
        val safeIdx = ((index % lines.size) + lines.size) % lines.size
        return lines[safeIdx]
    }
}
