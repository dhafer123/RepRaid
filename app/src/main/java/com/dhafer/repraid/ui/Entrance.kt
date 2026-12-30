package com.dhafer.repraid.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import com.dhafer.repraid.ui.theme.HeroColors
import com.dhafer.repraid.ui.theme.Ink
import kotlin.math.min

/** How long a screen takes to come in, from the first line to the last button. */
const val ENTRANCE_MS = 640

private const val LINE_MS = 280f
private const val LINE_DELAY_MS = 35f
private const val LAST_LINE = 7

private const val THING_MS = 340f
private const val FIRST_THING_MS = 160f
private const val THING_DELAY_MS = 65f
private const val LAST_THING = 2

/** Lands a little too far and comes back, so it looks thrown and not pushed. */
private val ThingEasing: Easing = CubicBezierEasing(0.2f, 0.9f, 0.3f, 1.05f)

/**
 * How far a screen has come in. First its colored lines glide in, one after the other,
 * and then its things: the hero, the boss, the words and the buttons.
 * [lines] and [things] go from 0 to 1 during [ENTRANCE_MS]. Read them inside drawing, so a new frame only redraws.
 */
@Stable
class Entrance(private val lines: () -> Float, private val things: () -> Float = lines) {

    /** Changes once, unlike the progress, so it can be read outside of drawing. */
    val isDone: Boolean by derivedStateOf { lines() >= 1f && things() >= 1f }

    /** From 0, not there yet, to 1, in its place. Line 0 is the first one. */
    fun line(index: Int): Float =
        EaseOutCubic.transform(part(lines(), LINE_DELAY_MS * min(index, LAST_LINE), LINE_MS))

    /** Like [line], but for a short moment a bit more than 1. */
    fun thing(order: Int): Float =
        ThingEasing.transform(part(things(), FIRST_THING_MS + THING_DELAY_MS * min(order, LAST_THING), THING_MS))

    /** For a screen inside another one: nothing is in its place before both are done. */
    fun within(outer: Entrance) = Entrance(
        lines = { min(outer.lines(), lines()) },
        things = { min(outer.things(), things()) },
    )

    private fun part(progress: Float, startMs: Float, lengthMs: Float): Float =
        ((progress * ENTRANCE_MS - startMs) / lengthMs).coerceIn(0f, 1f)

    companion object {
        /** Everything is in its place. */
        val Done = Entrance(lines = { 1f })
    }
}

/** The entrance of the screen around here. Without one, as in previews, everything is in its place. */
val LocalEntrance = compositionLocalOf { Entrance.Done }

/** Starts when it is first shown. Turning the phone doesn't start it again. */
@Composable
fun rememberEntrance(): Entrance {
    var isDone by rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (isDone) 1f else 0f) }
    LaunchedEffect(progress) {
        progress.animateTo(1f, tween(ENTRANCE_MS, easing = LinearEasing))
        isDone = true
    }
    val entrance = remember(progress) { Entrance(lines = { progress.value }) }
    return if (areAnimationsOff()) Entrance.Done else entrance
}

/** Whether the player turned animations off in the phone's settings. */
@Composable
fun areAnimationsOff(): Boolean =
    rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor == 0f

/** Bands climb by this much of their width, and their ends are cut straight across. */
private const val CLIMB = 0.4f

/**
 * Draws colored lines that glide in from the top right along their own direction, up to [progress].
 * A line has one color, so it is enough to move its front end and hide what is ahead of it.
 * [left] and [right] are the sides it glides between.
 */
fun DrawScope.glideIn(
    progress: Float,
    left: Float = 0f,
    right: Float = size.width,
    drawLines: DrawScope.() -> Unit,
) {
    if (progress <= 0f) return
    if (progress >= 1f) return drawLines()

    // Lines may reach out of their own place, above and below.
    val margin = size.width
    val start = right + CLIMB * CLIMB * size.width
    val end = left - CLIMB * size.height
    val front = start + (end - start) * progress
    val arrived = Path().apply {
        moveTo(front - CLIMB * margin, -margin)
        lineTo(size.width + margin, -margin)
        lineTo(size.width + margin, size.height + margin)
        lineTo(front + CLIMB * (size.height + margin), size.height + margin)
        close()
    }
    clipPath(arrived) { drawLines() }
}

/** The dark background of a screen, as lines 0 to 2: two lines in the hero's colors go ahead of it. */
fun Modifier.glidingBackground(entrance: Entrance, hero: HeroColors): Modifier = drawBehind {
    val ink = entrance.line(2)
    if (ink < 1f) {
        glideIn(entrance.line(0)) { drawRect(hero.light) }
        glideIn(entrance.line(1)) { drawRect(hero.base) }
    }
    glideIn(ink) { drawRect(Ink) }
}

/** The side of the screen a thing comes from. */
enum class From { Left, Right, Below }

/**
 * Lets a hero, a boss, words or a button glide in, those with a lower [order] first.
 * Only the drawing moves. The place to tap is there from the start, so nobody has to wait for a button.
 */
fun Modifier.glideIn(entrance: Entrance, from: From, order: Int = 0): Modifier = drawWithContent {
    val away = 1f - entrance.thing(order)
    val beyondEdge = 72.dp.toPx() // For the space between the thing and the edge of the screen.
    when {
        away == 0f -> drawContent()
        away >= 1f -> Unit
        else -> translate(
            left = when (from) {
                From.Left -> -away * (size.width + beyondEdge)
                From.Right -> away * (size.width + beyondEdge)
                From.Below -> 0f
            },
            top = if (from == From.Below) away * (size.height + beyondEdge) else 0f,
        ) {
            this@drawWithContent.drawContent()
        }
    }
}
