package com.dhafer.repraid.camera

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhafer.repraid.pose.FakeBodyTracker
import com.dhafer.repraid.pose.bodyWithKnees
import com.dhafer.repraid.pose.standingBody
import com.dhafer.repraid.record.readWorkout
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
class LiveSquatsTest {

    private val owner = object : LifecycleOwner {
        override val lifecycle: Lifecycle get() = error("The fake camera doesn't need it")
    }
    private val camera = FakeFrontCamera()
    private val tracker = FakeBodyTracker()
    private var timeMs = 0L

    private fun TestScope.newViewModel() =
        // A new tracker each time, because leaving the screen closes the old one.
        CameraViewModel(camera, UnconfinedTestDispatcher(testScheduler)) {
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
                count = viewModel.squats.value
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
        assertEquals(0, viewModel.squats.value)
        hold(155f)
        assertEquals(1, viewModel.squats.value)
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
        assertEquals(0, viewModel.squats.value)
    }

    @Test
    fun `a new set starts from 0`() = runTest(UnconfinedTestDispatcher()) {
        tracker.bodyIn = { bodyWithKnees(kneeAngle, kneeAngle) }
        val viewModel = newViewModel()
        backgroundScope.launch { viewModel.runCamera(owner) }
        getReady()
        repeat(3) { squat() }
        assertEquals(3, viewModel.squats.value)

        viewModel.startNewSet()
        hold(155f)
        assertEquals(0, viewModel.squats.value)
        getReady()
        squat()
        assertEquals(1, viewModel.squats.value)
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
        assertEquals(0, viewModel.squats.value)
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
        assertEquals(2, viewModel.squats.value) // The half squat is forgotten.
        squat()
        assertEquals(3, viewModel.squats.value)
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
        assertEquals(0, viewModel.squats.value)
        squat()
        assertEquals(1, viewModel.squats.value)
    }

    @Test
    fun `going down exactly at the start still counts`() = runTest(UnconfinedTestDispatcher()) {
        tracker.bodyIn = { bodyWithKnees(kneeAngle, kneeAngle) }
        val viewModel = newViewModel()
        backgroundScope.launch { viewModel.runCamera(owner) }

        hold(155f, forMs = 3_500)
        assertEquals(SetStage.Countdown(1), viewModel.stage.value) // The next picture starts the set.
        squat()
        assertEquals(1, viewModel.squats.value)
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
