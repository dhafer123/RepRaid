package com.dhafer.repraid.pose

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PushUpPositionTest {

    private fun Body.hide(vararg joints: Int) = with(*joints) { it.copy(visibility = 0.1f) }

    @Test
    fun `a push-up is a push-up with straight and with bent arms`() {
        assertTrue(pushUpBody().inPushUpPosition)
        assertTrue(pushUpBody(height = 0.4f).inPushUpPosition)
        assertTrue(pushUpBody(hips = 130f).inPushUpPosition) // Bad form, but still one.
    }

    @Test
    fun `standing, kneeling and squatting aren't push-ups`() {
        assertFalse(bodyWithKnees(155f, 155f).inPushUpPosition)
        assertFalse(bodyWithKnees(60f, 60f, lean = 40f).inPushUpPosition)
        assertFalse(pushUpBody(hips = 80f).inPushUpPosition) // On hands and knees.
        assertFalse(pushUpBody(upright = 80f).inPushUpPosition)
    }

    @Test
    fun `seen from the front, hidden hips are fine but not measured`() {
        val fromTheFront = pushUpBody().hide(LEFT_HIP, RIGHT_HIP, LEFT_KNEE, RIGHT_KNEE)
        assertTrue(fromTheFront.inPushUpPosition)
        assertNull(fromTheFront.hipAngle)
        assertNull(fromTheFront.pushUpProblem)
    }

    @Test
    fun `the hips are measured from one side too`() {
        assertEquals(150f, pushUpBody(hips = 150f).hipAngle!!, 0.5f)
        assertEquals(150f, pushUpBody(hips = 150f).hide(LEFT_HIP).hipAngle!!, 0.5f)
    }

    @Test
    fun `the shoulder height ignores a lifted and a hidden hand`() {
        val high = pushUpBody().shoulderHeight!!
        assertEquals(0.2f, high, 0.001f)
        assertEquals(high, pushUpBody().with(LEFT_WRIST) { it.copy(pictureY = 0.55f) }.shoulderHeight!!, 0.001f)
        assertEquals(high, pushUpBody().hide(LEFT_WRIST).shoulderHeight!!, 0.001f)
        assertNull(pushUpBody().hide(LEFT_WRIST, RIGHT_WRIST).shoulderHeight)
    }

    @Test
    fun `it says why a push-up can't start`() {
        val nobody: Body? = null
        val ready = pushUpBody()
        assertNull(ready.pushUpProblem)
        assertEquals(ViewProblem.Nobody, nobody.pushUpProblem)
        assertEquals(ViewProblem.NotInPushUp, standingBody().pushUpProblem)
        assertEquals(ViewProblem.NotInPushUp, pushUpBody(height = 0.5f).pushUpProblem)
        assertEquals(ViewProblem.TooClose, ready.with(LEFT_WRIST) { it.copy(pictureY = 1.1f) }.pushUpProblem)
        assertEquals(ViewProblem.ToTheSide, ready.with(LEFT_WRIST) { it.copy(pictureX = -0.1f) }.pushUpProblem)
        val wide = ready.with(LEFT_WRIST) { it.copy(pictureX = -0.1f) }.with(LEFT_HIP) { it.copy(pictureX = 1.1f) }
        assertEquals(ViewProblem.TooClose, wide.pushUpProblem)
        assertEquals(ViewProblem.Hidden, ready.hide(LEFT_ELBOW, RIGHT_ELBOW).pushUpProblem)
    }

    @Test
    fun `it may use the sides that the screen cuts off, and the feet don't matter`() {
        val wide = pushUpBody()
            .with(LEFT_WRIST, RIGHT_WRIST) { it.copy(pictureX = 0.05f) }
            .with(LEFT_ANKLE, RIGHT_ANKLE) { it.copy(pictureX = 1.2f, visibility = 0.1f) }
        assertNull(wide.pushUpProblem)
    }
}
