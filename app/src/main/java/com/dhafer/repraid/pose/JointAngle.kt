package com.dhafer.repraid.pose

import kotlin.math.acos
import kotlin.math.sqrt

/** The angle at [joint] between its two neighbors, in degrees: 180 is straight. Uses the places in the room. */
fun jointAngle(from: BodyPoint, joint: BodyPoint, to: BodyPoint): Float {
    val ax = from.x - joint.x
    val ay = from.y - joint.y
    val az = from.z - joint.z
    val bx = to.x - joint.x
    val by = to.y - joint.y
    val bz = to.z - joint.z
    val lengths = sqrt(ax * ax + ay * ay + az * az) * sqrt(bx * bx + by * by + bz * bz)
    // Rounding can end just above 1, where acos has no answer.
    val cosine = ((ax * bx + ay * by + az * bz) / lengths).coerceIn(-1f, 1f)
    return Math.toDegrees(acos(cosine).toDouble()).toFloat()
}

/**
 * The angle of the straighter knee, or null when no whole leg can be seen.
 * A squat bends both knees, so lifting one leg to take a step changes nothing here.
 */
val Body.kneeAngle: Float?
    get() = listOfNotNull(
        angleIfSeen(LEFT_HIP, LEFT_KNEE, LEFT_ANKLE),
        angleIfSeen(RIGHT_HIP, RIGHT_KNEE, RIGHT_ANKLE),
    ).maxOrNull()

private fun Body.angleIfSeen(from: Int, joint: Int, to: Int): Float? =
    if (seen(from, joint, to)) jointAngle(points[from], points[joint], points[to]) else null
