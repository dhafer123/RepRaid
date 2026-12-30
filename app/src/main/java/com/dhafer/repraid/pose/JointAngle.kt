package com.dhafer.repraid.pose

import kotlin.math.acos
import kotlin.math.sqrt

/** The way from one spot in the room to another. */
data class Direction(val x: Float, val y: Float, val z: Float) {

    operator fun plus(other: Direction) = Direction(x + other.x, y + other.y, z + other.z)

    /** The angle between two directions, in degrees: 0 is the same way, 180 the opposite way. */
    fun angleTo(other: Direction): Float {
        // Rounding can end just above 1, where acos has no answer.
        val cosine = ((x * other.x + y * other.y + z * other.z) / (length * other.length)).coerceIn(-1f, 1f)
        return Math.toDegrees(acos(cosine).toDouble()).toFloat()
    }

    private val length get() = sqrt(x * x + y * y + z * z)
}

internal fun BodyPoint.directionTo(other: BodyPoint) = Direction(other.x - x, other.y - y, other.z - z)

/** The angle at [joint] between its two neighbors, in degrees: 180 is straight. Uses the places in the room. */
fun jointAngle(from: BodyPoint, joint: BodyPoint, to: BodyPoint): Float =
    joint.directionTo(from).angleTo(joint.directionTo(to))

/**
 * The angle of the straighter knee, or null when no whole leg can be seen.
 * A squat bends both knees, so lifting one leg to take a step changes nothing here.
 */
val Body.kneeAngle: Float?
    get() = listOfNotNull(
        angleIfSeen(LEFT_HIP, LEFT_KNEE, LEFT_ANKLE),
        angleIfSeen(RIGHT_HIP, RIGHT_KNEE, RIGHT_ANKLE),
    ).maxOrNull()

internal fun Body.angleIfSeen(from: Int, joint: Int, to: Int): Float? =
    if (seen(from, joint, to)) jointAngle(points[from], points[joint], points[to]) else null

/**
 * The way the upper body points, from the hips up to the shoulders, or null when neither side can be seen.
 * It always uses both sides, so it doesn't jump when one arm hides a shoulder for a moment.
 */
val Body.trunk: Direction?
    get() = if (seen(LEFT_SHOULDER, LEFT_HIP) || seen(RIGHT_SHOULDER, RIGHT_HIP)) guessedTrunk else null

/** Like [trunk], but also when the model only guesses where the hips are. */
internal val Body.guessedTrunk: Direction
    get() = points[LEFT_HIP].directionTo(points[LEFT_SHOULDER]) + points[RIGHT_HIP].directionTo(points[RIGHT_SHOULDER])
