package com.dhafer.repraid.reps

import kotlin.math.roundToInt

/** What to do better in the next squat. */
enum class FormTip { GoLower, ChestUp, SlowDown }

/** How well a rep was done, from 0 to 100. A good one has no [tip]. */
data class FormScore(val points: Int, val tip: FormTip?) {
    companion object {
        /** From here on, a rep is clean. */
        const val CLEAN = 85

        /** Below this, a rep is weak. */
        const val WEAK = 60
    }
}

/**
 * Scores a squat: 70 points for depth, 20 for the body position and 10 for control.
 * The limits come from recorded sets. 76 good squats went down to 38 to 72 degrees and leaned 9 to 39 degrees.
 * Squats that leaned on purpose leaned 41 to 58 degrees.
 */
fun Squat.score(): FormScore {
    val lost = mapOf(
        FormTip.GoLower to 70 * badness(lowestKneeAngle, good = 80f, bad = 105f),
        // A hidden shoulder isn't the player's mistake.
        FormTip.ChestUp to if (extraLean == null) 0f else 20 * badness(extraLean, good = 35f, bad = 45f),
        FormTip.SlowDown to 10 * badness(goingDownMs.toFloat(), good = 600f, bad = 300f),
    )
    val points = (100 - lost.values.sum()).roundToInt()
    return FormScore(
        points = points,
        tip = if (points < FormScore.CLEAN) lost.maxBy { it.value }.key else null,
    )
}

/** 0 at [good] or better, 1 at [bad] or worse, and evenly in between. */
private fun badness(value: Float, good: Float, bad: Float): Float =
    ((value - good) / (bad - good)).coerceIn(0f, 1f)
