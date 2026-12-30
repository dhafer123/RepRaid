package com.dhafer.repraid.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EntranceTest {

    private var progress = 0f
    private val entrance = Entrance(lines = { progress })

    @Test
    fun `nothing is there at the start, and everything at the end`() {
        for (index in 0..9) {
            progress = 0f
            assertEquals(0f, entrance.line(index), 0f)
            assertEquals(0f, entrance.thing(index), 0f)
            progress = 1f
            assertEquals(1f, entrance.line(index), 0f)
            assertEquals(1f, entrance.thing(index), 0f)
        }
    }

    @Test
    fun `the lines come one after the other, and the things follow`() {
        progress = 0.1f
        assertTrue(entrance.line(0) > entrance.line(1))
        assertTrue(entrance.line(1) > 0f)
        assertEquals(0f, entrance.thing(0), 0f)

        progress = 0.4f
        assertTrue(entrance.line(0) > entrance.thing(0))
        assertTrue(entrance.thing(0) > entrance.thing(1))
    }

    @Test
    fun `it is done once everything is in its place`() {
        progress = 0.99f
        assertFalse(entrance.isDone)
        progress = 1f
        assertTrue(Entrance(lines = { progress }).isDone)
    }

    @Test
    fun `a screen inside another one waits for both`() {
        val outer = Entrance(lines = { 0.1f })
        assertEquals(outer.line(0), Entrance.Done.within(outer).line(0), 0f)
        assertEquals(outer.line(0), outer.within(Entrance.Done).line(0), 0f)
    }

    @Test
    fun `coming back to a screen, its lines are there and only its things move`() {
        val returning = Entrance(lines = { 1f }, things = { 0f })
        assertEquals(1f, returning.line(5), 0f)
        assertEquals(0f, returning.thing(0), 0f)
        assertFalse(returning.isDone)
    }
}
