package com.dhafer.repraid.camera

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhafer.repraid.pose.FakeBodyTracker
import com.dhafer.repraid.pose.bodyWithKnees
import com.dhafer.repraid.record.readWorkout
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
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
                tracker.bodyIn = { bodies[it] }
                val viewModel = newViewModel()
                backgroundScope.launch { viewModel.runCamera(owner) }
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

        hold(155f)
        hold(60f)
        assertEquals(0, viewModel.squats.value)
        hold(155f)
        assertEquals(1, viewModel.squats.value)
    }

    @Test
    fun `lifting one knee after the other counts nothing`() = runTest(UnconfinedTestDispatcher()) {
        var liftsLeft = true
        tracker.bodyIn = { if (liftsLeft) bodyWithKnees(80f, 155f) else bodyWithKnees(155f, 80f) }
        val viewModel = newViewModel()
        backgroundScope.launch { viewModel.runCamera(owner) }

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
        hold(155f)
        repeat(3) { squat() }
        assertEquals(3, viewModel.squats.value)

        viewModel.startNewSet()
        hold(155f)
        assertEquals(0, viewModel.squats.value)
        squat()
        assertEquals(1, viewModel.squats.value)
    }

    @Test
    fun `a new set asked for halfway down doesn't count that squat`() = runTest(UnconfinedTestDispatcher()) {
        tracker.bodyIn = { bodyWithKnees(kneeAngle, kneeAngle) }
        val viewModel = newViewModel()
        backgroundScope.launch { viewModel.runCamera(owner) }
        hold(155f)
        hold(60f)

        viewModel.startNewSet() // Bending down to the phone to tap the button.
        hold(60f)
        hold(155f)
        assertEquals(0, viewModel.squats.value)
    }

    @Test
    fun `leaving the screen and coming back keeps the number`() = runTest(UnconfinedTestDispatcher()) {
        tracker.bodyIn = { bodyWithKnees(kneeAngle, kneeAngle) }
        val viewModel = newViewModel()
        val screen = launch { viewModel.runCamera(owner) }
        hold(155f)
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
}
