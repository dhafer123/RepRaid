package com.dhafer.repraid.reps

/** Notices when the player takes a break during a set. Like [StartCountdown], it uses the times of the pictures. */
class RestWatch {

    private var depth: Depth? = null
    private var sinceMs = 0L

    /**
     * Adds how far down the player is at [timeMs]. True when nothing has changed for a while, and again after
     * the same time. Every way down or up starts over, so nobody is caught in the middle of a slow rep.
     */
    fun isResting(timeMs: Long, depth: Depth): Boolean {
        if (depth != this.depth) {
            this.depth = depth
            sinceMs = timeMs
        }
        if (timeMs - sinceMs < REST_MS) return false
        sinceMs = timeMs
        return true
    }

    /** The set stops or starts, so what was before doesn't count. */
    fun reset() {
        depth = null
    }

    private companion object {
        const val REST_MS = 6_000L
    }
}
