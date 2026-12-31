package com.dhafer.repraid.sound

import android.content.Context
import android.media.AudioTrack
import android.media.AudioTrack.PLAYSTATE_PAUSED
import android.media.AudioTrack.PLAYSTATE_PLAYING
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** The real player in Robolectric's simulated phone, which can't unpack the files. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class PhoneMusicPlayerTest {

    private val unpacked = mutableListOf<Track>()
    private val player = PhoneMusicPlayer { track ->
        unpacked += track
        ByteArray(4_000)
    }

    @Suppress("UNCHECKED_CAST")
    private fun audio(track: Track): AudioTrack {
        val field = PhoneMusicPlayer::class.java.getDeclaredField("loaded").apply { isAccessible = true }
        return (field.get(player) as Map<Track, AudioTrack>).getValue(track)
    }

    @Test
    fun `it unpacks each track once, and only one plays`() = runTest {
        val menu = launch { player.loop(Track.Menu) }
        runCurrent()
        assertEquals(PLAYSTATE_PLAYING, audio(Track.Menu).playState)
        assertEquals(listOf(Track.Menu, Track.Fight), unpacked) // The fight is ready before it starts.

        menu.cancelAndJoin()
        assertEquals(PLAYSTATE_PAUSED, audio(Track.Menu).playState)
        val fight = launch { player.loop(Track.Fight) }
        runCurrent()
        assertEquals(PLAYSTATE_PLAYING, audio(Track.Fight).playState)
        assertEquals(2, unpacked.size)
        fight.cancelAndJoin()
        player.close()
    }

    @Test
    fun `after turning the phone, the old fading doesn't stop the new music`() = runTest {
        val before = launch { player.loop(Track.Menu) }
        runCurrent()
        before.cancel()
        advanceTimeBy(100) // Still fading.
        val after = launch { player.loop(Track.Menu) }
        advanceTimeBy(1_000)
        assertEquals(PLAYSTATE_PLAYING, audio(Track.Menu).playState)
        after.cancelAndJoin()
        player.close()
    }

    @Test
    fun `closing the app in the middle of the fading is fine`() = runTest {
        val music = launch { player.loop(Track.Menu) }
        runCurrent()
        music.cancel()
        advanceTimeBy(100)
        player.close()
        music.join()
    }

    @Test
    fun `a phone that can't unpack the music stays silent`() = runTest {
        for (problem in listOf(IOException(), IllegalStateException())) {
            PhoneMusicPlayer { throw problem }.loop(Track.Menu) // Comes back instead of crashing.
        }
    }

    /** If this number is wrong, the repeat has a gap or a jump. The last page of an Ogg file says how long it is. */
    @Test
    fun `the length of each loop is the one of its file`() {
        val resources = ApplicationProvider.getApplicationContext<Context>().resources
        for (track in Track.entries) {
            val file = resources.openRawResource(track.file).use { it.readBytes() }
            val lastPage = file.toString(Charsets.ISO_8859_1).lastIndexOf("OggS")
            val length = ByteBuffer.wrap(file).order(ByteOrder.LITTLE_ENDIAN).getLong(lastPage + 6)
            assertEquals("$track", track.frames.toLong(), length)
            assertTrue(length > 30 * 44_100)
        }
    }
}
