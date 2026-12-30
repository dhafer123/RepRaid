package com.dhafer.repraid.reps

import com.dhafer.repraid.pose.Body
import com.dhafer.repraid.pose.ViewProblem
import com.dhafer.repraid.pose.bodyAt
import com.dhafer.repraid.pose.pushUpBody
import com.dhafer.repraid.pose.standingBody
import com.dhafer.repraid.record.readWorkout
import com.dhafer.repraid.reps.SetStage.Countdown
import com.dhafer.repraid.reps.SetStage.GetInPosition
import com.dhafer.repraid.reps.SetStage.Started
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StartCountdownTest {

    private val inView = standingBody()
    private val tooClose = bodyAt(pictureY = 1.2f)

    private val countdown = StartCountdown()
    private var timeMs = 0L

    /** Shows the same body for a while, at 20 pictures per second. Returns every new stage. */
    private fun show(body: Body?, forMs: Long): List<SetStage> {
        val stages = mutableListOf(countdown.stage)
        repeat((forMs / 50).toInt()) {
            stages += countdown.add(timeMs, body)
            timeMs += 50
        }
        return stages.zipWithNext().filter { (before, after) -> before != after }.map { it.second }
    }

    @Test
    fun `it counts 3, 2, 1 and starts`() {
        assertEquals(listOf(Countdown(3), Countdown(2), Countdown(1), Started), show(inView, forMs = 4_000))
    }

    @Test
    fun `every number stays for one second`() {
        show(inView, forMs = 550) // Half a second to settle, then the first picture with a 3.
        assertEquals(Countdown(3), countdown.stage)
        show(inView, forMs = 950)
        assertEquals(Countdown(3), countdown.stage)
        show(inView, forMs = 50)
        assertEquals(Countdown(2), countdown.stage)
        show(inView, forMs = 1_950)
        assertEquals(Countdown(1), countdown.stage)
        show(inView, forMs = 50)
        assertEquals(Started, countdown.stage)
    }

    @Test
    fun `push-ups start on straight arms, and only there`() {
        for (body in listOf(inView, pushUpBody(height = 0.5f), pushUpBody(hips = 85f))) {
            val countdown = StartCountdown(Exercise.PushUps)
            for (time in 0L..10_000L step 50) countdown.add(time, body)
            assertEquals(GetInPosition(ViewProblem.NotInPushUp), countdown.stage)
        }
        val countdown = StartCountdown(Exercise.PushUps)
        for (time in 0L..3_500L step 50) countdown.add(time, pushUpBody())
        assertEquals(Started, countdown.stage)
    }

    @Test
    fun `it never starts without the whole body`() {
        assertEquals(listOf(GetInPosition(ViewProblem.TooClose)), show(tooClose, forMs = 60_000))
        assertEquals(listOf(GetInPosition(ViewProblem.Nobody)), show(null, forMs = 60_000))
    }

    @Test
    fun `leaving stops it, and coming back starts from 3`() {
        show(inView, forMs = 2_000)
        assertEquals(Countdown(2), countdown.stage)

        assertEquals(listOf(GetInPosition(ViewProblem.Nobody)), show(null, forMs = 500))
        assertEquals(listOf(Countdown(3), Countdown(2), Countdown(1), Started), show(inView, forMs = 4_000))
    }

    @Test
    fun `leaving in the last second doesn't start the set`() {
        show(inView, forMs = 3_450) // The set would start in 50 ms.
        assertEquals(Countdown(1), countdown.stage)
        assertEquals(listOf(GetInPosition(ViewProblem.TooClose)), show(tooClose, forMs = 5_000))
    }

    @Test
    fun `leaving stops it even when the problem keeps changing`() {
        show(inView, forMs = 1_000)
        repeat(4) {
            show(tooClose, forMs = 100)
            show(null, forMs = 100)
        }
        assertTrue(countdown.stage is GetInPosition)
    }

    @Test
    fun `one wrong picture doesn't stop it`() {
        show(inView, forMs = 1_000)
        assertEquals(emptyList<SetStage>(), show(null, forMs = 100))
        assertEquals(listOf(Countdown(2), Countdown(1), Started), show(inView, forMs = 3_000))
    }

    @Test
    fun `feet that come and go don't start it`() {
        repeat(20) {
            show(inView, forMs = 400)
            show(tooClose, forMs = 100)
        }
        assertTrue(countdown.stage is GetInPosition)
    }

    @Test
    fun `leaving the app stops it`() {
        show(inView, forMs = 2_000)
        timeMs += 5_000 // No pictures come while the app is away.
        show(inView, forMs = 50)
        assertTrue(countdown.stage is GetInPosition)
        assertEquals(listOf(Countdown(3), Countdown(2), Countdown(1), Started), show(inView, forMs = 4_000))
    }

    @Test
    fun `walking away after the start pauses, and coming back starts from 3`() {
        show(inView, forMs = 4_000)
        assertEquals(emptyList<SetStage>(), show(null, forMs = 2_900))
        assertEquals(listOf(GetInPosition(ViewProblem.Nobody)), show(null, forMs = 10_000))
        assertEquals(listOf(Countdown(3), Countdown(2), Countdown(1), Started), show(inView, forMs = 4_000))
    }

    @Test
    fun `being gone for a moment after the start changes nothing`() {
        show(inView, forMs = 4_000)
        repeat(10) {
            assertEquals(emptyList<SetStage>(), show(null, forMs = 2_500))
            assertEquals(emptyList<SetStage>(), show(inView, forMs = 500))
        }
    }

    @Test
    fun `a foot out of the picture stops the start, but not a set`() {
        show(inView, forMs = 4_000)
        assertEquals(emptyList<SetStage>(), show(tooClose, forMs = 10_000))
    }

    @Test
    fun `leaving the app during a set pauses it`() {
        show(inView, forMs = 4_000)
        timeMs += 5_000
        show(inView, forMs = 50)
        assertTrue(countdown.stage is GetInPosition)
        assertEquals(listOf(Countdown(3), Countdown(2), Countdown(1), Started), show(inView, forMs = 4_000))
    }

    @Test
    fun `resting on the knees doesn't pause push-ups, and leaving does`() {
        val countdown = StartCountdown(Exercise.PushUps)
        var time = 0L
        fun showFor(body: Body?, ms: Long) = repeat((ms / 50).toInt()) {
            countdown.add(time, body)
            time += 50
        }
        showFor(pushUpBody(), ms = 4_000)
        showFor(pushUpBody(hips = 85f), ms = 20_000)
        assertEquals(Started, countdown.stage)
        showFor(null, ms = 3_100)
        assertEquals(GetInPosition(ViewProblem.Nobody), countdown.stage)
    }

    @Test
    fun `in the recorded sets, it waits until the player has walked back`() {
        // Between the moment the ankles come into the picture and the first squat.
        val expectedMs = mapOf(
            "workout-2026-12-29-204706.csv" to 5_000L..10_500L,
            "workout-2026-12-29-204803.csv" to 1_700L..4_300L,
            "workout-2026-12-29-205429.csv" to 2_000L..5_800L,
        )
        for ((name, expected) in expectedMs) {
            val recorded = StartCountdown()
            val firstNumber = readWorkout(javaClass.getResource("/workouts/$name")!!.readText())
                .first { recorded.add(it.timeMs, it.body) is Countdown }
            assertTrue("$name: ${firstNumber.timeMs}", firstNumber.timeMs in expected)
        }
    }
}
