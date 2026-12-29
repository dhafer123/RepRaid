package com.dhafer.repraid.pose

import kotlin.math.roundToInt

/** Counts how many pictures per second get through, measured over the last second. */
class FrameRate {
    private val times = ArrayDeque<Long>()

    /** Adds a picture taken at [timeMs], and returns the speed so far. */
    fun add(timeMs: Long): Int {
        times.addLast(timeMs)
        while (timeMs - times.first() > 1_000) times.removeFirst()
        val span = timeMs - times.first()
        // Three pictures have two gaps between them, so count the gaps.
        return if (span == 0L) 0 else ((times.size - 1) * 1_000f / span).roundToInt()
    }
}
