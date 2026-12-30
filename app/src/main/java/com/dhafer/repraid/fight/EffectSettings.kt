package com.dhafer.repraid.fight

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit

/** What the player wants to hear and feel in a fight. Both are on until turned off, and this phone remembers it. */
@Stable
class EffectSettings(context: Context) {
    private val preferences = context.getSharedPreferences("sound", Context.MODE_PRIVATE)

    // Compose state, so the switches change right away. The setters below also save it.
    private var sound by mutableStateOf(preferences.getBoolean(SOUND, true))
    private var vibration by mutableStateOf(preferences.getBoolean(VIBRATION, true))

    var isSoundOn: Boolean
        get() = sound
        set(value) {
            sound = value
            preferences.edit { putBoolean(SOUND, value) }
        }

    var isVibrationOn: Boolean
        get() = vibration
        set(value) {
            vibration = value
            preferences.edit { putBoolean(VIBRATION, value) }
        }

    private companion object {
        const val SOUND = "on"
        const val VIBRATION = "vibration"
    }
}

@Composable
fun rememberEffectSettings(): EffectSettings {
    val context = LocalContext.current
    return remember { EffectSettings(context) }
}
