package com.dhafer.repraid.fight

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

/** What happens [ms] after the boss starts a move, or null when it is over. */
fun moveMoment(ms: Int): MoveMoment? = when {
    ms < 0 || ms >= MOVE_END_MS -> null
    ms < MOVE_LANDS_MS - LEAP_MS -> MoveMoment(hasLanded = false, lunge = WIND_UP_LUNGE * ms / (MOVE_LANDS_MS - LEAP_MS))
    ms < MOVE_LANDS_MS -> MoveMoment(
        hasLanded = false,
        lunge = WIND_UP_LUNGE + (1 - WIND_UP_LUNGE) * (ms - MOVE_LANDS_MS + LEAP_MS) / LEAP_MS,
    )
    else -> {
        val step = (ms - MOVE_LANDS_MS) / HERO_STEP_MS
        MoveMoment(
            hasLanded = true,
            lunge = ((MOVE_END_MS - ms) / (MOVE_END_MS - MOVE_BACK_MS).toFloat()).coerceAtMost(1f),
            hop = Hops.getOrElse(step) { 0 },
            push = Pushes.getOrElse(step) { 0 },
        )
    }
}
