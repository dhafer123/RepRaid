package com.dhafer.repraid.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.annotation.RawRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.dhafer.repraid.R

/** The sounds outside of the fight. */
enum class GameSound(@param:RawRes val file: Int) {
    /** Every button. */
    Tap(R.raw.sound_tap),

    /** The next screen glides in. It starts a moment late, so the button before it can be heard. */
    Forward(R.raw.sound_forward),

    /** Back to the screen before. */
    Back(R.raw.sound_back),

    /** The "VS" lands between the hero and the boss. */
    Clash(R.raw.sound_clash),
}

/** Plays a [GameSound]. Tests pass their own. */
fun interface GameSounds {
    fun play(sound: GameSound)
}

/** Silent without [WithGameSounds], as in previews. */
val LocalGameSounds = staticCompositionLocalOf { GameSounds { } }

/** Gives the whole app its sounds, and one place for the switches. */
@Composable
fun WithGameSounds(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val settings = rememberEffectSettings()
    val sounds = remember(settings) { PhoneGameSounds(context, settings, gameSoundPool()) }
    DisposableEffect(sounds) {
        onDispose { sounds.close() }
    }
    CompositionLocalProvider(LocalEffectSettings provides settings, LocalGameSounds provides sounds, content = content)
}

/** Lets a button beep before it does its work. */
@Composable
fun withTapSound(onClick: () -> Unit): () -> Unit {
    val sounds = LocalGameSounds.current
    return {
        sounds.play(GameSound.Tap)
        onClick()
    }
}

/** The media volume, like all games. */
val GameAudio: AudioAttributes = AudioAttributes.Builder()
    .setUsage(AudioAttributes.USAGE_GAME)
    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
    .build()

/** A SoundPool keeps short sounds ready in memory, so they start right away. A few of them can overlap. */
fun gameSoundPool(): SoundPool = SoundPool.Builder()
    .setMaxStreams(4)
    .setAudioAttributes(GameAudio)
    .build()

/** Like the sounds of the fight, these never ask other apps to be quiet, so the player's own music goes on. */
class PhoneGameSounds(
    context: Context,
    private val settings: EffectSettings,
    private val soundPool: SoundPool,
) : GameSounds, AutoCloseable {

    private val sounds = GameSound.entries.associateWith { soundPool.load(context, it.file, 1) }

    override fun play(sound: GameSound) {
        if (settings.isSoundOn) soundPool.play(sounds.getValue(sound), 1f, 1f, 1, 0, 1f)
    }

    override fun close() {
        soundPool.release()
    }
}
