package com.dhafer.repraid.sound

import kotlinx.coroutines.awaitCancellation

/** Knows what plays right now, and writes down everything that started. */
class FakeMusicPlayer : MusicPlayer {
    var playing: Track? = null
        private set
    val started = mutableListOf<Track>()
    var isClosed = false
        private set

    override suspend fun loop(track: Track) {
        check(playing == null) { "$track starts while $playing still plays" }
        playing = track
        started += track
        try {
            awaitCancellation()
        } finally {
            playing = null
        }
    }

    override fun close() {
        isClosed = true
    }
}
