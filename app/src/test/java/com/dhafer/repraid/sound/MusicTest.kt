package com.dhafer.repraid.sound

import android.media.AudioAttributes
import android.media.AudioManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhafer.repraid.RepRaidApp
import com.dhafer.repraid.hero.Hero
import com.dhafer.repraid.hero.HeroStore
import com.dhafer.repraid.sound.Track.Fight
import com.dhafer.repraid.sound.Track.Menu
import com.dhafer.repraid.ui.theme.RepRaidTheme
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowAudioManager

/** Which music plays when, and when there is none. */
@RunWith(AndroidJUnit4::class)
class MusicTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val player = FakeMusicPlayer()
    private val audio: ShadowAudioManager
        get() = shadowOf(compose.activity.getSystemService(AudioManager::class.java))

    /** With buttons instead of the camera. */
    private val app = @Composable {
        val context = LocalContext.current
        RepRaidTheme {
            WithGameSounds(remember { EffectSettings(context) }, sounds = { }) {
                WithMusic(viewModel { Music(player) }) {
                    RepRaidApp(remember { HeroStore(context) }, levels = emptyFlow(), fights = emptyFlow()) { visit ->
                        Column {
                            EffectSwitches(LocalEffectSettings.current)
                            Button(onClick = { visit.onWonChange(true) }) { Text("Win") }
                            Button(
                                onClick = {
                                    visit.onFightAgain()
                                    visit.onWonChange(false)
                                },
                            ) { Text("Fight again") }
                            Button(onClick = visit.onHome) { Text("Back home") }
                        }
                    }
                }
            }
        }
    }

    @Before
    fun chooseHero() {
        HeroStore(compose.activity).hero = Hero.Male
    }

    /** Like the real activity, which sets its content again after each turn. */
    private fun showApp() {
        compose.activityRule.scenario.onActivity { it.setContent(content = app) }
        compose.waitForIdle()
    }

    private fun tap(button: String) {
        compose.onNodeWithText(button).performClick()
        compose.waitForIdle()
    }

    private fun otherAppPlays(vararg usages: Int) {
        audio.setActivePlaybackConfigurationsFor(usages.map { AudioAttributes.Builder().setUsage(it).build() })
    }

    private fun focusChanges(to: Int) {
        val request = checkNotNull(audio.lastAudioFocusRequest)
        compose.runOnUiThread { request.listener.onAudioFocusChange(to) }
        compose.waitForIdle()
    }

    @Test
    fun `the menus share one music, and the fight has its own`() {
        showApp()
        assertEquals(Menu, player.playing)
        tap("All bosses")
        tap("Fight Snooze Slime")
        assertEquals(listOf(Menu), player.started) // It goes on from screen to screen.
        tap("Let's go!")
        assertEquals(Fight, player.playing)
        tap("Back home")
        assertEquals(Menu, player.playing)
        assertEquals(listOf(Menu, Fight, Menu), player.started)
    }

    @Test
    fun `the fight music starts with the clash`() {
        showApp()
        tap("Fight")
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Let's go!").performClick()
        compose.mainClock.advanceTimeBy(500)
        assertNull(player.playing)
        compose.mainClock.advanceTimeBy(400)
        assertEquals(Fight, player.playing)
    }

    @Test
    fun `the victory notes are alone, and the next fight has its music again`() {
        showApp()
        tap("Fight")
        tap("Let's go!")
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Win").performClick()
        compose.mainClock.advanceTimeBy(1_700)
        assertNull(player.playing)
        compose.mainClock.advanceTimeBy(500)
        assertEquals(Menu, player.playing)
        compose.mainClock.autoAdvance = true
        tap("Fight again")
        assertEquals(Fight, player.playing)
        assertEquals(listOf(Menu, Fight, Menu, Fight), player.started)
    }

    @Test
    fun `the switch works at once, on every screen, and is remembered`() {
        showApp()
        compose.onNodeWithContentDescription("Music").assertIsOn().performClick().assertIsOff()
        compose.waitForIdle()
        assertNull(player.playing)
        compose.onNodeWithContentDescription("Sound").assertIsOn() // The beeps have their own switch.
        assertFalse(EffectSettings(compose.activity).isMusicOn)
        tap("Fight")
        tap("Let's go!")
        assertNull(player.playing)
        compose.onNodeWithContentDescription("Music").assertIsOff().performClick().assertIsOn()
        compose.waitForIdle()
        assertEquals(Fight, player.playing)
        assertTrue(EffectSettings(compose.activity).isMusicOn)
    }

    @Test
    fun `leaving the app stops the music, and coming back starts it again`() {
        showApp()
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        assertNull(player.playing)
        assertNotNull(audio.lastAbandonedAudioFocusRequest)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.waitForIdle()
        assertEquals(Menu, player.playing)
    }

    @Test
    fun `turning the phone keeps the player, and the music of the fight`() {
        showApp()
        tap("Fight")
        tap("Let's go!")
        compose.activityRule.scenario.recreate()
        showApp()
        assertEquals(Fight, player.playing)
        assertFalse(player.isClosed)

        tap("Win")
        compose.mainClock.advanceTimeBy(2_500) // The victory notes.
        assertEquals(Menu, player.playing)
        compose.activityRule.scenario.recreate()
        showApp()
        assertEquals(Menu, player.playing)
        assertEquals(listOf(Menu, Fight, Fight, Menu, Menu), player.started) // No fight music after the victory.
    }

    @Test
    fun `it stays silent while the player's own music is playing`() {
        otherAppPlays(AudioAttributes.USAGE_MEDIA)
        showApp()
        assertNull(player.playing)
        assertNull(audio.lastAudioFocusRequest) // Asking for it would stop their music.
        tap("Fight")
        tap("Let's go!")
        assertNull(player.playing)

        otherAppPlays()
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.waitForIdle()
        assertEquals(Fight, player.playing)
    }

    @Test
    fun `the app's own beeps are not somebody else's music`() {
        otherAppPlays(AudioAttributes.USAGE_GAME)
        showApp()
        assertEquals(Menu, player.playing)
    }

    @Test
    fun `it waits during a call, and gives way to music that starts later`() {
        showApp()
        focusChanges(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
        assertNull(player.playing)
        focusChanges(AudioManager.AUDIOFOCUS_GAIN)
        assertEquals(Menu, player.playing)
        focusChanges(AudioManager.AUDIOFOCUS_LOSS)
        assertNull(player.playing)
        tap("Fight")
        assertNull(player.playing)
    }
}
