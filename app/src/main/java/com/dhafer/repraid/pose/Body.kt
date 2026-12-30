package com.dhafer.repraid.pose

/** The main joints, by their number in [Body.points]. Left and right are the player's own. */
internal const val NOSE = 0
internal const val LEFT_SHOULDER = 11
internal const val RIGHT_SHOULDER = 12
internal const val LEFT_ELBOW = 13
internal const val RIGHT_ELBOW = 14
internal const val LEFT_WRIST = 15
internal const val RIGHT_WRIST = 16
internal const val LEFT_HIP = 23
internal const val RIGHT_HIP = 24
internal const val LEFT_KNEE = 25
internal const val RIGHT_KNEE = 26
internal const val LEFT_ANKLE = 27
internal const val RIGHT_ANKLE = 28

/** Below this the model is mostly guessing where the point is. */
internal const val MIN_VISIBILITY = 0.5f

/**
 * Where the player's body is in one camera picture.
 * [points] always has 33 points, in MediaPipe's order: 0 is the nose, 23 and 24 are the hips.
 * [pictureRatio] is the width of that picture divided by its height.
 */
data class Body(val timeMs: Long, val points: List<BodyPoint>, val pictureRatio: Float) {

    /** True when at least one whole leg can be seen. From the side, one leg hides the other. */
    val legSeen: Boolean
        get() = seen(LEFT_HIP, LEFT_KNEE, LEFT_ANKLE) || seen(RIGHT_HIP, RIGHT_KNEE, RIGHT_ANKLE)

    /** True when at least one whole arm can be seen. */
    val armSeen: Boolean
        get() = seen(LEFT_SHOULDER, LEFT_ELBOW, LEFT_WRIST) || seen(RIGHT_SHOULDER, RIGHT_ELBOW, RIGHT_WRIST)

    internal fun seen(vararg joints: Int) = joints.all { points[it].visibility >= MIN_VISIBILITY }
}

/** One spot on the body, known in two ways: in the picture, and in the room. */
data class BodyPoint(
    /** Place in the picture: 0 is the left or top edge, 1 is the right or bottom edge. */
    val pictureX: Float,
    val pictureY: Float,
    /** Place in the room in meters, measured from the middle of the hips. Y points down. */
    val x: Float,
    val y: Float,
    val z: Float,
    /** How sure the model is that the point can be seen, from 0 to 1. */
    val visibility: Float,
)
