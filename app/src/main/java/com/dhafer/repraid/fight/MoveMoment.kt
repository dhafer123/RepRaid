package com.dhafer.repraid.fight

import kotlin.math.PI
import kotlin.math.sin

/** What the stage shows at one moment of a boss's move. */
data class MoveMoment(
    /** The blow is there. Before that, the boss winds up. */
    val hasLanded: Boolean,
    /** How far the boss jumps at the hero: 0 at home, 1 all the way. */
    val lunge: Float,
    /** How far the ground throws the hero up, in art pixels. */
    val hop: Int = 0,
    /** How far the hero is thrown back, in art pixels. */
    val push: Int = 0,
    /** How high a boss that jumps is: 0 on the floor, 1 all the way up. */
    val rise: Float = 0f,
    /** How far the blow shakes everything down, or up when it is negative, in dp. Only a [BossMove.Quake] is that strong. */
    val shake: Int = 0,
)

/** When things happen in a move, in milliseconds. It is over before the next clean rep can be. */
const val MOVE_LANDS_MS = 420
private const val LEAP_MS = 80

/** Winding up, the boss already comes a bit closer. */
private const val WIND_UP_LUNGE = 0.2f
private const val MOVE_BACK_MS = 820
const val MOVE_END_MS = 940

/** What the move did stays a bit longer, like the damage. */
const val MOVE_WORDS_END_MS = 1_700

/** The hero in the air, and how far away from the boss. */
private val Hops = listOf(3, 6, 7, 5, 2)
private val Pushes = listOf(3, 6, 8, 8, 7, 5, 3, 1)
private const val HERO_STEP_MS = 45

private val Shakes = listOf(9, -7, 7, -5, 5, -3, 3, -2, 1)
private const val SHAKE_STEP_MS = 40

/** What happens [ms] after the boss starts a move, or null when it is over. */
fun moveMoment(ms: Int): MoveMoment? = when {
    ms < 0 || ms >= MOVE_END_MS -> null
    ms < MOVE_LANDS_MS - LEAP_MS -> MoveMoment(
        hasLanded = false,
        lunge = WIND_UP_LUNGE * ms / (MOVE_LANDS_MS - LEAP_MS),
        rise = rise(ms),
    )
    ms < MOVE_LANDS_MS -> MoveMoment(
        hasLanded = false,
        lunge = WIND_UP_LUNGE + (1 - WIND_UP_LUNGE) * (ms - MOVE_LANDS_MS + LEAP_MS) / LEAP_MS,
        rise = rise(ms),
    )
    else -> {
        val step = (ms - MOVE_LANDS_MS) / HERO_STEP_MS
        MoveMoment(
            hasLanded = true,
            lunge = ((MOVE_END_MS - ms) / (MOVE_END_MS - MOVE_BACK_MS).toFloat()).coerceAtMost(1f),
            hop = Hops.getOrElse(step) { 0 },
            push = Pushes.getOrElse(step) { 0 },
            shake = Shakes.getOrElse((ms - MOVE_LANDS_MS) / SHAKE_STEP_MS) { 0 },
        )
    }
}

/** Up fast, and back on the floor exactly when the blow lands. */
private fun rise(ms: Int): Float = sin(PI * ms / MOVE_LANDS_MS).toFloat()
