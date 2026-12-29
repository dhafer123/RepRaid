package com.dhafer.repraid.pose

import org.junit.Assert.assertEquals
import org.junit.Test

class FrameRateTest {

    private val frameRate = FrameRate()

    @Test
    fun `one picture has no speed yet`() {
        assertEquals(0, frameRate.add(5_000))
    }

    @Test
    fun `a picture every 50 ms is 20 per second`() {
        val speeds = (0L..3_000L step 50).map { frameRate.add(it) }
        assertEquals(20, speeds.last())
    }

    @Test
    fun `only the last second counts`() {
        (0L..2_000L step 40).forEach { frameRate.add(it) } // 25 per second
        val speeds = (2_100L..3_100L step 100).map { frameRate.add(it) }
        assertEquals(10, speeds.last())
    }

    @Test
    fun `it starts again after a pause`() {
        frameRate.add(0)
        assertEquals(0, frameRate.add(60_000))
        assertEquals(20, frameRate.add(60_050))
    }
}
