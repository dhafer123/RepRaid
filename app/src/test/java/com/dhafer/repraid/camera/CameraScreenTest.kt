package com.dhafer.repraid.camera

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhafer.repraid.R
import com.dhafer.repraid.ui.theme.RepRaidTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Runs the real screen on the computer, in Robolectric's simulated Android. */
@RunWith(AndroidJUnit4::class)
class CameraScreenTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val camera = FakeFrontCamera()
    private val problemText by lazy { compose.activity.getString(R.string.camera_problem_body) }

    private fun showScreen() = compose.setContent {
        RepRaidTheme { CameraScreen(viewModel = viewModel { CameraViewModel(camera) }) }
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
    fun `closing the screen stops the camera`() {
        showScreen()
        compose.waitForIdle()

        compose.activityRule.scenario.moveToState(Lifecycle.State.DESTROYED)

        assertEquals(0, camera.running)
    }
}
