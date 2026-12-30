package com.dhafer.repraid.reps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.dhafer.repraid.R
import com.dhafer.repraid.ui.OutlinedText
import com.dhafer.repraid.ui.SlantedButton
import com.dhafer.repraid.ui.theme.LocalHeroColors
import com.dhafer.repraid.ui.theme.RepRaidTheme

/** How many squats the player did, big enough to read from 2 meters away. */
@Composable
fun SquatCount(count: Int, onNewSet: () -> Unit, modifier: Modifier = Modifier) {
    // Three digits need smaller letters to leave room for the button.
    val numberSize = (if (count < 100) 170.dp else 125.dp).asTextSize()
    Row(
        modifier = modifier,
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
                text = pluralStringResource(R.plurals.squats, count),
                style = MaterialTheme.typography.displaySmall,
                color = LocalHeroColors.current.light,
            )
            SlantedButton(text = stringResource(R.string.new_set), onClick = onNewSet)
        }
    }
}

/** A text size that ignores the phone's font setting. The number is huge already, and bigger wouldn't fit. */
@Composable
private fun Dp.asTextSize(): TextUnit = with(LocalDensity.current) { toSp() }

@Preview(widthDp = 384)
@Composable
private fun SquatCountPreview() {
    RepRaidTheme { SquatCount(count = 12, onNewSet = {}) }
}

@Preview(widthDp = 384)
@Composable
private fun SquatCountLongPreview() {
    RepRaidTheme { SquatCount(count = 100, onNewSet = {}) }
}
