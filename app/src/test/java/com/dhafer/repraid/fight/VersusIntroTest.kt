package com.dhafer.repraid.fight

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhafer.repraid.FightVisit
import com.dhafer.repraid.R
import com.dhafer.repraid.RepRaidApp
import com.dhafer.repraid.bosses.AllBosses
import com.dhafer.repraid.bosses.ListedBoss
import com.dhafer.repraid.bosses.Opponent
import com.dhafer.repraid.camera.CameraScreen
import com.dhafer.repraid.camera.CameraViewModel
import com.dhafer.repraid.camera.FakeFrontCamera
import com.dhafer.repraid.hero.Hero
import com.dhafer.repraid.hero.HeroStore
import com.dhafer.repraid.pose.FakeBodyTracker
import com.dhafer.repraid.pose.bodyWithKnees
import com.dhafer.repraid.sound.FakeGameSounds
import com.dhafer.repraid.sound.GameSound
import com.dhafer.repraid.sound.LocalGameSounds
import com.dhafer.repraid.ui.theme.BossRed
import com.dhafer.repraid.ui.theme.RepRaidTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** From "Let's go!" to getting in position, with the clock in the test's hands. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi") // One dp is one pixel.
class VersusIntroTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val camera = Color.Green
    private var isCameraOn = false
    private var cameraTaps = 0
    private lateinit var visit: FightVisit

    private val sounds = FakeGameSounds()
    private var bosses: List<ListedBoss> = AllBosses

    private val fakeFight = @Composable { visit: FightVisit ->
        this.visit = visit
        DisposableEffect(Unit) {
            isCameraOn = true
            onDispose { isCameraOn = false }
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(camera)
                .clickable { cameraTaps++ },
        )
    }

    private fun show(hero: Hero = Hero.Male, fight: @Composable (FightVisit) -> Unit = fakeFight) {
        HeroStore(compose.activity).hero = hero
        compose.mainClock.autoAdvance = false
        setContent(fight)
        compose.mainClock.advanceTimeBy(1_000)
    }

    private fun setContent(fight: @Composable (FightVisit) -> Unit = fakeFight) =
        compose.activityRule.scenario.onActivity {
            it.setContent {
                CompositionLocalProvider(LocalGameSounds provides sounds) {
                    RepRaidTheme { RepRaidApp(bosses, fight) }
                }
            }
        }

    private fun openSetUp() {
        compose.onNodeWithText("Fight").performClick()
        compose.mainClock.advanceTimeBy(1_000)
    }

    private fun letsGo() {
        compose.onNodeWithText("Let's go!").performClick()
        compose.mainClock.advanceTimeByFrame()
    }

    @Test
    fun `the hero comes from the left and the boss from the right, over the set up`() {
        show(Hero.Female)
        openSetUp()
        val setUp = draw()
        letsGo()
        compose.mainClock.advanceTimeBy(64)
        val coming = draw()
        val hero = Hero.Female.colors
        assertTrue(coming.getPixel(1, 300) in listOf(hero.base, hero.light, Color.White).map { it.toArgb() })
        assertEquals(BossRed.toArgb(), coming.getPixel(398, 500))
        assertEquals(setUp.getPixel(200, 20), coming.getPixel(200, 20)) // Still there in the middle.
        assertFalse(isCameraOn)

        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithText("VS").assertIsDisplayed()
        compose.onNodeWithText("Snooze Slime").assertIsDisplayed()
        assertTrue(isCameraOn) // Behind the intro,
        assertTrue(visit.isCovered)
        assertFalse(camera.toArgb() in colors(draw())) // where nobody sees it.

        compose.mainClock.advanceTimeBy(2_000)
        assertFight()
    }

    /** Between the set up and the fight there is never a hole, and the camera never shows too early. */
    @Test
    fun `the picture is never empty on the way`() {
        show()
        openSetUp()
        letsGo()
        var wasCameraSeen = false
        repeat(180) {
            compose.mainClock.advanceTimeByFrame()
            val picture = draw(empty = Color.Magenta)
            val colors = colors(picture)
            assertFalse("Frame $it", Color.Magenta.toArgb() in colors)
            val isCameraSeen = camera.toArgb() in colors
            if (wasCameraSeen) assertTrue(isCameraSeen)
            wasCameraSeen = isCameraSeen
        }
        assertTrue(wasCameraSeen)
    }

    @Test
    fun `a tap skips it, but the second tap on the button doesn't`() {
        show()
        openSetUp()
        letsGo()
        tap() // Still too early.
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithText("VS").assertIsDisplayed()

        tap()
        compose.mainClock.advanceTimeBy(500)
        assertFight()
        assertEquals(0, cameraTaps) // Both taps were for the intro.
        tap()
        assertEquals(1, cameraTaps)
    }

    @Test
    fun `the clash comes when the VS lands`() {
        show()
        openSetUp()
        letsGo()
        compose.mainClock.advanceTimeBy(560)
        assertFalse(GameSound.Clash in sounds.heard())
        compose.mainClock.advanceTimeBy(160)
        assertEquals(listOf(GameSound.Clash), sounds.heard())
        compose.mainClock.advanceTimeBy(3_000)
        assertEquals(emptyList<GameSound>(), sounds.heard())
    }

    @Test
    fun `an intro that is skipped before the clash stays without one`() {
        show()
        openSetUp()
        letsGo()
        compose.mainClock.advanceTimeBy(450)
        sounds.heard()
        tap()
        compose.mainClock.advanceTimeBy(3_000)
        assertEquals(listOf(GameSound.Tap), sounds.heard())
        assertFight()
    }

    @Test
    fun `turning the phone doesn't play it again, neither during the intro nor in the fight`() {
        show()
        openSetUp()
        letsGo()
        compose.mainClock.advanceTimeBy(1_000)
        repeat(2) {
            compose.activityRule.scenario.recreate()
            setContent()
            sounds.heard()
            compose.mainClock.advanceTimeByFrame()
            assertFight()
            compose.mainClock.advanceTimeBy(1_000)
            assertFight()
            assertEquals(emptyList<GameSound>(), sounds.heard())
        }
    }

    @Test
    fun `every new fight has its own intro`() {
        show()
        openSetUp()
        repeat(2) {
            letsGo()
            compose.mainClock.advanceTimeBy(1_000)
            compose.onNodeWithText("VS").assertIsDisplayed()
            compose.mainClock.advanceTimeBy(2_000)
            assertFight()
            back()
        }
    }

    @Test
    fun `going back during the intro leads to the set up`() {
        show()
        openSetUp()
        letsGo()
        compose.mainClock.advanceTimeBy(1_000)
        back()
        compose.onNodeWithText("Pick your attack").assertIsDisplayed()
        compose.onNodeWithText("VS").assertDoesNotExist()
        assertFalse(isCameraOn)
    }

    /** Named like the golem, because names have to be in the app's texts. */
    private val testBoss = Opponent(
        id = "test",
        boss = Boss(health = 20), // One clean squat.
        sprites = with(SnoozeSlimeSprites) {
            BossSprites(R.string.boss_couch_golem, idle, tired, hit, criticalHit, defeated)
        },
    )

    @Test
    fun `after a victory it plays again with the same boss, and the new fight starts behind it`() {
        bosses = listOf(testBoss)
        val frontCamera = FakeFrontCamera()
        val tracker = FakeBodyTracker()
        var timeMs = 0L
        tracker.bodyIn = { if (it % 6_000 in 4_500L..5_000L) bodyWithKnees(60f, 60f) else bodyWithKnees(155f, 155f) }
        fun stand(forMs: Int) = repeat(forMs / 50) {
            frontCamera.takePicture(timeMs)
            compose.waitUntil { tracker.seen.lastOrNull() == timeMs }
            timeMs += 50
            compose.mainClock.advanceTimeBy(50)
        }
        show { visit ->
            CameraScreen(
                viewModel = viewModel { CameraViewModel(frontCamera, visit.opponent, visit.exercise) { tracker } },
                hero = visit.hero,
                onBack = visit.onBack,
                onHome = visit.onHome,
                isCovered = visit.isCovered,
                onFightAgain = visit.onFightAgain,
                effects = FakeFightEffects(),
            )
        }
        openSetUp()
        letsGo()
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNode(hasText("Couch Golem")).assertIsDisplayed()
        compose.mainClock.advanceTimeBy(2_000)
        stand(forMs = 7_500)
        compose.onNodeWithText("Victory!").assertIsDisplayed()

        sounds.heard()
        compose.onNodeWithText("Fight again").performClick()
        compose.mainClock.advanceTimeBy(1_000)
        assertEquals(listOf(GameSound.Tap, GameSound.Forward, GameSound.Clash), sounds.heard())
        compose.onNodeWithText("VS").assertIsDisplayed()
        stand(forMs = 1_000) // Already in position, but nobody counts down behind the intro.
        compose.onNodeWithText("Victory!").assertDoesNotExist()
        assertTrue(compose.onAllNodesWithText("Get in position").fetchSemanticsNodes().isNotEmpty())
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithText("VS").assertDoesNotExist()
        compose.onNodeWithText("Get in position").assertIsDisplayed()
        assertEquals(1, frontCamera.starts) // The camera stayed on.
    }

    private fun assertFight() {
        assertEquals(setOf(camera.toArgb()), colors(draw()))
        assertTrue(isCameraOn)
        assertFalse(visit.isCovered)
        compose.onNodeWithText("VS").assertDoesNotExist()
    }

    private fun tap() {
        compose.onRoot().performTouchInput { click(Offset(200f, 755f)) }
        compose.mainClock.advanceTimeByFrame()
    }

    private fun back() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        // In small steps, because Android hands over some of the changes only between them.
        repeat(15) {
            compose.mainClock.advanceTimeBy(100)
            compose.waitForIdle()
        }
    }

    private fun draw(empty: Color = Color.Black): Bitmap {
        val screen = Bitmap.createBitmap(400, 800, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread {
            val canvas = Canvas(screen)
            canvas.drawColor(empty.toArgb())
            compose.activity.findViewById<View>(android.R.id.content).draw(canvas)
        }
        return screen
    }

    private fun colors(picture: Bitmap): Set<Int> {
        val pixels = IntArray(picture.width * picture.height)
        picture.getPixels(pixels, 0, picture.width, 0, 0, picture.width, picture.height)
        return pixels.toSet()
    }
}
