package com.dhafer.repraid.reps

import com.dhafer.repraid.pose.Body
import com.dhafer.repraid.pose.LEFT_ELBOW
import com.dhafer.repraid.pose.LEFT_WRIST
import com.dhafer.repraid.pose.RIGHT_ELBOW
import com.dhafer.repraid.pose.bodyWithKnees
import com.dhafer.repraid.pose.pushUpBody
import com.dhafer.repraid.pose.with
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PushUpMeterTest {

    private val meter = PushUpMeter()
    private val pushUps = mutableListOf<PushUp>()
    private var timeMs = 0L
    private var height = 1f

    /** Changes every body before the meter gets it, to play a different place or a worse view. */
    private var seenAs: (Body) -> Body = { it }

    private fun show(body: Body?) {
        meter.add(timeMs, body?.let(seenAs))?.let { pushUps += it }
        timeMs += 50
    }

    private fun hold(forMs: Int, body: Body? = pushUpBody(height)) = repeat(forMs / 50) { show(body) }

    /** Moves the shoulders evenly, at 20 pictures per second. */
    private fun move(to: Float, inMs: Int, hips: Float = 175f) {
        val from = height
        val steps = inMs / 50
        for (step in 1..steps) {
            height = from + (to - from) * step / steps
            show(pushUpBody(height, hips))
        }
    }

    private fun getReady() {
        hold(forMs = 3_000)
    }

    private fun pushUp(bottom: Float = 0.4f, hips: Float = 175f) {
        move(to = bottom, inMs = 800, hips)
        hold(forMs = 100, pushUpBody(height, hips))
        move(to = 1f, inMs = 600, hips)
        hold(forMs = 200)
    }

    @Test
    fun `a push-up is measured once, when the arms are straight again`() {
        getReady()
        move(to = 0.4f, inMs = 1_000)
        hold(forMs = 200)
        assertEquals(0, meter.count)
        move(to = 1f, inMs = 800)
        hold(forMs = 500)

        assertEquals(1, meter.count)
        val pushUp = pushUps.single()
        assertEquals(40f, pushUp.lowestShoulders, 1f)
        assertEquals(175f, pushUp.hipAngle!!, 1f)
        // It starts at 80 percent and ends at 45, so it is shorter than the whole second.
        assertEquals(600f, pushUp.goingDownMs.toFloat(), 75f)
        assertEquals(FormScore(100, tip = null), pushUp.score())
    }

    @Test
    fun `twenty push-ups with breaks are twenty`() {
        getReady()
        repeat(4) {
            repeat(5) { pushUp() }
            hold(forMs = 8_000, pushUpBody(hips = 80f)) // Resting on hands and knees.
            hold(forMs = 1_000)
        }
        assertEquals(20, meter.count)
        assertEquals(20, pushUps.count { it.score().points >= FormScore.CLEAN })
    }

    @Test
    fun `sloppy push-ups score lower and get their own tip`() {
        getReady()
        pushUp()
        pushUp(bottom = 0.66f)
        pushUp(hips = 135f)
        assertEquals(listOf(null, FormTip.GoLower, FormTip.StraightBody), pushUps.map { it.score().tip })
    }

    @Test
    fun `a small dip doesn't count`() {
        getReady()
        repeat(3) { pushUp(bottom = 0.75f) }
        assertEquals(0, meter.count)
    }

    @Test
    fun `elbows that look straight from the side don't matter`() {
        // The model draws the elbows between the shoulders and the hands, so it sees no bend at all.
        seenAs = { body -> body.with(LEFT_ELBOW, RIGHT_ELBOW) { body.points[LEFT_WRIST] } }
        getReady()
        repeat(3) { pushUp() }
        assertEquals(3, meter.count)
    }

    @Test
    fun `lifting one hand off the floor isn't a push-up`() {
        getReady()
        repeat(3) {
            hold(forMs = 500, pushUpBody().with(LEFT_WRIST) { it.copy(pictureY = 0.6f) })
            hold(forMs = 500)
        }
        assertEquals(0, meter.count)
    }

    @Test
    fun `moving the arms while standing or kneeling counts nothing`() {
        getReady()
        for (rest in listOf(bodyWithKnees(155f, 155f), pushUpBody(hips = 80f))) {
            repeat(5) {
                hold(forMs = 500, rest.with(LEFT_WRIST) { it.copy(pictureY = 0.9f) })
                hold(forMs = 500, rest.with(LEFT_WRIST) { it.copy(pictureY = 0.6f) })
            }
        }
        assertEquals(0, meter.count)
    }

    @Test
    fun `coming back further away after a break still counts`() {
        getReady()
        pushUp()
        hold(forMs = 2_000, body = null)
        // Twice as far away, everything is half as big.
        seenAs = { body -> body.with(*IntArray(33) { it }) { it.copy(pictureY = 0.5f + (it.pictureY - 0.5f) / 2) } }
        height = 1f
        hold(forMs = 500)
        repeat(2) { pushUp() }
        assertEquals(3, meter.count)
        assertEquals(40f, pushUps.last().lowestShoulders, 1f)
    }

    @Test
    fun `one wrong picture doesn't change the arm length`() {
        getReady()
        show(pushUpBody(height = 2f))
        hold(forMs = 300)
        pushUp()
        assertEquals(40f, pushUps.single().lowestShoulders, 1f)
    }

    @Test
    fun `pushing up from the floor at the start isn't a push-up`() {
        height = 0.3f
        hold(forMs = 1_000)
        move(to = 1f, inMs = 800)
        hold(forMs = 500)
        assertEquals(0, meter.count)
        pushUp()
        assertEquals(1, meter.count)
    }

    @Test
    fun `hidden hips leave the body line out`() {
        seenAs = { body -> body.with(23, 24) { it.copy(visibility = 0.1f) } }
        getReady()
        pushUp(hips = 135f)
        assertNull(pushUps.single().hipAngle)
        assertEquals(100, pushUps.single().score().points)
    }

    @Test
    fun `a slow phone counts the same`() {
        val meter = PushUpMeter()
        for (picture in 0..100) {
            // Up and down every 2 seconds, with 7 pictures per second.
            val timeMs = picture * 143L
            val height = 0.7f + 0.3f * kotlin.math.cos(timeMs / 2_000.0 * 2 * Math.PI).toFloat()
            meter.add(timeMs, pushUpBody(height))
        }
        assertEquals(7, meter.count)
    }
}
