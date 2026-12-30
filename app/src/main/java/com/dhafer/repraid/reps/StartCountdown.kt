package com.dhafer.repraid.reps

import com.dhafer.repraid.pose.Body
import com.dhafer.repraid.pose.ViewProblem

/** Where the player is in a set. */
sealed interface SetStage {
    /** Waiting until the player is ready for the exercise. [problem] is what is still wrong. */
    data class GetInPosition(val problem: ViewProblem) : SetStage

    /** The player is ready, and the set starts in [seconds]. */
    data class Countdown(val seconds: Int) : SetStage

    /** The set has started, and reps count. */
    data object Started : SetStage
}

/**
 * Waits until the player is in position for the [exercise], then counts down from 3.
 * For squats, that is standing with the whole body in view. For push-ups, it is lying on straight arms.
 * Leaving the position stops the countdown, and coming back starts it from 3 again.
 * A set that has started stops when the player is gone for a few seconds, and then all of this happens again.
 * It uses the times of the pictures instead of a clock, so tests can replay a recording.
 */
class StartCountdown(private val exercise: Exercise = Exercise.Squats) {

    var stage: SetStage = SetStage.GetInPosition(ViewProblem.Nobody)
        private set

    private var lastPictureMs: Long? = null

    /** When the player was last seen during a set. */
    private var lastSeenMs = 0L

    /** Since when the player has been in position, and since when they haven't. */
    private var inViewSinceMs: Long? = null
    private var outOfViewSinceMs: Long? = null

    /** The newest problem, and since when. It is shown after a moment, so the words don't flicker. */
    private var problem: ViewProblem? = null
    private var problemSinceMs = 0L

    /** Adds the [body] in the picture taken at [timeMs], null when there is nobody. Returns the stage. */
    fun add(timeMs: Long, body: Body?): SetStage {
        if (stage == SetStage.Started) {
            // Also true after a while without any pictures, for example outside the app.
            val isAway = timeMs - lastSeenMs >= AWAY_MS
            if (exercise.canSee(body)) lastSeenMs = timeMs
            if (!isAway) return stage
            stage = SetStage.GetInPosition(exercise.problemWith(body) ?: ViewProblem.Nobody)
            inViewSinceMs = null
            outOfViewSinceMs = null
        }

        val lastPicture = lastPictureMs
        // Without pictures for a while, for example outside the app, nobody knows where the player was.
        val pictureGap = lastPicture != null && timeMs - lastPicture > GAP_MS
        lastPictureMs = timeMs
        if (pictureGap) inViewSinceMs = null

        val newProblem = exercise.problemWith(body)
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
        if (stage == SetStage.Started) lastSeenMs = timeMs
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

        /** Not seen for this long during a set, the player took a break. Shorter than that, the model just missed them. */
        const val AWAY_MS = 3_000L

        const val PROBLEM_MS = 300L
        const val GAP_MS = 1_000L
    }
}
