package com.dhafer.repraid.fight

import android.content.Context
import androidx.core.content.edit

/** Remembers on this phone whether the player wants to hear the fight. */
class SoundStore(context: Context) {
    private val preferences = context.getSharedPreferences("sound", Context.MODE_PRIVATE)

    /** On until the player turns it off. */
    var isOn: Boolean
        get() = preferences.getBoolean(KEY, true)
        set(value) = preferences.edit { putBoolean(KEY, value) }

    private companion object {
        const val KEY = "on"
    }
}
