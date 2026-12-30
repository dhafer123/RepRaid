package com.dhafer.repraid.fight

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/**
 * The newest hit while it is played. The stage, the health bar and the damage all look at this one,
 * so they change together when the punch arrives, and not already when the rep counts.
 */
@Stable
class Strike(fight: Fight) {

    private var before by mutableStateOf(fight)
    private var after by mutableStateOf(fight)

    /** How long ago the rep was, in milliseconds. It changes with every frame, so read it only while drawing. */
    var ms by mutableIntStateOf(DAMAGE_END_MS)
        private set

    val strength: HitStrength get() = after.lastHit?.strength ?: HitStrength.Normal

    val moment: HitMoment get() = hitMoment(ms, strength)

    // Whoever reads a derived state recomposes only when the result changes, not with every new time.

    /** The fight as the player sees it: the punch counts when it arrives. */
    val shownFight: Fight by derivedStateOf { if (ms < PUNCH_MS) before else after }

    /** The hit whose damage shows right now, null when there is none. */
    val shownHit: Hit? by derivedStateOf { if (ms in PUNCH_MS until DAMAGE_END_MS) after.lastHit else null }

    /** The boss is beaten, and the last punch has been played. */
    val isVictory: Boolean by derivedStateOf { after.isWon && ms >= HIT_END_MS }

    /** Plays the way to this [fight]. A hit that comes while the last one is still playing starts right away. */
    suspend fun play(fight: Fight) {
        if (fight == after) return // Already there when the screen opened.
        before = after
        after = fight
        if (fight.lastHit == null) { // A new fight.
            ms = DAMAGE_END_MS
        } else {
            ms = 0
            animate(
                initialValue = 0f,
                targetValue = DAMAGE_END_MS.toFloat(),
                animationSpec = tween(DAMAGE_END_MS, easing = LinearEasing),
            ) { value, _ -> ms = value.toInt() }
        }
    }
}

/** Plays each new hit in [fight] once. */
@Composable
fun rememberStrike(fight: Fight): Strike {
    val strike = remember { Strike(fight) }
    LaunchedEffect(fight) { strike.play(fight) }
    return strike
}
