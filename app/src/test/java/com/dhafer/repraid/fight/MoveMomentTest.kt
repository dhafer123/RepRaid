package com.dhafer.repraid.fight

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoveMomentTest {

    private val moments = (0 until MOVE_END_MS).map { moveMoment(it)!! }

    @Test
    fun `the boss winds up, jumps at the hero and goes back home`() {
        assertEquals(listOf(false, true), moments.map { it.hasLanded }.distinct())
        assertEquals(0f, moments.first().lunge, 0.01f)
        assertTrue(moments.filter { !it.hasLanded }.zipWithNext().all { (a, b) -> a.lunge <= b.lunge })
        assertEquals(1f, moments[MOVE_LANDS_MS].lunge)
        assertEquals(0f, moments.last().lunge, 0.02f)
    }

    @Test
    fun `the hero is thrown up and back only once the blow is there, and lands again`() {
        for (moment in moments.filter { !it.hasLanded }) assertEquals(0, moment.hop + moment.push)
        assertTrue(moments[MOVE_LANDS_MS].hop > 0)
        assertEquals(0, moments.last().hop + moments.last().push)
    }

    @Test
    fun `before and after a move there is nothing`() {
        assertNull(moveMoment(-1))
        assertNull(moveMoment(MOVE_END_MS))
        assertFalse(moveMoment(0)!!.hasLanded)
    }
}
