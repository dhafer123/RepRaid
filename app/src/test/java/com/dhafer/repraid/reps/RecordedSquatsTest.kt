package com.dhafer.repraid.reps

import com.dhafer.repraid.pose.kneeAngle
import com.dhafer.repraid.record.WorkoutPicture
import com.dhafer.repraid.record.readWorkout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Replays real sets, recorded on a Samsung A16. They include walking in and out of the picture.
 * Nobody counted out loud: these numbers come from the angles and from how often the hips go down.
 */
class RecordedSquatsTest {

    private val sets = mapOf(
        "workout-2026-12-29-204706.csv" to 10,
        "workout-2026-12-29-204803.csv" to 7,
        "workout-2026-12-29-205429.csv" to 19,
    )

    private fun read(name: String): List<WorkoutPicture> =
        readWorkout(javaClass.getResource("/workouts/$name")!!.readText())

    private fun count(pictures: List<WorkoutPicture>): Int {
        val counter = squatCounter()
        for ((timeMs, body) in pictures) counter.add(timeMs, body?.kneeAngle)
        return counter.count
    }

    @Test
    fun `every recorded set is counted right`() {
        assertEquals(sets, sets.mapValues { (name, _) -> count(read(name)) })
    }

    @Test
    fun `a phone three times slower counts the same`() {
        val counted = sets.mapValues { (name, _) ->
            count(read(name).filterIndexed { index, _ -> index % 3 == 0 })
        }
        assertEquals(sets, counted)
    }

    private fun squats(pictures: List<WorkoutPicture>): List<Squat> {
        val meter = SquatMeter()
        val countdown = StartCountdown()
        return pictures.mapNotNull { (timeMs, body) ->
            val waiting = countdown.stage != SetStage.Started
            val squat = meter.add(timeMs, body)
            if (countdown.add(timeMs, body) == SetStage.Started && waiting) meter.rememberUpright()
            squat
        }
    }

    /** Dhafer's squats are all deep, so they have to be clean. */
    @Test
    fun `every recorded squat gets a clean score, also on a phone three times slower`() {
        for ((name, count) in sets) {
            for (step in listOf(1, 3)) {
                val squats = squats(read(name).filterIndexed { index, _ -> index % step == 0 })
                assertEquals(count, squats.size)
                for (squat in squats) {
                    assertTrue("$name: $squat", squat.score().points >= FormScore.CLEAN)
                }
            }
        }
    }

    /**
     * A set with bad squats on purpose, some of them bending at the hips long before the knees.
     * The knee angles and the lean show which squats were which.
     */
    @Test
    fun `leaning and shallow squats get their own tip`() {
        val tips = squats(read("workout-2026-12-30-073720.csv")).map { it.score().tip }
        val low = FormTip.GoLower
        val chest = FormTip.ChestUp
        assertEquals(
            listOf(
                low, low, low, chest, low, low, low, chest, null, null,
                null, low, low, low, chest, chest, null, low, low,
            ),
            tips,
        )
    }

    @Test
    fun `nothing counts before the first squat or after the last`() {
        val firstSet = read("workout-2026-12-29-204706.csv")
        assertEquals(0, count(firstSet.filter { it.timeMs < 10_000 }))
        assertEquals(0, count(firstSet.filter { it.timeMs > 41_000 }))
    }
}
