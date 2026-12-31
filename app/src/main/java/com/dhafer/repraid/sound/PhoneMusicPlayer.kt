package com.dhafer.repraid.sound

import android.content.Context
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.util.Log
import java.io.IOException
import java.nio.ByteBuffer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val SAMPLE_RATE = 44_100
private const val FRAME_BYTES = 4 // Two sides with 16 bits each.

private const val FADE_STEPS = 12
private const val FADE_STEP_MS = 25L

/**
 * Keeps each track unpacked in memory (8 to 9 MB), and lets Android's mixer jump from its last value back to the first.
 * Android's MediaPlayer can repeat a file too, but it stops for a moment at the end.
 *
 * [unpack] gives the sound values of a track. Everything else here runs on the main thread.
 */
class PhoneMusicPlayer(private val unpack: suspend (Track) -> ByteArray) : MusicPlayer {

    private val loaded = mutableMapOf<Track, AudioTrack>()
    private var last: Track? = null
    private var isClosed = false

    /** Only one music at a time. After turning the phone, the new screen starts while the music of the old one still fades. */
    private val turn = Mutex()

    override suspend fun loop(track: Track) = turn.withLock { play(track) }

    private suspend fun play(track: Track) {
        val audio = load(track) ?: return
        // After leaving the app or turning the phone, the music goes on where it was.
        if (track != last) {
            audio.playbackHeadPosition = 0
            last = track
        }
        try {
            audio.setVolume(1f)
            audio.play()
            Track.entries.forEach { load(it) } // The other one too, so that it can start right with the clash.
            awaitCancellation()
        } finally {
            // Otherwise the cancelled coroutine would also cancel its own fading.
            withContext(NonCancellable) { audio.fadeAway() }
        }
    }

    /** Null when the phone can't play it. Then there is no music, and the rest of the app works. */
    private suspend fun load(track: Track): AudioTrack? {
        loaded[track]?.let { return it }
        return try {
            val sound = unpack(track)
            audioTrack(sound).also { loaded[track] = it }
        } catch (e: CancellationException) {
            throw e // Not a problem, only the end of this coroutine.
        } catch (e: IOException) {
            unplayable(track, e)
        } catch (e: RuntimeException) { // What Android's sound classes throw.
            unplayable(track, e)
        }
    }

    private fun unplayable(track: Track, reason: Exception): AudioTrack? {
        Log.w("Music", "Can't play $track", reason)
        return null
    }

    private suspend fun AudioTrack.fadeAway() {
        for (step in FADE_STEPS - 1 downTo 0) {
            if (isClosed) return
            setVolume(step / FADE_STEPS.toFloat())
            delay(FADE_STEP_MS)
        }
        if (!isClosed) pause()
    }

    override fun close() {
        isClosed = true
        loaded.values.forEach { it.release() }
        loaded.clear()
    }
}

/** With all of the [sound] inside from the start, and set to repeat forever. */
private fun audioTrack(sound: ByteArray): AudioTrack {
    val audio = AudioTrack.Builder()
        .setAudioAttributes(MusicAudio)
        .setAudioFormat(
            AudioFormat.Builder()
                .setSampleRate(SAMPLE_RATE)
                .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .build(),
        )
        .setTransferMode(AudioTrack.MODE_STATIC)
        .setBufferSizeInBytes(sound.size)
        .build()
    audio.write(sound, 0, sound.size)
    audio.setLoopPoints(0, sound.size / FRAME_BYTES, -1)
    return audio
}

/** Unpacks a [track] with the phone's own decoder. */
suspend fun Context.decode(track: Track): ByteArray = withContext(Dispatchers.Default) {
    val sound = ByteBuffer.allocate(track.frames * FRAME_BYTES)
    val extractor = MediaExtractor()
    var codec: MediaCodec? = null
    try {
        resources.openRawResourceFd(track.file).use {
            extractor.setDataSource(it.fileDescriptor, it.startOffset, it.length)
        }
        val format = extractor.getTrackFormat(0)
        extractor.selectTrack(0)
        codec = MediaCodec.createDecoderByType(checkNotNull(format.getString(MediaFormat.KEY_MIME)))
        codec.configure(format, null, null, 0)
        codec.start()

        val info = MediaCodec.BufferInfo()
        var isAllIn = false
        while (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM == 0) {
            ensureActive()
            if (!isAllIn) isAllIn = codec.feed(extractor)
            val index = codec.dequeueOutputBuffer(info, 2_000)
            if (index < 0) continue
            val part = checkNotNull(codec.getOutputBuffer(index))
            // Some decoders give a bit more than the loop at the end, and that would be heard as a gap.
            part.limit(info.offset + minOf(info.size, sound.remaining()))
            sound.put(part)
            codec.releaseOutputBuffer(index, false)
        }
    } finally {
        codec?.release()
        extractor.release()
    }
    if (sound.hasRemaining()) sound.array().copyOf(sound.position()) else sound.array()
}

/** Gives the decoder its next piece of the file, if it has room for one. True when that was the end. */
private fun MediaCodec.feed(extractor: MediaExtractor): Boolean {
    val index = dequeueInputBuffer(0)
    if (index < 0) return false
    val size = extractor.readSampleData(checkNotNull(getInputBuffer(index)), 0)
    if (size < 0) {
        queueInputBuffer(index, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
        return true
    }
    queueInputBuffer(index, 0, size, extractor.sampleTime, 0)
    extractor.advance()
    return false
}
