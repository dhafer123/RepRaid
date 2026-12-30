package com.dhafer.repraid.record

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dhafer.repraid.R
import com.dhafer.repraid.reps.Exercise
import com.dhafer.repraid.ui.SlantedButton
import com.dhafer.repraid.ui.theme.Ink
import com.dhafer.repraid.ui.theme.Paper

/** Starts and stops a recording, and says how the last one went. For testing, not for the final app. */
@Composable
fun RecorderPanel(
    recorder: WorkoutRecorder,
    canStart: Boolean,
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by recorder.state.collectAsStateWithLifecycle()

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = describe(state),
            color = Paper,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier
                .background(Ink)
                .padding(horizontal = 14.dp, vertical = 6.dp),
        )
        if (state is RecorderState.Recording) {
            SlantedButton(text = stringResource(R.string.record_stop), onClick = recorder::stop)
        } else if (canStart) {
            SlantedButton(text = stringResource(R.string.record_start), onClick = onStart)
        }
    }
}

@Composable
private fun describe(state: RecorderState): String = when (state) {
    RecorderState.Ready -> stringResource(R.string.record_ready)
    is RecorderState.Recording ->
        stringResource(R.string.record_running, state.seconds / 60, state.seconds % 60)
    is RecorderState.Saved -> stringResource(
        when (state.exercise) {
            Exercise.Squats -> R.string.record_saved
            Exercise.PushUps -> R.string.record_saved_push_ups
        },
        state.fileName,
        state.seconds / 60,
        state.seconds % 60,
        state.picturesPerSecond,
        state.seenPercent,
    )
    RecorderState.Failed -> stringResource(R.string.record_failed)
}
