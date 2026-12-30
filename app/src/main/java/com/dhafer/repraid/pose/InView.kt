package com.dhafer.repraid.pose

/** Why the camera can't see the whole player. */
enum class ViewProblem {
    /** There is no person in the picture. */
    Nobody,

    /** The head or the feet are cut off. */
    TooClose,

    /** Part of the body is at the side of the picture, where tall screens don't show it. */
    ToTheSide,

    /** The player isn't in a push-up with straight arms. Squats don't have this one. */
    NotInPushUp,

    /** The body is in the picture, but something covers it or it is too dark. */
    Hidden,
}

private val HeadToAnkles = listOf(
    NOSE,
    LEFT_SHOULDER, RIGHT_SHOULDER,
    LEFT_HIP, RIGHT_HIP,
    LEFT_KNEE, RIGHT_KNEE,
    LEFT_ANKLE, RIGHT_ANKLE,
)

/** The nose has to be at least this far from the top edge, so the hair fits in too. */
private const val HEAD_ROOM = 0.05f

/** A tall phone cuts about 0.2 off each side of the camera picture. */
private val ShownSides = 0.2f..0.8f

/**
 * What keeps the player from being seen from head to ankles, or null when nothing does.
 *
 * Toes don't count: at 2 meters they are often just below the picture, and squats are counted fine.
 * Every joint needs a place inside the picture, but only one side of the body has to be clearly
 * visible, because a player who stands diagonally hides a part of the other side.
 */
val Body?.viewProblem: ViewProblem?
    get() {
        if (this == null) return ViewProblem.Nobody
        val joints = HeadToAnkles.map { points[it] }
        val offLeft = joints.any { it.pictureX < ShownSides.start }
        val offRight = joints.any { it.pictureX > ShownSides.endInclusive }
        return when {
            points[NOSE].pictureY < HEAD_ROOM || joints.any { it.pictureY > 1f } -> ViewProblem.TooClose
            offLeft && offRight -> ViewProblem.TooClose
            offLeft || offRight -> ViewProblem.ToTheSide
            !oneSideSeen -> ViewProblem.Hidden
            else -> null
        }
    }

private val ShouldersToHips = listOf(
    LEFT_SHOULDER, RIGHT_SHOULDER,
    LEFT_ELBOW, RIGHT_ELBOW,
    LEFT_WRIST, RIGHT_WRIST,
    LEFT_HIP, RIGHT_HIP,
)

/**
 * The same for push-ups: what keeps the player from starting them, or null when nothing does.
 *
 * A lying body is too wide for a tall screen, so here it may use the whole camera picture, also the
 * sides that the screen cuts off. The legs don't matter: seen from the front, the body hides them.
 */
val Body?.pushUpProblem: ViewProblem?
    get() {
        if (this == null) return ViewProblem.Nobody
        // First, because moving back doesn't help somebody who is still standing.
        if (!inPushUpPosition) return ViewProblem.NotInPushUp
        val joints = ShouldersToHips.map { points[it] }
        val offLeft = joints.any { it.pictureX < 0f }
        val offRight = joints.any { it.pictureX > 1f }
        return when {
            joints.any { it.pictureY !in 0f..1f } -> ViewProblem.TooClose
            offLeft && offRight -> ViewProblem.TooClose
            offLeft || offRight -> ViewProblem.ToTheSide
            !armSeen -> ViewProblem.Hidden
            !armsStraight -> ViewProblem.NotInPushUp
            else -> null
        }
    }

private val Body.oneSideSeen: Boolean
    get() = seen(LEFT_SHOULDER, LEFT_HIP, LEFT_KNEE, LEFT_ANKLE) ||
        seen(RIGHT_SHOULDER, RIGHT_HIP, RIGHT_KNEE, RIGHT_ANKLE)
