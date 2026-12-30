package com.dhafer.repraid.fight

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.dhafer.repraid.R
import com.dhafer.repraid.ui.SpriteAnimation

/** What a boss is called and looks like. All its pictures have one size, with the feet in the same place. */
class BossSprites(
    @param:StringRes val name: Int,
    val idle: SpriteAnimation,
    /** Almost beaten. */
    val tired: SpriteAnimation,
    @param:DrawableRes val hit: Int,
    @param:DrawableRes val criticalHit: Int,
    @param:DrawableRes val defeated: Int,
)

private const val SLIME_FEET = 77

val SnoozeSlimeSprites = BossSprites(
    name = R.string.boss_snooze_slime,
    idle = SpriteAnimation(
        frames = listOf(
            R.drawable.boss_snooze_slime_idle_1,
            R.drawable.boss_snooze_slime_idle_2,
            R.drawable.boss_snooze_slime_idle_3,
            R.drawable.boss_snooze_slime_taunt,
        ),
        // Up and down three times, and then it shouts at the hero.
        order = listOf(0, 1, 0, 2, 0, 1, 0, 2, 0, 1, 0, 2, 0, 3, 3, 3),
        stepMillis = 400,
        feet = SLIME_FEET,
    ),
    tired = SpriteAnimation(
        frames = listOf(R.drawable.boss_snooze_slime_tired_1, R.drawable.boss_snooze_slime_tired_2),
        order = listOf(0, 1),
        stepMillis = 700,
        feet = SLIME_FEET,
    ),
    hit = R.drawable.boss_snooze_slime_hit_light,
    criticalHit = R.drawable.boss_snooze_slime_hit_critical,
    defeated = R.drawable.boss_snooze_slime_defeated,
)
