package com.dhafer.repraid.reps

import org.junit.Assert.assertEquals
import org.junit.Test

class RepCounterTest {

    private val counter = squatCounter()
    private var timeMs = 0L

    /** Shows the same angle for a while, at 20 pictures per second. */
    private fun hold(angle: Float?, forMs: Long = 500) {
        repeat((forMs / 50).toInt()) {
            counter.add(timeMs, angle)
            timeMs += 50
        }
    }

    private fun squat(bottom: Float = 60f) {
        hold(125f, forMs = 200)
        hold(bottom)
        hold(125f, forMs = 200)
        hold(155f)
    }

    @Test
    fun `a squat counts when the player is back up`() {
        hold(155f)
        hold(60f)
        assertEquals(0, counter.count)
        hold(155f)
        assertEquals(1, counter.count)
    }

    @Test
    fun `every squat counts once`() {
        hold(155f)
        repeat(20) { squat() }
        assertEquals(20, counter.count)
    }

    @Test
    fun `a shallow squat counts, a small dip doesn't`() {
        hold(155f)
        squat(bottom = 110f)
        assertEquals(1, counter.count)
        squat(bottom = 125f)
        assertEquals(1, counter.count)
    }

    @Test
    fun `a bounce at the bottom is one squat`() {
        hold(155f)
        hold(64f)
        hold(130f)
        hold(64f)
        hold(155f)
        assertEquals(1, counter.count)
    }

    @Test
    fun `one wrong picture changes nothing`() {
        hold(155f)
        hold(60f, forMs = 50) // Standing, but one picture says down.
        hold(155f)
        assertEquals(0, counter.count)

        hold(60f)
        hold(155f, forMs = 50) // Down, but one picture says standing.
        hold(60f)
        hold(155f)
        assertEquals(1, counter.count)
    }

    @Test
    fun `getting up at the start isn't a squat`() {
        hold(60f)
        hold(155f)
        assertEquals(0, counter.count)
        squat()
        assertEquals(1, counter.count)
    }

    @Test
    fun `legs hidden for a moment don't break the squat`() {
        hold(155f)
        hold(60f)
        hold(null, forMs = 800)
        hold(60f)
        hold(155f)
        assertEquals(1, counter.count)
    }

    @Test
    fun `leaving the picture halfway keeps the count but not the half squat`() {
        hold(155f)
        squat()
        hold(60f)
        hold(null, forMs = 3_000)
        hold(155f)
        assertEquals(1, counter.count)
        squat()
        assertEquals(2, counter.count)
    }

    @Test
    fun `a pause of the camera is like leaving the picture`() {
        hold(155f)
        hold(60f)
        timeMs += 5_000 // The app was closed, so no pictures came at all.
        hold(155f)
        assertEquals(0, counter.count)
    }
}
