package com.dhafer.repraid.pose

import com.dhafer.repraid.camera.CameraFrame
import com.google.mediapipe.framework.MediaPipeException

/** A body with all 33 points in the same place in the picture. */
fun bodyAt(timeMs: Long = 0, pictureX: Float = 0.5f, pictureY: Float = 0.5f, visibility: Float = 1f) =
    Body(
        timeMs = timeMs,
        points = List(33) { BodyPoint(pictureX, pictureY, 0f, 0f, 0f, visibility) },
        pictureRatio = 0.75f,
    )

/** A tracker the tests control. It never looks at the picture. */
class FakeBodyTracker : BodyTracker {
    @Volatile
    var somebodyInView = false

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
        return if (somebodyInView) bodyAt(frame.timeMs) else null
    }

    override fun close() {
        isClosed = true
    }
}
