package com.dhafer.repraid.reps

/** Counts squats from the knee angle. Standing is about 150 to 165 degrees, a deep squat 40 to 75. */
fun squatCounter() = RepCounter(downAngle = 115f, upAngle = 140f)

/**
 * Counts how often a joint bends to [downAngle] and comes back to [upAngle], in degrees.
 * A rep counts on the way up. Between the two angles nothing changes, so a wobble halfway,
 * or a small bounce at the bottom, isn't a second rep.
 */
class RepCounter(private val downAngle: Float, val upAngle: Float) {

    private enum class Position { Up, Down }

    var count = 0
        private set

    /** Where the player is. Null until they stand, so getting up from the floor isn't a rep. */
    private var position: Position? = null

    /** True from the way down until the rep counts. */
    val isDown: Boolean get() = position == Position.Down

    /** What the last picture showed, and since when. It becomes [position] after a moment. */
    private var candidate: Position? = null
    private var candidateSinceMs = 0L

    private var lastSeenMs: Long? = null

    /** Adds the [angle] in the picture taken at [timeMs], null when the joint is hidden. Returns the count. */
    fun add(timeMs: Long, angle: Float?): Int {
        val lastSeen = lastSeenMs
        if (lastSeen != null && timeMs - lastSeen > FORGET_AFTER_MS) {
            position = null
            candidate = null
        }
        if (angle == null) {
            candidate = null
            return count
        }
        lastSeenMs = timeMs

        val shown = when {
            angle <= downAngle -> Position.Down
            angle >= upAngle -> Position.Up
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
