package com.dhafer.repraid.camera

import android.util.Log
import androidx.camera.core.InitializationException
import androidx.camera.core.SurfaceRequest
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dhafer.repraid.pose.Body
import com.dhafer.repraid.pose.BodyTracker
import com.dhafer.repraid.pose.FrameRate
import com.dhafer.repraid.pose.kneeAngle
import com.dhafer.repraid.record.WorkoutRecorder
import com.dhafer.repraid.reps.squatCounter
import com.google.mediapipe.framework.MediaPipeException
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** What the app knows about the player's body right now. */
sealed interface Tracking {
    /** The pose model is loading, or the camera hasn't sent a picture yet. */
    data object Starting : Tracking

    /** Pictures are coming in. [body] is null while nobody is in view. */
    data class Running(val body: Body?, val framesPerSecond: Int) : Tracking

    /** The pose model stopped working. */
    data object Failed : Tracking
}

/**
 * Runs the front camera, hands its picture to the screen, finds the player's body in it
 * and counts their squats.
 * [recorder] saves what was found. Without one, nothing can be recorded.
 */
class CameraViewModel(
    private val frontCamera: FrontCamera,
    private val trackingDispatcher: CoroutineDispatcher = Dispatchers.Default,
    val recorder: WorkoutRecorder? = null,
    private val createTracker: () -> BodyTracker,
) : ViewModel() {

    private val _surfaceRequest = MutableStateFlow<SurfaceRequest?>(null)

    /** The camera asking for a surface to draw on. Null until the camera is ready. */
    val surfaceRequest: StateFlow<SurfaceRequest?> = _surfaceRequest.asStateFlow()

    private val _hasProblem = MutableStateFlow(false)

    /** True while the camera can't run, for example because another app is using it. */
    val hasProblem: StateFlow<Boolean> = _hasProblem.asStateFlow()

    private val _tracking = MutableStateFlow<Tracking>(Tracking.Starting)
    val tracking: StateFlow<Tracking> = _tracking.asStateFlow()

    /** Only the body tracking uses the counter, because it isn't made for two threads at once. */
    private var counter = squatCounter()
    private val newSetAsked = AtomicBoolean(false)

    private val _squats = MutableStateFlow(0)

    /** The squats in this set. Turning the screen or leaving the app for a moment keeps them. */
    val squats: StateFlow<Int> = _squats.asStateFlow()

    /** Counts from 0 again, starting with the next picture. */
    fun startNewSet() {
        newSetAsked.set(true)
    }

    /** The recording goes on when the screen is turned, and ends together with this view model. */
    fun startRecording() {
        recorder?.start(viewModelScope)
    }

    /** Keeps the camera and the body tracking running until this coroutine is cancelled. */
    suspend fun runCamera(owner: LifecycleOwner) {
        try {
            coroutineScope {
                // Holds only the newest picture. When the model is busy, older ones are dropped.
                val frames = Channel<CameraFrame>(Channel.CONFLATED)
                launch(trackingDispatcher) { trackBody(frames) }
                frontCamera.run(
                    owner = owner,
                    onSurfaceRequest = { _surfaceRequest.value = it },
                    onFrame = { frames.trySend(it) },
                ).collect { state -> _hasProblem.value = state.error != null }
            }
        } catch (e: InitializationException) {
            fail(e)
        } catch (e: IllegalArgumentException) { // This phone has no front camera.
            fail(e)
        } finally {
            _surfaceRequest.value = null
        }
    }

    /** Loads the model, uses it and closes it, all away from the main thread. */
    private suspend fun trackBody(frames: ReceiveChannel<CameraFrame>) {
        _tracking.value = Tracking.Starting
        try {
            createTracker().use { tracker ->
                val frameRate = FrameRate()
                for (frame in frames) {
                    val body = tracker.track(frame)
                    recorder?.add(frame.timeMs, body)
                    if (newSetAsked.getAndSet(false)) counter = squatCounter()
                    _squats.value = counter.add(frame.timeMs, body?.kneeAngle)
                    _tracking.value = Tracking.Running(body, frameRate.add(frame.timeMs))
                }
            }
        } catch (e: MediaPipeException) {
            Log.e(TAG, "The body tracking stopped", e)
            _tracking.value = Tracking.Failed
        }
    }

    private fun fail(cause: Exception) {
        Log.e(TAG, "The camera didn't start", cause)
        _hasProblem.value = true
    }

    private companion object {
        const val TAG = "CameraViewModel"
    }
}
