package com.dhafer.repraid.pose

import com.dhafer.repraid.camera.CameraFrame
import com.google.mediapipe.framework.MediaPipeException
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin

/** A body with all 33 points in the same place in the picture. */
fun bodyAt(timeMs: Long = 0, pictureX: Float = 0.5f, pictureY: Float = 0.5f, visibility: Float = 1f) =
    Body(
        timeMs = timeMs,
        points = List(33) { BodyPoint(pictureX, pictureY, 0f, 0f, 0f, visibility) },
        pictureRatio = 0.75f,
    )

/** A player who stands 2 meters away. The places in the picture are from a recorded set. */
fun standingBody(): Body {
    val places = mapOf(
        NOSE to (0.51f to 0.25f),
        LEFT_SHOULDER to (0.62f to 0.34f), RIGHT_SHOULDER to (0.41f to 0.34f),
        LEFT_HIP to (0.58f to 0.58f), RIGHT_HIP to (0.45f to 0.58f),
        LEFT_KNEE to (0.59f to 0.77f), RIGHT_KNEE to (0.46f to 0.77f),
        LEFT_ANKLE to (0.59f to 0.94f), RIGHT_ANKLE to (0.46f to 0.94f),
    )
    val points = bodyAt().points.mapIndexed { number, point ->
        places[number]?.let { (x, y) -> point.copy(pictureX = x, pictureY = y) } ?: point
    }
    return bodyAt().copy(points = points)
}

/**
 * A body whose knees are bent to these angles, in degrees. Only the legs and shoulders have a place in the room.
 * The upper body leans forward by [lean] degrees.
 */
fun bodyWithKnees(
    left: Float,
    right: Float,
    leftVisibility: Float = 1f,
    rightVisibility: Float = 1f,
    lean: Float = 0f,
): Body {
    val points = bodyAt().points.toMutableList()
    fun bend(hip: Int, knee: Int, ankle: Int, degrees: Float, visibility: Float) {
        val radians = Math.toRadians(degrees.toDouble())
        // The knee stays at 0, 0, 0 with the ankle right below it. The hip turns around the knee.
        points[hip] = points[hip].copy(
            y = 0.4f * cos(radians).toFloat(),
            z = 0.4f * sin(radians).toFloat(),
            visibility = visibility,
        )
        points[knee] = points[knee].copy(visibility = visibility)
        points[ankle] = points[ankle].copy(y = 0.4f, visibility = visibility)
    }
    bend(LEFT_HIP, LEFT_KNEE, LEFT_ANKLE, left, leftVisibility)
    bend(RIGHT_HIP, RIGHT_KNEE, RIGHT_ANKLE, right, rightVisibility)
    val leaning = Math.toRadians(lean.toDouble())
    for ((shoulder, hip) in listOf(LEFT_SHOULDER to LEFT_HIP, RIGHT_SHOULDER to RIGHT_HIP)) {
        points[shoulder] = points[shoulder].copy(
            y = points[hip].y - 0.5f * cos(leaning).toFloat(),
            z = points[hip].z - 0.5f * sin(leaning).toFloat(),
        )
    }
    return bodyAt().copy(points = points)
}

/**
 * A player doing push-ups, seen from the side.
 * [height] is how high the shoulders are: 1 is with straight arms, and 0.5 with the elbows bent to 90 degrees.
 * The hips are bent to [hips] degrees, and the upper body is turned up by [upright] degrees.
 */
fun pushUpBody(height: Float = 1f, hips: Float = 175f, upright: Float = 15f): Body {
    val points = bodyAt().points.toMutableList()
    fun put(joints: List<Int>, pictureX: Float, pictureY: Float, x: Float, y: Float) {
        for (joint in joints) points[joint] = points[joint].copy(pictureX = pictureX, pictureY = pictureY, x = x, y = y)
    }
    // The hips are at 0, 0. The shoulders are to the left of them, and the knees to the right.
    val trunk = Math.toRadians(180.0 + upright)
    val thighs = trunk + Math.toRadians(hips.toDouble())
    val shoulderX = 0.5f * cos(trunk).toFloat()
    val shoulderY = 0.5f * sin(trunk).toFloat()
    // The forearms stay upright on the floor, and the upper arms turn around the elbows.
    val upperArm = asin((2 * height - 1).coerceIn(-1f, 1f))
    put(listOf(LEFT_HIP, RIGHT_HIP), 0.55f, 0.7f, 0f, 0f)
    put(listOf(LEFT_KNEE, RIGHT_KNEE), 0.75f, 0.75f, 0.4f * cos(thighs).toFloat(), 0.4f * sin(thighs).toFloat())
    put(listOf(LEFT_SHOULDER, RIGHT_SHOULDER), 0.3f, 0.8f - 0.2f * height, shoulderX, shoulderY)
    val elbowX = shoulderX + 0.3f * cos(upperArm)
    val elbowY = shoulderY + 0.3f * sin(upperArm)
    put(listOf(LEFT_ELBOW, RIGHT_ELBOW), 0.35f, 0.7f, elbowX, elbowY)
    put(listOf(LEFT_WRIST, RIGHT_WRIST), 0.35f, 0.8f, elbowX, elbowY + 0.3f)
    return bodyAt().copy(points = points)
}

/** The same body with some joints changed. */
fun Body.with(vararg joints: Int, change: (BodyPoint) -> BodyPoint) =
    copy(points = points.mapIndexed { number, point -> if (number in joints) change(point) else point })

/** A tracker the tests control. It never looks at the picture. */
class FakeBodyTracker : BodyTracker {
    @Volatile
    var somebodyInView = false

    /** Who is in the picture taken at a time. Set it to play a workout. */
    @Volatile
    var bodyIn: (timeMs: Long) -> Body? = { timeMs -> if (somebodyInView) bodyAt(timeMs) else null }

    @Volatile
    var broken = false

    @Volatile
    var isClosed = false
        private set

    /** The times of the pictures it was asked to look at. */
    val seen = mutableListOf<Long>()

    override fun track(frame: CameraFrame): Body? {
        seen += frame.timeMs
        check(!isClosed) { "Used after it was closed" }
        if (broken) throw MediaPipeException(MediaPipeException.StatusCode.INTERNAL, "broken")
        return bodyIn(frame.timeMs)
    }

    override fun close() {
        isClosed = true
    }
}
