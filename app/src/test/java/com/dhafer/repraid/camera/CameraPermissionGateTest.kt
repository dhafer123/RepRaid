package com.dhafer.repraid.camera

import android.Manifest
import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhafer.repraid.hero.Hero
import com.dhafer.repraid.hero.HeroStore
import com.dhafer.repraid.ui.theme.RepRaidTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Who asks for the camera: both heroes before the choice, and only the chosen one after it. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi") // One dp is one pixel.
class CameraPermissionGateTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val phone = shadowOf(ApplicationProvider.getApplicationContext<Application>())

    private fun showGate() = compose.setContent {
        RepRaidTheme { CameraPermissionGate(HeroStore(compose.activity)) { Text("The app") } }
    }

    @Test
    fun `both heroes ask on the first launch`() {
        showGate()
        compose.onNodeWithText("Allow camera").assertIsDisplayed()
        assertEquals(Hero.entries.toSet(), heroesOnScreen())
        assertEquals(Hero.Male.colors.base.toArgb(), draw().getPixel(2, 2))
    }

    @Test
    fun `only the chosen hero asks later, in their own colors`() {
        HeroStore(compose.activity).hero = Hero.Female
        showGate()
        assertEquals(setOf(Hero.Female), heroesOnScreen())
        assertEquals(Hero.Female.colors.base.toArgb(), draw().getPixel(2, 2))
    }

    @Test
    fun `when the camera is taken away after the choice, only the chosen hero asks for it`() {
        phone.grantPermissions(Manifest.permission.CAMERA)
        showGate()
        compose.onNodeWithText("The app").assertIsDisplayed()
        HeroStore(compose.activity).hero = Hero.Male

        compose.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        phone.denyPermissions(Manifest.permission.CAMERA)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.onNodeWithText("The app").assertDoesNotExist()
        compose.onNodeWithText("Allow camera").assertIsDisplayed()
        assertEquals(setOf(Hero.Male), heroesOnScreen())
    }

    /** The heroes with a color on the screen that only their picture has. */
    private fun heroesOnScreen(): Set<Hero> {
        val screen = draw().colors()
        val pictures = Hero.entries.associateWith { hero -> hero.idle.frames.flatMap { colorsOf(it) }.toSet() }
        return Hero.entries.filter { hero ->
            val others = pictures.filterKeys { it != hero }.values.flatten().toSet()
            val own = pictures.getValue(hero) - others
            own.count { it in screen } > own.size / 4 // Only one of the pictures shows at a time.
        }.toSet()
    }

    private fun colorsOf(picture: Int): Set<Int> {
        val options = BitmapFactory.Options().apply { inScaled = false }
        return BitmapFactory.decodeResource(compose.activity.resources, picture, options).colors()
    }

    private fun Bitmap.colors(): Set<Int> {
        val pixels = IntArray(width * height)
        getPixels(pixels, 0, width, 0, 0, width, height)
        return pixels.filter { it ushr 24 == 0xFF }.toSet()
    }

    private fun draw(): Bitmap {
        compose.waitForIdle()
        val screen = Bitmap.createBitmap(400, 800, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread {
            compose.activity.findViewById<View>(android.R.id.content).draw(Canvas(screen))
        }
        return screen
    }
}
