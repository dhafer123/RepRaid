package com.dhafer.repraid.camera

import android.content.Context
import androidx.camera.compose.CameraXViewfinder
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dhafer.repraid.BuildConfig
import com.dhafer.repraid.R
import com.dhafer.repraid.bosses.Opponent
import com.dhafer.repraid.fight.BossHealth
import com.dhafer.repraid.fight.Combo
import com.dhafer.repraid.fight.Fight
import com.dhafer.repraid.fight.FightEffects
import com.dhafer.repraid.fight.FightPanel
import com.dhafer.repraid.fight.FightPanelOverlap
import com.dhafer.repraid.fight.PlayEffects
import com.dhafer.repraid.fight.Strike
import com.dhafer.repraid.fight.VictoryScreen
import com.dhafer.repraid.fight.rememberFightEffects
import com.dhafer.repraid.fight.rememberStrike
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
import com.dhafer.repraid.sound.EffectSettings
import com.dhafer.repraid.sound.EffectSwitches
import com.dhafer.repraid.sound.rememberEffectSettings
import com.dhafer.repraid.ui.LocalEntrance
import com.dhafer.repraid.ui.OutlinedText
import com.dhafer.repraid.ui.SlantedButton
import com.dhafer.repraid.ui.rememberEntrance
import com.dhafer.repraid.ui.theme.Ink
import com.dhafer.repraid.ui.theme.Paper
import com.dhafer.repraid.ui.theme.RepRaidTheme
import java.io.File

/**
 * The front camera, like a mirror. It fills the screen until the player is in position.
 * Then the fight takes the top, and the camera picture the rest.
 */
