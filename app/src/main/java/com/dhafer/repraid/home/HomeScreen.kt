package com.dhafer.repraid.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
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
import com.dhafer.repraid.levels.Level
import com.dhafer.repraid.levels.LevelSlab
import com.dhafer.repraid.levels.Levels
import com.dhafer.repraid.levels.Muscles
import com.dhafer.repraid.sound.EffectSettings
import com.dhafer.repraid.sound.LocalEffectSettings
import com.dhafer.repraid.sound.MusicSwitch
import com.dhafer.repraid.sound.SoundSwitch
import com.dhafer.repraid.ui.Entrance
import com.dhafer.repraid.ui.From
import com.dhafer.repraid.ui.LocalEntrance
import com.dhafer.repraid.ui.OutlinedText
import com.dhafer.repraid.ui.SlantedButton
import com.dhafer.repraid.ui.Sprite
import com.dhafer.repraid.ui.glideIn
import com.dhafer.repraid.ui.glidingBackground
import com.dhafer.repraid.ui.slash
import com.dhafer.repraid.ui.theme.BossRed
import com.dhafer.repraid.ui.theme.HeroColors
import com.dhafer.repraid.ui.theme.Ink
import com.dhafer.repraid.ui.theme.LocalHeroColors
import com.dhafer.repraid.ui.theme.Paper
import com.dhafer.repraid.ui.theme.RepRaidTheme

/** The first screen: the hero with their levels, against the next boss. */
@Composable
fun HomeScreen(
    hero: Hero,
    opponent: Opponent,
    /** Null until the saved fights are loaded. */
    levels: Levels?,
    onFight: () -> Unit,
    onAllBosses: () -> Unit,
    onPastFights: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val entrance = LocalEntrance.current
    Column(
        modifier
            .fillMaxSize()
            .glidingBackground(entrance, LocalHeroColors.current),
    ) {
        BoxWithConstraints(Modifier.weight(1f)) {
            // On small screens, with big text and on a phone turned on its side, the poster scrolls.
            // This is just enough for the title, both levels and the boss.
            val smallest = 350.dp + 152.dp * LocalDensity.current.fontScale
            Poster(
                hero = hero,
                opponent = opponent,
                levels = levels,
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .height(maxHeight.coerceAtLeast(smallest)),
            )
        }
        Column(
            Modifier
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
        ) {
            // Next to each other, or below each other with big text.
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .glideIn(entrance, From.Right, order = 1),
            ) {
                SmallButton(stringResource(R.string.home_past_fights), onPastFights)
                SmallButton(stringResource(R.string.home_all_bosses), onAllBosses)
            }
            SlantedButton(
                text = stringResource(R.string.home_fight),
                onClick = onFight,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .glideIn(entrance, From.Below, order = 2),
            )
        }
    }
}

/** For everything but the fight. */
@Composable
private fun SmallButton(text: String, onClick: () -> Unit) {
    SlantedButton(
        text = text,
        onClick = onClick,
        color = Ink,
        textColor = Paper,
        border = BorderStroke(3.dp, Paper),
        style = MaterialTheme.typography.titleLarge,
    )
}

@Composable
private fun Poster(hero: Hero, opponent: Opponent, levels: Levels?, modifier: Modifier = Modifier) {
    val colors = LocalHeroColors.current
    val entrance = LocalEntrance.current
    Column(
        modifier
            .fillMaxWidth()
            .drawBehind { heroSide(colors, entrance) },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .zIndex(1f) // On a phone turned on its side, the boss's side climbs up to here.
                .statusBarsPadding()
                .padding(start = 24.dp, end = 16.dp, top = 12.dp),
        ) {
            OutlinedText(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmall,
                modifier = Modifier
                    .weight(1f)
                    .glideIn(entrance, From.Left)
                    .semantics { heading() },
            )
            val settings = LocalEffectSettings.current
            SoundSwitch(settings, Modifier.glideIn(entrance, From.Right))
            MusicSwitch(settings, Modifier.glideIn(entrance, From.Right))
        }
        Row(
            Modifier
                .weight(1f)
                .zIndex(1f), // In front of the boss's side.
        ) {
            Sprite(
                animation = hero.idle,
                modifier = Modifier
                    .weight(0.56f)
                    .fillMaxHeight()
                    .offset(y = 12.dp) // With the feet a bit over the edge.
                    .glideIn(entrance, From.Left),
            )
            Box(Modifier.weight(0.44f)) {
                if (levels != null) {
                    LevelSlabs(
                        levels = levels,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 24.dp, end = 12.dp),
                    )
                }
            }
        }
        BossSide(opponent)
    }
}

@Composable
private fun LevelSlabs(levels: Levels, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Muscles.entries.forEachIndexed { index, muscles ->
            LevelSlab(muscles, levels[muscles], Modifier.glideIn(LocalEntrance.current, From.Right, order = index))
        }
    }
}

/** The boss, its name and its health, on a red band that climbs to the right. */
@Composable
private fun BossSide(opponent: Opponent, modifier: Modifier = Modifier) {
    val entrance = LocalEntrance.current
    Box(
        modifier
            .fillMaxWidth()
            .drawBehind { glideIn(entrance.line(6)) { bossSide() } },
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(y = (-36).dp) // Into the part of the band that climbs.
                .padding(end = 8.dp)
                .glideIn(entrance, From.Right, order = 1),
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
        Column(
            Modifier
                .padding(start = 24.dp, end = 24.dp, top = 124.dp, bottom = 28.dp)
                .glideIn(entrance, From.Left, order = 1),
        ) {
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

private fun DrawScope.heroSide(hero: HeroColors, entrance: Entrance) {
    glideIn(entrance.line(3)) { drawRect(hero.base) }
    glideIn(entrance.line(4)) { slash(hero.light, leftTop = 0.36f, leftBottom = 0.54f) }
    glideIn(entrance.line(5)) { slash(Paper, leftTop = 0.54f, leftBottom = 0.86f) }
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
    CompositionLocalProvider(LocalEffectSettings provides EffectSettings(LocalContext.current)) {
        RepRaidTheme(hero.colors) {
            HomeScreen(
                hero = hero,
                opponent = SnoozeSlimeOpponent,
                levels = Levels(legs = Level(xp = 760), arms = Level(xp = 380)),
                onFight = {},
                onAllBosses = {},
                onPastFights = {},
            )
        }
    }
}
