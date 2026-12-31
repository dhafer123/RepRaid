package com.dhafer.repraid.camera

import android.database.sqlite.SQLiteDiskIOException
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhafer.repraid.bosses.CouchGolemOpponent
import com.dhafer.repraid.bosses.Opponent
import com.dhafer.repraid.fight.Boss
import com.dhafer.repraid.fight.BossMove
import com.dhafer.repraid.fight.Fight
import com.dhafer.repraid.fight.Hit
import com.dhafer.repraid.fight.HitStrength
import com.dhafer.repraid.fight.SnoozeSlime
import com.dhafer.repraid.fight.SnoozeSlimeSprites
import com.dhafer.repraid.history.FakeFinishedFightDao
import com.dhafer.repraid.history.FightHistory
import com.dhafer.repraid.history.FinishedFight
import com.dhafer.repraid.history.FinishedFightDao
import com.dhafer.repraid.levels.Level
import com.dhafer.repraid.levels.LevelGain
import com.dhafer.repraid.levels.Levels
import com.dhafer.repraid.levels.Muscles
import com.dhafer.repraid.pose.FakeBodyTracker
import com.dhafer.repraid.pose.LEFT_WRIST
import com.dhafer.repraid.pose.RIGHT_WRIST
import com.dhafer.repraid.pose.ViewProblem
import com.dhafer.repraid.pose.bodyWithKnees
import com.dhafer.repraid.pose.pushUpBody
import com.dhafer.repraid.pose.standingBody
import com.dhafer.repraid.pose.with
import com.dhafer.repraid.record.readWorkout
import com.dhafer.repraid.reps.Depth
import com.dhafer.repraid.reps.Exercise
import com.dhafer.repraid.reps.FormTip
import com.dhafer.repraid.reps.SetStage
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** The whole way from a camera picture to the number on the screen. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class LiveRepsTest {

    private val owner = object : LifecycleOwner {
        override val lifecycle: Lifecycle get() = error("The fake camera doesn't need it")
    }
    private val camera = FakeFrontCamera()
    private val tracker = FakeBodyTracker()
    private val savedFights = FakeFinishedFightDao()
    private var timeMs = 0L

    private fun TestScope.newViewModel(exercise: Exercise = Exercise.Squats) =
        // A new tracker each time, because leaving the screen closes the old one.
        slimeFight(camera, exercise, UnconfinedTestDispatcher(testScheduler), history = history()) {
            FakeBodyTracker().also { it.bodyIn = tracker.bodyIn }
        }

    private fun TestScope.history() =
        FightHistory(savedFights, CoroutineScope(UnconfinedTestDispatcher(testScheduler)))

    /** Shows the same knee angle for a while, at 20 pictures per second. */
    private fun hold(degrees: Float, forMs: Long = 500) {
        kneeAngle = degrees
        repeat((forMs / 50).toInt()) {
            camera.takePicture(timeMs)
            timeMs += 50
        }
    }

    private var kneeAngle = 155f

    /** Stands still until the countdown is over. */
    private fun getReady() = hold(155f, forMs = 4_000)

    private fun squat() {
        hold(60f)
        hold(155f)
    }

    @Test
    fun `recorded sets, played through the camera, are counted right`() {
        val sets = mapOf(
            "workout-2026-12-29-204706.csv" to 10,
            "workout-2026-12-29-204803.csv" to 7,
            "workout-2026-12-29-205429.csv" to 18, // 19 squats, but the 18th beats the boss.
        )
        val counted = sets.mapValues { (name, _) ->
            var count = -1
            runTest(UnconfinedTestDispatcher()) {
                val pictures = readWorkout(javaClass.getResource("/workouts/$name")!!.readText())
                val bodies = pictures.associate { it.timeMs to it.body }
                // These sets are older than the countdown, so somebody else stands still for it first.
                tracker.bodyIn = { if (it < 0) standingBody() else bodies[it] }
                val viewModel = newViewModel()
                backgroundScope.launch { viewModel.runCamera(owner) }
                for (beforeMs in -4_000L until 0 step 50) camera.takePicture(beforeMs)
                assertEquals(SetStage.Started, viewModel.stage.value)
                pictures.forEach { camera.takePicture(it.timeMs) }
                count = viewModel.reps.value
            }
            count
        }
        assertEquals(sets, counted)
    }

    @Test
    fun `the number goes up when the player is back up`() = runTest(UnconfinedTestDispatcher()) {
        tracker.bodyIn = { bodyWithKnees(kneeAngle, kneeAngle) }
        val viewModel = newViewModel()
        backgroundScope.launch { viewModel.runCamera(owner) }

        getReady()
        hold(60f)
        assertEquals(0, viewModel.reps.value)
        hold(155f)
        assertEquals(1, viewModel.reps.value)
    }

    @Test
    fun `the score is for the newest squat, and a new fight clears it`() = runTest(UnconfinedTestDispatcher()) {
        tracker.bodyIn = { bodyWithKnees(kneeAngle, kneeAngle) }
        val viewModel = newViewModel()
        backgroundScope.launch { viewModel.runCamera(owner) }

        hold(155f)
        squat() // Too early to count, so it gets no score either.
        getReady()
        assertNull(viewModel.form.value)

        hold(100f)
        hold(155f)
        assertEquals(FormTip.GoLower, viewModel.form.value?.tip)

        squat()
        assertEquals(90, viewModel.form.value?.points) // Deep and upright, but it was a drop.
        assertNull(viewModel.form.value?.tip)

        viewModel.startNewFight()
        hold(155f)
        assertNull(viewModel.form.value)
    }

    @Test
    fun `each rep hits the boss, and a new fight starts with full health`() = runTest(UnconfinedTestDispatcher()) {
        tracker.bodyIn = { bodyWithKnees(kneeAngle, kneeAngle) }
        val viewModel = newViewModel()
        backgroundScope.launch { viewModel.runCamera(owner) }

        hold(155f)
        squat() // Before the start, so the boss doesn't feel it.
        getReady()
        assertEquals(Fight(SnoozeSlime), viewModel.fight.value)

        squat()
        assertEquals(Hit(22, HitStrength.Critical), viewModel.fight.value.lastHit)
        hold(100f)
        hold(155f)
        assertEquals(Hit(5, HitStrength.Weak), viewModel.fight.value.lastHit)
        assertEquals(500 - 22 - 5, viewModel.fight.value.bossHealth)

        viewModel.startNewFight()
        hold(155f)
        assertEquals(Fight(SnoozeSlime), viewModel.fight.value)
    }

    @Test
    fun `behind the versus intro nobody counts down, and a new fight waits for it`() = runTest(UnconfinedTestDispatcher()) {
        tracker.bodyIn = { bodyWithKnees(kneeAngle, kneeAngle) }
        val viewModel = newViewModel()
        viewModel.isOnHold = true
        backgroundScope.launch { viewModel.runCamera(owner) }

        getReady()
        assertTrue(viewModel.stage.value is SetStage.GetInPosition)
        viewModel.isOnHold = false
        hold(155f, forMs = 1_000)
        assertEquals(SetStage.Countdown(3), viewModel.stage.value) // Not a part of it already gone.
        getReady()
        squat()
        assertEquals(1, viewModel.reps.value)

        viewModel.isOnHold = true
        viewModel.startNewFight()
        getReady()
        squat()
        assertTrue(viewModel.stage.value is SetStage.GetInPosition)
        assertEquals(0, viewModel.reps.value)
        assertEquals(Fight(SnoozeSlime), viewModel.fight.value)
    }

    @Test
    fun `each rep hits the chosen boss, also in the next fight`() = runTest(UnconfinedTestDispatcher()) {
        tracker.bodyIn = { bodyWithKnees(kneeAngle, kneeAngle) }
        val opponent = Opponent("test", Boss(health = 20), SnoozeSlimeSprites)
        val viewModel = fightAgainst(opponent, camera, Exercise.Squats, UnconfinedTestDispatcher(testScheduler)) { tracker }
        backgroundScope.launch { viewModel.runCamera(owner) }

        hold(155f)
        getReady()
        assertEquals(20, viewModel.fight.value.bossHealth)
        squat() // 22 for a clean one.
        assertTrue(viewModel.fight.value.isWon)

        viewModel.startNewFight()
        hold(155f)
        assertEquals(Fight(opponent.boss), viewModel.fight.value)
    }

    @Test
    fun `Couch Golem eats when the player rests, but not during a pause`() = runTest(UnconfinedTestDispatcher()) {
        var isAway = false
        tracker.bodyIn = { if (isAway) null else bodyWithKnees(kneeAngle, kneeAngle) }
        val viewModel =
            fightAgainst(CouchGolemOpponent, camera, Exercise.Squats, UnconfinedTestDispatcher(testScheduler)) { tracker }
        backgroundScope.launch { viewModel.runCamera(owner) }
        fun health() = viewModel.fight.value.bossHealth

        getReady()
        hold(155f, forMs = 8_000)
        assertEquals(750, health()) // Nothing to get back yet.
        repeat(4) { squat() }
        assertEquals(750 - 22 - 24 - 26 - 28, health())

        isAway = true
        hold(155f, forMs = 20_000)
        assertTrue(viewModel.stage.value is SetStage.GetInPosition)
        isAway = false
        getReady()
        assertEquals(SetStage.Started, viewModel.stage.value)
        assertEquals(650, health())

        hold(155f, forMs = 5_000)
        assertEquals(650, health())
        hold(155f, forMs = 2_000)
        assertEquals(670, health())
        assertEquals(BossMove.Snack, viewModel.fight.value.bossMove)
        assertEquals(4, viewModel.fight.value.combo)
        hold(155f, forMs = 20_000)
        assertEquals(670, health()) // One snack for each break.
        assertEquals(4, viewModel.reps.value)
    }

    private var height = 1f

    /** Holds the shoulders at this height for a while: 1 is with straight arms. */
    private fun holdPushUp(shoulders: Float, forMs: Long = 500) {
        height = shoulders
        hold(kneeAngle, forMs)
    }

    @Test
    fun `push-ups are counted and scored`() = runTest(UnconfinedTestDispatcher()) {
        tracker.bodyIn = { pushUpBody(height) }
        val viewModel = newViewModel(Exercise.PushUps)
        backgroundScope.launch { viewModel.runCamera(owner) }
        holdPushUp(1f, forMs = 4_000)
        assertEquals(SetStage.Started, viewModel.stage.value)
        holdPushUp(0.4f)
        holdPushUp(1f)
        assertEquals(1, viewModel.reps.value)
        assertEquals(90, viewModel.form.value?.points) // Deep and straight, but it was a drop.

        holdPushUp(0.68f)
        holdPushUp(1f)
        assertEquals(2, viewModel.reps.value)
        assertEquals(FormTip.GoLower, viewModel.form.value?.tip)

        viewModel.startNewFight()
        holdPushUp(1f, forMs = 50)
        assertEquals(0, viewModel.reps.value)
        assertTrue(viewModel.stage.value is SetStage.GetInPosition)
    }

    @Test
    fun `push-ups don't count as squats`() = runTest(UnconfinedTestDispatcher()) {
        tracker.bodyIn = { pushUpBody(height) }
        val viewModel = newViewModel(Exercise.Squats)
        backgroundScope.launch { viewModel.runCamera(owner) }
        holdPushUp(1f, forMs = 5_000)
        holdPushUp(0.4f)
        holdPushUp(1f)
        assertEquals(0, viewModel.reps.value)
    }

    @Test
    fun `getting ready close to the phone doesn't count or change anything`() = runTest(UnconfinedTestDispatcher()) {
        var isClose = true
        // So close that everything is twice as big and the hands are below the picture.
        val close = pushUpBody(height = 2f).with(LEFT_WRIST, RIGHT_WRIST) { it.copy(pictureY = 1.1f) }
        tracker.bodyIn = { if (isClose) close else pushUpBody(height) }
        val viewModel = newViewModel(Exercise.PushUps)
        backgroundScope.launch { viewModel.runCamera(owner) }
        hold(kneeAngle, forMs = 2_000)
        assertEquals(SetStage.GetInPosition(ViewProblem.TooClose), viewModel.stage.value)

        isClose = false
        holdPushUp(1f, forMs = 15_000)
        assertEquals(SetStage.Started, viewModel.stage.value)
        assertEquals(0, viewModel.reps.value)
        holdPushUp(0.4f)
        holdPushUp(1f)
        assertEquals(1, viewModel.reps.value)
    }

    @Test
    fun `leaning before the knees bend still gets the chest tip`() = runTest(UnconfinedTestDispatcher()) {
        var lean = 0f
        tracker.bodyIn = { bodyWithKnees(kneeAngle, kneeAngle, lean = lean) }
        val viewModel = newViewModel()
        backgroundScope.launch { viewModel.runCamera(owner) }
        getReady()

        lean = 55f
        hold(155f, forMs = 2_000)
        squat()
        assertEquals(FormTip.ChestUp, viewModel.form.value?.tip)

        lean = 10f
        squat()
        assertNull(viewModel.form.value?.tip)
    }

    @Test
    fun `lifting one knee after the other counts nothing`() = runTest(UnconfinedTestDispatcher()) {
        var liftsLeft = true
        tracker.bodyIn = { if (liftsLeft) bodyWithKnees(80f, 155f) else bodyWithKnees(155f, 80f) }
        val viewModel = newViewModel()
        backgroundScope.launch { viewModel.runCamera(owner) }

        getReady()
        repeat(20) {
            hold(155f)
            liftsLeft = !liftsLeft
        }
        assertEquals(0, viewModel.reps.value)
    }

    @Test
    fun `a new fight starts from 0`() = runTest(UnconfinedTestDispatcher()) {
        tracker.bodyIn = { bodyWithKnees(kneeAngle, kneeAngle) }
        val viewModel = newViewModel()
        backgroundScope.launch { viewModel.runCamera(owner) }
        getReady()
        repeat(3) { squat() }
        assertEquals(3, viewModel.reps.value)

        viewModel.startNewFight()
        hold(155f)
        assertEquals(0, viewModel.reps.value)
        getReady()
        squat()
        assertEquals(1, viewModel.reps.value)
    }

    @Test
    fun `a new fight asked for halfway down doesn't count that squat`() = runTest(UnconfinedTestDispatcher()) {
        tracker.bodyIn = { bodyWithKnees(kneeAngle, kneeAngle) }
        val viewModel = newViewModel()
        backgroundScope.launch { viewModel.runCamera(owner) }
        getReady()
        hold(60f)

        viewModel.startNewFight() // Bending down to the phone to tap the button.
        hold(60f)
        getReady()
        assertEquals(0, viewModel.reps.value)
    }

    @Test
    fun `leaving the screen pauses the fight, and it goes on after a countdown`() = runTest(UnconfinedTestDispatcher()) {
        tracker.bodyIn = { bodyWithKnees(kneeAngle, kneeAngle) }
        val viewModel = newViewModel()
        val screen = launch { viewModel.runCamera(owner) }
        getReady()
        repeat(2) { squat() }
        hold(60f)
        screen.cancelAndJoin()
        val fight = viewModel.fight.value

        timeMs += 5_000
        backgroundScope.launch { viewModel.runCamera(owner) }
        hold(155f)
        assertTrue(viewModel.stage.value is SetStage.GetInPosition)
        getReady()
        assertEquals(SetStage.Started, viewModel.stage.value)
        assertEquals(2, viewModel.reps.value) // The half squat is forgotten.
        assertEquals(fight, viewModel.fight.value)
        squat()
        assertEquals(3, viewModel.reps.value)
    }

    @Test
    fun `turning the phone doesn't pause the fight`() = runTest(UnconfinedTestDispatcher()) {
        tracker.bodyIn = { bodyWithKnees(kneeAngle, kneeAngle) }
        val viewModel = newViewModel()
        val screen = launch { viewModel.runCamera(owner) }
        getReady()
        squat()
        screen.cancelAndJoin()

        timeMs += 1_500 // The camera starts again.
        backgroundScope.launch { viewModel.runCamera(owner) }
        hold(155f)
        assertEquals(SetStage.Started, viewModel.stage.value)
        squat()
        assertEquals(2, viewModel.reps.value)
    }

    @Test
    fun `leaving the view pauses the fight and keeps everything`() = runTest(UnconfinedTestDispatcher()) {
        var isAway = false
        tracker.bodyIn = { if (isAway) null else bodyWithKnees(kneeAngle, kneeAngle) }
        val viewModel = newViewModel()
        backgroundScope.launch { viewModel.runCamera(owner) }
        getReady()
        repeat(3) { squat() }
        val fight = viewModel.fight.value
        assertEquals(500 - 22 - 24 - 26, fight.bossHealth)

        isAway = true
        hold(155f, forMs = 2_500)
        assertEquals(SetStage.Started, viewModel.stage.value)
        hold(155f, forMs = 60_000)
        assertEquals(SetStage.GetInPosition(ViewProblem.Nobody), viewModel.stage.value)

        isAway = false
        hold(155f, forMs = 1_000)
        assertEquals(SetStage.Countdown(3), viewModel.stage.value)
        squat() // Too early, like at the first start.
        getReady()
        assertEquals(3, viewModel.reps.value)
        assertEquals(fight, viewModel.fight.value)

        squat() // The combo goes on too.
        assertEquals(4, viewModel.reps.value)
        assertEquals(Hit(28, HitStrength.Critical), viewModel.fight.value.lastHit)
    }

    @Test
    fun `a whole fight, from the start to the victory and into the next one`() = runTest(UnconfinedTestDispatcher()) {
        var isAway = false
        tracker.bodyIn = { if (isAway) null else bodyWithKnees(kneeAngle, kneeAngle) }
        val viewModel = newViewModel()
        backgroundScope.launch { viewModel.runCamera(owner) }
        getReady()
        repeat(17) { squat() }
        assertFalse(viewModel.fight.value.isWon)
        squat()
        assertTrue(viewModel.fight.value.isWon)
        assertEquals(Depth.Up, viewModel.depth.value)

        // The winner does one more, and then walks to the phone. The result stays on the screen.
        squat()
        isAway = true
        hold(155f, forMs = 10_000)
        assertEquals(SetStage.Started, viewModel.stage.value)
        assertEquals(18, viewModel.reps.value)

        viewModel.startNewFight()
        hold(155f, forMs = 50)
        assertEquals(0, viewModel.reps.value)
        assertNull(viewModel.form.value)
        assertEquals(Fight(SnoozeSlime), viewModel.fight.value)
        isAway = false
        getReady()
        squat()
        assertEquals(1, viewModel.reps.value)
        assertEquals(478, viewModel.fight.value.bossHealth)
    }

    @Test
    fun `the numbers at the end are from this fight only`() = runTest(UnconfinedTestDispatcher()) {
        tracker.bodyIn = { bodyWithKnees(kneeAngle, kneeAngle) }
        val viewModel = newViewModel()
        backgroundScope.launch { viewModel.runCamera(owner) }
        val scores = mutableListOf<Int>()
        fun rep(degrees: Float) {
            hold(degrees)
            hold(155f)
            scores += viewModel.form.value!!.points
        }

        getReady()
        repeat(3) { rep(60f) }
        rep(100f) // Shallow, so it ends the combo.
        while (!viewModel.fight.value.isWon) rep(60f)
        assertEquals(scores.size, viewModel.reps.value)
        assertEquals(scores.average().roundToInt(), viewModel.fight.value.formScore)
        assertTrue(scores.toSet().size > 1)
        assertEquals(scores.size - 4, viewModel.fight.value.bestCombo)

        viewModel.startNewFight()
        getReady()
        rep(100f)
        assertEquals(scores.last(), viewModel.fight.value.formScore)
        assertEquals(0, viewModel.fight.value.bestCombo)
        assertEquals(1, viewModel.reps.value)
    }

    @Test
    fun `each won fight is saved once, with the numbers of the victory`() = runTest(UnconfinedTestDispatcher()) {
        tracker.bodyIn = { bodyWithKnees(kneeAngle, kneeAngle) }
        val viewModel = newViewModel()
        backgroundScope.launch { viewModel.runCamera(owner) }
        val start = System.currentTimeMillis()

        getReady()
        hold(100f) // Shallow, so the combo is shorter than the fight.
        hold(155f)
        while (!viewModel.fight.value.isWon) {
            assertEquals(0, savedFights.observeAll().value.size)
            squat()
        }
        val first = savedFights.observeAll().value.single()
        assertEquals("snooze-slime", first.bossId)
        assertEquals(Exercise.Squats, first.exercise)
        assertEquals(viewModel.reps.value, first.reps)
        assertEquals(viewModel.fight.value.formScore, first.formScore)
        assertEquals(viewModel.fight.value.bestCombo, first.bestCombo)
        assertEquals(first.reps - 1, first.bestCombo)
        assertTrue(first.finishedAt in start..System.currentTimeMillis())

        squat() // The winner does one more.
        assertEquals(1, savedFights.observeAll().value.size)

        viewModel.startNewFight()
        getReady()
        repeat(18) { squat() }
        assertEquals(listOf(18, first.reps), savedFights.observeAll().value.map { it.reps })
    }

    @Test
    fun `a won fight raises the level of its muscles, and the next one goes on from there`() =
        runTest(UnconfinedTestDispatcher()) {
            // The arms are far ahead, which must not change anything for the legs.
            repeat(20) { savedFights.insert(FinishedFight(0, 1_000, "snooze-slime", Exercise.PushUps, 24, 88, 7)) }
            tracker.bodyIn = { bodyWithKnees(kneeAngle, kneeAngle) }
            val viewModel = newViewModel()
            backgroundScope.launch { viewModel.runCamera(owner) }

            getReady()
            repeat(17) { squat() }
            assertNull(viewModel.levelGain.value)
            squat()
            val xp = 100 + viewModel.fight.value.formScore!!
            assertEquals(LevelGain(Muscles.Legs, xp, before = Level(0)), viewModel.levelGain.value)
            squat() // The winner does one more.
            assertEquals(LevelGain(Muscles.Legs, xp, before = Level(0)), viewModel.levelGain.value)

            viewModel.startNewFight()
            getReady()
            assertNull(viewModel.levelGain.value)
            repeat(18) { squat() }
            assertEquals(Level(xp), viewModel.levelGain.value?.before)
            assertEquals(Level(2 * xp), Levels(savedFights.observeAll().value).legs)
        }

    @Test
    fun `a fight can be won when the saved ones can't be read`() = runTest(UnconfinedTestDispatcher()) {
        val broken = object : FinishedFightDao by savedFights {
            override fun observeAll() = flow<List<FinishedFight>> { throw SQLiteDiskIOException() }
        }
        tracker.bodyIn = { bodyWithKnees(kneeAngle, kneeAngle) }
        val viewModel = slimeFight(
            camera,
            Exercise.Squats,
            UnconfinedTestDispatcher(testScheduler),
            history = FightHistory(broken, backgroundScope),
        ) { tracker }
        backgroundScope.launch { viewModel.runCamera(owner) }
        getReady()
        repeat(18) { squat() }
        assertTrue(viewModel.fight.value.isWon)
        assertNull(viewModel.levelGain.value)
        assertEquals(1, savedFights.observeAll().value.size)
    }

    @Test
    fun `a fight the player leaves isn't saved`() = runTest(UnconfinedTestDispatcher()) {
        tracker.bodyIn = { bodyWithKnees(kneeAngle, kneeAngle) }
        val viewModel = newViewModel()
        val visit = launch { viewModel.runCamera(owner) }
        getReady()
        repeat(17) { squat() }
        visit.cancelAndJoin()
        assertEquals(0, savedFights.observeAll().value.size)
    }

    @Test
    fun `the hero gets the player's depth, but only during the fight`() = runTest(UnconfinedTestDispatcher()) {
        tracker.bodyIn = { bodyWithKnees(kneeAngle, kneeAngle) }
        val viewModel = newViewModel()
        backgroundScope.launch { viewModel.runCamera(owner) }
        hold(155f)
        hold(60f)
        assertEquals(Depth.Up, viewModel.depth.value)
        getReady()

        hold(120f, forMs = 200)
        assertEquals(Depth.Halfway, viewModel.depth.value)
        hold(60f, forMs = 200)
        assertEquals(Depth.Down, viewModel.depth.value)
        hold(155f, forMs = 200)
        assertEquals(Depth.Up, viewModel.depth.value)
    }

    @Test
    fun `squats count only after the countdown`() = runTest(UnconfinedTestDispatcher()) {
        tracker.bodyIn = { bodyWithKnees(kneeAngle, kneeAngle) }
        val viewModel = newViewModel()
        backgroundScope.launch { viewModel.runCamera(owner) }

        hold(155f)
        squat() // Too early: the screen says 3 or 2.
        assertTrue(viewModel.stage.value is SetStage.Countdown)
        getReady()
        assertEquals(SetStage.Started, viewModel.stage.value)
        assertEquals(0, viewModel.reps.value)
        squat()
        assertEquals(1, viewModel.reps.value)
    }

    @Test
    fun `going down exactly at the start still counts`() = runTest(UnconfinedTestDispatcher()) {
        tracker.bodyIn = { bodyWithKnees(kneeAngle, kneeAngle) }
        val viewModel = newViewModel()
        backgroundScope.launch { viewModel.runCamera(owner) }

        hold(155f, forMs = 3_500)
        assertEquals(SetStage.Countdown(1), viewModel.stage.value) // The next picture starts the set.
        squat()
        assertEquals(1, viewModel.reps.value)
    }

    @Test
    fun `a new fight waits for the player again`() = runTest(UnconfinedTestDispatcher()) {
        tracker.bodyIn = { bodyWithKnees(kneeAngle, kneeAngle) }
        val viewModel = newViewModel()
        backgroundScope.launch { viewModel.runCamera(owner) }
        getReady()

        viewModel.startNewFight()
        hold(155f, forMs = 50)
        assertTrue(viewModel.stage.value is SetStage.GetInPosition)
        getReady()
        assertEquals(SetStage.Started, viewModel.stage.value)
    }
}
