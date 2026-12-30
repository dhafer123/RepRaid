package com.dhafer.repraid.reps

/** Counts squats from the knee angle. Standing is about 150 to 165 degrees, a deep squat 40 to 75. */
fun squatCounter() = RepCounter(downAt = 115f, upAt = 140f)

/**
 * Counts push-ups from the height of the shoulders, where 100 is with straight arms.
 * An elbow bent to 90 degrees is about 50, and one bent to 115 degrees about 70.
 */
fun pushUpCounter() = RepCounter(downAt = 70f, upAt = 80f)

/**
 * Counts how often the player goes down to [downAt] and comes back up to [upAt].
 * It takes any number that gets smaller on the way down, such as the angle of a joint.
 * A rep counts on the way up. Between the two numbers nothing changes, so a wobble halfway,
 * or a small bounce at the bottom, isn't a second rep.
 */
class RepCounter(private val downAt: Float, val upAt: Float) {

    private enum class Position { Up, Down }

    var count = 0
        private set

    /** Where the player is. Null until they are up, so getting up from the floor isn't a rep. */
    private var position: Position? = null

    /** True from the way down until the rep counts. */
    val isDown: Boolean get() = position == Position.Down

    /** What the last picture showed, and since when. It becomes [position] after a moment. */
    private var candidate: Position? = null
    private var candidateSinceMs = 0L

    private var lastSeenMs: Long? = null

    /** Adds how high the player is at [timeMs], null when that can't be seen. Returns the count. */
    fun add(timeMs: Long, height: Float?): Int {
        val lastSeen = lastSeenMs
        if (lastSeen != null && timeMs - lastSeen > FORGET_AFTER_MS) {
            position = null
            candidate = null
        }
        if (height == null) {
            candidate = null
            return count
        }
        lastSeenMs = timeMs

        val shown = when {
            height <= downAt -> Position.Down
            height >= upAt -> Position.Up
            else -> null
        }
        if (shown != candidate) {
            candidate = shown
            candidateSinceMs = timeMs
        }
        if (timeMs - candidateSinceMs >= HOLD_MS) {
            if (shown == Position.Up) {
                if (position == Position.Down) count++
                position = Position.Up
            } else if (shown == Position.Down && position == Position.Up) {
                position = Position.Down
            }
        }
        return count
    }

    private companion object {
        /** One wrong picture from the model isn't a movement. This is about 3 pictures on a Samsung A16. */
        const val HOLD_MS = 100L

        /** After this long out of sight, the player may have done anything, so start fresh. */
        const val FORGET_AFTER_MS = 1_000L
    }
}
