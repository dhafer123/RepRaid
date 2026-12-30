package com.dhafer.repraid.camera

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhafer.repraid.pose.FakeBodyTracker
import com.dhafer.repraid.pose.bodyAt
import com.dhafer.repraid.record.WorkoutPicture
import com.dhafer.repraid.record.WorkoutRecorder
import com.dhafer.repraid.record.readWorkout
import com.dhafer.repraid.reps.Exercise
import com.google.mediapipe.framework.MediaPipeException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

/** The path from a camera picture to body points. Uses Robolectric because pictures are Bitmaps. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class BodyTrackingTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val owner = object : LifecycleOwner {
        override val lifecycle: Lifecycle get() = error("The fake camera doesn't need it")
    }
    private val camera = FakeFrontCamera()
    private val tracker = FakeBodyTracker()

    @Test
    fun `a picture with somebody in it gives a body`() = runTest(UnconfinedTestDispatcher()) {
        val viewModel = CameraViewModel(camera, Exercise.Squats, UnconfinedTestDispatcher(testScheduler)) { tracker }
        backgroundScope.launch { viewModel.runCamera(owner) }
        assertEquals(Tracking.Starting, viewModel.tracking.value)

        camera.takePicture(timeMs = 0)
        assertEquals(Tracking.Running(body = null, framesPerSecond = 0), viewModel.tracking.value)

        tracker.somebodyInView = true
        camera.takePicture(timeMs = 50)
        assertEquals(
            Tracking.Running(bodyAt(timeMs = 50), framesPerSecond = 20),
            viewModel.tracking.value,
        )
    }

    @Test
    fun `a busy tracker skips to the newest picture`() = runTest {
        val viewModel = CameraViewModel(camera, Exercise.Squats, StandardTestDispatcher(testScheduler)) { tracker }
        backgroundScope.launch { viewModel.runCamera(owner) }
        runCurrent()

        // The tracker gets the first picture. The other two arrive before it is done.
        camera.takePicture(timeMs = 0)
        camera.takePicture(timeMs = 33)
        camera.takePicture(timeMs = 66)
        runCurrent()

        assertEquals(listOf(0L, 66L), tracker.seen)
    }

    @Test
    fun `a broken model is reported and the camera keeps running`() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = CameraViewModel(camera, Exercise.Squats, UnconfinedTestDispatcher(testScheduler)) { tracker }
            backgroundScope.launch { viewModel.runCamera(owner) }

            tracker.broken = true
            camera.takePicture(timeMs = 0)

            assertEquals(Tracking.Failed, viewModel.tracking.value)
            assertTrue(tracker.isClosed)
            assertEquals(1, camera.running)
            assertFalse(viewModel.hasProblem.value)
        }

    @Test
    fun `a model that can't be loaded is reported`() = runTest(UnconfinedTestDispatcher()) {
        val viewModel = CameraViewModel(camera, Exercise.Squats, UnconfinedTestDispatcher(testScheduler)) {
            throw MediaPipeException(MediaPipeException.StatusCode.NOT_FOUND, "no model")
        }
        backgroundScope.launch { viewModel.runCamera(owner) }

        assertEquals(Tracking.Failed, viewModel.tracking.value)
        assertEquals(1, camera.running)
    }

    @Test
    fun `the model is closed when the screen goes away`() = runTest(UnconfinedTestDispatcher()) {
        val viewModel = CameraViewModel(camera, Exercise.Squats, UnconfinedTestDispatcher(testScheduler)) { tracker }
        val screen = launch { viewModel.runCamera(owner) }
        assertFalse(tracker.isClosed)

        screen.cancelAndJoin()
        assertTrue(tracker.isClosed)
    }

    @Test
    fun `a recording gets every body, and the pictures with nobody`() = runTest(UnconfinedTestDispatcher()) {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher) // The recording runs in viewModelScope.
        try {
            val recorder = WorkoutRecorder(folder.root, dispatcher)
            val viewModel = CameraViewModel(camera, Exercise.Squats, dispatcher, recorder) { tracker }
            backgroundScope.launch { viewModel.runCamera(owner) }

            viewModel.startRecording()
            camera.takePicture(timeMs = 100)
            tracker.somebodyInView = true
            camera.takePicture(timeMs = 150)
            recorder.stop()

            assertEquals(
                listOf(WorkoutPicture(0, body = null), WorkoutPicture(50, bodyAt(timeMs = 50))),
                readWorkout(folder.root.listFiles()!!.single().readText()),
            )
        } finally {
            Dispatchers.resetMain()
        }
    }
}
