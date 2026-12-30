package com.dhafer.repraid.reps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dhafer.repraid.R
import com.dhafer.repraid.ui.OutlinedText
import com.dhafer.repraid.ui.SlantedButton
import com.dhafer.repraid.ui.asTextSize
import com.dhafer.repraid.ui.theme.BossRed
import com.dhafer.repraid.ui.theme.Critical
import com.dhafer.repraid.ui.theme.LocalHeroColors
import com.dhafer.repraid.ui.theme.Paper
import com.dhafer.repraid.ui.theme.RepRaidTheme

/**
 * How many reps the player did, big enough to read from 2 meters away.
 * [form] is the score of the last one, with a tip when it could be better.
 */
@Composable
fun RepCount(
    exercise: Exercise,
    count: Int,
    form: FormScore?,
    onNewSet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        form?.tip?.let { tip ->
            OutlinedText(
                text = stringResource(
                    when (tip) {
                        FormTip.GoLower -> R.string.tip_go_lower
                        FormTip.ChestUp -> R.string.tip_chest_up
                        FormTip.StraightBody -> R.string.tip_straight_body
                        FormTip.SlowDown -> R.string.tip_slow_down
                    },
                ),
                style = MaterialTheme.typography.displaySmall,
            )
        }
        CountAndScore(exercise, count, form?.points, onNewSet)
    }
}

@Composable
private fun CountAndScore(exercise: Exercise, count: Int, score: Int?, onNewSet: () -> Unit) {
    // Three digits need smaller letters to leave room for the button.
    val numberSize = (if (count < 100) 170.dp else 125.dp).asTextSize()
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        OutlinedText(
            text = count.toString(),
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = numberSize,
                lineHeight = numberSize,
            ),
        )
        Column(Modifier.padding(bottom = 28.dp)) {
            OutlinedText(
                text = pluralStringResource(
                    when (exercise) {
                        Exercise.Squats -> R.plurals.squats
                        Exercise.PushUps -> R.plurals.push_ups
                    },
                    count,
                ),
                style = MaterialTheme.typography.displaySmall,
                color = LocalHeroColors.current.light,
            )
            if (score != null) {
                OutlinedText(
                    text = stringResource(R.string.form_score, score),
                    style = MaterialTheme.typography.displaySmall,
                    color = scoreColor(score),
                )
            }
            SlantedButton(text = stringResource(R.string.new_set), onClick = onNewSet)
        }
    }
}

/** Changes between the two exercises. Only until the set up screen (4.3) asks for the exercise. */
@Composable
fun ExerciseSwitch(exercise: Exercise, onChoose: (Exercise) -> Unit, modifier: Modifier = Modifier) {
    val (other, text) = when (exercise) {
        Exercise.Squats -> Exercise.PushUps to R.string.do_push_ups
        Exercise.PushUps -> Exercise.Squats to R.string.do_squats
    }
    SlantedButton(text = stringResource(text), onClick = { onChoose(other) }, modifier = modifier)
}

/** The colors of the hits in the fight: gold for a critical one, red for a weak one. */
private fun scoreColor(score: Int) = when {
    score >= FormScore.CLEAN -> Critical
    score >= FormScore.WEAK -> Paper
    else -> BossRed
}

@Preview(widthDp = 384)
@Composable
private fun RepCountPreview() {
    RepRaidTheme { RepCount(Exercise.Squats, count = 12, form = FormScore(98, tip = null), onNewSet = {}) }
}

@Preview(widthDp = 384)
@Composable
private fun RepCountTipPreview() {
    RepRaidTheme { RepCount(Exercise.PushUps, count = 12, form = FormScore(80, FormTip.StraightBody), onNewSet = {}) }
}

@Preview(widthDp = 360, fontScale = 1.5f)
@Composable
private fun RepCountLongPreview() {
    RepRaidTheme { RepCount(Exercise.PushUps, count = 100, form = FormScore(58, FormTip.GoLower), onNewSet = {}) }
}
