package com.dhafer.repraid.pose

import com.google.mediapipe.tasks.components.containers.Landmark
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import java.util.Optional
import org.junit.Assert.assertEquals
import org.junit.Test

class BodyTest {

    @Test
    fun `picture and room places of the same point end up together`() {
        val body = bodyOf(
            timeMs = 40,
            pictureRatio = 0.75f,
            inPicture = listOf(
                NormalizedLandmark.create(0.5f, 0.1f, 9f, Optional.of(0.9f), Optional.empty()),
                NormalizedLandmark.create(0.4f, 0.6f, 9f), // The model said nothing about visibility.
            ),
            inRoom = listOf(Landmark.create(0f, -0.6f, 0.1f), Landmark.create(0.1f, 0f, 0.2f)),
        )

        val nose = BodyPoint(0.5f, 0.1f, 0f, -0.6f, 0.1f, visibility = 0.9f)
        val hip = BodyPoint(0.4f, 0.6f, 0.1f, 0f, 0.2f, visibility = 0f)
        assertEquals(Body(40, listOf(nose, hip), pictureRatio = 0.75f), body)
    }
}
