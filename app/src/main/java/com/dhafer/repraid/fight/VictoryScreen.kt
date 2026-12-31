package com.dhafer.repraid.fight

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.dhafer.repraid.R
import com.dhafer.repraid.hero.Hero
import com.dhafer.repraid.levels.Level
import com.dhafer.repraid.levels.LevelGain
import com.dhafer.repraid.levels.label
import com.dhafer.repraid.levels.muscles
import com.dhafer.repraid.reps.Exercise
import com.dhafer.repraid.sound.withTapSound
import com.dhafer.repraid.ui.Entrance
import com.dhafer.repraid.ui.From
import com.dhafer.repraid.ui.LocalEntrance
import com.dhafer.repraid.ui.OutlinedText
import com.dhafer.repraid.ui.SlantedButton
import com.dhafer.repraid.ui.SlantedShape
import com.dhafer.repraid.ui.Sprite
import com.dhafer.repraid.ui.asTextSize
import com.dhafer.repraid.ui.glideIn
import com.dhafer.repraid.ui.glidingBackground
import com.dhafer.repraid.ui.slash
import com.dhafer.repraid.ui.theme.Critical
import com.dhafer.repraid.ui.theme.HeroColors
import com.dhafer.repraid.ui.theme.Ink
import com.dhafer.repraid.ui.theme.LocalHeroColors
import com.dhafer.repraid.ui.theme.Paper
import com.dhafer.repraid.ui.theme.RepRaidTheme

/** The end of a won fight: the hero, the numbers of this fight and the ways on from here. */
@Composable
fun VictoryScreen(
    hero: Hero,
    @StringRes bossName: Int,
    exercise: Exercise,
    reps: Int,
    /** The average of all reps. */
    formScore: Int,
    bestCombo: Int,
    /** Null when the saved fights can't be read. */
    levelGain: LevelGain?,
    onMakeCard: () -> Unit,
    onFightAgain: () -> Unit,
    onHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val entrance = LocalEntrance.current
    Column(
        modifier
            .fillMaxSize()
            .glidingBackground(entrance, LocalHeroColors.current),
    ) {
        BoxWithConstraints(Modifier.weight(1f)) {
            // On small screens, with big text and on a phone turned on its side, everything but the buttons scrolls.
            val smallest = 320.dp + 200.dp * LocalDensity.current.fontScale
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .height(maxHeight.coerceAtLeast(smallest)),
            ) {
                Winner(hero, Modifier.weight(1f))
                Results(bossName, exercise, reps, formScore, bestCombo, levelGain)
            }
        }
        Column(
            Modifier
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 8.dp)
                .glideIn(entrance, From.Below, order = 2),
        ) {
            SlantedButton(
                text = stringResource(R.string.victory_make_card),
                onClick = onMakeCard,
                icon = painterResource(R.drawable.ic_share),
                modifier = Modifier.fillMaxWidth(),
            )
            // Next to each other, or below each other with big text.
            FlowRow(
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.fillMaxWidth(),
            ) {
                OtherWay(stringResource(R.string.fight_again), onFightAgain)
                OtherWay(stringResource(R.string.back_home), onHome)
            }
        }
    }
}

@Composable
private fun OtherWay(text: String, onClick: () -> Unit) {
    TextButton(
        onClick = withTapSound(onClick),
        colors = ButtonDefaults.textButtonColors(contentColor = Paper),
        modifier = Modifier.heightIn(min = 48.dp),
    ) {
        Text(text = text, style = MaterialTheme.typography.titleLarge)
    }
}

/** The poster: the title, and the hero below it. */
@Composable
private fun Winner(hero: Hero, modifier: Modifier = Modifier) {
    val colors = LocalHeroColors.current
    val entrance = LocalEntrance.current
    // Ignores the phone's font setting, because a bigger title would break in the middle of the word.
    val titleSize = 96.dp.asTextSize()
    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier
            .fillMaxWidth()
            .drawBehind { poster(colors, entrance) }
            .statusBarsPadding(),
    ) {
        Sprite(
            animation = hero.victory,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 96.dp) // The tips of the flames may reach behind the title, but not the head.
                .offset(y = 8.dp) // With the feet a bit over the edge.
                .glideIn(entrance, From.Left),
        )
        OutlinedText(
            text = stringResource(R.string.victory_title),
            style = MaterialTheme.typography.displayLarge.copy(fontSize = titleSize, lineHeight = titleSize),
            outlineWidth = 8.dp,
            modifier = Modifier
                .padding(top = 20.dp)
                .rotate(-5f)
                .glideIn(entrance, From.Right, order = 1)
                .semantics { heading() },
        )
    }
}

