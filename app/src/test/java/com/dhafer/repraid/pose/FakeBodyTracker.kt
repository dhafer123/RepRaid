package com.dhafer.repraid.pose

import com.dhafer.repraid.camera.CameraFrame
import com.google.mediapipe.framework.MediaPipeException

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
        return if (somebodyInView) Body(frame.timeMs, points = emptyList()) else null
    }

    override fun close() {
        isClosed = true
    }
}
