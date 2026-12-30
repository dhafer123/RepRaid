package com.dhafer.repraid.reps

import kotlin.math.roundToInt

/** What to do better in the next rep. */
enum class FormTip { GoLower, ChestUp, StraightBody, SlowDown }

/** How well a rep was done, from 0 to 100. A good one has no [tip]. */
data class FormScore(val points: Int, val tip: FormTip?) {
    companion object {
        /** From here on, a rep is clean. */
        const val CLEAN = 85

        /** Below this, a rep is weak. */
        const val WEAK = 60
    }
}

/** Scores a rep of any exercise. */
fun Rep.score(): FormScore = when (this) {
    is Squat -> score()
    is PushUp -> score()
}

/**
 * Scores a squat: 70 points for depth, 20 for the body position and 10 for control.
 * The limits come from recorded sets. 76 good squats went down to 38 to 72 degrees and leaned 9 to 39 degrees.
 * Squats that leaned on purpose leaned 41 to 58 degrees.
 */
fun Squat.score(): FormScore = scoreOf(
    FormTip.GoLower to 70 * badness(lowestKneeAngle, good = 80f, bad = 105f),
    // A hidden shoulder isn't the player's mistake.
    FormTip.ChestUp to if (extraLean == null) 0f else 20 * badness(extraLean, good = 35f, bad = 45f),
    FormTip.SlowDown to 10 * badness(goingDownMs.toFloat(), good = 600f, bad = 300f),
)

/**
 * Scores a push-up: 70 points for depth, 20 for a straight body and 10 for control.
 * The limits come from public videos of push-ups: good ones went down to 57 percent or less, with the hips at
 * 157 degrees or more. They are first guesses until there are recorded sets.
 */
fun PushUp.score(): FormScore = scoreOf(
    FormTip.GoLower to 70 * badness(lowestShoulders, good = 57f, bad = 70f),
    // Hanging hips and hips up in the air both bend the body. Hidden hips aren't the player's mistake.
    FormTip.StraightBody to if (hipAngle == null) 0f else 20 * badness(hipAngle, good = 155f, bad = 140f),
    FormTip.SlowDown to 10 * badness(goingDownMs.toFloat(), good = 400f, bad = 200f),
)

/** Takes the lost points off 100. The tip is for the part that lost the most. */
private fun scoreOf(vararg lostPoints: Pair<FormTip, Float>): FormScore {
    val lost = lostPoints.toMap()
    val points = (100 - lost.values.sum()).roundToInt()
    return FormScore(
        points = points,
        tip = if (points < FormScore.CLEAN) lost.maxBy { it.value }.key else null,
    )
}

/** 0 at [good] or better, 1 at [bad] or worse, and evenly in between. */
private fun badness(value: Float, good: Float, bad: Float): Float =
    ((value - good) / (bad - good)).coerceIn(0f, 1f)
