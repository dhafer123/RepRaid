package com.dhafer.repraid.sound

import android.content.Context
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * What the player wants to hear and feel. The sound switch is for all sounds of the app but the music, which has its own.
 * All are on until turned off, and this phone remembers it.
 */
@Stable
@Singleton
class EffectSettings @Inject constructor(@ApplicationContext context: Context) {
    private val preferences = context.getSharedPreferences("sound", Context.MODE_PRIVATE)

    // Compose state, so the switches change right away. The setters below also save it.
    private var sound by mutableStateOf(preferences.getBoolean(SOUND, true))
    private var music by mutableStateOf(preferences.getBoolean(MUSIC, true))
    private var vibration by mutableStateOf(preferences.getBoolean(VIBRATION, true))

    var isSoundOn: Boolean
        get() = sound
        set(value) {
            sound = value
            preferences.edit { putBoolean(SOUND, value) }
        }

    var isMusicOn: Boolean
        get() = music
        set(value) {
            music = value
            preferences.edit { putBoolean(MUSIC, value) }
        }

    var isVibrationOn: Boolean
        get() = vibration
        set(value) {
            vibration = value
            preferences.edit { putBoolean(VIBRATION, value) }
        }

    private companion object {
        const val SOUND = "on"
        const val MUSIC = "music"
        const val VIBRATION = "vibration"
    }
}

/** The settings of the whole app, so a switch on one screen also changes the others. [WithGameSounds] sets them. */
val LocalEffectSettings = staticCompositionLocalOf<EffectSettings> { error("Not inside of WithGameSounds") }
