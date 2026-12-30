package com.dhafer.repraid.bosses

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dhafer.repraid.R
import com.dhafer.repraid.fight.SnoozeSlimeSprites
import com.dhafer.repraid.ui.OutlinedText
import com.dhafer.repraid.ui.SlantedButton
import com.dhafer.repraid.ui.Sprite
import com.dhafer.repraid.ui.theme.BossRed
import com.dhafer.repraid.ui.theme.FemaleHeroColors
import com.dhafer.repraid.ui.theme.Ink
import com.dhafer.repraid.ui.theme.LocalHeroColors
import com.dhafer.repraid.ui.theme.Paper
import com.dhafer.repraid.ui.theme.RepRaidTheme

/** The bosses to choose from. For now only the first one: the list with the locked bosses comes later (6.3). */
@Composable
fun BossesScreen(onFight: () -> Unit, modifier: Modifier = Modifier) {
    val bossName = stringResource(SnoozeSlimeSprites.name)
    Column(
        modifier
            .fillMaxSize()
            .background(Ink),
    ) {
        // On small screens and with big text, everything but the button scrolls.
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            OutlinedText(
                text = stringResource(R.string.bosses_title),
                style = MaterialTheme.typography.displaySmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(LocalHeroColors.current.base)
                    .statusBarsPadding()
                    .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 52.dp)
                    .semantics { heading() },
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind { redBand() }
                    .padding(start = 24.dp, end = 8.dp, top = 8.dp, bottom = 52.dp),
            ) {
                // Two lines for the name, and the rest of the width for the boss.
                Column(Modifier.width(128.dp * LocalDensity.current.fontScale)) {
                    OutlinedText(text = bossName, style = MaterialTheme.typography.headlineLarge)
                    Text(
                        text = stringResource(R.string.bosses_ready),
                        color = Paper,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                Sprite(
                    animation = SnoozeSlimeSprites.idle,
                    modifier = Modifier
                        .weight(1f)
                        .height(212.dp),
                )
            }
        }
        SlantedButton(
            text = stringResource(R.string.bosses_fight, bossName),
            onClick = onFight,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 16.dp),
        )
    }
}

/** Red between two edges that climb to the right, with an ink line on top. */
private fun DrawScope.redBand() {
    val line = 10.dp.toPx()
    climbing(Ink, top = -line, bottom = size.height)
    climbing(BossRed, top = 0f, bottom = size.height)
}

private fun DrawScope.climbing(color: Color, top: Float, bottom: Float) {
    val climb = 36.dp.toPx()
    val path = Path().apply {
        moveTo(0f, top)
        lineTo(size.width, top - climb)
        lineTo(size.width, bottom - climb)
        lineTo(0f, bottom)
        close()
    }
    drawPath(path, color)
}

@Preview(widthDp = 384, heightDp = 757)
@Composable
private fun BossesPreview() {
    RepRaidTheme { BossesScreen(onFight = {}) }
}

@Preview(widthDp = 360, heightDp = 592, fontScale = 1.5f)
@Composable
private fun BossesBigTextPreview() {
    RepRaidTheme(FemaleHeroColors) { BossesScreen(onFight = {}) }
}
