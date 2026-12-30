package com.dhafer.repraid.reps

import com.dhafer.repraid.pose.Body
import com.dhafer.repraid.pose.Direction
import com.dhafer.repraid.pose.kneeAngle
import com.dhafer.repraid.pose.trunk

/** How one squat was done, from standing to standing again. */
data class Squat(
    /** The knee at the bottom, in degrees. Smaller is deeper. */
    val lowestKneeAngle: Float,
    /**
     * How much further the upper body leaned at the bottom than while standing upright before the set, in degrees.
     * Null when it was hidden.
     */
    val extraLean: Float?,
    /** From standing to the bottom. Waiting at the bottom doesn't count. */
    val goingDownMs: Long,
) : Rep

/** Counts squats and measures each one. */
class SquatMeter : RepMeter {

    private val tracker = RepTracker<Direction>(squatCounter())

    override val count: Int get() = tracker.count

    /** Down is about where a squat is deep enough for a good score, so the hero shows when to go lower. */
    override val depth: Depth get() = tracker.depth(halfwayAt = 135f, downAt = 90f)

    /** The upper body of this player, standing upright in front of this phone. */
    private var upright: Direction? = null

    /**
     * Takes the last seconds as standing upright.
     *
     * The standing right before a squat can't be used instead: some players bend at the hips before they
     * bend their knees. Compared with that, even the worst squat doesn't lean.
     */
    override fun rememberStart() {
        upright = average(tracker.atStart)
    }

    override fun add(timeMs: Long, body: Body?): Squat? {
        val movement = tracker.add(timeMs, body?.kneeAngle, body?.trunk) ?: return null
        val upright = upright
        return Squat(
            lowestKneeAngle = movement.lowest,
            // Compared with standing, because a tilted phone makes everybody look like they lean.
            extraLean = average(movement.atBottom)?.let { upright?.angleTo(it) },
            goingDownMs = movement.goingDownMs,
        )
    }

    /** Adding directions up gives their average direction. Its length is wrong, but an angle doesn't need it. */
    private fun average(trunks: List<Direction>): Direction? = trunks.reduceOrNull(Direction::plus)
}