@Composable
fun CameraScreen(
    viewModel: CameraViewModel,
    hero: Hero,
    /** Back to the set up. */
    onBack: () -> Unit,
    /** After a won fight. */
    onHome: () -> Unit,
    modifier: Modifier = Modifier,
    /** The versus intro hides this screen. A new fight gets ready behind it, and waits for the intro to go. */
    isCovered: Boolean = false,
    /** After a won fight. In the app, this plays the versus intro again. */
    onFightAgain: () -> Unit = viewModel::startNewFight,
    /** The boss is beaten, or a new fight begins. */
    onWonChange: (Boolean) -> Unit = {},
    settings: EffectSettings = rememberEffectSettings(),
    effects: FightEffects = rememberFightEffects(settings),
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val surfaceRequest by viewModel.surfaceRequest.collectAsStateWithLifecycle()
    val tracking by viewModel.tracking.collectAsStateWithLifecycle()
    val stage by viewModel.stage.collectAsStateWithLifecycle()
    val fight by viewModel.fight.collectAsStateWithLifecycle()
    val hasProblem by viewModel.hasProblem.collectAsStateWithLifecycle()
    val strike = rememberStrike(fight)
    PlayEffects(strike, effects)
    var panelHeight by remember { mutableStateOf(0.dp) }

    // Before the camera, so that not even the first picture counts too early.
    LaunchedEffect(viewModel, isCovered) {
        viewModel.isOnHold = isCovered
        if (isCovered) viewModel.startNewFight()
    }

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
        val body = (tracking as? Tracking.Running)?.body
        val isFighting = stage == SetStage.Started && !hasProblem
        val isWon = isFighting && strike.isVictory
        LaunchedEffect(isWon) { onWonChange(isWon) }
        // The picture is always the same element and only changes its size, so the camera never has to start again.
        val pictureTop = if (isFighting) (panelHeight - FightPanelOverlap).coerceAtLeast(0.dp) else 0.dp
        Box(
            Modifier
                .fillMaxSize()
                .padding(top = pictureTop),
        ) {
            surfaceRequest?.let { request ->
                CameraXViewfinder(
                    surfaceRequest = request,
                    contentScale = ContentScale.Crop, // Fills its place by cutting the edges, never by stretching.
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (body != null && !hasProblem && !isWon) {
                Skeleton(body)
                if (stage is SetStage.Countdown) BodyFrame(body)
            }
        }
        when {
            hasProblem -> CameraProblem()
            isFighting -> {
                val victory = if (isWon) rememberEntrance() else null
                // The victory glides in over the beaten boss. Once it is there, nobody sees the fight anymore.
                if (victory?.isDone != true) {
                    FightLayer(viewModel, strike, hero, tracking, onPanelHeight = { panelHeight = it })
                }
                if (victory != null) {
                    // Covers the camera picture. The camera stays on, so that the next fight starts without a wait.
                    CompositionLocalProvider(LocalEntrance provides victory) {
                        VictoryLayer(viewModel, strike.shownFight, hero, onFightAgain, onHome)
                    }
                }
            }
            else -> GetReadyLayer(viewModel, stage, strike.shownFight, tracking, onBack)
        }
        // Also before the fight, because then the player is still close enough to tap.
        if (!hasProblem && !isWon) {
            EffectSwitches(
                settings = settings,
                // In the fight right below the boss, because long tips need the whole width farther down.
                modifier = Modifier
                    .align(if (isFighting) Alignment.TopEnd else BiasAlignment(1f, 0.25f))
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .padding(top = if (isFighting) pictureTop + 24.dp else 0.dp, end = 12.dp),
            )
        }
    }
}

/** Before the fight, and while it is paused: what the player has to do, and the countdown. */
@Composable
private fun BoxScope.GetReadyLayer(
    viewModel: CameraViewModel,
    stage: SetStage,
    fight: Fight,
    tracking: Tracking,
    onBack: () -> Unit,
) {
    val reps by viewModel.reps.collectAsStateWithLifecycle()
    val isPaused = reps > 0
    // While the model loads, or when it broke, an old countdown would only be misleading.
    val getReady = stage.takeIf { tracking is Tracking.Running }

    Column(
        modifier = Modifier.align(Alignment.TopCenter),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (getReady != null) GetReadyHeader(getReady, viewModel.exercise, isPaused = isPaused)
        if (getReady is SetStage.GetInPosition) {
            if (isPaused) {
                BossHealth(
                    fight = fight,
                    bossSprites = viewModel.opponent.sprites,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp),
                )
            }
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
    } else if (isPaused) {
        // Shows that nothing is lost. The last score doesn't matter anymore.
        RepCount(viewModel.exercise, reps, form = null, modifier = Modifier.repCountPlace(this))
    }
}

/** The end of a won fight. */
@Composable
private fun VictoryLayer(
    viewModel: CameraViewModel,
    fight: Fight,
    hero: Hero,
    onFightAgain: () -> Unit,
    onHome: () -> Unit,
) {
    val reps by viewModel.reps.collectAsStateWithLifecycle()
    VictoryScreen(
        hero = hero,
        bossName = viewModel.opponent.name,
        exercise = viewModel.exercise,
        reps = reps,
        formScore = fight.formScore ?: 0, // Always there, because nobody wins without a rep.
        bestCombo = fight.bestCombo,
        onFightAgain = onFightAgain,
        onHome = onHome,
    )
}

/** The fight, until the last punch has been played. */
@Composable
private fun BoxScope.FightLayer(
    viewModel: CameraViewModel,
    strike: Strike,
    hero: Hero,
    tracking: Tracking,
    onPanelHeight: (Dp) -> Unit,
) {
    val reps by viewModel.reps.collectAsStateWithLifecycle()
    val form by viewModel.form.collectAsStateWithLifecycle()
    val depth by viewModel.depth.collectAsStateWithLifecycle()
    val density = LocalDensity.current
    val windowHeight = with(density) { LocalWindowInfo.current.containerSize.height.toDp() }

    Column {
        FightPanel(
            strike = strike,
            hero = hero,
            exercise = viewModel.exercise,
            depth = depth,
            bossSprites = viewModel.opponent.sprites,
            maxStageHeight = windowHeight * 0.4f,
            modifier = Modifier.onSizeChanged { onPanelHeight(with(density) { it.height.toDp() }) },
        )
        if (BuildConfig.DEBUG || tracking !is Tracking.Running) {
            // Players only need to know when it doesn't run.
            TrackingLabel(tracking, Modifier.align(Alignment.CenterHorizontally))
        }
    }
    RepCount(
        exercise = viewModel.exercise,
        count = reps,
        form = form,
        extra = { Combo(strike.shownFight) },
        modifier = Modifier.repCountPlace(this),
    )
}

private fun Modifier.repCountPlace(screen: BoxScope) = with(screen) {
    align(Alignment.BottomStart)
        .safeDrawingPadding()
        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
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
fun cameraViewModel(opponent: Opponent, exercise: Exercise): CameraViewModel {
    val appContext = LocalContext.current.applicationContext
    return viewModel {
        CameraViewModel(
            frontCamera = CameraXFrontCamera(appContext),
            opponent = opponent,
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
