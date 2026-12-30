package com.dhafer.repraid.camera

import androidx.camera.core.InitializationException
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import com.dhafer.repraid.pose.FakeBodyTracker
import com.dhafer.repraid.reps.Exercise
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CameraViewModelTest {

    private val owner = object : LifecycleOwner {
        override val lifecycle: Lifecycle get() = error("The fake camera doesn't need it")
    }

    @Test
    fun `an open camera is not a problem`() = runTest(UnconfinedTestDispatcher()) {
        val viewModel = CameraViewModel(FakeFrontCamera(), Exercise.Squats) { FakeBodyTracker() }
        backgroundScope.launch { viewModel.runCamera(owner) }

        assertFalse(viewModel.hasProblem.value)
    }

    @Test
    fun `the problem goes away when the other app lets go of the camera`() =
        runTest(UnconfinedTestDispatcher()) {
            val camera = FakeFrontCamera()
            val viewModel = CameraViewModel(camera, Exercise.Squats) { FakeBodyTracker() }
            backgroundScope.launch { viewModel.runCamera(owner) }

            camera.takenByAnotherApp()
            assertTrue(viewModel.hasProblem.value)

            camera.open()
            assertFalse(viewModel.hasProblem.value)
        }

    @Test
    fun `a phone without a front camera is a problem, not a crash`() = runTest {
        val viewModel = CameraViewModel(FakeFrontCamera(failure = IllegalArgumentException()), Exercise.Squats) {
            FakeBodyTracker()
        }
        viewModel.runCamera(owner)

        assertTrue(viewModel.hasProblem.value)
    }

    @Test
    fun `a camera that can't be set up is a problem, not a crash`() = runTest {
        val viewModel = CameraViewModel(FakeFrontCamera(failure = InitializationException("broken")), Exercise.Squats) {
            FakeBodyTracker()
        }
        viewModel.runCamera(owner)

        assertTrue(viewModel.hasProblem.value)
    }

    @Test
    fun `the camera stops when the screen goes away`() = runTest(UnconfinedTestDispatcher()) {
        val camera = FakeFrontCamera()
        val screen = launch { CameraViewModel(camera, Exercise.Squats) { FakeBodyTracker() }.runCamera(owner) }
        assertEquals(1, camera.running)

        screen.cancelAndJoin()
        assertEquals(0, camera.running)
    }
}
