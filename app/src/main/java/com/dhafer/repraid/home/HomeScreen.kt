package com.dhafer.repraid.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.dhafer.repraid.R
import com.dhafer.repraid.bosses.Opponent
import com.dhafer.repraid.bosses.SnoozeSlimeOpponent
import com.dhafer.repraid.hero.Hero
import com.dhafer.repraid.ui.OutlinedText
import com.dhafer.repraid.ui.SlantedButton
import com.dhafer.repraid.ui.Sprite
import com.dhafer.repraid.ui.slash
import com.dhafer.repraid.ui.theme.BossRed
import com.dhafer.repraid.ui.theme.HeroColors
import com.dhafer.repraid.ui.theme.Ink
import com.dhafer.repraid.ui.theme.LocalHeroColors
import com.dhafer.repraid.ui.theme.Paper
import com.dhafer.repraid.ui.theme.RepRaidTheme

/** The first screen: the hero against the next boss. The levels and the days in a row come with the saved fights (7). */
@Composable
fun HomeScreen(
    hero: Hero,
    opponent: Opponent,
    onFight: () -> Unit,
    onAllBosses: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxSize()
            .background(Ink),
    ) {
        BoxWithConstraints(Modifier.weight(1f)) {
            // On small screens, with big text and on a phone turned on its side, the poster scrolls.
            val smallest = 300.dp + 120.dp * LocalDensity.current.fontScale
            Poster(
                hero = hero,
                opponent = opponent,
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .height(maxHeight.coerceAtLeast(smallest)),
            )
        }
        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
        ) {
            SlantedButton(
                text = stringResource(R.string.home_all_bosses),
                onClick = onAllBosses,
                color = Ink,
                textColor = Paper,
                border = BorderStroke(3.dp, Paper),
                style = MaterialTheme.typography.titleLarge,
            )
            SlantedButton(
                text = stringResource(R.string.home_fight),
                onClick = onFight,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
            )
        }
    }
}

@Composable
private fun Poster(hero: Hero, opponent: Opponent, modifier: Modifier = Modifier) {
    val colors = LocalHeroColors.current
    Column(
        modifier
            .fillMaxWidth()
            .drawBehind { heroSide(colors) },
    ) {
        OutlinedText(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.displaySmall,
            modifier = Modifier
                .statusBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 12.dp)
                .semantics { heading() },
        )
        Sprite(
            animation = hero.idle,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(0.56f)
                .zIndex(1f) // In front of the boss's side,
                .offset(y = 12.dp), // with the feet a bit over its edge.
        )
        BossSide(opponent)
    }
}

/** The boss, its name and its health, on a red band that climbs to the right. */
@Composable
private fun BossSide(opponent: Opponent, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .drawBehind { bossSide() },
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(y = (-36).dp) // Into the part of the band that climbs.
                .padding(end = 8.dp),
        ) {
            OutlinedText(
                text = stringResource(R.string.home_versus),
                style = MaterialTheme.typography.displaySmall,
                modifier = Modifier
                    .zIndex(1f)
                    .offset(x = 10.dp),
            )
            Sprite(animation = opponent.sprites.idle, modifier = Modifier.size(168.dp, 162.dp))
        }
        Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 124.dp, bottom = 28.dp)) {
            OutlinedText(
                text = stringResource(opponent.name),
                style = MaterialTheme.typography.headlineLarge,
            )
            Text(
                text = stringResource(R.string.home_boss_health, opponent.boss.health),
                color = Paper,
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

private fun DrawScope.heroSide(hero: HeroColors) {
    drawRect(hero.base)
    slash(hero.light, leftTop = 0.36f, leftBottom = 0.54f)
    slash(Paper, leftTop = 0.54f, leftBottom = 0.86f)
}

/** Both edges climb to the right. The upper one has an ink line, and below the lower one it is ink like the buttons' side. */
private fun DrawScope.bossSide() {
    band(Ink, leftTop = 0f, climb = 0.3f)
    band(BossRed, leftTop = 10.dp.toPx(), climb = 0.3f)
    band(Ink, leftTop = size.height, climb = 0.2f)
}

/** Everything below a line that starts at [leftTop] and climbs by [climb] of the width. */
private fun DrawScope.band(color: Color, leftTop: Float, climb: Float) {
    val path = Path().apply {
        moveTo(0f, leftTop)
        lineTo(size.width, leftTop - size.width * climb)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(path, color)
}

@Preview(widthDp = 384, heightDp = 757)
@Composable
private fun HomePreview() = PreviewHome(Hero.Male)

@Preview(widthDp = 384, heightDp = 757)
@Composable
private fun HomeFemalePreview() = PreviewHome(Hero.Female)

@Preview(widthDp = 360, heightDp = 592, fontScale = 1.5f)
@Composable
private fun HomeBigTextPreview() = PreviewHome(Hero.Female)

@Preview(widthDp = 757, heightDp = 360)
@Composable
private fun HomeOnItsSidePreview() = PreviewHome(Hero.Male)

@Composable
private fun PreviewHome(hero: Hero) {
    RepRaidTheme(hero.colors) { HomeScreen(hero, SnoozeSlimeOpponent, onFight = {}, onAllBosses = {}) }
}
