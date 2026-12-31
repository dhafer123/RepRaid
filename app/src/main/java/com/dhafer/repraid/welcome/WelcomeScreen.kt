package com.dhafer.repraid.welcome

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dhafer.repraid.R
import com.dhafer.repraid.fight.Damage
import com.dhafer.repraid.fight.FightStage
import com.dhafer.repraid.fight.SnoozeSlimeSprites
import com.dhafer.repraid.hero.Hero
import com.dhafer.repraid.sound.GameSounds
import com.dhafer.repraid.sound.LocalGameSounds
import com.dhafer.repraid.ui.ENTRANCE_MS
import com.dhafer.repraid.ui.Entrance
import com.dhafer.repraid.ui.From
import com.dhafer.repraid.ui.GlideBetween
import com.dhafer.repraid.ui.LocalEntrance
import com.dhafer.repraid.ui.OutlinedText
import com.dhafer.repraid.ui.SlantedButton
import com.dhafer.repraid.ui.areAnimationsOff
import com.dhafer.repraid.ui.glideIn
import com.dhafer.repraid.ui.slash
import com.dhafer.repraid.ui.theme.BossRed
import com.dhafer.repraid.ui.theme.Ink
import com.dhafer.repraid.ui.theme.LocalHeroColors
import com.dhafer.repraid.ui.theme.Paper
import com.dhafer.repraid.ui.theme.RepRaidTheme
import kotlin.math.min

/** The very first screen: a greeting, a small fight that plays by itself, and in three steps how the game works. */
@Composable
fun WelcomeScreen(onStart: () -> Unit, modifier: Modifier = Modifier, firstHero: Hero = Hero.Male) {
    val entrance = LocalEntrance.current
    // Nobody has chosen yet, so both heroes take turns.
    var hero by rememberSaveable { mutableStateOf(firstHero) }
    val accent by animateColorAsState(hero.colors.light, tween(ENTRANCE_MS), label = "accent")

    Column(
        modifier
            .fillMaxSize()
            .drawBehind { glideIn(entrance.line(4)) { drawRect(Ink) } },
    ) {
        BoxWithConstraints(Modifier.weight(1f)) {
            // The words are measured first, and the poster gets the space that is left. On small screens, with big
            // text and on a phone turned on its side, the poster keeps enough for its title and the fight, and all scrolls.
            val isWide = maxWidth > WidestStage
            val smallestPoster = if (isWide) 268.dp else 268.dp + 84.dp * LocalDensity.current.fontScale
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .height(IntrinsicSize.Min),
            ) {
                Box(
                    Modifier
                        .weight(1f)
                        .heightIn(min = smallestPoster),
                ) {
                    Demo(hero, isWide, onDone = { hero = hero.next })
                    Greeting()
                }
                Steps(accent)
            }
        }
        SlantedButton(
            text = stringResource(R.string.welcome_start),
            onClick = onStart,
            color = accent,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 16.dp)
                .glideIn(entrance, From.Below, order = 2),
        )
    }
}

@Composable
private fun Greeting(modifier: Modifier = Modifier) {
    val entrance = LocalEntrance.current
    Column(
        modifier
            .statusBarsPadding()
            .padding(start = 24.dp, end = 24.dp, top = 12.dp)
            .glideIn(entrance, From.Left, order = 1)
            .semantics(mergeDescendants = true) { heading() }, // Read as one sentence.
    ) {
        OutlinedText(
            text = stringResource(R.string.welcome_to),
            style = MaterialTheme.typography.headlineMedium,
        )
        OutlinedText(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.displayMedium,
            outlineWidth = 8.dp,
        )
    }
}

/** The poster of the [hero] whose turn it is. The next one glides in over it, in their own colors. */
@Composable
private fun Demo(hero: Hero, isWide: Boolean, onDone: () -> Unit) {
    CompositionLocalProvider(LocalGameSounds provides Silence) { // The player didn't do anything.
        // The steps below say the same in words.
        GlideBetween(hero, Modifier.clearAndSetSemantics {}) { shown ->
            RepRaidTheme(shown.colors) { Poster(shown, isWide, onDone) }
        }
    }
}

private val Silence = GameSounds { }

/** The fighters fill a standing phone. On a wider screen they stand on the right, next to the title. */
private val WidestStage = 410.dp
private val WideStageHeight = 220.dp // As wide as that.

