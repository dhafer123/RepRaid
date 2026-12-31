package com.dhafer.repraid.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhafer.repraid.TestApp
import com.dhafer.repraid.hero.HeroStore
import com.dhafer.repraid.ui.theme.RepRaidTheme
import com.dhafer.repraid.welcome.WelcomeScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** With animations turned off in the phone's settings, one screen simply follows the other. The versus intro is a still picture. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class AnimationsOffTest {

    private object Off : MotionDurationScale {
        override val scaleFactor = 0f
    }

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>(effectContext = Off)

    @Test
    fun `nothing moves on the way through the app`() {
        HeroStore(compose.activity).hero = null
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalEntrance provides rememberEntrance()) {
                RepRaidTheme { TestApp { Box(Modifier.fillMaxSize().background(Color.Green)) } }
            }
        }
        assertEquals("launch", 1, picturesAfter {}.size)
        // The two slabs change their color, and that is all.
        assertOneChange("choosing") { compose.onNodeWithText("Female").performClick() }
        assertOneChange("home") { compose.onNodeWithText("Continue").performClick() }
        assertOneChange("bosses") { compose.onNodeWithText("All bosses").performClick() }
        assertOneChange("set up") { compose.onNodeWithText("Fight Snooze Slime").performClick() }
        assertOneChange("back") { goBack() }
        compose.onNodeWithText("Fight Snooze Slime").assertIsDisplayed()
        compose.onNodeWithText("Fight Snooze Slime").performClick()
        compose.mainClock.advanceTimeBy(500)
        assertOneChange("versus intro") { compose.onNodeWithText("Let's go!").performClick() }
        compose.onNodeWithText("VS").assertIsDisplayed()
        assertOneChange("fight") { compose.mainClock.advanceTimeBy(1_000) }
        assertOneChange("back from the fight") { goBack() }
        compose.onNodeWithText("Pick your attack").assertIsDisplayed()
    }

    @Test
    fun `the fight on the welcome screen stands still`() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalEntrance provides rememberEntrance()) {
                RepRaidTheme { WelcomeScreen(onStart = {}) }
            }
        }
        val first = picturesAfter {}.single()
        repeat(10) { assertTrue(picturesAfter {}.single().sameAs(first)) } // One second each.
    }

    /** The old picture and then the new one, with nothing in between. */
    private fun assertOneChange(name: String, action: () -> Unit) {
        val before = draw()
        val after = picturesAfter(action).filterNot { it.sameAs(before) }
        assertTrue("$name: ${after.size} new pictures", after.size == 1)
    }

    /** All different pictures of the next second. */
    private fun picturesAfter(action: () -> Unit): List<Bitmap> {
        action()
        val pictures = mutableListOf<Bitmap>()
        repeat(60) {
            compose.mainClock.advanceTimeByFrame()
            val picture = draw()
            if (pictures.none { it.sameAs(picture) }) pictures += picture
        }
        return pictures
    }

    private fun goBack() = compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }

    private fun draw(): Bitmap {
        val screen = Bitmap.createBitmap(400, 800, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread {
            compose.activity.findViewById<View>(android.R.id.content).draw(Canvas(screen))
        }
        return screen
    }
}
