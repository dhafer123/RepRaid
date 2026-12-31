package com.dhafer.repraid.camera

import android.util.Log
import androidx.camera.core.InitializationException
import androidx.camera.core.SurfaceRequest
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dhafer.repraid.bosses.Opponent
import com.dhafer.repraid.di.TrackingDispatcher
import com.dhafer.repraid.fight.Fight
import com.dhafer.repraid.fight.FightEffects
import com.dhafer.repraid.history.FightHistory
import com.dhafer.repraid.history.FinishedFight
import com.dhafer.repraid.levels.LevelGain
import com.dhafer.repraid.levels.Levels
import com.dhafer.repraid.levels.gainFrom
import com.dhafer.repraid.pose.Body
import com.dhafer.repraid.pose.BodyTracker
import com.dhafer.repraid.pose.FrameRate
import com.dhafer.repraid.record.WorkoutRecorder
import com.dhafer.repraid.reps.Depth
import com.dhafer.repraid.reps.Exercise
import com.dhafer.repraid.reps.FormScore
import com.dhafer.repraid.reps.RestWatch
import com.dhafer.repraid.reps.SetStage
import com.dhafer.repraid.reps.StartCountdown
import com.dhafer.repraid.reps.newMeter
import com.dhafer.repraid.reps.score
import com.google.mediapipe.framework.MediaPipeException
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Provider
import kotlinx.coroutines.CoroutineDispatcher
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
 * Once the player is in position it counts down, and then each rep is counted, scored and hits the boss.
 * A won fight goes into the [history]. [recorder] saves what was found. Without one, nothing can be recorded.
 *
 * Hilt makes it, with everything from the `di` package. Only the two [Assisted] ones come from the screen.
 */
