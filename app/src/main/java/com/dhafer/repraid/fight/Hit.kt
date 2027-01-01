package com.dhafer.repraid.fight

import com.dhafer.repraid.reps.FormScore

/** How hard a rep hits. Better form hits harder. */
enum class HitStrength(
    /** The damage without a combo. */
    val baseDamage: Int,
) {
    Weak(baseDamage = 5),
    Normal(baseDamage = 10),
    Critical(baseDamage = 20),
}

/** What one rep did to the boss. */
data class Hit(
    val damage: Int,
    val strength: HitStrength,
    /** The boss's hard skin took half of it. */
    val isBlocked: Boolean = false,
)

/** A clean rep is a critical hit, and a weak rep is a weak one. */
val FormScore.hitStrength: HitStrength
    get() = when {
        points >= FormScore.CLEAN -> HitStrength.Critical
        points >= FormScore.WEAK -> HitStrength.Normal
        else -> HitStrength.Weak
    }
