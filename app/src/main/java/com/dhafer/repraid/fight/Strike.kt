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
 * The newest hit while it is played, and what the boss does after it or during a break. The stage, the health bar and
 * the damage all look at this one, so they change together when the punch arrives, and not already when the rep counts.
 */
@Stable
class Strike(fight: Fight, private val defeat: DefeatSprites? = null) {

    private var before by mutableStateOf(fight)
    private var after by mutableStateOf(fight)

    /** How long ago the rep or the break was, in milliseconds. It changes with every frame, so read it only while drawing. */
    var ms by mutableIntStateOf(fight.endMs)
        private set

    /** The boss eats while the player rests, so nobody punches. */
    private val isSnack: Boolean get() = after.bossMove == BossMove.Snack

    /** A move after a punch waits until that one is over. */
    private val moveStartMs: Int get() = if (isSnack) 0 else HIT_END_MS

    val strength: HitStrength get() = after.lastHit?.strength ?: HitStrength.Normal

    val moment: HitMoment get() = if (isSnack) Resting else hitMoment(ms, strength)

    /** What the boss does by itself, null when it does nothing. */
    val move: BossMove? get() = after.bossMove
    val moveMoment: MoveMoment? get() = if (move == null) null else moveMoment(ms - moveStartMs)

    /** How long the boss has been falling apart, null when it isn't. */
    val defeatMs: Int? get() = if (after.isWon && ms >= HIT_END_MS) ms - HIT_END_MS else null

    // Whoever reads a derived state recomposes only when the result changes, not with every new time.

    /** The fight as the player sees it: the punch counts when it arrives, and so does the snack. */
    val shownFight: Fight by derivedStateOf {
        if (ms < (if (isSnack) MOVE_LANDS_MS else PUNCH_MS)) before else after
    }

    /** The hit whose damage shows right now, null when there is none. */
    val shownHit: Hit? by derivedStateOf {
        if (!isSnack && ms in PUNCH_MS until damageEndMs) after.lastHit else null
    }

    /** What the end of a combo has to say needs the place of the damage. */
    val damageEndMs: Int get() = if (isComboBroken) moveStartMs + MOVE_LANDS_MS else DAMAGE_END_MS

    /** The move whose words show right now, from the moment it lands. Null when there is none. */
    val shownMove: BossMove? by derivedStateOf {
        if (moveWordsMs in 0 until MOVE_WORDS_END_MS - MOVE_LANDS_MS) after.bossMove else null
    }

    /** The boss's skin is hard. It gets hard when the quake lands, not already with the punch before that. */
    val isBossHard: Boolean by derivedStateOf {
        if (after.bossMove == BossMove.Quake) moveWordsMs >= 0 else shownFight.hardReps > 0
    }

    /** How far the quake shakes everything, in dp. */
    val shake: Int get() = if (move == BossMove.Quake) moveMoment?.shake ?: 0 else 0

    /** How long ago the move landed. Negative before that. */
    val moveWordsMs: Int get() = ms - moveStartMs - MOVE_LANDS_MS

    /** The boss's answer ended a combo that the player could see. */
    val isComboBroken: Boolean get() = after.bossMove == BossMove.Punish && before.combo >= 2

    /** The boss breaks, in the middle of its defeat. */
    val isCrashing: Boolean by derivedStateOf {
        val sinceMs = defeatMs
        defeat != null && sinceMs != null && sinceMs in defeat.crashMs until defeat.lengthMs
    }

    /** The boss is beaten, and everything has been played. */
    val isVictory: Boolean by derivedStateOf { after.isWon && ms >= HIT_END_MS + (defeat?.lengthMs ?: 0) }

    /** When everything is over that the newest rep or break of this fight started. */
    private val Fight.endMs: Int
        get() = when {
            isWon && defeat != null -> maxOf(DAMAGE_END_MS, HIT_END_MS + defeat.lengthMs)
            bossMove == BossMove.Punish || bossMove == BossMove.Quake -> HIT_END_MS + MOVE_WORDS_END_MS
            else -> DAMAGE_END_MS // Also long enough for a snack.
        }

    /** Plays the way to this [fight]. A hit that comes while the last one is still playing starts right away. */
    suspend fun play(fight: Fight) {
        if (fight == after) return // Already there when the screen opened.
        before = after
        after = fight
        if (fight.lastHit == null) { // A new fight.
            ms = fight.endMs
        } else {
            ms = 0
            animate(
                initialValue = 0f,
                targetValue = fight.endMs.toFloat(),
                animationSpec = tween(fight.endMs, easing = LinearEasing),
            ) { value, _ -> ms = value.toInt() }
        }
    }
}

private val Resting = HitMoment(attackFrame = null, dash = 0f, hasLanded = true)

/** Plays each new hit in [fight] once. The boss falls apart as in its [defeat]. */
@Composable
fun rememberStrike(fight: Fight, defeat: DefeatSprites? = null): Strike {
    val strike = remember { Strike(fight, defeat) }
    LaunchedEffect(fight) { strike.play(fight) }
    return strike
}
