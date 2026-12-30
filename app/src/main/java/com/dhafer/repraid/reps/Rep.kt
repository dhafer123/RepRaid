package com.dhafer.repraid.reps

import com.dhafer.repraid.pose.Body
import com.dhafer.repraid.pose.ViewProblem
import com.dhafer.repraid.pose.pushUpProblem
import com.dhafer.repraid.pose.viewProblem

/** What the player does in a set. */
enum class Exercise { Squats, PushUps }

/** How one finished rep was done. */
sealed interface Rep

/** Counts the reps of one exercise and measures each one. */
interface RepMeter {
    /** All reps so far. */
    val count: Int

    /**
     * Takes the last seconds as the position in which this player starts. Call it when the countdown is over.
     * Push-ups don't need it: a straight body is the same for everybody.
     */
    fun rememberStart() {}

    /** Adds the [body] in the picture taken at [timeMs]. Returns the rep when this picture finishes one. */
    fun add(timeMs: Long, body: Body?): Rep?
}

fun Exercise.newMeter(): RepMeter = when (this) {
    Exercise.Squats -> SquatMeter()
    Exercise.PushUps -> PushUpMeter()
}

/** What keeps the player from starting this exercise, or null when nothing does. */
fun Exercise.problemWith(body: Body?): ViewProblem? = when (this) {
    Exercise.Squats -> body.viewProblem
    Exercise.PushUps -> body.pushUpProblem
}
