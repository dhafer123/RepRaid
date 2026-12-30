package com.dhafer.repraid.fight

import android.content.Context
import android.media.SoundPool
import android.os.Vibrator
import android.os.VibratorManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhafer.repraid.R
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowVibrator

/** The real sounds and vibrations, in Robolectric's simulated phone. */
@RunWith(AndroidJUnit4::class)
class PhoneFightEffectsTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val soundPool = fightSoundPool()

    private val sounds = listOf(
        R.raw.sound_hit_weak,
        R.raw.sound_hit_normal,
        R.raw.sound_hit_critical,
        R.raw.sound_victory,
    )

    @After
    fun release() = soundPool.release()

    private fun SoundPool.played() = sounds.filter { shadowOf(this).wasResourcePlayed(it) }

    private fun effectsWithSound() = PhoneFightEffects(context, soundPool).also {
        sounds.forEach { sound -> shadowOf(soundPool).notifyResourceLoaded(sound, true) }
    }

    @Test
    fun `each strength and the victory have their own sound`() {
        val effects = effectsWithSound()
        HitStrength.entries.forEachIndexed { index, strength ->
            effects.hit(strength)
            assertEquals(listOf(sounds[index]), soundPool.played())
            shadowOf(soundPool).clearPlayed()
        }
        effects.victory()
        assertEquals(listOf(R.raw.sound_victory), soundPool.played())
    }

    @Test
    fun `better form vibrates longer, and only the critical hit vibrates twice`() {
        checkVibrations(shadowOf(context.getSystemService(VibratorManager::class.java).defaultVibrator))
    }

    @Test
    @Config(sdk = [28]) // The oldest Android the app runs on has other ways to vibrate.
    fun `it vibrates the same on Android 9`() {
        checkVibrations(shadowOf(context.getSystemService(Vibrator::class.java)))
    }

    private fun checkVibrations(vibrator: ShadowVibrator) {
        val effects = PhoneFightEffects(context, soundPool = null) // The sound is off.
        effects.hit(HitStrength.Weak)
        assertTrue(vibrator.isVibrating)
        assertEquals(50, vibrator.milliseconds)
        effects.hit(HitStrength.Normal)
        assertEquals(100, vibrator.milliseconds)
        effects.hit(HitStrength.Critical)
        assertArrayEquals(longArrayOf(70, 50, 180), vibrator.pattern)
        assertEquals(-1, vibrator.repeat)
        effects.victory()
        assertEquals(7, vibrator.pattern.size)
    }
}