@HiltViewModel(assistedFactory = CameraViewModel.Factory::class)
class CameraViewModel @AssistedInject constructor(
    private val frontCamera: FrontCamera,
    /** Who the player fights. */
    @Assisted val opponent: Opponent,
    /** What the player does in this set. */
    @Assisted val exercise: Exercise,
    @param:TrackingDispatcher private val trackingDispatcher: CoroutineDispatcher,
    val recorder: WorkoutRecorder?,
    /** The sounds and the vibration of this fight. */
    val effects: FightEffects,
    private val history: FightHistory,
    /** Makes a new tracker each time it is asked. Loading the model is slow, so that happens away from the main thread. */
    private val newTracker: Provider<BodyTracker>,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(opponent: Opponent, exercise: Exercise): CameraViewModel
    }

    private val _surfaceRequest = MutableStateFlow<SurfaceRequest?>(null)

    /** The camera asking for a surface to draw on. Null until the camera is ready. */
    val surfaceRequest: StateFlow<SurfaceRequest?> = _surfaceRequest.asStateFlow()

    private val _hasProblem = MutableStateFlow(false)

    /** True while the camera can't run, for example because another app is using it. */
    val hasProblem: StateFlow<Boolean> = _hasProblem.asStateFlow()

    private val _tracking = MutableStateFlow<Tracking>(Tracking.Starting)
    val tracking: StateFlow<Tracking> = _tracking.asStateFlow()

    // Only the body tracking uses these three, because they aren't made for two threads at once.
    private var countdown = StartCountdown(exercise)
    private var meter = exercise.newMeter()
    private val restWatch = RestWatch()

    private val newFightAsked = AtomicBoolean(false)

    private val _stage = MutableStateFlow(countdown.stage)

    /**
     * Getting in position, the countdown, or the fight itself. When the player is away for a few seconds, it goes
     * back to getting in position. That pauses the fight: [reps] and [fight] stay the same until it goes on.
     */
    val stage: StateFlow<SetStage> = _stage.asStateFlow()

    private val _reps = MutableStateFlow(0)

    /** The reps in this fight. Turning the screen, leaving the app or taking a break keeps them. */
    val reps: StateFlow<Int> = _reps.asStateFlow()

    private val _form = MutableStateFlow<FormScore?>(null)

    /** The score of the newest rep in this fight, null before the first one. */
    val form: StateFlow<FormScore?> = _form.asStateFlow()

    private val _fight = MutableStateFlow(Fight(opponent.boss))

    /** The fight against the boss. Each rep hits once. After winning, nothing counts anymore. */
    val fight: StateFlow<Fight> = _fight.asStateFlow()

    /** From all fights before this one. Null until they are loaded. */
    @Volatile
    private var levels: Levels? = null

    private val _levelGain = MutableStateFlow<LevelGain?>(null)

    /** What the player got for winning this fight. Null before that, and when the saved fights can't be read. */
    val levelGain: StateFlow<LevelGain?> = _levelGain.asStateFlow()

    private val _finishedFight = MutableStateFlow<FinishedFight?>(null)

    /** The won fight as it was saved, for the victory card. Null before that. */
    val finishedFight: StateFlow<FinishedFight?> = _finishedFight.asStateFlow()

    private val _depth = MutableStateFlow(Depth.Up)

    /** How far down the player is, so the hero can copy them. Always up while the fight is paused. */
    val depth: StateFlow<Depth> = _depth.asStateFlow()

    /** True while something covers the screen. Nobody counts down then, because the player couldn't see it. */
    @Volatile
    var isOnHold = false

    /** Back to getting in position, starting with the next picture. After the countdown it counts from 0. */
    fun startNewFight() {
        newFightAsked.set(true)
    }

    /** The recording goes on when the screen is turned, and ends together with this view model. */
    fun startRecording() {
        recorder?.start(viewModelScope, exercise)
    }

    /** Keeps the camera and the body tracking running until this coroutine is cancelled. */
    suspend fun runCamera(owner: LifecycleOwner) {
        try {
            coroutineScope {
                // Holds only the newest picture. When the model is busy, older ones are dropped.
                val frames = Channel<CameraFrame>(Channel.CONFLATED)
                launch(trackingDispatcher) { trackBody(frames) }
                launch { history.levels.collect { levels = it } }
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
            newTracker.get().use { tracker ->
                val frameRate = FrameRate()
                for (frame in frames) {
                    val body = tracker.track(frame)
                    recorder?.add(frame.timeMs, body)
                    countReps(frame.timeMs, body)
                    _tracking.value = Tracking.Running(body, frameRate.add(frame.timeMs))
                }
            }
        } catch (e: MediaPipeException) {
            Log.e(TAG, "The body tracking stopped", e)
            _tracking.value = Tracking.Failed
        }
    }

    private fun countReps(timeMs: Long, body: Body?) {
        if (newFightAsked.getAndSet(false)) {
            countdown = StartCountdown(exercise)
            _reps.value = 0
            _form.value = null
            _fight.value = Fight(opponent.boss)
            _levelGain.value = null
            _finishedFight.value = null
        }
        if (isOnHold) {
            _depth.value = Depth.Up
            _stage.value = countdown.stage
            return
        }
        if (_fight.value.isWon) { // The winner may walk up to the phone, without pausing or counting anything.
            _depth.value = Depth.Up
            return
        }

        val stage = countdown.add(timeMs, body)
        // Getting ready, the player may have been closer to the phone. A new meter doesn't know about that.
        if (stage is SetStage.Countdown && _stage.value is SetStage.GetInPosition) meter = exercise.newMeter()
        // The meter already watches during the countdown. That way it knows the player is up,
        // and doesn't miss the first rep of somebody who goes down exactly at the start.
        val countBefore = meter.count
        val rep = meter.add(timeMs, body)
        if (stage == SetStage.Started) {
            if (_stage.value != SetStage.Started) meter.rememberStart()
            _reps.value += meter.count - countBefore
            if (rep != null) {
                val score = rep.score()
                _form.value = score
                val fight = _fight.value.hit(score)
                if (fight.isWon) finish(fight) // Only once, because after this nothing counts anymore.
                _fight.value = fight
            }
            if (restWatch.isResting(timeMs, meter.depth)) _fight.value = _fight.value.rest()
        } else {
            restWatch.reset() // A pause is no rest. The boss waits too.
        }
        _depth.value = if (stage == SetStage.Started) meter.depth else Depth.Up
        _stage.value = stage
    }

    private fun finish(fight: Fight) {
        val finished = FinishedFight(
            finishedAt = System.currentTimeMillis(),
            bossId = opponent.id,
            exercise = exercise,
            reps = _reps.value,
            formScore = fight.formScore ?: 0, // Always there, because nobody wins without a rep.
            bestCombo = fight.bestCombo,
        )
        _levelGain.value = levels?.gainFrom(finished) // Before saving, which adds this fight to the levels.
        _finishedFight.value = finished
        history.save(finished)
    }

    private fun fail(cause: Exception) {
        Log.e(TAG, "The camera didn't start", cause)
        _hasProblem.value = true
    }

    private companion object {
        const val TAG = "CameraViewModel"
    }
}
