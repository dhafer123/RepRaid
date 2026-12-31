package com.dhafer.repraid.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.setContent
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhafer.repraid.FightVisit
import com.dhafer.repraid.RepRaidApp
import com.dhafer.repraid.hero.ChooseHeroScreen
import com.dhafer.repraid.hero.Hero
import com.dhafer.repraid.hero.HeroStore
import com.dhafer.repraid.ui.theme.Ink
import com.dhafer.repraid.ui.theme.RepRaidTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** How the screens change, picture by picture, with the clock in the test's hands. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi") // One dp is one pixel.
class ScreenTransitionsTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val camera = Color.Green
    private var isCameraOn = false
    private var cameraLeft = 0f
    private lateinit var visit: FightVisit

    private val app = @Composable {
        CompositionLocalProvider(LocalEntrance provides rememberEntrance()) {
            RepRaidTheme {
                RepRaidApp { visit ->
                    this.visit = visit
                    DisposableEffect(Unit) {
                        isCameraOn = true
                        onDispose { isCameraOn = false }
                    }
                    Box(
                        Modifier
                            .fillMaxSize()
                            .onGloballyPositioned { cameraLeft = it.positionInWindow().x }
                            .drawBehind { drawRect(camera) },
                    )
                }
            }
        }
    }

    private fun show(hero: Hero? = Hero.Male) {
        HeroStore(compose.activity).hero = hero
        compose.mainClock.autoAdvance = false
        compose.activityRule.scenario.onActivity { it.setContent(content = app) }
    }

    @Test
    fun `the first screen glides in after the launch, but not again when the phone is turned`() {
        show()
        compose.mainClock.advanceTimeByFrame()
        assertEquals(setOf(Ink.toArgb()), colors(draw()))
        compose.mainClock.advanceTimeBy(80)
        assertTrue(Hero.Male.colors.base.toArgb() in colors(draw()))
        assertEquals(Ink.toArgb(), draw().getPixel(2, 400)) // The lines aren't on the left side yet.
        rest()
        assertEquals(Hero.Male.colors.base.toArgb(), draw().getPixel(2, 2))

        compose.activityRule.scenario.recreate()
        compose.activityRule.scenario.onActivity { it.setContent(content = app) }
        compose.mainClock.advanceTimeByFrame()
        assertEquals(Hero.Male.colors.base.toArgb(), draw().getPixel(2, 2))
    }

    @Test
    fun `a new screen comes in from the top right, over the old one`() {
        show()
        rest()
        val home = draw()
        compose.onNodeWithText("All bosses").performClick()
        compose.mainClock.advanceTimeBy(120)
        val between = draw()
        assertNotEquals(home.getPixel(395, 5), between.getPixel(395, 5)) // The new one is here,
        assertEquals(home.getPixel(5, 780), between.getPixel(5, 780)) // and the old one still there.
        assertEquals(home.getPixel(5, 300), between.getPixel(5, 300))
        rest()
        assertNotEquals(home.getPixel(5, 300), draw().getPixel(5, 300))
    }

    @Test
    fun `going back moves too, and shows the screen below at once`() {
        show()
        rest()
        compose.onNodeWithText("All bosses").performClick()
        rest()
        val bosses = draw()
        goBack()
        val pictures = List(12) {
            compose.mainClock.advanceTimeByFrame()
            draw()
        }
        assertTrue(pictures.count { !it.sameAs(bosses) } >= 9)
        rest()
        assertEquals(Hero.Male.colors.base.toArgb(), draw().getPixel(2, 2))
        compose.onNodeWithText("Bosses").assertDoesNotExist()
    }

    @Test
    fun `a button works at its place before it gets there`() {
        show()
        compose.mainClock.advanceTimeBy(64)
        tapMainButton() // "Fight"
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithText("Pick your attack").assertIsDisplayed()
        tapMainButton() // "Let's go!"
        compose.mainClock.advanceTimeBy(100)
        compose.onNode(hasText("VS") and hasClickAction()).assertExists() // Home still has its own "VS".
    }

    @Test
    fun `after going back, taps go to the screen below at once`() {
        show()
        rest()
        tapMainButton()
        rest()
        goBack()
        compose.mainClock.advanceTimeBy(64)
        compose.onNodeWithText("Rep Raid").assertIsDisplayed()
        tapMainButton() // The set up is still leaving. It must not take the tap.
        rest()
        compose.onNodeWithText("Pick your attack").assertIsDisplayed()
        assertFalse(isCameraOn)
    }

    @Test
    fun `the hero's lines cover the fight before the camera goes off, and then glide away`() {
        show()
        rest()
        tapMainButton()
        rest()
        tapMainButton()
        rest() // Now the versus intro shows.
        rest()
        assertEquals(setOf(camera.toArgb()), colors(draw()))

        compose.runOnUiThread { visit.onBack() }
        var wasHalfCovered = false
        var wasCoveredWithCameraOff = false
        repeat(60) {
            compose.mainClock.advanceTimeByFrame()
            val colors = colors(draw())
            assertEquals(0f, cameraLeft, 0f) // The real camera picture can't be moved around.
            if (camera.toArgb() in colors && colors.size > 1) wasHalfCovered = true
            if (!isCameraOn) {
                assertFalse(camera.toArgb() in colors)
                if (Hero.Male.colors.light.toArgb() in colors) wasCoveredWithCameraOff = true
            }
        }
        assertTrue(wasHalfCovered)
        assertTrue(wasCoveredWithCameraOff)
        assertFalse(isCameraOn)
        compose.onNodeWithText("Pick your attack").assertIsDisplayed()
    }

    @Test
    fun `the back gesture moves the lines with the finger, and can be cancelled`() {
        show()
        rest()
        compose.onNodeWithText("All bosses").performClick()
        rest()
        val bosses = draw()
        gesture { dispatchOnBackStarted(at(0f)) }
        gesture { dispatchOnBackProgressed(at(0.25f)) }
        val held = draw()
        assertFalse(held.sameAs(bosses))
        compose.mainClock.advanceTimeBy(500)
        assertEquals(held.getPixel(200, 100), draw().getPixel(200, 100)) // Waits for the finger.

        gesture { dispatchOnBackCancelled() }
        rest()
        compose.onNodeWithText("Bosses").assertIsDisplayed()
        assertEquals(bosses.getPixel(2, 2), draw().getPixel(2, 2))
        compose.onNodeWithText("Rep Raid").assertDoesNotExist()
    }

    @Test
    fun `a cancelled back gesture keeps the camera on`() {
        show()
        rest()
        tapMainButton()
        rest()
        tapMainButton()
        rest() // Now the versus intro shows.
        rest()
        gesture { dispatchOnBackStarted(at(0f)) }
        for (progress in listOf(0.2f, 0.5f, 0.9f)) {
            gesture { dispatchOnBackProgressed(at(progress)) }
            assertTrue(isCameraOn)
        }
        gesture { dispatchOnBackCancelled() }
        rest()
        assertTrue(isCameraOn)
        assertEquals(setOf(camera.toArgb()), colors(draw()))
    }

    private fun gesture(step: OnBackPressedDispatcher.() -> Unit) {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.step() }
        compose.mainClock.advanceTimeBy(100)
    }

    private fun at(progress: Float) = BackEventCompat(0f, 400f, progress, BackEventCompat.EDGE_LEFT)

    @Test
    fun `a tap on a hero sends new lines over their side only`() {
        show(hero = null)
        rest()
        val before = draw()
        val nextToHer = 230 to 290 // On her light line.
        val belowTheLines = 390 to 640
        assertEquals(Hero.Female.colors.light.toArgb(), before.at(nextToHer))
        compose.onNodeWithText("Female").performClick()
        val seen = List(40) {
            compose.mainClock.advanceTimeByFrame()
            draw().also { assertEquals(before.getPixel(10, 300), it.getPixel(10, 300)) }
        }
        // The old lines stay until the new ones are there, so her side is never empty.
        assertEquals(Hero.Female.colors.light.toArgb(), seen.first().at(nextToHer))
        assertTrue(seen.any { it.at(belowTheLines) != before.at(belowTheLines) })
        rest()
        assertEquals(Hero.Female.colors.light.toArgb(), draw().at(nextToHer))
        assertEquals(before.at(belowTheLines), draw().at(belowTheLines))
    }

    /** Android's own answer to a touch is a dark box around half of the screen. */
    @Test
    fun `a touch on a hero draws nothing over them`() {
        var boxes = 0
        val box = object : IndicationNodeFactory {
            override fun create(interactionSource: InteractionSource): DelegatableNode {
                boxes++
                return object : Modifier.Node() {}
            }
            override fun equals(other: Any?) = this === other
            override fun hashCode() = 0
        }
        compose.setContent {
            RepRaidTheme {
                CompositionLocalProvider(LocalIndication provides box) { ChooseHeroScreen(onContinue = {}) }
            }
        }
        compose.onNodeWithText("Female").performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(300)
        compose.waitForIdle()
        assertEquals(0, boxes)
    }

    private fun Bitmap.at(place: Pair<Int, Int>) = getPixel(place.first, place.second)

    /** Where every screen has its main button. */
    private fun tapMainButton() {
        compose.onRoot().performTouchInput { click(Offset(200f, 755f)) }
        compose.mainClock.advanceTimeByFrame()
    }

    private fun goBack() = compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }

    /** Until nothing glides anymore. */
    private fun rest() = compose.mainClock.advanceTimeBy(1_500)

    private fun draw(): Bitmap {
        val screen = Bitmap.createBitmap(400, 800, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread {
            val canvas = Canvas(screen)
            canvas.drawColor(Ink.toArgb()) // The window's own color.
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
