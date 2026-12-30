package com.dhafer.repraid.camera

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.waitUntilExactlyOneExists
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhafer.repraid.R
import com.dhafer.repraid.pose.FakeBodyTracker
import com.dhafer.repraid.pose.bodyWithKnees
import com.dhafer.repraid.record.WorkoutRecorder
import com.dhafer.repraid.ui.theme.RepRaidTheme
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

/** Runs the real screen on the computer, in Robolectric's simulated Android. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class CameraScreenTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val folder = TemporaryFolder()

    private val camera = FakeFrontCamera()
    private val tracker = FakeBodyTracker()
    private val problemText by lazy { compose.activity.getString(R.string.camera_problem_body) }

    private fun showScreen(recorder: WorkoutRecorder? = null) = compose.setContent {
        RepRaidTheme {
            CameraScreen(viewModel = viewModel { CameraViewModel(camera, recorder = recorder) { tracker } })
        }
    }

    @Test
    fun `the message shows only while the camera has a problem`() {
        showScreen()
        compose.onNodeWithText(problemText).assertDoesNotExist()

        camera.takenByAnotherApp()
        compose.onNodeWithText(problemText).assertIsDisplayed()

        camera.open()
        compose.onNodeWithText(problemText).assertDoesNotExist()
    }

    @Test
    fun `leaving and coming back keeps one camera running`() {
        showScreen()
        compose.waitForIdle()

        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.waitForIdle()

        assertEquals(1, camera.running)
        assertEquals(1, camera.starts)
        compose.onNodeWithText(problemText).assertDoesNotExist()
    }

    @Test
    fun `the label says whether the body is found`() {
        showScreen()
        compose.waitForIdle()

        camera.takePicture(timeMs = 0)
        compose.waitUntilExactlyOneExists(hasText("Nobody in view, 0 per second"))

        tracker.somebodyInView = true
        camera.takePicture(timeMs = 50)
        compose.waitUntilExactlyOneExists(hasText("Body found, 20 per second"))
    }

    @Test
    fun `closing the screen stops the camera`() {
        showScreen()
        compose.waitForIdle()

        compose.activityRule.scenario.moveToState(Lifecycle.State.DESTROYED)

        assertEquals(0, camera.running)
    }

    @Test
    fun `a set can be recorded with two taps`() {
        showScreen(WorkoutRecorder(folder.root, now = { LocalDateTime.of(2026, 12, 29, 20, 5, 3) }))
        compose.waitForIdle()
        compose.onNodeWithText("Record").assertDoesNotExist() // The body tracking isn't running yet.

        tracker.somebodyInView = true
        camera.takePicture(timeMs = 0)
        compose.waitUntilExactlyOneExists(hasText("Record"))
        compose.onNodeWithText("Record").performClick()
        compose.waitUntilExactlyOneExists(hasText("Recording 0:00"))

        camera.takePicture(timeMs = 1_000)
        compose.waitUntilExactlyOneExists(hasText("Body found, 1 per second"))
        camera.takePicture(timeMs = 66_000)
        compose.waitUntilExactlyOneExists(hasText("Recording 1:05"))

        compose.onNodeWithText("Stop").performClick()
        compose.waitUntilExactlyOneExists(
            hasText("Saved workout-2026-12-29-200503.csv\n1:05, 0 per second, legs seen in 100%"),
        )
        compose.onNodeWithText("Record").assertIsDisplayed()
    }

    @Test
    fun `the screen shows the squats, and a new set clears them`() {
        // Standing, down for half a second, and standing again.
        tracker.bodyIn = { timeMs -> if (timeMs in 500..1_000) bodyWithKnees(60f, 60f) else bodyWithKnees(155f, 155f) }
        showScreen()
        compose.waitForIdle()
        compose.onNodeWithText("0").assertIsDisplayed()
        compose.onNodeWithText("squats").assertIsDisplayed()

        for (timeMs in 0L..1_500L step 50) takeAndTrack(timeMs)
        compose.waitUntilExactlyOneExists(hasText("1"))
        compose.onNodeWithText("squat").assertIsDisplayed()

        compose.onNodeWithText("New set").performClick()
        takeAndTrack(1_550)
        compose.waitUntilExactlyOneExists(hasText("0"))
    }

    /** Waits until the picture is looked at. Otherwise the next one replaces it, like on a busy phone. */
    private fun takeAndTrack(timeMs: Long) {
        camera.takePicture(timeMs)
        compose.waitUntil { tracker.seen.lastOrNull() == timeMs }
    }

    @Test
    fun `without a recorder there is nothing to tap`() {
        showScreen()
        camera.takePicture(timeMs = 0)
        compose.waitUntilExactlyOneExists(hasText("Nobody in view, 0 per second"))

        compose.onNodeWithText("Record").assertDoesNotExist()
    }
}
