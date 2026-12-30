package com.dhafer.repraid.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateValue
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.dhafer.repraid.R
import kotlin.math.min

/** Pictures that are shown one after the other, again and again. All must have the same size. */
class SpriteAnimation(
    @param:DrawableRes val frames: List<Int>,
    /** Which frame to show at each step. */
    val order: List<Int>,
    val stepMillis: Int,
)

val MaleIdle = SpriteAnimation(
    frames = listOf(R.drawable.hero_male_idle_1, R.drawable.hero_male_idle_2, R.drawable.hero_male_idle_3),
    order = listOf(0, 1, 2, 1), // There and back, so the last step leads into the first.
    stepMillis = 600,
)

val FemaleIdle = SpriteAnimation(
    frames = listOf(R.drawable.hero_female_idle_1, R.drawable.hero_female_idle_2, R.drawable.hero_female_idle_3),
    order = listOf(0, 1, 2, 1),
    stepMillis = 600,
)

/** Only the upper position. The whole movement comes with the fight. */
val MalePushUp = SpriteAnimation(
    frames = listOf(R.drawable.hero_male_push_up),
    order = listOf(0),
    stepMillis = 600,
)

/** Plays [animation], as large as fits, standing on the bottom edge. */
@Composable
fun Sprite(
    animation: SpriteAnimation,
    modifier: Modifier = Modifier,
    startDelayMillis: Int = 0,
) {
    val images = animation.frames.map { ImageBitmap.imageResource(it) }
    val steps = animation.order.size

    // This stands still when the player turned animations off in the phone's settings.
    val step by rememberInfiniteTransition(label = "sprite").animateValue(
        initialValue = 0,
        targetValue = steps,
        typeConverter = Int.VectorConverter,
        animationSpec = loop(durationMillis = steps * animation.stepMillis, startDelayMillis),
        label = "step",
    )

    Canvas(modifier) {
        // `step` is read here, inside drawing, so a new step only redraws. Nothing recomposes.
        val image = images[animation.order[step % steps]]

        // Whole numbers only, so every art pixel gets the same size on the screen.
        val scale = min(size.width / image.width, size.height / image.height).toInt().coerceAtLeast(1)
        val drawn = IntSize(image.width * scale, image.height * scale)
        drawImage(
            image = image,
            dstOffset = IntOffset(
                x = (size.width.toInt() - drawn.width) / 2,
                y = size.height.toInt() - drawn.height,
            ),
            dstSize = drawn,
            filterQuality = FilterQuality.None, // Keeps the pixels sharp.
        )
    }
}

private fun loop(durationMillis: Int, startDelayMillis: Int): InfiniteRepeatableSpec<Int> =
    infiniteRepeatable(
        animation = tween(durationMillis, easing = LinearEasing),
        initialStartOffset = StartOffset(startDelayMillis),
    )
