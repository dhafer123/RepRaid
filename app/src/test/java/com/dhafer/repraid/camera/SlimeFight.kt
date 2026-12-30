package com.dhafer.repraid.camera

import com.dhafer.repraid.bosses.SnoozeSlimeOpponent
import com.dhafer.repraid.pose.BodyTracker
import com.dhafer.repraid.record.WorkoutRecorder
import com.dhafer.repraid.reps.Exercise
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

/** The camera's view model against the first boss, for all tests that aren't about who the opponent is. */
fun slimeFight(
    camera: FrontCamera,
    exercise: Exercise,
    trackingDispatcher: CoroutineDispatcher = Dispatchers.Default,
    recorder: WorkoutRecorder? = null,
    createTracker: () -> BodyTracker,
) = CameraViewModel(camera, SnoozeSlimeOpponent, exercise, trackingDispatcher, recorder, createTracker)
