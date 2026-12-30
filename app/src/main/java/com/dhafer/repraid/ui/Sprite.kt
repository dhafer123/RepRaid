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
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.min

/** Pictures that are shown one after the other, again and again. All must have the same size. */
class SpriteAnimation(
    @param:DrawableRes val frames: List<Int>,
    /** Which frame to show at each step. */
    val order: List<Int>,
    val stepMillis: Int,
    /** The column of the pictures that is in the middle between the feet. The feet stand on the bottom edge. */
    val feet: Int,
) {
    /** The picture to show at this [step]. */
    fun frameAt(step: Int): Int = frames[order[step % order.size]]
}

/** The current step of [animation], played again and again. Read it inside drawing, so a new step only redraws. */
@Composable
fun rememberStep(animation: SpriteAnimation, startDelayMillis: Int = 0): State<Int> {
    val steps = animation.order.size
    // This stands still when the player turned animations off in the phone's settings.
    return rememberInfiniteTransition(label = "sprite").animateValue(
        initialValue = 0,
        targetValue = steps,
        typeConverter = Int.VectorConverter,
        animationSpec = loop(durationMillis = steps * animation.stepMillis, startDelayMillis),
        label = "step",
    )
}

/** Draws [image] with [scale] screen pixels for each of its own, which keeps the pixels sharp. */
fun DrawScope.drawPixelArt(image: ImageBitmap, topLeft: IntOffset, scale: Int, colorFilter: ColorFilter? = null) =
    drawImage(
        image = image,
        dstOffset = topLeft,
        dstSize = IntSize(image.width * scale, image.height * scale),
        colorFilter = colorFilter,
        filterQuality = FilterQuality.None,
    )

/** Plays [animation], as large as fits, standing on the bottom edge. */
@Composable
fun Sprite(
    animation: SpriteAnimation,
    modifier: Modifier = Modifier,
    startDelayMillis: Int = 0,
) {
    val images = animation.frames.associateWith { ImageBitmap.imageResource(it) }
    val step by rememberStep(animation, startDelayMillis)

    Canvas(modifier) { drawStanding(images.getValue(animation.frameAt(step))) }
}

/** Shows one [picture] that doesn't move, as large as fits, standing on the bottom edge. */
@Composable
fun StillSprite(@DrawableRes picture: Int, modifier: Modifier = Modifier) {
    val image = ImageBitmap.imageResource(picture)
    Canvas(modifier) { drawStanding(image) }
}

private fun DrawScope.drawStanding(image: ImageBitmap) {
    // Whole numbers only, so every art pixel gets the same size on the screen.
    val scale = min(size.width / image.width, size.height / image.height).toInt().coerceAtLeast(1)
    drawPixelArt(
        image = image,
        topLeft = IntOffset(
            x = (size.width.toInt() - image.width * scale) / 2,
            y = size.height.toInt() - image.height * scale,
        ),
        scale = scale,
    )
}

private fun loop(durationMillis: Int, startDelayMillis: Int): InfiniteRepeatableSpec<Int> =
    infiniteRepeatable(
        animation = tween(durationMillis, easing = LinearEasing),
        initialStartOffset = StartOffset(startDelayMillis),
    )
