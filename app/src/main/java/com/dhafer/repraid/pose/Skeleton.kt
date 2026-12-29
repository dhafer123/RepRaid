package com.dhafer.repraid.pose

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dhafer.repraid.ui.theme.Ink
import com.dhafer.repraid.ui.theme.LocalHeroColors
import com.dhafer.repraid.ui.theme.Muted
import com.dhafer.repraid.ui.theme.Paper
import com.dhafer.repraid.ui.theme.RepRaidTheme
import kotlin.math.max

/** The joints that are drawn, by their number in [Body.points]. Left and right are the player's own. */
private const val LEFT_SHOULDER = 11
private const val RIGHT_SHOULDER = 12
private const val LEFT_ELBOW = 13
private const val RIGHT_ELBOW = 14
private const val LEFT_WRIST = 15
private const val RIGHT_WRIST = 16
private const val LEFT_HIP = 23
private const val RIGHT_HIP = 24
private const val LEFT_KNEE = 25
private const val RIGHT_KNEE = 26
private const val LEFT_ANKLE = 27
private const val RIGHT_ANKLE = 28

/** Which joints are connected by a line. */
private val Bones = listOf(
    LEFT_SHOULDER to RIGHT_SHOULDER,
    LEFT_SHOULDER to LEFT_ELBOW,
    LEFT_ELBOW to LEFT_WRIST,
    RIGHT_SHOULDER to RIGHT_ELBOW,
    RIGHT_ELBOW to RIGHT_WRIST,
    LEFT_SHOULDER to LEFT_HIP,
    RIGHT_SHOULDER to RIGHT_HIP,
    LEFT_HIP to RIGHT_HIP,
    LEFT_HIP to LEFT_KNEE,
    LEFT_KNEE to LEFT_ANKLE,
    RIGHT_HIP to RIGHT_KNEE,
    RIGHT_KNEE to RIGHT_ANKLE,
)

private val Joints = Bones.flatMap { (from, to) -> listOf(from, to) }.distinct()

/** Below this the model is mostly guessing, so the joint isn't drawn. */
private const val MIN_VISIBILITY = 0.5f

/** The player's skeleton. Put it exactly on top of the camera picture. */
@Composable
fun Skeleton(body: Body, modifier: Modifier = Modifier) {
    val jointColor = LocalHeroColors.current.light

    Canvas(modifier.fillMaxSize()) {
        // Only the joints that can be seen, each with its place on the screen.
        val places = Joints
            .filter { body.points[it].visibility >= MIN_VISIBILITY }
            .associateWith { placeOnScreen(body.points[it], body.pictureRatio, size) }
        val lines = Bones.mapNotNull { (from, to) ->
            val start = places[from] ?: return@mapNotNull null
            val end = places[to] ?: return@mapNotNull null
            start to end
        }

        // All outlines first, so no outline covers another bone.
        lines.forEach { (start, end) -> drawLine(Ink, start, end, 10.dp.toPx(), StrokeCap.Round) }
        lines.forEach { (start, end) -> drawLine(Paper, start, end, 5.dp.toPx(), StrokeCap.Round) }
        places.values.forEach { center ->
            drawCircle(Ink, radius = 9.dp.toPx(), center = center)
            drawCircle(jointColor, radius = 6.5.dp.toPx(), center = center)
        }
    }
}

/**
 * Where [point] is on a screen of size [screen], in pixels.
 *
 * The camera picture is shown like `ContentScale.Crop`: enlarged until it covers the screen, and
 * centered, so its edges are cut off. The points get the same treatment. The screen also works like
 * a mirror while the points don't, so x is flipped.
 */
internal fun placeOnScreen(point: BodyPoint, pictureRatio: Float, screen: Size): Offset {
    val pictureWidth = max(screen.width, screen.height * pictureRatio)
    val pictureHeight = pictureWidth / pictureRatio
    return Offset(
        x = screen.width / 2 + (0.5f - point.pictureX) * pictureWidth,
        y = screen.height / 2 + (point.pictureY - 0.5f) * pictureHeight,
    )
}

@Preview(widthDp = 384, heightDp = 832)
@Composable
private fun SkeletonPreview() {
    val squat = mapOf(
        LEFT_SHOULDER to Offset(0.60f, 0.38f), RIGHT_SHOULDER to Offset(0.42f, 0.37f),
        LEFT_ELBOW to Offset(0.66f, 0.47f), RIGHT_ELBOW to Offset(0.37f, 0.47f),
        LEFT_WRIST to Offset(0.55f, 0.46f), RIGHT_WRIST to Offset(0.48f, 0.46f),
        LEFT_HIP to Offset(0.56f, 0.60f), RIGHT_HIP to Offset(0.45f, 0.60f),
        LEFT_KNEE to Offset(0.67f, 0.66f), RIGHT_KNEE to Offset(0.35f, 0.66f),
        LEFT_ANKLE to Offset(0.62f, 0.80f), RIGHT_ANKLE to Offset(0.39f, 0.80f),
    )
    val points = List(33) { number ->
        val place = squat[number]
        BodyPoint(place?.x ?: 0f, place?.y ?: 0f, 0f, 0f, 0f, visibility = if (place == null) 0f else 1f)
    }
    RepRaidTheme {
        Skeleton(Body(timeMs = 0, points, pictureRatio = 0.75f), Modifier.background(Muted))
    }
}
