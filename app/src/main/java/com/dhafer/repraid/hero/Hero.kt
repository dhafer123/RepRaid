package com.dhafer.repraid.hero

import androidx.annotation.StringRes
import com.dhafer.repraid.R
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
) {
    Male(
        label = R.string.hero_male,
        colors = MaleHeroColors,
        idle = idle(R.drawable.hero_male_idle_1, R.drawable.hero_male_idle_2, R.drawable.hero_male_idle_3),
        squat = rep(R.drawable.hero_male_squat_1, R.drawable.hero_male_squat_2, R.drawable.hero_male_squat_3),
        pushUp = rep(R.drawable.hero_male_push_up_1, R.drawable.hero_male_push_up_2, R.drawable.hero_male_push_up_3),
    ),
    Female(
        label = R.string.hero_female,
        colors = FemaleHeroColors,
        idle = idle(R.drawable.hero_female_idle_1, R.drawable.hero_female_idle_2, R.drawable.hero_female_idle_3),
        squat = rep(R.drawable.hero_female_squat_1, R.drawable.hero_female_squat_2, R.drawable.hero_female_squat_3),
        pushUp = rep(
            R.drawable.hero_female_push_up_1,
            R.drawable.hero_female_push_up_2,
            R.drawable.hero_female_push_up_3,
        ),
    );

    /** This hero doing the [exercise], one rep after the other. */
    fun doing(exercise: Exercise): SpriteAnimation = when (exercise) {
        Exercise.Squats -> squat
        Exercise.PushUps -> pushUp
    }
}

private fun idle(vararg frames: Int) = SpriteAnimation(
    frames = frames.toList(),
    order = listOf(0, 1, 2, 1), // There and back, so the last step leads into the first.
    stepMillis = 600,
)

/** The frames go from up to down. The hero waits a moment at both ends. */
private fun rep(vararg frames: Int) = SpriteAnimation(
    frames = frames.toList(),
    order = listOf(0, 0, 1, 2, 2, 1),
    stepMillis = 300,
)
