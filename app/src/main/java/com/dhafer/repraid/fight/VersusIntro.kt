package com.dhafer.repraid.fight

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.EaseInCubic
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.Easing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import com.dhafer.repraid.sound.GameSound
import com.dhafer.repraid.sound.LocalGameSounds
import com.dhafer.repraid.ui.areAnimationsOff
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

/** From here on the two sides cover the whole screen. */
const val VERSUS_CLOSED_MS = 360

private const val VERSUS_FALLS_MS = 480
private const val FALL_MS = 180

/** Everything stands still. */
const val VERSUS_SETTLED_MS = 860

/** The two sides start to leave. */
const val VERSUS_SHOWN_MS = 2_400

private const val LEAVE_MS = 340

/** Lands a little too far and comes back, like the things on the other screens. */
private val FighterEasing: Easing = CubicBezierEasing(0.2f, 0.9f, 0.3f, 1.05f)

/** Where everything on the versus screen is, [ms] after the start and [leavingMs] after it began to leave. */
class VersusMoment(private val ms: Int, private val leavingMs: Int = 0) {

    /** How far the two sides are from their place: 1 is outside of the screen, 0 is closed. */
    val sidesAway: Float
        get() = if (leavingMs > 0) {
            EaseInCubic.transform(part(leavingMs, 0, LEAVE_MS))
        } else {
            1f - EaseOutCubic.transform(part(ms, 0, VERSUS_CLOSED_MS))
        }

    /** The same for the hero and the boss on their sides. They come a bit later, and take the side along when they leave. */
    val fightersAway: Float get() = 1f - FighterEasing.transform(part(ms, 90, 400))

    /** The size of the "VS". It falls onto the screen from the front, and null is not there yet. */
    val versusScale: Float?
        get() = when {
            leavingMs > 0 -> (1f - part(leavingMs, 0, 140)).takeIf { it > 0f }
            ms < VERSUS_FALLS_MS -> null
            else -> 3f - 2f * EaseInCubic.transform(part(ms, VERSUS_FALLS_MS, FALL_MS))
        }

    /** When the "VS" lands, it pushes the hero and the boss apart for a moment. From 0 to 1. */
    val push: Float get() = sin(PI * part(ms, VERSUS_FALLS_MS + FALL_MS, 200)).toFloat()

    private fun part(time: Int, start: Int, length: Int): Float = ((time - start) / length.toFloat()).coerceIn(0f, 1f)
}

/**
 * The intro before a fight: hero against boss. It covers the screen of the fight, which gets ready behind it.
 * With [plays] false it is over from the start.
 */
@Stable
class VersusIntro(plays: Boolean, private val areAnimationsOff: Boolean = false) {

    private enum class Phase { Coming, Showing, Leaving, Over }

    private var phase by mutableStateOf(if (plays) firstPhase else Phase.Over)
    private var ms by mutableIntStateOf(startMs)
    private var leavingMs by mutableIntStateOf(0)
    private var isSkipped = false

    // Without animations, everything is in its place from the first picture on.
    private val firstPhase get() = if (areAnimationsOff) Phase.Showing else Phase.Coming
    private val startMs get() = if (areAnimationsOff) VERSUS_SETTLED_MS else 0

    /** It changes with every frame, so read it only while drawing. */
    val moment: VersusMoment get() = VersusMoment(ms, leavingMs)

    val isPlaying: Boolean get() = phase != Phase.Over

    /** Nothing of the fight can be seen. */
    val isCovering: Boolean get() = phase == Phase.Showing

    /** The "VS" is there. Never true when the intro was skipped before that. */
    val hasLanded: Boolean get() = isCovering && ms >= VERSUS_FALLS_MS + FALL_MS

    /** Before the clash. When the intro was skipped before it, the fight begins right away. */
    val isBeforeClash: Boolean get() = isPlaying && !isLeaving && !hasLanded

    /** On the way out, taps already belong to the fight. */
    val isLeaving: Boolean get() = phase == Phase.Leaving

    /**
     * False until everything on the versus screen is in its place for the first time.
     * Starting the camera takes a moment, and would make the hero and the boss stutter.
     */
    var canCameraStart by mutableStateOf(!plays)
        private set

    /** For the next fight on the same screen. */
    fun playAgain() {
        if (isPlaying) return
        ms = startMs
        leavingMs = 0
        isSkipped = false
        phase = firstPhase
    }

    /** Does nothing while the sides still close, so a double tap on the button before doesn't skip the intro. */
    fun skip() {
        if (isCovering) isSkipped = true
    }

    /** Plays until the fight is there. The tests' clock and the screen's frames set the pace. */
    suspend fun play() {
        val start = withFrameMillis { it }
        while (true) {
            val passed = (withFrameMillis { it } - start).toInt()
            if (!areAnimationsOff) ms = min(passed, VERSUS_SETTLED_MS)
            if (ms >= VERSUS_CLOSED_MS) phase = Phase.Showing
            if (ms >= VERSUS_SETTLED_MS) canCameraStart = true
            if (isSkipped || passed >= VERSUS_SHOWN_MS) break
        }
        canCameraStart = true
        val leaveStart = withFrameMillis { it } // In this frame, the fight gets there below.
        if (!areAnimationsOff) {
            phase = Phase.Leaving
            while (leavingMs < LEAVE_MS) leavingMs = (withFrameMillis { it } - leaveStart).toInt()
        }
        phase = Phase.Over
    }
}

/** Plays when it is first shown. Turning the phone ends it, and doesn't start it again. */
@Composable
fun rememberVersusIntro(): VersusIntro {
    var wasShown by rememberSaveable { mutableStateOf(false) }
    val areAnimationsOff = areAnimationsOff()
    val intro = remember { VersusIntro(plays = !wasShown, areAnimationsOff) }
    LaunchedEffect(Unit) { wasShown = true }
    LaunchedEffect(intro.isPlaying) { if (intro.isPlaying) intro.play() }

    val sounds = LocalGameSounds.current
    LaunchedEffect(intro, sounds) {
        launch { snapshotFlow { intro.isPlaying }.filter { it }.collect { sounds.play(GameSound.Forward) } }
        launch { snapshotFlow { intro.hasLanded }.filter { it }.collect { sounds.play(GameSound.Clash) } }
    }
    return intro
}
