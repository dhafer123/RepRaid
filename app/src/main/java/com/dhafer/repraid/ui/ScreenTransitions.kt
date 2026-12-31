package com.dhafer.repraid.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.IntOffset
import com.dhafer.repraid.sound.GameSound
import com.dhafer.repraid.sound.LocalGameSounds
import com.dhafer.repraid.ui.theme.LocalHeroColors
import com.dhafer.repraid.ui.theme.Paper
import kotlinx.coroutines.flow.drop

/** Going back is quicker than coming in. */
private const val GO_BACK_MS = 360

private const val WIPE_MS = 520

/** The new screen glides in over the old one, which stays until it is covered. */
fun AnimatedContentTransitionScope<*>.glideOver(): ContentTransform =
    EnterTransition.None togetherWith ExitTransition.KeepUntilTransitionsFinished

/** The closed screen glides away on top of the one before it. How long that takes is up to [GlidingScreen]. */
fun glideAway(): ContentTransform = EnterTransition.None togetherWith ExitTransition.None

/** Shows [content] for [target]. When [target] changes, the new screen glides in over the old one. */
@Composable
fun <T> GlideBetween(target: T, modifier: Modifier = Modifier, content: @Composable (T) -> Unit) {
    val sounds = LocalGameSounds.current
    val current by rememberUpdatedState(target)
    LaunchedEffect(sounds) {
        // The first value is the screen that is already there.
        snapshotFlow { current }.drop(1).collect { sounds.play(GameSound.Forward) }
    }
    AnimatedContent(
        targetState = target,
        transitionSpec = { glideOver() using null }, // Every screen has the same size.
        label = "screen",
        modifier = modifier,
    ) { shown ->
        Gliding(isCovered = true, isReturning = false) { content(shown) }
    }
}

/**
 * One screen of the back stack. The first time, its lines and its things glide in.
 * When it is closed they glide back out, and the screen below is there again and only its things glide in.
 * With the back gesture all of this follows the finger.
 *
 * [isCovered] says that another screen was opened on top of this one, so it stays as it is.
 */
@Composable
fun AnimatedVisibilityScope.GlidingScreen(isCovered: Boolean, content: @Composable () -> Unit) {
    // Saved while other screens are on top, and forgotten when this one is closed.
    var wasOpen by rememberSaveable { mutableStateOf(false) }
    val isReturning = remember { wasOpen }
    LaunchedEffect(Unit) { wasOpen = true }
    Gliding(isCovered, isReturning, content)
}

@Composable
private fun AnimatedVisibilityScope.Gliding(isCovered: Boolean, isReturning: Boolean, content: @Composable () -> Unit) {
    val progress = transition.animateFloat(
        transitionSpec = {
            when {
                targetState != EnterExitState.PostExit -> tween(ENTRANCE_MS, easing = LinearEasing)
                isCovered -> snap() // Nothing moves, so there is nothing to wait for either.
                else -> tween(GO_BACK_MS, easing = LinearOutSlowInEasing) // Answers right away.
            }
        },
        label = "entrance",
    ) { state ->
        when (state) {
            EnterExitState.PreEnter -> 0f
            EnterExitState.Visible -> 1f
            EnterExitState.PostExit -> if (isCovered) 1f else 0f
        }
    }
    val isLeaving = transition.targetState == EnterExitState.PostExit
    val entrance = remember(progress, isReturning, isLeaving) {
        val linesStay = isReturning && !isLeaving
        Entrance(lines = { if (linesStay) 1f else progress.value }, things = { progress.value })
    }
    val current = if (areAnimationsOff()) Entrance.Done else entrance.within(LocalEntrance.current)
    CompositionLocalProvider(LocalEntrance provides current) {
        Box(if (isLeaving) Modifier.untouchable() else Modifier) { content() }
    }
}

/**
 * For the fight, which can't glide: Android draws the camera picture behind the app, where it doesn't move along.
 * When the fight is closed, the hero's lines glide in over it. Behind them the camera goes off,
 * and then they glide away from the next screen. [isClosed] is false while a back gesture can still be cancelled.
 * When another screen glides in on top of the fight, [isCovered] is true and nothing has to be wiped.
 */
@Composable
fun AnimatedVisibilityScope.WipedAway(isClosed: Boolean, isCovered: Boolean, content: @Composable () -> Unit) {
    val colors = LocalHeroColors.current
    val progress by transition.animateFloat(
        transitionSpec = { tween(WIPE_MS, easing = LinearEasing) },
        label = "wipe",
    ) { if (it == EnterExitState.PostExit) 1f else 0f }
    val isHalfDone by remember { derivedStateOf { progress >= 0.5f } }

    // A closed fight isn't untouchable, because that moves the camera picture too. Once the camera is off, nothing
    // here takes taps. Only the victory can be covered, and there nobody sees the camera picture.
    Box(if (isCovered) Modifier.untouchable() else Modifier) {
        if (!isClosed || !isHalfDone) content()
        if (!isCovered) Canvas(Modifier.fillMaxSize()) {
            val cover = when {
                progress < 0.5f -> progress * 2
                isClosed -> (1f - progress) * 2
                else -> 1f
            }
            // The whole entrance only counts up to its last line here.
            val lines = Entrance(lines = { cover * 0.6f })
            glideIn(lines.line(0)) { drawRect(colors.base) }
            glideIn(lines.line(1)) { slash(colors.light, leftTop = 0.36f, leftBottom = 0.54f) }
            glideIn(lines.line(2)) { slash(Paper, leftTop = 0.54f, leftBottom = 0.86f) }
        }
    }
}

/**
 * For a new screen that needs [millis] to cover the old one, but isn't a [GlidingScreen].
 * Without this, the old one is gone in the first moment.
 */
@Composable
fun AnimatedVisibilityScope.KeepOldScreen(millis: Int) {
    transition.animateFloat(
        transitionSpec = { tween(if (targetState == EnterExitState.Visible) millis else 0) },
        label = "keep old screen",
    ) { if (it == EnterExitState.PreEnter) 0f else 1f }
}

/**
 * A screen that is on its way out is still seen, but taps go to the other one.
 * For that it is moved far away, and only its drawing is moved back.
 */
private fun Modifier.untouchable(): Modifier = this
    .offset { IntOffset(FAR_AWAY, 0) }
    .drawWithContent {
        translate(left = -FAR_AWAY.toFloat()) { this@drawWithContent.drawContent() }
    }

private const val FAR_AWAY = 20_000
