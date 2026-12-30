package com.dhafer.repraid.reps

import com.dhafer.repraid.pose.Body
import com.dhafer.repraid.pose.ViewProblem
import com.dhafer.repraid.pose.viewProblem

/** Where the player is in a set. */
sealed interface SetStage {
    /** Waiting until the whole body is in view. [problem] is what is still wrong. */
    data class GetInPosition(val problem: ViewProblem) : SetStage

    /** The whole body is in view, and the set starts in [seconds]. */
    data class Countdown(val seconds: Int) : SetStage

    /** The set has started, and squats count. */
    data object Started : SetStage
}

/**
 * Waits until the whole body is in view, then counts down from 3.
 * Leaving the view stops the countdown, and coming back starts it from 3 again.
 * It uses the times of the pictures instead of a clock, so tests can replay a recording.
 */
class StartCountdown {

    var stage: SetStage = SetStage.GetInPosition(ViewProblem.Nobody)
        private set

    private var lastPictureMs: Long? = null

    /** Since when the whole body has been in view, and since when it hasn't. */
    private var inViewSinceMs: Long? = null
    private var outOfViewSinceMs: Long? = null

    /** The newest problem, and since when. It is shown after a moment, so the words don't flicker. */
    private var problem: ViewProblem? = null
    private var problemSinceMs = 0L

    /** Adds the [body] in the picture taken at [timeMs], null when there is nobody. Returns the stage. */
    fun add(timeMs: Long, body: Body?): SetStage {
        if (stage == SetStage.Started) return stage

        val lastPicture = lastPictureMs
        // Without pictures for a while, for example outside the app, nobody knows where the player was.
        val pictureGap = lastPicture != null && timeMs - lastPicture > GAP_MS
        lastPictureMs = timeMs
        if (pictureGap) inViewSinceMs = null

        val newProblem = body.viewProblem
        if (newProblem != problem) {
            problem = newProblem
            problemSinceMs = timeMs
        }

        if (newProblem == null) {
            outOfViewSinceMs = null
            if (inViewSinceMs == null) inViewSinceMs = timeMs
        } else {
            val outSince = outOfViewSinceMs ?: timeMs.also { outOfViewSinceMs = it }
            // One wrong picture doesn't stop a countdown, but it does delay the start of one.
            if (stage !is SetStage.Countdown || timeMs - outSince >= LEFT_MS) inViewSinceMs = null
        }

        stage = nextStage(timeMs, newProblem)
        return stage
    }

    private fun nextStage(timeMs: Long, newProblem: ViewProblem?): SetStage {
        val current = stage
        val inViewSince = inViewSinceMs
        if (inViewSince != null && timeMs - inViewSince >= SETTLE_MS) {
            val countedMs = timeMs - inViewSince - SETTLE_MS
            // The last moment has to be a good one: a set never starts while somebody is leaving.
            if (countedMs >= SECONDS * 1_000 && newProblem == null) return SetStage.Started
            return SetStage.Countdown((SECONDS - countedMs / 1_000).toInt().coerceAtLeast(1))
        }
        return when {
            current !is SetStage.GetInPosition -> SetStage.GetInPosition(newProblem ?: ViewProblem.Nobody)
            newProblem != null && timeMs - problemSinceMs >= PROBLEM_MS -> SetStage.GetInPosition(newProblem)
            else -> current
        }
    }

    private companion object {
        const val SECONDS = 3

        /** Walking backwards into view, the feet appear and disappear for a moment. */
        const val SETTLE_MS = 500L

        /** Out of view for this long, the player has really left. */
        const val LEFT_MS = 300L

        const val PROBLEM_MS = 300L
        const val GAP_MS = 1_000L
    }
}
