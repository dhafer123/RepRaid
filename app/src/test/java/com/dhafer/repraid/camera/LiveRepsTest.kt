package com.dhafer.repraid.camera

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhafer.repraid.fight.Fight
import com.dhafer.repraid.fight.Hit
import com.dhafer.repraid.fight.HitStrength
import com.dhafer.repraid.fight.SnoozeSlime
import com.dhafer.repraid.pose.FakeBodyTracker
import com.dhafer.repraid.pose.LEFT_WRIST
import com.dhafer.repraid.pose.RIGHT_WRIST
import com.dhafer.repraid.pose.ViewProblem
import com.dhafer.repraid.pose.bodyWithKnees
import com.dhafer.repraid.pose.pushUpBody
import com.dhafer.repraid.pose.standingBody
import com.dhafer.repraid.pose.with
import com.dhafer.repraid.record.readWorkout
import com.dhafer.repraid.reps.Exercise
import com.dhafer.repraid.reps.FormTip
import com.dhafer.repraid.reps.SetStage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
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
    private var timeMs = 0L

    private fun TestScope.newViewModel(exercise: Exercise = Exercise.Squats) =
        // A new tracker each time, because leaving the screen closes the old one.
        CameraViewModel(camera, exercise, UnconfinedTestDispatcher(testScheduler)) {
            FakeBodyTracker().also { it.bodyIn = tracker.bodyIn }
        }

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
            "workout-2026-12-29-205429.csv" to 19,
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
    fun `the score is for the newest squat, and a new set clears it`() = runTest(UnconfinedTestDispatcher()) {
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

        viewModel.startNewSet()
        hold(155f)
        assertNull(viewModel.form.value)
    }

    @Test
    fun `each rep hits the boss, and a new set is a new fight`() = runTest(UnconfinedTestDispatcher()) {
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

        viewModel.startNewSet()
        hold(155f)
        assertEquals(Fight(SnoozeSlime), viewModel.fight.value)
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

        viewModel.startNewSet()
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
    fun `a new set starts from 0`() = runTest(UnconfinedTestDispatcher()) {
        tracker.bodyIn = { bodyWithKnees(kneeAngle, kneeAngle) }
        val viewModel = newViewModel()
        backgroundScope.launch { viewModel.runCamera(owner) }
        getReady()
        repeat(3) { squat() }
        assertEquals(3, viewModel.reps.value)

        viewModel.startNewSet()
        hold(155f)
        assertEquals(0, viewModel.reps.value)
        getReady()
        squat()
        assertEquals(1, viewModel.reps.value)
    }

    @Test
    fun `a new set asked for halfway down doesn't count that squat`() = runTest(UnconfinedTestDispatcher()) {
        tracker.bodyIn = { bodyWithKnees(kneeAngle, kneeAngle) }
        val viewModel = newViewModel()
        backgroundScope.launch { viewModel.runCamera(owner) }
        getReady()
        hold(60f)

        viewModel.startNewSet() // Bending down to the phone to tap the button.
        hold(60f)
        getReady()
        assertEquals(0, viewModel.reps.value)
    }

    @Test
    fun `leaving the screen and coming back keeps the number`() = runTest(UnconfinedTestDispatcher()) {
        tracker.bodyIn = { bodyWithKnees(kneeAngle, kneeAngle) }
        val viewModel = newViewModel()
        val screen = launch { viewModel.runCamera(owner) }
        getReady()
        repeat(2) { squat() }
        hold(60f)
        screen.cancelAndJoin()

        timeMs += 5_000
        backgroundScope.launch { viewModel.runCamera(owner) }
        hold(155f)
        assertEquals(2, viewModel.reps.value) // The half squat is forgotten.
        squat()
        assertEquals(3, viewModel.reps.value)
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
    fun `a new set waits for the player again`() = runTest(UnconfinedTestDispatcher()) {
        tracker.bodyIn = { bodyWithKnees(kneeAngle, kneeAngle) }
        val viewModel = newViewModel()
        backgroundScope.launch { viewModel.runCamera(owner) }
        getReady()

        viewModel.startNewSet()
        hold(155f, forMs = 50)
        assertTrue(viewModel.stage.value is SetStage.GetInPosition)
        getReady()
        assertEquals(SetStage.Started, viewModel.stage.value)
    }
}
