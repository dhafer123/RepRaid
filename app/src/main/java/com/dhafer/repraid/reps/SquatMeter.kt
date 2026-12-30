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
)

/** Counts squats and measures each one. */
class SquatMeter {

    private class Moment(val timeMs: Long, val kneeAngle: Float, val trunk: Direction?)

    private val counter = squatCounter()

    /** All squats so far. */
    val count: Int get() = counter.count

    /** The last 3 pictures, to smooth the knee angle. */
    private val newest = ArrayDeque<Moment>()

    /** The last seconds of standing before the player goes down. */
    private val standing = ArrayDeque<Moment>()

    /** The way down: every moment that was lower than all moments before it. The last one is the bottom. */
    private val wayDown = mutableListOf<Moment>()

    /** The upper body of this player, standing upright in front of this phone. */
    private var upright: Direction? = null

    /**
     * Takes the last seconds as standing upright. Call it when the countdown is over.
     *
     * The standing right before a squat can't be used instead: some players bend at the hips before they
     * bend their knees. Compared with that, even the worst squat doesn't lean.
     */
    fun rememberUpright() {
        upright = averageTrunk(standing)
    }

    /** Adds the [body] in the picture taken at [timeMs]. Returns the squat when this picture finishes one. */
    fun add(timeMs: Long, body: Body?): Squat? {
        val kneeAngle = body?.kneeAngle
        val countBefore = counter.count
        counter.add(timeMs, kneeAngle)
        // Measure first: remembering this picture, where the player stands again, starts the next squat.
        val squat = if (counter.count > countBefore) measure() else null
        if (kneeAngle != null) remember(Moment(timeMs, kneeAngle, body.trunk))
        return squat
    }

    private fun remember(moment: Moment) {
        newest.addLast(moment)
        if (newest.size < 3) return
        // The middle one of 3 angles. That way one wrong picture can't turn a shallow squat into a deep one.
        val kneeAngle = newest.map { it.kneeAngle }.sorted()[1]
        val middle = newest[1]
        newest.removeFirst()
        val smooth = Moment(middle.timeMs, kneeAngle, middle.trunk)

        if (!counter.isDown && kneeAngle >= counter.upAngle) {
            wayDown.clear()
            standing.addLast(smooth)
            while (smooth.timeMs - standing.first().timeMs > STANDING_MS) standing.removeFirst()
        } else if (standing.isNotEmpty() && (wayDown.isEmpty() || kneeAngle < wayDown.last().kneeAngle)) {
            wayDown += smooth
        }
    }

    private fun measure(): Squat? {
        val start = standing.lastOrNull() ?: return null
        val lowest = wayDown.lastOrNull()?.kneeAngle ?: return null
        val bottom = wayDown.filter { it.kneeAngle <= lowest + BOTTOM_DEGREES }
        val upright = upright
        return Squat(
            lowestKneeAngle = lowest,
            // Compared with standing, because a tilted phone makes everybody look like they lean.
            extraLean = averageTrunk(bottom)?.let { upright?.angleTo(it) },
            goingDownMs = bottom.first().timeMs - start.timeMs,
        )
    }

    /** Adding directions up gives their average direction. Its length is wrong, but an angle doesn't need it. */
    private fun averageTrunk(moments: List<Moment>): Direction? =
        moments.mapNotNull { it.trunk }.reduceOrNull(Direction::plus)

    private companion object {
        const val STANDING_MS = 3_000L

        /** This close to the lowest angle, the player has arrived at the bottom. */
        const val BOTTOM_DEGREES = 5f
    }
}
