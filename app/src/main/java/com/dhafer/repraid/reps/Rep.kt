package com.dhafer.repraid.reps

import com.dhafer.repraid.pose.Body
import com.dhafer.repraid.pose.ViewProblem
import com.dhafer.repraid.pose.pushUpProblem
import com.dhafer.repraid.pose.viewProblem

/** What the player does in a set. The names are saved with each fight, so don't change them. */
enum class Exercise { Squats, PushUps }

/** How far down the player is. The hero in the fight copies it. */
enum class Depth { Up, Halfway, Down }

/** How one finished rep was done. */
sealed interface Rep

/** Counts the reps of one exercise and measures each one. */
interface RepMeter {
    /** All reps so far. */
    val count: Int

    /** Where the player is right now. When they can't be seen, this is where they were last. */
    val depth: Depth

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

/**
 * Whether the player is there, as far as this exercise needs to know. This asks for less than [problemWith],
 * because during a set a foot may be out of the picture, and between push-ups the player may rest on the knees.
 */
fun Exercise.canSee(body: Body?): Boolean = when (this) {
    Exercise.Squats -> body?.legSeen == true
    Exercise.PushUps -> body?.armSeen == true
}
