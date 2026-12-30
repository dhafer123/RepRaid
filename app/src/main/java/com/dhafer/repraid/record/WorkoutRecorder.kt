package com.dhafer.repraid.record

import android.util.Log
import com.dhafer.repraid.pose.Body
import com.dhafer.repraid.reps.Exercise
import java.io.File
import java.io.IOException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** What the recorder is doing. */
sealed interface RecorderState {
    data object Ready : RecorderState

    data class Recording(val seconds: Int) : RecorderState

    /** The last recording is in [fileName]. The numbers tell whether it can be used. */
    data class Saved(
        val fileName: String,
        val seconds: Int,
        val picturesPerSecond: Int,
        val exercise: Exercise,
        /** In how many pictures the legs were seen, or the arms for push-ups. */
        val seenPercent: Int,
    ) : RecorderState

    /** The file couldn't be written, for example because the phone is full. */
    data object Failed : RecorderState
}

/** What the pose model found in one picture. [body] is null when nobody was in view. */
data class WorkoutPicture(val timeMs: Long, val body: Body?)

/** Saves body points to a CSV file in [folder], one line per picture. It never gets the picture itself. */
class WorkoutRecorder(
    private val folder: File,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val now: () -> LocalDateTime = LocalDateTime::now,
) {
    private val _state = MutableStateFlow<RecorderState>(RecorderState.Ready)
    val state: StateFlow<RecorderState> = _state.asStateFlow()

    /** Pictures waiting to be written, so the body tracking never waits for the disk. */
    @Volatile
    private var waiting: Channel<WorkoutPicture>? = null

    /** Records the [exercise] into a new file until [stop]. If [scope] ends first, the file keeps what it has. */
    fun start(scope: CoroutineScope, exercise: Exercise) {
        if (_state.value is RecorderState.Recording) return
        val pictures = Channel<WorkoutPicture>(Channel.UNLIMITED)
        waiting = pictures
        _state.value = RecorderState.Recording(seconds = 0)
        scope.launch(dispatcher) {
            _state.value = try {
                write(pictures, exercise)
            } catch (e: IOException) {
                Log.e(TAG, "The recording couldn't be saved", e)
                RecorderState.Failed
            } finally {
                pictures.cancel() // Nobody reads it anymore, so it must not fill up.
            }
        }
    }

    /** Adds one picture to the recording. Does nothing when there is none. */
    fun add(timeMs: Long, body: Body?) {
        waiting?.trySend(WorkoutPicture(timeMs, body))
    }

    /** Ends the recording. [state] changes once everything is in the file. */
    fun stop() {
        waiting?.close()
    }

    private suspend fun write(pictures: ReceiveChannel<WorkoutPicture>, exercise: Exercise): RecorderState {
        folder.mkdirs()
        val name = when (exercise) {
            Exercise.Squats -> "squats"
            Exercise.PushUps -> "push-ups"
        }
        val file = File(folder, "$name-${now().format(NameFormat)}.csv")
        var count = 0
        var seen = 0
        var startMs = 0L
        var lengthMs = 0L

        file.bufferedWriter().use { out ->
            out.append(CSV_HEADER).append('\n')
            for ((timeMs, body) in pictures) { // Ends when the channel is closed and empty.
                if (count == 0) startMs = timeMs
                lengthMs = timeMs - startMs
                out.append(csvLine(lengthMs, body)).append('\n')
                count++
                val bodySeen = when (exercise) {
                    Exercise.Squats -> body?.legSeen
                    Exercise.PushUps -> body?.armSeen
                }
                if (bodySeen == true) seen++
                _state.value = RecorderState.Recording(seconds = (lengthMs / 1_000).toInt())
            }
        }
        if (count == 0) {
            file.delete()
            return RecorderState.Ready
        }
        return RecorderState.Saved(
            fileName = file.name,
            seconds = (lengthMs / 1_000).toInt(),
            // Three pictures have two gaps between them, so count the gaps.
            picturesPerSecond = if (lengthMs == 0L) 0 else ((count - 1) * 1_000L / lengthMs).toInt(),
            exercise = exercise,
            seenPercent = seen * 100 / count,
        )
    }

    private companion object {
        const val TAG = "WorkoutRecorder"
        val NameFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss", Locale.ROOT)
    }
}
