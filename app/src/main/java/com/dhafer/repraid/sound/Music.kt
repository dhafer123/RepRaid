package com.dhafer.repraid.sound

import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import androidx.annotation.RawRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dhafer.repraid.R
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

/** The music of the app. Each one is a loop of exactly [frames] sound values per side, made by design/source/music.py. */
enum class Track(@param:RawRes val file: Int, val frames: Int) {
    /** Home and all other screens outside of the fight. */
    Menu(R.raw.music_menu, 1_924_364),

    /** From the clash of the versus intro until the boss is beaten. */
    Fight(R.raw.music_fight, 2_228_211),
}

/** Plays the music. Tests pass their own. */
interface MusicPlayer : AutoCloseable {
    /** Plays the [track] over and over until it is cancelled. Then the music fades away. */
    suspend fun loop(track: Track)
}

/** Which music belongs to what is on the screen. A view model, so that turning the phone doesn't start it over. */
class Music(val player: MusicPlayer) : ViewModel(player) { // The view model closes the player at the end.
    /** The screens set it. Null is silence. Whether it can be heard is up to [WithMusic]. */
    var track by mutableStateOf<Track?>(Track.Menu)
}

/** Null without [WithMusic], as in previews. */
val LocalMusic = staticCompositionLocalOf<Music?> { null }

/** Plays the music of the app while it is on the screen, the switch is on, and nobody else plays music. */
@Composable
fun WithMusic(music: Music = phoneMusic(), content: @Composable () -> Unit) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val audioManager = LocalContext.current.getSystemService(AudioManager::class.java)
    val settings = rememberEffectSettings()
    LaunchedEffect(lifecycle, music, settings) {
        // Leaving the app cancels everything in here, and coming back starts it again.
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            val isAllowed = snapshotFlow { settings.isMusicOn }.whileOn { audioManager.musicTurn() }
            combine(isAllowed, snapshotFlow { music.track }) { allowed, track -> track.takeIf { allowed } }
                .distinctUntilChanged()
                // Cancels the music before, and waits until it has faded away.
                .collectLatest { if (it != null) music.player.loop(it) }
        }
    }
    CompositionLocalProvider(LocalMusic provides music, content = content)
}

/** False while this flow is false, and what [other] says while it is true. */
@OptIn(ExperimentalCoroutinesApi::class) // For flatMapLatest, which stops the old flow before it starts the new one.
private fun Flow<Boolean>.whileOn(other: () -> Flow<Boolean>): Flow<Boolean> =
    flatMapLatest { if (it) other() else flowOf(false) }

/**
 * Whether it is this app's turn to play music. Never while the player's own music is playing. If it starts later,
 * or somebody calls, Android tells us to stop. After a call the music goes on, but the player's music keeps the turn
 * until they come back to the app or use the switch.
 */
fun AudioManager.musicTurn(): Flow<Boolean> = callbackFlow {
    if (isOtherMusicPlaying) {
        trySend(false)
        awaitClose { }
        return@callbackFlow
    }
    val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(MusicAudio)
        .setOnAudioFocusChangeListener { change ->
            when (change) {
                AudioManager.AUDIOFOCUS_GAIN -> trySend(true)
                AudioManager.AUDIOFOCUS_LOSS, AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> trySend(false)
                // For a short beep, Android itself makes the music quieter.
            }
        }
        .build()
    trySend(requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
    awaitClose { abandonAudioFocusRequest(request) }
}

/** Not [AudioManager.isMusicActive], because that one is also true for this app's own beeps. */
private val AudioManager.isOtherMusicPlaying: Boolean
    get() = activePlaybackConfigurations.any {
        it.audioAttributes.usage == AudioAttributes.USAGE_MEDIA || it.audioAttributes.usage == AudioAttributes.USAGE_UNKNOWN
    }

/** The media volume, like [GameAudio]. */
val MusicAudio: AudioAttributes = AudioAttributes.Builder()
    .setUsage(AudioAttributes.USAGE_GAME)
    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
    .build()

@Composable
private fun phoneMusic(): Music {
    val appContext = LocalContext.current.applicationContext
    return viewModel { Music(PhoneMusicPlayer { appContext.decode(it) }) }
}
