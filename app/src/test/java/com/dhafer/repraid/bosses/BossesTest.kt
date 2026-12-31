package com.dhafer.repraid.bosses

import com.dhafer.repraid.R
import com.dhafer.repraid.fight.Boss
import com.dhafer.repraid.fight.SnoozeSlimeSprites
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class BossesTest {

    @Test
    fun `all three bosses are ready to fight, and Kettle King is the last one`() {
        assertEquals(
            listOf(R.string.boss_snooze_slime, R.string.boss_couch_golem, R.string.boss_kettle_king),
            AllBosses.map { it.name },
        )
        assertEquals(listOf(SnoozeSlimeOpponent, CouchGolemOpponent, KettleKingOpponent), AllBosses)
    }

    @Test
    fun `each opponent has its own id`() {
        val ids = AllBosses.filterIsInstance<Opponent>().map { it.id }
        assertEquals(ids, ids.distinct())
    }

    @Test
    fun `each move of a boss has its pictures`() {
        for (opponent in AllBosses.filterIsInstance<Opponent>()) {
            assertEquals(opponent.id, opponent.boss.moves, opponent.sprites.moves.keys)
        }
    }

    @Test
    fun `an opponent is found by its id, and an unknown id gives the first one`() {
        val second = Opponent("second", Boss(health = 700), SnoozeSlimeSprites)
        val bosses = AllBosses + second
        assertSame(second, bosses.opponent("second"))
        assertSame(SnoozeSlimeOpponent, bosses.opponent("snooze-slime"))
        assertSame(CouchGolemOpponent, bosses.opponent("couch-golem"))
        assertSame(KettleKingOpponent, bosses.opponent("kettle-king"))
        assertSame(SnoozeSlimeOpponent, bosses.opponent("gone in an update"))
        assertSame(SnoozeSlimeOpponent, bosses.opponent())
    }
}
