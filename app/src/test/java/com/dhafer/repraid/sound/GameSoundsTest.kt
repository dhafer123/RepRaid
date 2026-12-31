package com.dhafer.repraid.sound

import android.content.Context
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhafer.repraid.RepRaidApp
import com.dhafer.repraid.hero.Hero
import com.dhafer.repraid.hero.HeroStore
import com.dhafer.repraid.sound.GameSound.Back
import com.dhafer.repraid.sound.GameSound.Clash
import com.dhafer.repraid.sound.GameSound.Forward
import com.dhafer.repraid.sound.GameSound.Tap
import com.dhafer.repraid.ui.theme.RepRaidTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

/** Which sound comes when, and the switch for them. */
@RunWith(AndroidJUnit4::class)
class GameSoundsTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val sounds = FakeGameSounds()

    private fun showApp(hero: Hero? = Hero.Male) {
        HeroStore(compose.activity).hero = hero
        compose.setContent {
            CompositionLocalProvider(
                LocalGameSounds provides sounds,
                LocalEffectSettings provides rememberEffectSettings(),
            ) {
                RepRaidTheme {
                    RepRaidApp { visit ->
                        Column {
                            EffectSwitches(rememberEffectSettings())
                            Button(onClick = visit.onHome) { Text("Back home") }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun tap(button: String): List<GameSound> {
        compose.onNodeWithText(button).performClick()
        compose.waitForIdle()
        return sounds.heard()
    }

    private fun goBack(): List<GameSound> {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        return sounds.heard()
    }

    @Test
    fun `every button beeps, and every change of the screen has one sound`() {
        showApp()
        assertEquals(emptyList<GameSound>(), sounds.heard()) // Opening the app is silent.
        assertEquals(listOf(Tap, Forward), tap("All bosses"))
        assertEquals(listOf(Tap), tap("Ready to fight"))
        assertEquals(listOf(Tap, Forward), tap("Fight Snooze Slime"))
        assertEquals(listOf(Tap), tap("Push-ups"))
        assertEquals(listOf(Back), goBack())
        assertEquals(listOf(Back), goBack())
        assertEquals(listOf(Tap, Forward), tap("Fight"))
        assertEquals(listOf(Tap, Forward, Clash), tap("Let's go!"))
        assertEquals(listOf(Back), tap("Back home")) // Two screens at once. The test's own button is silent.
    }

    @Test
    fun `choosing a hero can be heard`() {
        showApp(hero = null)
        assertEquals(listOf(Tap), tap("Female"))
        assertEquals(listOf(Tap, Forward), tap("Continue"))
    }

    @Test
    fun `the switch on home and the one in the fight are the same`() {
        showApp()
        compose.onNodeWithContentDescription("Sound").assertIsOn().performClick().assertIsOff()
        tap("Fight")
        compose.onAllNodesWithContentDescription("Sound").assertCountEquals(0)
        tap("Let's go!")
        compose.onNodeWithContentDescription("Sound").assertIsOff().performClick().assertIsOn()
        tap("Back home")
        compose.onNodeWithContentDescription("Sound").assertIsOn()
        assertTrue(EffectSettings(compose.activity).isSoundOn)
    }

    @Test
    fun `the phone plays each sound, and none while the switch is off`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val settings = EffectSettings(context)
        val soundPool = gameSoundPool()
        val phone = PhoneGameSounds(context, settings, soundPool)
        GameSound.entries.forEach { shadowOf(soundPool).notifyResourceLoaded(it.file, true) }
        shadowOf(Looper.getMainLooper()).idle()

        for (sound in GameSound.entries) {
            phone.play(sound)
            assertEquals(listOf(sound), GameSound.entries.filter { shadowOf(soundPool).wasResourcePlayed(it.file) })
            shadowOf(soundPool).clearPlayed()
        }
        settings.isSoundOn = false
        GameSound.entries.forEach(phone::play)
        assertFalse(GameSound.entries.any { shadowOf(soundPool).wasResourcePlayed(it.file) })
        phone.close()
    }
}
