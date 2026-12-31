package com.dhafer.repraid.reps

import org.junit.Assert.assertEquals
import org.junit.Test

class RestWatchTest {

    private val watch = RestWatch()
    private var timeMs = 0L

    /** How often the watch says that the player is resting, at 20 pictures per second. */
    private fun rests(depth: Depth, forMs: Long): Int = (0 until forMs step 50).count {
        timeMs += 50
        watch.isResting(timeMs, depth)
    }

    @Test
    fun `standing still for 6 seconds is a break`() {
        assertEquals(0, rests(Depth.Up, forMs = 6_000))
        assertEquals(1, rests(Depth.Up, forMs = 100))
        assertEquals(1, rests(Depth.Up, forMs = 6_000))
    }

    @Test
    fun `lying on the floor is one too, but a slow rep isn't`() {
        assertEquals(0, rests(Depth.Up, forMs = 4_000))
        assertEquals(0, rests(Depth.Halfway, forMs = 4_000))
        assertEquals(0, rests(Depth.Down, forMs = 4_000))
        assertEquals(1, rests(Depth.Down, forMs = 2_500))
    }

    @Test
    fun `a pause starts over`() {
        assertEquals(0, rests(Depth.Up, forMs = 5_000))
        watch.reset()
        timeMs += 60_000
        assertEquals(0, rests(Depth.Up, forMs = 5_000))
    }
}
