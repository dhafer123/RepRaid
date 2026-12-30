package com.dhafer.repraid.camera

import android.content.Context
import androidx.camera.compose.CameraXViewfinder
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dhafer.repraid.BuildConfig
import com.dhafer.repraid.R
import com.dhafer.repraid.fight.FightStage
import com.dhafer.repraid.fight.SnoozeSlimeSprites
import com.dhafer.repraid.hero.Hero
import com.dhafer.repraid.pose.MediaPipeBodyTracker
import com.dhafer.repraid.pose.Skeleton
import com.dhafer.repraid.record.RecorderPanel
import com.dhafer.repraid.record.WorkoutRecorder
import com.dhafer.repraid.reps.BodyFrame
import com.dhafer.repraid.reps.CountdownNumber
import com.dhafer.repraid.reps.Exercise
import com.dhafer.repraid.reps.GetReadyHeader
import com.dhafer.repraid.reps.RepCount
import com.dhafer.repraid.reps.SetStage
import com.dhafer.repraid.ui.OutlinedText
import com.dhafer.repraid.ui.SlantedButton
import com.dhafer.repraid.ui.theme.Ink
import com.dhafer.repraid.ui.theme.Paper
import com.dhafer.repraid.ui.theme.RepRaidTheme
import java.io.File

/** The front camera on the whole screen, like a mirror. */
@Composable
fun CameraScreen(
    viewModel: CameraViewModel,
    hero: Hero,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val surfaceRequest by viewModel.surfaceRequest.collectAsStateWithLifecycle()
    val tracking by viewModel.tracking.collectAsStateWithLifecycle()
    val stage by viewModel.stage.collectAsStateWithLifecycle()
    val reps by viewModel.reps.collectAsStateWithLifecycle()
    val form by viewModel.form.collectAsStateWithLifecycle()
    val fight by viewModel.fight.collectAsStateWithLifecycle()
    val hasProblem by viewModel.hasProblem.collectAsStateWithLifecycle()

    // Starts with this screen, and is cancelled when the screen goes away.
    LaunchedEffect(lifecycleOwner) {
        viewModel.runCamera(lifecycleOwner)
    }

    Box(
        modifier
            .fillMaxSize()
            .background(Ink)
            .keepScreenOn(), // Nobody touches the phone during a set.
    ) {
        surfaceRequest?.let { request ->
            CameraXViewfinder(
                surfaceRequest = request,
                contentScale = ContentScale.Crop, // Fills the screen by cutting the edges, never by stretching.
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (hasProblem) {
            CameraProblem()
        } else {
            val running = tracking as? Tracking.Running
            // While the model loads, or when it broke, an old countdown would only be misleading.
            val getReady = stage.takeIf { running != null && it != SetStage.Started }
            running?.body?.let { body ->
                Skeleton(body)
                if (getReady is SetStage.Countdown) BodyFrame(body)
            }
            Column(
                modifier = Modifier.align(Alignment.TopCenter),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (getReady != null) GetReadyHeader(getReady, viewModel.exercise)
                if (getReady is SetStage.GetInPosition) {
                    SlantedButton(
                        text = stringResource(R.string.back_to_set_up),
                        onClick = onBack,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
                // The test tools make room for the countdown.
                if (getReady !is SetStage.Countdown) {
                    TestTools(
                        tracking = tracking,
                        viewModel = viewModel,
                        modifier = if (getReady == null) Modifier.safeDrawingPadding() else Modifier,
                    )
                }
                // Here to try the animations. The fight screen (5.3) gives them their real place.
                if (stage == SetStage.Started) {
                    FightStage(
                        fight = fight,
                        hero = hero,
                        exercise = viewModel.exercise,
                        bossSprites = SnoozeSlimeSprites,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    )
                }
            }
            if (getReady is SetStage.Countdown) {
                CountdownNumber(
                    seconds = getReady.seconds,
                    // Where the rep count comes next, and next to the feet instead of on top of them.
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .safeDrawingPadding()
                        .padding(start = 16.dp),
                )
            }
            if (stage == SetStage.Started) {
                RepCount(
                    exercise = viewModel.exercise,
                    count = reps,
                    form = form,
                    onNewSet = viewModel::startNewSet,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .safeDrawingPadding()
                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                )
            }
        }
    }
}

/** What the body tracking does, and the workout recorder. Not for the final app. */
@Composable
private fun TestTools(tracking: Tracking, viewModel: CameraViewModel, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TrackingLabel(tracking)
        viewModel.recorder?.let { recorder ->
            RecorderPanel(
                recorder = recorder,
                canStart = tracking is Tracking.Running,
                onStart = viewModel::startRecording,
            )
        }
    }
}

/** Shows whether the body is found, and how many times per second. */
@Composable
private fun TrackingLabel(tracking: Tracking, modifier: Modifier = Modifier) {
    val text = when (tracking) {
        Tracking.Starting -> stringResource(R.string.tracking_starting)
        Tracking.Failed -> stringResource(R.string.tracking_failed)
        is Tracking.Running -> stringResource(
            if (tracking.body == null) R.string.tracking_nobody else R.string.tracking_body,
            tracking.framesPerSecond,
        )
    }
    Text(
        text = text,
        color = Paper,
        style = MaterialTheme.typography.bodyLarge,
        modifier = modifier
            .background(Ink)
            .padding(horizontal = 14.dp, vertical = 6.dp),
    )
}

/** Builds the view model with the real camera and pose model. Tests pass their own. */
@Composable
fun cameraViewModel(exercise: Exercise): CameraViewModel {
    val appContext = LocalContext.current.applicationContext
    return viewModel {
        CameraViewModel(
            frontCamera = CameraXFrontCamera(appContext),
            exercise = exercise,
            // Only in debug builds. Players are promised that nothing is saved.
            recorder = if (BuildConfig.DEBUG) WorkoutRecorder(workoutFolder(appContext)) else null,
        ) { MediaPipeBodyTracker(appContext) }
    }
}

/** Android copies an app's files to the user's Google account, except the ones in this folder. */
private fun workoutFolder(context: Context) = File(context.noBackupFilesDir, "workouts")

@Composable
private fun CameraProblem(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Ink)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        OutlinedText(
            text = stringResource(R.string.camera_problem_title),
            style = MaterialTheme.typography.displaySmall,
        )
        Text(
            text = stringResource(R.string.camera_problem_body),
            color = Paper,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@Preview(widthDp = 384, heightDp = 832)
@Composable
private fun CameraProblemPreview() {
    RepRaidTheme { CameraProblem() }
}
