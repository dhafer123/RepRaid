package com.dhafer.repraid.pose

/**
 * Where the player's body is in one camera picture.
 * [points] always has 33 points, in MediaPipe's order: 0 is the nose, 23 and 24 are the hips.
 * [pictureRatio] is the width of that picture divided by its height.
 */
data class Body(val timeMs: Long, val points: List<BodyPoint>, val pictureRatio: Float)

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
