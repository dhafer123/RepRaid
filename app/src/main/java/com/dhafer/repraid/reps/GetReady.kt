package com.dhafer.repraid.reps

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dhafer.repraid.R
import com.dhafer.repraid.pose.Body
import com.dhafer.repraid.pose.BodyPoint
import com.dhafer.repraid.pose.Skeleton
import com.dhafer.repraid.pose.ViewProblem
import com.dhafer.repraid.pose.placeOnScreen
import com.dhafer.repraid.ui.OutlinedText
import com.dhafer.repraid.ui.asTextSize
import com.dhafer.repraid.ui.theme.Ink
import com.dhafer.repraid.ui.theme.LocalHeroColors
import com.dhafer.repraid.ui.theme.Muted
import com.dhafer.repraid.ui.theme.Paper
import com.dhafer.repraid.ui.theme.RepRaidTheme

/**
 * Tells the player how to get ready for the [exercise], in words that can be read from 2 meters away.
 * With [isPaused], they have been here before, and their fight is waiting for them.
 */
@Composable
fun GetReadyHeader(
    stage: SetStage,
    exercise: Exercise,
    modifier: Modifier = Modifier,
    isPaused: Boolean = false,
) {
    val (title, detail) = when (stage) {
        is SetStage.GetInPosition ->
            (if (isPaused) R.string.fight_paused else R.string.position_title) to stage.problem.advice(exercise)
        is SetStage.Countdown -> R.string.position_found_title to when (exercise) {
            Exercise.Squats -> R.string.position_found
            Exercise.PushUps -> R.string.push_up_found
        }
        SetStage.Started -> return
    }
    val color = LocalHeroColors.current.base

    Column(
        modifier
            .fillMaxWidth()
            .drawBehind { headerSlab(color) }
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 40.dp),
    ) {
        OutlinedText(
            text = stringResource(title),
            style = MaterialTheme.typography.headlineLarge,
        )
        Text(
            text = stringResource(detail),
            color = Paper,
            style = MaterialTheme.typography.titleLarge,
        )
    }
}

@StringRes
private fun ViewProblem.advice(exercise: Exercise): Int = when (this) {
    ViewProblem.Nobody -> when (exercise) {
        Exercise.Squats -> R.string.position_nobody
        Exercise.PushUps -> R.string.push_up_position
    }
    ViewProblem.TooClose -> when (exercise) {
        Exercise.Squats -> R.string.position_too_close
        Exercise.PushUps -> R.string.push_up_too_close
    }
    ViewProblem.ToTheSide -> when (exercise) {
        Exercise.Squats -> R.string.position_to_the_side
        Exercise.PushUps -> R.string.push_up_to_the_side
    }
    ViewProblem.NotInPushUp -> R.string.push_up_position
    ViewProblem.Hidden -> R.string.position_hidden
}

/** The seconds until the set starts. */
@Composable
fun CountdownNumber(seconds: Int, modifier: Modifier = Modifier) {
    val size = 220.dp.asTextSize()
    OutlinedText(
        text = seconds.toString(),
        style = MaterialTheme.typography.displayLarge.copy(fontSize = size, lineHeight = size),
        outlineWidth = 10.dp,
        modifier = modifier,
    )
}

/** Four corners around the player, to show that the app sees all of them. Goes on top of the camera picture. */
@Composable
fun BodyFrame(body: Body, modifier: Modifier = Modifier) {
    val color = LocalHeroColors.current.light

    Canvas(modifier.fillMaxSize()) {
        val places = body.points.map { placeOnScreen(it, body.pictureRatio, size) }
        val margin = 24.dp.toPx()
        val edge = 12.dp.toPx() // Keeps the corners on the screen when an arm or a foot isn't.
        val frame = Rect(
            left = (places.minOf { it.x } - margin).coerceAtLeast(edge),
            top = (places.minOf { it.y } - margin * 2).coerceAtLeast(edge), // The highest point is an eye.
            right = (places.maxOf { it.x } + margin).coerceAtMost(size.width - edge),
            bottom = (places.maxOf { it.y } + margin).coerceAtMost(size.height - edge),
        )
        val corners = corners(frame, length = 36.dp.toPx())
        drawPath(corners, Ink, style = Stroke(13.dp.toPx(), cap = StrokeCap.Square, join = StrokeJoin.Miter))
        drawPath(corners, color, style = Stroke(7.dp.toPx(), cap = StrokeCap.Butt, join = StrokeJoin.Miter))
    }
}

