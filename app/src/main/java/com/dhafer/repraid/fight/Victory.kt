package com.dhafer.repraid.fight

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dhafer.repraid.R
import com.dhafer.repraid.reps.Exercise
import com.dhafer.repraid.ui.OutlinedText
import com.dhafer.repraid.ui.SlantedButton
import com.dhafer.repraid.ui.theme.Paper
import com.dhafer.repraid.ui.theme.RepRaidTheme

/** The end of a won fight, on top of the camera picture. The real victory screen comes later (6.4). */
@Composable
fun Victory(
    @StringRes bossName: Int,
    exercise: Exercise,
    reps: Int,
    onFightAgain: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 40.dp),
    ) {
        OutlinedText(
            text = stringResource(R.string.victory_title),
            style = MaterialTheme.typography.displayLarge,
            outlineWidth = 8.dp,
            modifier = Modifier.rotate(-5f),
        )
        Text(
            text = pluralStringResource(
                when (exercise) {
                    Exercise.Squats -> R.plurals.victory_squats
                    Exercise.PushUps -> R.plurals.victory_push_ups
                },
                reps,
                reps,
                stringResource(bossName),
            ),
            color = Paper,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleLarge.copy(lineBreak = LineBreak.Heading), // Lines of even length.
        )
        SlantedButton(text = stringResource(R.string.fight_again), onClick = onFightAgain)
        SlantedButton(text = stringResource(R.string.back_to_set_up), onClick = onBack, color = Paper)
    }
}

@Preview(widthDp = 384, heightDp = 520)
@Composable
private fun VictoryPreview() {
    RepRaidTheme { Victory(R.string.boss_snooze_slime, Exercise.Squats, reps = 24, onFightAgain = {}, onBack = {}) }
}
