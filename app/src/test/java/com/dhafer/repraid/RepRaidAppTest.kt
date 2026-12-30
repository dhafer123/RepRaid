package com.dhafer.repraid

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhafer.repraid.fight.SoundStore
import com.dhafer.repraid.hero.Hero
import com.dhafer.repraid.hero.HeroStore
import com.dhafer.repraid.reps.Exercise
import com.dhafer.repraid.ui.theme.FemaleHeroColors
import com.dhafer.repraid.ui.theme.HeroColors
import com.dhafer.repraid.ui.theme.LocalHeroColors
import com.dhafer.repraid.ui.theme.RepRaidTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** From the set up to the camera and back. The camera is only a text here. */
@RunWith(AndroidJUnit4::class)
class RepRaidAppTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** Stands in for the camera's view model, to see how long that one lives. */
    class FakeSet(val exercise: Exercise) : ViewModel() {
        var isCleared = false
        override fun onCleared() {
            isCleared = true
        }
    }

    private val sets = mutableListOf<FakeSet>()

    private var heroColors: HeroColors? = null
    private var cameraHero: Hero? = null

    /** All but the first launch, unless a test clears it. */
    @Before
    fun chooseHero() {
        HeroStore(compose.activity).hero = Hero.Male
    }

    private val app = @Composable {
        RepRaidTheme {
            RepRaidApp { hero, exercise, _ ->
                cameraHero = hero
                heroColors = LocalHeroColors.current
                val set = viewModel { FakeSet(exercise) }
                if (sets.lastOrNull() !== set) sets += set
                Text("Camera for ${set.exercise}")
            }
        }
    }

    @Test
    fun `the first launch asks for the hero, and never again`() {
        HeroStore(compose.activity).hero = null
        compose.activityRule.scenario.onActivity { it.setContent(content = app) }
        compose.onNodeWithText("Male").assertIsSelected()
        compose.onNodeWithText("Female").performClick()
        compose.onNodeWithText("Female").assertIsSelected()
        compose.onNodeWithText("Male").assertIsNotSelected()
        assertNull(HeroStore(compose.activity).hero) // Only "Continue" saves it.

        compose.onNodeWithText("Continue").performClick()
        compose.onNodeWithText("Pick your attack").assertIsDisplayed()

        compose.activityRule.scenario.recreate()
        compose.activityRule.scenario.onActivity { it.setContent(content = app) }
        compose.onNodeWithText("Pick your attack").assertIsDisplayed()
        assertEquals(Hero.Female, HeroStore(compose.activity).hero)
    }

    @Test
    fun `the camera has the chosen hero and their colors`() {
        HeroStore(compose.activity).hero = Hero.Female
        compose.setContent(app)
        compose.onNodeWithText("Open camera").performClick()
        compose.waitForIdle()
        assertEquals(Hero.Female, cameraHero)
        assertEquals(FemaleHeroColors, heroColors)
    }

    @Test
    fun `choosing an exercise changes the steps`() {
        compose.setContent(app)
        compose.onNodeWithText("Squats").assertIsSelected()
        compose.onNodeWithText("Push-ups").assertIsNotSelected()
        compose.onNodeWithText("Face the phone, with your whole body in view.").performScrollTo().assertIsDisplayed()

        compose.onNodeWithText("Push-ups").performScrollTo().performClick()
        compose.onNodeWithText("Push-ups").assertIsSelected()
        compose.onNodeWithText("Squats").assertIsNotSelected()
        compose.onNodeWithText("Face the phone, with your whole body in view.").assertDoesNotExist()
        compose.onNodeWithText("Lie down at an angle to it, with your head closer than your feet.")
            .performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `sound is on until it is turned off, also after a restart`() {
        compose.activityRule.scenario.onActivity { it.setContent(content = app) }
        compose.onNodeWithContentDescription("Sound").assertIsOn().performClick().assertIsOff()
        assertFalse(SoundStore(compose.activity).isOn)

        compose.activityRule.scenario.recreate()
        compose.activityRule.scenario.onActivity { it.setContent(content = app) }
        compose.onNodeWithContentDescription("Sound").assertIsOff().performClick().assertIsOn()
        assertTrue(SoundStore(compose.activity).isOn)
    }

    @Test
    fun `the camera opens for the chosen exercise, and going back keeps the choice`() {
        compose.setContent(app)
        compose.onNodeWithText("Push-ups").performClick()
        compose.onNodeWithText("Open camera").performClick()
        compose.onNodeWithText("Camera for PushUps").assertIsDisplayed()

        goBack()
        compose.onNodeWithText("Push-ups").assertIsSelected()
    }

    @Test
    fun `every visit to the camera is a new set`() {
        compose.setContent(app)
        compose.onNodeWithText("Open camera").performClick()
        compose.waitForIdle()
        goBack()
        assertTrue(sets.single().isCleared)

        compose.onNodeWithText("Push-ups").performClick()
        compose.onNodeWithText("Open camera").performClick()
        compose.onNodeWithText("Camera for PushUps").assertIsDisplayed()
        assertEquals(2, sets.size)
        assertNotSame(sets[0], sets[1])
    }

    @Test
    fun `turning the phone keeps the camera open and the set going`() {
        // Like the real activity, which sets its content again after each turn.
        compose.activityRule.scenario.onActivity { it.setContent(content = app) }
        compose.onNodeWithText("Push-ups").performClick()
        compose.onNodeWithText("Open camera").performClick()
        compose.waitForIdle()

        compose.activityRule.scenario.recreate()
        compose.activityRule.scenario.onActivity { it.setContent(content = app) }
        compose.onNodeWithText("Camera for PushUps").assertIsDisplayed()
        assertSame(sets.first(), sets.last())
    }

    private fun goBack() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithText("Open camera").assertIsDisplayed()
    }
}
