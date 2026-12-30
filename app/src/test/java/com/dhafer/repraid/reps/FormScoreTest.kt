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
    fun `body position is worth 20 points, from 30 to 55 degrees`() {
        assertEquals(100, score(clean.copy(extraLean = 30f)).points)
        assertEquals(90, score(clean.copy(extraLean = 42.5f)).points)
        assertEquals(FormScore(80, FormTip.ChestUp), score(clean.copy(extraLean = 55f)))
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
        assertEquals(FormTip.SlowDown, score(Squat(lowestKneeAngle = 70f, extraLean = 40f, goingDownMs = 200)).tip)
    }

    @Test
    fun `everything wrong is 0, and still one tip`() {
        assertEquals(FormScore(0, FormTip.GoLower), score(Squat(110f, extraLean = 70f, goingDownMs = 100)))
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
