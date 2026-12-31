package com.dhafer.repraid

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhafer.repraid.bosses.AllBosses
import com.dhafer.repraid.bosses.ListedBoss
import com.dhafer.repraid.bosses.LockedBoss
import com.dhafer.repraid.bosses.Opponent
import com.dhafer.repraid.camera.CameraScreen
import com.dhafer.repraid.camera.FakeFrontCamera
import com.dhafer.repraid.camera.fightAgainst
import com.dhafer.repraid.camera.slimeFight
import com.dhafer.repraid.fight.Boss
import com.dhafer.repraid.fight.BossSprites
import com.dhafer.repraid.fight.FakeFightEffects
import com.dhafer.repraid.fight.SnoozeSlimeSprites
import com.dhafer.repraid.hero.Hero
import com.dhafer.repraid.hero.HeroStore
import com.dhafer.repraid.levels.Level
import com.dhafer.repraid.levels.Levels
import com.dhafer.repraid.pose.FakeBodyTracker
import com.dhafer.repraid.pose.bodyWithKnees
import com.dhafer.repraid.reps.Exercise
import com.dhafer.repraid.ui.theme.FemaleHeroColors
import com.dhafer.repraid.ui.theme.HeroColors
import com.dhafer.repraid.ui.theme.LocalHeroColors
import com.dhafer.repraid.ui.theme.RepRaidTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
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

