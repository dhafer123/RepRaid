package com.dhafer.repraid.fight

import com.dhafer.repraid.reps.FormScore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class FightTest {

    private val clean = score(100)
    private val okay = score(70)
    private val weak = score(30)

    private fun score(points: Int) = FormScore(points, tip = null)

    private fun fight(health: Int = 1_000) = Fight(Boss(health))

    /** The fight after these reps, one after the other. */
    private fun Fight.after(vararg scores: FormScore): Fight = scores.fold(this, Fight::hit)

    private fun Fight.after(times: Int, score: FormScore): Fight = after(*Array(times) { score })

    /** The damage of each rep. */
    private fun damages(vararg scores: FormScore): List<Int> =
        scores.asList().runningFold(fight(), Fight::hit).drop(1).map { it.lastHit!!.damage }

    @Test
    fun `a new fight starts with full health and no combo`() {
        val fight = fight(health = 120)
        assertEquals(120, fight.bossHealth)
        assertEquals(0, fight.combo)
        assertEquals(0, fight.bestCombo)
        assertEquals(0, fight.comboBonus)
        assertNull(fight.lastHit)
        assertFalse(fight.isWon)
    }

    @Test
    fun `the score decides how hard a rep hits`() {
        val strengths = listOf(0, 59, 60, 84, 85, 100).associateWith { score(it).hitStrength }
        assertEquals(
            mapOf(
                0 to HitStrength.Weak,
                59 to HitStrength.Weak,
                60 to HitStrength.Normal,
                84 to HitStrength.Normal,
                85 to HitStrength.Critical,
                100 to HitStrength.Critical,
            ),
            strengths,
        )
    }

    @Test
    fun `a critical does twice the damage of a normal hit, and a weak one half`() {
        assertEquals(10, HitStrength.Normal.baseDamage)
        assertEquals(20, HitStrength.Critical.baseDamage)
        assertEquals(5, HitStrength.Weak.baseDamage)
    }

    @Test
    fun `a hit takes its damage off the health of the boss`() {
        val fight = fight(health = 100).hit(okay)
        assertEquals(Hit(damage = 10, HitStrength.Normal), fight.lastHit)
        assertEquals(90, fight.bossHealth)

        val next = fight.hit(weak)
        assertEquals(Hit(damage = 5, HitStrength.Weak), next.lastHit)
        assertEquals(85, next.bossHealth)
    }

    @Test
    fun `each critical in a row adds 10 percent, up to 50`() {
        assertEquals(listOf(22, 24, 26, 28, 30, 30, 30), damages(*Array(7) { clean }))
    }

    @Test
    fun `the combo and its bonus fit together`() {
        val fights = List(7) { clean }.runningFold(fight(), Fight::hit)
        assertEquals(listOf(0, 1, 2, 3, 4, 5, 6, 7), fights.map { it.combo })
        assertEquals(listOf(0, 10, 20, 30, 40, 50, 50, 50), fights.map { it.comboBonus })
    }

    @Test
    fun `a normal or weak hit gets no bonus and ends the combo`() {
        for (other in listOf(okay, weak)) {
            val strength = other.hitStrength
            assertEquals(listOf(22, 24, strength.baseDamage, 22), damages(clean, clean, other, clean))
            assertEquals(0, fight().after(clean, clean, other).combo)
        }
    }

    @Test
    fun `the best combo stays after the combo ends`() {
        val fight = fight().after(clean, clean, clean, okay, clean)
        assertEquals(1, fight.combo)
        assertEquals(3, fight.bestCombo)
        assertEquals(4, fight.after(clean, clean, clean).bestCombo)
    }

    @Test
    fun `the form score is the average of all reps`() {
        assertNull(fight().formScore)
        assertEquals(70, fight().after(okay).formScore)
        assertEquals(67, fight().after(clean, okay, weak).formScore) // 66.7
        assertEquals(83, fight().after(clean, clean, clean, weak).formScore) // 82.5
    }

    @Test
    fun `a rep after winning doesn't change the form score`() {
        val won = fight(health = 20).after(clean)
        assertTrue(won.isWon)
        assertEquals(100, won.after(weak, weak).formScore)
    }

    @Test
    fun `the fight is won when the boss has no health left`() {
        val almost = fight(health = 20).hit(okay)
        assertFalse(almost.isWon)

        val won = almost.hit(okay)
        assertEquals(0, won.bossHealth)
        assertTrue(won.isWon)
    }

    @Test
    fun `health never goes below 0, and the last hit keeps its full damage`() {
        val won = fight(health = 1).hit(clean)
        assertEquals(0, won.bossHealth)
        assertEquals(22, won.lastHit?.damage)
        assertTrue(won.isWon)
    }

    @Test
    fun `reps after winning change nothing`() {
        val won = fight(health = 20).hit(clean)
        assertSame(won, won.hit(clean))
        assertSame(won, won.hit(weak))
    }

    @Test
    fun `a hit leaves the fight before it as it was`() {
        val before = fight(health = 100)
        before.hit(clean)
        assertEquals(fight(health = 100), before)
    }

    @Test
    fun `a boss needs health`() {
        assertThrows(IllegalArgumentException::class.java) { Boss(health = 0) }
    }

    @Test
    fun `18 clean reps in a row beat Snooze Slime`() {
        val almost = Fight(SnoozeSlime).after(17, clean)
        assertFalse(almost.isWon)
        assertTrue(almost.hit(clean).isWon)
    }

    @Test
    fun `26 clean reps in a row beat Couch Golem`() {
        val almost = Fight(CouchGolem).after(25, clean)
        assertFalse(almost.isWon)
        assertTrue(almost.hit(clean).isWon)
    }

    @Test
    fun `34 clean reps in a row beat Kettle King`() {
        val almost = Fight(KettleKing).after(33, clean)
        assertFalse(almost.isWon)
        assertTrue(almost.hit(clean).isWon)
    }

    @Test
    fun `a weak rep is punished, but no other one, and not the last one`() {
        assertEquals(listOf(null, null, BossMove.Punish), listOf(clean, okay, weak).map { Fight(CouchGolem).hit(it).bossMove })
        val punished = Fight(CouchGolem).after(clean, weak)
        assertEquals(750 - 22 - 5, punished.bossHealth)
        assertNull(punished.hit(clean).bossMove)
        assertNull(Fight(CouchGolem, bossHealth = 5).hit(weak).bossMove)
        assertNull(Fight(SnoozeSlime).hit(weak).bossMove)
    }

    @Test
    fun `at half his health Kettle King quakes once, whatever the rep was`() {
        for (score in listOf(clean, okay, weak)) {
            val before = Fight(KettleKing, bossHealth = 504)
            val after = before.hit(score)
            assertEquals(BossMove.Quake, after.bossMove)
            assertEquals(5, after.hardReps)
            assertFalse(after.lastHit!!.isBlocked) // This one came before.
            assertNull(after.hit(clean).bossMove)
        }
        assertNull(Fight(KettleKing, bossHealth = 530).hit(clean).bossMove)
        assertNull(Fight(CouchGolem, bossHealth = 380).hit(clean).bossMove)
    }

    @Test
    fun `hard skin halves everything but critical hits, for 5 reps`() {
        val hard = Fight(KettleKing, bossHealth = 504).hit(okay) // 494 left.
        assertEquals(Hit(5, HitStrength.Normal, isBlocked = true), hard.hit(okay).lastHit)
        assertEquals(Hit(2, HitStrength.Weak, isBlocked = true), hard.hit(weak).lastHit)
        assertEquals(Hit(22, HitStrength.Critical), hard.hit(clean).lastHit)

        val last = hard.after(okay, okay, okay, okay)
        assertEquals(1, last.hardReps)
        assertEquals(5, last.hit(okay).lastHit!!.damage)
        assertEquals(Hit(10, HitStrength.Normal), last.hit(okay).hit(okay).lastHit)
    }

    @Test
    fun `weak reps alone beat Kettle King too`() {
        var fight = Fight(KettleKing)
        var reps = 0
        while (!fight.isWon && reps < 300) fight = fight.hit(weak).also { reps++ }
        assertTrue("${fight.bossHealth} left", fight.isWon)
        assertEquals(203, reps) // 200, and 3 more for the hard skin.
    }

    @Test
    fun `a break gives the boss 20 health, and the combo goes on`() {
        val before = Fight(CouchGolem).after(clean, clean)
        val after = before.rest()
        assertEquals(before.bossHealth + 20, after.bossHealth)
        assertEquals(20, after.healed)
        assertEquals(BossMove.Snack, after.bossMove)
        assertEquals(2, after.combo)
        assertEquals(before.formScore, after.formScore)
        assertNull(after.hit(clean).bossMove)
    }

    @Test
    fun `there is one snack for each break, and none before the first rep or after winning`() {
        val start = Fight(CouchGolem)
        assertSame(start, start.rest())
        val rested = start.after(clean, clean).rest()
        assertSame(rested, rested.rest())
        val won = Fight(CouchGolem, bossHealth = 5).hit(clean)
        assertSame(won, won.rest())
        val slime = Fight(SnoozeSlime).hit(clean)
        assertSame(slime, slime.rest())
    }

    /** Somebody who is tired or a beginner has to get there too. */
    @Test
    fun `a break after every weak rep still wins in the end`() {
        var fight = Fight(CouchGolem)
        repeat(260) {
            val next = fight.hit(weak).rest()
            assertTrue(next.bossHealth < fight.bossHealth)
            fight = next
            if (fight.isWon) return
        }
        assertTrue("${fight.bossHealth} left", fight.isWon)
    }

    /** The numbers of the victory screen in the design: 24 squats and a best combo of 7. */
    @Test
    fun `24 reps beat Snooze Slime when a third of them are only okay`() {
        val almost = Fight(SnoozeSlime)
            .after(7, clean).after(3, okay)
            .after(5, clean).after(3, okay)
            .after(4, clean).hit(okay)
        assertFalse(almost.isWon)

        val won = almost.hit(okay)
        assertTrue(won.isWon)
        assertEquals(7, won.bestCombo)
    }
}
