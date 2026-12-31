package com.dhafer.repraid.camera

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.remember
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.waitUntilExactlyOneExists
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhafer.repraid.R
import com.dhafer.repraid.fight.FakeFightEffects
import com.dhafer.repraid.fight.HitStrength
import com.dhafer.repraid.hero.Hero
import com.dhafer.repraid.history.FinishedFight
import com.dhafer.repraid.pose.FakeBodyTracker
import com.dhafer.repraid.pose.bodyAt
import com.dhafer.repraid.pose.bodyWithKnees
import com.dhafer.repraid.pose.pushUpBody
import com.dhafer.repraid.record.WorkoutRecorder
import com.dhafer.repraid.reps.Exercise
import com.dhafer.repraid.sound.EffectSettings
import com.dhafer.repraid.ui.theme.RepRaidTheme
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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

    private var wentBack = false
    private var wentHome = false
    private var cardFight: FinishedFight? = null
    private val effects = FakeFightEffects()

    /** Sets the content like the real activity, which does it again after the phone is turned. */
    private fun showScreen(
        exercise: Exercise = Exercise.Squats,
        recorder: WorkoutRecorder? = null,
    ) = compose.activityRule.scenario.onActivity { activity ->
        activity.setContent {
            RepRaidTheme {
                CameraScreen(
                    viewModel = viewModel { slimeFight(camera, exercise, recorder = recorder, effects = effects) { tracker } },
                    hero = Hero.Male,
                    onBack = { wentBack = true },
                    onHome = { wentHome = true },
                    onMakeCard = { cardFight = it },
                    settings = remember { EffectSettings(activity) },
                )
            }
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
        showScreen(recorder = WorkoutRecorder(folder.root, now = { LocalDateTime.of(2026, 12, 29, 20, 5, 3) }))
        compose.waitForIdle()
        compose.onNodeWithText("Record").assertDoesNotExist() // The body tracking isn't running yet.

        tracker.bodyIn = { bodyAt(it, pictureY = 1.2f) } // Too close, because a countdown hides the recorder.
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
            hasText("Saved squats-2026-12-29-200503.csv\n1:05, 0 per second, legs seen in 100%"),
        )
        compose.onNodeWithText("Record").assertIsDisplayed()
    }

    @Test
    fun `the screen counts down, and shows the squats and their score`() {
        // Standing for the countdown, down for half a second, and standing again.
        tracker.bodyIn = { timeMs ->
            when (timeMs) {
                in 4_000..4_500 -> bodyWithKnees(60f, 60f)
                in 5_500..6_000 -> bodyWithKnees(110f, 110f) // Shallow.
                else -> bodyWithKnees(155f, 155f)
            }
        }
        showScreen()
        compose.waitForIdle()

        for (timeMs in 0L..1_000L step 50) takeAndTrack(timeMs)
        compose.waitUntilExactlyOneExists(hasText("3"))
        compose.onNodeWithText("Got you. Hold still.").assertIsDisplayed()
        compose.onNodeWithText("Snooze Slime").assertDoesNotExist()

        for (timeMs in 1_050L..3_900L step 50) takeAndTrack(timeMs)
        compose.waitUntilExactlyOneExists(hasText("0"))
        compose.onNodeWithText("squats").assertIsDisplayed()
        compose.onNodeWithText("Got you. Hold still.").assertDoesNotExist()
        compose.onNodeWithText("Form", substring = true).assertDoesNotExist()

        for (timeMs in 3_950L..5_000L step 50) takeAndTrack(timeMs)
        compose.waitUntilExactlyOneExists(hasText("1"))
        compose.onNodeWithText("squat").assertIsDisplayed()
        compose.onNodeWithText("Form 90").assertIsDisplayed()
        compose.onNodeWithText("Go lower").assertDoesNotExist()

        for (timeMs in 5_050L..6_500L step 50) takeAndTrack(timeMs)
        compose.waitUntilExactlyOneExists(hasText("2"))
        compose.onNodeWithText("Form 20").assertIsDisplayed()
        compose.onNodeWithText("Go lower").assertIsDisplayed()
    }

    /** Stands until 3,900 ms, and then does a deep squat every second. */
    private val squatEverySecond = { timeMs: Long ->
        if (timeMs >= 4_000 && timeMs % 1_000 < 500) bodyWithKnees(60f, 60f) else bodyWithKnees(155f, 155f)
    }

    @Test
    fun `a fight can be won and started again`() {
        tracker.bodyIn = squatEverySecond
        showScreen()
        compose.waitForIdle()

        for (timeMs in 0L..3_900L step 50) takeAndTrack(timeMs)
        compose.waitUntilExactlyOneExists(hasText("500 / 500"))
        compose.onNodeWithText("Snooze Slime").assertIsDisplayed()
        compose.onNodeWithText("combo", substring = true).assertDoesNotExist()

        for (timeMs in 3_950L..5_000L step 50) takeAndTrack(timeMs)
        compose.waitUntilExactlyOneExists(hasText("478 / 500"))
        compose.onNodeWithText("combo", substring = true).assertDoesNotExist() // One isn't a combo yet.
        assertEquals(listOf(HitStrength.Critical), effects.hits)

        for (timeMs in 5_050L..7_900L step 50) takeAndTrack(timeMs)
        compose.waitUntilExactlyOneExists(hasText("x4 combo +40%"))
        compose.onNodeWithText("400 / 500").assertIsDisplayed()

        for (timeMs in 7_950L..21_900L step 50) takeAndTrack(timeMs)
        compose.waitUntilExactlyOneExists(hasText("Victory!"))
        assertEquals(1, effects.victories)
        compose.onNode(hasText("Squats") and hasText("18")).performScrollTo().assertIsDisplayed()
        compose.onNode(hasText("Form score") and hasText("90")).performScrollTo().assertIsDisplayed()
        compose.onNode(hasText("Best combo") and hasText("x18")).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("You beat Snooze Slime.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Legs level 2!").performScrollTo().assertIsDisplayed()
        // Nothing of the fight is left below the victory.
        compose.onNodeWithText("0 / 500").assertDoesNotExist()
        compose.onNodeWithText("Form 90").assertDoesNotExist()
        compose.onNodeWithContentDescription("Sound").assertDoesNotExist()
        compose.onNodeWithText("Back home").performClick()
        assertTrue(wentHome)
        assertFalse(wentBack)

        compose.onNodeWithText("Fight again").performClick()
        takeAndTrack(21_950)
        compose.waitUntilExactlyOneExists(hasText("Get in position"))
        compose.onNodeWithText("Victory!").assertDoesNotExist()
        compose.onNodeWithText("0 / 500").assertDoesNotExist()
    }

    @Test
    fun `the victory shows the numbers of the fight, also after turning the phone`() {
        // Every fifth squat is shallow and ends the combo at 4. Five squats do 22 + 24 + 26 + 28 + 5 = 105 damage,
        // so the 24th one wins. 20 of them score 90 and 4 score 34, which is 80.7 on average.
        tracker.bodyIn = { timeMs ->
            val isShallow = timeMs >= 4_000 && timeMs % 5_000 in 3_000L until 3_500L
            if (isShallow) bodyWithKnees(100f, 100f) else squatEverySecond(timeMs)
        }
        showScreen()
        compose.waitForIdle()
        for (timeMs in 0L..27_900L step 50) takeAndTrack(timeMs)

        fun assertNumbers() {
            compose.waitUntilExactlyOneExists(hasText("Victory!"))
            compose.onNode(hasText("Squats") and hasText("24")).assertExists()
            compose.onNode(hasText("Form score") and hasText("81")).assertExists()
            compose.onNode(hasText("Best combo") and hasText("x4")).assertExists()
        }
        assertNumbers()
        compose.activityRule.scenario.recreate()
        showScreen()
        assertNumbers()
        assertEquals(1, effects.victories)

        compose.onNodeWithText("Make victory card").performClick()
        val fight = checkNotNull(cardFight)
        assertEquals("snooze-slime", fight.bossId)
        assertEquals(Exercise.Squats, fight.exercise)
        assertEquals(listOf(24, 81, 4), listOf(fight.reps, fight.formScore, fight.bestCombo))
    }

    @Test
    fun `sound and vibration have their own switches, before and during the fight`() {
        tracker.bodyIn = squatEverySecond
        showScreen()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Sound").assertIsOn()
        compose.onNodeWithContentDescription("Vibration").assertIsOn().performClick().assertIsOff()
        compose.onNodeWithContentDescription("Sound").assertIsOn()

        for (timeMs in 0L..3_900L step 50) takeAndTrack(timeMs)
        compose.waitUntilExactlyOneExists(hasText("500 / 500"))
        compose.onNodeWithContentDescription("Vibration").assertIsOff().performClick().assertIsOn()
        compose.onNodeWithContentDescription("Sound").performClick().assertIsOff()

        val afterRestart = EffectSettings(compose.activity)
        assertFalse(afterRestart.isSoundOn)
        assertTrue(afterRestart.isVibrationOn)
    }

    @Test
    fun `leaving pauses the fight and shows what is kept`() {
        tracker.bodyIn = { timeMs -> if (timeMs in 5_000..15_000) null else squatEverySecond(timeMs) }
        showScreen()
        compose.waitForIdle()
        for (timeMs in 0L..8_000L step 50) takeAndTrack(timeMs)
        compose.waitUntilExactlyOneExists(hasText("Fight paused"))
        compose.onNodeWithText("478 / 500").assertIsDisplayed()
        compose.onNodeWithText("1").assertIsDisplayed()
        compose.onNodeWithText("Stand about 2 meters away.").assertIsDisplayed()
        compose.onNodeWithText("Back to set up").assertIsDisplayed()
    }

    @Test
    fun `push-ups have their own words, and the way back is there until the countdown`() {
        tracker.bodyIn = { timeMs -> if (timeMs in 5_000..5_500) pushUpBody(height = 0.4f) else pushUpBody() }
        showScreen(Exercise.PushUps)
        compose.waitForIdle()

        takeAndTrack(0)
        compose.waitUntilExactlyOneExists(hasText("Back to set up"))
        compose.onNodeWithText("Back to set up").performClick()
        assertTrue(wentBack)

        for (timeMs in 50L..1_000L step 50) takeAndTrack(timeMs)
        compose.waitUntilExactlyOneExists(hasText("Keep your arms straight until it starts."))
        compose.onNodeWithText("Back to set up").assertDoesNotExist()

        for (timeMs in 1_050L..6_000L step 50) takeAndTrack(timeMs)
        compose.waitUntilExactlyOneExists(hasText("1"))
        compose.onNodeWithText("push-up").assertIsDisplayed()
        compose.onNodeWithText("Form 90").assertIsDisplayed()
    }

    @Test
    fun `the screen says what is wrong with the position`() {
        tracker.bodyIn = { bodyAt(pictureY = 1.2f) }
        showScreen()
        compose.waitForIdle()
        compose.onNodeWithText("Get in position").assertDoesNotExist() // The body tracking isn't running yet.

        for (timeMs in 0L..500L step 50) takeAndTrack(timeMs)
        compose.waitUntilExactlyOneExists(hasText("Step back until your head and feet are in view."))
        compose.onNodeWithText("Get in position").assertIsDisplayed()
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