/** Through the whole app and back. The camera is only a text and two buttons here, except in the last test. */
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
    private var bosses: List<ListedBoss> = AllBosses
    private var levels: Flow<Levels> = flowOf(Levels())

    /** All but the first launch, unless a test clears it. */
    @Before
    fun chooseHero() {
        HeroStore(compose.activity).hero = Hero.Male
    }

    private val app = @Composable {
        RepRaidTheme {
            TestApp(bosses, levels = levels) { visit ->
                cameraHero = visit.hero
                heroColors = LocalHeroColors.current
                val set = viewModel { FakeSet(visit.exercise) }
                if (sets.lastOrNull() !== set) sets += set
                Column {
                    Text("Camera for ${set.exercise}")
                    Text("Boss with ${visit.opponent.boss.health} health")
                    Button(onClick = visit.onBack) { Text("Back to set up") }
                    Button(onClick = visit.onHome) { Text("Back home") }
                }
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
        assertHome()

        compose.activityRule.scenario.recreate()
        compose.activityRule.scenario.onActivity { it.setContent(content = app) }
        assertHome()
        assertEquals(Hero.Female, HeroStore(compose.activity).hero)
    }

    @Test
    fun `the camera has the chosen hero and their colors`() {
        HeroStore(compose.activity).hero = Hero.Female
        compose.setContent(app)
        openSetUp()
        compose.onNodeWithText("Let's go!").performClick()
        compose.waitForIdle()
        assertEquals(Hero.Female, cameraHero)
        assertEquals(FemaleHeroColors, heroColors)
    }

    @Test
    fun `choosing an exercise changes the steps`() {
        compose.setContent(app)
        openSetUp()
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
    fun `the camera opens for the chosen exercise, and going back keeps the choice`() {
        compose.setContent(app)
        openSetUp()
        compose.onNodeWithText("Push-ups").performClick()
        compose.onNodeWithText("Let's go!").performClick()
        compose.onNodeWithText("Camera for PushUps").assertIsDisplayed()

        goBack()
        compose.onNodeWithText("Let's go!").assertIsDisplayed()
        compose.onNodeWithText("Push-ups").assertIsSelected()
    }

    @Test
    fun `every visit to the camera is a new set`() {
        compose.setContent(app)
        openSetUp()
        compose.onNodeWithText("Let's go!").performClick()
        compose.waitForIdle()
        goBack()
        assertTrue(sets.single().isCleared)

        compose.onNodeWithText("Push-ups").performClick()
        compose.onNodeWithText("Let's go!").performClick()
        compose.onNodeWithText("Camera for PushUps").assertIsDisplayed()
        assertEquals(2, sets.size)
        assertNotSame(sets[0], sets[1])
    }

    @Test
    fun `turning the phone keeps the camera open and the set going`() {
        // Like the real activity, which sets its content again after each turn.
        compose.activityRule.scenario.onActivity { it.setContent(content = app) }
        openSetUp()
        compose.onNodeWithText("Push-ups").performClick()
        compose.onNodeWithText("Let's go!").performClick()
        compose.waitForIdle()

        compose.activityRule.scenario.recreate()
        compose.activityRule.scenario.onActivity { it.setContent(content = app) }
        compose.onNodeWithText("Camera for PushUps").assertIsDisplayed()
        assertSame(sets.first(), sets.last())
    }

    @Test
    fun `home shows the hero's opponent`() {
        compose.setContent(app)
        assertHome()
        compose.onNodeWithText("Snooze Slime").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("500 health").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `home shows both levels, and what is missing to the next one`() {
        val saved = MutableStateFlow(Levels(legs = Level(xp = 760)))
        levels = saved
        compose.setContent(app)
        compose.onNode(hasText("Legs") and hasText("Level 4") and hasContentDescription("160 of 400 XP"))
            .performScrollTo().assertIsDisplayed()
        val arms = hasText("Arms") and hasText("Level 1")
        compose.onNode(arms and hasContentDescription("0 of 100 XP")).performScrollTo().assertIsDisplayed()

        saved.value = saved.value.copy(legs = Level(xp = 1_000))
        compose.onNode(hasText("Legs") and hasText("Level 5")).assertExists()
        compose.onNode(arms).assertExists()
    }

    @Test
    fun `without the saved fights, home shows no levels instead of wrong ones`() {
        levels = emptyFlow()
        compose.setContent(app)
        assertHome()
        compose.onNodeWithText("Legs").assertDoesNotExist()
        compose.onNodeWithText("Arms").assertDoesNotExist()
    }

    @Test
    fun `through every screen, and back one by one`() {
        compose.setContent(app)
        compose.onNodeWithText("All bosses").performClick()
        compose.onNodeWithText("Fight Snooze Slime").assertIsDisplayed()
        compose.onNodeWithText("Fight Snooze Slime").performClick()
        compose.onNodeWithText("Pick your attack").assertIsDisplayed()
        compose.onNodeWithText("Let's go!").performClick()
        compose.onNodeWithText("Camera for Squats").assertIsDisplayed()

        goBack()
        compose.onNodeWithText("Pick your attack").assertIsDisplayed()
        goBack()
        compose.onNodeWithText("Fight Snooze Slime").assertIsDisplayed()
        goBack()
        assertHome()
        assertFalse(compose.activity.isFinishing)
        goBack() // Out of the app.
        assertTrue(compose.activity.isFinishing)
    }

    @Test
    fun `a locked boss is in the list, but nothing opens it`() {
        bosses = AllBosses + LockedBoss(R.string.camera_problem_title, R.drawable.boss_snooze_slime_defeated)
        compose.setContent(app)
        compose.onNodeWithText("All bosses").performClick()
        compose.onNode(hasText("No picture") and hasText("Coming later"))
            .performScrollTo().assertIsDisplayed().assertHasNoClickAction()
            .performTouchInput { click() }
        compose.onNodeWithText("Bosses").assertExists()
        compose.onNodeWithText("Fight Snooze Slime").assertIsDisplayed()
        compose.onNode(hasText("Snooze Slime") and hasText("Ready to fight")).assertIsSelected()
    }

    /** With a text that the app has anyway, because names have to be in its texts. */
    private val testBoss = Opponent(
        id = "test",
        boss = Boss(health = 60),
        sprites = with(SnoozeSlimeSprites) {
            BossSprites(R.string.camera_problem_title, idle, tired, hit, criticalHit, defeated)
        },
    )

    @Test
    fun `a boss added as data is in the list, and can be chosen and fought`() {
        bosses = AllBosses + testBoss
        // Like the real activity, which sets its content again after each turn.
        compose.activityRule.scenario.onActivity { it.setContent(content = app) }
        compose.onNodeWithText("500 health").performScrollTo().assertIsDisplayed() // Home still has the first one.
        compose.onNodeWithText("All bosses").performClick()
        val newBoss = hasText("No picture") and hasText("Ready to fight")
        compose.onNode(newBoss).performScrollTo().assertIsNotSelected().performClick().assertIsSelected()
        compose.onNode(hasText("Snooze Slime") and hasText("Ready to fight")).assertIsNotSelected()

        compose.onNodeWithText("Fight No picture").performClick()
        compose.onNodeWithText("Let's go!").performClick()
        compose.onNodeWithText("Boss with 60 health").assertIsDisplayed()

        compose.activityRule.scenario.recreate()
        compose.activityRule.scenario.onActivity { it.setContent(content = app) }
        compose.onNodeWithText("Boss with 60 health").assertIsDisplayed()

        goBack()
        goBack()
        compose.onNode(newBoss).assertIsSelected() // Still chosen.
    }

    @Test
    fun `the real camera screen shows the chosen boss`() {
        val camera = FakeFrontCamera()
        val tracker = FakeBodyTracker().apply { bodyIn = { bodyWithKnees(155f, 155f) } }
        compose.setContent {
            TestApp(bosses = listOf(testBoss) + AllBosses) { visit ->
                CameraScreen(
                    viewModel = viewModel { fightAgainst(visit.opponent, camera, visit.exercise) { tracker } },
                    hero = visit.hero,
                    onBack = visit.onBack,
                    onHome = visit.onHome,
                    onMakeCard = visit.onMakeCard,
                )
            }
        }
        compose.onNodeWithText("60 health").performScrollTo().assertIsDisplayed()
        openSetUp()
        compose.onNodeWithText("Let's go!").performClick()
        compose.waitForIdle()
        for (timeMs in 0L..4_500L step 50) {
            camera.takePicture(timeMs)
            compose.waitUntil { tracker.seen.lastOrNull() == timeMs }
        }
        compose.waitUntil { compose.onAllNodesWithText("60 / 60").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("No picture").assertIsDisplayed()
    }

    @Test
    fun `a won fight opens its victory card, and going back leads to the victory`() {
        HeroStore(compose.activity).hero = Hero.Female
        val camera = FakeFrontCamera()
        val tracker = FakeBodyTracker()
        // Three clean squats, 22 + 24 + 26, are enough for the 60 health of this boss.
        tracker.bodyIn = { if (it >= 4_000 && it % 1_000 < 500) bodyWithKnees(60f, 60f) else bodyWithKnees(155f, 155f) }
        val effects = FakeFightEffects()
        val content = @Composable {
            TestApp(bosses = listOf(testBoss)) { visit ->
                CameraScreen(
                    viewModel = viewModel { fightAgainst(visit.opponent, camera, visit.exercise, effects = effects) { tracker } },
                    hero = visit.hero,
                    onBack = visit.onBack,
                    onHome = visit.onHome,
                    onMakeCard = visit.onMakeCard,
                )
            }
        }
        compose.activityRule.scenario.onActivity { it.setContent(content = content) }
        openSetUp()
        compose.onNodeWithText("Let's go!").performClick()
        compose.waitForIdle()
        for (timeMs in 0L..6_900L step 50) {
            camera.takePicture(timeMs)
            compose.waitUntil { tracker.seen.lastOrNull() == timeMs }
        }
        compose.waitUntil { compose.onAllNodesWithText("Make victory card").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Make victory card").performClick()

        // Drawing the card takes real time, longer than the usual second on a busy computer.
        val card = hasContentDescription("I beat No picture with 3 squats. Form score 90, best combo x3")
        compose.waitUntil(5_000) { compose.onAllNodes(card).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(card).assertIsDisplayed()
        compose.onNodeWithText("Victory!").assertDoesNotExist()
        assertEquals(0, camera.running) // Nobody needs it here.

        compose.activityRule.scenario.recreate()
        compose.activityRule.scenario.onActivity { it.setContent(content = content) }
        compose.waitUntil(5_000) { compose.onAllNodes(card).fetchSemanticsNodes().isNotEmpty() }

        goBack()
        compose.onNodeWithText("Victory!").assertIsDisplayed()
        compose.onNodeWithText("Show it off").assertDoesNotExist()
        assertEquals(1, camera.running)
        assertEquals(1, effects.victories) // The victory notes don't play again.
        compose.onNodeWithText("Fight again").assertIsDisplayed()
        compose.onNodeWithText("Back home").performClick()
        assertHome()
    }

    @Test
    fun `the button in the camera leads back to the set up`() {
        compose.setContent(app)
        openSetUp()
        compose.onNodeWithText("Let's go!").performClick()
        compose.onNodeWithText("Back to set up").performClick()
        compose.onNodeWithText("Pick your attack").assertIsDisplayed()
        goBack()
        assertHome()
    }

    @Test
    fun `after a fight, home is one tap away and nothing stays open`() {
        compose.setContent(app)
        compose.onNodeWithText("All bosses").performClick()
        compose.onNodeWithText("Fight Snooze Slime").performClick()
        compose.onNodeWithText("Push-ups").performClick()
        compose.onNodeWithText("Let's go!").performClick()
        compose.onNodeWithText("Back home").performClick()
        assertHome()
        assertTrue(sets.single().isCleared)

        openSetUp()
        compose.onNodeWithText("Push-ups").assertIsSelected() // The next fight starts with the same exercise.
        goBack()
        assertHome()
        goBack()
        assertTrue(compose.activity.isFinishing)
    }

    @Test
    fun `a double tap opens a screen once`() {
        compose.setContent(app)
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Fight").performClick()
        compose.mainClock.advanceTimeBy(60) // The next screen is already coming in.
        compose.onNodeWithText("Pick your attack").assertExists()
        compose.onNodeWithText("Fight").performSemanticsAction(SemanticsActions.OnClick)
        compose.mainClock.autoAdvance = true
        compose.onNodeWithText("Pick your attack").assertIsDisplayed()
        goBack()
        assertHome()
    }

    @Test
    fun `the real camera screen starts the camera once, and stops it on the way back`() {
        val camera = FakeFrontCamera()
        compose.setContent {
            TestApp { visit ->
                CameraScreen(
                    viewModel = viewModel { slimeFight(camera, visit.exercise) { FakeBodyTracker() } },
                    hero = visit.hero,
                    onBack = visit.onBack,
                    onHome = visit.onHome,
                    onMakeCard = visit.onMakeCard,
                )
            }
        }
        openSetUp()
        assertEquals(0, camera.starts)
        compose.onNodeWithText("Let's go!").performClick()
        compose.waitForIdle()
        assertEquals(1, camera.starts)
        assertEquals(1, camera.running)

        goBack()
        compose.onNodeWithText("Pick your attack").assertIsDisplayed()
        assertEquals(0, camera.running)
    }

    private fun assertHome() {
        compose.onNodeWithText("Rep Raid").assertIsDisplayed()
        compose.onNodeWithText("Fight").assertIsDisplayed()
        compose.onNodeWithText("Pick your attack").assertDoesNotExist()
    }

    private fun openSetUp() {
        compose.onNodeWithText("Fight").performClick()
        compose.onNodeWithText("Pick your attack").assertIsDisplayed()
    }

    /** The phone's own back button or gesture. */
    private fun goBack() {
        compose.waitForIdle()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }
}
