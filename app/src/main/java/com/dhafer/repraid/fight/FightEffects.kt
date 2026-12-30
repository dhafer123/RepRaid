package com.dhafer.repraid.fight

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalContext
import com.dhafer.repraid.R
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

/** What the player hears and feels in a fight. Tests pass their own. */
interface FightEffects {
    /** The punch arrives. */
    fun hit(strength: HitStrength)

    /** The boss is beaten. */
    fun victory()
}

/** Plays the [effects] together with what [strike] shows. */
@Composable
fun PlayEffects(strike: Strike, effects: FightEffects) {
    // A snapshotFlow turns Compose state into a flow, which sends a value each time the state changes.
    LaunchedEffect(strike, effects) {
        launch {
            // Between two hits there is always a moment without one, so two equal hits are both sent.
            snapshotFlow { strike.shownHit }.filterNotNull().collect { effects.hit(it.strength) }
        }
        launch {
            // The first value is how it already was. Turning the phone after winning doesn't celebrate again.
            snapshotFlow { strike.isVictory }.drop(1).filter { it }.collect { effects.victory() }
        }
    }
}

/** The real sounds and the real vibration, for as long as the screen is open. */
@Composable
fun rememberFightEffects(settings: EffectSettings): FightEffects {
    val context = LocalContext.current
    val effects = remember(settings) { PhoneFightEffects(context, settings, fightSoundPool()) }
    DisposableEffect(effects) {
        onDispose { effects.close() }
    }
    return effects
}

private val GameAudio = AudioAttributes.Builder()
    .setUsage(AudioAttributes.USAGE_GAME)
    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
    .build()

/** A SoundPool keeps short sounds ready in memory, so they start right away. */
fun fightSoundPool(): SoundPool = SoundPool.Builder()
    .setMaxStreams(3) // The end of the last hit and the victory can overlap.
    .setAudioAttributes(GameAudio)
    .build()

/**
 * Vibrates, and plays sounds as loud as the phone's media volume. It looks at the [settings] for every hit,
 * so a switch works right away.
 * It never asks other apps to be quiet, so the player's own music goes on.
 */
class PhoneFightEffects(
    context: Context,
    private val settings: EffectSettings,
    private val soundPool: SoundPool,
) : FightEffects, AutoCloseable {

    private val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    } else {
        context.getSystemService(Vibrator::class.java)
    }

    // Loads in the background. That is long done after the countdown.
    private val hitSounds = HitStrength.entries.associateWith { soundPool.load(context, it.sound, 1) }
    private val victorySound = soundPool.load(context, R.raw.sound_victory, 1)

    override fun hit(strength: HitStrength) {
        play(hitSounds.getValue(strength))
        vibrate(strength.vibration)
    }

    override fun victory() {
        play(victorySound)
        vibrate(victoryVibration)
    }

    override fun close() {
        soundPool.release()
    }

    private fun play(sound: Int) {
        if (settings.isSoundOn) soundPool.play(sound, 1f, 1f, 1, 0, 1f)
    }

    /** Follows the phone's own vibration settings, as other games do. */
    private fun vibrate(effect: VibrationEffect) {
        if (!settings.isVibrationOn) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_MEDIA))
        } else {
            @Suppress("DEPRECATION") // The new one needs Android 13.
            vibrator.vibrate(effect, GameAudio)
        }
    }
}

private val HitStrength.sound: Int
    get() = when (this) {
        HitStrength.Weak -> R.raw.sound_hit_weak
        HitStrength.Normal -> R.raw.sound_hit_normal
        HitStrength.Critical -> R.raw.sound_hit_critical
    }

/**
 * Better form vibrates longer, and a critical hit vibrates twice. Many phones know only on and off,
 * so the strength alone (from 1 to 255) wouldn't tell the hits apart.
 */
private val HitStrength.vibration: VibrationEffect
    get() = when (this) {
        HitStrength.Weak -> VibrationEffect.createOneShot(50, 130)
        HitStrength.Normal -> VibrationEffect.createOneShot(100, 200)
        HitStrength.Critical -> vibration(70 to 255, 50 to 0, 180 to 255)
    }

/** In time with the three short notes and the long one. */
private val victoryVibration
    get() = vibration(80 to 200, 50 to 0, 80 to 200, 50 to 0, 80 to 200, 50 to 0, 400 to 255)

/** Each part is how many milliseconds, and how strong. 0 is a break. */
private fun vibration(vararg parts: Pair<Int, Int>): VibrationEffect = VibrationEffect.createWaveform(
    LongArray(parts.size) { parts[it].first.toLong() },
    IntArray(parts.size) { parts[it].second },
    -1, // Doesn't repeat.
)