/** What the player did in this fight. */
@Composable
private fun Results(
    @StringRes bossName: Int,
    exercise: Exercise,
    reps: Int,
    formScore: Int,
    bestCombo: Int,
    levelGain: LevelGain?,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.padding(top = 16.dp, start = 24.dp, end = 24.dp),
    ) {
        // Each slab starts farther left than the one above, so together they lean like their ends.
        Result(
            label = stringResource(
                when (exercise) {
                    Exercise.Squats -> R.string.exercise_squats
                    Exercise.PushUps -> R.string.exercise_push_ups
                },
            ),
            value = reps.toString(),
            shift = 24.dp,
            order = 0,
        )
        Result(
            label = stringResource(R.string.victory_form_score),
            value = formScore.toString(),
            shift = 12.dp,
            order = 1,
            color = LocalHeroColors.current.base,
            textColor = Paper,
        )
        Result(
            label = stringResource(R.string.victory_best_combo),
            value = stringResource(R.string.victory_combo, bestCombo),
            shift = 0.dp,
            order = 2,
        )
        // Next to each other, or below each other with big text.
        FlowRow(
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, end = 24.dp)
                .glideIn(LocalEntrance.current, From.Left, order = 2),
        ) {
            Text(
                text = stringResource(R.string.victory_beaten, stringResource(bossName)),
                color = Paper,
                style = MaterialTheme.typography.bodyLarge,
            )
            if (levelGain != null) {
                val muscles = stringResource(levelGain.muscles.label)
                Text(
                    text = if (levelGain.isLevelUp) {
                        stringResource(R.string.victory_level_up, muscles, levelGain.after.number)
                    } else {
                        stringResource(R.string.victory_xp, muscles, levelGain.xp)
                    },
                    color = if (levelGain.isLevelUp) Critical else LocalHeroColors.current.light,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

/** One number on its slab, which is pushed to the right by [shift]. */
@Composable
private fun Result(
    label: String,
    value: String,
    shift: Dp,
    /** The slabs glide in one after the other. */
    order: Int,
    color: Color = Paper,
    textColor: Color = Ink,
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(start = shift, end = 24.dp - shift)
            .fillMaxWidth()
            .glideIn(LocalEntrance.current, From.Right, order)
            .background(color, SlantedShape(slant = 12.dp))
            .semantics(mergeDescendants = true) {} // Read aloud as one: the name and its number.
            .padding(horizontal = 24.dp, vertical = 3.dp),
    ) {
        Text(
            text = label,
            color = textColor,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f),
        )
        Text(text = value, color = textColor, style = MaterialTheme.typography.headlineMedium)
    }
}

/** The hero's colors, down to an edge that climbs to the right. Below it is ink, like behind the numbers. */
private fun DrawScope.poster(hero: HeroColors, entrance: Entrance) {
    glideIn(entrance.line(3)) { drawRect(hero.base) }
    glideIn(entrance.line(4)) { slash(Paper, leftTop = 0.50f, leftBottom = 0.88f) }
    glideIn(entrance.line(5)) { slash(hero.light, leftTop = 0.88f, leftBottom = 1f) }
    val edge = Path().apply {
        moveTo(0f, size.height)
        lineTo(size.width, size.height - size.width * 0.16f)
        lineTo(size.width, size.height)
        close()
    }
    glideIn(entrance.line(2)) { drawPath(edge, Ink) }
}

@Preview(widthDp = 384, heightDp = 757)
@Composable
private fun VictoryPreview() = PreviewVictory(Hero.Male, Exercise.Squats)

@Preview(widthDp = 384, heightDp = 757)
@Composable
private fun VictoryFemalePreview() = PreviewVictory(Hero.Female, Exercise.PushUps)

@Preview(widthDp = 360, heightDp = 592, fontScale = 1.5f)
@Composable
private fun VictoryBigTextPreview() = PreviewVictory(Hero.Female, Exercise.PushUps)

@Preview(widthDp = 757, heightDp = 360)
@Composable
private fun VictoryOnItsSidePreview() = PreviewVictory(Hero.Male, Exercise.Squats)

@Composable
private fun PreviewVictory(hero: Hero, exercise: Exercise) {
    RepRaidTheme(hero.colors) {
        VictoryScreen(
            hero = hero,
            bossName = R.string.boss_snooze_slime,
            exercise = exercise,
            reps = 24,
            formScore = 88,
            bestCombo = 7,
            // The squats reach level 5, the push-ups stay at 4.
            levelGain = LevelGain(exercise.muscles, 188, Level(if (exercise == Exercise.Squats) 950 else 760)),
            onMakeCard = {},
            onFightAgain = {},
            onHome = {},
        )
    }
}
