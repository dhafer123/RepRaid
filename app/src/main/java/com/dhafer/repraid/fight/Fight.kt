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
    /** What the boss does right now: its answer to the newest rep, or to a break. Null when it does nothing. */
    val bossMove: BossMove? = null,
    /** For so many more reps the boss has the hard skin of its [BossMove.Quake]. */
    val hardReps: Int = 0,
    /** How much health the newest [BossMove.Snack] gave back. */
    val healed: Int = 0,
    /** What the reps since the last snack took from the boss. */
    private val damageSinceSnack: Int = 0,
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
        val fullDamage = strength.baseDamage * (100 + next.comboBonus) / 100
        // Critical hits go through the hard skin, so there is always a way to win as fast as before.
        val isBlocked = hardReps > 0 && strength != HitStrength.Critical
        val damage = if (isBlocked) fullDamage / 2 else fullDamage
        val healthLeft = (bossHealth - damage).coerceAtLeast(0)
        val move = when {
            healthLeft == 0 -> null
            bossHealth * 2 > boss.health && healthLeft * 2 <= boss.health && BossMove.Quake in boss.moves -> BossMove.Quake
            strength == HitStrength.Weak && BossMove.Punish in boss.moves -> BossMove.Punish
            else -> null
        }
        return next.copy(
            bossHealth = healthLeft,
            bestCombo = maxOf(bestCombo, next.combo),
            lastHit = Hit(damage, strength, isBlocked),
            bossMove = move,
            hardReps = if (move == BossMove.Quake) HARD_REPS else (hardReps - 1).coerceAtLeast(0),
            damageSinceSnack = damageSinceSnack + damage,
            hits = hits + 1,
            points = points + score.points,
        )
    }

    /**
     * The player takes a break. A boss with [BossMove.Snack] uses it to get health back, but never more than half of
     * what the reps since its last snack took. So everybody wins in the end, also with a break after every rep.
     */
    fun rest(): Fight {
        val snack = (damageSinceSnack / 2).coerceAtMost(BIGGEST_SNACK)
        if (isWon || snack == 0 || BossMove.Snack !in boss.moves) return this
        return copy(bossHealth = bossHealth + snack, bossMove = BossMove.Snack, healed = snack, damageSinceSnack = 0)
    }

    private companion object {
        /** Both in percent. */
        const val BONUS_PER_CRITICAL = 10
        const val HIGHEST_BONUS = 50

        const val BIGGEST_SNACK = 20

        const val HARD_REPS = 5
    }
}
