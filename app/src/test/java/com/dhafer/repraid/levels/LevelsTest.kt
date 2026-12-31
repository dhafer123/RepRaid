package com.dhafer.repraid.levels

import com.dhafer.repraid.history.FinishedFight
import com.dhafer.repraid.reps.Exercise
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelsTest {

    private fun fight(exercise: Exercise, formScore: Int = 88, reps: Int = 24) = FinishedFight(
        finishedAt = 1_000,
        bossId = "snooze-slime",
        exercise = exercise,
        reps = reps,
        formScore = formScore,
        bestCombo = 7,
    )

    private val squats = fight(Exercise.Squats)
    private val pushUps = fight(Exercise.PushUps)

    @Test
    fun `a new player starts at level 1`() {
        val levels = Levels(emptyList())
        assertEquals(Level(xp = 0), levels.legs)
        assertEquals(Level(xp = 0), levels.arms)
        assertEquals(1, levels.legs.number)
        assertEquals(0, levels.legs.xpInLevel)
        assertEquals(100, levels.legs.xpToNext)
    }

    @Test
    fun `squats raise only the legs`() {
        val levels = Levels(listOf(squats, squats))
        assertEquals(Level(xp = 376), levels[Muscles.Legs])
        assertEquals(Level(xp = 0), levels[Muscles.Arms])
    }

    @Test
    fun `push-ups raise only the arms`() {
        val levels = Levels(listOf(pushUps, pushUps))
        assertEquals(Level(xp = 0), levels[Muscles.Legs])
        assertEquals(Level(xp = 376), levels[Muscles.Arms])
    }

    @Test
    fun `better form is worth more, needing more reps isn't`() {
        assertEquals(197, fight(Exercise.Squats, formScore = 97, reps = 18).xp)
        assertEquals(150, fight(Exercise.Squats, formScore = 50, reps = 60).xp)
    }

    @Test
    fun `each level needs 100 XP more than the one before`() {
        val firstXpOfLevel = mapOf(2 to 100, 3 to 300, 4 to 600, 5 to 1_000, 10 to 4_500)
        for ((number, xp) in firstXpOfLevel) {
            assertEquals(number - 1, Level(xp - 1).number)
            assertEquals(number, Level(xp).number)
            assertEquals(0, Level(xp).xpInLevel)
            assertEquals(number * 100, Level(xp).xpToNext)
        }
        assertEquals(160, Level(760).xpInLevel)
        assertEquals(400, Level(760).xpToNext)
    }

    @Test
    fun `the gain of a fight is what it adds to the levels`() {
        val before = Levels(listOf(squats, pushUps, squats, squats)) // Legs 564, arms 188.
        val legs = before.gainFrom(squats)
        assertEquals(LevelGain(Muscles.Legs, xp = 188, before = Level(564)), legs)
        assertEquals(Levels(listOf(squats, pushUps, squats, squats, squats)).legs, legs.after)
        assertTrue(legs.isLevelUp) // From 3 to 4.

        val arms = before.gainFrom(fight(Exercise.PushUps, formScore = 11)) // One short of level 3.
        assertEquals(Level(299), arms.after)
        assertFalse(arms.isLevelUp)
    }
}
