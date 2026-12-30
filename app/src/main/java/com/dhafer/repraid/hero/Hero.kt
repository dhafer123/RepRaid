package com.dhafer.repraid.hero

import androidx.annotation.StringRes
import com.dhafer.repraid.R
import com.dhafer.repraid.fight.ATTACK_STEP_MS
import com.dhafer.repraid.reps.Exercise
import com.dhafer.repraid.ui.SpriteAnimation
import com.dhafer.repraid.ui.theme.FemaleHeroColors
import com.dhafer.repraid.ui.theme.HeroColors
import com.dhafer.repraid.ui.theme.MaleHeroColors

/** The two heroes. They are equally strong, and only look different. */
enum class Hero(
    @param:StringRes val label: Int,
    val colors: HeroColors,
    /** Standing and breathing. */
    val idle: SpriteAnimation,
    private val squat: SpriteAnimation,
    private val pushUp: SpriteAnimation,
    private val squatAttack: SpriteAnimation,
    private val pushUpAttack: SpriteAnimation,
    /** Proud and happy after a won fight, in the middle of flames. */
    val victory: SpriteAnimation,
) {
    Male(
        label = R.string.hero_male,
        colors = MaleHeroColors,
        idle = idle(
            R.drawable.hero_male_idle_1,
            R.drawable.hero_male_idle_2,
            R.drawable.hero_male_idle_3,
            feet = 27,
        ),
        squat = rep(
            R.drawable.hero_male_squat_1,
            R.drawable.hero_male_squat_2,
            R.drawable.hero_male_squat_3,
            feet = 49,
        ),
        pushUp = rep(
            R.drawable.hero_male_push_up_1,
            R.drawable.hero_male_push_up_2,
            R.drawable.hero_male_push_up_3,
            feet = 47,
        ),
        squatAttack = attack(
            R.drawable.hero_male_attack_squat_1,
            R.drawable.hero_male_attack_squat_2,
            R.drawable.hero_male_attack_squat_3,
            R.drawable.hero_male_attack_squat_4,
            feet = 43,
        ),
        pushUpAttack = attack(
            R.drawable.hero_male_attack_push_up_1,
            R.drawable.hero_male_attack_push_up_2,
            R.drawable.hero_male_attack_push_up_3,
            R.drawable.hero_male_attack_push_up_4,
            feet = 63,
        ),
        victory = victory(
            R.drawable.hero_male_victory_1,
            R.drawable.hero_male_victory_2,
            R.drawable.hero_male_victory_3,
            R.drawable.hero_male_victory_4,
            feet = 75,
        ),
    ),
    Female(
        label = R.string.hero_female,
        colors = FemaleHeroColors,
        idle = idle(
            R.drawable.hero_female_idle_1,
            R.drawable.hero_female_idle_2,
            R.drawable.hero_female_idle_3,
            feet = 41,
        ),
        squat = rep(
            R.drawable.hero_female_squat_1,
            R.drawable.hero_female_squat_2,
            R.drawable.hero_female_squat_3,
            feet = 53,
        ),
        pushUp = rep(
            R.drawable.hero_female_push_up_1,
            R.drawable.hero_female_push_up_2,
            R.drawable.hero_female_push_up_3,
            feet = 45,
        ),
        squatAttack = attack(
            R.drawable.hero_female_attack_squat_1,
            R.drawable.hero_female_attack_squat_2,
            R.drawable.hero_female_attack_squat_3,
            R.drawable.hero_female_attack_squat_4,
            feet = 57,
        ),
        pushUpAttack = attack(
            R.drawable.hero_female_attack_push_up_1,
            R.drawable.hero_female_attack_push_up_2,
            R.drawable.hero_female_attack_push_up_3,
            R.drawable.hero_female_attack_push_up_4,
            feet = 61,
        ),
        victory = victory(
            R.drawable.hero_female_victory_1,
            R.drawable.hero_female_victory_2,
            R.drawable.hero_female_victory_3,
            R.drawable.hero_female_victory_4,
            feet = 89,
        ),
    );

    /** This hero doing the [exercise], one rep after the other. */
    fun doing(exercise: Exercise): SpriteAnimation = when (exercise) {
        Exercise.Squats -> squat
        Exercise.PushUps -> pushUp
    }

    /** The hit after a rep of the [exercise]. The last frame is the punch, and it ends at the right edge. */
    fun attacking(exercise: Exercise): SpriteAnimation = when (exercise) {
        Exercise.Squats -> squatAttack
        Exercise.PushUps -> pushUpAttack
    }
}

private fun idle(vararg frames: Int, feet: Int) = SpriteAnimation(
    frames = frames.toList(),
    order = listOf(0, 1, 2, 1), // There and back, so the last step leads into the first.
    stepMillis = 600,
    feet = feet,
)

/** The frames go from up to down. The hero waits a moment at both ends. */
private fun rep(vararg frames: Int, feet: Int) = SpriteAnimation(
    frames = frames.toList(),
    order = listOf(0, 0, 1, 2, 2, 1),
    stepMillis = 300,
    feet = feet,
)

private fun attack(vararg frames: Int, feet: Int) = SpriteAnimation(
    frames = frames.toList(),
    order = frames.indices.toList(),
    stepMillis = ATTACK_STEP_MS,
    feet = feet,
)

/** Only the flames and the hair move, fast enough to burn. */
private fun victory(vararg frames: Int, feet: Int) = SpriteAnimation(
    frames = frames.toList(),
    order = frames.indices.toList(),
    stepMillis = 130,
    feet = feet,
)
