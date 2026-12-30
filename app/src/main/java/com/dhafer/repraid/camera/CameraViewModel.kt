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
import com.dhafer.repraid.record.WorkoutRecorder
import com.dhafer.repraid.reps.FormScore
import com.dhafer.repraid.reps.SetStage
import com.dhafer.repraid.reps.SquatMeter
import com.dhafer.repraid.reps.StartCountdown
import com.dhafer.repraid.reps.score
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
 * Runs the front camera, hands its picture to the screen and finds the player's body in it.
 * Once the whole body is in view it counts down, and then it counts and scores squats.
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

    // Only the body tracking uses these three, because they aren't made for two threads at once.
    private var countdown = StartCountdown()
    private var meter = SquatMeter()
    private var squatsBeforeStart = 0

    private val newSetAsked = AtomicBoolean(false)

    private val _stage = MutableStateFlow(countdown.stage)

    /** Getting in position, the countdown, or the set itself. Once started, only a new set goes back. */
    val stage: StateFlow<SetStage> = _stage.asStateFlow()

    private val _squats = MutableStateFlow(0)

    /** The squats in this set. Turning the screen or leaving the app for a moment keeps them. */
    val squats: StateFlow<Int> = _squats.asStateFlow()

    private val _form = MutableStateFlow<FormScore?>(null)

    /** The score of the newest squat in this set, null before the first one. */
    val form: StateFlow<FormScore?> = _form.asStateFlow()

    /** Back to getting in position, starting with the next picture. After the countdown it counts from 0. */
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
                    countSquats(frame.timeMs, body)
                    _tracking.value = Tracking.Running(body, frameRate.add(frame.timeMs))
                }
            }
        } catch (e: MediaPipeException) {
            Log.e(TAG, "The body tracking stopped", e)
            _tracking.value = Tracking.Failed
        }
    }

    private fun countSquats(timeMs: Long, body: Body?) {
        if (newSetAsked.getAndSet(false)) {
            countdown = StartCountdown()
            meter = SquatMeter()
        }
        val stage = countdown.add(timeMs, body)
        // The meter already watches during the countdown. That way it knows the player is standing,
        // and doesn't miss the first squat of somebody who goes down exactly at the start.
        val squat = meter.add(timeMs, body)
        if (stage != SetStage.Started) {
            squatsBeforeStart = meter.count
            _form.value = null
        } else {
            if (_stage.value != SetStage.Started) meter.rememberUpright()
            if (squat != null) _form.value = squat.score()
        }
        _squats.value = meter.count - squatsBeforeStart
        _stage.value = stage
    }

    private fun fail(cause: Exception) {
        Log.e(TAG, "The camera didn't start", cause)
        _hasProblem.value = true
    }

    private companion object {
        const val TAG = "CameraViewModel"
    }
}
