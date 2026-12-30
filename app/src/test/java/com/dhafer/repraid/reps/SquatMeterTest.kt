package com.dhafer.repraid.reps

import com.dhafer.repraid.pose.Body
import com.dhafer.repraid.pose.LEFT_SHOULDER
import com.dhafer.repraid.pose.RIGHT_SHOULDER
import com.dhafer.repraid.pose.bodyWithKnees
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SquatMeterTest {

    private val meter = SquatMeter()
    private val squats = mutableListOf<Squat>()
    private var timeMs = 0L
    private var knee = 155f

    private fun show(body: Body?) {
        meter.add(timeMs, body)?.let { squats += it }
        timeMs += 50
    }

    /** Stands still for the countdown. */
    private fun getReady(lean: Float = 0f) {
        stand(forMs = 3_000, lean = lean)
        meter.rememberUpright()
    }

    private fun stand(forMs: Int = 1_000, lean: Float = 0f) {
        knee = 155f
        repeat(forMs / 50) { show(bodyWithKnees(knee, knee, lean = lean)) }
    }

    /** Moves the knees and the upper body evenly, at 20 pictures per second. */
    private fun move(toKnee: Float, inMs: Int, fromLean: Float = 0f, toLean: Float = 0f) {
        val from = knee
        val steps = inMs / 50
        for (step in 1..steps) {
            knee = from + (toKnee - from) * step / steps
            show(bodyWithKnees(knee, knee, lean = fromLean + (toLean - fromLean) * step / steps))
        }
    }

    private fun hold(forMs: Int, lean: Float = 0f) =
        repeat(forMs / 50) { show(bodyWithKnees(knee, knee, lean = lean)) }

    @Test
    fun `a squat is measured once, when the player is back up`() {
        getReady()
        move(toKnee = 60f, inMs = 1_000)
        hold(forMs = 200)
        assertEquals(0, squats.size)
        move(toKnee = 155f, inMs = 800)
        stand()

        assertEquals(1, squats.size)
        assertEquals(1, meter.count)
        assertEquals(60f, squats.single().lowestKneeAngle, 0.5f)
        assertEquals(0f, squats.single().extraLean!!, 0.5f)
        // It starts at 140 degrees and ends at 65, so it is a bit shorter than the whole second.
        assertEquals(800f, squats.single().goingDownMs.toFloat(), 75f)
    }

    @Test
    fun `every squat is measured on its own`() {
        stand()
        for (bottom in listOf(60f, 100f, 70f)) {
            move(toKnee = bottom, inMs = 1_000)
            hold(forMs = 200)
            move(toKnee = 155f, inMs = 800)
            stand(forMs = 300)
        }
        assertEquals(listOf(60, 100, 70), squats.map { Math.round(it.lowestKneeAngle) })
    }

    @Test
    fun `the lean of standing is taken off`() {
        getReady(lean = 15f) // The phone is tilted.
        move(toKnee = 60f, inMs = 1_000, fromLean = 15f, toLean = 55f)
        hold(forMs = 200, lean = 55f)
        move(toKnee = 155f, inMs = 800, fromLean = 55f, toLean = 15f)
        stand(lean = 15f)
        assertEquals(40f, squats.single().extraLean!!, 3f)
    }

    @Test
    fun `looking like leaning back while standing counts too`() {
        getReady(lean = -10f)
        move(toKnee = 60f, inMs = 1_000, fromLean = -10f, toLean = 30f)
        hold(forMs = 200, lean = 30f)
        move(toKnee = 155f, inMs = 800, fromLean = 30f, toLean = -10f)
        stand(lean = -10f)
        assertEquals(40f, squats.single().extraLean!!, 3f)
    }

    @Test
    fun `bending at the hips before the knees doesn't hide the lean`() {
        getReady()
        repeat(2) {
            hold(forMs = 1_500, lean = 55f) // Already leaning, with straight legs.
            move(toKnee = 80f, inMs = 1_000, fromLean = 55f, toLean = 60f)
            hold(forMs = 200, lean = 60f)
            move(toKnee = 155f, inMs = 800, fromLean = 60f, toLean = 55f)
            hold(forMs = 1_500, lean = 55f)
        }
        for (squat in squats) assertEquals(60f, squat.extraLean!!, 3f)
        assertEquals(2, squats.size)
    }

    @Test
    fun `without an upright stance the lean is left out`() {
        stand()
        move(toKnee = 60f, inMs = 1_000)
        move(toKnee = 155f, inMs = 800)
        stand()
        assertNull(squats.single().extraLean)
    }

    @Test
    fun `waiting at the bottom doesn't hide a drop`() {
        stand()
        move(toKnee = 60f, inMs = 200)
        hold(forMs = 3_000)
        move(toKnee = 155f, inMs = 800)
        stand()
        assertEquals(150f, squats.single().goingDownMs.toFloat(), 50f)
    }

    @Test
    fun `one wrong picture doesn't make a shallow squat deep`() {
        stand()
        move(toKnee = 100f, inMs = 1_000)
        hold(forMs = 200)
        show(bodyWithKnees(40f, 40f))
        hold(forMs = 200)
        move(toKnee = 155f, inMs = 800)
        stand()
        assertEquals(100f, squats.single().lowestKneeAngle, 0.5f)
    }

    @Test
    fun `hidden shoulders leave the lean out`() {
        fun hideShoulders(body: Body) = body.copy(
            points = body.points.mapIndexed { number, point ->
                if (number == LEFT_SHOULDER || number == RIGHT_SHOULDER) point.copy(visibility = 0.1f) else point
            },
        )
        for (angle in List(20) { 155f } + List(20) { 60f } + List(20) { 155f }) {
            show(hideShoulders(bodyWithKnees(angle, angle)))
            if (timeMs == 1_000L) meter.rememberUpright()
        }
        assertNull(squats.single().extraLean)
        assertEquals(60f, squats.single().lowestKneeAngle, 0.5f)
    }

    @Test
    fun `leaving halfway measures nothing, and the next squat is a fresh one`() {
        stand()
        move(toKnee = 50f, inMs = 1_000)
        repeat(60) { show(null) }
        stand()
        assertEquals(0, squats.size)

        move(toKnee = 100f, inMs = 1_000)
        move(toKnee = 155f, inMs = 800)
        stand()
        assertEquals(100f, squats.single().lowestKneeAngle, 3f)
    }

    @Test
    fun `a small dip before the squat isn't part of it`() {
        stand()
        move(toKnee = 125f, inMs = 300)
        move(toKnee = 155f, inMs = 300)
        stand()
        move(toKnee = 60f, inMs = 1_000)
        move(toKnee = 155f, inMs = 800)
        stand()
        assertEquals(800f, squats.single().goingDownMs.toFloat(), 75f)
    }

    @Test
    fun `every counted squat is measured, also on a slow phone`() {
        for (everyMs in listOf(33L, 50L, 120L)) {
            val meter = SquatMeter()
            var time = 0L
            repeat(5) {
                for (angle in listOf(155f, 60f)) {
                    repeat((600 / everyMs).toInt()) {
                        val before = meter.count
                        val squat = meter.add(time, bodyWithKnees(angle, angle))
                        if (meter.count > before) assertNotNull(squat) else assertNull(squat)
                        time += everyMs
                    }
                }
            }
            assertEquals(4, meter.count)
        }
    }
}
