package com.dhafer.repraid.pose

/** Straight up in the picture, because y points down. */
private val Up = Direction(0f, -1f, 0f)

/** The upper body of a standing player leans up to about 40 degrees, and in a push-up it is at 60 to 100. */
private const val LYING_DEGREES = 45f

/** On hands and knees, the hips are bent to about 80 degrees. */
private const val BENT_HIPS_DEGREES = 100f

/** Straight arms are often seen as 140 to 150 degrees, so this is a bit less. */
private const val STRAIGHT_ARM_DEGREES = 130f

/**
 * True when the player lies on the hands with the body more or less in one line, with straight or bent arms.
 * False for standing, sitting, and resting on hands and knees. The hands do a lot then, and none of it counts.
 */
val Body.inPushUpPosition: Boolean
    // Also with hidden hips: seen from the front they often are, and the guess is good enough for this.
    get() = guessedTrunk.angleTo(Up) >= LYING_DEGREES && guessedHipAngle >= BENT_HIPS_DEGREES

/** The angle between the upper body and the thighs: 180 is one straight line. Null when both sides are hidden. */
val Body.hipAngle: Float?
    get() = if (seen(LEFT_SHOULDER, LEFT_HIP, LEFT_KNEE) || seen(RIGHT_SHOULDER, RIGHT_HIP, RIGHT_KNEE)) {
        guessedHipAngle
    } else {
        null
    }

private val Body.guessedHipAngle: Float
    get() {
        val thighs = points[LEFT_HIP].directionTo(points[LEFT_KNEE]) + points[RIGHT_HIP].directionTo(points[RIGHT_KNEE])
        return guessedTrunk.angleTo(thighs)
    }

/** True when no arm that can be seen is clearly bent. */
val Body.armsStraight: Boolean
    get() = listOfNotNull(
        angleIfSeen(LEFT_SHOULDER, LEFT_ELBOW, LEFT_WRIST),
        angleIfSeen(RIGHT_SHOULDER, RIGHT_ELBOW, RIGHT_WRIST),
    ).all { it >= STRAIGHT_ARM_DEGREES }

/**
 * How far the shoulder is above the hand, as a part of the height of the picture. Null when no arm can be seen.
 * It uses the arm where that is more, so lifting one hand off the floor changes nothing.
 *
 * This says how deep a push-up is. The angle of the elbow says it too, but from the side the
 * model often doesn't see it bend.
 */
val Body.shoulderHeight: Float?
    get() = listOfNotNull(
        heightIfSeen(LEFT_SHOULDER, LEFT_WRIST),
        heightIfSeen(RIGHT_SHOULDER, RIGHT_WRIST),
    ).maxOrNull()

private fun Body.heightIfSeen(shoulder: Int, wrist: Int): Float? =
    if (seen(shoulder, wrist)) points[wrist].pictureY - points[shoulder].pictureY else null