@Composable
private fun Poster(hero: Hero, isWide: Boolean, onDone: () -> Unit) {
    val colors = LocalHeroColors.current
    val entrance = LocalEntrance.current
    val demo = remember { DemoFight() }
    val currentOnDone by rememberUpdatedState(onDone)
    val isStill = areAnimationsOff()
    LaunchedEffect(demo, isStill) {
        if (isStill) return@LaunchedEffect
        demo.play()
        currentOnDone()
    }

    Box(
        contentAlignment = if (isWide) Alignment.BottomEnd else Alignment.BottomCenter,
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                glideIn(entrance.line(0)) { drawRect(colors.base) }
                glideIn(entrance.line(1)) { slash(colors.light, leftTop = 0.52f, leftBottom = 0.66f) }
                glideIn(entrance.line(2)) { slash(Paper, leftTop = 0.66f, leftBottom = 0.94f) }
                glideIn(entrance.line(3)) { bossCorner() }
            }
            .padding(bottom = 32.dp),
    ) {
        Box(if (isWide) Modifier.height(WideStageHeight) else Modifier) {
            FightStage(
                strike = demo.strike,
                hero = hero,
                exercise = hero.demoExercise,
                depth = demo.depth,
                bossSprites = SnoozeSlimeSprites,
                modifier = Modifier.glideInFromBothSides(entrance),
            )
            Damage(demo.strike, Modifier.offset(x = 6.dp, y = (-24).dp)) // Above the hero's head, as in a real fight.
        }
    }
}

/** The hero comes from the left and the boss from the right, although one picture has both. */
private fun Modifier.glideInFromBothSides(entrance: Entrance): Modifier = drawWithContent {
    val away = 1f - entrance.thing(0)
    if (away == 0f) return@drawWithContent drawContent()
    val middle = size.width * 0.42f // Between the two, as long as nobody hits.
    val x = away * size.width
    translate(left = -x) { clipRect(right = middle) { this@drawWithContent.drawContent() } }
    translate(left = x) { clipRect(left = middle) { this@drawWithContent.drawContent() } }
}

/** What the app does, in the order in which it happens. */
@Composable
private fun Steps(accent: Color, modifier: Modifier = Modifier) {
    val entrance = LocalEntrance.current
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .drawBehind { glideIn(entrance.line(4)) { floor() } }
            .padding(start = 24.dp, end = 24.dp, top = 12.dp)
            .glideIn(entrance, From.Left, order = 2),
    ) {
        Text(
            text = stringResource(R.string.welcome_lead),
            color = accent,
            style = MaterialTheme.typography.titleLarge,
        )
        val steps = listOf(R.string.welcome_step_1, R.string.welcome_step_2, R.string.welcome_step_3)
        steps.forEachIndexed { index, step ->
            Row {
                Text(
                    text = "${index + 1}",
                    color = accent,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier
                        .width(28.dp)
                        .alignByBaseline(),
                )
                Text(
                    text = stringResource(step),
                    color = Paper,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.alignByBaseline(),
                )
            }
        }
    }
}

/** The boss's red side on the right, behind a leaning ink line. */
private fun DrawScope.bossCorner() {
    val stage = min(size.width, WidestStage.toPx())
    val top = Offset(size.width - stage * 0.14f, 0f)
    val bottom = Offset(size.width - stage * 0.54f, size.height)
    val path = Path().apply {
        moveTo(top.x, top.y)
        lineTo(size.width, 0f)
        lineTo(size.width, size.height)
        lineTo(bottom.x, bottom.y)
        close()
    }
    drawPath(path, BossRed)
    drawLine(Ink, top, bottom, strokeWidth = 9.dp.toPx())
}

/** The dark ground below the fighters. It starts above its own place, and climbs to the right. */
private fun DrawScope.floor() {
    val path = Path().apply {
        moveTo(0f, 0f)
        lineTo(size.width, -28.dp.toPx())
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(path, Ink)
}

// The test phone is 832 high, and its system bars take about 75 of that.
@Preview(widthDp = 384, heightDp = 757)
@Composable
private fun WelcomePreview() = RepRaidTheme { WelcomeScreen(onStart = {}) }

@Preview(widthDp = 384, heightDp = 757)
@Composable
private fun WelcomeFemalePreview() = RepRaidTheme { WelcomeScreen(onStart = {}, firstHero = Hero.Female) }

@Preview(widthDp = 360, heightDp = 592, fontScale = 1.5f)
@Composable
private fun WelcomeBigTextPreview() = RepRaidTheme { WelcomeScreen(onStart = {}) }

@Preview(widthDp = 757, heightDp = 360)
@Composable
private fun WelcomeOnItsSidePreview() = RepRaidTheme { WelcomeScreen(onStart = {}) }
