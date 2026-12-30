package com.dhafer.repraid.reps

import com.dhafer.repraid.pose.Body
import com.dhafer.repraid.pose.hipAngle
import com.dhafer.repraid.pose.inPushUpPosition
import com.dhafer.repraid.pose.shoulderHeight

/** How one push-up was done, from straight arms to straight arms again. */
data class PushUp(
    /** How high the shoulders were above the hands at the bottom, in percent of straight arms. Smaller is deeper. */
    val lowestShoulders: Float,
    /** The angle at the hips at the bottom, in degrees: 180 is a straight body. Null when it was hidden. */
    val hipAngle: Float?,
    /** From straight arms to the bottom. Waiting at the bottom doesn't count. */
    val goingDownMs: Long,
) : Rep

/** Counts push-ups and measures each one. */
class PushUpMeter : RepMeter {

    private val tracker = RepTracker<Float>(pushUpCounter())
    private val armLength = ArmLength()

    override val count: Int get() = tracker.count

    /** Down is about where a push-up is deep enough for a good score, so the hero shows when to go lower. */
    override val depth: Depth get() = tracker.depth(halfwayAt = 85f, downAt = 62f)

    override fun add(timeMs: Long, body: Body?): PushUp? {
        val height = body?.takeIf { it.inPushUpPosition }?.shoulderHeight
        val movement = tracker.add(
            timeMs = timeMs,
            height = height?.let { armLength.percent(timeMs, it) },
            posture = body?.hipAngle,
        ) ?: return null
        return PushUp(
            lowestShoulders = movement.lowest,
            hipAngle = movement.atBottom.takeIf { it.isNotEmpty() }?.average()?.toFloat(),
            goingDownMs = movement.goingDownMs,
        )
    }
}

/**
 * Knows how high the shoulders are with straight arms: as high as they got in the last seconds.
 * That changes with the distance to the phone, so after a break it is learned again.
 */
private class ArmLength {

    private class Moment(val timeMs: Long, val height: Float)

    private val recent = ArrayDeque<Moment>()

    /** How high [height] is, in percent of the highest one. Null when the shoulders were never above the hands. */
    fun percent(timeMs: Long, height: Float): Float? {
        if (recent.isNotEmpty() && timeMs - recent.last().timeMs > BREAK_MS) recent.clear()
        recent.addLast(Moment(timeMs, height))
        while (timeMs - recent.first().timeMs > REMEMBER_MS) recent.removeFirst()
        val highest = highest()
        return if (highest > 0f) (height / highest * 100).coerceIn(0f, 100f) else null
    }

    /** The highest place that two pictures in a row agree on, so one wrong picture isn't the new arm length. */
    private fun highest(): Float =
        if (recent.size == 1) recent.first().height else recent.zipWithNext { a, b -> minOf(a.height, b.height) }.max()

    private companion object {
        /** Long enough for a slow push-up. */
        const val REMEMBER_MS = 10_000L
        const val BREAK_MS = 1_000L
    }
}
