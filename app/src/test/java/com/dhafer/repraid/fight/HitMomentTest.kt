package com.dhafer.repraid.fight

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HitMomentTest {

    private fun moments(strength: HitStrength) = (0..HIT_END_MS).map { hitMoment(it, strength) }

    @Test
    fun `the hero runs to the boss, punches and goes back home`() {
        val moments = moments(HitStrength.Critical)
        assertEquals(listOf(0, 1, 2, 3, null), moments.map { it.attackFrame }.distinct())
        assertEquals(0f, moments.first().dash)
        assertTrue(moments.filter { it.attackFrame == 3 }.all { it.dash == 1f })
        assertEquals(0f, moments.last().dash)
    }

    @Test
    fun `the hero never jumps on the way`() {
        // The phone shows a new picture every 16 ms. The longest way is about 50 art pixels.
        moments(HitStrength.Critical).windowed(17).forEach {
            assertEquals(it.first().dash, it.last().dash, 0.18f)
        }
    }

    @Test
    fun `the boss is hurt only once the punch is there`() {
        for (strength in HitStrength.entries) {
            for (moment in moments(strength).filter { !it.hasLanded }) {
                assertFalse(moment.isBossHurt)
                assertFalse(moment.isFlashing)
                assertEquals(0, moment.push)
            }
            assertTrue(moments(strength).first { it.hasLanded }.isBossHurt)
        }
    }

    @Test
    fun `better form throws the boss back farther, and only a weak hit doesn't flash`() {
        assertEquals(listOf(3, 6, 13), HitStrength.entries.map { strength -> moments(strength).maxOf { it.push } })
        assertEquals(
            listOf(false, true, true),
            HitStrength.entries.map { strength -> moments(strength).any { it.isFlashing } },
        )
    }

    @Test
    fun `at the end everything rests`() {
        val end = hitMoment(HIT_END_MS, HitStrength.Critical)
        assertNull(end.attackFrame)
        assertTrue(end.hasLanded)
        assertFalse(end.isBossHurt)
        assertEquals(0, end.push)
    }
}
