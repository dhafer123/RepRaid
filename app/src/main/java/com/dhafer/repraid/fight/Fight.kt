package com.dhafer.repraid.fight

import com.dhafer.repraid.reps.FormScore
import kotlin.math.roundToInt

/**
 * A fight at one moment. It never changes: [hit] returns the fight after the next rep.
 * Start one with `Fight(boss)`.
 */
data class Fight(
    val boss: Boss,
    /** What the boss has left. */
    val bossHealth: Int = boss.health,
    /** The critical hits in a row, up to now. */
    val combo: Int = 0,
    val bestCombo: Int = 0,
    /** What the newest rep did, null before the first one. */
    val lastHit: Hit? = null,
    /** The reps that hit the boss, and their form scores added up. */
    private val hits: Int = 0,
    private val points: Int = 0,
) {
    /** The boss is beaten. */
    val isWon: Boolean get() = bossHealth == 0

    /** The boss has a quarter of its health left, or less. */
    val isBossTired: Boolean get() = bossHealth * 4 <= boss.health

    /** How much harder the combo makes the critical hits, in percent. */
    val comboBonus: Int get() = (combo * BONUS_PER_CRITICAL).coerceAtMost(HIGHEST_BONUS)

    /** The average form score of all reps in this fight, from 0 to 100. Null before the first one. */
    val formScore: Int? get() = if (hits == 0) null else (points / hits.toFloat()).roundToInt()

    /** Hits the boss with a rep that got this [score]. Once the fight is won, nothing changes anymore. */
    fun hit(score: FormScore): Fight {
        if (isWon) return this

        val strength = score.hitStrength
        // Counts this hit too, so the first critical already gets a bonus. Any other hit ends the combo.
        val next = copy(combo = if (strength == HitStrength.Critical) combo + 1 else 0)
        val damage = strength.baseDamage * (100 + next.comboBonus) / 100
        return next.copy(
            bossHealth = (bossHealth - damage).coerceAtLeast(0),
            bestCombo = maxOf(bestCombo, next.combo),
            lastHit = Hit(damage, strength),
            hits = hits + 1,
            points = points + score.points,
        )
    }

    private companion object {
        /** Both in percent. */
        const val BONUS_PER_CRITICAL = 10
        const val HIGHEST_BONUS = 50
    }
}
