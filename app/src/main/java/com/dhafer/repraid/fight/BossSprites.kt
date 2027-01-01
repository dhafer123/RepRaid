package com.dhafer.repraid.fight

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.dhafer.repraid.R
import com.dhafer.repraid.ui.SpriteAnimation

/** What a boss is called, and how it looks and sounds. Pictures that belong together have one size, with the feet in the same place. */
class BossSprites(
    @param:StringRes val name: Int,
    val idle: SpriteAnimation,
    /** Almost beaten. */
    val tired: SpriteAnimation,
    @param:DrawableRes val hit: Int,
    @param:DrawableRes val criticalHit: Int,
    /** Lying there, also on the victory card and in the past fights. */
    @param:DrawableRes val defeated: Int,
    /** The column of the feet in [hit] and [criticalHit], and in [defeated] when there is no [defeat]. */
    val hitFeet: Int = idle.feet,
    /** One for each move in [Boss.moves]. */
    val moves: Map<BossMove, MoveSprites> = emptyMap(),
    /** How it ends. Without one, the boss lies there right after the last punch. */
    val defeat: DefeatSprites? = null,
)

/** The two pictures of a move, and its sound. */
class MoveSprites(
    @param:DrawableRes val windUp: Int,
    @param:DrawableRes val blow: Int,
    val feet: Int,
    /** How far the boss jumps at the hero, in art pixels. */
    val lunge: Int,
    /** Plays when the blow lands. */
    val sound: BossSound,
    /** How high the boss jumps before that, in art pixels. */
    val leap: Int = 0,
    /** Only when the first picture has another size than the second one. */
    val windUpFeet: Int = feet,
)

/** The [animation] after the last punch. It plays once, and its last picture stays. */
class DefeatSprites(
    val animation: SpriteAnimation,
    /** The step at which the boss breaks, with its [sound]. */
    val crashStep: Int,
    val sound: BossSound,
) {
    val lengthMs: Int get() = animation.order.size * animation.stepMillis
    val crashMs: Int get() = crashStep * animation.stepMillis

    /** The picture to show [ms] after the start. */
    fun pictureAt(ms: Int): Int = animation.frameAt((ms / animation.stepMillis).coerceIn(animation.order.indices))
}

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

/** The pictures and the columns of the feet come from golem.py. */
val CouchGolemSprites = BossSprites(
    name = R.string.boss_couch_golem,
    idle = SpriteAnimation(
        frames = listOf(
            R.drawable.boss_couch_golem_idle_1,
            R.drawable.boss_couch_golem_idle_2,
            R.drawable.boss_couch_golem_idle_3,
            R.drawable.boss_couch_golem_taunt,
        ),
        // Heavy and slow, and then he shakes his fist.
        order = listOf(0, 1, 0, 2, 0, 1, 0, 2, 0, 1, 0, 2, 0, 3, 3, 3),
        stepMillis = 450,
        feet = 73,
    ),
    tired = SpriteAnimation(
        frames = listOf(R.drawable.boss_couch_golem_tired_1, R.drawable.boss_couch_golem_tired_2),
        order = listOf(0, 1),
        stepMillis = 800,
        feet = 76,
    ),
    hit = R.drawable.boss_couch_golem_hit_light,
    criticalHit = R.drawable.boss_couch_golem_hit_critical,
    defeated = R.drawable.boss_couch_golem_defeated,
    hitFeet = 91,
    moves = mapOf(
        // The Recliner Slam: both fists on the ground, right in front of the hero.
        BossMove.Punish to MoveSprites(
            windUp = R.drawable.boss_couch_golem_slam_1,
            blow = R.drawable.boss_couch_golem_slam_2,
            feet = 82,
            lunge = 34,
            sound = BossSound.Slam,
        ),
        // The Popcorn Cannon: most of the snack ends up in the hero's face.
        BossMove.Snack to MoveSprites(
            windUp = R.drawable.boss_couch_golem_popcorn_1,
            blow = R.drawable.boss_couch_golem_popcorn_2,
            feet = 80,
            lunge = 14,
            sound = BossSound.Popcorn,
        ),
    ),
    defeat = DefeatSprites(
        animation = SpriteAnimation(
            frames = listOf(
                R.drawable.boss_couch_golem_defeat_1,
                R.drawable.boss_couch_golem_defeat_2,
                R.drawable.boss_couch_golem_defeat_3,
                R.drawable.boss_couch_golem_defeat_4,
                R.drawable.boss_couch_golem_defeat_5,
                R.drawable.boss_couch_golem_defeat_6,
            ),
            // He freezes, bursts and folds up. Then only the spring with the remote still swings.
            order = listOf(0, 0, 0, 0, 1, 1, 1, 1, 2, 2, 2, 3, 5, 3, 4, 3, 5, 3, 4, 3),
            stepMillis = 100,
            feet = 93,
        ),
        crashStep = 4,
        sound = BossSound.ArmchairBursts,
    ),
)

/** The pictures and the columns of the feet come from king.py. */
val KettleKingSprites = BossSprites(
    name = R.string.boss_kettle_king,
    idle = SpriteAnimation(
        frames = listOf(
            R.drawable.boss_kettle_king_idle_1,
            R.drawable.boss_kettle_king_idle_2,
            R.drawable.boss_kettle_king_idle_3,
            R.drawable.boss_kettle_king_taunt,
        ),
        // The heaviest and slowest of all, and then he points at the hero and laughs.
        order = listOf(0, 1, 0, 2, 0, 1, 0, 2, 0, 1, 0, 2, 0, 3, 3, 3),
        stepMillis = 500,
        feet = 86,
    ),
    tired = SpriteAnimation(
        frames = listOf(R.drawable.boss_kettle_king_tired_1, R.drawable.boss_kettle_king_tired_2),
        order = listOf(0, 1),
        stepMillis = 800,
        feet = 82,
    ),
    hit = R.drawable.boss_kettle_king_hit_light,
    criticalHit = R.drawable.boss_kettle_king_hit_critical,
    defeated = R.drawable.boss_kettle_king_defeated,
    hitFeet = 93,
    moves = mapOf(
        // The Royal Swing: his chain cracks like a whip.
        BossMove.Punish to MoveSprites(
            windUp = R.drawable.boss_kettle_king_swing_1,
            blow = R.drawable.boss_kettle_king_swing_2,
            feet = 101,
            lunge = 30,
            sound = BossSound.ChainCracks,
        ),
        // The Crown Quake: he holds on to his crown and jumps.
        BossMove.Quake to MoveSprites(
            windUp = R.drawable.boss_kettle_king_quake_1,
            blow = R.drawable.boss_kettle_king_quake_2,
            windUpFeet = 77,
            feet = 104,
            lunge = 12,
            sound = BossSound.Quake,
            leap = 30,
        ),
    ),
    defeat = DefeatSprites(
        animation = SpriteAnimation(
            frames = listOf(
                R.drawable.boss_kettle_king_defeat_1,
                R.drawable.boss_kettle_king_defeat_2,
                R.drawable.boss_kettle_king_defeat_3,
                R.drawable.boss_kettle_king_defeat_4,
                R.drawable.boss_kettle_king_defeat_5,
                R.drawable.boss_kettle_king_defeat_6,
            ),
            // He cracks and splits in two, and his crown falls down last. It lands with a ring, and sparkles.
            order = listOf(0, 0, 0, 0, 0, 1, 1, 1, 1, 2, 2, 3, 3, 3, 4, 4, 5, 5, 4, 4, 5, 4, 4),
            stepMillis = 100,
            feet = 93,
        ),
        crashStep = 5,
        sound = BossSound.IronSplits,
    ),
)
