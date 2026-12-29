package com.dhafer.repraid.pose

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class JointAngleTest {

    private fun at(x: Float, y: Float, z: Float) = BodyPoint(0f, 0f, x, y, z, visibility = 1f)

    @Test
    fun `straight, square and folded`() {
        val joint = at(0f, 0f, 0f)
        val above = at(0f, -0.4f, 0f)
        assertEquals(180f, jointAngle(above, joint, at(0f, 0.3f, 0f)), 0.1f)
        assertEquals(90f, jointAngle(above, joint, at(0.3f, 0f, 0f)), 0.1f)
        assertEquals(0f, jointAngle(above, joint, at(0f, -0.3f, 0f)), 0.1f)
    }

    @Test
    fun `a knee that bends toward the camera counts too`() {
        val angle = jointAngle(at(0f, 0f, -0.4f), at(0f, 0f, 0f), at(0f, 0.4f, 0f))
        assertEquals(90f, angle, 0.1f)
    }

    @Test
    fun `the straighter knee is used`() {
        assertEquals(160f, bodyWithKnees(left = 80f, right = 160f).kneeAngle!!, 0.1f)
        assertEquals(160f, bodyWithKnees(left = 160f, right = 80f).kneeAngle!!, 0.1f)
    }

    @Test
    fun `a hidden leg is ignored`() {
        val rightHidden = bodyWithKnees(left = 80f, right = 160f, rightVisibility = 0.4f)
        assertEquals(80f, rightHidden.kneeAngle!!, 0.1f)

        val bothHidden = bodyWithKnees(left = 80f, right = 160f, leftVisibility = 0.4f, rightVisibility = 0.4f)
        assertNull(bothHidden.kneeAngle)
    }
}
