package com.dhafer.repraid.setup

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dhafer.repraid.R
import com.dhafer.repraid.hero.Hero
import com.dhafer.repraid.reps.Exercise
import com.dhafer.repraid.ui.Sprite
import com.dhafer.repraid.ui.theme.Ink
import com.dhafer.repraid.ui.theme.LocalHeroColors
import com.dhafer.repraid.ui.theme.Muted

private val HeroWidth = 130.dp

/** The floor is this far above the lower edge. */
private val FloorHeight = 6.dp

/** The seat of the chair, above the floor. */
private val SeatHeight = 46.dp

/**
 * The phone on the left and the [hero] 2 meters away from it, doing the [exercise], seen from the side.
 * For squats the phone leans on a chair, and for push-ups against a box on the floor.
 */
@Composable
fun PhonePlacePicture(hero: Hero, exercise: Exercise, modifier: Modifier = Modifier) {
    val light = LocalHeroColors.current.light
    // Where the phone stands, from the left and above the floor.
    val (phoneLeft, phoneFoot) = when (exercise) {
        Exercise.Squats -> 23.dp to SeatHeight
        Exercise.PushUps -> 33.dp to 0.dp
    }

    // Left and right are part of the picture, so nothing here changes sides in languages written from the right.
    // Screen readers skip it: the steps below say the same.
    Box(
        modifier
            .height(140.dp)
            .clearAndSetSemantics {},
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val floor = size.height - FloorHeight.toPx()
            val lens = Offset((phoneLeft + 2.dp).toPx(), floor - (phoneFoot + 27.dp).toPx())
            val heroX = size.width - HeroWidth.toPx() / 2

            val view = Path().apply {
                moveTo(lens.x, lens.y)
                lineTo(heroX, 0f)
                lineTo(heroX, floor)
                close()
            }
            drawPath(view, light, alpha = 0.4f)
            drawRect(Muted, topLeft = Offset(0f, floor), size = Size(size.width, FloorHeight.toPx()))
            drawLine(
                color = Ink,
                start = lens,
                end = Offset(heroX, floor - 45.dp.toPx()),
                strokeWidth = 4.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(9.dp.toPx(), 7.dp.toPx())),
            )
            when (exercise) {
                Exercise.Squats -> chair(floor)
                Exercise.PushUps -> block(left = 0.dp, bottom = 0.dp, width = 20.dp, height = 34.dp, floor)
            }
            phone(left = phoneLeft.toPx(), foot = floor - phoneFoot.toPx())
        }
        Text(
            text = stringResource(R.string.set_up_distance),
            color = Ink,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier
                .align(AbsoluteAlignment.TopLeft)
                .absolutePadding(left = 78.dp, top = 24.dp),
        )
        key(exercise) { // Another exercise starts with its first frame.
            Sprite(
                animation = hero.doing(exercise),
                modifier = Modifier
                    .align(AbsoluteAlignment.BottomRight)
                    .padding(bottom = FloorHeight / 2)
                    .width(HeroWidth)
                    .fillMaxHeight()
                    .graphicsLayer { scaleX = -1f }, // Turned around, to look at the phone.
            )
        }
    }
}

/** Seen from the side, with its back on the left. The phone leans against that. */
private fun DrawScope.chair(floor: Float) {
    val thick = 6.dp
    block(left = 0.dp, bottom = 0.dp, width = thick, height = SeatHeight + 46.dp, floor)
    block(left = 48.dp, bottom = 0.dp, width = thick, height = SeatHeight, floor)
    block(left = 0.dp, bottom = SeatHeight - thick, width = 54.dp, height = thick, floor)
}

private fun DrawScope.block(left: Dp, bottom: Dp, width: Dp, height: Dp, floor: Float) = drawRect(
    color = Muted,
    topLeft = Offset(left.toPx(), floor - (bottom + height).toPx()),
    size = Size(width.toPx(), height.toPx()),
)

/** A phone from the side, leaning back on its lower [left] edge. The screen is on the right. */
private fun DrawScope.phone(left: Float, foot: Float) {
    val thick = 11.dp.toPx()
    val tall = 50.dp.toPx()
    rotate(degrees = -20f, pivot = Offset(left, foot)) {
        drawRect(Ink, topLeft = Offset(left, foot - tall), size = Size(thick, tall))
    }
}
