package com.dhafer.repraid.camera

import com.dhafer.repraid.bosses.Opponent
import com.dhafer.repraid.bosses.SnoozeSlimeOpponent
import com.dhafer.repraid.fight.FakeFightEffects
import com.dhafer.repraid.fight.FightEffects
import com.dhafer.repraid.history.FakeFinishedFightDao
import com.dhafer.repraid.history.FightHistory
import com.dhafer.repraid.pose.BodyTracker
import com.dhafer.repraid.record.WorkoutRecorder
import com.dhafer.repraid.reps.Exercise
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

/** The camera's view model against the first boss, for all tests that aren't about who the opponent is. */
fun slimeFight(
    camera: FrontCamera,
    exercise: Exercise,
    trackingDispatcher: CoroutineDispatcher = Dispatchers.Default,
    recorder: WorkoutRecorder? = null,
    effects: FightEffects = FakeFightEffects(),
    history: FightHistory = FightHistory(FakeFinishedFightDao(), CoroutineScope(Dispatchers.Unconfined)),
    createTracker: () -> BodyTracker,
) = fightAgainst(SnoozeSlimeOpponent, camera, exercise, trackingDispatcher, recorder, effects, history, createTracker)

/** The camera's view model, made by hand instead of by Hilt. */
fun fightAgainst(
    opponent: Opponent,
    camera: FrontCamera,
    exercise: Exercise,
    trackingDispatcher: CoroutineDispatcher = Dispatchers.Default,
    recorder: WorkoutRecorder? = null,
    effects: FightEffects = FakeFightEffects(),
    history: FightHistory = FightHistory(FakeFinishedFightDao(), CoroutineScope(Dispatchers.Unconfined)),
    createTracker: () -> BodyTracker,
) = CameraViewModel(camera, opponent, exercise, trackingDispatcher, recorder, effects, history, createTracker)
