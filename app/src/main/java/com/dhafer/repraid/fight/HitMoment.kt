package com.dhafer.repraid.fight

/** How long each frame of an attack shows. */
const val ATTACK_STEP_MS = 100

/** What the stage shows at one moment after a rep. */
data class HitMoment(
    /** The frame of the hero's attack, or null when the hero is resting. */
    val attackFrame: Int?,
    /** Where the hero is: 0 at home, 1 in front of the boss. */
    val dash: Float,
    /** The punch arrived. From here on, the boss is as strong as after the hit. */
    val hasLanded: Boolean,
    val isBossHurt: Boolean = false,
    /** The boss lights up white. */
    val isFlashing: Boolean = false,
    /** How far the boss is thrown back, in art pixels. */
    val push: Int = 0,
)

/** When things happen after a rep, in milliseconds. The hero runs there with the first 3 frames of the attack. */
const val PUNCH_MS = 3 * ATTACK_STEP_MS
private const val FLASH_END_MS = PUNCH_MS + 110
private const val PUNCH_END_MS = FLASH_END_MS + 360
private const val HOME_MS = PUNCH_END_MS + 100

/** From here on, both fighters rest again. */
const val HIT_END_MS = 1_030

/** The damage stays a bit longer, so it can be read from 2 meters away. Then everything is over. */
const val DAMAGE_END_MS = 1_800

/** Where the boss is thrown in a critical hit: back during the flash, then shaking. */
private val CriticalPushes = listOf(13, 4, 9, 0)
private const val PUSH_MS = (PUNCH_END_MS - FLASH_END_MS) / 4

/** What happens [ms] after a rep that hits with this [strength]. */
fun hitMoment(ms: Int, strength: HitStrength): HitMoment = when {
    ms < PUNCH_MS -> HitMoment(
        attackFrame = ms / ATTACK_STEP_MS,
        dash = ms / PUNCH_MS.toFloat(),
        hasLanded = false,
    )
    ms < PUNCH_END_MS -> HitMoment(
        attackFrame = 3,
        dash = 1f,
        hasLanded = true,
        isBossHurt = true,
        isFlashing = ms < FLASH_END_MS && strength != HitStrength.Weak,
        push = push(ms) / when (strength) {
            HitStrength.Critical -> 1
            HitStrength.Normal -> 2
            HitStrength.Weak -> 4
        },
    )
    else -> HitMoment(
        attackFrame = null,
        dash = ((HOME_MS - ms) / (HOME_MS - PUNCH_END_MS).toFloat()).coerceAtLeast(0f),
        hasLanded = true,
        isBossHurt = ms < HIT_END_MS,
    )
}

private fun push(ms: Int): Int =
    if (ms < FLASH_END_MS) 9 else CriticalPushes[(ms - FLASH_END_MS) / PUSH_MS]
