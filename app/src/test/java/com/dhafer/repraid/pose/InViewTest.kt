package com.dhafer.repraid.pose

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InViewTest {

    private val standing = standingBody()

    private fun Body.with(joint: Int, change: (BodyPoint) -> BodyPoint) =
        copy(points = points.toMutableList().also { it[joint] = change(it[joint]) })

    @Test
    fun `a standing player is in view`() {
        assertNull(standing.viewProblem)
    }

    @Test
    fun `an empty picture has nobody`() {
        val nobody: Body? = null
        assertEquals(ViewProblem.Nobody, nobody.viewProblem)
    }

    @Test
    fun `feet or head cut off means too close`() {
        assertEquals(ViewProblem.TooClose, standing.with(LEFT_ANKLE) { it.copy(pictureY = 1.05f) }.viewProblem)
        assertEquals(ViewProblem.TooClose, standing.with(NOSE) { it.copy(pictureY = 0.02f) }.viewProblem)
    }

    @Test
    fun `a body wider than the screen is too close, not to the side`() {
        val wide = standing
            .with(LEFT_SHOULDER) { it.copy(pictureX = 0.92f) }
            .with(RIGHT_SHOULDER) { it.copy(pictureX = 0.06f) }
        assertEquals(ViewProblem.TooClose, wide.viewProblem)
    }

    @Test
    fun `a shoulder off the screen means to the side`() {
        assertEquals(ViewProblem.ToTheSide, standing.with(LEFT_SHOULDER) { it.copy(pictureX = 0.85f) }.viewProblem)
        assertEquals(ViewProblem.ToTheSide, standing.with(RIGHT_SHOULDER) { it.copy(pictureX = 0.15f) }.viewProblem)
    }

    @Test
    fun `toes below the picture are fine`() {
        val leftToes = 31
        assertNull(standing.with(leftToes) { it.copy(pictureY = 1.05f, visibility = 0.2f) }.viewProblem)
    }

    @Test
    fun `one hidden leg is fine, two aren't`() {
        val oneHidden = standing.with(LEFT_KNEE) { it.copy(visibility = 0.2f) }
        assertNull(oneHidden.viewProblem)
        assertEquals(ViewProblem.Hidden, oneHidden.with(RIGHT_ANKLE) { it.copy(visibility = 0.2f) }.viewProblem)
    }
}
