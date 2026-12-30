package com.dhafer.repraid.hero

import android.content.Context
import androidx.core.content.edit

/** Remembers the player's hero on this phone. */
class HeroStore(context: Context) {
    private val preferences = context.getSharedPreferences("hero", Context.MODE_PRIVATE)

    /** Null until the player has chosen. */
    var hero: Hero?
        get() = preferences.getString(KEY, null)?.let { name -> Hero.entries.find { it.name == name } }
        set(value) = preferences.edit { putString(KEY, value?.name) }

    private companion object {
        const val KEY = "chosen"
    }
}