private fun corners(frame: Rect, length: Float) = Path().apply {
    fun corner(at: Offset, toRight: Float, toBottom: Float) {
        moveTo(at.x + toRight * length, at.y)
        lineTo(at.x, at.y)
        lineTo(at.x, at.y + toBottom * length)
    }
    corner(frame.topLeft, 1f, 1f)
    corner(frame.topRight, -1f, 1f)
    corner(frame.bottomLeft, 1f, -1f)
    corner(frame.bottomRight, -1f, -1f)
}

/** The colored top of the poster. Its lower edge climbs to the right and has a thick ink line. */
private fun DrawScope.headerSlab(color: Color) {
    val line = 7.dp.toPx()
    val climb = 26.dp.toPx()
    fun slab(bottom: Float) = Path().apply {
        moveTo(0f, 0f)
        lineTo(size.width, 0f)
        lineTo(size.width, bottom - climb)
        lineTo(0f, bottom)
        close()
    }
    drawPath(slab(size.height), Ink)
    drawPath(slab(size.height - line), color)
}

@Preview(widthDp = 384, heightDp = 832)
@Composable
private fun CountdownPreview() = PreviewStage(SetStage.Countdown(3), StandingPreview)

@Preview(widthDp = 384, heightDp = 832)
@Composable
private fun TooClosePreview() = PreviewStage(SetStage.GetInPosition(ViewProblem.TooClose), body = null)

@Preview(widthDp = 384, heightDp = 832)
@Composable
private fun PushUpPositionPreview() =
    PreviewStage(SetStage.GetInPosition(ViewProblem.NotInPushUp), body = null, Exercise.PushUps)

@Preview(widthDp = 360, heightDp = 640, fontScale = 1.5f)
@Composable
private fun GetReadyBigTextPreview() = PreviewStage(SetStage.GetInPosition(ViewProblem.TooClose), body = null)

@Composable
private fun PreviewStage(stage: SetStage, body: Body?, exercise: Exercise = Exercise.Squats) {
    RepRaidTheme {
        Box(
            Modifier
                .fillMaxSize()
                .background(Muted),
        ) {
            if (body != null) {
                Skeleton(body)
                BodyFrame(body)
            }
            GetReadyHeader(stage, exercise)
            if (stage is SetStage.Countdown) {
                CountdownNumber(stage.seconds, Modifier.align(Alignment.BottomStart).padding(start = 16.dp))
            }
        }
    }
}

/** A standing player, from one of the recorded sets. The joints that aren't drawn sit on the nose. */
private val StandingPreview: Body
    get() {
        val joints = mapOf(
            11 to Offset(0.62f, 0.34f), 12 to Offset(0.41f, 0.34f),
            13 to Offset(0.66f, 0.47f), 14 to Offset(0.37f, 0.47f),
            15 to Offset(0.67f, 0.58f), 16 to Offset(0.36f, 0.58f),
            23 to Offset(0.58f, 0.58f), 24 to Offset(0.45f, 0.58f),
            25 to Offset(0.59f, 0.77f), 26 to Offset(0.46f, 0.77f),
            27 to Offset(0.59f, 0.94f), 28 to Offset(0.46f, 0.94f),
        )
        val points = List(33) { number ->
            val place = joints[number] ?: Offset(0.51f, 0.25f)
            BodyPoint(place.x, place.y, 0f, 0f, 0f, visibility = 1f)
        }
        return Body(timeMs = 0, points, pictureRatio = 0.75f)
    }
