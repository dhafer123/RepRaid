package com.dhafer.repraid.welcome

import android.Manifest
import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhafer.repraid.camera.CameraPermissionGate
import com.dhafer.repraid.hero.Hero
import com.dhafer.repraid.hero.HeroStore
import com.dhafer.repraid.sound.EffectSettings
import com.dhafer.repraid.sound.FakeGameSounds
import com.dhafer.repraid.sound.GameSound
import com.dhafer.repraid.sound.WithGameSounds
import com.dhafer.repraid.ui.theme.RepRaidTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Who is greeted, what leads on from there, and the small fight that plays by itself. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi") // One dp is one pixel.
class WelcomeTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val sounds = FakeGameSounds()

    private val app = @Composable {
        val heroStore = remember { HeroStore(compose.activity) }
        WithGameSounds(remember { EffectSettings(compose.activity) }, sounds) {
            RepRaidTheme {
                WelcomeGate(heroStore) { CameraPermissionGate(heroStore) { Text("The app") } }
            }
        }
    }

    // Like the real activity, which sets its content again after each turn.
    private fun showApp() = compose.activityRule.scenario.onActivity { it.setContent(content = app) }

    @Test
    fun `a new player is greeted first, and gets from there to the camera question`() {
        showApp()
        compose.onNode(hasText("Welcome to") and hasText("Rep Raid")).assertIsDisplayed()
        for (step in listOf("Your workout is a boss fight.", "Do squats or push-ups to attack.", "Better form hits the boss harder.")) {
            compose.onNodeWithText(step).performScrollTo().assertIsDisplayed()
        }
        compose.onNodeWithText("Allow camera").assertDoesNotExist()

        compose.onNodeWithText("I'm ready").performClick()
        compose.onNodeWithText("Allow camera").assertIsDisplayed()
        compose.onNodeWithText("Welcome to").assertDoesNotExist()
        assertEquals(listOf(GameSound.Tap, GameSound.Forward), sounds.heard())

        compose.activityRule.scenario.recreate()
        showApp()
        compose.onNodeWithText("Allow camera").assertIsDisplayed()
    }

    @Test
    fun `whoever allowed the camera isn't greeted again`() {
        shadowOf(ApplicationProvider.getApplicationContext<Application>()).grantPermissions(Manifest.permission.CAMERA)
        showApp()
        compose.onNodeWithText("The app").assertIsDisplayed()
    }

    @Test
    fun `whoever has a hero isn't greeted again, also when the camera was taken away`() {
        HeroStore(compose.activity).hero = Hero.Female
        showApp()
        compose.onNodeWithText("Allow camera").assertIsDisplayed()
    }

    @Test
    fun `both heroes take turns, and nobody hears it`() {
        compose.mainClock.autoAdvance = false
        showApp()
        val turns = mutableListOf<Hero>()
        repeat(170) { // A turn is about 7 seconds.
            compose.mainClock.advanceTimeBy(100)
            val hero = Hero.entries.find { it.colors.base.toArgb() == draw().getPixel(2, 2) }
            if (hero != null && hero != turns.lastOrNull()) turns += hero
        }
        assertEquals(listOf(Hero.Male, Hero.Female, Hero.Male), turns)
        assertEquals(emptyList<GameSound>(), sounds.heard())
    }

    @Test
    fun `each hero hits the boss twice`() {
        compose.mainClock.autoAdvance = false
        val demo = DemoFight()
        var isDone = false
        compose.setContent {
            LaunchedEffect(Unit) {
                demo.play()
                isDone = true
            }
        }
        val damage = mutableListOf<Int?>()
        repeat(1_000) {
            compose.mainClock.advanceTimeByFrame()
            val shown = demo.strike.shownHit?.damage
            if (damage.isEmpty() || damage.last() != shown) damage += shown
        }
        assertEquals(listOf(null, 22, null, 24, null), damage)
        assertEquals(true, isDone)
    }

    private fun draw(): Bitmap {
        val screen = Bitmap.createBitmap(400, 800, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread {
            compose.activity.findViewById<View>(android.R.id.content).draw(Canvas(screen))
        }
        return screen
    }
}
