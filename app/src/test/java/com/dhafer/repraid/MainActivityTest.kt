package com.dhafer.repraid

import android.Manifest
import android.app.Application
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.waitUntilExactlyOneExists
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhafer.repraid.camera.FakeFrontCamera
import com.dhafer.repraid.camera.FrontCamera
import com.dhafer.repraid.di.CameraModule
import com.dhafer.repraid.di.TrackingDispatcher
import com.dhafer.repraid.hero.Hero
import com.dhafer.repraid.hero.HeroStore
import com.dhafer.repraid.history.FightHistory
import com.dhafer.repraid.history.FinishedFight
import com.dhafer.repraid.pose.BodyTracker
import com.dhafer.repraid.pose.FakeBodyTracker
import com.dhafer.repraid.pose.bodyWithKnees
import com.dhafer.repraid.record.WorkoutRecorder
import com.dhafer.repraid.reps.Exercise
import com.dhafer.repraid.sound.EffectSettings
import com.dhafer.repraid.sound.GameSounds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.android.testing.UninstallModules
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** The real app, put together by Hilt. Only the camera and the pose model are fakes. */
@OptIn(ExperimentalTestApi::class)
@HiltAndroidTest
@UninstallModules(CameraModule::class)
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
class MainActivityTest {

    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createEmptyComposeRule()

    private val phone = shadowOf(ApplicationProvider.getApplicationContext<Application>())

    private val camera = FakeFrontCamera()

    /** Sees one squat, after the countdown. */
    private val tracker = FakeBodyTracker().apply {
        bodyIn = { if (it in 4_500L..5_000L) bodyWithKnees(60f, 60f) else bodyWithKnees(155f, 155f) }
    }

    // Hilt gives these to everything that asks for exactly this type, so it has to be the one of the interface.
    @BindValue
    val frontCamera: FrontCamera = camera

    @BindValue
    val bodyTracker: BodyTracker = tracker

    /** The rest of what [CameraModule] gives. */
    @Module
    @InstallIn(ViewModelComponent::class)
    object NoRecorder {
        @Provides
        fun recorder(): WorkoutRecorder? = null

        @Provides
        @TrackingDispatcher
        fun dispatcher(): CoroutineDispatcher = Dispatchers.Default
    }

    @Inject lateinit var heroStore: HeroStore
    @Inject lateinit var settings: EffectSettings
    @Inject lateinit var history: FightHistory

    @Before
    fun startWithEverythingAllowed() {
        phone.grantPermissions(Manifest.permission.CAMERA)
        hilt.inject()
    }

    private fun tap(button: String) {
        compose.onNodeWithText(button).performClick()
        compose.waitForIdle()
    }

    /** One picture every 50 ms, each only after the last one was looked at. */
    private fun takePictures(times: IntRange) {
        for (timeMs in times step 50) {
            camera.takePicture(timeMs.toLong())
            compose.waitUntil { tracker.seen.lastOrNull() == timeMs.toLong() }
        }
    }

    @Test
    fun `the very first launch starts with the greeting`() {
        phone.denyPermissions(Manifest.permission.CAMERA)
        ActivityScenario.launch(MainActivity::class.java).use {
            tap("I'm ready")
            compose.onNodeWithText("Allow camera").assertExists()
        }
    }

    @Test
    fun `from the launch to the first hit, with everything from Hilt`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            tap("Female")
            tap("Continue")
            assertEquals(Hero.Female, heroStore.hero) // The app and this test have the same one.

            tap("Fight")
            assertEquals(0, camera.starts)
            tap("Let's go!")
            assertEquals(1, camera.starts)
            takePictures(0..6_000)
            compose.waitUntilExactlyOneExists(hasText("478 / 500"))
        }
        assertEquals(0, camera.running)
    }

    @Test
    fun `turning the phone keeps the fight and the sounds, and a new launch has new sounds`() {
        heroStore.hero = Hero.Male
        var sounds: GameSounds? = null
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { sounds = it.sounds }
            tap("Fight")
            tap("Let's go!")
            takePictures(0..6_000)
            compose.waitUntilExactlyOneExists(hasText("478 / 500"))

            scenario.recreate()
            compose.waitUntilExactlyOneExists(hasText("478 / 500"))
            scenario.onActivity { assertSame(sounds, it.sounds) }
        }
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { assertNotSame(sounds, it.sounds) } // The old ones are closed.
        }
    }

    @Test
    fun `a won fight is saved, also when the player leaves right after it`() {
        heroStore.hero = Hero.Male
        // Up for the countdown, and then one squat per second.
        tracker.bodyIn = { if (it >= 4_500 && it % 1_000 >= 500) bodyWithKnees(60f, 60f) else bodyWithKnees(155f, 155f) }
        fun savedFights() = runBlocking { history.fights.first() }

        ActivityScenario.launch(MainActivity::class.java).use {
            tap("Fight")
            tap("Let's go!")
            assertEquals(emptyList<FinishedFight>(), savedFights())
            takePictures(0..22_300) // The last picture finishes the 18th squat.
        }
        compose.waitUntil { savedFights().isNotEmpty() }
        val fight = savedFights().single()
        assertEquals("snooze-slime", fight.bossId)
        assertEquals(Exercise.Squats, fight.exercise)
        assertEquals(18, fight.reps)

        ActivityScenario.launch(MainActivity::class.java).use {
            tap("Past fights")
            compose.waitUntilExactlyOneExists(
                hasText("Snooze Slime") and hasText("18 squats") and hasText(fight.formScore.toString()),
            )
        }
    }

    @Test
    fun `squats raise the legs on home, also after closing the app`() {
        heroStore.hero = Hero.Male
        tracker.bodyIn = { if (it >= 4_500 && it % 1_000 >= 500) bodyWithKnees(60f, 60f) else bodyWithKnees(155f, 155f) }
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.waitUntilExactlyOneExists(hasText("Legs") and hasText("Level 1"))
            tap("Fight")
            tap("Let's go!")
            takePictures(0..22_300)
            compose.waitUntilExactlyOneExists(hasText("Legs level 2!"))
            tap("Back home")
            compose.waitUntilExactlyOneExists(hasText("Legs") and hasText("Level 2"))
            compose.onNode(hasText("Arms") and hasText("Level 1")).assertExists()
        }
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.waitUntilExactlyOneExists(hasText("Legs") and hasText("Level 2"))
            compose.onNode(hasText("Arms") and hasText("Level 1")).assertExists()
        }
    }

    @Test
    fun `all screens have the same switches`() {
        heroStore.hero = Hero.Male
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onNodeWithContentDescription("Sound").performClick().assertIsOff()
            assertFalse(settings.isSoundOn)
            tap("Fight")
            tap("Let's go!")
            compose.onNodeWithContentDescription("Sound").assertIsOff()
        }
    }
}
