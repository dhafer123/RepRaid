package com.dhafer.repraid.pose

import android.content.Context
import com.dhafer.repraid.camera.CameraFrame
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.components.containers.Landmark
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker.PoseLandmarkerOptions

/** Finds the player's body in camera pictures. An interface, so tests can use a fake one. */
interface BodyTracker : AutoCloseable {
    /** The body in [frame], or null when there is nobody. Slow, so never call it on the main thread. */
    fun track(frame: CameraFrame): Body?
}

/** Google's pose model. It is inside the app and runs on the phone, so it needs no internet. */
class MediaPipeBodyTracker(context: Context) : BodyTracker {

    private val landmarker = PoseLandmarker.createFromOptions(
        context,
        PoseLandmarkerOptions.builder()
            .setBaseOptions(BaseOptions.builder().setModelAssetPath(MODEL).build())
            .setRunningMode(RunningMode.VIDEO) // Follows the body from one picture to the next.
            .setNumPoses(1)
            .build(),
    )

    override fun track(frame: CameraFrame): Body? {
        val image = BitmapImageBuilder(frame.picture).build()
        val result = landmarker.detectForVideo(image, frame.timeMs)
        // One list of points per person. The app only looks for one.
        val inPicture = result.landmarks().firstOrNull() ?: return null
        val inRoom = result.worldLandmarks().firstOrNull() ?: return null
        return bodyOf(frame.timeMs, frame.ratio, inPicture, inRoom)
    }

    override fun close() = landmarker.close()

    private companion object {
        /** The full model. On a Samsung A16 it needs 45 ms per picture, against 38 ms for the lite one. */
        const val MODEL = "pose_landmarker_full.task"
    }
}

/** Joins MediaPipe's two lists, which describe the same points in the same order. */
internal fun bodyOf(
    timeMs: Long,
    pictureRatio: Float,
    inPicture: List<NormalizedLandmark>,
    inRoom: List<Landmark>,
) =
    Body(
        timeMs = timeMs,
        points = inPicture.zip(inRoom) { picture, room ->
            BodyPoint(
                pictureX = picture.x(),
                pictureY = picture.y(),
                x = room.x(),
                y = room.y(),
                z = room.z(),
                visibility = picture.visibility().orElse(0f),
            )
        },
        pictureRatio = pictureRatio,
    )
