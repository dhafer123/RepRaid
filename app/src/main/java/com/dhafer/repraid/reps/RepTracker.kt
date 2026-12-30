package com.dhafer.repraid.reps

/**
 * One way down and up again.
 * [lowest] is how low it went, in the numbers of the counter. [atBottom] is how the player held the body there.
 */
class Movement<T>(
    val lowest: Float,
    val atBottom: List<T>,
    /** From the start position to the bottom. Waiting at the bottom doesn't count. */
    val goingDownMs: Long,
)

/**
 * Follows a player down and up again, for any exercise.
 * T is what else the exercise wants to know about the body, such as the lean of the upper body in a squat.
 * [bottomRange] is how close to the lowest point the player has arrived at the bottom.
 */
class RepTracker<T : Any>(private val counter: RepCounter, private val bottomRange: Float = 5f) {

    private class Moment<T>(val timeMs: Long, val height: Float, val posture: T?)

    val count: Int get() = counter.count

    /** The newest smooth height, null before there is one. While the player can't be seen, it stays the same. */
    var height: Float? = null
        private set

    /** The last 3 pictures, to smooth the height. */
    private val newest = ArrayDeque<Moment<T>>()

    /** The last seconds in the start position, before the player goes down. */
    private val start = ArrayDeque<Moment<T>>()

    /** The way down: every moment that was lower than all moments before it. The last one is the bottom. */
    private val wayDown = mutableListOf<Moment<T>>()

    /** How the player held the body in the last seconds in the start position. */
    val atStart: List<T> get() = start.mapNotNull { it.posture }

    /**
     * Adds how high the player is at [timeMs], in the numbers of the counter, null when that can't be seen.
     * Returns the movement when this picture finishes one.
     */
    fun add(timeMs: Long, height: Float?, posture: T?): Movement<T>? {
        val countBefore = counter.count
        counter.add(timeMs, height)
        // Measure first: remembering this picture, where the player is up again, starts the next rep.
        val movement = if (counter.count > countBefore) measure() else null
        if (height != null) remember(Moment(timeMs, height, posture))
        return movement
    }

    private fun remember(moment: Moment<T>) {
        newest.addLast(moment)
        if (newest.size < 3) return
        // The middle one of 3 heights. That way one wrong picture can't turn a shallow rep into a deep one.
        val height = newest.map { it.height }.sorted()[1]
        this.height = height
        val middle = newest[1]
        newest.removeFirst()
        val smooth = Moment(middle.timeMs, height, middle.posture)

        if (!counter.isDown && height >= counter.upAt) {
            wayDown.clear()
            start.addLast(smooth)
            while (smooth.timeMs - start.first().timeMs > START_MS) start.removeFirst()
        } else if (start.isNotEmpty() && (wayDown.isEmpty() || height < wayDown.last().height)) {
            wayDown += smooth
        }
    }

    private fun measure(): Movement<T>? {
        val start = start.lastOrNull() ?: return null
        val lowest = wayDown.lastOrNull()?.height ?: return null
        val bottom = wayDown.filter { it.height <= lowest + bottomRange }
        return Movement(
            lowest = lowest,
            atBottom = bottom.mapNotNull { it.posture },
            goingDownMs = bottom.first().timeMs - start.timeMs,
        )
    }

    /** How far down the player is, for the hero who copies them. */
    fun depth(halfwayAt: Float, downAt: Float): Depth {
        val height = height
        return when {
            height == null || height > halfwayAt -> Depth.Up
            height > downAt -> Depth.Halfway
            else -> Depth.Down
        }
    }

    private companion object {
        const val START_MS = 3_000L
    }
}
