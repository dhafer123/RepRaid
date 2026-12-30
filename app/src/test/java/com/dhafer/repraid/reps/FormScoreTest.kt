package com.dhafer.repraid.reps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormScoreTest {

    private val clean = Squat(lowestKneeAngle = 60f, extraLean = 20f, goingDownMs = 900)

    private fun score(squat: Squat) = squat.score()

    @Test
    fun `a clean squat gets 100 and no tip`() {
        assertEquals(FormScore(100, tip = null), score(clean))
    }

    @Test
    fun `depth is worth 70 points, from 80 to 105 degrees`() {
        assertEquals(100, score(clean.copy(lowestKneeAngle = 80f)).points)
        assertEquals(FormScore(65, FormTip.GoLower), score(clean.copy(lowestKneeAngle = 92.5f)))
        assertEquals(FormScore(58, FormTip.GoLower), score(clean.copy(lowestKneeAngle = 95f)))
        assertEquals(FormScore(30, FormTip.GoLower), score(clean.copy(lowestKneeAngle = 105f)))
        assertEquals(30, score(clean.copy(lowestKneeAngle = 114f)).points)
    }

    @Test
    fun `body position is worth 20 points, from 35 to 45 degrees`() {
        assertEquals(100, score(clean.copy(extraLean = 35f)).points)
        assertEquals(90, score(clean.copy(extraLean = 40f)).points)
        assertEquals(FormScore(80, FormTip.ChestUp), score(clean.copy(extraLean = 45f)))
        assertEquals(80, score(clean.copy(extraLean = 80f)).points)
    }

    @Test
    fun `control is worth 10 points, from 600 to 300 milliseconds`() {
        assertEquals(100, score(clean.copy(goingDownMs = 600)).points)
        assertEquals(95, score(clean.copy(goingDownMs = 450)).points)
        assertEquals(90, score(clean.copy(goingDownMs = 300)).points)
        assertEquals(90, score(clean.copy(goingDownMs = 50)).points)
    }

    @Test
    fun `a hidden upper body costs nothing`() {
        assertEquals(100, score(clean.copy(extraLean = null)).points)
    }

    @Test
    fun `the tip is for the part that lost the most points`() {
        val leaningAndDeepEnough = Squat(lowestKneeAngle = 82f, extraLean = 60f, goingDownMs = 300)
        assertEquals(FormTip.ChestUp, score(leaningAndDeepEnough).tip)

        // Control: 10 points, body position: 8, depth: 0.
        assertEquals(FormTip.SlowDown, score(Squat(lowestKneeAngle = 70f, extraLean = 39f, goingDownMs = 200)).tip)
    }

    @Test
    fun `everything wrong is 0, and still one tip`() {
        assertEquals(FormScore(0, FormTip.GoLower), score(Squat(110f, extraLean = 70f, goingDownMs = 100)))
    }

    private val cleanPushUp = PushUp(lowestShoulders = 40f, hipAngle = 170f, goingDownMs = 700)

    private fun score(pushUp: PushUp) = pushUp.score()

    @Test
    fun `a clean push-up gets 100 and no tip`() {
        assertEquals(FormScore(100, tip = null), score(cleanPushUp))
    }

    @Test
    fun `push-up depth is worth 70 points, from 57 to 70 percent`() {
        assertEquals(100, score(cleanPushUp.copy(lowestShoulders = 57f)).points)
        assertEquals(FormScore(65, FormTip.GoLower), score(cleanPushUp.copy(lowestShoulders = 63.5f)))
        assertEquals(FormScore(30, FormTip.GoLower), score(cleanPushUp.copy(lowestShoulders = 70f)))
    }

    @Test
    fun `a straight body is worth 20 points, from 155 to 140 degrees`() {
        assertEquals(100, score(cleanPushUp.copy(hipAngle = 155f)).points)
        assertEquals(90, score(cleanPushUp.copy(hipAngle = 147.5f)).points)
        assertEquals(FormScore(80, FormTip.StraightBody), score(cleanPushUp.copy(hipAngle = 140f)))
        assertEquals(100, score(cleanPushUp.copy(hipAngle = null)).points)
    }

    @Test
    fun `push-up control is worth 10 points, from 400 to 200 milliseconds`() {
        assertEquals(100, score(cleanPushUp.copy(goingDownMs = 400)).points)
        assertEquals(95, score(cleanPushUp.copy(goingDownMs = 300)).points)
        assertEquals(90, score(cleanPushUp.copy(goingDownMs = 100)).points)
    }

    @Test
    fun `any rep is scored by the rules of its own exercise`() {
        val reps = listOf<Rep>(clean, cleanPushUp.copy(lowestShoulders = 70f))
        assertEquals(listOf(100, 30), reps.map { it.score().points })
    }

    @Test
    fun `there is a tip exactly when the score is below 85`() {
        for (tenths in 600..1_140) {
            val score = score(clean.copy(lowestKneeAngle = tenths / 10f))
            assertEquals(score.points < 85, score.tip != null)
            assertTrue(score.points in 0..100)
        }
    }
}
