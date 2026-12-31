package com.dhafer.repraid.fight

import android.content.Context
import android.media.SoundPool
import android.os.Vibrator
import android.os.VibratorManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhafer.repraid.R
import com.dhafer.repraid.sound.EffectSettings
import com.dhafer.repraid.sound.gameSoundPool
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    private val settings = EffectSettings(context)
    private val soundPool = gameSoundPool()

    private val sounds = listOf(
        R.raw.sound_hit_weak,
        R.raw.sound_hit_normal,
        R.raw.sound_hit_critical,
        R.raw.sound_victory,
        R.raw.sound_boss_punish,
        R.raw.sound_boss_snack,
        R.raw.sound_boss_crash,
    )

    @After
    fun release() = soundPool.release()

    private fun SoundPool.played() = sounds.filter { shadowOf(this).wasResourcePlayed(it) }

    private fun effectsWithSound() = PhoneFightEffects(context, settings, soundPool).also {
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
    fun `each move of a boss and its end have their own sound`() {
        val effects = effectsWithSound()
        effects.move(BossMove.Punish)
        assertEquals(listOf(R.raw.sound_boss_punish), soundPool.played())
        shadowOf(soundPool).clearPlayed()
        effects.move(BossMove.Snack)
        assertEquals(listOf(R.raw.sound_boss_snack), soundPool.played())
        shadowOf(soundPool).clearPlayed()
        effects.crash()
        assertEquals(listOf(R.raw.sound_boss_crash), soundPool.played())
    }

    @Test
    fun `each switch turns off only its own effect, also during a fight`() {
        val vibrator = shadowOf(context.getSystemService(VibratorManager::class.java).defaultVibrator)
        val effects = effectsWithSound()

        settings.isVibrationOn = false
        effects.hit(HitStrength.Critical)
        effects.victory()
        assertEquals(listOf(R.raw.sound_hit_critical, R.raw.sound_victory), soundPool.played())
        assertFalse(vibrator.isVibrating)
        shadowOf(soundPool).clearPlayed()

        settings.isVibrationOn = true
        settings.isSoundOn = false
        effects.hit(HitStrength.Normal)
        assertEquals(emptyList<Int>(), soundPool.played())
        assertTrue(vibrator.isVibrating)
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
        val effects = PhoneFightEffects(context, settings, soundPool)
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
